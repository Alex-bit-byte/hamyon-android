package com.azizov.hamyon.system

import android.app.Activity
import android.content.pm.ActivityInfo
import android.content.res.Configuration

/**
 * Поворот всего экрана вручную, чтобы обзор года показал таблицу, не поворачивая телефон
 * (на iPhone это `ScreenTurn`). Выход со страницы возвращает вертикальное положение.
 */
object ScreenTurn {
    fun isLandscape(activity: Activity): Boolean =
        activity.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    fun turn(activity: Activity) {
        activity.requestedOrientation =
            if (isLandscape(activity)) ActivityInfo.SCREEN_ORIENTATION_PORTRAIT else ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
    }

    /** Снимает принудительное положение: экран снова следует за датчиком и настройками системы. */
    fun release(activity: Activity) {
        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    }
}
