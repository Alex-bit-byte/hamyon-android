package com.azizov.hamyon.system

import android.content.ComponentName
import android.content.Context
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationManagerCompat
import com.azizov.hamyon.HamyonApp
import com.azizov.hamyon.data.SettingsRepository
import com.azizov.hamyon.logic.BankParser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Замечает банковские сообщения среди уведомлений и предлагает записать платёж. Текст разбирается только здесь, на устройстве,
 * и нигде не сохраняется: остаётся разобранное предложение и отпечаток текста. Запись сама не создаётся.
 */
class BankNotificationService : NotificationListenerService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val extras = sbn.notification?.extras ?: return
        // Своё пробное уведомление из мастера настройки: проверяем, что служба его видит и разбирает; предложения не создаём.
        if (sbn.packageName == packageName) { BankSetup.onTestNotification(extras); return }
        if (sbn.isOngoing) return
        val text = listOf(
            extras.getCharSequence(android.app.Notification.EXTRA_TITLE),
            extras.getCharSequence(android.app.Notification.EXTRA_TEXT),
            extras.getCharSequence(android.app.Notification.EXTRA_BIG_TEXT),
            extras.getCharSequence(android.app.Notification.EXTRA_SUB_TEXT),
        ).mapNotNull { it?.toString()?.trim()?.takeIf { part -> part.isNotEmpty() } }.distinct().joinToString("\n")
        if (text.isEmpty()) return
        val pkg = sbn.packageName
        // Одинаковые по тексту пополнения без даты в разное время — разные платежи; повторная доставка того же уведомления даёт то же время.
        val postedAt = sbn.postTime
        scope.launch {
            val settings = SettingsRepository.load(applicationContext)
            if (!settings.bankReadEnabled) return@launch
            if (pkg in ALWAYS_BLOCKED || pkg in settings.bankBlocked.split(',')) return@launch
            val parsed = BankParser.parse(text) ?: return@launch
            val container = (application as HamyonApp).container
            val book = container.store.current
            if (!book.isSetUp) return@launch
            val suggestion = container.suggestions.add(parsed, BankParser.fingerprint(text + "|" + postedAt), pkg, book) ?: return@launch
            Notifier.postSuggestion(applicationContext, suggestion, book.baseCurrency)
        }
    }

    override fun onListenerConnected() { connected = true }

    override fun onListenerDisconnected() { connected = false }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        /** Подключена ли служба к системе сейчас: доступ выдан ещё не значит, что система её запустила (MIUI без автозапуска отказывает). */
        @Volatile var connected: Boolean = false

        /** Мессенджеры: в них люди пишут «списано 100 сом» друг другу, это не банк. */
        val ALWAYS_BLOCKED = setOf(
            "org.telegram.messenger", "org.telegram.messenger.web", "org.thunderdog.challegram",
            "com.whatsapp", "com.whatsapp.w4b", "com.viber.voip", "com.instagram.android",
            "com.facebook.orca", "com.facebook.katana", "com.vkontakte.android", "com.vk.im",
        )

        /** Выдан ли приложению особый доступ к уведомлениям. */
        fun accessGranted(context: Context): Boolean =
            NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)

        fun component(context: Context) = ComponentName(context, BankNotificationService::class.java)

        /**
         * После обновления приложения или усыпления службы (MIUI) система может не подключить её сама, хотя доступ выдан.
         * Просим подключиться заново: при каждом запуске приложения и при открытии экрана настройки.
         */
        fun ensureConnected(context: Context) {
            if (!accessGranted(context)) return
            try {
                requestRebind(component(context))
            } catch (e: Exception) {
                // Некоторые оболочки отказывают; тогда помогает выключить и включить доступ вручную.
            }
        }
    }
}
