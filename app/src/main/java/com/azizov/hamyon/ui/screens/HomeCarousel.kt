package com.azizov.hamyon.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.azizov.hamyon.R
import com.azizov.hamyon.logic.AppCalendar
import com.azizov.hamyon.logic.BalanceForecast
import com.azizov.hamyon.logic.Book
import com.azizov.hamyon.logic.CategoryShare
import com.azizov.hamyon.logic.FlowPoint
import com.azizov.hamyon.logic.HomeChart
import com.azizov.hamyon.logic.Minor
import com.azizov.hamyon.logic.Period
import com.azizov.hamyon.logic.PeriodMode
import com.azizov.hamyon.logic.RecordType
import com.azizov.hamyon.logic.SpendingPace
import com.azizov.hamyon.logic.balanceTrend
import com.azizov.hamyon.logic.cashFlow
import com.azizov.hamyon.logic.changeAgainst
import com.azizov.hamyon.logic.dailyCeiling
import com.azizov.hamyon.logic.forecast
import com.azizov.hamyon.logic.labelledDays
import com.azizov.hamyon.logic.monthlyFlow
import com.azizov.hamyon.logic.spendingPace
import com.azizov.hamyon.logic.structure
import com.azizov.hamyon.logic.totalBalance
import com.azizov.hamyon.system.AppLocale
import com.azizov.hamyon.ui.LocalContainer
import com.azizov.hamyon.ui.components.ShareRing
import com.azizov.hamyon.ui.components.Trajectory
import com.azizov.hamyon.ui.format.LocalMoneyFormat
import com.azizov.hamyon.ui.format.formatDate
import com.azizov.hamyon.ui.format.monthShort
import com.azizov.hamyon.ui.format.shortDayMonth
import com.azizov.hamyon.ui.settingsState
import com.azizov.hamyon.ui.theme.HamyonTheme
import com.azizov.hamyon.ui.theme.tagColor
import java.text.NumberFormat
import java.time.Instant
import kotlin.math.abs
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

/** Высота рисунка на странице карусели: у всех одна, чтобы экран под ней не прыгал. */
private val ChartHeight = 116.dp
/** Столько «кругов» в обе стороны: листать по кругу можно сколько угодно. */
private const val Loops = 2000

@Composable
fun chartTitle(chart: HomeChart): String = stringResource(
    when (chart) {
        HomeChart.Balance -> R.string.home_chart_balance
        HomeChart.Forecast -> R.string.home_chart_forecast
        HomeChart.Days -> R.string.home_chart_days
        HomeChart.Pace -> R.string.home_chart_pace
        HomeChart.Months -> R.string.home_chart_months
        HomeChart.Categories -> R.string.home_chart_categories
    },
)

@Composable
fun chartPurpose(chart: HomeChart): String = stringResource(
    when (chart) {
        HomeChart.Balance -> R.string.home_purpose_balance
        HomeChart.Forecast -> R.string.home_purpose_forecast
        HomeChart.Days -> R.string.home_purpose_days
        HomeChart.Pace -> R.string.home_purpose_pace
        HomeChart.Months -> R.string.home_purpose_months
        HomeChart.Categories -> R.string.home_purpose_categories
    },
)

private fun chartPage(chart: HomeChart): StatsPage = when (chart) {
    HomeChart.Balance, HomeChart.Forecast -> StatsPage.Balance
    HomeChart.Days, HomeChart.Pace, HomeChart.Categories -> StatsPage.Spending
    HomeChart.Months -> StatsPage.Flow
}

/** Точки под каруселью и плитками счетов: открытая вытянута. */
@Composable
internal fun PagerDots(count: Int, open: Int, label: @Composable (Int) -> String, onPick: (Int) -> Unit) {
    val c = HamyonTheme.colors
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
        repeat(count) { index ->
            val on = index == open
            val width by animateDpAsState(if (on) 18.dp else 6.dp, label = "dot")
            val color by animateColorAsState(if (on) c.accent else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.18f), label = "dotColor")
            val name = label(index)
            Box(
                Modifier
                    .selectable(on, role = Role.Tab, interactionSource = remember { MutableInteractionSource() }, indication = null) { onPick(index) }
                    .semantics { contentDescription = name }
                    .padding(horizontal = 4.dp, vertical = 7.dp),
            ) { Box(Modifier.size(width, 6.dp).clip(CircleShape).background(color)) }
        }
    }
}

