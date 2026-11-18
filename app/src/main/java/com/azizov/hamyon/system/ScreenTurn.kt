package com.azizov.hamyon.system

import android.app.Activity
import android.content.pm.ActivityInfo
import android.content.res.Configuration

/**
 * Поворот всего экрана вручную, чтобы обзор года показал таблицу, не поворачивая телефон
 * (на iPhone это `ScreenTurn`). Приложение всегда вертикальное; горизонтальным оно становится только по этой кнопке, выход со страницы возвращает вертикальное положение.
 */
object ScreenTurn {
    fun isLandscape(activity: Activity): Boolean =
        activity.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    fun turn(activity: Activity) {
        activity.requestedOrientation =
            if (isLandscape(activity)) ActivityInfo.SCREEN_ORIENTATION_PORTRAIT else ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
    }

    /** Возвращает вертикальное положение: приложение само не поворачивается за датчиком, только по кнопке. */
    fun release(activity: Activity) {
        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
    }
}
