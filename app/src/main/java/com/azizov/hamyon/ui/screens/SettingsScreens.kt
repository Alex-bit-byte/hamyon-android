package com.azizov.hamyon.ui.screens

import com.azizov.hamyon.ui.format.accountDeletionMessage
import com.azizov.hamyon.ui.format.budgetsNote
import com.azizov.hamyon.ui.format.categoryDeletionMessage
import com.azizov.hamyon.ui.format.monthDeletionNote
import com.azizov.hamyon.logic.expected
import kotlin.math.abs
import com.azizov.hamyon.ui.components.changed
import com.azizov.hamyon.ui.components.fabSurface
import com.azizov.hamyon.ui.components.PillSegments
import kotlinx.coroutines.launch
import com.azizov.hamyon.logic.applyRates
import com.azizov.hamyon.ui.components.ActionButton
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.Icons
import androidx.compose.material3.LocalContentColor
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import com.azizov.hamyon.ui.format.Glyphs
import androidx.compose.material3.Icon
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import com.azizov.hamyon.ui.components.rememberReorderState
import com.azizov.hamyon.ui.components.reorderable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.azizov.hamyon.R
import com.azizov.hamyon.logic.Language as Spoken
import androidx.compose.ui.draw.alpha
import com.azizov.hamyon.ui.components.AppSwitch
import com.azizov.hamyon.ui.components.SettingIcon
import com.azizov.hamyon.logic.Account
import com.azizov.hamyon.logic.AccountKind
import com.azizov.hamyon.logic.AppearanceMode
import com.azizov.hamyon.logic.Book
import com.azizov.hamyon.logic.BookJson
import com.azizov.hamyon.logic.Category
import com.azizov.hamyon.logic.CategoryKind
import com.azizov.hamyon.logic.CsvExport
import com.azizov.hamyon.logic.Currency
import com.azizov.hamyon.logic.DashboardWidget
import com.azizov.hamyon.logic.Entitlements
import com.azizov.hamyon.logic.Id
import com.azizov.hamyon.logic.Money
import com.azizov.hamyon.logic.PeriodMode
import com.azizov.hamyon.logic.PlusFeature
import com.azizov.hamyon.logic.Record
import com.azizov.hamyon.logic.RecordLabel
import com.azizov.hamyon.logic.RecordTemplate
import com.azizov.hamyon.logic.RecordType
import com.azizov.hamyon.logic.Store
import com.azizov.hamyon.logic.ThemeColor
import com.azizov.hamyon.logic.account
import com.azizov.hamyon.logic.balance
import com.azizov.hamyon.logic.category
import com.azizov.hamyon.logic.children
import com.azizov.hamyon.logic.currencyOf
import com.azizov.hamyon.logic.groupedByDay
import com.azizov.hamyon.logic.records
import com.azizov.hamyon.logic.RecordFilter
import com.azizov.hamyon.logic.runningBalances
import com.azizov.hamyon.logic.sortedAccounts
import com.azizov.hamyon.logic.toBase
import com.azizov.hamyon.logic.topCategories
import com.azizov.hamyon.logic.Period
import com.azizov.hamyon.ui.LocalContainer
import com.azizov.hamyon.ui.LocalNavigator
import com.azizov.hamyon.ui.bookState
import com.azizov.hamyon.ui.components.AccountBadge
import com.azizov.hamyon.ui.components.Card
import com.azizov.hamyon.ui.components.ColorChoice
import com.azizov.hamyon.ui.components.ConfirmDialog
import com.azizov.hamyon.ui.components.DropdownRow
import com.azizov.hamyon.ui.components.EmptyHint
import com.azizov.hamyon.ui.components.FooterText
import com.azizov.hamyon.ui.components.FormScreen
import com.azizov.hamyon.ui.components.FormSection
import com.azizov.hamyon.ui.components.HeroAmount
import com.azizov.hamyon.ui.components.IconBadge
import com.azizov.hamyon.ui.components.ListRow
import com.azizov.hamyon.ui.components.MessageDialog
import com.azizov.hamyon.ui.components.MoneyText
import com.azizov.hamyon.ui.components.PeriodBar
import com.azizov.hamyon.ui.components.PickerRow
import com.azizov.hamyon.ui.components.RecordRow
import com.azizov.hamyon.ui.components.SubScreen
import com.azizov.hamyon.ui.components.TextFieldRow
import com.azizov.hamyon.ui.components.ToggleRow
import com.azizov.hamyon.ui.components.periodModeTitle
import com.azizov.hamyon.ui.format.CurrencyCatalog
import com.azizov.hamyon.ui.format.LocalMoneyFormat
import com.azizov.hamyon.ui.format.dayTitle
import com.azizov.hamyon.ui.format.monthTitle
import com.azizov.hamyon.ui.settingsState
import com.azizov.hamyon.ui.theme.HamyonTheme
import com.azizov.hamyon.ui.components.SectionHeader
import com.azizov.hamyon.ui.components.SegmentedChoice
import com.azizov.hamyon.ui.components.ThemeGrid
import com.azizov.hamyon.ui.theme.tagColor
import java.io.File
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.math.BigDecimal
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID
import com.azizov.hamyon.ui.theme.HamyonType

fun NavGraphBuilder.SettingsRoutes(nav: NavHostController) {
    val back = { nav.popBackStack(); Unit }
    composable("settings") { SettingsScreen(back) }
    composable("settings/general") { GeneralSettings(back) }
    composable("settings/theme") { ThemeSettings(back) }
    composable("settings/language") { LanguageSettings(back) }
    composable("settings/accounts") { AccountsManager(back) }
    composable("settings/currencies") { CurrenciesManager(back) }
    composable("settings/categories") { CategoriesManager(back) }
    composable("settings/labels") { LabelsManager(back) }
    composable("settings/templates") { TemplatesManager(back) }
    composable("settings/reminders") { RemindersSettings(back) }
    composable("settings/security") { SecuritySettings(back) }
    composable("settings/data") { DataManager(back) }
    composable("settings/about") { AboutScreen(back) }
    composable("settings/quick") { QuickAccessScreen(back) }
    composable("accountForm?id={id}", listOf(navArgument("id") { type = NavType.StringType; defaultValue = "" })) {
        AccountForm(it.arguments?.getString("id").orEmpty(), back)
    }
    composable("currencyForm/{code}", listOf(navArgument("code") { type = NavType.StringType })) {
        CurrencyForm(it.arguments?.getString("code").orEmpty(), back)
    }
    composable(
        "categoryForm?id={id}&kind={kind}&parent={parent}",
        listOf(
            navArgument("id") { type = NavType.StringType; defaultValue = "" },
            navArgument("kind") { type = NavType.StringType; defaultValue = "expense" },
            navArgument("parent") { type = NavType.StringType; defaultValue = "" },
        ),
    ) {
        CategoryForm(it.arguments?.getString("id").orEmpty(), it.arguments?.getString("kind").orEmpty(), it.arguments?.getString("parent").orEmpty(), back)
    }
    composable("labelForm/{id}", listOf(navArgument("id") { type = NavType.StringType })) { LabelForm(it.arguments?.getString("id").orEmpty(), back) }
    composable("templateForm?id={id}", listOf(navArgument("id") { type = NavType.StringType; defaultValue = "" })) {
        TemplateForm(it.arguments?.getString("id").orEmpty(), back)
    }
}

