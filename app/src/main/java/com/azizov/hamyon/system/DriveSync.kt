package com.azizov.hamyon.system

import android.app.Activity
import android.app.PendingIntent
import android.content.Context
import com.azizov.hamyon.data.SettingsRepository
import com.azizov.hamyon.logic.Book
import com.azizov.hamyon.logic.BookJson
import com.azizov.hamyon.logic.NewerVersionException
import com.azizov.hamyon.logic.Store
import com.azizov.hamyon.logic.mergeBooks
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

/** Результат запроса доступа к Диску: токен или экран согласия, который надо показать. */
sealed interface Access {
    class Granted(val token: String, val account: String) : Access
    class NeedsConsent(val intent: PendingIntent) : Access
    class Failed(val message: String) : Access
}

/** Состояние синхронизации для экрана. */
sealed interface SyncStatus {
    data object Idle : SyncStatus
    data object Working : SyncStatus
    class Done(val at: Long) : SyncStatus
    class Error(val message: String, val newerVersion: Boolean = false) : SyncStatus
}

/**
 * Синхронизация через скрытую папку приложения в Google Диске (`appDataFolder`): один файл `hamyon.json`,
 * тот же формат, что у резервной копии. Своего сервера нет; данные уходят только на Диск самого пользователя.
 * Две копии сливаются по отдельным объектам правилами `mergeBooks`.
 */
class DriveSync(
    private val context: Context,
    private val store: Store,
    private val settings: SettingsRepository,
    private val scope: CoroutineScope,
) {
    private val status = MutableStateFlow<SyncStatus>(SyncStatus.Idle)
    val state: StateFlow<SyncStatus> = status.asStateFlow()
    private val lock = Mutex()
    private var watcher: Job? = null

    /** Просит доступ к папке приложения на Диске. Без согласия возвращает экран согласия. */
    suspend fun authorize(): Access = suspendCancellableCoroutine { cont ->
        val request = AuthorizationRequest.builder().setRequestedScopes(listOf(Scope(DRIVE_SCOPE))).build()
        Identity.getAuthorizationClient(context).authorize(request)
            .addOnSuccessListener { result ->
                val pending = result.pendingIntent
                if (result.hasResolution() && pending != null) cont.resume(Access.NeedsConsent(pending))
                else {
                    val token = result.accessToken
                    if (token == null) cont.resume(Access.Failed("no token"))
                    else cont.resume(Access.Granted(token, result.toGoogleSignInAccount()?.email ?: ""))
                }
            }
            .addOnFailureListener { cont.resume(Access.Failed(it.message ?: it.toString())) }
    }

    /** Одна синхронизация: скачать, слить, сохранить у себя и записать обратно. */
    suspend fun syncNow(token: String, account: String = ""): Boolean = lock.withLock {
        status.value = SyncStatus.Working
        try {
            val result = withContext(Dispatchers.IO) { run(token) }
            val now = System.currentTimeMillis()
            settings.update { it.copy(lastSyncAt = now, syncAccount = account.ifEmpty { it.syncAccount }) }
            status.value = SyncStatus.Done(now)
            result
        } catch (e: NewerVersionException) {
            status.value = SyncStatus.Error("newer", newerVersion = true)
            false
        } catch (e: Exception) {
            status.value = SyncStatus.Error(e.message ?: e.toString())
            false
        }
    }

    private fun run(token: String): Boolean {
        val drive = DriveFiles(token)
        val file = drive.find()
        if (file == null) {
            if (store.current.isSetUp) drive.create(BookJson.encode(store.current))
            return true
        }
        val remote: Book = BookJson.decodeForStore(drive.download(file))
        if (!store.current.isSetUp && !remote.isSetUp) return true
        // Слияние идёт внутри хранилища, против книги на этот момент (со страховочной копией): правки, сделанные, пока шла сеть, не теряются.
        val merged = store.mergeRemote(remote)
        if (merged != remote) drive.update(file, BookJson.encode(merged))
        return true
    }

    /** Следит за изменениями книги и через несколько секунд после последней отправляет её на Диск. */
    @OptIn(FlowPreview::class)
    fun startWatching() {
        watcher?.cancel()
        watcher = scope.launch {
            store.book.drop(1).debounce(8_000).collect { silent() }
        }
    }

    fun stopWatching() { watcher?.cancel(); watcher = null }

    fun reportError(message: String) { status.value = SyncStatus.Error(message) }

    /** Синхронизация без вопросов: работает, только если согласие уже дано. */
    suspend fun silent() {
        if (!settings.current.syncEnabled || store.blocked != null) return
        val access = authorize()
        if (access is Access.Granted) syncNow(access.token, access.account)
        else if (access is Access.Failed) status.value = SyncStatus.Error(access.message)
    }

    /** Убирает файл синхронизации с Диска (по просьбе пользователя). */
    suspend fun deleteCloudCopy(token: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val drive = DriveFiles(token)
            drive.find()?.let { drive.delete(it) }
            true
        } catch (e: Exception) {
            status.value = SyncStatus.Error(e.message ?: e.toString())
            false
        }
    }

    companion object {
        const val DRIVE_SCOPE = "https://www.googleapis.com/auth/drive.appdata"
    }
}

/** Минимальный клиент Drive REST для одного файла в `appDataFolder`; без сторонних библиотек. */
private class DriveFiles(private val token: String) {
    private val name = "hamyon.json"

    fun find(): String? {
        val q = URLEncoder.encode("name = '$name'", "UTF-8")
        // Если два телефона создали файл одновременно, все берут самый старый, и данные не расходятся.
        val body = request("GET", "https://www.googleapis.com/drive/v3/files?spaces=appDataFolder&q=$q&orderBy=createdTime&fields=files(id)", null, null)
        val match = Regex("\"id\"\\s*:\\s*\"([^\"]+)\"").find(body)
        return match?.groupValues?.get(1)
    }

    fun download(id: String): String = request("GET", "https://www.googleapis.com/drive/v3/files/$id?alt=media", null, null)

    fun create(content: String) {
        val boundary = "hamyon-" + System.nanoTime()
        val body = "--$boundary\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n" +
            "{\"name\":\"$name\",\"parents\":[\"appDataFolder\"]}\r\n" +
            "--$boundary\r\nContent-Type: application/json\r\n\r\n$content\r\n--$boundary--"
        request("POST", "https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart", body, "multipart/related; boundary=$boundary")
    }

    fun update(id: String, content: String) {
        request("PATCH", "https://www.googleapis.com/upload/drive/v3/files/$id?uploadType=media", content, "application/json")
    }

    fun delete(id: String) {
        request("DELETE", "https://www.googleapis.com/drive/v3/files/$id", null, null)
    }

    private fun request(method: String, url: String, body: String?, contentType: String?): String {
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = if (method == "PATCH") "POST" else method
            if (method == "PATCH") connection.setRequestProperty("X-HTTP-Method-Override", "PATCH")
            connection.setRequestProperty("Authorization", "Bearer $token")
            connection.connectTimeout = 15_000
            connection.readTimeout = 30_000
            if (body != null) {
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", contentType ?: "application/json")
                connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
            if (code !in 200..299) throw IOException("Google Диск: $code $text".take(300))
            return text
        } finally {
            connection.disconnect()
        }
    }
}
