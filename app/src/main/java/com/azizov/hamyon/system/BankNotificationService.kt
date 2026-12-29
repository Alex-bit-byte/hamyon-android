package com.azizov.hamyon.system

import android.content.ComponentName
import android.content.Context
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationManagerCompat
import com.azizov.hamyon.HamyonApp
import com.azizov.hamyon.data.SettingsRepository
import com.azizov.hamyon.logic.offer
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
        val pkg = sbn.packageName
        // Если уведомление несёт отдельные сообщения (SMS-приложения группируют их), каждое разбирается само по своему тексту
        // и времени: одно и то же сообщение, показанное снова при обновлении уведомления, не даёт второго предложения,
        // а две покупки с одинаковой суммой дают два предложения.
        val items = messagesOf(extras).ifEmpty {
            val joined = listOf(
                extras.getCharSequence(android.app.Notification.EXTRA_TITLE),
                extras.getCharSequence(android.app.Notification.EXTRA_TEXT),
                extras.getCharSequence(android.app.Notification.EXTRA_BIG_TEXT),
                extras.getCharSequence(android.app.Notification.EXTRA_SUB_TEXT),
            ).mapNotNull { it?.toString()?.trim()?.takeIf { part -> part.isNotEmpty() } }.distinct().joinToString("\n")
            // Без отдельных сообщений отпечаток включает время показа уведомления: одинаковые по тексту сообщения в разное время разные.
            if (joined.isEmpty()) emptyList() else listOf(Item(joined, sbn.postTime))
        }
        if (items.isEmpty()) return
        scope.launch {
            val settings = SettingsRepository.load(applicationContext)
            if (!settings.bankReadEnabled) return@launch
            // Служба может подняться раньше приложения: язык уведомления берётся из настроек.
            com.azizov.hamyon.logic.Language.current = AppLocale.resolve(applicationContext, settings.language)
            val allowed = com.azizov.hamyon.logic.BankSources.allowed(
                pkg, defaultSmsApp(applicationContext), com.azizov.hamyon.logic.BankSources.parse(settings.bankSources),
                settings.bankReadAll, testBuild = com.azizov.hamyon.BuildConfig.DEBUG || com.azizov.hamyon.BuildConfig.TEST_PLUS,
            )
            if (!allowed) return@launch
            val container = (application as HamyonApp).container
            for (item in items) {
                val book = container.store.current
                if (!book.isSetUp) return@launch
                val suggestion = container.suggestions.offer(
                    item.text, java.time.Instant.ofEpochMilli(item.time), pkg, book,
                    runCatching { java.time.ZoneId.of(settings.bankZone) }.getOrNull(),
                ) ?: continue
                Notifier.postSuggestion(applicationContext, suggestion, book.baseCurrency)
            }
        }
    }

    private class Item(val text: String, val time: Long)

    /** Отдельные сообщения уведомления (стиль «переписка»): текст и время каждого. Пусто, если уведомление так не устроено. */
    @Suppress("DEPRECATION")
    private fun messagesOf(extras: android.os.Bundle): List<Item> {
        val raw = extras.getParcelableArray(android.app.Notification.EXTRA_MESSAGES) ?: return emptyList()
        return raw.mapNotNull { parcel ->
            val bundle = parcel as? android.os.Bundle ?: return@mapNotNull null
            val text = bundle.getCharSequence("text")?.toString()?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
            Item(text, bundle.getLong("time", 0L))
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

        /** SMS-приложение телефона по умолчанию (его уведомления читаются без выбора). */
        fun defaultSmsApp(context: Context): String? =
            try { android.provider.Telephony.Sms.getDefaultSmsPackage(context) } catch (e: Exception) { null }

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
