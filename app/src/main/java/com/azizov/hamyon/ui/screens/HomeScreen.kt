package com.azizov.hamyon.ui.screens

import com.azizov.hamyon.ui.components.percentText
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.asPaddingValues
import com.azizov.hamyon.ui.components.reorderable
import com.azizov.hamyon.ui.components.rememberReorderState
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.azizov.hamyon.ui.components.ActionButton
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.Icons
import androidx.compose.material3.LocalContentColor
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import com.azizov.hamyon.ui.format.Glyphs
import androidx.compose.material3.Icon
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import com.azizov.hamyon.ui.components.PullToAdd
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.azizov.hamyon.R
import com.azizov.hamyon.logic.AppCalendar
import com.azizov.hamyon.logic.Book
import com.azizov.hamyon.logic.DashboardWidget
import com.azizov.hamyon.logic.Period
import com.azizov.hamyon.logic.PeriodMode
import com.azizov.hamyon.logic.PlusFeature
import com.azizov.hamyon.logic.RecordType
import com.azizov.hamyon.logic.balance
import com.azizov.hamyon.logic.balanceTrend
import com.azizov.hamyon.logic.budgetCategories
import com.azizov.hamyon.logic.forecast
import com.azizov.hamyon.logic.nextDate
import com.azizov.hamyon.logic.sortedAccounts
import com.azizov.hamyon.logic.status
import com.azizov.hamyon.logic.structure
import com.azizov.hamyon.logic.total
import com.azizov.hamyon.logic.totalBalance
import com.azizov.hamyon.logic.GoalState
import com.azizov.hamyon.ui.LocalContainer
import com.azizov.hamyon.ui.LocalNavigator
import com.azizov.hamyon.ui.bookState
import com.azizov.hamyon.ui.components.AccountTile
import com.azizov.hamyon.ui.components.BalanceChart
import com.azizov.hamyon.ui.components.BudgetSummary
import com.azizov.hamyon.ui.components.Card
import com.azizov.hamyon.ui.components.ChangeBadge
import com.azizov.hamyon.ui.components.EmptyHint
import com.azizov.hamyon.ui.components.GoalSummary
import com.azizov.hamyon.ui.components.HeroAmount
import com.azizov.hamyon.ui.components.IconBadge
import com.azizov.hamyon.ui.components.MoneyText
import com.azizov.hamyon.ui.components.PlannedRow
import com.azizov.hamyon.ui.components.ProgressBar
import com.azizov.hamyon.ui.components.RecordRow
import com.azizov.hamyon.ui.components.SpendingRing
import com.azizov.hamyon.ui.components.TabScreen
import com.azizov.hamyon.ui.format.LocalMoneyFormat
import com.azizov.hamyon.ui.settingsState
import com.azizov.hamyon.ui.theme.HamyonTheme
import com.azizov.hamyon.ui.theme.tagColor
import kotlin.math.roundToInt
import com.azizov.hamyon.ui.theme.HamyonType
import com.azizov.hamyon.ui.theme.HamyonShape

@Composable
fun widgetTitle(widget: DashboardWidget): String = stringResource(
    when (widget) {
        DashboardWidget.BalanceTrend -> R.string.widget_balance_trend
        DashboardWidget.LastRecords -> R.string.widget_last_records
        DashboardWidget.Spending -> R.string.widget_spending
        DashboardWidget.CashFlow -> R.string.widget_cash_flow
        DashboardWidget.Planned -> R.string.widget_planned
        DashboardWidget.Budgets -> R.string.widget_budgets
        DashboardWidget.Goals -> R.string.widget_goals
        DashboardWidget.Frequent -> R.string.widget_frequent
    },
)

fun widgetIcon(widget: DashboardWidget): String = when (widget) {
    DashboardWidget.BalanceTrend -> "chart.line.uptrend.xyaxis"
    DashboardWidget.LastRecords -> "list.bullet"
    DashboardWidget.Spending -> "chart.pie"
    DashboardWidget.CashFlow -> "chart.bar"
    DashboardWidget.Planned -> "calendar"
    DashboardWidget.Budgets -> "gauge"
    DashboardWidget.Goals -> "flag"
    DashboardWidget.Frequent -> "bolt.fill"
}