@Composable
fun colorTitle(color: ThemeColor): String = stringResource(
    when (color) {
        ThemeColor.Green -> R.string.color_green
        ThemeColor.Blue -> R.string.color_blue
        ThemeColor.Purple -> R.string.color_purple
        ThemeColor.Pink -> R.string.color_pink
        ThemeColor.Orange -> R.string.color_orange
        ThemeColor.Teal -> R.string.color_teal
        ThemeColor.Red -> R.string.color_red
        ThemeColor.Yellow -> R.string.color_yellow
        ThemeColor.White -> R.string.color_white
    },
)

@Composable
fun appearanceTitle(mode: AppearanceMode): String = stringResource(
    when (mode) {
        AppearanceMode.System -> R.string.mode_system
        AppearanceMode.Light -> R.string.mode_light
        AppearanceMode.Dark -> R.string.mode_dark
        AppearanceMode.Black -> R.string.mode_black
    },
)

@Composable
fun accountKindTitle(kind: AccountKind): String = stringResource(
    when (kind) {
        AccountKind.Cash -> R.string.kind_cash
        AccountKind.Current -> R.string.kind_current
        AccountKind.Card -> R.string.kind_card
        AccountKind.Savings -> R.string.kind_savings
        AccountKind.Credit -> R.string.kind_credit
        AccountKind.Loan -> R.string.kind_loan
        AccountKind.Investment -> R.string.kind_investment
        AccountKind.Other -> R.string.kind_other
    },
)

// MARK: Список настроек

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val container = LocalContainer.current
    val nav = LocalNavigator.current
    val book by bookState()
    val settings by settingsState()
    val c = HamyonTheme.colors
    val remindersOn = listOf(settings.remindPayments, settings.remindDebts, settings.remindBudgets, settings.remindLoans).count { it }

    @Composable
    fun Item(title: String, icon: String, tint: Color, detail: String? = null, route: String) {
        ListRow(title, detail = detail, leading = { SettingIcon(icon, tint) }, trailing = { Icon(Glyphs.Right, contentDescription = null, tint = c.note) }) { nav.openRoute(route) }
    }
    val on = stringResource(R.string.on_state)
    val off = stringResource(R.string.off_state)
    SubScreen(stringResource(R.string.settings), onBack) { padding ->
        Column(
            Modifier.fillMaxSize().verticalScrollCompat().padding(padding).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            FormSection {
                ProfileRow { nav.openRoute("settings/sync") }
            }
            FormSection {
                Item(stringResource(R.string.settings_subscription), "star.fill", tagColor(8), if (container.entitlements.isPlus) stringResource(R.string.settings_plus_on) else null, "paywall/none")
            }
            FormSection {
                Item(stringResource(R.string.settings_general), "slider.horizontal.3", tagColor(1), route = "settings/general")
                Item(stringResource(R.string.settings_home), "rectangle.3.group.fill", tagColor(2), stringResource(R.string.settings_widgets), "widgets")
                Item(stringResource(R.string.language_title), "globe", tagColor(4), settings.let { Spoken.current }.title, "settings/language")
                Item(stringResource(R.string.settings_theme), "paintpalette.fill", c.accent, colorTitle(settings.themeColor), "settings/theme")
                Item(stringResource(R.string.quick_access), "hand.tap.fill", tagColor(2), route = "settings/quick")
            }
            FormSection {
                Item(stringResource(R.string.settings_accounts), "wallet.bifold.fill", tagColor(0), book.accounts.size.toString(), "settings/accounts")
                Item(stringResource(R.string.settings_currencies), "dollarsign.arrow.circlepath", tagColor(4), book.baseCurrency, "settings/currencies")
                Item(stringResource(R.string.settings_categories), "square.grid.2x2.fill", tagColor(1), book.categories.count { it.parentID == null }.toString(), "settings/categories")
                Item(stringResource(R.string.settings_labels), "tag.fill", tagColor(3), book.labels.size.takeIf { it > 0 }?.toString(), "settings/labels")
                Item(stringResource(R.string.settings_templates), "doc.on.doc.fill", tagColor(6), book.templates.size.takeIf { it > 0 }?.toString(), "settings/templates")
            }
            FormSection {
                Item(stringResource(R.string.settings_reminders), "bell.badge.fill", tagColor(5), if (remindersOn == 0) stringResource(R.string.reminders_off) else stringResource(R.string.reminders_count, remindersOn), "settings/reminders")
                // Только на Android: записи из сообщений банка.
                Item(stringResource(R.string.settings_bank), "creditcard.fill", tagColor(0), if (settings.bankReadEnabled) on else off, "settings/bank")
                Item(stringResource(R.string.settings_security), "lock.fill", tagColor(7), if (settings.requireUnlock) on else off, "settings/security")
                Item(stringResource(R.string.settings_data), "externaldrive.fill", tagColor(9), route = "settings/data")
                Item(stringResource(R.string.settings_about), "info.circle.fill", tagColor(4), route = "settings/about")
            }
            if (com.azizov.hamyon.BuildConfig.DEBUG) {
                FormSection(title = stringResource(R.string.settings_dev)) {
                    ListRow(
                        stringResource(R.string.settings_dev_plus), leading = { SettingIcon("hammer.fill", tagColor(8)) },
                        trailing = { AppSwitch(settings.debugPlus, { on -> container.settings.update { it.copy(debugPlus = on) } }) },
                    )
                }
                FooterText(stringResource(R.string.settings_dev_footer))
            }
        }
    }
}

@Composable
private fun Modifier.verticalScrollCompat(): Modifier = this.verticalScroll(rememberScrollState())

// MARK: Общие, тема, безопасность, уведомления

@Composable
fun GeneralSettings(onBack: () -> Unit) {
    val container = LocalContainer.current
    val settings by settingsState()
    val choices = listOf(PeriodMode.Week, PeriodMode.Month, PeriodMode.Year, PeriodMode.All)
    FormScreen(stringResource(R.string.settings_general), onBack) {
        FormSection { ToggleRow(stringResource(R.string.general_decimals), settings.showDecimals, { on -> container.settings.update { it.copy(showDecimals = on) } }) }
        FooterText(stringResource(R.string.general_decimals_footer))
        FormSection(title = stringResource(R.string.general_default_period)) {
            DropdownRow(stringResource(R.string.tab_statistics), periodModeTitle(settings.statisticsPeriod), choices.map { it to periodModeTitle(it) }, { m -> container.settings.update { it.copy(statisticsPeriod = m) } })
            DropdownRow(stringResource(R.string.tab_records), periodModeTitle(settings.recordsPeriod), choices.map { it to periodModeTitle(it) }, { m -> container.settings.update { it.copy(recordsPeriod = m) } })
        }
        FooterText(stringResource(R.string.general_default_period_footer))
    }
}

