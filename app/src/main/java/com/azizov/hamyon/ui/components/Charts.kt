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
import com.azizov.hamyon.logic.BalancePoint
import com.azizov.hamyon.logic.CategoryShare
import com.azizov.hamyon.logic.FlowPoint
import com.azizov.hamyon.logic.Minor
import com.azizov.hamyon.ui.format.LocalMoneyFormat
import com.azizov.hamyon.ui.theme.HamyonTheme
import com.azizov.hamyon.ui.theme.tagColor
import com.azizov.hamyon.ui.theme.HamyonType

/** Линия баланса с мягкой заливкой под ней. Рисуется на `Canvas`, без библиотеки графиков. */
@Composable
fun BalanceChart(points: List<BalancePoint>, description: String, modifier: Modifier = Modifier) {
    val c = HamyonTheme.colors
    val fmt = LocalMoneyFormat.current
    if (points.size < 2) {
        Box(modifier.fillMaxWidth().height(140.dp), contentAlignment = Alignment.Center) {
            Text("—", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }
    val min = points.minOf { it.balance }
    val max = points.maxOf { it.balance }
    val span = (max - min).coerceAtLeast(1L).toFloat()
    val grid = MaterialTheme.colorScheme.outline
    val label = MaterialTheme.colorScheme.onSurfaceVariant
    Box(modifier.fillMaxWidth().height(140.dp).semantics { contentDescription = description }) {
        Canvas(Modifier.fillMaxSize()) {
            val left = 0f
            val top = 8.dp.toPx()
            val bottom = size.height - 8.dp.toPx()
            val height = bottom - top
            val stepX = size.width / (points.size - 1)
            fun y(v: Minor) = bottom - (v - min) / span * height
            // Линии сетки: максимум, середина, минимум.
            for (i in 0..2) {
                val gy = top + height * i / 2f
                drawLine(grid, Offset(left, gy), Offset(size.width, gy), strokeWidth = 1.dp.toPx(), alpha = 0.5f)
            }
            val line = Path()
            val area = Path()
            points.forEachIndexed { i, p ->
                val x = left + stepX * i
                val py = y(p.balance)
                if (i == 0) {
                    line.moveTo(x, py)
                    area.moveTo(x, bottom)
                    area.lineTo(x, py)
                } else {
                    val prevX = left + stepX * (i - 1)
                    val prevY = y(points[i - 1].balance)
                    val mid = (prevX + x) / 2f
                    line.cubicTo(mid, prevY, mid, py, x, py)
                    area.cubicTo(mid, prevY, mid, py, x, py)
                }
            }
            area.lineTo(left + stepX * (points.size - 1), bottom)
            area.close()
            drawPath(area, Brush.verticalGradient(listOf(c.chart.copy(alpha = 0.35f), c.chart.copy(alpha = 0.02f)), startY = top, endY = bottom))
            drawPath(line, c.chart, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))
        }
        Text(fmt.compact(max), Modifier.align(Alignment.TopStart), color = label, fontSize = HamyonType.Caption)
        Text(fmt.compact(min), Modifier.align(Alignment.BottomStart), color = label, fontSize = HamyonType.Caption)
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
            Text(fmt.money(total, currency), fontSize = HamyonType.Body, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, maxLines = 1)
        }
    }
}

