package com.azizov.hamyon.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.azizov.hamyon.BuildConfig
import com.azizov.hamyon.data.AppContainer
import com.azizov.hamyon.ui.LocalContainer
import com.google.android.play.core.review.ReviewManagerFactory
import java.time.Instant
import kotlinx.coroutines.delay

/** Новая запись сохранена руками: третья и дальше могут привести к окну оценки. */
internal fun AppContainer.recordedByHand() {
    settings.update { it.copy(review = it.review.copy(records = it.review.records + 1)) }
    reviewWanted.value = settings.current.review.isDue(Instant.now(), BuildConfig.VERSION_NAME)
}

internal fun AppContainer.reviewAsked() {
    settings.update { it.copy(review = it.review.copy(askedAt = Instant.now(), askedVersion = BuildConfig.VERSION_NAME)) }
}

/**
 * Окно Google Play со звёздами. Своего окна и вопроса перед ним быть не должно: это против правил Google.
 * Показать его или нет, решает Play и не сообщает об этом; в сборке не из Play окна нет.
 */
@Composable
fun ReviewPrompt() {
    val container = LocalContainer.current
    val activity = LocalActivity.current ?: return
    val wanted by container.reviewWanted.collectAsStateWithLifecycle()
    LaunchedEffect(wanted) {
        if (!wanted) return@LaunchedEffect
        // Сначала уезжает форма. Если за это время открыли что-то ещё, хватит и следующей записи.
        delay(1200)
        container.reviewWanted.value = false
        val manager = ReviewManagerFactory.create(activity)
        manager.requestReviewFlow().addOnCompleteListener { request ->
            if (!request.isSuccessful) {
                Log.i("ReviewPrompt", "Google Play не дал окно оценки", request.exception)
                return@addOnCompleteListener
            }
            if (activity.isFinishing || activity.isDestroyed) return@addOnCompleteListener
            container.reviewAsked()
            manager.launchReviewFlow(activity, request.result)
        }
    }
}

/** Страница приложения в магазине. Кнопкой вызывать окно со звёздами нельзя: Play может его не показать. */
internal fun openStorePage(context: Context) {
    fun open(url: String) = runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }.isSuccess
    val id = context.packageName
    if (!open("market://details?id=$id")) open("https://play.google.com/store/apps/details?id=$id")
}
