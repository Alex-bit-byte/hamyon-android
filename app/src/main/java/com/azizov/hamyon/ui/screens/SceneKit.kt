package com.azizov.hamyon.ui.screens

import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.azizov.hamyon.ui.theme.HamyonTheme
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/** Движение живых картинок: всё считается от секунд с появления, между кадрами ничего не хранится. */
internal object Motion {
    /** 0 до [start], 1 спустя [length], с замедлением к концу. */
    fun ease(t: Float, start: Float, length: Float): Float {
        val part = ((t - start) / length).coerceIn(0f, 1f)
        return 1f - (1f - part).pow(3)
    }

    /** Как [ease], но чуть проскакивает 1 и возвращается. */
    fun pop(t: Float, start: Float, length: Float = 0.55f): Float {
        val part = ((t - start) / length).coerceIn(0f, 1f) - 1f
        return max(0f, 1f + 2.4f * part * part * part + 1.4f * part * part)
    }

    /** Медленное покачивание вокруг нуля. */
    fun sway(t: Float, size: Float, speed: Float = 1.4f, shift: Float = 0f): Float = sin(t * speed + shift) * size
}

/** В настройках системы отключены анимации: картинки стоят готовыми. */
@Composable
internal fun rememberReduceMotion(): Boolean {
    val resolver = LocalContext.current.contentResolver
    return remember(resolver) { Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
}

/** Секунды с появления; без анимаций — один и тот же момент [still], когда всё уже на местах. */
@Composable
internal fun rememberSceneTime(still: Float = 5.4f): State<Float> {
    val reduce = rememberReduceMotion()
    val time = remember { mutableFloatStateOf(if (reduce) still else 0f) }
    LaunchedEffect(reduce) {
        if (reduce) { time.floatValue = still; return@LaunchedEffect }
        val start = withFrameNanos { it }
        while (true) withFrameNanos { time.floatValue = (it - start) / 1_000_000_000f }
    }
    return time
}

/** Вырастает и проявляется; тени при этом не обрезаются. */
internal fun Modifier.popIn(amount: () -> Float): Modifier = graphicsLayer {
    val value = amount()
    scaleX = max(0.001f, value)
    scaleY = scaleX
    alpha = min(1f, max(0f, value * 1.6f))
    compositingStrategy = CompositingStrategy.ModulateAlpha
}

internal fun Modifier.fade(amount: () -> Float): Modifier = graphicsLayer {
    alpha = amount().coerceIn(0f, 1f)
    compositingStrategy = CompositingStrategy.ModulateAlpha
}

/** Сдвиг в dp, читается при рисовании, без пересборки. */
internal fun Modifier.moved(x: () -> Float = { 0f }, y: () -> Float = { 0f }): Modifier = graphicsLayer {
    translationX = x().dp.toPx()
    translationY = y().dp.toPx()
}

/** Плашка, из которых собраны картинки. */
@Composable
internal fun Modifier.scenePanel(radius: Dp = 24.dp): Modifier {
    val shape = RoundedCornerShape(radius)
    val shade = Color.Black.copy(alpha = 0.3f)
    return shadow(10.dp, shape, ambientColor = shade, spotColor = shade)
        .background(HamyonTheme.colors.card, shape)
        .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f), shape)
}

/** Круглый цветной значок с белым рисунком. */
@Composable
internal fun SceneBadge(icon: ImageVector, color: Color, size: Dp = 44.dp, modifier: Modifier = Modifier) {
    Box(
        modifier.size(size)
            .shadow(6.dp, CircleShape, ambientColor = color, spotColor = color)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(lerp(color, Color.White, 0.18f), color))),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(size * 0.52f)) }
}

/** Подпись внутри картинки: размер свой (картинка масштабируется целиком), одна строка. */
@Composable
internal fun SceneText(
    text: String,
    size: Float,
    modifier: Modifier = Modifier,
    color: Color = LocalContentColor.current,
    weight: FontWeight = FontWeight.SemiBold,
) {
    Text(text, modifier, color = color, fontSize = size.sp, lineHeight = (size * 1.36f).sp, fontWeight = weight, maxLines = 1, softWrap = false)
}

/** Не помещается по ширине — уменьшается целиком, а не переносится и не обрезается. */
internal fun Modifier.shrinkToFit(): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(Constraints(maxHeight = constraints.maxHeight))
    val scale = if (constraints.hasBoundedWidth && placeable.width > constraints.maxWidth) constraints.maxWidth.toFloat() / placeable.width else 1f
    val width = if (scale < 1f) constraints.maxWidth else placeable.width
    layout(width, placeable.height) {
        placeable.placeWithLayer((width - placeable.width) / 2, 0) {
            scaleX = scale
            scaleY = scale
        }
    }
}