/** На всю ширину экрана из колонки с отступами по 16. */
internal fun Modifier.fullBleed(): Modifier = layout { measurable, constraints ->
    val side = 16.dp.roundToPx()
    val width = constraints.maxWidth + side * 2
    val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
    layout(constraints.maxWidth, placeable.height) { placeable.place(-side, 0) }
}

/**
 * Верх главной: графики, которые листаются вбок по кругу, и точки под ними. Нажатие открывает статистику.
 * Открытая страница запоминается.
 */
@Composable
fun HomeCarousel(book: Book, onTab: (String) -> Unit) {
    val container = LocalContainer.current
    val settings by settingsState()
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val allowed = HomeChart.parse(settings.homeCharts).filter { container.entitlements.allows(it) }
    // Был выбран только платный, а подписка кончилась: вместо пустого места баланс.
    val charts = allowed.ifEmpty { listOf(HomeChart.Balance) }
    key(charts) {
        val count = charts.size
        val start = if (count > 1) Loops / 2 * count + charts.indexOfFirst { it.name == settings.homeChart }.coerceAtLeast(0) else 0
        val pager = rememberPagerState(initialPage = start) { if (count > 1) Loops * count else 1 }
        LaunchedEffect(pager) {
            snapshotFlow { pager.currentPage % count }.drop(1).collect { index ->
                haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                container.settings.update { it.copy(homeChart = charts[index].name) }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            HorizontalPager(pager, Modifier.fullBleed(), beyondViewportPageCount = 1) { page ->
                val chart = charts[page % count]
                val title = chartTitle(chart)
                Box(
                    Modifier.padding(horizontal = 16.dp).clickable(
                        interactionSource = remember { MutableInteractionSource() }, indication = null, onClickLabel = title,
                    ) {
                        // Пока гид просит полистать, нажатие в статистику не уводит.
                        if (container.guide.step != com.azizov.hamyon.logic.GuideStep.Carousel) {
                            StatsNav.requested = chartPage(chart); onTab("statistics")
                        }
                    },
                ) { ChartPage(chart, book) }
            }
            if (count > 1) {
                PagerDots(count, pager.currentPage % count, label = { chartTitle(charts[it]) }) { index ->
                    scope.launch { pager.animateScrollToPage(pager.currentPage - pager.currentPage % count + index) }
                }
            }
        }
    }
}

/** Одна страница. */
@Composable
private fun ChartPage(chart: HomeChart, book: Book) {
    val c = HamyonTheme.colors
    val fmt = LocalMoneyFormat.current
    val month = remember(book) { Period(PeriodMode.Month, Instant.now()) }
    val range = remember(book) { month.range(AppCalendar.current) }
    when (chart) {
        HomeChart.Balance -> {
            val change = remember(book) { changeAgainst(book.totalBalance(), book.totalBalance(range.start))?.takeIf { it.isFinite() } }
            val points = remember(book) { book.balanceTrend(month) }
            val forecast = remember(book) { book.forecast(range) }
            val note = change?.let {
                val number = NumberFormat.getNumberInstance(AppLocale.locale).apply { maximumFractionDigits = 1 }.format(abs(it))
                stringResource(R.string.home_change_note, (if (it >= 0) "+" else "−") + number)
            }
            ChartFrame(chart, note, if ((change ?: 0.0) >= 0) c.income else c.expense) {
                Trajectory(points, range, forecast?.end, stringResource(R.string.balance_chart))
            }
        }
        HomeChart.Forecast -> {
            val forecast = remember(book) { book.forecast(range) }
            val note = forecast?.let {
                if (it.daysLeft > 1) pluralStringResource(R.plurals.home_days_left, it.daysLeft, it.daysLeft) else stringResource(R.string.home_last_day)
            }
            ChartFrame(chart, note) { if (forecast != null) MonthEnd(forecast, book.baseCurrency) else Nothing() }
        }
        HomeChart.Days -> {
            val days = remember(book) { book.cashFlow(month) }
            val now = Instant.now()
            val today = days.lastOrNull { it.start <= now }?.expense ?: 0
            ChartFrame(chart, stringResource(R.string.home_today_spent, fmt.money(today, book.baseCurrency))) {
                if (days.any { it.expense > 0 }) DayBars(days) else Nothing()
            }
        }
        HomeChart.Pace -> {
            val pace = remember(book) { book.spendingPace() }
            val tint = if ((pace.spentBefore ?: pace.spent) >= pace.spent) c.income else c.expense
            ChartFrame(chart, comparison(pace, book.baseCurrency), tint) {
                if (pace.spent > 0 || pace.spentBefore != null) PaceLines(pace) else Nothing()
            }
        }
        HomeChart.Months -> {
            val months = remember(book) { book.monthlyFlow() }
            val saved = (months.lastOrNull()?.income ?: 0) - (months.lastOrNull()?.expense ?: 0)
            val note = stringResource(R.string.home_this_month, (if (saved > 0) "+" else "") + fmt.money(saved, book.baseCurrency))
            ChartFrame(chart, note, if (saved >= 0) c.income else c.expense) {
                if (months.any { it.income > 0 || it.expense > 0 }) MonthPairs(months) else Nothing()
            }
        }
        HomeChart.Categories -> {
            val shares = remember(book) { book.structure(RecordType.Expense, range) }
            ChartFrame(chart, fmt.money(shares.sumOf { it.amount }, book.baseCurrency)) {
                if (shares.isEmpty()) Nothing() else CategoryRing(shares, book.baseCurrency)
            }
        }
    }
}

@Composable
private fun ChartFrame(chart: HomeChart, note: String?, tint: Color = HamyonTheme.colors.note, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(chartTitle(chart), Modifier.alignByBaseline(), fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            Box(Modifier.weight(1f).alignByBaseline(), contentAlignment = Alignment.CenterEnd) {
                if (note != null) Box(Modifier.shrinkToFit()) {
                    Text(note, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = tint, maxLines = 1, softWrap = false)
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(ChartHeight)) { content() }
    }
}

@Composable
private fun Nothing() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(stringResource(R.string.home_no_spending), fontSize = 15.sp, color = HamyonTheme.colors.note, textAlign = TextAlign.Center)
    }
}

