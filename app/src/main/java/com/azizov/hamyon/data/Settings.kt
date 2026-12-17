package com.azizov.hamyon.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.azizov.hamyon.logic.AppearanceMode
import com.azizov.hamyon.logic.PeriodMode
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
    val remindPayments: Boolean = true,
    val remindDebts: Boolean = false,
    val remindBudgets: Boolean = false,
    val remindLoans: Boolean = true,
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
)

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
}

class SettingsRepository(private val context: Context, private val scope: CoroutineScope) {
    companion object {
        /** Читает настройки один раз (для фоновой работы, где репозитория нет). */
        suspend fun load(context: Context): Settings = read(context.dataStore.data.first())

        private inline fun <reified E : Enum<E>> Preferences.enumOf(key: Preferences.Key<String>, default: E): E =
            this[key]?.let { name -> enumValues<E>().firstOrNull { it.name == name } } ?: default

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
                remindPayments = p[Keys.remindPayments] ?: d.remindPayments,
                remindDebts = p[Keys.remindDebts] ?: d.remindDebts,
                remindBudgets = p[Keys.remindBudgets] ?: d.remindBudgets,
                remindLoans = p[Keys.remindLoans] ?: d.remindLoans,
                debugPlus = p[Keys.plus] ?: d.debugPlus,
                introSeen = p[Keys.introSeen] ?: d.introSeen,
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
            )
        }
    }

    private val state = MutableStateFlow<Settings?>(null)

    /** Null, пока настройки читаются с диска. */
    val settings: StateFlow<Settings?> = state.asStateFlow()

    val current: Settings get() = state.value ?: Settings()

    init {
        scope.launch { state.value = load(context) }
    }

    /** Меняет настройки: сразу в памяти, потом на диск. */
    fun update(change: (Settings) -> Settings) {
        val next = change(current)
        state.value = next
        scope.launch {
            context.dataStore.edit { p ->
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
            }
        }
    }
}
