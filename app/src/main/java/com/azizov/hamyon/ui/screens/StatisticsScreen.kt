package com.azizov.hamyon.ui.screens

import com.azizov.hamyon.ui.components.ActionButton
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.Icons
import androidx.compose.material3.LocalContentColor
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import com.azizov.hamyon.ui.format.Glyphs
import androidx.compose.material3.Icon
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.azizov.hamyon.R
import com.azizov.hamyon.logic.AppCalendar
import com.azizov.hamyon.logic.Book
import com.azizov.hamyon.logic.Category
import com.azizov.hamyon.logic.CategoryShare
import com.azizov.hamyon.logic.Id
import com.azizov.hamyon.logic.Minor
import com.azizov.hamyon.logic.OverviewMonth
import com.azizov.hamyon.logic.Period
import com.azizov.hamyon.logic.PeriodMode
import com.azizov.hamyon.logic.RecordType
import com.azizov.hamyon.logic.balanceTrend
import com.azizov.hamyon.logic.cashFlow
import com.azizov.hamyon.logic.category
import com.azizov.hamyon.logic.forecast
import com.azizov.hamyon.logic.groupedByDay
import com.azizov.hamyon.logic.rootCategory
import com.azizov.hamyon.logic.statsAccountIDs
import com.azizov.hamyon.logic.hasOverviewData
import com.azizov.hamyon.logic.overview
import com.azizov.hamyon.logic.sortedAccounts
import com.azizov.hamyon.logic.structure
import com.azizov.hamyon.logic.total
import com.azizov.hamyon.logic.totalBalance
import com.azizov.hamyon.ui.LocalContainer
import com.azizov.hamyon.ui.LocalNavigator
import com.azizov.hamyon.ui.bookState
import com.azizov.hamyon.ui.components.AmountLine
import com.azizov.hamyon.ui.components.BalanceChart
import com.azizov.hamyon.ui.components.Card
import com.azizov.hamyon.ui.components.ChangeBadge
import com.azizov.hamyon.ui.components.DirectedMoney
import com.azizov.hamyon.ui.components.EmptyHint
import com.azizov.hamyon.ui.components.FlowBars
import com.azizov.hamyon.ui.components.HeroAmount
import com.azizov.hamyon.ui.components.IconBadge
import com.azizov.hamyon.ui.components.MoneyText
import com.azizov.hamyon.ui.components.PeriodBar
import com.azizov.hamyon.ui.components.PlusLocked
import com.azizov.hamyon.ui.components.ProgressBar
import com.azizov.hamyon.ui.components.SpendingRing
import com.azizov.hamyon.ui.components.TabScreen
import com.azizov.hamyon.ui.format.LocalMoneyFormat
import com.azizov.hamyon.ui.format.monthTitle
import com.azizov.hamyon.ui.settingsState
import com.azizov.hamyon.ui.theme.HamyonTheme
import com.azizov.hamyon.ui.theme.tagColor
import java.time.Instant
import kotlin.math.roundToInt

enum class StatsPage { Balance, Spending, Flow, Report }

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

/** Сколько можно отложить на цели: остаток после всех обязательств и доля от него (как `SavingsCard` на iPhone). */
@Composable
private fun SavingsCard(forecast: com.azizov.hamyon.logic.BalanceForecast, currency: String, month: Boolean) {
    val c = HamyonTheme.colors
    // На сколько дней показывать «Можно отложить»: день, неделя или весь остаток периода.
    var span by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableIntStateOf(Int.MAX_VALUE) }
    val spans = listOf(1 to R.string.savings_per_day, 7 to R.string.savings_per_week, Int.MAX_VALUE to if (month) R.string.savings_per_month else R.string.savings_per_period)
    Card(Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.savings_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AmountLine(stringResource(R.string.savings_on_accounts), forecast.now, currency)
            if (forecast.loans != 0L) AmountLine(stringResource(R.string.savings_loans), forecast.loans, currency, c.expense)
            if (forecast.debts != 0L) AmountLine(stringResource(R.string.savings_debts), forecast.debts, currency, c.expense)
            if (forecast.budgets != 0L) AmountLine(stringResource(R.string.savings_budgets), forecast.budgets, currency, c.expense)
            if (forecast.plannedOutside != 0L) AmountLine(stringResource(R.string.savings_planned_outside), forecast.plannedOutside, currency, if (forecast.plannedOutside < 0) c.expense else c.income)
            if (forecast.uncovered != 0L) AmountLine(stringResource(R.string.savings_uncovered), forecast.uncovered, currency, c.expense)
        }
        androidx.compose.material3.HorizontalDivider(Modifier.padding(vertical = 10.dp))
        AmountLine(stringResource(R.string.savings_remainder), forecast.remainder, currency, if (forecast.remainder < 0) c.expense else androidx.compose.ui.graphics.Color.Unspecified)
        if (forecast.savings > 0) {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                spans.forEachIndexed { i, (days, title) ->
                    SegmentedButton(selected = span == days, onClick = { span = days }, shape = SegmentedButtonDefaults.itemShape(i, spans.size)) {
                        Text(stringResource(title), maxLines = 1, fontSize = 13.sp)
                    }
                }
            }
            androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.savings_can_put_aside), Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                MoneyText(forecast.savingsFor(span), currency, color = c.income, fontSize = 20f, weight = FontWeight.Bold)
            }
            Text(
                stringResource(R.string.savings_share_note, Math.round(com.azizov.hamyon.logic.BalanceForecast.SAVINGS_SHARE * 100).toInt()),
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp),
            )
        } else {
            Text(stringResource(R.string.savings_nothing), fontSize = 12.sp, color = c.expense, modifier = Modifier.padding(top = 8.dp))
        }
        Text(stringResource(R.string.savings_footer), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
    }
}