@Composable
private fun comparison(pace: SpendingPace, currency: String): String? {
    val before = pace.spentBefore ?: return null
    val gap = pace.spent - before
    val day = AppCalendar.current.at(pace.comparedDay).format(formatDate("MMMMd"))
    if (gap == 0L) return stringResource(R.string.home_same_as, day)
    val sum = LocalMoneyFormat.current.money(abs(gap), currency)
    return stringResource(if (gap < 0) R.string.home_less_than else R.string.home_more_than, sum, day)
}

/** Даты под графиком одного месяца. */
@Composable
private fun MonthEdges(first: Instant, last: Instant) {
    val note = HamyonTheme.colors.note
    Row(Modifier.fillMaxWidth().height(16.dp).padding(horizontal = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(shortDayMonth(first), fontSize = 11.sp, lineHeight = 14.sp, color = note)
        Text(shortDayMonth(last), fontSize = 11.sp, lineHeight = 14.sp, color = note)
    }
}

/** Что останется к концу месяца и сколько из этого можно отложить; ниже сегодняшние деньги одной полосой. */
@Composable
private fun MonthEnd(forecast: BalanceForecast, currency: String) {
    val c = HamyonTheme.colors
    val accent = c.trend
    val fmt = LocalMoneyFormat.current
    val kept = maxOf(0L, minOf(forecast.now, forecast.end))
    val aside = minOf(kept, maxOf(0L, forecast.savings))
    val change = forecast.end - forecast.now
    val changeTint = (if (change < 0) c.expense else c.income).copy(alpha = 0.75f)
    // Без копеек: это оценка.
    fun rounded(amount: Minor) = "≈ " + fmt.money(amount / 100 * 100, currency)
    Column(Modifier.fillMaxSize().padding(horizontal = 4.dp), verticalArrangement = Arrangement.SpaceBetween) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ForecastNumber(stringResource(R.string.home_left_over), rounded(forecast.end), if (forecast.end < 0) c.expense else MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
            if (forecast.savings > 0) {
                ForecastNumber(stringResource(R.string.home_can_save), rounded(forecast.savings), accent, Modifier.weight(1f))
            } else {
                Text(stringResource(R.string.home_nothing_to_save), Modifier.weight(1f), fontSize = 13.sp, color = c.note)
            }
        }
        ForecastBar(listOf(aside to accent, kept - aside to accent.copy(alpha = 0.3f), abs(change) to changeTint))
        Row(Modifier.height(16.dp).shrinkToFit(), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            if (aside > 0) Legend(stringResource(R.string.home_set_aside), accent)
            if (kept > aside) Legend(stringResource(R.string.home_cushion), accent.copy(alpha = 0.3f))
            if (change != 0L) Legend(stringResource(if (change < 0) R.string.home_will_go else R.string.home_will_come, rounded(abs(change))), changeTint)
        }
    }
}

