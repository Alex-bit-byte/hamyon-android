package com.azizov.hamyon.system

import com.azizov.hamyon.data.Settings
import com.azizov.hamyon.ui.LocalContainer
import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.CoroutineWorker
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.azizov.hamyon.HamyonApp
import com.azizov.hamyon.R
import com.azizov.hamyon.data.SettingsRepository
import com.azizov.hamyon.logic.Book
import com.azizov.hamyon.logic.Language
import com.azizov.hamyon.logic.Notice
import com.azizov.hamyon.logic.NoticeKind
import com.azizov.hamyon.logic.NoticeTarget
import com.azizov.hamyon.logic.has
import com.azizov.hamyon.ui.format.MoneyFormat
import java.io.File
import java.time.Instant
import java.util.concurrent.TimeUnit

/** Текст уведомления по его виду и полям, из строковых ресурсов. */
fun noticeText(context: Context, notice: Notice, format: MoneyFormat = MoneyFormat()): Pair<String, String> {
    val context = context.localized()
    val amount = format.money(notice.amount, notice.currency, masked = false)
    return when (notice.kind) {
        NoticeKind.PaymentBefore, NoticeKind.PaymentDay -> {
            val action = context.getString(if (notice.auto) R.string.notice_auto_payment else R.string.notice_confirm_in_plans)
            context.getString(if (notice.kind == NoticeKind.PaymentBefore) R.string.notice_payment_before else R.string.notice_payment_day, notice.name) to
                context.getString(R.string.notice_payment_body, amount, action)
        }
        NoticeKind.LoanBefore, NoticeKind.LoanDay -> {
            val action = context.getString(if (notice.auto) R.string.notice_auto_loan else R.string.notice_confirm_in_plans)
            context.getString(if (notice.kind == NoticeKind.LoanBefore) R.string.notice_loan_before else R.string.notice_loan_day) to
                context.getString(R.string.notice_loan_body, notice.name, amount, action)
        }
        NoticeKind.DebtBefore, NoticeKind.DebtDay -> {
            val who = context.getString(if (notice.lent) R.string.notice_debt_lent else R.string.notice_debt_borrowed, notice.name, amount)
            context.getString(if (notice.kind == NoticeKind.DebtBefore) R.string.notice_debt_before else R.string.notice_debt_day) to who
        }
        NoticeKind.BudgetOver -> context.getString(R.string.notice_budget_over, notice.name) to
            context.getString(R.string.notice_budget_over_body, amount, format.money(notice.limit, notice.currency, masked = false))
        NoticeKind.BudgetWarn -> context.getString(R.string.notice_budget_warn, notice.name, notice.percent) to
            context.getString(R.string.notice_budget_warn_body, format.money(notice.limit - notice.amount, notice.currency, masked = false))
    }
}

object Notifier {
    private const val CHANNEL = "reminders"
    const val EXTRA_TARGET = "target"

    fun createChannel(context: Context) {
        val context = context.localized()
        if (Build.VERSION.SDK_INT >= 26) {
            val manager = context.getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(NotificationChannel(CHANNEL, context.getString(R.string.notif_channel), NotificationManager.IMPORTANCE_DEFAULT))
        }
    }

    private const val BANK_CHANNEL = "bank"

