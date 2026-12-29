package com.azizov.hamyon.ui.screens

import com.azizov.hamyon.logic.GuidePlace
import com.azizov.hamyon.logic.GuideStep
import com.azizov.hamyon.ui.guide.GuideScreen
import com.azizov.hamyon.ui.guide.guideMark
import com.azizov.hamyon.ui.guide.guideStep
import com.azizov.hamyon.ui.guide.statsPage
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.azizov.hamyon.R
import com.azizov.hamyon.logic.AppCalendar
import com.azizov.hamyon.logic.BalanceForecast
import com.azizov.hamyon.logic.Book
import com.azizov.hamyon.logic.Category
import com.azizov.hamyon.logic.CategoryShare
import com.azizov.hamyon.logic.Id
import com.azizov.hamyon.logic.Minor
import com.azizov.hamyon.logic.Period
import com.azizov.hamyon.logic.PeriodMode
import com.azizov.hamyon.logic.RecordType
import com.azizov.hamyon.logic.balanceTrend
import com.azizov.hamyon.logic.cashFlow
import com.azizov.hamyon.logic.category
import com.azizov.hamyon.logic.endOfDay
import com.azizov.hamyon.logic.forecast
import com.azizov.hamyon.logic.groupedByDay
import com.azizov.hamyon.logic.rootCategory
import com.azizov.hamyon.logic.sortedAccounts
import com.azizov.hamyon.logic.statsAccountIDs
import com.azizov.hamyon.logic.structure
import com.azizov.hamyon.logic.total
import com.azizov.hamyon.logic.totalBalance
import com.azizov.hamyon.ui.LocalContainer
import com.azizov.hamyon.ui.LocalNavigator
import com.azizov.hamyon.ui.bookState
import com.azizov.hamyon.ui.components.ActionButton
import com.azizov.hamyon.ui.components.BalanceChart
import com.azizov.hamyon.ui.components.Card
import com.azizov.hamyon.ui.components.ChangeBadge
import com.azizov.hamyon.ui.components.DirectedMoney
import com.azizov.hamyon.ui.components.EmptyHint
import com.azizov.hamyon.ui.components.HeroAmount
import com.azizov.hamyon.ui.components.IconBadge
import com.azizov.hamyon.ui.components.LocalBarInset
import com.azizov.hamyon.ui.components.MoneyText
import com.azizov.hamyon.ui.components.PeriodBar
import com.azizov.hamyon.ui.components.PlusLocked
import com.azizov.hamyon.ui.components.ProgressBar
import com.azizov.hamyon.ui.components.SegmentedChoice
import com.azizov.hamyon.ui.components.SettledChoice
import com.azizov.hamyon.ui.components.SpendingRing
import com.azizov.hamyon.ui.components.TabScreen
import com.azizov.hamyon.ui.components.fadesIn
import com.azizov.hamyon.ui.components.percentText
import com.azizov.hamyon.ui.format.Glyphs
import com.azizov.hamyon.ui.format.IconCatalog
import com.azizov.hamyon.ui.format.LocalMoneyFormat
import com.azizov.hamyon.ui.settingsState
import com.azizov.hamyon.ui.theme.HamyonShape
import com.azizov.hamyon.ui.theme.HamyonTheme
import com.azizov.hamyon.ui.theme.HamyonType
import com.azizov.hamyon.ui.theme.tagColor
import java.time.Instant
import kotlin.math.roundToInt

enum class StatsPage(val title: Int) {
    Balance(R.string.stats_balance), Spending(R.string.stats_spending), Flow(R.string.stats_overview), Report(R.string.stats_report),
}

/** Страница статистики, которую просит открыть касание «Все» на виджете главной. */
object StatsNav {
    var requested by mutableStateOf<StatsPage?>(null)
}

class StatisticsViewModel(mode: PeriodMode) : ViewModel() {
    var page by mutableStateOf(StatsPage.Spending)
    var period by mutableStateOf(Period(mode, Instant.now()))
    var accountIDs by mutableStateOf(setOf<Id>())
    var showIncome by mutableStateOf(false)
    var openedCategory by mutableStateOf<CategoryShare?>(null)
}

