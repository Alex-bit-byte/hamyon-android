package com.azizov.hamyon.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import com.azizov.hamyon.logic.AppearanceMode
import com.azizov.hamyon.logic.ThemeColor

private val LocalHamyonColors = staticCompositionLocalOf { buildColors(ThemeColor.Green, dark = false, black = false) }

/** Доступ к цветам из экранов: `HamyonTheme.colors.income`. */
object HamyonTheme {
    val colors: HamyonColors
        @Composable @ReadOnlyComposable get() = LocalHamyonColors.current
}

private fun buildColors(color: ThemeColor, dark: Boolean, black: Boolean): HamyonColors {
    val s = schemeOf(color)
    val accent = if (dark) s.accentDark else s.accentLight
    val card = when {
        black -> lerp(Color(0xFF171717), accent, 0.04f)
        dark -> s.cardDark
        else -> s.cardLight
    }
    val stroke = when {
        black -> lerp(Color(0xFF333333), accent, 0.06f)
        dark -> s.strokeDark
        else -> s.strokeLight
    }
    fun pick(l: Long, d: Long) = Color(0xFF000000 or (if (dark) d else l))
    return HamyonColors(
        accent = accent,
        accentStrong = lerp(s.accentLight, Color.Black, 0.2f),
        top = if (black) Color.Black else if (dark) s.topDark else s.topLight,
        bottom = if (black) Color.Black else if (dark) s.bottomDark else s.bottomLight,
        card = card,
        stroke = stroke,
        black = black,
        dark = dark,
        income = pick(0x4C8561, 0x8FC5A0),
        expense = pick(0xBA6657, 0xE0897A),
        loan = pick(0xA9833F, 0xD6B170),
        saving = pick(0x5F8794, 0x9CC0CC),
        savingsButton = pick(0x2F6FB0, 0x7DB4E8),
        balance = pick(0x5B7488, 0x9DB3C2),
        chart = pick(0x2F6FB0, 0x6FA8E8),
    )
}

private fun materialScheme(c: HamyonColors): ColorScheme {
    val text = if (c.dark) Color(0xFFE6EAE7) else Color(0xFF1B1F1C)
    val base = if (c.dark) {
        darkColorScheme(primary = c.accent, onPrimary = Color(0xFF0F1A13))
    } else {
        lightColorScheme(primary = c.accentStrong, onPrimary = Color.White)
    }
    val container = lerp(c.card, c.accent, if (c.dark) 0.28f else 0.22f)
    return base.copy(
        primaryContainer = container,
        onPrimaryContainer = text,
        secondaryContainer = container,
        onSecondaryContainer = text,
        background = c.top,
        onBackground = text,
        surface = c.top,
        onSurface = text,
        onSurfaceVariant = text.copy(alpha = 0.7f),
        surfaceContainer = c.card,
        surfaceContainerLow = c.card,
        surfaceContainerHigh = c.card,
        surfaceContainerHighest = c.card,
        surfaceVariant = c.card,
        outline = c.stroke,
        outlineVariant = c.stroke,
        error = c.expense,
    )
}

@Composable
fun HamyonTheme(
    color: ThemeColor = ThemeColor.Green,
    appearance: AppearanceMode = AppearanceMode.System,
    content: @Composable () -> Unit,
) {
    val dark = when (appearance) {
        AppearanceMode.System -> isSystemInDarkTheme()
        AppearanceMode.Light -> false
        AppearanceMode.Dark, AppearanceMode.Black -> true
    }
    val colors = buildColors(color, dark, black = appearance == AppearanceMode.Black)
    CompositionLocalProvider(LocalHamyonColors provides colors) {
        val scheme = materialScheme(colors)
        MaterialTheme(colorScheme = scheme) {
            // Цвет текста по умолчанию: без него текст вне Surface остаётся чёрным и в тёмной теме не виден.
            CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides scheme.onSurface, content = content)
        }
    }
}

/** Цвет ярлыка счёта или категории по его номеру. */
@Composable
@ReadOnlyComposable
fun tagColor(index: Int): Color = AppColors.color(index, HamyonTheme.colors.dark)