@Composable
private fun ForecastNumber(title: String, value: String, tint: Color, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, fontSize = 13.sp, color = HamyonTheme.colors.note, maxLines = 1)
        Box(Modifier.shrinkToFit()) { Text(value, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = tint, maxLines = 1, softWrap = false) }
    }
}

@Composable
private fun Legend(title: String, color: Color, line: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(Modifier.size(if (line) 12.dp else 8.dp, if (line) 3.dp else 8.dp).clip(CircleShape).background(color))
        Text(title, fontSize = if (line) 11.sp else 12.sp, lineHeight = 15.sp, color = HamyonTheme.colors.note, maxLines = 1, softWrap = false)
    }
}

@Composable
private fun ForecastBar(parts: List<Pair<Minor, Color>>) {
    Canvas(Modifier.fillMaxWidth().height(16.dp).clip(CircleShape)) {
        val shown = parts.filter { it.first > 0 }
        val total = maxOf(1L, shown.sumOf { it.first }).toFloat()
        // Даже малая часть остаётся видна, место ей уступают крупные.
        val room = size.width - 3.dp.toPx() * maxOf(0, shown.size - 1)
        val widths = shown.map { maxOf(8.dp.toPx(), room * it.first / total) }
        val scale = room / maxOf(1f, widths.sum())
        var x = 0f
        shown.forEachIndexed { index, part ->
            val width = widths[index] * scale
            drawRoundRect(part.second, Offset(x, 0f), Size(width, size.height), CornerRadius(3.dp.toPx()))
            x += width + 3.dp.toPx()
        }
    }
}

/** Столбик на день. День много выше остальных срезан и подписан суммой. */
@Composable
private fun DayBars(days: List<FlowPoint>) {
    val c = HamyonTheme.colors
    val accent = c.trend
    val fmt = LocalMoneyFormat.current
    val measurer = rememberTextMeasurer()
    val labelStyle = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = c.note, fontFamily = MaterialTheme.typography.bodyMedium.fontFamily)
    val top = remember(days) { dailyCeiling(days.map { it.expense }) }
    val labelled = remember(days) { labelledDays(days.map { it.expense }, top) }
    val now = Instant.now()
    val today = days.indexOfLast { it.start <= now }.coerceAtLeast(0)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        // Отдельный слой: разрыв в срезанном столбике стирает только его, а не фон экрана.
        Canvas(Modifier.fillMaxWidth().weight(1f).graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }) {
            val step = size.width / maxOf(1, days.size)
            val width = minOf(14.dp.toPx(), step * 0.62f)
            val head = 16.dp.toPx()
            val full = size.height - head
            days.forEachIndexed { index, day ->
                val x = (index + 0.5f) * step
                val cut = day.expense > top
                val height = if (day.expense > 0) maxOf(width, full * minOf(day.expense, top) / top) else width
                val origin = Offset(x - width / 2, size.height - height)
                val corner = CornerRadius(width / 2)
                if (day.expense > 0) {
                    val strength = if (index == today) 1f else 0.78f
                    drawRoundRect(
                        Brush.verticalGradient(listOf(accent.copy(alpha = strength), accent.copy(alpha = strength * 0.9f)), origin.y, size.height),
                        origin, Size(width, height), corner,
                    )
                } else {
                    // День без трат — точка.
                    drawRoundRect(accent.copy(alpha = if (index > today) 0.14f else 0.28f), origin, Size(width, height), corner)
                }
                if (cut) {
                    drawRect(Color.Black, Offset(origin.x - 1.dp.toPx(), origin.y + 10.dp.toPx()), Size(width + 2.dp.toPx(), 3.dp.toPx()), blendMode = BlendMode.Clear)
                    if (index in labelled) {
                        val text = measurer.measure(fmt.compact(day.expense), labelStyle)
                        val half = text.size.width / 2f
                        drawText(text, topLeft = Offset(x.coerceIn(half, maxOf(half, size.width - half)) - half, maxOf(0f, head / 2 - text.size.height / 2f - 1.dp.toPx())))
                    }
                }
            }
        }
        if (days.isNotEmpty()) MonthEdges(days.first().start, days.last().start)
    }
}