@Composable
fun ThemeSettings(onBack: () -> Unit) {
    val container = LocalContainer.current
    val nav = LocalNavigator.current
    val settings by settingsState()
    val ent = container.entitlements
    val shown = if (ent.allows(settings.themeColor)) settings.themeColor else Entitlements.FREE_COLOR
    val appearance = if (ent.allows(settings.appearance)) settings.appearance else AppearanceMode.Dark
    FormScreen(stringResource(R.string.settings_theme), onBack) {
        SectionHeader(stringResource(R.string.theme_mode))
        SegmentedChoice(
            AppearanceMode.entries.map { it to appearanceTitle(it) }, settings.appearance,
            { mode -> if (ent.allows(mode)) container.settings.update { it.copy(appearance = mode) } else nav.paywall("Theme") },
            label = stringResource(R.string.theme_mode), locked = { !ent.allows(it) },
        )
        SectionHeader(stringResource(R.string.theme_color))
        ThemeGrid(shown, appearance, ent::allows) { option ->
            if (ent.allows(option)) container.settings.update { it.copy(themeColor = option) } else nav.paywall("Theme")
        }
    }
}

@Composable
fun SecuritySettings(onBack: () -> Unit) {
    val container = LocalContainer.current
    val context = LocalContext.current
    val settings by settingsState()
    var message by remember { mutableStateOf<String?>(null) }
    FormScreen(stringResource(R.string.settings_security), onBack) {
        FormSection {
            ToggleRow(stringResource(R.string.security_require), settings.requireUnlock, { enable ->
                if (enable && !com.azizov.hamyon.system.deviceHasLock(context)) {
                    message = context.getString(R.string.security_no_lock)
                } else container.settings.update { it.copy(requireUnlock = enable) }
            })
        }
        FooterText(stringResource(R.string.security_footer))
    }
    message?.let { MessageDialog(it, { message = null }, title = stringResource(R.string.settings_security)) }
}

@Composable
fun RemindersSettings(onBack: () -> Unit) {
    val container = LocalContainer.current
    val settings by settingsState()
    val notifications = com.azizov.hamyon.system.rememberNotificationPermission()
    // Разрешение спрашивается, только когда что-то включают: пока всё выключено, системе нечего показывать.
    fun change(on: Boolean, apply: (com.azizov.hamyon.data.Settings) -> com.azizov.hamyon.data.Settings) {
        container.settings.update(apply)
        if (on) notifications.request()
    }
    val anyOn = settings.remindPayments || settings.remindDebts || settings.remindLoans || settings.remindBudgets
    FormScreen(stringResource(R.string.reminders_title), onBack) {
        FormSection {
            ToggleRow(stringResource(R.string.reminders_payments), settings.remindPayments, { on -> change(on) { it.copy(remindPayments = on) } })
            ToggleRow(stringResource(R.string.reminders_debts), settings.remindDebts, { on -> change(on) { it.copy(remindDebts = on) } })
            ToggleRow(stringResource(R.string.reminders_loans), settings.remindLoans, { on -> change(on) { it.copy(remindLoans = on) } })
            ToggleRow(stringResource(R.string.reminders_budgets), settings.remindBudgets, { on -> change(on) { it.copy(remindBudgets = on) } })
        }
        FooterText(stringResource(R.string.reminders_footer))
        if (anyOn && !notifications.granted) {
            Card(Modifier.fillMaxWidth()) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(com.azizov.hamyon.ui.format.IconCatalog.vector("bell.slash"), contentDescription = null, tint = HamyonTheme.colors.expense, modifier = Modifier.size(20.dp))
                    Text(stringResource(R.string.notif_permission), color = HamyonTheme.colors.expense, fontSize = HamyonType.Label)
                }
                TextButton(onClick = { notifications.request() }) { Text(stringResource(R.string.notif_allow)) }
            }
        }
    }
}

@Composable
fun AboutScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val container = LocalContainer.current
    val nav = LocalNavigator.current
    val sync by container.sync.state.collectAsStateWithLifecycle()
    val version = remember { context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0" }
    FormScreen(stringResource(R.string.settings_about), onBack) {
        FormSection {
            ListRow(stringResource(R.string.about_version), detail = version)
            ListRow(stringResource(R.string.about_data), detail = stringResource(if (sync.isOn) R.string.about_data_value else R.string.data_kept_value))
            ListRow(stringResource(R.string.about_ads), detail = stringResource(R.string.about_ads_value))
        }
        FooterText(stringResource(R.string.about_footer))
        FormSection {
            ListRow(
                stringResource(R.string.about_guide), leading = { SettingIcon("graduationcap.fill", HamyonTheme.colors.accent) },
            ) { nav.openRoute("home"); container.guide.begin(hurried = true) }
        }
    }
}

// MARK: Главная: виджеты

@Composable
fun WidgetSettingsScreen(onBack: () -> Unit) {
    val container = LocalContainer.current
    val book by bookState()
    var widgets by remember { mutableStateOf(book.widgets) }
    FormScreen(stringResource(R.string.widgets_title), onBack, dirty = changed(widgets), onSave = { container.store.setWidgets(widgets); onBack() }, saveLabel = stringResource(R.string.done)) {
        val reorder = rememberReorderState(widgets) { widgets = it }
        FormSection(title = stringResource(R.string.widgets_on_home)) {
            reorder.items.forEach { widget ->
                androidx.compose.runtime.key(widget) {
                    ListRow(
                        widgetTitle(widget),
                        modifier = Modifier.reorderable(reorder, widget).background(HamyonTheme.colors.card),
                        leading = { Icon(com.azizov.hamyon.ui.format.IconCatalog.vector(widgetIcon(widget)), contentDescription = null) },
                        trailing = { TextButton(onClick = { widgets = widgets - widget }) { Icon(Glyphs.Minus, contentDescription = stringResource(R.string.remove), tint = HamyonTheme.colors.expense) } },
                    )
                }
            }
        }
        // «Частые траты» в книгу не пишутся: их место задаётся вместе с самим блоком на главной.
        val hidden = DashboardWidget.entries.filter { it !in widgets && it != DashboardWidget.Frequent }
        if (hidden.isNotEmpty()) {
            FormSection(title = stringResource(R.string.widgets_can_add)) {
                hidden.forEach { widget ->
                    ListRow(
                        widgetTitle(widget), leading = { Icon(com.azizov.hamyon.ui.format.IconCatalog.vector(widgetIcon(widget)), contentDescription = null) },
                        trailing = { Icon(Glyphs.Plus, contentDescription = null, tint = HamyonTheme.colors.income) },
                    ) { widgets = widgets + widget }
                }
            }
        }
    }
}

// MARK: Счета

