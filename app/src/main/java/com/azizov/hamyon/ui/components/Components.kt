package com.azizov.hamyon.ui.components

import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.azizov.hamyon.logic.Minor
import com.azizov.hamyon.ui.format.IconCatalog
import com.azizov.hamyon.ui.format.LocalMoneyFormat
import com.azizov.hamyon.ui.theme.HamyonTheme
import kotlin.math.abs

/**
 * Мягкий градиент с двумя бледными цветными пятнами, общий для всех экранов.
 * Фон рисуется в отдельном слое и кэшируется: при прокрутке содержимого он не перерисовывается заново
 * (три градиента на весь экран на каждый кадр давали заметные рывки).
 */
@Composable
fun AppBackground(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val c = HamyonTheme.colors
    val glow = if (c.black) 0.15f else 1f
    Box(modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }
                .drawWithCache {
                    val base = Brush.verticalGradient(listOf(c.top, c.bottom))
                    val spotOne = Brush.radialGradient(listOf(c.accent.copy(alpha = 0.22f * glow), Color.Transparent), center = androidx.compose.ui.geometry.Offset(0f, 0f), radius = 1100f)
                    val spotTwo = Brush.radialGradient(listOf(c.balance.copy(alpha = 0.14f * glow), Color.Transparent), center = androidx.compose.ui.geometry.Offset(1400f, 2600f), radius = 1300f)
                    onDrawBehind {
                        drawRect(base)
                        drawRect(spotOne)
                        drawRect(spotTwo)
                    }
                },
        )
        content()
    }
}

/** Карточка: скруглённая, с тонкой линией, как на iPhone. */
@Composable
fun Card(
    modifier: Modifier = Modifier,
    padding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val c = HamyonTheme.colors
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier
            .clip(shape)
            .background(c.card, shape)
            .border(BorderStroke(1.dp, c.stroke), shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(padding),
    ) { content() }
}

/** Круглый значок с эмодзи на фоне цвета ярлыка. */
@Composable
fun IconBadge(icon: String, tint: Color, size: Dp = 36.dp, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(tint.copy(alpha = 0.18f)),
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.material3.Icon(IconCatalog.vector(icon), contentDescription = null, tint = tint, modifier = Modifier.size(size * 0.54f))
    }
}

/** Сумма цветом: зелёная доходом, красная расходом. Скрытая — точками. */
@Composable
fun MoneyText(
    amount: Minor,
    currency: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    sign: Boolean = false,
    fontSize: Float = 16f,
    weight: FontWeight = FontWeight.SemiBold,
) {
    val fmt = LocalMoneyFormat.current
    Text(
        fmt.money(amount, currency, sign = sign),
        modifier = modifier,
        color = color,
        fontSize = fontSize.sp,
        fontWeight = weight,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier = modifier.padding(horizontal = 4.dp),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
    )
}

/** Подсказка вместо пустого списка. */
@Composable
fun EmptyHint(title: String, message: String, icon: String, modifier: Modifier = Modifier) {
    Column(
        modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        androidx.compose.material3.Icon(IconCatalog.vector(icon), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(32.dp))
        Text(title, fontWeight = FontWeight.SemiBold, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        Text(
            message, Modifier.fillMaxWidth(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    }
}

/** Полоска прогресса. После `warnAt` (доля 0..1) окрашивается красным. */
@Composable
fun ProgressBar(value: Double, tint: Color, modifier: Modifier = Modifier, warnAt: Double = 2.0) {
    val c = HamyonTheme.colors
    val color = if (value > warnAt) c.expense else tint
    Box(
        modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(CircleShape)
            .background(tint.copy(alpha = 0.16f)),
    ) {
        Box(
            Modifier
                .fillMaxWidth(value.coerceIn(0.0, 1.0).toFloat())
                .height(8.dp)
                .clip(CircleShape)
                .background(color),
        )
    }
}

/** «↑ 12 %» к прошлому периоду, зелёным, когда значение выросло. */
@Composable
fun ChangeBadge(current: Minor, previous: Minor, growthIsGood: Boolean = true) {
    val change = com.azizov.hamyon.logic.changeAgainst(current, previous) ?: return
    if (change.isNaN() || change.isInfinite()) return
    val c = HamyonTheme.colors
    val up = change >= 0
    val good = up == growthIsGood
    val tint = if (good) c.income else c.expense
    val value = String.format(java.util.Locale("ru"), "%.1f", abs(change)).replace(",0", "")
    Row(
        Modifier.clip(CircleShape).background(tint.copy(alpha = 0.14f)).padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        androidx.compose.material3.Icon(
            if (up) com.azizov.hamyon.ui.format.Glyphs.ArrowUp else com.azizov.hamyon.ui.format.Glyphs.ArrowDown,
            contentDescription = null, tint = tint, modifier = Modifier.size(13.dp),
        )
        Text("$value %", color = tint, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

/** Крупная сумма с подписью, как «Общий баланс» на главной. */
@Composable
fun HeroAmount(caption: String, amount: Minor, currency: String, modifier: Modifier = Modifier, trailing: @Composable () -> Unit = {}) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(caption, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            MoneyText(
                amount, currency, fontSize = 34f, weight = FontWeight.Bold,
                color = if (amount < 0) HamyonTheme.colors.expense else MaterialTheme.colorScheme.onSurface,
            )
        }
        trailing()
    }
}

/** Тонкая строка «название ... сумма». */
@Composable
fun AmountLine(title: String, amount: Minor, currency: String, tint: Color = Color.Unspecified) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        // Длинный заголовок переносится, а сумма остаётся целиком.
        Text(title, Modifier.weight(1f).padding(end = 8.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
        MoneyText(amount, currency, color = tint)
    }
}

/** Контейнер для описания доступности: объединяет детей в один элемент для TalkBack. */
fun Modifier.describe(text: String): Modifier = semantics(mergeDescendants = true) { contentDescription = text }

@Composable
fun Gap(h: Dp = 8.dp) = Spacer(Modifier.height(h))

@Composable
fun HGap(w: Dp = 8.dp) = Spacer(Modifier.width(w))
