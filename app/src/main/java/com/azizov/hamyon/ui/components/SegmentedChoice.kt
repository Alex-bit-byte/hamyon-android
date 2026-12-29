package com.azizov.hamyon.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.azizov.hamyon.ui.format.Glyphs
import com.azizov.hamyon.ui.theme.HamyonTheme
import com.azizov.hamyon.ui.theme.HamyonType
import kotlinx.coroutines.delay

/** Движение подложки переключателя, как `SegmentedMotion` на iPhone. */
object SegmentedMotion {
    const val DURATION = 280

    /** Кончается точно в срок. Пружина ползла бы и после него. */
    val Slide = CubicBezierEasing(0.35f, 0f, 0.15f, 1f)

    /** Подложка доехала и остановилась, с запасом в пару кадров. */
    const val SETTLED = DURATION + 60
}

/**
 * Выбор одного из нескольких: выбранный залит цветом темы, и заливка переезжает к новому.
 * Белые названия видны только там, где сейчас подложка. Недоступные под подписку отмечены замком ([locked]).
 */
@Composable
fun <T> SegmentedChoice(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    /** Название всего переключателя для TalkBack. */
    label: String? = null,
    locked: (T) -> Boolean = { false },
    enabled: (T) -> Boolean = { true },
) {
    val c = HamyonTheme.colors
    val haptic = LocalHapticFeedback.current
    val index = options.indexOfFirst { it.first == selected }
    val at = animateFloatAsState(index.coerceAtLeast(0).toFloat(), tween(SegmentedMotion.DURATION, easing = SegmentedMotion.Slide), label = "segment")
    val ink = MaterialTheme.colorScheme.onSurface
    val pill = Path()

    fun pillRect(size: Size): RoundRect {
        val width = size.width / options.size.coerceAtLeast(1)
        return RoundRect(at.value * width, 0f, (at.value + 1) * width, size.height, CornerRadius(size.height / 2))
    }

    Box(
        modifier.fillMaxWidth()
            .background(ink.copy(alpha = 0.06f), CircleShape)
            .border(1.dp, ink.copy(alpha = 0.08f), CircleShape)
            .padding(4.dp)
            .then(if (label != null) Modifier.semantics { contentDescription = label } else Modifier),
    ) {
        Row(
            Modifier.fillMaxWidth().drawBehind {
                if (index < 0) return@drawBehind
                val rect = pillRect(size)
                pill.reset()
                pill.addRoundRect(rect)
                // Цветная тень под подложкой.
                drawIntoCanvas { canvas ->
                    val paint = Paint()
                    paint.asFrameworkPaint().apply {
                        color = c.segmentFill[0].toArgb()
                        setShadowLayer(6.dp.toPx(), 0f, 2.dp.toPx(), c.segmentFill[0].copy(alpha = 0.45f).toArgb())
                    }
                    canvas.drawPath(pill, paint)
                }
                drawPath(pill, Brush.horizontalGradient(c.segmentFill, rect.left, rect.right))
                drawPath(pill, Color.White.copy(alpha = 0.18f), style = Stroke(1.dp.toPx()))
            },
        ) {
            options.forEach { (value, title) ->
                SegmentTitle(
                    title, c.note, locked(value),
                    Modifier.weight(1f).alpha(if (enabled(value)) 1f else 0.4f).selectable(
                        value == selected, enabled = enabled(value), role = Role.Tab,
                        // Без притухания под пальцем: название мигало бы перед отъездом подложки.
                        interactionSource = remember { MutableInteractionSource() }, indication = null,
                    ) {
                        if (value != selected) haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        onSelect(value)
                    },
                )
            }
        }
        if (index >= 0) Row(
            Modifier.matchParentSize().clearAndSetSemantics {}.drawWithContent {
                pill.reset()
                pill.addRoundRect(pillRect(size))
                clipPath(pill) { this@drawWithContent.drawContent() }
            },
            horizontalArrangement = Arrangement.Start,
        ) {
            options.forEach { (value, title) -> SegmentTitle(title, Color.White, locked(value), Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun SegmentTitle(title: String, color: Color, locked: Boolean, modifier: Modifier) {
    Row(
        modifier.heightIn(min = 38.dp).padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
    ) {
        BasicText(
            title, Modifier.weight(1f, fill = false),
            style = LocalTextStyle.current.merge(fontSize = HamyonType.Label, fontWeight = FontWeight.Bold, color = color),
            maxLines = 1, overflow = TextOverflow.Ellipsis,
            autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = HamyonType.Label),
        )
        if (locked) Icon(Glyphs.Lock, contentDescription = null, tint = color, modifier = Modifier.size(11.dp))
    }
}

/**
 * То же для тяжёлых страниц: сначала доезжает подложка, и только потом меняется страница. Сборка графиков
 * посреди движения останавливала бы его рывком.
 */
@Composable
fun <T> SettledChoice(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
) {
    var chosen by remember { mutableStateOf(selected) }
    val apply by rememberUpdatedState(onSelect)
    LaunchedEffect(selected) { chosen = selected }
    LaunchedEffect(chosen) {
        if (chosen == selected) return@LaunchedEffect
        delay(SegmentedMotion.SETTLED.toLong())
        apply(chosen)
    }
    SegmentedChoice(options, chosen, { chosen = it }, modifier, label)
}

/** Появляется растворением. Переход держал бы под собой прежнюю страницу: её цифры просвечивали бы. */
@Composable
fun Modifier.fadesIn(): Modifier {
    val shown = remember { Animatable(0f) }
    LaunchedEffect(Unit) { shown.animateTo(1f, tween(220, easing = androidx.compose.animation.core.LinearOutSlowInEasing)) }
    return this.alpha(shown.value)
}
