package com.azizov.hamyon.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.drawText
import com.azizov.hamyon.logic.AppCalendar
import com.azizov.hamyon.logic.BalancePoint
import com.azizov.hamyon.logic.CategoryShare
import com.azizov.hamyon.logic.Minor
import com.azizov.hamyon.ui.format.LocalMoneyFormat
import com.azizov.hamyon.ui.theme.HamyonTheme
import com.azizov.hamyon.ui.theme.tagColor
import com.azizov.hamyon.ui.theme.HamyonType

/** Круглый шаг оси: 1, 2, 2,5 или 5 с нужным числом нулей. */
fun chartStep(raw: Double): Long {
    val magnitude = Math.pow(10.0, kotlin.math.floor(kotlin.math.log10(raw.coerceAtLeast(1.0))))
    val step = listOf(1.0, 2.0, 2.5, 5.0, 10.0).first { it * magnitude >= raw }
    return (step * magnitude).toLong().coerceAtLeast(1L)
}

/** Плавная линия через точки: монотонные касательные (Фритч — Карлсон) не дают ей выйти за значения. */
fun Path.monotonePath(points: List<Offset>) {
    if (points.isEmpty()) return
    moveTo(points[0].x, points[0].y)
    val n = points.size
    if (n < 2) return
    val d = FloatArray(n - 1) { (points[it + 1].y - points[it].y) / (points[it + 1].x - points[it].x).coerceAtLeast(0.001f) }
    val m = FloatArray(n)
    m[0] = d[0]; m[n - 1] = d[n - 2]
    for (k in 1 until n - 1) m[k] = if (d[k - 1] * d[k] <= 0f) 0f else (d[k - 1] + d[k]) / 2f
    for (k in 0 until n - 1) {
        if (d[k] == 0f) {
            m[k] = 0f; m[k + 1] = 0f
        } else {
            val a = m[k] / d[k]
            val b = m[k + 1] / d[k]
            val h = a * a + b * b
            if (h > 9f) {
                val t = 3f / kotlin.math.sqrt(h)
                m[k] = t * a * d[k]; m[k + 1] = t * b * d[k]
            }
        }
    }
    for (k in 0 until n - 1) {
        val dx = (points[k + 1].x - points[k].x) / 3f
        cubicTo(points[k].x + dx, points[k].y + m[k] * dx, points[k + 1].x - dx, points[k + 1].y - m[k + 1] * dx, points[k + 1].x, points[k + 1].y)
    }
}