/** Две линии: доходы и расходы по отрезкам периода, плавные (монотонные), с точками и подписями осей, как на iPhone. */
@Composable
fun FlowBars(points: List<FlowPoint>, description: String, modifier: Modifier = Modifier) {
    val c = HamyonTheme.colors
    val fmt = LocalMoneyFormat.current
    val grid = MaterialTheme.colorScheme.outline
    val label = MaterialTheme.colorScheme.onSurfaceVariant
    if (points.isEmpty()) return
    val maxV = points.maxOf { maxOf(it.income, it.expense) }.coerceAtLeast(1L)
    val byMonth = points.size >= 2 && java.time.Duration.between(points[0].start, points[1].start).toDays() >= 20
    val xText = { p: FlowPoint -> if (byMonth) com.azizov.hamyon.ui.format.monthShort(p.start) else com.azizov.hamyon.ui.format.shortDayMonth(p.start) }
    Column(modifier.fillMaxWidth().semantics { contentDescription = description }) {
        Box(Modifier.fillMaxWidth().height(160.dp)) {
            Canvas(Modifier.fillMaxSize()) {
                val top = 8.dp.toPx()
                val bottom = size.height - 4.dp.toPx()
                val height = bottom - top
                val padX = 6.dp.toPx()
                val width = size.width - padX * 2
                val stepX = if (points.size > 1) width / (points.size - 1) else 0f
                fun x(i: Int) = if (points.size > 1) padX + stepX * i else size.width / 2f
                fun y(v: Long) = bottom - v.toFloat() / maxV * height
                for (i in 0..2) {
                    val gy = top + height * i / 2f
                    drawLine(grid, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1.dp.toPx(), alpha = if (i == 2) 0.9f else 0.4f)
                }
                fun series(values: List<Long>, color: Color) {
                    val xs = values.indices.map { x(it) }
                    val ys = values.map { y(it) }
                    if (values.size > 1) {
                        // Монотонные касательные (Фритч — Карлсон), чтобы линия не выходила за значения.
                        val n = values.size
                        val d = FloatArray(n - 1) { (ys[it + 1] - ys[it]) / (xs[it + 1] - xs[it]) }
                        val m = FloatArray(n)
                        m[0] = d[0]; m[n - 1] = d[n - 2]
                        for (k in 1 until n - 1) m[k] = if (d[k - 1] * d[k] <= 0f) 0f else (d[k - 1] + d[k]) / 2f
                        for (k in 0 until n - 1) {
                            if (d[k] == 0f) { m[k] = 0f; m[k + 1] = 0f } else {
                                val a = m[k] / d[k]; val b = m[k + 1] / d[k]
                                val h = a * a + b * b
                                if (h > 9f) { val t = 3f / kotlin.math.sqrt(h); m[k] = t * a * d[k]; m[k + 1] = t * b * d[k] }
                            }
                        }
                        val line = Path().apply { moveTo(xs[0], ys[0]) }
                        for (k in 0 until n - 1) {
                            val dx = (xs[k + 1] - xs[k]) / 3f
                            line.cubicTo(xs[k] + dx, ys[k] + m[k] * dx, xs[k + 1] - dx, ys[k + 1] - m[k + 1] * dx, xs[k + 1], ys[k + 1])
                        }
                        drawPath(line, color, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
                    }
                    if (points.size <= 31) values.indices.forEach { drawCircle(color, if (points.size > 14) 2.dp.toPx() else 3.5.dp.toPx(), Offset(xs[it], ys[it])) }
                }
                series(points.map { it.income }, c.income)
                series(points.map { it.expense }, c.expense)
            }
            Text(fmt.compact(maxV), Modifier.align(Alignment.TopStart), color = label, fontSize = HamyonType.Caption)
            Text("0", Modifier.align(Alignment.BottomStart), color = label, fontSize = HamyonType.Caption)
        }
        androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween) {
            val picks = if (points.size <= 6) points.indices.toList() else listOf(0, points.size / 4, points.size / 2, points.size * 3 / 4, points.size - 1).distinct()
            picks.forEach { Text(xText(points[it]), color = label, fontSize = HamyonType.Caption) }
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
    val label = c.mute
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
            drawPath(area, Brush.verticalGradient(listOf(c.accent.copy(alpha = 0.28f), c.accent.copy(alpha = 0f))))
            drawPath(line, c.accent, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))
            if (forecastEnd != null) {
                val end = Offset(size.width, y(forecastEnd))
                val mid = (prev.x + end.x) / 2f
                val future = Path().apply { moveTo(prev.x, prev.y); cubicTo(mid, prev.y, mid, end.y, end.x, end.y) }
                drawPath(
                    future, c.accent.copy(alpha = 0.75f),
                    style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 6.dp.toPx()))),
                )
            }
            val dot = Offset(prev.x.coerceIn(9.dp.toPx(), size.width - 9.dp.toPx()), prev.y)
            drawCircle(c.accent.copy(alpha = 0.18f), 9.dp.toPx(), dot)
            drawCircle(c.accent, 4.dp.toPx(), dot)
        }
        // Подписи: начало, сегодня под точкой, конец.
        androidx.compose.ui.layout.Layout(
            content = {
                Text(com.azizov.hamyon.ui.format.shortDayMonth(range.start), color = label, fontSize = HamyonType.Caption)
                Text(androidx.compose.ui.res.stringResource(com.azizov.hamyon.R.string.axis_today), color = c.accent, fontSize = HamyonType.Caption)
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
