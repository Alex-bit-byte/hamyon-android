package com.azizov.hamyon.ui.components

import com.azizov.hamyon.R
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.draw.shadow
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
import androidx.compose.foundation.layout.widthIn
import com.azizov.hamyon.system.AppLocale
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import com.azizov.hamyon.ui.theme.HamyonType

/** Ровный фон, общий для всех экранов. */
@Composable
fun AppBackground(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(modifier.fillMaxSize().background(HamyonTheme.colors.top)) { content() }
}

/** Карточка: скруглённая, с тонкой линией, как на iPhone. */
@Composable
fun Card(
    modifier: Modifier = Modifier,
    padding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    radius: Dp = 22.dp,
    color: Color? = null,
    content: @Composable () -> Unit,
) {
    val c = HamyonTheme.colors
    val shape = RoundedCornerShape(radius)
    val shade = Color(0x33203A5A)
    Column(
        modifier
            // Тень только в светлой теме: на тёмном фоне карточки отделяет сам цвет.
            .then(if (c.dark) Modifier else Modifier.shadow(5.dp, shape, ambientColor = shade, spotColor = shade))
            .clip(shape)
            .background(color ?: c.card, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(padding),
    ) { CompositionLocalProvider(LocalInCard provides true) { content() } }
}

/** Круглый значок с эмодзи на фоне цвета ярлыка. */
@Composable
fun IconBadge(icon: String, tint: Color, size: Dp = 36.dp, modifier: Modifier = Modifier, filled: Boolean = false) {
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(if (filled) tint else tint.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.material3.Icon(IconCatalog.vector(icon), contentDescription = null, tint = if (filled) Color.White else tint, modifier = Modifier.size(size * 0.54f))
    }
}

/** Сумма цветом: зелёная доходом, красная расходом. Скрытая — точками. */
/** Скрытую точками сумму TalkBack называет словами, а не читает точки. */
@Composable
fun Modifier.spokenAmount(hidden: Boolean): Modifier {
    if (!hidden) return this
    val words = stringResource(R.string.amount_hidden)
    return semantics { contentDescription = words }
}

@Composable
fun MoneyText(
    amount: Minor,
    currency: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    sign: Boolean = false,
    fontSize: Float = HamyonType.Body.value,
    weight: FontWeight = FontWeight.SemiBold,
) {
    val fmt = LocalMoneyFormat.current
    Text(
        fmt.money(amount, currency, sign = sign),
        modifier = modifier.spokenAmount(fmt.hidden),
        color = color,
        fontSize = fontSize.sp,
        fontWeight = weight,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

/** Подсказка вместо пустого списка: значок, строка, пояснение и, если есть, кнопка. */
@Composable
fun EmptyHint(title: String, message: String, icon: String, modifier: Modifier = Modifier, actionTitle: String? = null, action: (() -> Unit)? = null) {
    Column(
        modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        androidx.compose.material3.Icon(IconCatalog.vector(icon), contentDescription = null, tint = HamyonTheme.colors.accent, modifier = Modifier.size(34.dp))
        Text(title, fontWeight = FontWeight.SemiBold, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        Text(
            message, Modifier.fillMaxWidth(), style = MaterialTheme.typography.bodyMedium, color = HamyonTheme.colors.note,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        if (actionTitle != null && action != null) {
            androidx.compose.material3.Button(
                onClick = action, modifier = Modifier.padding(top = 4.dp),
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = HamyonTheme.colors.accentStrong, contentColor = Color.White),
            ) { Text(actionTitle) }
        }
    }
}

/** Полоска прогресса: с доли `warnAt` песочная, сверх лимита красная. Пустая — без точки. */
@Composable
fun ProgressBar(value: Double, tint: Color, modifier: Modifier = Modifier, warnAt: Double = 2.0) {
    val color = when {
        value <= warnAt -> tint
        value > 1 -> HamyonTheme.colors.expense
        else -> HamyonTheme.colors.loan
    }
    Box(
        modifier
            .fillMaxWidth()
            .height(10.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)),
    ) {
        if (value > 0) Box(
            Modifier
                .fillMaxWidth(value.coerceAtMost(1.0).toFloat())
                .widthIn(min = 8.dp)
                .height(10.dp)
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
    val value = String.format(AppLocale.locale, "%.1f", abs(change)).replace(",0", "")
    Row(
        Modifier.clip(CircleShape).background(tint.copy(alpha = 0.14f)).padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        androidx.compose.material3.Icon(
            if (up) com.azizov.hamyon.ui.format.Glyphs.ArrowUp else com.azizov.hamyon.ui.format.Glyphs.ArrowDown,
            contentDescription = null, tint = tint, modifier = Modifier.size(13.dp),
        )
        Text("$value\u00A0%", color = tint, fontSize = HamyonType.Caption, fontWeight = FontWeight.Bold)
    }
}

/** Крупная сумма с подписью: копейки и валюта помельче. */
@Composable
fun HeroAmount(caption: String, amount: Minor, currency: String, modifier: Modifier = Modifier, trailing: @Composable () -> Unit = {}) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Column(Modifier.weight(1f)) {
            Text(caption, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = HamyonTheme.colors.note)
            // Одним размером, как на iPhone; длинная сумма ужимается.
            androidx.compose.foundation.text.BasicText(
                LocalMoneyFormat.current.money(amount, currency),
                style = androidx.compose.material3.LocalTextStyle.current.merge(
                    color = if (amount < 0) HamyonTheme.colors.expense else MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum",
                ),
                maxLines = 1,
                autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(minFontSize = 17.sp, maxFontSize = 34.sp),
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