@Composable
fun AccountDetailScreen(id: String, onBack: () -> Unit) {
    val book by bookState()
    val nav = LocalNavigator.current
    val context = LocalContext.current
    val accountId = remember(id) { runCatching { UUID.fromString(id) }.getOrNull() }
    val account = book.account(accountId)
    var period by remember { mutableStateOf(Period(PeriodMode.Month, Instant.now())) }
    if (account == null || accountId == null) {
        SubScreen(stringResource(R.string.settings_accounts), onBack) { Box(Modifier.fillMaxSize().padding(it)) { EmptyHint(stringResource(R.string.account_deleted_title), stringResource(R.string.account_deleted_message), "questionmark") } }
        return
    }
    val records = remember(book, period, accountId) { book.records(RecordFilter(range = period.range(), accountIDs = setOf(accountId))) }
    val days = book.groupedByDay(records)
    val balances = remember(book, accountId) { book.runningBalances(accountId) }
    SubScreen(
        account.name, onBack,
        actions = { ActionButton(onClick = { nav.openRoute("accountForm?id=$id") }) { Icon(Glyphs.Pencil, contentDescription = stringResource(R.string.edit)) } },
        floatingActionButton = {
            Box(Modifier.size(62.dp).fabSurface().clickable { nav.openRecord(null, "expense", id) }, contentAlignment = Alignment.Center) {
                Icon(Glyphs.Plus, contentDescription = stringResource(R.string.add), tint = Color.White, modifier = Modifier.size(30.dp))
            }
        },
    ) { padding ->
        androidx.compose.foundation.lazy.LazyColumn(
            Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                com.azizov.hamyon.ui.components.HeroCard(
                    stringResource(R.string.balance), book.balance(accountId), account.currency,
                    Modifier.clickable { nav.openRoute("accountForm?id=$id") },
                    header = {
                        Row(Modifier.padding(bottom = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(Modifier.size(40.dp).clip(androidx.compose.foundation.shape.CircleShape).background(HamyonTheme.colors.heroInk.copy(alpha = 0.2f)), contentAlignment = Alignment.Center) {
                                Icon(com.azizov.hamyon.ui.format.IconCatalog.accountKind(account.kind), contentDescription = null, tint = HamyonTheme.colors.heroInk, modifier = Modifier.size(22.dp))
                            }
                            Text(accountKindTitle(account.kind), color = HamyonTheme.colors.heroInk, fontWeight = FontWeight.SemiBold)
                        }
                    },
                ) {
                    val note = listOfNotNull(
                        if (account.currency != book.baseCurrency) "≈ " + LocalMoneyFormat.current.money(book.toBase(book.balance(accountId), account.currency), book.baseCurrency) else null,
                        if (account.excludedFromStats) stringResource(R.string.not_in_stats) else null,
                    ).joinToString(" · ")
                    if (note.isNotEmpty()) Text(note, fontSize = HamyonType.Label, color = HamyonTheme.colors.heroInk.copy(alpha = 0.82f))
                    book.expected(accountId)?.let { expected ->
                        val amount = (if (expected < 0) "−" else "+") + LocalMoneyFormat.current.money(abs(expected), account.currency)
                        Text(stringResource(R.string.balance_expected, amount), fontSize = HamyonType.Label, color = HamyonTheme.colors.heroInk.copy(alpha = 0.82f))
                    }
                }
            }
            item { PeriodBar(period, { period = it }) }
            if (days.isEmpty()) item { Card(Modifier.fillMaxWidth()) { EmptyHint(stringResource(R.string.no_records_title), stringResource(R.string.no_records_account), "tray") } }
            days.forEach { group ->
                item { Text(dayTitle(context, group.day), fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                item {
                    Card(Modifier.fillMaxWidth(), padding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
                        group.records.forEach { record -> RecordRow(record, book, accountID = accountId, balanceAfter = balances[record.id]) { nav.openRecord(record.id.toString(), null, null) } }
                    }
                }
            }
        }
    }
}

@Composable
fun AccountsManager(onBack: () -> Unit) {
    val container = LocalContainer.current
    val nav = LocalNavigator.current
    val book by bookState()
    val active = book.sortedAccounts()
    val archived = book.accounts.filter { it.archived }
    val fmt = LocalMoneyFormat.current
    SubScreen(
        stringResource(R.string.settings_accounts), onBack,
        actions = {
            TextButton(onClick = {
                if (container.entitlements.canAdd(PlusFeature.Accounts, book)) nav.openRoute("accountForm?id=") else nav.paywall("Accounts")
            }) { Icon(Glyphs.Plus, contentDescription = stringResource(R.string.add)) }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().verticalScrollCompat().padding(padding).padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            val reorder = rememberReorderState(active.map { it.id }) { ids -> container.store.moveAccounts(ids) }
            FormSection {
                reorder.items.forEach { accountId ->
                    androidx.compose.runtime.key(accountId) {
                        val account = active.firstOrNull { it.id == accountId }
                        if (account != null) ListRow(
                            account.name, subtitle = accountKindTitle(account.kind) + if (account.excludedFromStats) " · " + stringResource(R.string.out_of_stats) else "",
                            modifier = Modifier.reorderable(reorder, accountId).background(HamyonTheme.colors.card),
                            leading = { AccountBadge(account, 36.dp) },
                            trailing = { MoneyText(book.balance(account.id), account.currency) },
                        ) { nav.openRoute("accountForm?id=${account.id}") }
                    }
                }
            }
            FooterText(stringResource(R.string.accounts_reorder_hint))
            if (archived.isNotEmpty()) {
                FormSection(title = stringResource(R.string.accounts_archive)) {
                    archived.forEach { account ->
                        ListRow(account.name, subtitle = accountKindTitle(account.kind), leading = { AccountBadge(account, 36.dp) }, detail = fmt.money(book.balance(account.id), account.currency)) { nav.openRoute("accountForm?id=${account.id}") }
                    }
                }
            }
        }
    }
}

@Composable
fun AccountForm(id: String, onBack: () -> Unit) {
    val container = LocalContainer.current
    val book by bookState()
    val existing = remember(id) { id.takeIf { it.isNotEmpty() }?.let { runCatching { UUID.fromString(it) }.getOrNull() }?.let { container.store.current.account(it) } }
    var draft by remember { mutableStateOf(existing ?: Account(name = "", currency = book.baseCurrency, color = book.accounts.size)) }
    val currentBalance = existing?.let { book.balance(it.id) } ?: 0L
    var balanceText by remember { mutableStateOf(Money.editable(kotlin.math.abs(currentBalance))) }
    var negative by remember { mutableStateOf(currentBalance < 0) }
    var problem by remember { mutableStateOf<Int?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    val usedCurrency = existing != null && book.records.any { it.accountID == draft.id || it.toAccountID == draft.id }

    fun save() {
        val name = draft.name.trim()
        if (name.isEmpty()) { problem = R.string.err_account_name; return }
        val amount = if (balanceText.isBlank()) 0L else Money.parse(balanceText) ?: run { problem = R.string.err_account_balance; return }
        val entered = if (negative) -amount else amount
        val account = draft.copy(
            name = name,
            // Введённое — остаток сейчас: разница с текущим уходит в начальный баланс.
            initialBalance = if (existing != null) existing.initialBalance + (entered - book.balance(existing.id)) else entered,
        )
        container.store.save(account)
        onBack()
    }

    FormScreen(stringResource(if (existing == null) R.string.account_new else R.string.settings_accounts), onBack, dirty = changed(draft, balanceText, negative), onSave = ::save) {
        FormSection {
            TextFieldRow(draft.name, { draft = draft.copy(name = it) }, stringResource(R.string.account_name), autoFocus = existing == null, placeholder = stringResource(R.string.account_name_hint))
            DropdownRow(stringResource(R.string.account_type), accountKindTitle(draft.kind), AccountKind.entries.map { it to accountKindTitle(it) }, { draft = draft.copy(kind = it) })
            if (!usedCurrency) {
                DropdownRow(stringResource(R.string.account_currency), "${draft.currency} · ${CurrencyCatalog.name(draft.currency)}", book.currencies.map { it.code to "${it.code} · ${CurrencyCatalog.name(it.code)}" }, { draft = draft.copy(currency = it) })
            } else {
                ListRow(stringResource(R.string.account_currency), detail = draft.currency)
            }
        }
        if (existing == null && book.currencies.size == 1) FooterText(stringResource(R.string.account_currency_footer))
        FormSection(title = stringResource(if (existing == null) R.string.account_balance_header_new else R.string.account_balance_header_edit)) {
            OutlinedAmountField(
                balanceText, { balanceText = Money.sanitize(it) }, if (negative) HamyonTheme.colors.expense else HamyonTheme.colors.income,
                stringResource(if (existing == null) R.string.account_initial_balance else R.string.account_current_balance), Modifier.padding(vertical = 6.dp),
            )
            ToggleRow(stringResource(R.string.account_balance_negative), negative, { negative = it })
        }
        if (existing != null) FooterText(stringResource(R.string.account_balance_footer_edit))
        FormSection(title = stringResource(R.string.account_color)) { ColorChoice(draft.color) { draft = draft.copy(color = it) } }
        FormSection {
            ToggleRow(stringResource(R.string.account_exclude), draft.excludedFromStats, { draft = draft.copy(excludedFromStats = it) })
            if (existing != null) ToggleRow(stringResource(R.string.account_archive), draft.archived, { draft = draft.copy(archived = it) })
        }
        FooterText(stringResource(R.string.account_flags_footer))
        if (existing != null) {
            FormSection {
                TextButton(onClick = { confirmDelete = true }, enabled = book.accounts.size > 1, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.account_delete), color = HamyonTheme.colors.expense)
                }
            }
            if (book.accounts.size <= 1) FooterText(stringResource(R.string.account_delete_last))
        }
    }
    problem?.let { MessageDialog(stringResource(it), { problem = null }, title = stringResource(R.string.check_account)) }
    if (confirmDelete && existing != null) {
        val message = accountDeletionMessage(LocalContext.current, book, existing.id)
        ConfirmDialog(
            stringResource(R.string.account_delete_title, existing.name), message, stringResource(R.string.account_delete_confirm),
            onConfirm = { container.store.deleteAccount(existing.id); onBack(); onBack() }, onDismiss = { confirmDelete = false },
        )
    }
}

// MARK: Валюты

@Composable
fun CurrenciesManager(onBack: () -> Unit) {
    val nav = LocalNavigator.current
    val book by bookState()
    var addMenu by remember { mutableStateOf(false) }
    val container = LocalContainer.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var loading by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }
    val context = androidx.compose.ui.platform.LocalContext.current
    SubScreen(stringResource(R.string.settings_currencies), onBack) { padding ->
        Column(Modifier.fillMaxSize().verticalScrollCompat().padding(padding).padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            FormSection {
                ListRow("${book.baseCurrency} · ${CurrencyCatalog.name(book.baseCurrency)}", detail = stringResource(R.string.currency_base))
            }
            FooterText(stringResource(R.string.currency_base_footer))
            FormSection(title = stringResource(R.string.currency_others)) {
                book.currencies.filter { it.code != book.baseCurrency }.forEach { currency ->
                    ListRow(
                        "${currency.code} · ${CurrencyCatalog.name(currency.code)}",
                        detail = "1 = ${rateText(currency.rate)} ${CurrencyCatalog.symbol(book.baseCurrency)}",
                    ) { nav.openRoute("currencyForm/${currency.code}") }
                }
                Box {
                    ListRow(stringResource(R.string.currency_add), leading = { Icon(Glyphs.Plus, contentDescription = null, tint = HamyonTheme.colors.accent) }) { addMenu = true }
                    DropdownMenu(addMenu, { addMenu = false }) {
                        CurrencyCatalog.all.filter { e -> book.currencies.none { it.code == e.code } }.forEach { entry ->
                            DropdownMenuItem(text = { Text("${entry.code} · ${entry.name}") }, onClick = { addMenu = false; nav.openRoute("currencyForm/${entry.code}") })
                        }
                    }
                }
            }
            FooterText(stringResource(R.string.currency_others_footer))
            FormSection {
                TextButton(
                    onClick = {
                        if (book.currencies.none { it.code != book.baseCurrency }) { status = context.getString(R.string.rates_none); return@TextButton }
                        loading = true; status = context.getString(R.string.rates_updating)
                        scope.launch {
                            val rates = com.azizov.hamyon.system.RatesClient.fetch()
                            loading = false
                            status = if (rates == null) context.getString(R.string.rates_failed) else {
                                val result = container.store.applyRates(rates)
                                context.getString(R.string.rates_done, rates.date, result.updated.size) +
                                    (if (result.missing.isNotEmpty()) "\n" + context.getString(R.string.rates_missing, result.missing.joinToString(", ")) else "")
                            }
                        }
                    },
                    enabled = !loading, modifier = Modifier.fillMaxWidth(),
                ) { Text(stringResource(R.string.rates_update_all)) }
                status?.let { Text(it, fontSize = HamyonType.Label, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 8.dp)) }
            }
            FooterText(stringResource(R.string.rates_footer))
        }
    }
}