    /** Предложение записать платёж по банковскому сообщению; нажатие открывает форму записи с заполненными полями. */
    fun postSuggestion(context: Context, suggestion: com.azizov.hamyon.logic.PaymentSuggestion, baseCurrency: String) {
        val context = context.localized()
        if (!granted(context)) return
        if (Build.VERSION.SDK_INT >= 26) {
            context.getSystemService(NotificationManager::class.java)
                .createNotificationChannel(NotificationChannel(BANK_CHANNEL, context.getString(R.string.bank_channel), NotificationManager.IMPORTANCE_DEFAULT))
        }
        val amount = MoneyFormat().money(suggestion.amount, suggestion.currency ?: baseCurrency, masked = false)
        val title = context.getString(
            when (suggestion.kind) {
                com.azizov.hamyon.logic.PaymentKind.Expense -> R.string.bank_notice_expense
                com.azizov.hamyon.logic.PaymentKind.Income -> R.string.bank_notice_income
                com.azizov.hamyon.logic.PaymentKind.Transfer -> R.string.bank_notice_transfer
            },
            amount,
        )
        val body = listOfNotNull(
            com.azizov.hamyon.ui.format.suggestionWhen(context, suggestion),
            suggestion.payee.takeIf { it.isNotEmpty() },
            suggestion.cards.firstOrNull()?.let { if (it == com.azizov.hamyon.logic.BankParser.WALLET) context.getString(R.string.bank_wallet) else context.getString(R.string.bank_notice_card, it) },
        ).joinToString(" · ")
        val key = com.azizov.hamyon.logic.NoticeTarget.Suggestion(java.util.UUID.fromString(suggestion.id)).key
        val open = Intent(context, LauncherIcon.activity(context)).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_TARGET, key)
        }
        val pending = PendingIntent.getActivity(context, suggestion.id.hashCode(), open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        // «Отменить» убирает предложение совсем: из шторки и из списка в приложении.
        val dismiss = Intent(context, SuggestionActionReceiver::class.java).apply {
            action = SuggestionActionReceiver.ACTION_DISMISS
            putExtra(SuggestionActionReceiver.EXTRA_ID, suggestion.id)
        }
        val dismissPending = PendingIntent.getBroadcast(context, suggestion.id.hashCode() xor 0x5A5A, dismiss, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(context, BANK_CHANNEL)
            .setSmallIcon(android.R.drawable.ic_menu_add)
            .setContentTitle(title).setContentText(body.ifEmpty { null })
            .setContentIntent(pending).setAutoCancel(true)
            .addAction(0, context.getString(R.string.bank_action_record), pending)
            .addAction(0, context.getString(R.string.bank_action_cancel), dismissPending)
            .build()
        try {
            context.getSystemService(NotificationManager::class.java).notify(suggestion.id.hashCode(), notification)
        } catch (e: SecurityException) {
            // Разрешение отозвано между проверкой и показом.
        }
    }

    /** Убирает уведомление-предложение из шторки. */
    fun cancelSuggestion(context: Context, id: String) {
        context.getSystemService(NotificationManager::class.java).cancel(id.hashCode())
    }

    fun granted(context: Context): Boolean =
        Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    /** Показывает уведомление сразу, если разрешено. */
    fun post(context: Context, notice: Notice) {
        if (!granted(context)) return
        createChannel(context)
        val (title, body) = noticeText(context, notice)
        val open = Intent(context, LauncherIcon.activity(context)).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_TARGET, notice.targetKey)
        }
        val pending = PendingIntent.getActivity(context, notice.id.hashCode(), open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(title).setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .addExtras(android.os.Bundle().apply { putString(EXTRA_TARGET, notice.targetKey) })
            .setContentIntent(pending).setAutoCancel(true).build()
        try {
            context.getSystemService(NotificationManager::class.java).notify(notice.id.hashCode(), notification)
        } catch (e: SecurityException) {
            // Разрешение отозвано между проверкой и показом.
        }
    }

    /** Убирает из шторки напоминания о том, чего в книге больше нет. */
    fun removeOrphans(context: Context, book: Book) {
        val manager = context.getSystemService(NotificationManager::class.java)
        for (shown in manager.activeNotifications) {
            val target = shown.notification.extras.getString(EXTRA_TARGET)?.let(NoticeTarget::parse) ?: continue
            if (!book.has(target)) manager.cancel(shown.tag, shown.id)
        }
    }

    /** Раз в 15 минут проверяет, не пришло ли время напоминаний. Точные будильники не нужны. */
    fun schedule(context: Context) {
        val request = PeriodicWorkRequestBuilder<ReminderWorker>(15, TimeUnit.MINUTES).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork("reminders", ExistingPeriodicWorkPolicy.KEEP, request)
    }
}

/** Фоновая проверка: напоминания, чьё время настало, попадают в список и показываются как уведомления. */
class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val context = applicationContext
        // Книга уже в памяти приложения (оно запускается и для фоновой работы): файл заново не читается.
        val container = (context as? HamyonApp)?.container ?: return Result.success()
        // Новый день меняет остатки без всяких правок: виджеты пересчитываются.
        if (container.store.dayChanged()) refreshWidgets(context)
        val book = container.store.current
        if (!book.isSetUp) return Result.success()
        val settings = SettingsRepository.load(context)
        // Процесс мог подняться только ради этой проверки: язык берётся из настроек.
        Language.current = AppLocale.resolve(context, settings.language)
        val inbox = container.inbox
        val before = inbox.list.map { it.id }.toSet()
        inbox.sync(book, Instant.now(), settings.remindPayments, settings.remindDebts, settings.remindLoans)
        val posted = postedIds(context)
        for (notice in inbox.list) {
            if (notice.id !in before && notice.id !in posted) Notifier.post(context, notice)
            posted += notice.id
        }
        savePosted(context, posted)
        return Result.success()
    }

    private fun postedIds(context: Context): MutableSet<String> {
        val f = File(context.filesDir, "posted.txt")
        return if (f.exists()) f.readLines().toMutableSet() else mutableSetOf()
    }

    private fun savePosted(context: Context, ids: Set<String>) {
        com.azizov.hamyon.logic.writeAtomically(File(context.filesDir, "posted.txt"), ids.toList().takeLast(500).joinToString("\n"))
    }
}

/** Разрешение на уведомления (Android 13+). */
class NotificationPermission(val granted: Boolean, val request: () -> Unit)

@Composable
fun rememberNotificationPermission(): NotificationPermission {
    val context = LocalContext.current
    var granted by remember { mutableStateOf(Notifier.granted(context)) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    return NotificationPermission(granted) {
        if (Build.VERSION.SDK_INT >= 33 && !granted) launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
}

/** «Напоминать» у платежа или кредита включает и общие напоминания этого вида (и просит разрешение, если его нет). */
@Composable
fun rememberTurnOnReminders(): ((Settings) -> Settings) -> Unit {
    val container = LocalContainer.current
    val permission = rememberNotificationPermission()
    return { change ->
        container.settings.update(change)
        if (!permission.granted) permission.request()
    }
}

/** Кнопка «Отменить» в уведомлении-предложении: предложение удаляется, ничего не записывается. */
class SuggestionActionReceiver : android.content.BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_DISMISS) return
        val id = intent.getStringExtra(EXTRA_ID) ?: return
        (context.applicationContext as? HamyonApp)?.container?.dismissSuggestion(id) ?: Notifier.cancelSuggestion(context, id)
    }

    companion object {
        const val ACTION_DISMISS = "com.azizov.hamyon.SUGGESTION_DISMISS"
        const val EXTRA_ID = "suggestion"
    }
}
