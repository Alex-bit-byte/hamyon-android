package com.azizov.hamyon.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.azizov.hamyon.logic.AppearanceMode
import com.azizov.hamyon.logic.Language
import com.azizov.hamyon.system.AppLocale
import com.azizov.hamyon.logic.PeriodMode
import com.azizov.hamyon.logic.ReviewMoment
import com.azizov.hamyon.logic.ThemeColor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private val Context.dataStore by preferencesDataStore("hamyon_settings")

/** Настройки, что хранятся на устройстве вне книги (reference/ios-model/AppSettings.swift). */
data class Settings(
    /** Показывать копейки: «1 500,50». Выключено — суммы округляются до целых. */
    val showDecimals: Boolean = true,
    /** Период, с которым открываются статистика и записи. */
    val statisticsPeriod: PeriodMode = PeriodMode.Month,
    val recordsPeriod: PeriodMode = PeriodMode.Month,
    /** Просить отпечаток, лицо или код устройства при открытии. */
    val requireUnlock: Boolean = false,
    /** Порядок плиток вкладки «Планы» (названия разделов); недостающие идут последними. */
    val planningOrder: List<String> = emptyList(),
    val planningAsList: Boolean = false,
    val spendingAsGrid: Boolean = false,
    val themeColor: ThemeColor = ThemeColor.Teal,
    val appearance: AppearanceMode = AppearanceMode.System,
    /** «Скрыть суммы»: все суммы на экране — точки. */
    val hideAmounts: Boolean = false,
    /** Напоминания выключены, пока пользователь не согласится (предложение после выбора валюты). */
    val remindPayments: Boolean = false,
    val remindDebts: Boolean = false,
    val remindBudgets: Boolean = false,
    val remindLoans: Boolean = false,
    /** Ответил ли пользователь на предложение уведомлений; null — сборка с предложением ещё не запускалась (см. [settleReminders]). */
    val remindersOffered: Boolean? = null,
    /** В сборках для проверки: подписка включена переключателем. */
    val debugPlus: Boolean = false,
    /** Приветственные страницы уже показаны; после «Стереть всё» показываются снова. */
    val introSeen: Boolean = false,
    /** Читать банковские уведомления и предлагать записи (нужен особый доступ к уведомлениям). */
    val bankReadEnabled: Boolean = false,
    /** Приложения (кроме SMS-приложения телефона), уведомления которых читаются: пакеты через запятую. */
    val bankSources: String = "",
    /** Читать уведомления всех приложений, кроме мессенджеров. */
    val bankReadAll: Boolean = false,
    /** Часовой пояс, в котором банк пишет время в SMS (например Asia/Dushanbe); пусто — как на телефоне. */
    val bankZone: String = "",
    /** Автозапуск у производителя включён вручную (программно его не проверить). */
    val bankAutostartDone: Boolean = false,
    /** Какая карта к какому счёту: «1234=ID;5678=ID». Запоминается, когда пользователь записывает платёж. */
    val cardAccounts: String = "",
    /** Свои названия списков покупок, свежие впереди: подсказки при создании нового. */
    val shoppingNames: List<String> = emptyList(),
    /** Подписка куплена в Google Play (последнее известное состояние, чтобы работало и без сети). */
    val plusPurchased: Boolean = false,
    /** Синхронизация через Google Диск включена. */
    val syncEnabled: Boolean = false,
    /** Когда последний раз синхронизировались (миллисекунды); 0 — ни разу. */
    val lastSyncAt: Long = 0,
    /** Адрес аккаунта Google, с которым идёт синхронизация. */
    val syncAccount: String = "",
    /** Кнопки быстрого доступа через запятую (см. QuickActions); пусто — рекомендуемые. */
    val quickActions: String = "",
    /** Язык интерфейса («ru», «en»); пусто — ещё не выбран, берётся по языкам телефона. */
    val language: String = "",
    /** Выбор языка передан в системные настройки приложения (Android 13+): пустой системный после этого значит «как в системе». */
    val languageSynced: Boolean = false,
    /** Один раз решено, оставить ли русский тем, у кого книга появилась до выбора языка. */
    val languageAsked: Boolean = false,
    /** Страницы карусели на главной по порядку (имена `HomeChart`); null — обычный набор. */
    val homeCharts: List<String>? = null,
    /** «К концу месяца» уже добавлена в набор, сохранённый до её появления. */
    val forecastPageAdded: Boolean = false,
    /** Страница карусели, на которой остановились. */
    val homeChart: String = "",
    /** Счета на главной свёрнуты в плашку. */
    val accountsFolded: Boolean = false,
    /** Место блока «Частые траты» среди блоков главной; отрицательное — блок убран (как `frequentPlace` на iPhone). */
    val frequentPlace: Int = 0,
    /** Части гида и разовые подсказки, которые ещё предстоит показать (имена `GuideTour`, `GuideTip`). */
    val guideTours: List<String> = emptyList(),
    val guideTips: List<String> = emptyList(),
    /** Версия, о которой пользователь уже знает (окно «Что нового»); пусто — окна ещё не было. */
    val lastVersion: String = "",
    /** Когда просить оценку в Google Play. */
    val review: ReviewMoment = ReviewMoment(),
) {
    /**
     * Первый запуск сборки с предложением уведомлений. Раньше платежи и кредиты напоминали сразу: у кого книга уже есть,
     * всё остаётся как было и предложения нет; новый пользователь начинает с выключенных и увидит предложение.
     */
    fun settleReminders(isSetUp: Boolean): Settings = when {
        remindersOffered != null -> this
        isSetUp -> copy(remindersOffered = true)
        else -> withoutReminders()
    }

    /**
     * До появления выбора языка приложение на любом телефоне было русским: кто уже пользуется, так и остаётся
     * (как `keepRussianForOldUsers` на iPhone). [chosen] — язык уже выбран в системе или в приложении.
     */
    fun settleLanguage(isSetUp: Boolean, chosen: Boolean): Settings = when {
        languageAsked -> this
        isSetUp && !chosen && language.isEmpty() -> copy(languageAsked = true, language = "ru")
        else -> copy(languageAsked = true)
    }

    /** Как на новом телефоне: всё выключено, предложение впереди (и после «Стереть всё»). */
    fun withoutReminders(): Settings =
        copy(remindPayments = false, remindDebts = false, remindBudgets = false, remindLoans = false, remindersOffered = false)

    fun withAllReminders(): Settings =
        copy(remindPayments = true, remindDebts = true, remindBudgets = true, remindLoans = true)
}