/** Курс для показа: значащие цифры, а не знаки после запятой, чтобы у дешёвых валют (0,0000395) не получался ноль. */
private fun rateText(rate: BigDecimal, digits: Int = 6): String =
    rate.round(java.math.MathContext(digits)).stripTrailingZeros().toPlainString().replace('.', ',')

@Composable
fun CurrencyForm(code: String, onBack: () -> Unit) {
    val container = LocalContainer.current
    val book by bookState()
    var rateText by remember { mutableStateOf(book.currencies.firstOrNull { it.code == code }?.rate?.let { rateText(it, 8) } ?: "") }
    var problem by remember { mutableStateOf(false) }
    var confirmBase by remember { mutableStateOf(false) }
    val typed: BigDecimal? = rateText.replace(',', '.').filter { !it.isWhitespace() }.toBigDecimalOrNull()?.takeIf { it.signum() > 0 }
    val used = book.accounts.any { it.currency == code }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current
    var loading by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }
    FormScreen(CurrencyCatalog.name(code), onBack, dirty = changed(rateText), onSave = {
        if (typed == null) problem = true else { container.store.setRate(code, typed); onBack() }
    }) {
        FormSection {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("1 $code =", fontSize = HamyonType.Heading)
                OutlinedAmountField(rateText, { rateText = Money.sanitize(it, 12) }, MaterialTheme.colorScheme.onSurface, stringResource(R.string.currency_rate_hint), Modifier.weight(1f), "10,95", decimals = 12, autoActivate = true)
                Text(CurrencyCatalog.symbol(book.baseCurrency), fontSize = HamyonType.Heading)
            }
        }
        FormSection {
            TextButton(
                onClick = {
                    loading = true; status = context.getString(R.string.rates_updating)
                    scope.launch {
                        val rates = com.azizov.hamyon.system.RatesClient.fetch()
                        loading = false
                        val value = rates?.rate(code, book.baseCurrency)
                        if (value == null) status = context.getString(if (rates == null) R.string.rates_failed else R.string.rates_unknown_code, code)
                        else { rateText = rateText(value, 8); status = context.getString(R.string.rates_one, rates.date) }
                    }
                },
                enabled = !loading, modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.rates_update_one)) }
            status?.let { Text(it, fontSize = HamyonType.Label, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 8.dp)) }
        }
        FooterText(stringResource(R.string.rates_footer))
        FormSection {
            TextButton(onClick = { confirmBase = true }, enabled = typed != null, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.currency_make_base)) }
        }
        FooterText(stringResource(R.string.currency_make_base_footer, code))
        if (book.currencies.any { it.code == code }) {
            FormSection {
                TextButton(onClick = { container.store.deleteCurrency(code); onBack() }, enabled = !used, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.currency_delete), color = HamyonTheme.colors.expense)
                }
            }
            if (used) FooterText(stringResource(R.string.currency_in_use))
        }
    }
    if (problem) MessageDialog(stringResource(R.string.err_rate), { problem = false })
    if (confirmBase && typed != null) {
        ConfirmDialog(
            stringResource(R.string.currency_make_base_title, code),
            stringResource(R.string.currency_make_base_message, code, rateText, CurrencyCatalog.symbol(book.baseCurrency)),
            stringResource(R.string.currency_make_base),
            onConfirm = { container.store.setRate(code, typed); container.store.changeBaseCurrency(code); onBack() },
            onDismiss = { confirmBase = false }, destructive = false,
        )
    }
}

