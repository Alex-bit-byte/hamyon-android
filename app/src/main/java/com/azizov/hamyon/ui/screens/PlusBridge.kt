package com.azizov.hamyon.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.azizov.hamyon.R
import com.azizov.hamyon.ui.components.BrandIcon
import com.azizov.hamyon.ui.theme.AppColors
import com.azizov.hamyon.ui.theme.HamyonTheme
import kotlin.math.min
import kotlin.math.roundToInt

/** Ступени перехода: пусто, значок с именем, «Плюс» рядом с именем, полёт в шапку предложения. */
internal enum class BridgeStage { Empty, Logo, Plus, Landing }

private val ICON = 124.dp

/**
 * Между приветственными страницами и предложением: значок и имя приложения выходят одни, к имени присоединяется
 * «Плюс», и оба летят в шапку предложения (на iPhone `PlusBridge`). [icon] и [title] — места в координатах этого слоя.
 */
@Composable
internal fun PlusBridge(stage: BridgeStage, icon: Rect?, title: Rect?, modifier: Modifier = Modifier) {
    val reduce = rememberReduceMotion()
    val accent = HamyonTheme.colors.accent
    val reached = stage >= BridgeStage.Logo
    val whole = stage >= BridgeStage.Plus
    val landed = stage == BridgeStage.Landing && !reduce
    val logoSpring: AnimationSpec<Float> = if (reduce) tween(300) else spring(dampingRatio = 0.68f, stiffness = 130f)
    val plusSpring: AnimationSpec<Float> = if (reduce) tween(300) else spring(dampingRatio = 0.85f, stiffness = 158f)
    val logo by animateFloatAsState(if (reached) 1f else 0f, logoSpring, label = "logo")
    val grown by animateFloatAsState(if (whole) 1f else 0f, plusSpring, label = "plus")
    val glow by animateFloatAsState(if (stage == BridgeStage.Logo || stage == BridgeStage.Plus) 1f else 0f, tween(if (reduce) 250 else 450), label = "glow")
    // Один прогресс на полёт: сначала вбок, потом вверх, чтобы имя обошло значок.
    val flight = remember { Animatable(0f) }
    LaunchedEffect(landed) { if (landed) flight.animateTo(1f, tween(650, easing = LinearEasing)) else flight.snapTo(0f) }
    // Секунды с появления «Плюс»: по ним расходятся круги.
    val ripple = remember { Animatable(0f) }
    LaunchedEffect(stage == BridgeStage.Plus) {
        if (stage == BridgeStage.Plus && !reduce) {
            ripple.snapTo(0f)
            ripple.animateTo(1.5f, tween(1500, easing = LinearEasing))
        }
    }
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, 1f)) {
        BoxWithConstraints(modifier.fillMaxSize().clearAndSetSemantics {}) {
            val width = constraints.maxWidth.toFloat()
            val height = constraints.maxHeight.toFloat()
            val center = Offset(width / 2, height * 0.42f)
            val measurer = rememberTextMeasurer()
            val style = plusTitleStyle(42f)
            val titleSize = measurer.measure(stringResource(R.string.plus_title), style, maxLines = 1, softWrap = false).size
            val nameWidth = measurer.measure("Hamyon", style, maxLines = 1, softWrap = false).size.width
            val px = LocalDensity.current.density
            val room = width - 48f * px
            val fit = min(1f, room / titleSize.width)

            fun eased(start: Float, end: Float): Float {
                val x = ((flight.value - start) / (end - start)).coerceIn(0f, 1f)
                return x * x * (3f - 2f * x)
            }
            fun path(from: Offset, to: Offset?, lag: Float): Offset {
                val end = to ?: from
                return Offset(from.x + (end.x - from.x) * eased(0f, 0.6f), from.y + (end.y - from.y) * eased(lag, lag + 0.65f))
            }

            Canvas(Modifier.fillMaxSize()) {
                val scale = 0.8f + 0.45f * grown * if (stage == BridgeStage.Plus) 1f else 0f
                if (glow > 0f) {
                    val radius = 230.dp.toPx() * scale
                    drawCircle(
                        Brush.radialGradient(
                            0.04f to AppColors.color(6, false).copy(alpha = 0.34f * glow),
                            0.52f to AppColors.color(3, false).copy(alpha = 0.14f * glow),
                            1f to Color.Transparent, center = center, radius = radius,
                        ),
                        radius, center,
                    )
                }
                // Круги выбегают из-под значка.
                if (!reduce && stage == BridgeStage.Plus) {
                    repeat(3) { i ->
                        val time = ripple.value - (0.01f + 0.14f * i)
                        if (time <= 0f) return@repeat
                        val size = 1f + 1.7f * FastOutSlowInEasing.transform(time.coerceAtMost(1f))
                        val light = if (time < 0.08f) 0.55f * time / 0.08f else 0.55f * (1f - (time - 0.08f) / 0.92f)
                        if (light <= 0f) return@repeat
                        val side = ICON.toPx() * size
                        drawRoundRect(
                            accent.copy(alpha = light), center - Offset(side / 2, side / 2), Size(side, side),
                            CornerRadius(side * 0.225f), style = Stroke(1.5.dp.toPx() * size),
                        )
                    }
                }
            }
            Placed({ path(center, icon?.center, 0f) }) {
                BrandIcon(
                    ICON,
                    Modifier.graphicsLayer {
                        val to = icon
                        val base = if (reduce) 1f else 0.55f + 0.45f * logo
                        val scale = if (to != null) base + (to.width / ICON.toPx() - base) * flightScale(flight.value) else base
                        scaleX = scale
                        scaleY = scale
                        alpha = logo.coerceIn(0f, 1f)
                    },
                )
            }
            Placed({ path(Offset(center.x, center.y + 118f * px), title?.center, 0.35f) }) {
                PlusTitle(
                    42f, wave = if (whole && !reduce) 1 else 0,
                    modifier = Modifier
                        .graphicsLayer {
                            val to = title
                            val scale = if (to != null) fit + (to.width / titleSize.width - fit) * flightScale(flight.value) else fit
                            scaleX = scale
                            scaleY = scale
                            alpha = logo.coerceIn(0f, 1f)
                            // Пока «Плюс» нет, посередине стоит одно «Hamyon».
                            translationX = (titleSize.width - nameWidth) / 2f * (1f - grown)
                            translationY = if (reduce) 0f else 26.dp.toPx() * (1f - logo)
                        }
                        .drawWithContent {
                            val shown = nameWidth + 3.dp.toPx() + (titleSize.width - nameWidth + 9.dp.toPx()) * grown
                            // Запас вокруг для букв, поднятых волной.
                            clipRect(left = -12.dp.toPx(), top = -20.dp.toPx(), right = shown, bottom = size.height + 20.dp.toPx()) {
                                this@drawWithContent.drawContent()
                            }
                        },
                )
            }
        }
    }
}

/** Размер меняется всё время полёта, плавно с обоих концов. */
private fun flightScale(progress: Float): Float = CubicBezierEasing(0.42f, 0f, 0.58f, 1f).transform(progress.coerceIn(0f, 1f))

/** Кладёт содержимое серединой в точку [at]; точка читается при раскладке. */
@Composable
private fun Placed(at: () -> Offset, content: @Composable () -> Unit) {
    Layout({ Box { content() } }, Modifier.fillMaxSize()) { measurables, constraints ->
        val placeable = measurables.first().measure(Constraints())
        layout(constraints.maxWidth, constraints.maxHeight) {
            val point = at()
            placeable.place(IntOffset((point.x - placeable.width / 2f).roundToInt(), (point.y - placeable.height / 2f).roundToInt()))
        }
    }
}
