package com.azizov.hamyon.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.azizov.hamyon.ui.theme.HamyonTheme

/** Внутри карточки: поле ввода без своей подложки. */
val LocalInCard = compositionLocalOf { false }

/** Строки формы друг под другом с тонкими разделителями между ними, как в `Form` на iPhone. */
@Composable
fun DividedColumn(content: @Composable () -> Unit) = InsetDividedColumn(0.dp, content)

/** То же с разделителем от [inset], как в списках iPhone, где черта начинается у текста. */
@Composable
fun InsetDividedColumn(inset: androidx.compose.ui.unit.Dp, content: @Composable () -> Unit) {
    var lines by remember { mutableStateOf(emptyList<Int>()) }
    val color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)
    Layout(
        content,
        // Поверх строк: у строки со свайпом свой непрозрачный фон.
        Modifier.drawWithContent {
            drawContent()
            lines.forEach { y -> drawLine(color, Offset(inset.toPx(), y.toFloat()), Offset(size.width - if (inset > 0.dp) 16.dp.toPx() else 0f, y.toFloat()), 1f.coerceAtLeast(0.7.dp.toPx())) }
        },
    ) { measurables, constraints ->
        val rows = measurables.map { it.measure(constraints.copy(minHeight = 0)) }.filter { it.height > 0 }
        val width = if (constraints.hasBoundedWidth) constraints.maxWidth else rows.maxOfOrNull { it.width } ?: 0
        var y = 0
        val tops = rows.map { row -> y.also { y += row.height } }
        lines = tops.drop(1)
        layout(width, y) { rows.forEachIndexed { i, row -> row.placeRelative(0, tops[i]) } }
    }
}

/** Переключатель, как на iPhone: серая дорожка и белый круг, включённый — цвета темы. */
@Composable
fun AppSwitch(checked: Boolean, onCheckedChange: ((Boolean) -> Unit)?, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val c = HamyonTheme.colors
    val haptic = LocalHapticFeedback.current
    val track by animateColorAsState(
        if (checked) c.accent else MaterialTheme.colorScheme.onSurface.copy(alpha = if (c.dark) 0.24f else 0.22f), tween(200), label = "track",
    )
    val shift by animateDpAsState(if (checked) 22.dp else 2.dp, tween(200), label = "thumb")
    Box(
        modifier
            .then(
                if (onCheckedChange == null) Modifier else Modifier.toggleable(
                    checked, enabled = enabled, role = Role.Switch,
                    interactionSource = remember { MutableInteractionSource() }, indication = null,
                ) { haptic.performHapticFeedback(HapticFeedbackType.ContextClick); onCheckedChange(it) },
            )
            .alpha(if (enabled) 1f else 0.45f)
            .size(width = 51.dp, height = 31.dp)
            .clip(CircleShape)
            .background(track),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(Modifier.offset(x = shift).size(27.dp).shadow(2.dp, CircleShape).background(Color.White, CircleShape))
    }
}

/** «Отмена», «Сохранить» и подобные кнопки шапки: капсулы одной высоты. */
@Composable
fun HeaderCapsule(title: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val c = HamyonTheme.colors
    Box(
        modifier
            .heightIn(min = 40.dp)
            .clip(CircleShape)
            .background(c.card)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(title, maxLines = 1, fontWeight = FontWeight.SemiBold, color = if (enabled) c.accent else c.note.copy(alpha = 0.5f))
    }
}
