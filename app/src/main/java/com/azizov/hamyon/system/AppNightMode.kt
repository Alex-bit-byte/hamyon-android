package com.azizov.hamyon.system

import android.app.UiModeManager
import android.content.Context
import android.os.Build
import com.azizov.hamyon.logic.AppearanceMode

/**
 * Сообщает системе тему приложения (Android 12+): тогда и системная заставка до первого кадра идёт в этой теме,
 * а не в теме телефона. Система запоминает выбор для следующих запусков.
 */
fun applyAppNightMode(context: Context, appearance: AppearanceMode) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    context.getSystemService(UiModeManager::class.java).setApplicationNightMode(
        when (appearance) {
            AppearanceMode.Dark, AppearanceMode.Black -> UiModeManager.MODE_NIGHT_YES
            AppearanceMode.Light -> UiModeManager.MODE_NIGHT_NO
            else -> UiModeManager.MODE_NIGHT_AUTO
        },
    )
}
