package com.azizov.hamyon.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.azizov.hamyon.R
import com.azizov.hamyon.logic.AppCalendar
import com.azizov.hamyon.logic.FlowPoint
import com.azizov.hamyon.logic.Period
import com.azizov.hamyon.logic.PeriodMode
import com.azizov.hamyon.logic.RecordType
import com.azizov.hamyon.ui.components.Card
import com.azizov.hamyon.ui.components.DirectedMoney
import com.azizov.hamyon.ui.components.EmptyHint
import com.azizov.hamyon.ui.components.chartStep
import com.azizov.hamyon.ui.components.monotonePath
import com.azizov.hamyon.ui.format.LocalMoneyFormat
import com.azizov.hamyon.ui.format.formatDate
import com.azizov.hamyon.ui.theme.HamyonTheme
import com.azizov.hamyon.ui.theme.HamyonType
import java.time.Instant
import kotlin.math.ceil
import kotlin.math.roundToInt

private const val DAY = 86_400L

/**
 * Доходы и расходы двумя линиями за период, по точке на день (для года — на месяц), с осями. Длинный период
 * не сжимается, а листается вбок: сразу видно полгода, две недели или всю неделю.
 */
@Composable
internal fun IncomeExpenseCard(points: List<FlowPoint>, period: Period, currency: String) {
    val c = HamyonTheme.colors
    val byMonth = period.flowsByMonth
    val hasData = points.any { it.income > 0 || it.expense > 0 }
    Card(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.income_and_expenses), Modifier.weight(1f), fontWeight = FontWeight.SemiBold, fontSize = HamyonType.Body)
                Legend(stringResource(R.string.incomes), c.income)
                Legend(stringResource(R.string.expenses), c.expense)
            }
            if (!hasData) {
                EmptyHint(stringResource(R.string.empty_chart_title), stringResource(R.string.empty_chart_message), "chart.bar")
                return@Column
            }
            // Сколько периода видно сразу.
            val visible = (if (byMonth) 183 else if (period.mode == PeriodMode.Week) 7 else 15) * DAY
            val unit = (if (byMonth) 31 else 1) * DAY
            val first = points.first().start.epochSecond
            val domain = points.last().start.epochSecond - first + unit
            val scrolls = domain > visible + 1
            FlowChart(points, byMonth, period.mode == PeriodMode.Week, visible, unit, maxOf(domain, visible))
            if (scrolls) Text(stringResource(R.string.stats_swipe_chart), fontSize = HamyonType.Caption, color = c.note)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(R.string.overview_total), Modifier.weight(1f), color = c.note, fontSize = 15.sp)
                DirectedMoney(points.sumOf { it.income }, currency, RecordType.Income)
                Text("·", color = c.mute)
                DirectedMoney(points.sumOf { it.expense }, currency, RecordType.Expense)
            }
        }
    }
}

@Composable
private fun Legend(title: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(Modifier.size(8.dp).background(color, CircleShape))
        Text(title, fontSize = HamyonType.Caption, color = HamyonTheme.colors.note)
    }
}

@Composable
private fun FlowChart(points: List<FlowPoint>, byMonth: Boolean, week: Boolean, visible: Long, unit: Long, domain: Long) {
    val c = HamyonTheme.colors
    val fmt = LocalMoneyFormat.current
    val measurer = rememberTextMeasurer()
    val style = MaterialTheme.typography.bodySmall.copy(fontSize = HamyonType.Caption, color = c.note)
    val axis = c.note.copy(alpha = 0.55f)
    val grid = MaterialTheme.colorScheme.outline
    val top = points.maxOf { maxOf(it.income, it.expense) }.coerceAtLeast(1L)
    val step = chartStep(top / 3.0)
    val max = step * ceil(top / step.toDouble()).toLong()
    val ticks = (0..(max / step).toInt()).map { it * step }
    val labels = ticks.map { measurer.measure(fmt.compact(it), style) }
    val description = stringResource(R.string.stats_flow_chart)
    val density = LocalDensity.current
    val axisWidth = with(density) { labels.maxOf { it.size.width }.toDp() + 6.dp }
    val height = 200.dp
    // Снизу место под подписи дат, сверху под половину верхней подписи.
    val bottomSpace = 18.dp
    val topSpace = 8.dp
    Row(Modifier.fillMaxWidth().semantics { contentDescription = description }) {
        Canvas(Modifier.width(axisWidth).height(height)) {
            val bottom = size.height - bottomSpace.toPx()
            val plot = bottom - topSpace.toPx()
            ticks.forEachIndexed { i, value ->
                val y = bottom - value.toFloat() / max * plot
                drawText(labels[i], topLeft = Offset(size.width - labels[i].size.width - 6.dp.toPx(), y - labels[i].size.height / 2f))
            }
        }
        BoxWithConstraints(Modifier.weight(1f)) {
            val width = maxWidth * (domain.toFloat() / visible)
            val scroll = rememberScrollState()
            val first = points.first().start.epochSecond
            val last = points.last().start.epochSecond
            val viewport = with(density) { maxWidth.toPx() }
            // Открывается на последнем отрезке до сегодняшнего дня (или на конце прошлого периода).
            LaunchedEffect(first, last, viewport) {
                val end = Instant.now().epochSecond.coerceIn(first, last)
                val left = (end - visible + unit - first).coerceAtLeast(0)
                scroll.scrollTo((left.toFloat() / visible * viewport).roundToInt())
            }
            Canvas(Modifier.horizontalScroll(scroll).width(width).height(height)) {
                val bottom = size.height - bottomSpace.toPx()
                val plot = bottom - topSpace.toPx()
                fun x(p: FlowPoint) = (p.start.epochSecond - first + unit / 2f) / domain * size.width
                fun y(v: Long) = bottom - v.toFloat() / max * plot
                ticks.forEach { drawLine(if (it == 0L) axis else grid, Offset(0f, y(it)), Offset(size.width, y(it)), 1.dp.toPx()) }
                // Подписи по оси дат: месяцы, дни недели или каждое второе число.
                val format = formatDate(if (byMonth) "LLL" else if (week) "ccc" else "d")
                val every = if (byMonth || week) 1 else 2
                val dash = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 3.dp.toPx()))
                points.forEachIndexed { i, p ->
                    if (i % every != 0) return@forEachIndexed
                    val label = measurer.measure(AppCalendar.current.at(p.start).format(format), style)
                    drawLine(grid, Offset(x(p), topSpace.toPx()), Offset(x(p), bottom), 1.dp.toPx(), pathEffect = dash)
                    val left = (x(p) - label.size.width / 2f).coerceIn(0f, (size.width - label.size.width).coerceAtLeast(0f))
                    drawText(label, topLeft = Offset(left, bottom + 4.dp.toPx()))
                }
                fun series(value: (FlowPoint) -> Long, color: Color) {
                    val dots = points.map { Offset(x(it), y(value(it))) }
                    val line = Path().apply { monotonePath(dots) }
                    drawPath(line, color, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                    if (points.size <= 31) dots.forEach { drawCircle(color, if (points.size > 14) 2.dp.toPx() else 3.dp.toPx(), it) }
                }
                series({ it.income }, c.income)
                series({ it.expense }, c.expense)
            }
            // Вертикальная ось по левому краю поля.
            Box(Modifier.padding(top = topSpace).width(1.dp).height(height - topSpace - bottomSpace).background(axis))
        }
    }
}
