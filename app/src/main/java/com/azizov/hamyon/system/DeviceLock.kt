package com.azizov.hamyon.system

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

private const val AUTHENTICATORS = BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL

/** Есть ли на устройстве то, чем можно подтвердить вход: отпечаток, лицо или код блокировки экрана. */
fun deviceHasLock(context: Context): Boolean =
    BiometricManager.from(context).canAuthenticate(AUTHENTICATORS) == BiometricManager.BIOMETRIC_SUCCESS

/**
 * Код блокировки снят с телефона: спрашивать нечего, а владелец должен попасть внутрь.
 * Временный сбой датчика сюда не относится, поэтому смотрим на сам код, а не на `deviceHasLock`.
 */
fun nothingToCheck(context: Context): Boolean =
    context.getSystemService(android.app.KeyguardManager::class.java)?.isDeviceSecure == false

/** Просит подтвердить вход; `onSuccess` вызывается, если пользователь подтвердил. */
fun promptUnlock(activity: FragmentActivity, title: String, onSuccess: () -> Unit) {
    val prompt = BiometricPrompt(
        activity, ContextCompat.getMainExecutor(activity),
        object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = onSuccess()
        },
    )
    val info = BiometricPrompt.PromptInfo.Builder().setTitle(title).setAllowedAuthenticators(AUTHENTICATORS).build()
    prompt.authenticate(info)
}
