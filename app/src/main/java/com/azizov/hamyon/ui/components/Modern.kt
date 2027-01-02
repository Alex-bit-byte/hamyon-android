package com.azizov.hamyon.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.azizov.hamyon.logic.Minor
import com.azizov.hamyon.ui.format.LocalMoneyFormat
import com.azizov.hamyon.ui.theme.HamyonTheme
import com.azizov.hamyon.ui.theme.HamyonType
import com.azizov.hamyon.ui.theme.HamyonShape

/** Переключатель по номерам вариантов; вид и движение — [SegmentedChoice]. */
@Composable
fun PillSegments(
    titles: List<String>,
    selected: Int,
    modifier: Modifier = Modifier,
    enabled: (Int) -> Boolean = { true },
    onSelect: (Int) -> Unit,
) = SegmentedChoice(titles.mapIndexed { index, title -> index to title }, selected, onSelect, modifier, enabled = enabled)

/** Сумма: целая часть крупно, копейки и валюта помельче. */
@Composable
fun SplitAmount(text: String, size: TextUnit, color: Color, minor: Color) {
    // Всё после запятой (или после последней цифры, если копеек нет) пишется мельче.
    val comma = text.lastIndexOf(',')
    val cut = if (comma >= 0) comma else text.indexOfLast { it.isDigit() }.let { if (it < 0) text.length else it + 1 }
    Text(
        buildAnnotatedString {
            append(text.take(cut))
            withStyle(SpanStyle(fontSize = size * 0.52f, color = minor)) { append(text.drop(cut)) }
        },
        color = color, fontSize = if (cut > 11) size * 0.8f else size, fontWeight = FontWeight.Bold, maxLines = 1,
    )
}

/** Заливка верха главной: по горизонтали, чтобы шапка и плашка баланса сходились без шва. */
@Composable
fun heroBrush(): Brush {
    val c = HamyonTheme.colors
    return Brush.horizontalGradient(c.hero)
}

/** Главная сумма экрана на цветной плашке. */
@Composable
fun HeroCard(
    caption: String,
    amount: Minor,
    currency: String,
    modifier: Modifier = Modifier,
    header: @Composable () -> Unit = {},
    /** Во всю ширину под шапкой, без своей заливки: фон за ней рисует сам экран. */
    flush: Boolean = false,
    content: @Composable () -> Unit = {},
) {
    val c = HamyonTheme.colors
    val shape = HamyonShape.L
    val brush = heroBrush()
    Column(
        modifier.fillMaxWidth()
            .then(if (flush) Modifier else Modifier.shadow(14.dp, shape, ambientColor = c.hero[1], spotColor = c.hero[1]).clip(shape).background(brush))
            .padding(start = if (flush) 18.dp else 22.dp, end = 22.dp, top = if (flush) 8.dp else 20.dp, bottom = if (flush) 24.dp else 20.dp),
    ) {
        header()
        Text(caption, fontSize = HamyonType.Label, color = c.heroInk.copy(alpha = 0.82f))
        // На главной сумма крупнее, как в 2.0.
        SplitAmount(LocalMoneyFormat.current.money(amount, currency), if (flush) 52.sp else 40.sp, c.heroInk, c.heroInk.copy(alpha = 0.75f))
        content()
    }
}

/** Заливка кнопки «+»: скруглённый квадрат с градиентом и свечением. */
@Composable
fun Modifier.fabSurface(): Modifier {
    val c = HamyonTheme.colors
    val shape = HamyonShape.L
    return shadow(12.dp, shape, ambientColor = c.fab[0], spotColor = c.fab[0]).clip(shape).background(Brush.linearGradient(c.fab))
}

/** Главная кнопка экрана: цвет темы мягким переходом (`PrimaryLabel` на iPhone). */
@Composable
fun PrimaryButton(title: String, modifier: Modifier = Modifier, enabled: Boolean = true, note: String? = null, onClick: () -> Unit) {
    val c = HamyonTheme.colors
    Box(
        modifier.fillMaxWidth()
            .alpha(if (enabled) 1f else 0.45f)
            .clip(HamyonShape.M)
            .background(Brush.linearGradient(listOf(c.accentStrong, lerp(c.accentStrong, c.accent, 0.55f))))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .heightIn(min = 54.dp).padding(horizontal = 16.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = Color.White, fontSize = HamyonType.Body, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            if (note != null) Text(note, color = Color.White, fontSize = HamyonType.Label, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
        }
    }
}