/** Динамика баланса, структура трат, обзор года и отчёт, за период и набор счетов. */
@Composable
fun StatisticsScreen() {
    val container = LocalContainer.current
    val settings by settingsState()
    val vm: StatisticsViewModel = viewModel(factory = viewModelFactory { initializer { StatisticsViewModel(container.settings.current.statisticsPeriod) } })
    val book by bookState()
    val nav = LocalNavigator.current
    val ids: Set<Id>? = vm.accountIDs.ifEmpty { null }
    var accountMenu by remember { mutableStateOf(false) }
    val activity = androidx.compose.ui.platform.LocalContext.current as? android.app.Activity
    // Уход со страницы обзора возвращает экран в обычное положение, как на iPhone.
    androidx.compose.runtime.DisposableEffect(vm.page) {
        onDispose { if (vm.page != StatsPage.Flow && activity != null) com.azizov.hamyon.system.ScreenTurn.release(activity) }
    }
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose { activity?.let { com.azizov.hamyon.system.ScreenTurn.release(it) } }
    }

    androidx.compose.runtime.LaunchedEffect(StatsNav.requested) {
        StatsNav.requested?.let { vm.page = it; StatsNav.requested = null }
    }

    val opened = vm.openedCategory
    if (opened != null) {
        CategoryRecordsScreen(opened.category?.id, vm.period.range(AppCalendar.current), ids, onBack = { vm.openedCategory = null })
        return
    }

    TabScreen(
        title = stringResource(R.string.tab_statistics),
        actions = {
            if (vm.page == StatsPage.Flow && activity != null) {
                ActionButton(onClick = { com.azizov.hamyon.system.ScreenTurn.turn(activity) }) {
                    Icon(Glyphs.Rotate, contentDescription = stringResource(R.string.stats_rotate))
                }
            }
            if (vm.page == StatsPage.Spending) {
                ActionButton(onClick = { container.settings.update { it.copy(spendingAsGrid = !it.spendingAsGrid) } }) {
                    Icon(if (settings.spendingAsGrid) Glyphs.List else Glyphs.Grid, contentDescription = null)
                }
            }
            ActionButton(onClick = { accountMenu = true }) {
                Icon(Glyphs.Wallet, contentDescription = stringResource(R.string.stats_accounts), tint = if (vm.accountIDs.isEmpty()) LocalContentColor.current else HamyonTheme.colors.accent)
                DropdownMenu(accountMenu, { accountMenu = false }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.stats_all_accounts)) }, leadingIcon = { if (vm.accountIDs.isEmpty()) Icon(Glyphs.Check, contentDescription = null) },
                        onClick = { vm.accountIDs = emptySet() },
                    )
                    book.sortedAccounts(true).forEach { account ->
                        val on = account.id in vm.accountIDs
                        DropdownMenuItem(
                            text = { Text(account.name) }, leadingIcon = { if (on) Icon(Glyphs.Check, contentDescription = null) },
                            onClick = { vm.accountIDs = if (vm.accountIDs.isEmpty()) setOf(account.id) else if (on) vm.accountIDs - account.id else vm.accountIDs + account.id },
                        )
                    }
                }
            }
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 96.dp + com.azizov.hamyon.ui.components.LocalBarInset.current),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    val pages = StatsPage.entries
                    pages.forEachIndexed { i, p ->
                        SegmentedButton(
                            selected = vm.page == p, onClick = { vm.page = p },
                            shape = SegmentedButtonDefaults.itemShape(i, pages.size),
                        ) {
                            Text(
                                stringResource(
                                    when (p) {
                                        StatsPage.Balance -> R.string.stats_balance
                                        StatsPage.Spending -> R.string.stats_spending
                                        StatsPage.Flow -> R.string.stats_overview
                                        StatsPage.Report -> R.string.stats_report
                                    },
                                ),
                                maxLines = 1, fontSize = 13.sp,
                            )
                        }
                    }
                }
            }
            if (vm.page != StatsPage.Flow) item { PeriodBar(vm.period, { vm.period = it }) }
            when (vm.page) {
                StatsPage.Balance -> item { BalancePage(book, vm.period, ids) }
                StatsPage.Spending -> item { SpendingPage(book, vm, ids, settings.spendingAsGrid) }
                StatsPage.Flow -> item { PlusLocked("Overview") { YearOverview(book, ids) } }
                StatsPage.Report -> item { ReportPage(book, vm.period, ids) }
            }
        }
    }
}