/** Динамика баланса, категории, обзор года и отчёт, за период и набор счетов. */
@Composable
fun StatisticsScreen() {
    val container = LocalContainer.current
    val settings by settingsState()
    val vm: StatisticsViewModel = viewModel(factory = viewModelFactory { initializer { StatisticsViewModel(container.settings.current.statisticsPeriod) } })
    val book by bookState()
    val ids: Set<Id>? = vm.accountIDs.ifEmpty { null }
    var accountMenu by remember { mutableStateOf(false) }
    val activity = LocalContext.current as? android.app.Activity
    // Уход со страницы обзора возвращает экран в обычное положение, как на iPhone.
    DisposableEffect(vm.page) {
        onDispose { if (vm.page != StatsPage.Flow && activity != null) com.azizov.hamyon.system.ScreenTurn.release(activity) }
    }
    DisposableEffect(Unit) {
        onDispose { activity?.let { com.azizov.hamyon.system.ScreenTurn.release(it) } }
    }

    LaunchedEffect(StatsNav.requested) {
        StatsNav.requested?.let { vm.page = it; StatsNav.requested = null }
    }

    val opened = vm.openedCategory
    if (opened != null) {
        CategoryRecordsScreen(opened.category?.id, vm.period.range(AppCalendar.current), ids, onBack = { vm.openedCategory = null })
        return
    }

    GuideScreen(GuidePlace.Statistics)
    // Гид листает страницы и оставляет открытой обычную.
    val step = guideStep()
    var guided by remember { mutableStateOf(false) }
    LaunchedEffect(step) {
        val shown = step?.statsPage
        if (shown != null) vm.page = shown else if (guided) vm.page = StatsPage.Spending
        guided = shown != null
    }

    TabScreen(
        title = stringResource(R.string.tab_statistics),
        actions = {
            if (vm.page == StatsPage.Spending) {
                ActionButton(onClick = { container.settings.update { it.copy(spendingAsGrid = !it.spendingAsGrid) } }) {
                    Icon(
                        if (settings.spendingAsGrid) Glyphs.List else Glyphs.Grid,
                        contentDescription = stringResource(if (settings.spendingAsGrid) R.string.stats_as_list else R.string.stats_as_tiles),
                    )
                }
            }
            if (vm.page == StatsPage.Flow && activity != null) {
                ActionButton(onClick = { com.azizov.hamyon.system.ScreenTurn.turn(activity) }) {
                    Icon(Glyphs.Rotate, contentDescription = stringResource(R.string.stats_rotate))
                }
            }
            ActionButton(onClick = { accountMenu = true }) {
                Icon(Glyphs.Wallet, contentDescription = stringResource(R.string.stats_accounts), tint = if (vm.accountIDs.isEmpty()) LocalContentColor.current else HamyonTheme.colors.accent)
                DropdownMenu(accountMenu, { accountMenu = false }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.stats_all_accounts)) }, leadingIcon = { if (vm.accountIDs.isEmpty()) Icon(Glyphs.Check, contentDescription = null) },
                        onClick = { accountMenu = false; vm.accountIDs = emptySet() },
                    )
                    HorizontalDivider()
                    book.sortedAccounts(true).forEach { account ->
                        val on = account.id in vm.accountIDs
                        DropdownMenuItem(
                            text = { Text(account.name) }, leadingIcon = { if (on) Icon(Glyphs.Check, contentDescription = null) },
                            onClick = { accountMenu = false; vm.accountIDs = if (vm.accountIDs.isEmpty()) setOf(account.id) else if (on) vm.accountIDs - account.id else vm.accountIDs + account.id },
                        )
                    }
                }
            }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(top = padding.calculateTopPadding())) {
            // Переключатель разделов всегда на виду: обзор открывается на нынешнем месяце и увёз бы его.
            SettledChoice(
                StatsPage.entries.map { it to stringResource(it.title) }, vm.page, { vm.page = it },
                Modifier.guideMark(GuideStep.BalancePage, GuideStep.SpendingPage, GuideStep.FlowPage, GuideStep.ReportPage)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                label = stringResource(R.string.stats_section),
            )
            // У каждой страницы своя прокрутка: она начинается сверху.
            key(vm.page) {
                val list = rememberLazyListState()
                val entitled = container.entitlements.isPlus
                val overview = rememberOverviewState()
                BoxWithConstraints(Modifier.weight(1f).fadesIn()) {
                    // Широкий экран (телефон боком, планшет) показывает обзор таблицей.
                    val table = maxWidth >= 600.dp
                    if (vm.page == StatsPage.Flow && entitled) OverviewScroll(list, overview, book, ids, table)
                    LazyColumn(
                        Modifier.fillMaxSize(), state = list,
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = padding.calculateBottomPadding() + 96.dp + LocalBarInset.current),
                        // В таблице обзора шапка и строки идут без зазора.
                        verticalArrangement = Arrangement.spacedBy(if (vm.page == StatsPage.Flow && table && entitled) 0.dp else 16.dp),
                    ) {
                        if (vm.page != StatsPage.Flow) item { PeriodBar(vm.period, { vm.period = it }, Modifier.guideMark(GuideStep.Period)) }
                        when (vm.page) {
                            StatsPage.Balance -> item { BalancePage(book, vm.period, ids) }
                            StatsPage.Spending -> item { SpendingPage(book, vm, ids, settings.spendingAsGrid) }
                            StatsPage.Flow -> if (entitled) {
                                overviewItems(overview, book, ids, table)
                            } else {
                                item { PlusLocked("Overview", height = 460.dp) { LockedOverview(overview, book, ids, table) } }
                            }
                            StatsPage.Report -> item { ReportPage(book, vm.period, ids) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BalancePage(book: Book, period: Period, ids: Set<Id>?) {
    val c = HamyonTheme.colors
    val calendar = AppCalendar.current
    val range = period.range(calendar)
    val points = remember(book, period, ids) { book.balanceTrend(period, ids) }
    val start = book.totalBalance(if (period.mode == PeriodMode.All) Instant.MIN else range.start, ids)
    val end = book.totalBalance(minOf(range.end, Instant.now().endOfDay), ids)
    val forecast = remember(book, period, ids) { book.forecast(range, ids) }
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Card(Modifier.fillMaxWidth()) {
            HeroAmount(stringResource(R.string.balance_at_end), end, book.baseCurrency) { ChangeBadge(end, start) }
            if (points.size > 1) {
                BalanceChart(points, stringResource(R.string.balance_chart), Modifier.padding(top = 10.dp), height = 240.dp)
            } else {
                EmptyHint(stringResource(R.string.not_enough_data), stringResource(R.string.not_enough_data_message), "chart.line.uptrend.xyaxis")
            }
        }
        if (forecast != null) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HeroAmount(stringResource(R.string.forecast_end_period), forecast.end, book.baseCurrency) { ChangeBadge(forecast.end, forecast.now) }
                    Note(stringResource(R.string.forecast_note, forecast.daysLeft))
                }
            }
            SavingsCard(forecast, book.baseCurrency, period.mode == PeriodMode.Month)
        }
        Card(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                NumberLine(stringResource(R.string.balance_at_start), start)
                NumberLine(stringResource(R.string.change_word), end - start, if (end >= start) c.income else c.expense)
            }
        }
    }
}

