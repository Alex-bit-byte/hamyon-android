package com.azizov.hamyon.system

import android.accounts.Account
import android.accounts.AccountManager
import android.app.Activity
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.activity.result.ActivityResult
import com.azizov.hamyon.logic.CloudProblem
import com.azizov.hamyon.logic.DriveHttp
import com.azizov.hamyon.logic.DriveReply
import com.azizov.hamyon.logic.DriveRequest
import com.azizov.hamyon.logic.GoogleAccount
import com.azizov.hamyon.logic.GoogleGrant
import com.azizov.hamyon.logic.GoogleTokens
import com.azizov.hamyon.logic.Safe
import com.azizov.hamyon.logic.SignInUi
import com.azizov.hamyon.logic.writeAtomically
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.ClearTokenRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.common.api.Scope
import com.google.android.gms.tasks.Task
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

// Android-часть обмена с Google Диском: сеть и вход. Сами правила — в `logic/` (`GoogleDrive`, `CloudSync`).

/** Запросы через `HttpURLConnection`, без сторонних библиотек. Ответы нигде не кэшируются: в них записи о деньгах. */
class UrlDriveHttp : DriveHttp {
    override suspend fun send(request: DriveRequest): DriveReply = withContext(Dispatchers.IO) {
        try {
            val connection = URL(request.url).openConnection() as HttpURLConnection
            try {
                connection.requestMethod = request.method
                connection.useCaches = false
                connection.connectTimeout = 30_000
                connection.readTimeout = 30_000
                request.headers.forEach { (name, value) -> connection.setRequestProperty(name, value) }
                val body = request.body
                if (body != null) {
                    connection.doOutput = true
                    connection.setFixedLengthStreamingMode(body.size)
                    connection.outputStream.use { it.write(body) }
                }
                val status = connection.responseCode
                val stream = if (status in 200..299) connection.inputStream else connection.errorStream
                DriveReply(status, stream?.use { it.readBytes() } ?: ByteArray(0))
            } finally {
                connection.disconnect()
            }
        } catch (e: IOException) {
            throw CloudProblem.Offline
        }
    }
}

/** Что попросить показать: выбор аккаунта или согласие. */
class SignInRequest(val chooser: Intent? = null, val consent: PendingIntent? = null) {
    val result = CompletableDeferred<ActivityResult>()
    /** Уже запущен: после пересоздания экрана второй раз не открывается. */
    var launched = false
}

/**
 * Мост между входом и экраном: вход живёт дольше экрана, а страницы показывает только экран
 * (`SignInHost` в корне интерфейса).
 */
class SignInBridge : SignInUi {
    val request = MutableStateFlow<SignInRequest?>(null)

    suspend fun show(next: SignInRequest): ActivityResult {
        request.value = next
        return try {
            next.result.await()
        } finally {
            request.value = null
        }
    }
}

/** Вход прежней версии: аккаунт уже известен, страниц не показываем. */
class KnownLogin(val login: String) : SignInUi

/**
 * Вход через `AuthorizationClient` из play-services-auth с доступом `drive.appdata`, без секретов и своего сервера.
 * ВАЖНО: в проекте Google Cloud, где клиент iPhone, должен быть Android-клиент (пакет и SHA-1 подписи),
 * иначе вход не открывается, а папка приложения была бы не общей с iPhone.
 */
class PlayGoogleTokens(context: Context) : GoogleTokens {
    private val client = Identity.getAuthorizationClient(context.applicationContext)

    override suspend fun signIn(ui: SignInUi?): GoogleGrant {
        val bridge = ui as? SignInBridge
        // Выбор аккаунта всегда показывается, как страница Google на iPhone.
        val login = (ui as? KnownLogin)?.login ?: bridge?.let { choose(it) } ?: throw CloudProblem.NoAccount
        var result = authorize(login)
        val pending = result.pendingIntent
        if (result.hasResolution() && pending != null) {
            if (bridge == null) throw CloudProblem.NoAccount
            val answer = bridge.show(SignInRequest(consent = pending))
            if (answer.resultCode != Activity.RESULT_OK) throw CloudProblem.Cancelled
            result = translated { client.getAuthorizationResultFromIntent(answer.data ?: Intent()) }
        }
        return grant(login, result)
    }

    private suspend fun choose(bridge: SignInBridge): String {
        val chooser = AccountManager.newChooseAccountIntent(null, null, arrayOf(GOOGLE), null, null, null, null)
        val answer = bridge.show(SignInRequest(chooser = chooser))
        val name = answer.data?.getStringExtra(AccountManager.KEY_ACCOUNT_NAME)
        if (answer.resultCode != Activity.RESULT_OK || name == null) throw CloudProblem.Cancelled
        return name
    }

    override suspend fun silent(login: String): GoogleGrant {
        val result = authorize(login)
        if (result.hasResolution()) throw CloudProblem.NoAccount
        return grant(login, result)
    }

    override suspend fun forget(token: String) {
        try {
            client.clearToken(ClearTokenRequest.builder().setToken(token).build()).done()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Не выброшенный ключ Google отвергнет ещё раз, и человека попросят войти.
        }
    }

    private suspend fun authorize(login: String): AuthorizationResult = translated {
        val request = AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope(GoogleAccount.SCOPE)))
            .setAccount(Account(login, GOOGLE))
            .build()
        client.authorize(request).done()
    }

    private fun grant(login: String, result: AuthorizationResult) =
        GoogleGrant(login, result.accessToken ?: throw CloudProblem.Denied, result.grantedScopes)

    private inline fun <T> translated(work: () -> T): T = try {
        work()
    } catch (e: ApiException) {
        throw when (e.statusCode) {
            CommonStatusCodes.NETWORK_ERROR, CommonStatusCodes.TIMEOUT -> CloudProblem.Offline
            CommonStatusCodes.CANCELED -> CloudProblem.Cancelled
            CommonStatusCodes.SIGN_IN_REQUIRED, CommonStatusCodes.INVALID_ACCOUNT -> CloudProblem.NoAccount
            else -> CloudProblem.Other("Google: ${e.statusCode}")
        }
    }

    private suspend fun <T> Task<T>.done(): T = suspendCancellableCoroutine { next ->
        addOnSuccessListener { next.resume(it) }
        addOnFailureListener { next.resumeWithException(it) }
        addOnCanceledListener { next.cancel() }
    }

    private companion object {
        const val GOOGLE = "com.google"
    }
}

/** Вход помнится в файле приложения: номер, имя и почта, без ключей доступа. */
class FileSafe(private val file: File) : Safe {
    override fun load(): String? = if (file.exists()) runCatching { file.readText() }.getOrNull() else null
    override fun save(text: String) = writeAtomically(file, text)
    override fun remove() { file.delete() }
}
