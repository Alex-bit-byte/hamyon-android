package com.azizov.hamyon.system

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.azizov.hamyon.HamyonApp
import com.azizov.hamyon.logic.AppCalendar
import com.azizov.hamyon.logic.startOfDay
import java.time.Duration
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.concurrent.TimeUnit

/**
 * В полночь виджеты переворачивают день сами: траты за день обнуляются, сроки платежей подходят. Без точных
 * будильников — система может отложить проверку, пока телефон спит.
 */
class MidnightWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext
        (app as? HamyonApp)?.container?.store?.dayChanged()
        refreshWidgets(app)
        // Следующая полночь встаёт в очередь за этой работой: замена отменила бы саму себя.
        schedule(app, ExistingWorkPolicy.APPEND_OR_REPLACE)
        return Result.success()
    }

    companion object {
        fun schedule(context: Context, policy: ExistingWorkPolicy = ExistingWorkPolicy.KEEP) {
            val now = Instant.now()
            val midnight = AppCalendar.current.plus(now.startOfDay, 1, ChronoUnit.DAYS)
            val request = OneTimeWorkRequestBuilder<MidnightWorker>()
                // Минута запаса: ровно в полночь часы могли бы ещё показывать прошлый день.
                .setInitialDelay(Duration.between(now, midnight).seconds + 60, TimeUnit.SECONDS)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork("midnight", policy, request)
        }
    }
}
