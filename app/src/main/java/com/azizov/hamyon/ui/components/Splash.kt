package com.azizov.hamyon.ui.components

import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import com.azizov.hamyon.ui.theme.HamyonTheme
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.composed
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay

/** Куда прилетает значок заставки: место значка на первом экране, если он там есть. */
class SplashTarget(landed: Boolean) {
    var rect by mutableStateOf<Rect?>(null)
    var root by mutableStateOf(IntSize.Zero)
    /** Заставка ушла: до этого значок на экране скрыт, чтобы не было двух. */
    var landed by mutableStateOf(landed)
}

val LocalSplashTarget = compositionLocalOf { SplashTarget(true) }

/** Помечает значок, в который превращается значок заставки. */
fun Modifier.splashDestination(): Modifier = composed {
    val target = LocalSplashTarget.current
    onGloballyPositioned { if (!target.landed) target.rect = it.boundsInRoot() }
        .graphicsLayer { alpha = if (target.landed) 1f else 0f }
}

/**
 * Заставка на фоне приложения: значок появляется, а потом переезжает на своё место на первом экране
 * ([splashDestination]). Если такого места нет, значок чуть вырастает и тает, открывая главный экран.
 */
@Composable
fun SplashOverlay(onFinished: () -> Unit) {
    val target = LocalSplashTarget.current
    val markShown = remember { Animatable(0f) }
    val leave = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        markShown.animateTo(1f, tween(250, easing = LinearOutSlowInEasing))
        delay(650)
        leave.animateTo(1f, tween(550, easing = FastOutSlowInEasing))
        onFinished()
    }
    val size = 150.dp
    val sizePx = with(LocalDensity.current) { size.toPx() }
    val background = HamyonTheme.colors.top
    Box(Modifier.fillMaxSize().onSizeChanged { target.root = it }, contentAlignment = Alignment.Center) {
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = 1f - leave.value }.background(background))
        BrandIcon(
            size,
            Modifier.graphicsLayer {
                val t = leave.value
                val start = 132f / 150f
                val to = target.rect
                if (to != null) {
                    // Центр заставки — центр окна; едем от него к месту значка на экране.
                    val root = target.root
                    translationX = (to.center.x - root.width / 2f) * t
                    translationY = (to.center.y - root.height / 2f) * t
                    scaleX = start + (to.width / sizePx - start) * t
                    scaleY = scaleX
                    alpha = markShown.value
                } else {
                    scaleX = start * (1f + 0.35f * t)
                    scaleY = scaleX
                    alpha = markShown.value * (1f - t)
                }
            },
        )
    }
}
