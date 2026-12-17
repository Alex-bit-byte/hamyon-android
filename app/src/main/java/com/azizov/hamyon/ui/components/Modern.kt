package com.azizov.hamyon.ui.components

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
import androidx.compose.ui.draw.shadow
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

/** Переключатель в одну дорожку: выбранный вариант приподнят плашкой. */
@Composable
fun PillSegments(
    titles: List<String>,
    selected: Int,
    modifier: Modifier = Modifier,
    enabled: (Int) -> Boolean = { true },
    onSelect: (Int) -> Unit,
) {
    val c = HamyonTheme.colors
    // Подложка и кнопка в ней — полные «таблетки»: углы целиком круглые и всегда сходятся.
    val gap = 4.dp
    val pill = androidx.compose.foundation.shape.RoundedCornerShape(percent = 50)
    val inner = pill
    Row(
        modifier.fillMaxWidth().height(IntrinsicSize.Min).clip(pill)
            .background(c.stroke.copy(alpha = if (c.dark) 0.65f else 1f)).padding(gap),
    ) {
        titles.forEachIndexed { index, title ->
            val on = index == selected
            Box(
                Modifier.weight(1f).fillMaxHeight()
                    .then(if (on) Modifier.shadow(2.dp, inner) else Modifier)
                    .clip(inner)
                    .background(if (on) c.segment else Color.Transparent)
                    .selectable(on, enabled = enabled(index), role = Role.Tab) { onSelect(index) }
                    .padding(horizontal = 4.dp, vertical = 9.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    title, fontSize = HamyonType.Label, fontWeight = FontWeight.SemiBold, maxLines = 2, textAlign = TextAlign.Center, overflow = TextOverflow.Ellipsis,
                    color = if (on) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (enabled(index)) 1f else 0.4f),
                )
            }
        }
    }
}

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
    return Brush.horizontalGradient(0f to c.hero[0], 0.55f to c.hero[1], 1f to c.hero[2])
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
        Text(caption, fontSize = HamyonType.Label, color = Color.White.copy(alpha = 0.82f))
        // На главной сумма крупнее, как в 2.0.
        SplitAmount(LocalMoneyFormat.current.money(amount, currency), if (flush) 52.sp else 40.sp, Color.White, Color.White.copy(alpha = 0.75f))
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

/** Главная кнопка экрана: градиент и свечение, как «+». */
@Composable
fun PrimaryButton(title: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val c = HamyonTheme.colors
    val shape = HamyonShape.M
    Box(
        modifier.fillMaxWidth()
            .shadow(12.dp, shape, ambientColor = c.fab[0], spotColor = c.fab[0]).clip(shape).background(Brush.linearGradient(c.fab))
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 54.dp).padding(horizontal = 16.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) { Text(title, color = Color.White, fontSize = HamyonType.Body, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center) }
}