/** Главная: общий итог, счета плитками, затем выбранные карточки. */
@Composable
fun HomeScreen(onOpenAccount: (String) -> Unit, onAddAccount: () -> Unit, onCustomize: () -> Unit, onTab: (String) -> Unit) {
    val book by bookState()
    val settings by settingsState()
    val nav = LocalNavigator.current
    val container = LocalContainer.current
    val list = androidx.compose.foundation.lazy.rememberLazyListState()
    val statusBar = androidx.compose.foundation.layout.WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    // Зелёный фон — один слой за шапкой и балансом: уезжает вместе с балансом и тает, как пейзаж в 3.0.
    val header = statusBar + com.azizov.hamyon.ui.components.HeroHeaderHeight
    val density = androidx.compose.ui.platform.LocalDensity.current
    val fade = with(density) { 90.dp.toPx() }
    var heroHeight by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    // Сдвиг баланса от прокрутки: 0 или меньше.
    fun shift(): Float {
        val items = list.layoutInfo.visibleItemsInfo
        val hero = items.firstOrNull { it.key == "hero" }
        return when {
            hero != null -> hero.offset.toFloat().coerceAtMost(0f)
            items.isEmpty() -> 0f
            else -> -10_000f
        }
    }
    fun visibility(): Float = (1f + shift() / fade).coerceIn(0f, 1f)
    val faded by remember(list, fade) { androidx.compose.runtime.derivedStateOf { 1f - visibility() } }
    LightStatusBarIcons(faded < 0.5f)
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier.fillMaxWidth().height(header + with(density) { heroHeight.toDp() })
                .graphicsLayer { translationY = shift(); alpha = visibility() }
                .clip(RoundedCornerShape(bottomStart = 30.dp, bottomEnd = 30.dp))
                .background(com.azizov.hamyon.ui.components.heroBrush()),
        )
        // Список начинается под шапкой и обрезается по её нижнему краю.
        PullToAdd(Modifier.fillMaxSize().padding(top = header), onAdd = { nav.openRecord(null, "expense", null) }) {
        LazyColumn(
            Modifier.fillMaxSize(),
            state = list,
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp + com.azizov.hamyon.ui.components.LocalBarInset.current),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "hero") {
                // Шире списка на его боковые отступы: до краёв экрана.
                com.azizov.hamyon.ui.components.HeroCard(
                    stringResource(R.string.total_balance), book.totalBalance(), book.baseCurrency, flush = true,
                    modifier = Modifier.layout { measurable, constraints ->
                        val side = 16.dp.roundToPx()
                        val width = constraints.maxWidth + side * 2
                        val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
                        layout(constraints.maxWidth, placeable.height) { placeable.place(-side, 0) }
                    }
                        .onSizeChanged { heroHeight = it.height }
                        // Белый текст гаснет вместе с фоном.
                        .graphicsLayer { alpha = visibility() },
                )
            }
            item {
                // Баннер и счета одним пунктом: пустой баннер не добавляет отступа.
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    BankProblemBanner(onFix = { nav.openRoute("settings/bank") })
                    if (DashboardWidget.BalanceTrend in book.widgets) {
                        MonthTrend(book) { StatsNav.requested = StatsPage.Balance; onTab("statistics") }
                    }
                    ForecastStrip(book)
                    AccountsGrid(book, onOpenAccount, onAddAccount)
                }
            }
            // График динамики уже наверху, второй карточкой его не повторяем.
            items(book.widgets.filter { it != DashboardWidget.BalanceTrend }) { widget -> WidgetCard(widget, book, onTab) }
            item {
                Card(Modifier.fillMaxWidth(), onClick = onCustomize, padding = PaddingValues(14.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        Icon(Glyphs.Slider, contentDescription = null, tint = HamyonTheme.colors.accent, modifier = Modifier.size(20.dp))
                        Text(
                            "  " + stringResource(R.string.customize_home),
                            color = HamyonTheme.colors.accent, fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
        }
        com.azizov.hamyon.ui.components.HeroHeader(com.azizov.hamyon.ui.format.todayCaption(), faded) {
            ActionButton(onClick = { container.settings.update { it.copy(hideAmounts = !it.hideAmounts) } }) {
                Icon(if (settings.hideAmounts) Glyphs.EyeSlash else Glyphs.Eye, contentDescription = stringResource(if (settings.hideAmounts) R.string.show_amounts else R.string.hide_amounts))
            }
            ActionButton(onClick = { nav.openRoute("notifications") }) { Icon(Glyphs.Bell, contentDescription = stringResource(R.string.notifications)) }
            ActionButton(onClick = { nav.openRoute("settings") }) { Icon(Glyphs.Gear, contentDescription = stringResource(R.string.settings)) }
        }
    }
}

/** Изменение с начала месяца и линия месяца с прогнозом. Касание открывает статистику. */
@Composable
private fun MonthTrend(book: Book, onOpen: () -> Unit) {
    val c = HamyonTheme.colors
    val calendar = AppCalendar.current
    val month = remember { Period(PeriodMode.Month, java.time.Instant.now()) }
    val range = month.range(calendar)
    val points = remember(book) { book.balanceTrend(month) }
    val forecast = remember(book) { book.forecast(range) }
    val change = com.azizov.hamyon.logic.changeAgainst(book.totalBalance(), book.totalBalance(range.start))?.takeIf { !it.isNaN() && !it.isInfinite() }
    Column(Modifier.clickable(onClickLabel = stringResource(R.string.widget_balance_trend), onClick = onOpen)) {
        if (change != null) {
            val up = change >= 0
            val value = String.format(com.azizov.hamyon.system.AppLocale.locale, "%.1f", kotlin.math.abs(change)).replace(",0", "")
            val tint = if (up) c.income else c.expense
            Row(Modifier.padding(start = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Icon(if (up) Glyphs.ArrowUp else Glyphs.ArrowDown, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
                Text(stringResource(R.string.change_since_month_start, value), color = tint, fontSize = HamyonType.Label, fontWeight = FontWeight.Bold)
            }
        }
        com.azizov.hamyon.ui.components.Trajectory(points, range, forecast?.end, stringResource(R.string.balance_chart), Modifier.padding(top = 8.dp))
    }
}

/** Прогноз под балансом: остаток к концу месяца и сколько можно отложить. Без прогноза полосы нет. */
@Composable
private fun ForecastStrip(book: Book) {
    val c = HamyonTheme.colors
    val calendar = AppCalendar.current
    val hidden = LocalMoneyFormat.current.hidden
    val range = remember { Period(PeriodMode.Month, java.time.Instant.now()).range(calendar) }
    val forecast = remember(book) { book.forecast(range) } ?: return
    // Без копеек: это оценка.
    val whole = remember(hidden) { com.azizov.hamyon.ui.format.MoneyFormat(showDecimals = false, hidden = hidden) }
    Column {
        androidx.compose.material3.HorizontalDivider(color = c.stroke)
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            ForecastCell(stringResource(R.string.hero_end_of_month), "≈ " + whole.plain(forecast.end), if (forecast.end < 0) c.expense else MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
            if (forecast.daysLeft > 0 && forecast.savings > 0) {
                androidx.compose.material3.VerticalDivider(color = c.stroke)
                ForecastCell(stringResource(R.string.hero_can_save), "≈ " + whole.plain(forecast.savings), c.accent, Modifier.weight(1f).padding(start = 18.dp))
            }
        }
        androidx.compose.material3.HorizontalDivider(color = c.stroke)
    }
}

@Composable
private fun ForecastCell(title: String, value: String, tint: androidx.compose.ui.graphics.Color, modifier: Modifier) {
    Column(modifier.padding(vertical = 12.dp, horizontal = 4.dp)) {
        Text(title, fontSize = HamyonType.Label, fontWeight = FontWeight.SemiBold, color = HamyonTheme.colors.mute)
        Text(value, fontSize = HamyonType.Title, fontWeight = FontWeight.ExtraBold, color = tint, maxLines = 1)
    }
}

/** Открыта ли главная с цветным верхом: по этому корень красит значки строки состояния. */
val LocalHeroStatusBar = androidx.compose.runtime.staticCompositionLocalOf { androidx.compose.runtime.mutableStateOf(false) }

@Composable
private fun LightStatusBarIcons(light: Boolean) {
    val shown = LocalHeroStatusBar.current
    androidx.compose.runtime.DisposableEffect(shown, light) {
        shown.value = light
        onDispose { shown.value = false }
    }
}

@Composable
private fun AccountsGrid(book: Book, onOpen: (String) -> Unit, onAdd: () -> Unit) {
    val c = HamyonTheme.colors
    val accounts = book.sortedAccounts()
    val byId = accounts.associateBy { it.id }
    // Удержать плитку и перетащить — поменять счета местами; порядок тот же, что в «Настройки → Счета».
    val container = LocalContainer.current
    val reorder = rememberReorderState(accounts.map { it.id }) { container.store.moveAccounts(it) }
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(reorder.dragged) { if (reorder.dragged != null) haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
    // Столько колонок, сколько влезает плиток шириной от 150; на широких экранах (от 600 dp) от 190, чтобы имя
    // счёта не обрезалось рядом со свободным местом (как `tileMinimum` на iPhone).
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth()) {
    val minimum = if (maxWidth.value > 600f) 190f else 150f
    val columns = maxOf(1, ((maxWidth.value + 12f) / (minimum + 12f)).toInt())
    Layout(
        content = {
            reorder.items.forEach { id ->
                val account = byId[id] ?: return@forEach
                key(id) {
                    AccountTile(account, book.balance(id), Modifier.reorderable(reorder, id)) {
                        // Отпускание после перетаскивания не должно открывать счёт.
                        if (reorder.dragged == null) onOpen(id.toString())
                    }
                }
            }
            // Последней идёт «+ Счёт».
            // Высоту берёт у невидимой копии обычной плитки, чтобы «+ Счёт» был вровень с остальными.
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(HamyonShape.M)
                    // Пунктир, а не яркая рамка: это кнопка добавления, а не выбранный счёт.
                    .drawBehind {
                        val line = 1.5.dp.toPx()
                        drawRoundRect(
                            c.mute.copy(alpha = 0.55f), topLeft = Offset(line / 2, line / 2), size = Size(size.width - line, size.height - line),
                            cornerRadius = CornerRadius(20.dp.toPx() - line / 2),
                            style = Stroke(line, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx()))),
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                if (accounts.isNotEmpty()) {
                    Box(Modifier.alpha(0f).clearAndSetSemantics {}) { AccountTile(accounts.first(), 0L, Modifier.fillMaxWidth()) {} }
                } else {
                    Spacer(Modifier.heightIn(min = 90.dp))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Glyphs.Plus, contentDescription = null, tint = c.accent, modifier = Modifier.size(22.dp))
                    Text(stringResource(R.string.account), color = c.accent, fontWeight = FontWeight.SemiBold)
                }
                // Нажатие ловит слой сверху: иначе его забирает невидимая копия плитки.
                val addLabel = stringResource(R.string.add_account)
                Box(Modifier.matchParentSize().clickable(onClick = onAdd).semantics { contentDescription = addLabel })
            }
        },
    ) { measurables, constraints ->
        val gap = 10.dp.roundToPx()
        val cell = (constraints.maxWidth - gap * (columns - 1)) / columns
        val rows = measurables.map { it.measure(Constraints.fixedWidth(cell)) }.chunked(columns)
        val heights = rows.map { row -> row.maxOf { it.height } }
        layout(constraints.maxWidth, heights.sum() + gap * (rows.size - 1)) {
            var y = 0
            rows.forEachIndexed { index, row ->
                row.forEachIndexed { column, tile -> tile.placeRelative(column * (cell + gap), y) }
                y += heights[index] + gap
            }
        }
    }
    }
}

/** Одна карточка главной. */
@Composable
private fun WidgetCard(widget: DashboardWidget, book: Book, onTab: (String) -> Unit) {
    val nav = LocalNavigator.current
    val month = remember { Period(PeriodMode.Month, java.time.Instant.now()) }
    val target = when (widget) {
        DashboardWidget.LastRecords -> "records"
        DashboardWidget.BalanceTrend, DashboardWidget.Spending, DashboardWidget.CashFlow -> "statistics"
        else -> "plans"
    }
    Card(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(widgetTitle(widget), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            TextButton(onClick = {
                when (widget) {
                    DashboardWidget.Planned -> nav.openRoute("plans/planned")
                    DashboardWidget.Budgets -> nav.openRoute("plans/budgets")
                    DashboardWidget.Goals -> nav.openRoute("plans/goals")
                    DashboardWidget.BalanceTrend -> { StatsNav.requested = StatsPage.Balance; onTab(target) }
                    DashboardWidget.Spending -> { StatsNav.requested = StatsPage.Spending; onTab(target) }
                    else -> onTab(target)
                }
            }) { Text(stringResource(R.string.all)) }
        }
        when (widget) {
            DashboardWidget.BalanceTrend -> BalanceTrendWidget(book, month)
            DashboardWidget.LastRecords -> LastRecordsWidget(book)
            DashboardWidget.Spending -> SpendingWidget(book, month)
            DashboardWidget.CashFlow -> CashFlowWidget(book, month)
            DashboardWidget.Planned -> PlannedWidget(book)
            DashboardWidget.Budgets -> BudgetsWidget(book)
            DashboardWidget.Goals -> GoalsWidget(book)
            // Плитки добавляются вместе с блоком «Частые траты».
            DashboardWidget.Frequent -> Unit
        }
    }
}

@Composable
private fun BalanceTrendWidget(book: Book, month: Period) {
    val calendar = AppCalendar.current
    val range = month.range(calendar)
    val points = remember(book) { book.balanceTrend(month) }
    val previous = book.totalBalance(range.start)
    val now = book.totalBalance()
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1f)) {
                com.azizov.hamyon.ui.components.SplitAmount(
                    com.azizov.hamyon.ui.format.LocalMoneyFormat.current.money(now, book.baseCurrency), 30.sp,
                    if (now < 0) HamyonTheme.colors.expense else MaterialTheme.colorScheme.onSurface,
                    MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            ChangeBadge(now, previous)
        }
        Text(stringResource(R.string.since_month_start), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        BalanceChart(points, stringResource(R.string.balance_chart))
    }
}

