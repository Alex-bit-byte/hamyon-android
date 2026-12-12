package com.azizov.hamyon.ui.theme

import androidx.compose.ui.unit.dp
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

private val LocalHamyonColors = staticCompositionLocalOf { buildColors(ThemeColor.Teal, dark = false, black = false) }

/** Доступ к цветам из экранов: `HamyonTheme.colors.income`. */
object HamyonTheme {
    val colors: HamyonColors
        @Composable @ReadOnlyComposable get() = LocalHamyonColors.current
}

private fun buildColors(color: ThemeColor, dark: Boolean, black: Boolean): HamyonColors {
    val accent = accentOf(color, dark)
    val base = accentOf(color, false)
    val bright = accentOf(color, true)
    fun rgb(v: Long) = Color(0xFF000000 or v)
    fun pick(l: Long, d: Long) = rgb(if (dark) d else l)
    val bg = if (black) Color.Black else pick(0xF4F6F3, 0x0C1117)
    val card = if (black) rgb(0x14171C) else pick(0xFFFFFF, 0x171F29)
    return HamyonColors(
        accent = accent,
        accentStrong = strongOf(color),
        top = bg,
        bottom = bg,
        card = card,
        stroke = pick(0xEBEEF2, 0x232D3A),
        segment = if (dark) rgb(0x3A4757) else Color.White,
        mute = pick(0x737E8F, 0x8C97A8),
        soft = lerp(if (dark) bg else card, accent, if (dark) 0.18f else 0.12f),
        bar = if (black) rgb(0x161B22) else pick(0xFFFFFF, 0x1E2834),
        // У жёлтой темы белый текст на ярком акценте не читается.
        button = if (color == ThemeColor.Yellow) strongOf(color) else accent,
        // Как в 2.0: насыщенный цвет темы, без ухода в яркий край.
        hero = strongOf(color).let { listOf(lerp(it, Color.Black, 0.35f), it, lerp(it, Color.White, 0.12f)) },
        fab = listOf(base, lerp(base, bright, 0.7f)),
        black = black,
        dark = dark,
        income = rgb(0x23996A),
        expense = rgb(0xDC5845),
        loan = rgb(0xC48A1E),
        saving = pick(0x3F7F92, 0x7FC4D6),
        savingsButton = if (color == ThemeColor.Yellow) strongOf(color) else accent,
        balance = pick(0x5F7F9C, 0x9DB3C2),
        chart = rgb(0x3B7DD8),
    )
}

private fun materialScheme(c: HamyonColors): ColorScheme {
    val text = if (c.dark) Color(0xFFF1F4F8) else Color(0xFF0E1726)
    val base = if (c.dark) {
        darkColorScheme(primary = c.accent, onPrimary = Color.White)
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
        onSurfaceVariant = c.mute,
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

/** Manrope для всего интерфейса, цифры одной ширины. */
@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
private val Manrope = androidx.compose.ui.text.font.FontFamily(
    listOf(400, 500, 600, 700, 800).map { w ->
        androidx.compose.ui.text.font.Font(
            com.azizov.hamyon.R.font.manrope,
            weight = androidx.compose.ui.text.font.FontWeight(w),
            variationSettings = androidx.compose.ui.text.font.FontVariation.Settings(androidx.compose.ui.text.font.FontVariation.weight(w)),
        )
    },
)

private val AppType = androidx.compose.material3.Typography().let { t ->
    fun androidx.compose.ui.text.TextStyle.own() = copy(fontFamily = Manrope, fontFeatureSettings = "tnum", letterSpacing = androidx.compose.ui.unit.TextUnit(0f, androidx.compose.ui.unit.TextUnitType.Sp))
    androidx.compose.material3.Typography(
        t.displayLarge.own(), t.displayMedium.own(), t.displaySmall.own(), t.headlineLarge.own(), t.headlineMedium.own(), t.headlineSmall.own(),
        t.titleLarge.own(), t.titleMedium.own(), t.titleSmall.own(), t.bodyLarge.own(), t.bodyMedium.own(), t.bodySmall.own(),
        t.labelLarge.own(), t.labelMedium.own(), t.labelSmall.own(),
    )
}

/** Все скругления крупнее стандартных: меню, поля, диалоги, листы. */
private val RoundShapes = androidx.compose.material3.Shapes(
    extraSmall = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
    small = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
    medium = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
    large = androidx.compose.foundation.shape.RoundedCornerShape(24.dp),
    extraLarge = androidx.compose.foundation.shape.RoundedCornerShape(30.dp),
)

@Composable
fun HamyonTheme(
    color: ThemeColor = ThemeColor.Teal,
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
        MaterialTheme(colorScheme = scheme, shapes = RoundShapes, typography = AppType) {
            // Цвет текста по умолчанию: без него текст вне Surface остаётся чёрным и в тёмной теме не виден.
            CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides scheme.onSurface, content = content)
        }
    }
}

/** Цвет ярлыка счёта или категории по его номеру. */
@Composable
@ReadOnlyComposable
fun tagColor(index: Int): Color = AppColors.color(index, HamyonTheme.colors.dark)
