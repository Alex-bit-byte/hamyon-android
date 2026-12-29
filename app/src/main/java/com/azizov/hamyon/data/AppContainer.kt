package com.azizov.hamyon.data

import android.content.Context
import com.azizov.hamyon.logic.AppearanceMode
import com.azizov.hamyon.logic.Entitlements
import com.azizov.hamyon.logic.Guide
import com.azizov.hamyon.logic.GuideStorage
import com.azizov.hamyon.logic.HomeChart
import com.azizov.hamyon.logic.ThemeColor
import com.azizov.hamyon.logic.Reminders
import com.azizov.hamyon.system.BillingManager
import com.azizov.hamyon.system.Notifier
import com.azizov.hamyon.ui.format.MoneyFormat
import com.azizov.hamyon.logic.NoticeInbox
import com.azizov.hamyon.logic.NoticeStorage
import com.azizov.hamyon.logic.Store
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Всё, что живёт, пока живёт приложение: книга, настройки, уведомления, права. Создаётся один раз в `HamyonApp`. */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val settings = SettingsRepository(context, scope)

    val photos = PhotoRepository(File(context.filesDir, "photos"))

    val store: Store = Store(File(context.filesDir, "hamyon.json"), photos = photos, background = true)

    val inbox = NoticeInbox(object : NoticeStorage {
        private val file = File(context.filesDir, "inbox.json")
        override fun load(): String? = if (file.exists()) file.readText() else null
        override fun save(text: String) = com.azizov.hamyon.logic.writeAtomically(file, text)
    })

    /** Предложения записей по банковским сообщениям, ещё не записанные. */
    val suggestions = com.azizov.hamyon.logic.SuggestionInbox(object : NoticeStorage {
        private val file = File(context.filesDir, "suggestions.json")
        override fun load(): String? = if (file.exists()) file.readText() else null
        override fun save(text: String) = com.azizov.hamyon.logic.writeAtomically(file, text)
    })

    /** Предложение записи решено (записано или отменено): оно уходит из списка и из шторки уведомлений. */
    fun dismissSuggestion(id: String) {
        suggestions.remove(id)
        Notifier.cancelSuggestion(appContext, id)
    }

    fun dismissAllSuggestions() {
        suggestions.list.forEach { Notifier.cancelSuggestion(appContext, it.id) }
        suggestions.clear()
    }

    /** Права: решает, что разрешено. Экраны спрашивают у него, а не «куплено ли». */
    val entitlements = Entitlements()

    /** Синхронизация через Google Диск. */
    val sync = com.azizov.hamyon.system.DriveSync(context, store, settings, scope)

    /** Покупка подписки через Google Play. */
    val billing = BillingManager(context) { purchased -> settings.update { it.copy(plusPurchased = purchased) } }

    /** Гид по приложению. Что осталось показать, хранится в настройках этого устройства. */
    val guide = Guide(object : GuideStorage {
        override fun tours() = settings.current.guideTours
        override fun tips() = settings.current.guideTips
        override fun save(tours: List<String>, tips: List<String>) = settings.update { it.copy(guideTours = tours, guideTips = tips) }
    })

    /** «Стереть всё»: книга и то, что настроено под неё, — приложение начинается как на новом телефоне. */
    fun eraseAll() {
        store.eraseAll()
        settings.update { it.withoutReminders().copy(themeColor = ThemeColor.Teal, appearance = AppearanceMode.System, introSeen = false) }
        guide.reset()
    }

    /** Куда перейти по нажатию на уведомление (ключ цели), пока экран не обработал. */
    val pendingTarget = kotlinx.coroutines.flow.MutableStateFlow<String?>(null)

    /** Что попросил виджет на рабочем столе, пока экран это не открыл. */
    val pendingWidget = kotlinx.coroutines.flow.MutableStateFlow<com.azizov.hamyon.system.WidgetRequest?>(null)

    /** Заблокировано ли приложение (вход по отпечатку, лицу или коду устройства). */
    val locked = kotlinx.coroutines.flow.MutableStateFlow(false)

    /** Процесс только что запущен, экран ещё не открывался. Восстановленный после выгрузки экран тоже просит вход. */
    @Volatile var freshProcess = true

    init {
        // Бюджеты, которые изменение подвело к порогу или за лимит, сообщают о себе сразу.
        store.onChange = { old, new ->
            // Сразу: после сброса приложение могут закрыть раньше следующей проверки напоминаний.
            if (old.planned != new.planned || old.debts != new.debts || old.budgets != new.budgets || old.loans != new.loans) {
                inbox.removeOrphans(new)
                Notifier.removeOrphans(context, new)
            }
            if (settings.current.remindBudgets) {
                val alerts = Reminders.budgetAlerts(old, new)
                if (alerts.isNotEmpty()) {
                    inbox.add(alerts)
                    alerts.forEach { Notifier.post(context, it) }
                }
            }
        }
        // Если синхронизация была включена, она продолжается после запуска.
        scope.launch {
            settings.settings.first { it != null }
            settings.update { it.settleReminders(store.current.isSetUp) }
            // Прогноз стал страницей карусели: набор, выбранный раньше, получает его один раз.
            if (!settings.current.forecastPageAdded) settings.update { saved ->
                saved.copy(
                    homeCharts = saved.homeCharts?.let { HomeChart.addingForecast(HomeChart.parse(it)).map { chart -> chart.name } },
                    forecastPageAdded = true,
                )
            }
            guide.reload()
            val s = settings.current
            if (s.syncEnabled) {
                sync.startWatching()
                sync.silent()
            }
        }
        // Виджет на рабочем столе следует за записями и настройками (тема, скрытые суммы).
        scope.launch {
            var started = false
            kotlinx.coroutines.flow.combine(store.book, settings.settings) { book, s -> book to s }.collectLatest {
                // Первая перерисовка ждёт дольше, чтобы не мешать запуску приложения.
                kotlinx.coroutines.delay(if (started) 300 else 2500)
                started = true
                com.azizov.hamyon.system.refreshWidgets(appContext)
            }
        }
        Notifier.createChannel(context)
        Notifier.schedule(context)
    }
}