private object Keys {
    val decimals = booleanPreferencesKey("showDecimals")
    val statsPeriod = stringPreferencesKey("statsPeriod")
    val recordsPeriod = stringPreferencesKey("recordsPeriod")
    val unlock = booleanPreferencesKey("requireUnlock")
    val order = stringPreferencesKey("planningOrder")
    val asList = booleanPreferencesKey("planningAsList")
    val grid = booleanPreferencesKey("spendingAsGrid")
    val color = stringPreferencesKey("themeColor")
    val appearance = stringPreferencesKey("appearance")
    val hide = booleanPreferencesKey("hideAmounts")
    val remindPayments = booleanPreferencesKey("remindPayments")
    val remindDebts = booleanPreferencesKey("remindDebts")
    val remindBudgets = booleanPreferencesKey("remindBudgets")
    val remindLoans = booleanPreferencesKey("remindLoans")
    val plus = booleanPreferencesKey("debugPlus")
    val introSeen = booleanPreferencesKey("introSeen")
    val lastVersion = stringPreferencesKey("lastVersion")
    val bankRead = booleanPreferencesKey("bankReadEnabled")
    val bankSources = stringPreferencesKey("bankSources")
    val bankReadAll = booleanPreferencesKey("bankReadAll")
    val bankZone = stringPreferencesKey("bankZone")
    val bankAutostart = booleanPreferencesKey("bankAutostartDone")
    val cardAccounts = stringPreferencesKey("cardAccounts")
    val shoppingNames = stringPreferencesKey("shoppingNames")
    val purchased = booleanPreferencesKey("plusPurchased")
    val syncEnabled = booleanPreferencesKey("syncEnabled")
    val lastSync = androidx.datastore.preferences.core.longPreferencesKey("lastSyncAt")
    val syncAccount = stringPreferencesKey("syncAccount")
    val quickActions = stringPreferencesKey("quickActions")
    val offered = booleanPreferencesKey("remindersOffered")
    val language = stringPreferencesKey("language")
    val languageSynced = booleanPreferencesKey("languageSynced")
    val languageAsked = booleanPreferencesKey("languageAsked")
    val homeCharts = stringPreferencesKey("homeCharts")
    val forecastPage = booleanPreferencesKey("forecastPageAdded")
    val homeChart = stringPreferencesKey("homeChart")
    val accountsFolded = booleanPreferencesKey("accountsFolded")
    val frequentPlace = androidx.datastore.preferences.core.intPreferencesKey("frequentPlace")
    val guideTours = stringPreferencesKey("guideTours")
    val guideTips = stringPreferencesKey("guideTips")
    val reviewRecords = androidx.datastore.preferences.core.intPreferencesKey("reviewRecords")
    val reviewAsked = androidx.datastore.preferences.core.longPreferencesKey("reviewAsked")
    val reviewVersion = stringPreferencesKey("reviewVersion")
}