/** Траты, сложенные с первого числа: этот месяц сплошной линией, прошлый пунктиром. */
@Composable
private fun PaceLines(pace: SpendingPace) {
    val c = HamyonTheme.colors
    val accent = c.trend
    val monthDays = remember { java.time.YearMonth.from(AppCalendar.current.at(Instant.now())).lengthOfMonth() }
    val top = maxOf(1L, pace.before.lastOrNull() ?: 0, pace.spent).toFloat()
    val count = (maxOf(2, pace.before.size, pace.now.size, monthDays) - 1).toFloat()
    val monthName = { date: Instant -> AppCalendar.current.at(date).format(formatDate("LLLL")) }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Canvas(Modifier.fillMaxWidth().weight(1f)) {
            val left = 6.dp.toPx()
            fun point(index: Int, sum: Minor) =
                Offset(left + index / count * (size.width - left * 2), size.height - 3.dp.toPx() - sum / top * (size.height - 14.dp.toPx()))
            fun line(sums: List<Minor>) = Path().apply {
                sums.forEachIndexed { index, sum ->
                    val p = point(index, sum)
                    if (index == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
                }
            }
            drawPath(
                line(pace.before), c.mute,
                style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 5.dp.toPx()))),
            )
            if (pace.now.isNotEmpty()) {
                val now = line(pace.now)
                val end = point(pace.now.lastIndex, pace.now.last())
                val area = Path().apply { addPath(now); lineTo(end.x, size.height); lineTo(left, size.height); close() }
                drawPath(area, Brush.verticalGradient(listOf(accent.copy(alpha = 0.26f), accent.copy(alpha = 0f)), 0f, size.height))
                drawPath(now, accent, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawCircle(accent, 4.dp.toPx(), end)
            }
        }
        Row(Modifier.fillMaxWidth().height(16.dp).padding(horizontal = 4.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Legend(monthName(Instant.now()), accent, line = true)
            Legend(monthName(pace.comparedDay), c.mute, line = true)
        }
    }
}

/** Доходы и расходы рядом, месяц за месяцем. */
@Composable
private fun MonthPairs(months: List<FlowPoint>) {
    val c = HamyonTheme.colors
    val top = maxOf(1L, months.maxOfOrNull { maxOf(it.income, it.expense) } ?: 1).toFloat()
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
        months.forEachIndexed { index, month ->
            Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    MonthBar(month.income, top, c.income)
                    MonthBar(month.expense, top, c.expense)
                }
                Text(
                    monthShort(month.start), Modifier.height(16.dp), fontSize = 11.sp, lineHeight = 14.sp, color = c.note, maxLines = 1, softWrap = false,
                    overflow = TextOverflow.Visible, fontWeight = if (index == months.lastIndex) FontWeight.Bold else FontWeight.Normal,
                )
            }
        }
    }
}

/** Круглый столбик на бледной дорожке своего цвета. Пустой месяц — одна дорожка. */
@Composable
private fun MonthBar(amount: Minor, top: Float, color: Color) {
    Canvas(Modifier.width(16.dp).fillMaxHeight()) {
        val corner = CornerRadius(size.width / 2)
        drawRoundRect(color.copy(alpha = 0.13f), cornerRadius = corner)
        if (amount > 0) {
            // Не ниже кружка.
            val height = maxOf(size.width, size.height * amount / top)
            val origin = Offset(0f, size.height - height)
            drawRoundRect(Brush.verticalGradient(listOf(lerp(color, Color.White, 0.14f), color), origin.y, size.height), origin, Size(size.width, height), corner)
        }
    }
}

/** Маленькое кольцо и три крупнейшие категории. */
@Composable
private fun CategoryRing(shares: List<CategoryShare>, currency: String) {
    val rest = shares.drop(3).sumOf { it.amount }
    Row(Modifier.padding(horizontal = 4.dp), horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) {
        ShareRing(shares, Modifier.size(ChartHeight), hole = 0.6f, corner = 3.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            shares.take(3).forEach { share ->
                RingLine(share.category?.name ?: stringResource(R.string.no_category), share.amount, currency, share.category?.let { tagColor(it.color) } ?: Color.Gray)
            }
            if (rest > 0) RingLine(stringResource(R.string.rest_word), rest, currency, HamyonTheme.colors.mute)
        }
    }
}

@Composable
private fun RingLine(name: String, amount: Minor, currency: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(name, Modifier.weight(1f).padding(end = 6.dp), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(LocalMoneyFormat.current.money(amount, currency), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}
