package com.azizov.hamyon.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer

/**
 * Кошелёк Hamyon одним цветом: две карточки за кошельком с застёжкой (reference/ios-design/HamyonMark.swift).
 * Части разделены тонкими зазорами, а не другими цветами, поэтому знак принимает любой цвет.
 */
@Composable
fun HamyonMark(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.aspectRatio(1f).graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }) {
        val side = minOf(size.width, size.height)
        val scale = side / 100f
        val origin = Offset((size.width - side) / 2f, (size.height - side) / 2f)
        fun p(x: Float, y: Float) = Offset(origin.x + x * scale, origin.y + y * scale)
        fun rect(x: Float, y: Float, w: Float, h: Float) = Rect(p(x, y), Size(w * scale, h * scale))
        fun polygon(vararg pts: Pair<Float, Float>): Path = Path().apply {
            moveTo(p(pts[0].first, pts[0].second).x, p(pts[0].first, pts[0].second).y)
            for (i in 1 until pts.size) lineTo(p(pts[i].first, pts[i].second).x, p(pts[i].first, pts[i].second).y)
            close()
        }
        fun uneven(r: Rect, tl: Float, tr: Float, br: Float, bl: Float): Path = Path().apply {
            addRoundRect(RoundRect(r, CornerRadius(tl * scale), CornerRadius(tr * scale), CornerRadius(br * scale), CornerRadius(bl * scale)))
        }
        val gap = 2f * scale
        fun paint(path: Path, rounded: Boolean = false) {
            drawPath(path, color)
            if (rounded) drawPath(path, color, style = Stroke(width = 5f * scale, join = StrokeJoin.Round))
        }
        fun cut(path: Path, rounded: Boolean = false) {
            drawPath(path, Color.Black, style = Stroke(width = gap * 2 + if (rounded) 5f * scale else 0f, join = StrokeJoin.Round), blendMode = BlendMode.Clear)
        }

        // Карточка сзади, затем та, что перед ней.
        paint(polygon(10.5f to 34f, 10.5f to 28f, 18f to 18.5f, 66f to 2.5f, 77f to 8f, 77f to 34f), rounded = true)
        val middle = polygon(19f to 34f, 19f to 28.5f, 23f to 26f, 75f to 13f, 83f to 17f, 83f to 34f)
        cut(middle, rounded = true)
        paint(middle, rounded = true)

        // Кошелёк с вырезом справа.
        val body = uneven(rect(4f, 25f, 94.5f, 74f), 14f, 12f, 19f, 19f)
        cut(body)
        paint(body)
        drawOval(Color.Black, p(81f, 36.5f), Size(38f * scale, 38f * scale), blendMode = BlendMode.Clear)

        // Застёжка с кнопкой.
        val flap = uneven(rect(0f, 48f, 44f, 23f), 3f, 11.5f, 11.5f, 3f)
        cut(flap)
        paint(flap)
        drawOval(Color.Black, p(24.6f, 52f), Size(14f * scale, 14f * scale), blendMode = BlendMode.Clear)
        drawOval(color, p(28.6f, 56f), Size(6f * scale, 6f * scale))
    }
}