@Composable
private fun BalancePage(book: Book, period: Period, ids: Set<Id>?) {
    val c = HamyonTheme.colors
    val fmt = com.azizov.hamyon.ui.format.LocalMoneyFormat.current
    val calendar = AppCalendar.current
    val range = period.range(calendar)
    val points = remember(book, period, ids) { book.balanceTrend(period, ids) }
    val start = book.totalBalance(if (period.mode == PeriodMode.All) Instant.MIN else range.start, ids)
    val end = book.totalBalance(minOf(range.end, Instant.now()), ids)
    val forecast = remember(book, period, ids) { book.forecast(range, ids) }
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Card(Modifier.fillMaxWidth()) {
            HeroAmount(stringResource(R.string.balance_at_end), end, book.baseCurrency) { ChangeBadge(end, start) }
            if (points.size > 1) {
                BalanceChart(points, stringResource(R.string.balance_chart), Modifier.padding(top = 10.dp))
            } else {
                EmptyHint(stringResource(R.string.not_enough_data), stringResource(R.string.not_enough_data_message), "chart.line.uptrend.xyaxis")
            }
        }
        if (forecast != null) {
            Card(Modifier.fillMaxWidth()) {
                HeroAmount(stringResource(R.string.forecast_end_period), forecast.end, book.baseCurrency) { ChangeBadge(forecast.end, forecast.now) }
                Text(stringResource(R.string.forecast_note, forecast.daysLeft), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
            }
            SavingsCard(forecast, book.baseCurrency, period.mode == PeriodMode.Month)
        }
        Card(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AmountLine(stringResource(R.string.balance_at_start), start, book.baseCurrency)
                AmountLine(stringResource(R.string.change_word), end - start, book.baseCurrency, if (end >= start) c.income else c.expense)
            }
        }
    }
}

@Composable
private fun SpendingPage(book: Book, vm: StatisticsViewModel, ids: Set<Id>?, asGrid: Boolean) {
    val calendar = AppCalendar.current
    val type = if (vm.showIncome) RecordType.Income else RecordType.Expense
    val range = vm.period.range(calendar)
    val shares = remember(book, vm.period, ids, type) { book.structure(type, range, ids) }
    val total = book.total(type, range, ids)
    val previous = book.total(type, vm.period.previous(calendar).range(calendar), ids)
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            SegmentedButton(!vm.showIncome, { vm.showIncome = false }, SegmentedButtonDefaults.itemShape(0, 2)) { Text(stringResource(R.string.expenses)) }
            SegmentedButton(vm.showIncome, { vm.showIncome = true }, SegmentedButtonDefaults.itemShape(1, 2)) { Text(stringResource(R.string.incomes)) }
        }
        Card(Modifier.fillMaxWidth()) {
            HeroAmount(stringResource(if (vm.showIncome) R.string.received_in_period else R.string.spent_in_period), total, book.baseCurrency) {
                if (vm.period.mode != PeriodMode.All) ChangeBadge(total, previous, growthIsGood = vm.showIncome)
            }
            if (shares.isEmpty()) {
                EmptyHint(stringResource(if (vm.showIncome) R.string.no_incomes else R.string.no_expenses), stringResource(R.string.no_records_in_period), "chart.pie")
            } else {
                PlusLocked("Charts", Modifier.fillMaxWidth().padding(top = 12.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                        SpendingRing(shares, total, book.baseCurrency, stringResource(R.string.total_word), stringResource(R.string.spending_structure), size = 220.dp)
                    }
                }
            }
        }
        if (shares.isNotEmpty()) {
            if (asGrid) {
                shares.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { share -> ShareTile(share, book, Modifier.weight(1f)) { vm.openedCategory = share } }
                        repeat(3 - row.size) { androidx.compose.foundation.layout.Spacer(Modifier.weight(1f)) }
                    }
                }
            } else {
                Card(Modifier.fillMaxWidth(), padding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)) {
                    shares.forEach { share -> ShareRow(share, book) { vm.openedCategory = share } }
                }
            }
        }
    }
}

