package com.azizov.hamyon.ui.components

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.azizov.hamyon.ui.theme.HamyonTheme
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy

/** То, что лежит под стеклом: содержимое экрана, записанное в слой. Нет значения — стекло рисуется без подложки. */
val LocalBackdrop = compositionLocalOf<Backdrop?> { null }

/** Высота плавающей панели вкладок: сколько нужно оставить внизу списков, чтобы последняя строка не пряталась под ней. */
val LocalBarInset = compositionLocalOf { 0.dp }

/**
 * «Жидкое стекло» как на iPhone: размытие и преломление подложки (размытие с Android 12, преломление с Android 13),
 * сверху полупрозрачный цвет темы. Без подложки или на Android ниже 12 остаётся прежняя полупрозрачная панель с линией.
 */
@Composable
fun Modifier.glass(
    shape: Shape,
    tint: androidx.compose.ui.graphics.Color? = null,
    layerBlock: (androidx.compose.ui.graphics.GraphicsLayerScope.() -> Unit)? = null,
): Modifier {
    val c = HamyonTheme.colors
    val backdrop = LocalBackdrop.current
    val surface = tint ?: c.card
    if (backdrop == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
        return this
            .then(if (layerBlock != null) Modifier.graphicsLayer(layerBlock) else Modifier)
            .clip(shape)
            .background(surface.copy(alpha = 0.92f))
            .border(BorderStroke(1.dp, c.stroke), shape)
    }
    return this.drawBackdrop(
        backdrop = backdrop,
        shape = { shape },
        layerBlock = layerBlock,
        // Кант еле заметный: яркий выбивается на тёмном фоне.
        highlight = { com.kyant.backdrop.highlight.Highlight.Default.copy(alpha = 0.25f) },
        effects = {
            vibrancy()
            blur(28f.dp.toPx())
            lens(14f.dp.toPx(), 28f.dp.toPx())
        },
        onDrawSurface = { drawRect(surface.copy(alpha = 0.94f)) },
    )
}