@Composable
private fun LastRecordsWidget(book: Book) {
    val nav = LocalNavigator.current
    val records = book.records.sortedByDescending { it.date }.take(5)
    if (records.isEmpty()) {
        EmptyHint(stringResource(R.string.empty_records_title), stringResource(R.string.empty_records_message), "square.and.pencil")
    } else {
        Column {
            records.forEach { record -> RecordRow(record, book) { nav.openRecord(record.id.toString(), null, null) } }
        }
    }
}

@Composable
fun SpendingWidget(book: Book, period: Period, limit: Int = 5) {
    val calendar = AppCalendar.current
    val shares = remember(book, period) { book.structure(RecordType.Expense, period.range(calendar)) }
    val fmt = LocalMoneyFormat.current
    if (shares.isEmpty()) {
        EmptyHint(stringResource(R.string.empty_spending_title), stringResource(R.string.empty_spending_message), "chart.pie")
        return
    }
    val total = shares.sumOf { it.amount }
    val shown = shares.take(limit)
    val rest = shares.drop(limit).sumOf { it.amount }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        SpendingRing(shares, total, book.baseCurrency, stringResource(R.string.total_word), stringResource(R.string.spending_structure), size = 150.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            shown.forEach { share ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconBadge(share.category?.icon ?: "questionmark", share.category?.let { tagColor(it.color) } ?: androidx.compose.ui.graphics.Color.Gray, 24.dp)
                    Text(share.category?.name ?: stringResource(R.string.no_category), Modifier.weight(1f), maxLines = 1, fontSize = HamyonType.Label, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    Text(percentText(share.share), fontSize = HamyonType.Label, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (rest > 0) {
                Row {
                    Text(stringResource(R.string.rest_word), Modifier.weight(1f), fontSize = HamyonType.Label, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(fmt.money(rest, book.baseCurrency), fontSize = HamyonType.Label, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun SpendingWidget(book: Book, month: Period) = SpendingWidget(book, month, 5)

@Composable
private fun CashFlowWidget(book: Book, month: Period) {
    val c = HamyonTheme.colors
    val range = month.range(AppCalendar.current)
    val income = book.total(RecordType.Income, range)
    val expense = book.total(RecordType.Expense, range)
    val top = maxOf(income, expense)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        FlowLine(stringResource(R.string.income_in), income, top, c.income, book.baseCurrency)
        FlowLine(stringResource(R.string.expense_out), expense, top, c.expense, book.baseCurrency)
        Row {
            Text(stringResource(R.string.difference), Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
            MoneyText(income - expense, book.baseCurrency, color = if (income - expense < 0) c.expense else MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
fun FlowLine(title: String, amount: Long, total: Long, tint: androidx.compose.ui.graphics.Color, currency: String) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row {
            Text(title, Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
            MoneyText(amount, currency)
        }
        ProgressBar(if (total > 0) amount.toDouble() / total else 0.0, tint)
    }
}

@Composable
private fun PlannedWidget(book: Book) {
    val upcoming = book.planned.mapNotNull { p -> book.nextDate(p)?.let { p to it } }.sortedBy { it.second }.take(4)
    if (upcoming.isEmpty()) {
        EmptyHint(stringResource(R.string.empty_planned_title), stringResource(R.string.empty_planned_message), "calendar")
    } else {
        Column { upcoming.forEach { (payment, date) -> PlannedRow(payment, date, book) } }
    }
}

@Composable
private fun BudgetsWidget(book: Book) {
    if (book.budgets.isEmpty()) {
        EmptyHint(stringResource(R.string.empty_budgets_title), stringResource(R.string.empty_budgets_message), "gauge")
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            book.budgets.take(4).forEach { budget -> BudgetSummary(budget, book.status(budget), book.baseCurrency, book) }
        }
    }
}

@Composable
private fun GoalsWidget(book: Book) {
    val goals = book.goals.filter { it.state == GoalState.Active }
    if (goals.isEmpty()) {
        EmptyHint(stringResource(R.string.empty_goals_title), stringResource(R.string.empty_goals_message), "flag")
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            goals.take(3).forEach { GoalSummary(it, book.baseCurrency) }
        }
    }
}