@Composable
private fun ShareRow(share: CategoryShare, book: Book, onClick: () -> Unit) {
    val tint = share.category?.let { tagColor(it.color) } ?: androidx.compose.ui.graphics.Color.Gray
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        IconBadge(share.category?.icon ?: "questionmark", tint, 36.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row {
                Text(share.category?.name ?: stringResource(R.string.no_category), Modifier.weight(1f), maxLines = 1)
                MoneyText(share.amount, book.baseCurrency)
            }
            ProgressBar(share.share, tint)
        }
        Text("${(share.share * 100).roundToInt()} %", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(40.dp), textAlign = TextAlign.End)
    }
}

@Composable
private fun ShareTile(share: CategoryShare, book: Book, modifier: Modifier, onClick: () -> Unit) {
    val tint = share.category?.let { tagColor(it.color) } ?: androidx.compose.ui.graphics.Color.Gray
    Card(modifier, onClick = onClick, padding = PaddingValues(vertical = 14.dp, horizontal = 6.dp)) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            IconBadge(share.category?.icon ?: "questionmark", tint, 44.dp)
            Text(share.category?.name ?: stringResource(R.string.no_category), fontSize = 12.sp, maxLines = 2, textAlign = TextAlign.Center)
            MoneyText(share.amount, book.baseCurrency, fontSize = 13f)
            Text("${(share.share * 100).roundToInt()} %", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        PlusLocked("Charts") {
            Card(Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.income_and_expenses), fontWeight = FontWeight.SemiBold)
                if (flow.any { it.income > 0 || it.expense > 0 }) {
                    FlowBars(flow, stringResource(R.string.income_and_expenses), Modifier.padding(top = 10.dp))
                } else {
                    EmptyHint(stringResource(R.string.empty_chart_title), stringResource(R.string.empty_chart_message), "chart.bar")
                }
            }
        }
        ReportTable(stringResource(R.string.incomes), rows(RecordType.Income), RecordType.Income, book, period)
        ReportTable(stringResource(R.string.expenses), rows(RecordType.Expense), RecordType.Expense, book, period)
        if (period.mode != PeriodMode.All) Text(stringResource(R.string.report_note), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ReportTable(title: String, rows: List<ReportRow>, type: RecordType, book: Book, period: Period) {
    val total = rows.sumOf { it.current }
    val previousTotal = rows.sumOf { it.previous }
    Card(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
            if (period.mode != PeriodMode.All) ChangeBadge(total, previousTotal, growthIsGood = type == RecordType.Income)
            DirectedMoney(total, book.baseCurrency, type)
        }
        if (rows.isEmpty()) Text(stringResource(R.string.no_records_short), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
        rows.forEach { row ->
            Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                IconBadge(row.category?.icon ?: "questionmark", row.category?.let { tagColor(it.color) } ?: androidx.compose.ui.graphics.Color.Gray, 28.dp)
                Text(row.category?.name ?: stringResource(R.string.no_category), Modifier.weight(1f), maxLines = 1, fontSize = 14.sp)
                if (period.mode != PeriodMode.All) ChangeBadge(row.current, row.previous, growthIsGood = type == RecordType.Income)
                MoneyText(row.current, book.baseCurrency, fontSize = 14f, weight = FontWeight.Normal)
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

// MARK: Обзор года

@Composable
private fun YearOverview(book: Book, ids: Set<Id>?) {
    val calendar = AppCalendar.current
    var year by remember { mutableStateOf(calendar.year(Instant.now())) }
    var more by remember { mutableStateOf(0) }
    val months = remember(book, year, more, ids) { (0..more).flatMap { book.overview(year + it, ids, extend = false) } }
    val hasMore = book.hasOverviewData(year + more + 1, ids)
    val c = HamyonTheme.colors
    BoxWithConstraints {
        val table = maxWidth >= 600.dp
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = { year -= 1; more = 0 }) { Icon(Glyphs.Left, contentDescription = null) }
                Text(year.toString(), fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
                TextButton(onClick = { year += 1; more = 0 }) { Icon(Glyphs.Right, contentDescription = null) }
            }
            if (table) OverviewTable(months, book) else months.forEach { MonthCard(it, book) }
            if (!table) TotalsCard(months, book)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (more > 0) TextButton(onClick = { more -= 1 }) { Icon(Glyphs.Up, contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.hide_word)) }
                if (hasMore) TextButton(onClick = { more += 1 }) { Icon(Glyphs.Down, contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.show_more)) }
            }
            Text(stringResource(R.string.overview_footnote), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun MonthCard(month: OverviewMonth, book: Book) {
    val c = HamyonTheme.colors
    val free = month.free ?: 0
    Card(Modifier.fillMaxWidth()) {
        Text(monthTitle(month.start), fontWeight = FontWeight.SemiBold, fontSize = 18.sp, color = if (free < 0) c.expense else MaterialTheme.colorScheme.onSurface)
        Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AmountLine(stringResource(R.string.incomes), month.income, book.baseCurrency, c.income)
            AmountLine(stringResource(R.string.overview_debts), month.debts, book.baseCurrency, c.loan)
            AmountLine(stringResource(R.string.overview_loans), month.loans, book.baseCurrency, c.loan)
            AmountLine(stringResource(R.string.overview_budget), month.budget, book.baseCurrency, c.expense)
            AmountLine(stringResource(R.string.overview_free), free, book.baseCurrency, if (free < 0) c.expense else c.balance)
        }
    }
}

@Composable
private fun TotalsCard(months: List<OverviewMonth>, book: Book) {
    val c = HamyonTheme.colors
    val free = months.sumOf { it.free ?: 0 }
    Card(Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.overview_total), fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
        Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AmountLine(stringResource(R.string.incomes), months.sumOf { it.income }, book.baseCurrency, c.income)
            AmountLine(stringResource(R.string.overview_debts), months.sumOf { it.debts }, book.baseCurrency, c.loan)
            AmountLine(stringResource(R.string.overview_loans), months.sumOf { it.loans }, book.baseCurrency, c.loan)
            AmountLine(stringResource(R.string.overview_budget), months.sumOf { it.budget }, book.baseCurrency, c.expense)
            AmountLine(stringResource(R.string.overview_free), free, book.baseCurrency, if (free < 0) c.expense else c.balance)
        }
    }
}

