package com.azizov.hamyon.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.azizov.hamyon.R
import com.azizov.hamyon.logic.AppCalendar
import com.azizov.hamyon.logic.AppearanceMode
import com.azizov.hamyon.logic.Minor
import com.azizov.hamyon.logic.ThemeColor
import com.azizov.hamyon.ui.format.Glyphs
import com.azizov.hamyon.ui.format.IconCatalog
import com.azizov.hamyon.ui.format.MoneyFormat
import com.azizov.hamyon.ui.format.todayCaption
import com.azizov.hamyon.ui.screens.colorTitle
import com.azizov.hamyon.ui.theme.HamyonShape
import com.azizov.hamyon.ui.theme.HamyonTheme
import com.azizov.hamyon.ui.theme.HamyonType

/**
 * Цвета темы в виде маленьких главных экранов, по два в ряд (`ThemeForm` на iPhone). [shown] — что сейчас
 * рисуется, [allowed] — что открыто; нажатие на закрытое тоже приходит в [onPick] (покажите подписку).
 */
@Composable
fun ThemeGrid(shown: ThemeColor, appearance: AppearanceMode, allowed: (ThemeColor) -> Boolean, onPick: (ThemeColor) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val columns = ((maxWidth.value + 12f) / 162f).toInt().coerceIn(2, ThemeColor.entries.size)
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            ThemeColor.entries.chunked(columns).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { option -> ThemeOption(option, appearance, option == shown, allowed(option), Modifier.weight(1f)) { onPick(option) } }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun ThemeOption(option: ThemeColor, appearance: AppearanceMode, chosen: Boolean, allowed: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val title = colorTitle(option)
    val note = HamyonTheme.colors.note
    val stroke = HamyonTheme.colors.stroke
    val spoken = if (allowed) title else "$title, " + androidx.compose.ui.res.stringResource(R.string.plus_locked_message)
    Column(
        modifier.selectable(chosen, role = Role.RadioButton, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        // Картинка, а не текст для чтения: крупный шрифт телефона её не меняет.
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, 1f)) {
            com.azizov.hamyon.ui.theme.HamyonTheme(option, appearance) {
                val accent = HamyonTheme.colors.accent
                Box(
                    Modifier.clearAndSetSemantics { contentDescription = spoken }
                        .clip(HamyonShape.M)
                        .border(if (chosen) 3.dp else 1.dp, if (chosen) accent else stroke, HamyonShape.M),
                ) { ThemePreview() }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            if (!allowed) Icon(Glyphs.Lock, contentDescription = null, tint = note, modifier = Modifier.size(14.dp))
            if (chosen) Icon(Glyphs.CheckedCircle, contentDescription = null, tint = HamyonTheme.colors.accent, modifier = Modifier.size(15.dp))
            Text(title, fontSize = HamyonType.Label, fontWeight = FontWeight.SemiBold)
        }
    }
}

/** Главный экран в миниатюре, в цветах текущей темы, с выдуманными суммами в долларах. */
@Composable
private fun ThemePreview() {
    val c = HamyonTheme.colors
    val money = MoneyFormat()
    Column(Modifier.fillMaxWidth().background(c.top), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Column(
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(bottomStart = 14.dp, bottomEnd = 14.dp))
                .background(Brush.horizontalGradient(c.hero))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Small(todayCaption(), 9, c.heroInk, Modifier.weight(1f), FontWeight.SemiBold)
                Row(
                    Modifier.clip(CircleShape).background(c.heroInk.copy(alpha = 0.16f)).padding(horizontal = 6.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    listOf(Glyphs.Eye, Glyphs.Bell, Glyphs.Gear).forEach { Icon(it, contentDescription = null, tint = c.heroInk, modifier = Modifier.size(9.dp)) }
                }
            }
            Small(androidx.compose.ui.res.stringResource(R.string.total_balance), 8, c.heroInk.copy(alpha = 0.8f))
            Small(money.money(248_050L, "USD"), 20, c.heroInk, weight = FontWeight.Bold)
        }
        Canvas(Modifier.fillMaxWidth().height(26.dp).padding(horizontal = 10.dp)) {
            val path = Path()
            listOf(0f to 0.8f, 0.18f to 0.62f, 0.4f to 0.7f, 0.58f to 0.55f, 0.72f to 0.12f, 0.84f to 0.4f, 1f to 0.3f)
                .forEachIndexed { i, (x, y) -> if (i == 0) path.moveTo(x * size.width, y * size.height) else path.lineTo(x * size.width, y * size.height) }
            drawPath(path, c.trend, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        Row(Modifier.padding(start = 6.dp, end = 6.dp, bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Account(IconCatalog.vector("banknote.fill"), androidx.compose.ui.res.stringResource(R.string.kind_cash), money.money(32_000L, "USD"), Modifier.weight(1f))
            Account(IconCatalog.vector("creditcard.fill"), androidx.compose.ui.res.stringResource(R.string.kind_card), money.money(216_050L, "USD"), Modifier.weight(1f))
        }
    }
}

@Composable
private fun Account(icon: ImageVector, name: String, amount: String, modifier: Modifier) {
    val c = HamyonTheme.colors
    Column(modifier.clip(RoundedCornerShape(10.dp)).background(c.card).padding(7.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            Icon(icon, contentDescription = null, tint = c.accent, modifier = Modifier.size(9.dp))
            Small(name, 8, c.note, weight = FontWeight.SemiBold)
        }
        Small(amount, 10, MaterialTheme.colorScheme.onSurface, weight = FontWeight.Bold)
    }
}

/** Мелкий текст миниатюры: это рисунок, а не подпись, поэтому размеры не из общей шкалы. */
@Composable
private fun Small(text: String, size: Int, color: androidx.compose.ui.graphics.Color, modifier: Modifier = Modifier, weight: FontWeight = FontWeight.Normal) {
    Text(text, modifier, color = color, fontSize = size.sp, lineHeight = (size + 3).sp, fontWeight = weight, maxLines = 1)
}