/** Мелкое пояснение под цифрами. */
@Composable
private fun Note(text: String, color: Color = HamyonTheme.colors.note, modifier: Modifier = Modifier) {
    Text(text, modifier, color = color, fontSize = HamyonType.Label, lineHeight = 18.sp)
}

/** Строка «название — число» без валюты; ноль — тире, как `AmountLine` на iPhone. */
@Composable
internal fun NumberLine(title: String, amount: Minor, tint: Color = Color.Unspecified) {
    Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f).padding(end = 8.dp), color = HamyonTheme.colors.note, fontSize = HamyonType.Body)
        NumberText(amount, tint)
    }
}

@Composable
internal fun NumberText(amount: Minor, tint: Color = Color.Unspecified, modifier: Modifier = Modifier, fontSize: TextUnit = HamyonType.Body, align: TextAlign = TextAlign.End) {
    val fmt = LocalMoneyFormat.current
    val dash = !fmt.hidden && amount == 0L
    val zero = stringResource(R.string.stats_zero)
    // Длинное число ужимается, а не режется: в таблице места на колонку мало.
    BasicText(
        if (dash) "–" else fmt.plain(amount),
        if (dash) modifier.semantics { contentDescription = zero } else modifier,
        style = LocalTextStyle.current.merge(
            color = if (dash) HamyonTheme.colors.mute else tint.takeOrElse { MaterialTheme.colorScheme.onSurface },
            fontWeight = FontWeight.SemiBold, textAlign = align,
        ),
        maxLines = 1,
        autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = fontSize),
    )
}