@Composable
private fun OverviewTable(months: List<OverviewMonth>, book: Book) {
    val c = HamyonTheme.colors
    val fmt = LocalMoneyFormat.current
    Card(Modifier.fillMaxWidth(), padding = PaddingValues(0.dp)) {
        @Composable
        fun row(cells: List<String>, colors: List<androidx.compose.ui.graphics.Color>, bold: Boolean = false) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp)) {
                cells.forEachIndexed { i, text ->
                    Text(
                        text, Modifier.weight(if (i == 0) 1.3f else 1f), maxLines = 1, fontSize = 13.sp,
                        textAlign = if (i == 0) TextAlign.Start else TextAlign.End, color = colors[i],
                        fontWeight = if (bold || i == 0) FontWeight.SemiBold else FontWeight.Normal,
                    )
                }
            }
        }
        val muted = MaterialTheme.colorScheme.onSurfaceVariant
        val text = MaterialTheme.colorScheme.onSurface
        row(
            listOf(R.string.overview_month, R.string.incomes, R.string.overview_debts, R.string.overview_loans, R.string.overview_budget, R.string.overview_free).map { stringResource(it) },
            List(6) { muted }, bold = true,
        )
        months.forEach { m ->
            val free = m.free ?: 0
            row(
                listOf(monthTitle(m.start), fmt.plain(m.income), fmt.plain(m.debts), fmt.plain(m.loans), fmt.plain(m.budget), fmt.plain(free)),
                listOf(text, c.income, c.loan, c.loan, c.expense, if (free < 0) c.expense else c.balance),
            )
        }
        row(
            listOf(stringResource(R.string.overview_total), fmt.plain(months.sumOf { it.income }), fmt.plain(months.sumOf { it.debts }), fmt.plain(months.sumOf { it.loans }), fmt.plain(months.sumOf { it.budget }), fmt.plain(months.sumOf { it.free ?: 0 })),
            listOf(text, c.income, c.loan, c.loan, c.expense, text), bold = true,
        )
    }
}