// MARK: Категории, метки, шаблоны

@Composable
fun CategoriesManager(onBack: () -> Unit) {
    val nav = LocalNavigator.current
    val book by bookState()
    var kind by remember { mutableStateOf(CategoryKind.Expense) }
    SubScreen(
        stringResource(R.string.settings_categories), onBack,
        actions = { ActionButton(onClick = { nav.openRoute("categoryForm?id=&kind=${if (kind == CategoryKind.Expense) "expense" else "income"}&parent=") }) { Icon(Glyphs.Plus, contentDescription = stringResource(R.string.add)) } },
    ) { padding ->
        Column(Modifier.fillMaxSize().verticalScrollCompat().padding(padding).padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            SegmentedChoice(
                listOf(CategoryKind.Expense to stringResource(R.string.categories_expense), CategoryKind.Income to stringResource(R.string.categories_income)),
                kind, { kind = it }, label = stringResource(R.string.categories_kind),
            )
            book.topCategories(kind).forEach { category ->
                FormSection {
                    ListRow(
                        category.name,
                        leading = { IconBadge(category.icon, tagColor(category.color), 38.dp) },
                        trailing = {
                            if (category.hidden) Icon(Glyphs.EyeSlash, contentDescription = null, modifier = Modifier.size(16.dp))
                            TextButton(onClick = { nav.openRoute("categoryForm?id=&kind=${if (kind == CategoryKind.Expense) "expense" else "income"}&parent=${category.id}") }) { Icon(Glyphs.Plus, contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.category_add_sub), fontSize = HamyonType.Label) }
                        },
                    ) { nav.openRoute("categoryForm?id=${category.id}&kind=&parent=") }
                    book.children(category.id).forEach { child ->
                        ListRow(
                            child.name, modifier = Modifier.padding(start = 24.dp), trailing = if (child.hidden) { { Icon(Glyphs.EyeSlash, contentDescription = null, modifier = Modifier.size(16.dp)) } } else null,
                            leading = { IconBadge(child.icon, tagColor(child.color), 30.dp) },
                        ) { nav.openRoute("categoryForm?id=${child.id}&kind=&parent=") }
                    }
                }
            }
        }
    }
}

@Composable
fun LabelsManager(onBack: () -> Unit) {
    val container = LocalContainer.current
    val nav = LocalNavigator.current
    val book by bookState()
    var newName by remember { mutableStateOf("") }
    FormScreen(stringResource(R.string.settings_labels), onBack) {
        FormSection {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextFieldRow(newName, { newName = it }, stringResource(R.string.new_label), Modifier.weight(1f))
                TextButton(enabled = newName.isNotBlank(), onClick = {
                    container.store.save(RecordLabel(name = newName.trim(), color = book.labels.size)); newName = ""
                }) { Text(stringResource(R.string.add)) }
            }
        }
        FooterText(stringResource(R.string.labels_manage_footer))
        if (book.labels.isNotEmpty()) FormSection {
            book.labels.sortedBy { it.archived }.forEach { label ->
                ListRow(
                    label.name, detail = book.records.count { label.id in it.labelIDs }.toString(),
                    modifier = Modifier.alpha(if (label.archived) 0.55f else 1f),
                    leading = { Box(Modifier.size(14.dp).clip(CircleShape).background(tagColor(label.color))) },
                ) { nav.openRoute("labelForm/${label.id}") }
            }
        }
    }
}

@Composable
fun LabelForm(id: String, onBack: () -> Unit) {
    val container = LocalContainer.current
    val existing = remember(id) { runCatching { UUID.fromString(id) }.getOrNull()?.let { u -> container.store.current.labels.firstOrNull { it.id == u } } }
    if (existing == null) { onBack(); return }
    var draft by remember { mutableStateOf(existing) }
    var confirmDelete by remember { mutableStateOf(false) }
    FormScreen(stringResource(R.string.label_edit), onBack, isNew = false, dirty = changed(draft), canSave = draft.name.isNotBlank(), onSave = { container.store.save(draft.copy(name = draft.name.trim())); onBack() }) {
        FormSection {
            TextFieldRow(draft.name, { draft = draft.copy(name = it) }, stringResource(R.string.account_name))
            ToggleRow(stringResource(R.string.label_archive), draft.archived, { draft = draft.copy(archived = it) })
        }
        FormSection(title = stringResource(R.string.account_color)) { ColorChoice(draft.color) { draft = draft.copy(color = it) } }
        FormSection { TextButton(onClick = { confirmDelete = true }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.label_delete), color = HamyonTheme.colors.expense) } }
    }
    if (confirmDelete) {
        ConfirmDialog(
            stringResource(R.string.del_label_title, existing.name),
            stringResource(R.string.del_label_message) + budgetsNote(LocalContext.current, container.store.current, setOf(existing.id)),
            stringResource(R.string.delete),
            onConfirm = { confirmDelete = false; container.store.deleteLabel(existing.id); onBack() }, onDismiss = { confirmDelete = false },
        )
    }
}