class SettingsRepository(private val context: Context, private val scope: CoroutineScope) {
    companion object {
        /** Читает настройки один раз (для фоновой работы, где репозитория нет). */
        suspend fun load(context: Context): Settings =
            read(context.dataStore.data.first()).also { Language.current = AppLocale.resolve(context, it.language) }

        private inline fun <reified E : Enum<E>> Preferences.enumOf(key: Preferences.Key<String>, default: E): E =
            this[key]?.let { name -> enumValues<E>().firstOrNull { it.name == name } } ?: default

        private fun list(text: String): List<String> = text.split(",").filter { it.isNotEmpty() }

        private fun read(p: Preferences): Settings {
            val d = Settings()
            return Settings(
                showDecimals = p[Keys.decimals] ?: d.showDecimals,
                statisticsPeriod = p.enumOf(Keys.statsPeriod, d.statisticsPeriod),
                recordsPeriod = p.enumOf(Keys.recordsPeriod, d.recordsPeriod),
                requireUnlock = p[Keys.unlock] ?: d.requireUnlock,
                planningOrder = p[Keys.order]?.split(",")?.filter { it.isNotEmpty() } ?: d.planningOrder,
                planningAsList = p[Keys.asList] ?: d.planningAsList,
                spendingAsGrid = p[Keys.grid] ?: d.spendingAsGrid,
                themeColor = p.enumOf(Keys.color, d.themeColor),
                appearance = p.enumOf(Keys.appearance, d.appearance),
                hideAmounts = p[Keys.hide] ?: d.hideAmounts,
                remindPayments = p[Keys.remindPayments] ?: (p[Keys.offered] == null),
                remindDebts = p[Keys.remindDebts] ?: d.remindDebts,
                remindBudgets = p[Keys.remindBudgets] ?: d.remindBudgets,
                remindLoans = p[Keys.remindLoans] ?: (p[Keys.offered] == null),
                debugPlus = p[Keys.plus] ?: d.debugPlus,
                introSeen = p[Keys.introSeen] ?: d.introSeen,
                lastVersion = p[Keys.lastVersion] ?: d.lastVersion,
                bankReadEnabled = p[Keys.bankRead] ?: d.bankReadEnabled,
                bankSources = p[Keys.bankSources] ?: d.bankSources,
                bankReadAll = p[Keys.bankReadAll] ?: d.bankReadAll,
                bankZone = p[Keys.bankZone] ?: d.bankZone,
                bankAutostartDone = p[Keys.bankAutostart] ?: d.bankAutostartDone,
                cardAccounts = p[Keys.cardAccounts] ?: d.cardAccounts,
                shoppingNames = p[Keys.shoppingNames]?.split("\n")?.filter { it.isNotEmpty() } ?: d.shoppingNames,
                plusPurchased = p[Keys.purchased] ?: d.plusPurchased,
                syncEnabled = p[Keys.syncEnabled] ?: d.syncEnabled,
                lastSyncAt = p[Keys.lastSync] ?: d.lastSyncAt,
                syncAccount = p[Keys.syncAccount] ?: d.syncAccount,
                quickActions = p[Keys.quickActions] ?: d.quickActions,
                remindersOffered = p[Keys.offered],
                language = p[Keys.language] ?: d.language,
                languageSynced = p[Keys.languageSynced] ?: d.languageSynced,
                languageAsked = p[Keys.languageAsked] ?: d.languageAsked,
                homeCharts = p[Keys.homeCharts]?.let(::list),
                forecastPageAdded = p[Keys.forecastPage] ?: d.forecastPageAdded,
                homeChart = p[Keys.homeChart] ?: d.homeChart,
                accountsFolded = p[Keys.accountsFolded] ?: d.accountsFolded,
                frequentPlace = p[Keys.frequentPlace] ?: d.frequentPlace,
                guideTours = p[Keys.guideTours]?.let(::list) ?: d.guideTours,
                guideTips = p[Keys.guideTips]?.let(::list) ?: d.guideTips,
                review = ReviewMoment(
                    p[Keys.reviewRecords] ?: 0, p[Keys.reviewAsked]?.let(java.time.Instant::ofEpochMilli), p[Keys.reviewVersion].orEmpty(),
                ),
            )
        }
    }