/** Сколько можно отложить на цели: остаток после всех обязательств и доля от него (как `SavingsCard` на iPhone). */
@Composable
private fun SavingsCard(forecast: BalanceForecast, currency: String, month: Boolean) {
    val c = HamyonTheme.colors
    val fmt = LocalMoneyFormat.current
    // На сколько дней показывать «Можно отложить»: день, неделя или весь остаток периода.
    var span by rememberSaveable { mutableIntStateOf(Int.MAX_VALUE) }
    val ink = MaterialTheme.colorScheme.onSurface

    @Composable
    fun line(title: Int, amount: Minor, tint: Color = ink, signed: Boolean = false) {
        Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}) {
            Text(stringResource(title), Modifier.weight(1f).padding(end = 8.dp), color = c.note, fontSize = HamyonType.Body)
            MoneyText(amount, currency, color = tint, sign = signed)
        }
    }

    Card(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(IconCatalog.vector("flag.fill"), contentDescription = null, modifier = Modifier.size(18.dp))
                Text(stringResource(R.string.savings_title), fontWeight = FontWeight.SemiBold, fontSize = HamyonType.Body)
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                line(R.string.savings_on_accounts, forecast.now)
                if (forecast.loans != 0L) line(R.string.savings_loans, forecast.loans, c.expense, true)
                if (forecast.debts != 0L) line(R.string.savings_debts, forecast.debts, c.expense, true)
                if (forecast.budgets != 0L) line(R.string.savings_budgets, forecast.budgets, c.expense, true)
                if (forecast.plannedOutside != 0L) line(R.string.savings_planned_outside, forecast.plannedOutside, if (forecast.plannedOutside < 0) c.expense else c.income, true)
                if (forecast.scheduled != 0L) line(R.string.savings_scheduled, forecast.scheduled, if (forecast.scheduled < 0) c.expense else c.income, true)
                if (forecast.uncovered != 0L) line(R.string.savings_uncovered, forecast.uncovered, c.expense, true)
            }
            HorizontalDivider()
            line(R.string.savings_remainder, forecast.remainder, if (forecast.remainder < 0) c.expense else ink)
            if (forecast.savings > 0) {
                SegmentedChoice(
                    listOf(1 to stringResource(R.string.savings_per_day), 7 to stringResource(R.string.savings_per_week), Int.MAX_VALUE to stringResource(if (month) R.string.savings_per_month else R.string.savings_per_period)),
                    span, { span = it }, label = stringResource(R.string.savings_span),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.savings_can_put_aside), Modifier.weight(1f), fontWeight = FontWeight.SemiBold, fontSize = HamyonType.Body)
                    Text(fmt.money(forecast.savingsFor(span), currency), color = c.income, fontSize = HamyonType.Title, fontWeight = FontWeight.Bold, maxLines = 1)
                }
                Note(stringResource(R.string.savings_share_note, Math.round(BalanceForecast.SAVINGS_SHARE * 100).toInt()))
            } else {
                Note(stringResource(R.string.savings_nothing), c.expense)
            }
            Note(stringResource(R.string.savings_footer))
        }
    }
}

