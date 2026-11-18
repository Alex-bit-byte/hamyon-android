package com.azizov.hamyon.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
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
        Text(fmt.compact(max), Modifier.align(Alignment.TopStart), color = label, fontSize = 11.sp)
        Text(fmt.compact(min), Modifier.align(Alignment.BottomStart), color = label, fontSize = 11.sp)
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
    val neutral = MaterialTheme.colorScheme.outline
    val colors = shares.map { share -> share.category?.let { tagColor(it.color) } ?: neutral }
    Box(modifier.size(size).semantics { contentDescription = description }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = this.size.minDimension * 0.19f
            val inset = stroke / 2f
            val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
            var start = -90f
            val gap = if (shares.size > 1) 1.5f else 0f
            shares.forEachIndexed { i, share ->
                val sweep = (share.share * 360f).toFloat()
                drawArc(
                    color = colors[i], startAngle = start + gap / 2, sweepAngle = (sweep - gap).coerceAtLeast(0.5f), useCenter = false,
                    topLeft = Offset(inset, inset), size = arcSize, style = Stroke(width = stroke, cap = StrokeCap.Butt),
                )
                start += sweep
            }
        }
        androidx.compose.foundation.layout.Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(totalLabel, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(fmt.money(total, currency), fontSize = 14.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, maxLines = 1)
        }
    }
}

/** Столбики прихода и ухода по отрезкам периода. */
@Composable
fun FlowBars(points: List<FlowPoint>, description: String, modifier: Modifier = Modifier) {
    val c = HamyonTheme.colors
    val grid = MaterialTheme.colorScheme.outline
    if (points.isEmpty()) return
    val top = points.maxOf { maxOf(it.income, it.expense) }.coerceAtLeast(1L).toFloat()
    Canvas(modifier.fillMaxWidth().height(150.dp).semantics { contentDescription = description }) {
        val bottom = size.height
        drawLine(grid, Offset(0f, bottom), Offset(size.width, bottom), strokeWidth = 1.dp.toPx())
        val slot = size.width / points.size
        val bar = (slot * 0.34f).coerceAtMost(14.dp.toPx())
        points.forEachIndexed { i, p ->
            val cx = slot * (i + 0.5f)
            val hi = p.income / top * (bottom - 4.dp.toPx())
            val he = p.expense / top * (bottom - 4.dp.toPx())
            if (p.income > 0) drawRect(c.income, Offset(cx - bar - 1.dp.toPx(), bottom - hi), Size(bar, hi))
            if (p.expense > 0) drawRect(c.expense, Offset(cx + 1.dp.toPx(), bottom - he), Size(bar, he))
        }
    }
}