    private val state = MutableStateFlow<Settings?>(null)

    /** Null, пока настройки читаются с диска. */
    val settings: StateFlow<Settings?> = state.asStateFlow()

    private val lock = Any()
    val current: Settings get() = state.value ?: Settings()

    init {
        scope.launch {
            val saved = load(context)
            // Изменить настройки могли раньше, чем они прочитались отсюда: то изменение новее.
            synchronized(lock) { if (state.value == null) state.value = saved }
        }
    }

    /**
     * Меняет настройки: сразу в памяти, потом на диск. Изменения с разных потоков идут по одному, иначе одно
     * затёрло бы другое. Пока настройки не прочитаны, сначала читает их: менять значения по умолчанию нельзя.
     */
    fun update(change: (Settings) -> Settings) {
        synchronized(lock) {
            val next = change(state.value ?: kotlinx.coroutines.runBlocking { load(context) })
            // До публикации настроек: экран перерисовывается по ним и читает уже новый язык.
            Language.current = AppLocale.resolve(context, next.language)
            state.value = next
        }
        scope.launch {
            context.dataStore.edit { p ->
                // Пишется то, что в памяти сейчас: записи могут идти не в том порядке, в каком были изменения.
                val next = current
                p[Keys.decimals] = next.showDecimals
                p[Keys.statsPeriod] = next.statisticsPeriod.name
                p[Keys.recordsPeriod] = next.recordsPeriod.name
                p[Keys.unlock] = next.requireUnlock
                p[Keys.order] = next.planningOrder.joinToString(",")
                p[Keys.asList] = next.planningAsList
                p[Keys.grid] = next.spendingAsGrid
                p[Keys.color] = next.themeColor.name
                p[Keys.appearance] = next.appearance.name
                p[Keys.hide] = next.hideAmounts
                p[Keys.remindPayments] = next.remindPayments
                p[Keys.remindDebts] = next.remindDebts
                p[Keys.remindBudgets] = next.remindBudgets
                p[Keys.remindLoans] = next.remindLoans
                p[Keys.plus] = next.debugPlus
                p[Keys.introSeen] = next.introSeen
                p[Keys.lastVersion] = next.lastVersion
                p[Keys.bankRead] = next.bankReadEnabled
                p[Keys.bankSources] = next.bankSources
                p[Keys.bankReadAll] = next.bankReadAll
                p[Keys.bankZone] = next.bankZone
                p[Keys.bankAutostart] = next.bankAutostartDone
                p[Keys.cardAccounts] = next.cardAccounts
                p[Keys.shoppingNames] = next.shoppingNames.joinToString("\n")
                p[Keys.purchased] = next.plusPurchased
                p[Keys.syncEnabled] = next.syncEnabled
                p[Keys.lastSync] = next.lastSyncAt
                p[Keys.syncAccount] = next.syncAccount
                p[Keys.quickActions] = next.quickActions
                next.remindersOffered?.let { p[Keys.offered] = it }
                p[Keys.language] = next.language
                p[Keys.languageSynced] = next.languageSynced
                p[Keys.languageAsked] = next.languageAsked
                next.homeCharts?.let { p[Keys.homeCharts] = it.joinToString(",") } ?: p.remove(Keys.homeCharts)
                p[Keys.forecastPage] = next.forecastPageAdded
                p[Keys.homeChart] = next.homeChart
                p[Keys.accountsFolded] = next.accountsFolded
                p[Keys.frequentPlace] = next.frequentPlace
                p[Keys.guideTours] = next.guideTours.joinToString(",")
                p[Keys.guideTips] = next.guideTips.joinToString(",")
                p[Keys.reviewRecords] = next.review.records
                next.review.askedAt?.let { p[Keys.reviewAsked] = it.toEpochMilli() }
                p[Keys.reviewVersion] = next.review.askedVersion
            }
        }
    }
}