@Composable
private fun SpendingPage(book: Book, vm: StatisticsViewModel, ids: Set<Id>?, asGrid: Boolean) {
    val container = LocalContainer.current
    val calendar = AppCalendar.current
    val type = if (vm.showIncome) RecordType.Income else RecordType.Expense
    val range = vm.period.range(calendar)
    val shares = remember(book, vm.period, ids, type) { book.structure(type, range, ids) }
    val total = book.total(type, range, ids)
    val previous = book.total(type, vm.period.previous(calendar).range(calendar), ids)
    // Категории за нынешний месяц бесплатно, другие периоды по подписке.
    val chartOpen = container.entitlements.allowsCategoryChart(vm.period)
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SettledChoice(
            listOf(false to stringResource(R.string.expenses), true to stringResource(R.string.incomes)), vm.showIncome,
            { vm.showIncome = it }, label = stringResource(R.string.stats_what),
        )
        Card(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                HeroAmount(stringResource(if (vm.showIncome) R.string.received_in_period else R.string.spent_in_period), total, book.baseCurrency) {
                    if (vm.period.mode != PeriodMode.All) ChangeBadge(total, previous, growthIsGood = vm.showIncome)
                }
                if (shares.isEmpty()) {
                    EmptyHint(stringResource(if (vm.showIncome) R.string.no_incomes else R.string.no_expenses), stringResource(R.string.no_records_in_period), "chart.pie")
                } else {
                    PlusLocked("Charts", Modifier.fillMaxWidth(), height = 360.dp, open = chartOpen) {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            SpendingRing(shares, total, book.baseCurrency, stringResource(R.string.total_word), stringResource(R.string.spending_structure), size = 220.dp)
                        }
                    }
                }
            }
        }
        if (shares.isNotEmpty()) {
            if (asGrid) {
                BoxWithConstraints {
                    val columns = ((maxWidth + 12.dp) / (110.dp + 12.dp)).toInt().coerceAtLeast(1)
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        shares.chunked(columns).forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                row.forEach { share -> ShareTile(share, book, Modifier.weight(1f)) { vm.openedCategory = share } }
                                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
            } else {
                Card(Modifier.fillMaxWidth()) {
                    shares.forEachIndexed { index, share ->
                        if (index > 0) HorizontalDivider()
                        ShareRow(share, book) { vm.openedCategory = share }
                    }
                }
            }
        }
    }
}

@Composable
private fun shareTint(share: CategoryShare): Color = share.category?.let { tagColor(it.color) } ?: Color.Gray

@Composable
private fun ShareRow(share: CategoryShare, book: Book, onClick: () -> Unit) {
    val tint = shareTint(share)
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        IconBadge(share.category?.icon ?: "questionmark", tint, 36.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row {
                Text(share.category?.name ?: stringResource(R.string.no_category), Modifier.weight(1f).padding(end = 8.dp), maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = HamyonType.Body)
                MoneyText(share.amount, book.baseCurrency)
            }
            ProgressBar(share.share, tint)
        }
        Text(percentText(share.share), Modifier.widthIn(min = 40.dp), fontSize = HamyonType.Caption, fontWeight = FontWeight.SemiBold, color = HamyonTheme.colors.note, textAlign = TextAlign.End, maxLines = 1)
        Icon(Glyphs.Right, contentDescription = null, tint = HamyonTheme.colors.mute.copy(alpha = 0.6f), modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun ShareTile(share: CategoryShare, book: Book, modifier: Modifier, onClick: () -> Unit) {
    val c = HamyonTheme.colors
    Card(modifier.border(1.dp, c.stroke, HamyonShape.M), onClick = onClick, padding = PaddingValues(vertical = 14.dp, horizontal = 6.dp), radius = 20.dp) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            IconBadge(share.category?.icon ?: "questionmark", shareTint(share), 44.dp)
            Text(
                share.category?.name ?: stringResource(R.string.no_category), fontSize = HamyonType.Label, fontWeight = FontWeight.Medium,
                lineHeight = 17.sp, minLines = 2, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
            )
            BasicText(
                LocalMoneyFormat.current.money(share.amount, book.baseCurrency),
                style = LocalTextStyle.current.merge(color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center),
                maxLines = 1, autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = 15.sp),
            )
            Text(percentText(share.share), fontSize = HamyonType.Caption, fontWeight = FontWeight.SemiBold, color = c.note)
        }
    }
}

