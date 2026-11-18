package com.azizov.hamyon.ui.components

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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay

/** Фон заставки: светлый или тёмный, как LaunchBackground на iPhone. Тот же цвет у окна до загрузки (`themes.xml`). */
val LaunchLight = Color(0xFFEEF4FB)
val LaunchDark = Color(0xFF131D2A)

/**
 * Заставка, продолжающая экран запуска (просто светлый или тёмный): значок приложения появляется, чуть вырастает и тает,
 * а фон растворяется, открывая главный экран (reference/ios-design/SplashView.swift).
 */
@Composable
fun SplashOverlay(onFinished: () -> Unit) {
    val markShown = remember { Animatable(0f) }
    val markGone = remember { Animatable(0f) }
    val backgroundFade = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        markShown.animateTo(1f, tween(250, easing = LinearOutSlowInEasing))
        delay(650)
        coroutineScope {
            async { markGone.animateTo(1f, tween(450, easing = FastOutSlowInEasing)) }
            async { delay(80); backgroundFade.animateTo(1f, tween(400, easing = LinearOutSlowInEasing)) }
        }
        onFinished()
    }
    Box(
        Modifier.fillMaxSize().alpha(1f - backgroundFade.value).background(if (androidx.compose.foundation.isSystemInDarkTheme()) LaunchDark else LaunchLight),
        contentAlignment = Alignment.Center,
    ) {
        BrandIcon(132.dp, Modifier.scale(1f + 0.35f * markGone.value).alpha(markShown.value * (1f - markGone.value)))
    }
}