/** Линия баланса с мягкой заливкой под ней и осями: суммы справа, даты снизу. */
@Composable
fun BalanceChart(points: List<BalancePoint>, description: String, modifier: Modifier = Modifier, height: Dp = 140.dp) {
    val c = HamyonTheme.colors
    val fmt = LocalMoneyFormat.current
    if (points.size < 2) {
        Box(modifier.fillMaxWidth().height(height), contentAlignment = Alignment.Center) {
            Text("—", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    val style = MaterialTheme.typography.bodySmall.copy(fontSize = HamyonType.Caption, color = c.note)
    val grid = MaterialTheme.colorScheme.outline
    // Заливка идёт от нуля, поэтому ноль всегда на оси.
    val low = minOf(0L, points.minOf { it.balance })
    val high = maxOf(0L, points.maxOf { it.balance })
    val step = chartStep((high - low).coerceAtLeast(1L) / 4.0)
    val min = Math.floorDiv(low, step) * step
    val max = -Math.floorDiv(-high, step) * step
    val span = (max - min).coerceAtLeast(1L).toFloat()
    val ticks = (0..((max - min) / step).toInt()).map { min + it * step }
    val labels = ticks.map { measurer.measure(fmt.compact(it), style) }
    val first = points.first().date.epochSecond
    val length = (points.last().date.epochSecond - first).coerceAtLeast(1L)
    val days = (length / 86_400).toInt()
    // Подписи дат: через два дня, неделю, месяц или четвертью периода.
    val every = when {
        days <= 8 -> 2
        days <= 45 -> 7
        days <= 130 -> 30
        else -> days / 4
    }.coerceAtLeast(1)
    val format = com.azizov.hamyon.ui.format.formatDate(if (days > 400) "yMMM" else "MMMd")
    val dates = (every - 1..days step every).map { day ->
        val at = points.first().date.plusSeconds(day * 86_400L)
        (at.epochSecond - first).toFloat() / length to measurer.measure(AppCalendar.current.at(at).format(format), style)
    }
    Canvas(modifier.fillMaxWidth().height(height).semantics { contentDescription = description }) {
        val right = size.width - labels.maxOf { it.size.width } - 6.dp.toPx()
        val top = 8.dp.toPx()
        val bottom = size.height - 18.dp.toPx()
        fun y(v: Minor) = bottom - (v - min) / span * (bottom - top)
        ticks.forEachIndexed { i, value ->
            drawLine(grid, Offset(0f, y(value)), Offset(right, y(value)), 1.dp.toPx())
            drawText(labels[i], topLeft = Offset(right + 6.dp.toPx(), y(value) - labels[i].size.height / 2f))
        }
        dates.forEach { (part, label) ->
            val x = part * right - label.size.width / 2f
            if (x >= 0 && x + label.size.width <= right) drawText(label, topLeft = Offset(x, bottom + 4.dp.toPx()))
        }
        val dots = points.map { Offset((it.date.epochSecond - first).toFloat() / length * right, y(it.balance)) }
        val line = Path().apply { monotonePath(dots) }
        val area = Path().apply {
            addPath(line)
            lineTo(dots.last().x, y(0))
            lineTo(dots.first().x, y(0))
            close()
        }
        drawPath(area, Brush.verticalGradient(listOf(c.chart.copy(alpha = 0.35f), c.chart.copy(alpha = 0.02f)), startY = top, endY = bottom))
        drawPath(line, c.chart, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))
    }
}

/**
 * Кольцо долей со скруглёнными дольками и зазорами (`ShareRing` на iPhone). [hole] — отверстие как часть радиуса.
 */
@Composable
fun ShareRing(shares: List<CategoryShare>, modifier: Modifier = Modifier, hole: Float = 0.62f, corner: Dp = 4.dp) {
    // Цвета берутся вне Canvas: им нужна тема.
    val colors = shares.map { share -> share.category?.let { tagColor(it.color) } ?: Color.Gray }
    Canvas(modifier) {
        val outer = this.size.minDimension / 2f
        val inner = outer * hole
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        val parts = shares.indices.filter { shares[it].amount > 0 }
        val total = parts.sumOf { shares[it].amount.toDouble() }
        if (total <= 0) return@Canvas
        fun box(radius: Float) = androidx.compose.ui.geometry.Rect(center, radius)
        fun degrees(radians: Float) = Math.toDegrees(radians.toDouble()).toFloat()
        var start = (-Math.PI / 2).toFloat()
        for (i in parts) {
            val angle = (shares[i].amount / total * 2 * Math.PI).toFloat()
            val color = colors[i]
            if (parts.size == 1) {
                drawCircle(color, (outer + inner) / 2, center, style = Stroke(outer - inner))
                break
            }
            // Половина ширины дольки у отверстия: у тонкой дольки меньше и зазор, и скругление.
            val half = inner * kotlin.math.sin(minOf(angle / 2, (Math.PI / 2).toFloat()))
            val gap = minOf(1.5.dp.toPx(), half / 2)
            val round = minOf(corner.toPx(), (half - gap) * 0.9f).coerceAtLeast(0f)
            // Долька меньше на `round` со всех сторон и обведена такой толщиной: углы выходят круглыми.
            val far = outer - round
            val near = inner + round
            val side = gap + round
            val farTurn = kotlin.math.asin(minOf(1f, side / far))
            val nearTurn = kotlin.math.asin(minOf(1f, side / near))
            val slice = Path().apply {
                arcTo(box(far), degrees(start + farTurn), degrees(angle - farTurn * 2), true)
                arcTo(box(near), degrees(start + angle - nearTurn), -degrees(angle - nearTurn * 2), false)
                close()
            }
            drawPath(slice, color)
            drawPath(slice, color, style = Stroke(round * 2, join = androidx.compose.ui.graphics.StrokeJoin.Round))
            start += angle
        }
    }
}

/** Кольцо категорий. В центре подпись «Всего» и сумма. */
@Composable
fun SpendingRing(
    shares: List<CategoryShare>,
    total: Minor,
    currency: String,
    totalLabel: String,
    description: String,
    modifier: Modifier = Modifier,
    size: Dp = 170.dp,
) {
    val fmt = LocalMoneyFormat.current
    Box(modifier.size(size).semantics { contentDescription = description }, contentAlignment = Alignment.Center) {
        ShareRing(shares, Modifier.fillMaxSize())
        androidx.compose.foundation.layout.Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(totalLabel, fontSize = HamyonType.Label, color = MaterialTheme.colorScheme.onSurfaceVariant)
            androidx.compose.foundation.text.BasicText(
                fmt.money(total, currency), Modifier.padding(horizontal = size * 0.23f),
                style = androidx.compose.material3.LocalTextStyle.current.merge(color = MaterialTheme.colorScheme.onSurface, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold),
                maxLines = 1, autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = HamyonType.Body),
            )
        }
    }
}