@Composable
fun TemplatesManager(onBack: () -> Unit) {
    val container = LocalContainer.current
    val nav = LocalNavigator.current
    val book by bookState()
    val fmt = LocalMoneyFormat.current
    var menuFor by remember { mutableStateOf<Id?>(null) }
    SubScreen(stringResource(R.string.settings_templates), onBack, actions = { ActionButton(onClick = { nav.openRoute("templateForm?id=") }) { Icon(Glyphs.Plus, contentDescription = stringResource(R.string.template_new)) } }) { padding ->
        Column(Modifier.fillMaxSize().verticalScrollCompat().padding(padding).padding(horizontal = 16.dp, vertical = 8.dp)) {
            if (book.templates.isEmpty()) {
                Card(Modifier.fillMaxWidth()) {
                    EmptyHint(stringResource(R.string.template_empty_title), stringResource(R.string.template_empty_message), "doc.on.doc")
                    TextButton(onClick = { nav.openRoute("templateForm?id=") }, Modifier.align(Alignment.CenterHorizontally)) { Text(stringResource(R.string.template_create)) }
                }
            } else FormSection {
                book.templates.forEach { t ->
                    val category = book.category(t.categoryID)
                    val amount = if (t.amount > 0) {
                        val sign = when (t.type) { RecordType.Expense -> "−"; RecordType.Income -> "+"; else -> "" }
                        sign + fmt.money(t.amount, book.currencyOf(t.accountID))
                    } else null
                    ListRow(
                        t.name, subtitle = category?.name ?: com.azizov.hamyon.ui.components.recordTypeTitle(t.type),
                        detail = amount,
                        leading = { IconBadge(category?.icon ?: "arrow.left.arrow.right", tagColor(category?.color ?: 9), 36.dp) },
                        trailing = {
                            Box {
                                Icon(
                                    com.azizov.hamyon.ui.format.IconCatalog.vector("ellipsis.circle"), contentDescription = stringResource(R.string.template_actions),
                                    tint = HamyonTheme.colors.accent, modifier = Modifier.size(44.dp).clickable { menuFor = t.id }.padding(11.dp),
                                )
                                DropdownMenu(menuFor == t.id, { menuFor = null }) {
                                    DropdownMenuItem(text = { Text(stringResource(R.string.template_record)) }, onClick = { menuFor = null; nav.openRoute("record?template=${t.id}") })
                                    DropdownMenuItem(text = { Text(stringResource(R.string.edit)) }, onClick = { menuFor = null; nav.openRoute("templateForm?id=${t.id}") })
                                    DropdownMenuItem(text = { Text(stringResource(R.string.delete), color = HamyonTheme.colors.expense) }, onClick = { menuFor = null; container.store.deleteTemplate(t.id) })
                                }
                            }
                        },
                    ) { nav.openRoute("templateForm?id=${t.id}") }
                }
            }
        }
    }
}

@Composable
fun TemplateForm(id: String, onBack: () -> Unit) {
    val container = LocalContainer.current
    val book by bookState()
    val existing = remember(id) { id.takeIf { it.isNotEmpty() }?.let { runCatching { UUID.fromString(it) }.getOrNull() }?.let { u -> container.store.current.templates.firstOrNull { it.id == u } } }
    var draft by remember { mutableStateOf(existing ?: RecordTemplate(name = "", accountID = book.sortedAccounts().firstOrNull()?.id)) }
    var amountText by remember { mutableStateOf(Money.editable(draft.amount)) }
    var pickCategory by remember { mutableStateOf(false) }
    var problem by remember { mutableStateOf(false) }
    FormScreen(stringResource(if (existing == null) R.string.template_new else R.string.template_edit), onBack, isNew = existing == null, dirty = changed(draft, amountText), canSave = draft.name.isNotBlank(), onSave = {
        if (draft.type != RecordType.Transfer && book.category(draft.categoryID) == null) problem = true else {
            container.store.save(draft.copy(name = draft.name.trim(), amount = Money.parse(amountText) ?: 0)); onBack()
        }
    }) {
        FormSection {
            TextFieldRow(draft.name, { draft = draft.copy(name = it) }, stringResource(R.string.template_name), autoFocus = existing == null)
            SegmentedChoice(
                RecordType.entries.map { it to com.azizov.hamyon.ui.components.recordTypeTitle(it) }, draft.type,
                { t -> draft = draft.copy(type = t, categoryID = if (t == draft.type) draft.categoryID else null) },
                label = stringResource(R.string.account_type),
            )
            OutlinedAmountField(amountText, { amountText = Money.sanitize(it) }, MaterialTheme.colorScheme.onSurface, stringResource(R.string.template_amount), Modifier.padding(vertical = 6.dp))
        }
        FormSection {
            DropdownRow(
                stringResource(if (draft.type == RecordType.Transfer) R.string.from_account else R.string.account),
                book.account(draft.accountID)?.name ?: stringResource(R.string.template_any_account),
                listOf<Pair<Id?, String>>(null to stringResource(R.string.template_any_account)) + book.sortedAccounts().map { it.id to it.name }, { draft = draft.copy(accountID = it) },
            )
            if (draft.type == RecordType.Transfer) {
                DropdownRow(stringResource(R.string.to_account), book.account(draft.toAccountID)?.name ?: stringResource(R.string.choose), book.sortedAccounts().filter { it.id != draft.accountID }.map { it.id to it.name }, { draft = draft.copy(toAccountID = it) })
            } else {
                PickerRow(stringResource(R.string.category), book.category(draft.categoryID)?.name ?: stringResource(R.string.choose)) { pickCategory = true }
            }
            DropdownRow(stringResource(R.string.payment_method), paymentTypeTitle(draft.paymentType), com.azizov.hamyon.logic.PaymentType.entries.map { it to paymentTypeTitle(it) }, { draft = draft.copy(paymentType = it) })
            TextFieldRow(draft.payee, { draft = draft.copy(payee = it) }, stringResource(R.string.payee_hint))
            TextFieldRow(draft.note, { draft = draft.copy(note = it) }, stringResource(R.string.note_hint))
        }
    }
    if (pickCategory) CategoryPickerDialog(if (draft.type == RecordType.Income) CategoryKind.Income else CategoryKind.Expense, draft.categoryID, { draft = draft.copy(categoryID = it); pickCategory = false }, { pickCategory = false })
    if (problem) MessageDialog(stringResource(R.string.template_pick_category), { problem = false }, title = stringResource(R.string.template_check))
}

// MARK: Данные

