package com.azizov.hamyon.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** Режим оформления, как на iPhone: системный, светлый, тёмный и чёрный. */
enum class AppearanceMode { System, Light, Dark, Black }

private val LocalMoneyColors = staticCompositionLocalOf { MoneyColors.Light }

/** Доступ к цветам денег из экранов: `HamyonTheme.money.income`. */
object HamyonTheme {
    val money: MoneyColors
        @Composable @ReadOnlyComposable get() = LocalMoneyColors.current
}

private val LightScheme = lightColorScheme(
    primary = GreenScheme.accentLight,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFBFE0C9),
    onPrimaryContainer = Color(0xFF10301B),
    secondaryContainer = Color(0xFFBFE0C9),
    onSecondaryContainer = Color(0xFF10301B),
    background = GreenScheme.topLight,
    onBackground = Color(0xFF1B1F1C),
    surface = GreenScheme.topLight,
    onSurface = Color(0xFF1B1F1C),
    surfaceContainer = GreenScheme.cardLight,
    surfaceContainerHigh = GreenScheme.bottomLight,
    outlineVariant = GreenScheme.strokeLight,
    error = MoneyColors.Light.expense,
)

private val DarkScheme = darkColorScheme(
    primary = GreenScheme.accentDark,
    onPrimary = Color(0xFF0F1A13),
    primaryContainer = Color(0xFF2F4A39),
    onPrimaryContainer = Color(0xFFD2EBDB),
    secondaryContainer = Color(0xFF2F4A39),
    onSecondaryContainer = Color(0xFFD2EBDB),
    background = GreenScheme.topDark,
    onBackground = Color(0xFFE3E9E5),
    surface = GreenScheme.topDark,
    onSurface = Color(0xFFE3E9E5),
    surfaceContainer = GreenScheme.cardDark,
    surfaceContainerHigh = GreenScheme.bottomDark,
    outlineVariant = GreenScheme.strokeDark,
    error = MoneyColors.Dark.expense,
)

private val BlackScheme = DarkScheme.copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceContainer = GreenScheme.blackCard,
    surfaceContainerHigh = GreenScheme.blackCard,
    outlineVariant = GreenScheme.blackStroke,
)

@Composable
fun HamyonTheme(
    appearance: AppearanceMode = AppearanceMode.System,
    content: @Composable () -> Unit,
) {
    val dark = when (appearance) {
        AppearanceMode.System -> isSystemInDarkTheme()
        AppearanceMode.Light -> false
        AppearanceMode.Dark, AppearanceMode.Black -> true
    }
    val scheme = when {
        appearance == AppearanceMode.Black -> BlackScheme
        dark -> DarkScheme
        else -> LightScheme
    }
    CompositionLocalProvider(LocalMoneyColors provides if (dark) MoneyColors.Dark else MoneyColors.Light) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
