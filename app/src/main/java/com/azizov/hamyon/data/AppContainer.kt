package com.azizov.hamyon.data

import android.content.Context
import android.os.Build
import com.azizov.hamyon.logic.AppLanguage
import com.azizov.hamyon.logic.AppearanceMode
import com.azizov.hamyon.logic.Cloud
import com.azizov.hamyon.logic.CloudProblem
import com.azizov.hamyon.logic.CloudSync
import com.azizov.hamyon.logic.Entitlements
import com.azizov.hamyon.logic.FormGate
import com.azizov.hamyon.logic.GoogleAccount
import com.azizov.hamyon.logic.GoogleDrive
import com.azizov.hamyon.logic.Guide
import com.azizov.hamyon.logic.GuideStorage
import com.azizov.hamyon.logic.HomeChart
import com.azizov.hamyon.logic.Language
import com.azizov.hamyon.logic.SyncProblem
import com.azizov.hamyon.logic.ThemeColor
import com.azizov.hamyon.logic.translateStartingNames
import com.azizov.hamyon.system.AppLocale
import com.azizov.hamyon.system.FileSafe
import com.azizov.hamyon.system.KnownLogin
import com.azizov.hamyon.system.PlayGoogleTokens
import com.azizov.hamyon.system.SignInBridge
import com.azizov.hamyon.system.UrlDriveHttp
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

    /** Открытые формы: пока есть хоть одна, чужие правки в книгу не вливаются. */
    val formGate = FormGate()

    /** Через него вход просит экран показать страницы Google. */
    val signInBridge = SignInBridge()

    /** Обмен книгой через Google Диск пользователя; последний общий файл лежит в `sync/google.json`. */
    val sync: CloudSync = File(context.filesDir, "sync").let { folder ->
        val web = UrlDriveHttp()
        val account = GoogleAccount(PlayGoogleTokens(appContext), web, FileSafe(File(folder, "google-account.json")))
        CloudSync(store, mapOf(Cloud.Google to GoogleDrive(account, web)), folder, scope, photos, formGate)
    }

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

    /** После новой записи пора попросить оценку; ждёт, пока на экране ничего не мешает. */
    val reviewWanted = kotlinx.coroutines.flow.MutableStateFlow(false)

    /** Заблокировано ли приложение (вход по отпечатку, лицу или коду устройства). */
    val locked = kotlinx.coroutines.flow.MutableStateFlow(false)
    /** Вход открылся без проверки (на телефоне нет кода): null — ещё не случалось, true — сообщение на экране, false — уже показано. */
    val openedWithoutCheck = kotlinx.coroutines.flow.MutableStateFlow<Boolean?>(null)

    /** Процесс только что запущен, экран ещё не открывался. Восстановленный после выгрузки экран тоже просит вход. */
    @Volatile var freshProcess = true

    /** Выбор языка в приложении: сразу на экранах, в уведомлениях и виджетах, без перезапуска. */
    fun speak(language: AppLanguage) {
        AppLocale.tellSystem(appContext, language.code)
        settings.update { it.copy(language = language.code, languageSynced = true) }
        onLanguageChanged()
    }

    /** Сводит выбор языка в приложении и на системной странице (Android 13+). */
    fun syncLanguage() {
        if (settings.settings.value == null) return
        val before = Language.current
        val saved = settings.current.language
        val system = AppLocale.systemChoice(appContext)
        when {
            system != null -> if (saved != system.code || !settings.current.languageSynced) {
                settings.update { it.copy(language = system.code, languageSynced = true) }
            }
            // Выбор в приложении был передан системе, а теперь там «по умолчанию»: следуем за телефоном.
            saved.isNotEmpty() && settings.current.languageSynced && Build.VERSION.SDK_INT >= 33 ->
                settings.update { it.copy(language = "", languageSynced = false) }
            saved.isNotEmpty() && Build.VERSION.SDK_INT >= 33 -> {
                AppLocale.tellSystem(appContext, saved)
                settings.update { it.copy(languageSynced = true) }
            }
        }
        Language.current = AppLocale.resolve(appContext, settings.current.language)
        if (before != Language.current) onLanguageChanged()
    }

    /** Тексты, которые уже отданы системе, переписываются на новый язык. */
    private fun onLanguageChanged() {
        // Названия, которые дало само приложение, следуют за языком (`Store.speak` на iPhone).
        if (store.current.isSetUp) store.update { it.translateStartingNames() }
        Notifier.createChannel(appContext)
        scope.launch { com.azizov.hamyon.system.refreshWidgets(appContext) }
    }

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
        scope.launch {
            settings.settings.first { it != null }
            // Не когда файл не прочитался: это старый пользователь, его напоминания терять нельзя.
            if (store.blocked == null && store.loadProblem == null) settings.update { it.settleReminders(store.current.isSetUp) }
            // Прогноз стал страницей карусели: набор, выбранный раньше, получает его один раз.
            if (!settings.current.forecastPageAdded) settings.update { saved ->
                saved.copy(
                    homeCharts = saved.homeCharts?.let { HomeChart.addingForecast(HomeChart.parse(it)).map { chart -> chart.name } },
                    forecastPageAdded = true,
                )
            }
            guide.reload()
            settings.update { it.settleLanguage(store.current.isSetUp, chosen = AppLocale.systemChoice(appContext) != null) }
            syncLanguage()
            // Канал уведомлений создан до чтения настроек: имя канала на выбранном языке.
            Notifier.createChannel(appContext)
            // Синхронизация прежней версии переходит в новый вход без вопросов; не вышло — попробуем в другой раз.
            val s = settings.current
            if (s.syncEnabled) {
                if (!sync.isOn && s.syncAccount.isNotEmpty()) sync.signIn(Cloud.Google, KnownLogin(s.syncAccount))
                // Без связи пробуем снова при следующем запуске; иначе не входим за человека ещё раз.
                val offline = sync.state.value.problem == SyncProblem.Failed(CloudProblem.Offline)
                if (sync.isOn || !offline) settings.update { it.copy(syncEnabled = false) }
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
        com.azizov.hamyon.system.MidnightWorker.schedule(context)
    }
}