/**
 * Баланс за месяц одной линией: сплошная — что уже было, пунктир — прогноз до конца периода.
 * `forecastEnd` — остаток на конец по прогнозу; без него рисуется только прошедшее.
 */
@Composable
fun Trajectory(points: List<BalancePoint>, range: com.azizov.hamyon.logic.DateRange, forecastEnd: Minor?, description: String, modifier: Modifier = Modifier) {
    val c = HamyonTheme.colors
    if (points.size < 2) return
    val values = points.map { it.balance } + listOfNotNull(forecastEnd)
    val min = values.min()
    val span = (values.max() - min).coerceAtLeast(1L).toFloat()
    val length = java.time.Duration.between(range.start, range.end).toMillis().coerceAtLeast(1L).toFloat()
    fun part(date: java.time.Instant) = (java.time.Duration.between(range.start, date).toMillis() / length).coerceIn(0f, 1f)
    val today = part(points.last().date)
    val label = c.note
    Column(modifier.fillMaxWidth().semantics(mergeDescendants = true) { contentDescription = description }) {
        Canvas(Modifier.fillMaxWidth().height(96.dp)) {
            val top = 12.dp.toPx()
            val bottom = size.height - 12.dp.toPx()
            fun y(v: Minor) = bottom - (v - min) / span * (bottom - top)
            val line = Path()
            var prev = Offset(part(points.first().date) * size.width, y(points.first().balance))
            line.moveTo(prev.x, prev.y)
            points.drop(1).forEach { p ->
                val next = Offset(part(p.date) * size.width, y(p.balance))
                val mid = (prev.x + next.x) / 2f
                line.cubicTo(mid, prev.y, mid, next.y, next.x, next.y)
                prev = next
            }
            val area = Path().apply {
                addPath(line)
                lineTo(prev.x, size.height)
                lineTo(part(points.first().date) * size.width, size.height)
                close()
            }
            drawPath(area, Brush.verticalGradient(listOf(c.trend.copy(alpha = 0.28f), c.trend.copy(alpha = 0f))))
            drawPath(line, c.trend, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))
            if (forecastEnd != null) {
                val end = Offset(size.width, y(forecastEnd))
                val mid = (prev.x + end.x) / 2f
                val future = Path().apply { moveTo(prev.x, prev.y); cubicTo(mid, prev.y, mid, end.y, end.x, end.y) }
                drawPath(
                    future, c.trend.copy(alpha = 0.75f),
                    style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 6.dp.toPx()))),
                )
            }
            val dot = Offset(prev.x.coerceIn(9.dp.toPx(), size.width - 9.dp.toPx()), prev.y)
            drawCircle(c.trend.copy(alpha = 0.18f), 9.dp.toPx(), dot)
            drawCircle(c.trend, 4.dp.toPx(), dot)
        }
        // Подписи: начало, сегодня под точкой, конец.
        androidx.compose.ui.layout.Layout(
            content = {
                Text(com.azizov.hamyon.ui.format.shortDayMonth(range.start), color = label, fontSize = HamyonType.Caption)
                Text(androidx.compose.ui.res.stringResource(com.azizov.hamyon.R.string.axis_today), color = c.trend, fontSize = HamyonType.Caption)
                Text(com.azizov.hamyon.ui.format.shortDayMonth(range.end.minusSeconds(1)), color = label, fontSize = HamyonType.Caption)
            },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        ) { measurables, constraints ->
            val (start, now, end) = measurables.map { it.measure(constraints.copy(minWidth = 0)) }
            layout(constraints.maxWidth, maxOf(start.height, end.height)) {
                start.place(0, 0)
                end.place(constraints.maxWidth - end.width, 0)
                // «Сегодня» только если не налезает на соседние подписи.
                val x = (today * constraints.maxWidth - now.width / 2f).toInt()
                if (x > start.width + 8 && x + now.width + 8 < constraints.maxWidth - end.width) now.place(x, 0)
            }
        }
    }
}