private class ReportRow(val category: Category?, val current: Minor, val previous: Minor)

@Composable
private fun ReportPage(book: Book, period: Period, ids: Set<Id>?) {
    val calendar = AppCalendar.current
    val current = period.range(calendar)
    val previous = period.previous(calendar).range(calendar)
    fun rows(type: RecordType): List<ReportRow> {
        val now = book.structure(type, current, ids)
        val before = book.structure(type, previous, ids)
        val keys = (now.map { it.category?.id } + before.map { it.category?.id }).distinct()
        return keys.map { key ->
            ReportRow(book.category(key), now.firstOrNull { it.category?.id == key }?.amount ?: 0, before.firstOrNull { it.category?.id == key }?.amount ?: 0)
        }
    }
    val flow = remember(book, period, ids) { book.cashFlow(period, ids) }
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        PlusLocked("Charts", height = 380.dp) { IncomeExpenseCard(flow, period, book.baseCurrency) }
        ReportTable(stringResource(R.string.incomes), rows(RecordType.Income), RecordType.Income, book, period)
        ReportTable(stringResource(R.string.expenses), rows(RecordType.Expense), RecordType.Expense, book, period)
        if (period.mode != PeriodMode.All) Note(stringResource(R.string.report_note))
    }
}

@Composable
private fun ReportTable(title: String, rows: List<ReportRow>, type: RecordType, book: Book, period: Period) {
    val total = rows.sumOf { it.current }
    val previousTotal = rows.sumOf { it.previous }
    Card(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(title, Modifier.weight(1f), fontWeight = FontWeight.SemiBold, fontSize = HamyonType.Body)
                if (period.mode != PeriodMode.All) ChangeBadge(total, previousTotal, growthIsGood = type == RecordType.Income)
                DirectedMoney(total, book.baseCurrency, type)
            }
            if (rows.isEmpty()) Text(stringResource(R.string.no_records_short), color = HamyonTheme.colors.note)
            rows.forEach { row ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    IconBadge(row.category?.icon ?: "questionmark", row.category?.let { tagColor(it.color) } ?: Color.Gray, 28.dp)
                    Text(row.category?.name ?: stringResource(R.string.no_category), Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 15.sp)
                    if (period.mode != PeriodMode.All) ChangeBadge(row.current, row.previous, growthIsGood = type == RecordType.Income)
                    Text(LocalMoneyFormat.current.money(row.current, book.baseCurrency), Modifier.widthIn(min = 90.dp), fontSize = 15.sp, textAlign = TextAlign.End, maxLines = 1)
                }
            }
        }
    }
}

/** Записи одного сектора диаграммы. */
@Composable
fun CategoryRecordsScreen(categoryID: Id?, range: com.azizov.hamyon.logic.DateRange, accountIDs: Set<Id>?, onBack: () -> Unit) {
    val book by bookState()
    val nav = LocalNavigator.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val ids = accountIDs ?: book.statsAccountIDs
    val records = book.records.filter {
        it.type != RecordType.Transfer && it.date in range && it.accountID in ids && book.rootCategory(it.categoryID)?.id == categoryID
    }.sortedByDescending { it.date }
    com.azizov.hamyon.ui.components.SubScreen(book.category(categoryID)?.name ?: stringResource(R.string.no_category), onBack) { padding ->
        LazyColumn(Modifier.fillMaxWidth(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            book.groupedByDay(records).forEach { group ->
                item {
                    Text(com.azizov.hamyon.ui.format.dayTitle(context, group.day), fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                item {
                    Card(Modifier.fillMaxWidth(), padding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
                        group.records.forEach { record -> com.azizov.hamyon.ui.components.RecordRow(record, book) { nav.openRecord(record.id.toString(), null, null) } }
                    }
                }
            }
        }
    }
}