@Composable
fun DataManager(onBack: () -> Unit) {
    val container = LocalContainer.current
    val context = LocalContext.current
    val book by bookState()
    val store = container.store
    val plus = container.entitlements.isPlus
    val nav = LocalNavigator.current
    var message by remember { mutableStateOf<String?>(null) }
    var restoreText by remember { mutableStateOf<String?>(null) }
    var resetting by remember { mutableStateOf(false) }
    var pickMonth by remember { mutableStateOf(false) }
    var monthToErase by remember { mutableStateOf<Instant?>(null) }
    var photoDelete by remember { mutableStateOf(false) }
    val settings by settingsState()
    // При синхронизации стёртое уходит и на другие устройства: предупреждение говорит об этом.
    val syncing by container.sync.state.collectAsStateWithLifecycle()
    @Composable fun eraseWarning(text: String) = if (syncing.isOn) text + " " + stringResource(R.string.sync_everywhere_note) else text
    var snapshots by remember { mutableStateOf(store.snapshots()) }
    var photoBytes by remember { mutableStateOf(container.photos.totalBytes()) }
    LaunchedEffect(book) { snapshots = store.snapshots() }

    val saveBackup = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) write(context, uri, store.backupText())?.let { message = context.getString(R.string.data_save_failed, it) } ?: run { message = context.getString(R.string.data_saved) }
    }
    val saveCsv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) write(context, uri, CsvExport.records(store.current))?.let { message = context.getString(R.string.data_save_failed, it) } ?: run { message = context.getString(R.string.data_saved) }
    }
    val load = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: error("empty")
                BookJson.decodeForStore(text)
                restoreText = text
            } catch (e: Exception) {
                message = context.getString(R.string.data_not_backup, e.message ?: "")
            }
        }
    }
    val stamp = DateTimeFormatter.ofPattern("yyyy-MM-dd").withZone(ZoneId.systemDefault()).format(Instant.now())

    FormScreen(stringResource(R.string.settings_data), onBack) {
        FormSection {
            ListRow(stringResource(R.string.data_records_count), detail = book.records.size.toString())
            ListRow(stringResource(R.string.data_accounts_count), detail = book.accounts.size.toString())
            ListRow(stringResource(R.string.data_kept), detail = stringResource(R.string.data_kept_value))
        }
        FormSection(title = stringResource(R.string.data_backup)) {
            ListRow(stringResource(R.string.data_backup_save), leading = { Icon(Glyphs.Download, contentDescription = null) }) { saveBackup.launch("Finance $stamp.json") }
            ListRow(stringResource(R.string.data_backup_load), leading = { Icon(Glyphs.Upload, contentDescription = null) }) { load.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) }
        }
        FooterText(stringResource(R.string.data_backup_footer))
        if (snapshots.isNotEmpty()) {
            FormSection(title = stringResource(R.string.data_snapshots)) {
                snapshots.forEach { snapshot ->
                    ListRow(
                        DateTimeFormatter.ofPattern("d MMMM, HH:mm", com.azizov.hamyon.system.AppLocale.locale).withZone(ZoneId.systemDefault()).format(snapshot.date),
                        detail = android.text.format.Formatter.formatShortFileSize(context, snapshot.bytes),
                    ) {
                        val text = runCatching { snapshot.file.readText() }.getOrNull()
                        if (text != null && runCatching { BookJson.decodeForStore(text) }.isSuccess) restoreText = text
                        else message = context.getString(R.string.data_snapshot_unreadable)
                    }
                }
            }
            FooterText(stringResource(R.string.data_snapshots_footer, Store.DAILY_SNAPSHOT_LIMIT, Store.SNAPSHOT_LIMIT))
        }
        FormSection {
            ListRow(stringResource(R.string.data_csv), leading = { Icon(if (plus) Glyphs.Table else Glyphs.Lock, contentDescription = null) }) {
                if (plus) saveCsv.launch("Finance records $stamp.csv") else nav.paywall("Csv")
            }
        }
        FooterText(stringResource(R.string.data_csv_footer))
        if (photoBytes > 0) {
            FormSection(title = stringResource(R.string.data_photos)) {
                ListRow(stringResource(R.string.data_photos_used), detail = stringResource(R.string.data_photos_mb, photoBytes / 1_048_576, container.entitlements.photoLimitBytes / 1_048_576))
                ListRow(stringResource(R.string.data_photos_delete)) { photoDelete = true }
            }
            FooterText(stringResource(R.string.data_photos_footer, Record.MAX_PHOTOS))
        }
        FormSection { TextButton(onClick = { resetting = true }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.data_reset), color = HamyonTheme.colors.expense) } }
        FooterText(stringResource(R.string.data_reset_footer))
    }

    message?.let { MessageDialog(it, { message = null }, title = stringResource(R.string.settings_data)) }
    restoreText?.let { text ->
        ConfirmDialog(
            stringResource(R.string.data_restore_title), eraseWarning(stringResource(R.string.data_restore_message)), stringResource(R.string.data_restore_confirm),
            onConfirm = { message = try { store.restore(text); context.getString(R.string.data_restore_done) } catch (e: Exception) { context.getString(R.string.data_restore_failed, e.message ?: "") } },
            onDismiss = { restoreText = null }, destructive = false,
        )
    }
    if (photoDelete) ConfirmDialog(stringResource(R.string.data_photos_delete_title), stringResource(R.string.data_photos_delete_message), stringResource(R.string.delete), { store.deleteAllPhotos(); photoBytes = 0 }, { photoDelete = false })
    if (resetting) {
        com.azizov.hamyon.ui.components.AppDialogSheet(
            stringResource(R.string.data_reset_title), eraseWarning(stringResource(R.string.data_reset_message)),
            buildList {
                if (book.records.isNotEmpty()) add(com.azizov.hamyon.ui.components.DialogChoice(stringResource(R.string.data_reset_month), Glyphs.Calendar, destructive = false) { pickMonth = true })
                add(com.azizov.hamyon.ui.components.DialogChoice(stringResource(R.string.data_reset_all), Glyphs.Trash) { container.eraseAll() })
            },
            onDismiss = { resetting = false },
        )
    }
    if (pickMonth) {
        val months = book.records.groupingBy { com.azizov.hamyon.logic.AppCalendar.current.monthRange(it.date).start }.eachCount().entries.sortedByDescending { it.key }
        com.azizov.hamyon.ui.components.FittedSheet(stringResource(R.string.data_pick_month), { pickMonth = false }) { close ->
            Column(Modifier.verticalScrollCompat().padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FormSection(title = stringResource(R.string.data_pick_month_header)) {
                    months.forEach { (month, count) ->
                        ListRow(monthTitle(month), detail = count.toString()) { pickMonth = false; monthToErase = month }
                    }
                }
            }
        }
    }
    monthToErase?.let { month ->
        ConfirmDialog(
            stringResource(R.string.data_reset_month_title, monthTitle(month)), eraseWarning(stringResource(R.string.data_reset_month_message) + monthDeletionNote(context, book, month)), stringResource(R.string.data_reset_records),
            onConfirm = { message = context.getString(R.string.data_erased_count, store.eraseRecords(month)) }, onDismiss = { monthToErase = null },
        )
    }
}

private fun write(context: Context, uri: android.net.Uri, text: String): String? = try {
    context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(text) }
    null
} catch (e: Exception) {
    e.message ?: "?"
}
