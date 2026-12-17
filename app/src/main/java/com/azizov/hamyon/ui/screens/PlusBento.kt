package com.azizov.hamyon.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.azizov.hamyon.R
import com.azizov.hamyon.ui.components.IconBadge
import com.azizov.hamyon.ui.format.Glyphs
import com.azizov.hamyon.ui.theme.AppColors
import com.azizov.hamyon.ui.theme.HamyonTheme
import com.azizov.hamyon.ui.theme.tagColor
import com.azizov.hamyon.ui.theme.HamyonType
import com.azizov.hamyon.ui.theme.HamyonShape

/** Что даёт подписка, плитками разного размера (бенто). Тексты те же, что были списком. */
@Composable
fun PlusBento() {
    val c = HamyonTheme.colors
    val gap = Arrangement.spacedBy(8.dp)
    Column(verticalArrangement = gap) {
        PairRow {
            Tile(Brush.linearGradient(listOf(c.accentStrong, c.accent))) {
                Text("∞", fontSize = HamyonType.Display, lineHeight = 48.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Title(R.string.plus_benefit_accounts, Color.White)
            }
            Tile {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("300", Modifier.alignByBaseline(), fontSize = HamyonType.Number, lineHeight = 48.sp, fontWeight = FontWeight.Bold, color = c.accent)
                    Text(stringResource(R.string.plus_unit_mb), Modifier.alignByBaseline(), fontSize = HamyonType.Body, fontWeight = FontWeight.Bold, color = c.accent)
                }
                Title(R.string.plus_benefit_photos)
            }
        }
        PairRow {
            Tile {
                val bar = c.accent
                Canvas(Modifier.fillMaxWidth().height(40.dp)) {
                    val values = listOf(0.4f, 0.62f, 0.48f, 0.75f, 0.55f, 0.88f, 0.66f, 1f)
                    val gapPx = 5.dp.toPx()
                    val w = (size.width - gapPx * (values.size - 1)) / values.size
                    values.forEachIndexed { i, v ->
                        drawRoundRect(bar, Offset(i * (w + gapPx), size.height * (1 - v)), Size(w, size.height * v), CornerRadius(4.dp.toPx()))
                    }
                }
                Title(R.string.plus_benefit_charts)
            }
            Tile {
                Row(Modifier.fillMaxWidth().height(40.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    listOf(0, 2, 3, 7, 1, 6).forEach { Box(Modifier.size(15.dp).clip(CircleShape).background(AppColors.color(it, c.dark))) }
                    Box(Modifier.size(15.dp).clip(CircleShape).background(Color.Black))
                }
                Title(R.string.plus_benefit_theme)
            }
        }
        Row(
            Modifier.fillMaxWidth().clip(HamyonShape.L)
                .background(Brush.linearGradient(listOf(Color(0xFF4F46A8), Color(0xFF8B6CE0), Color(0xFFC45FA0))))
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Icon(Glyphs.Wand, contentDescription = null, tint = Color.White, modifier = Modifier.size(34.dp))
            Text(stringResource(R.string.plus_benefit_smart_budget), color = Color.White, fontSize = HamyonType.Heading, fontWeight = FontWeight.Bold)
        }
        Column(Modifier.fillMaxWidth().clip(HamyonShape.L).background(c.card).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                listOf("gauge" to c.accent, "calendar" to tagColor(9), "flag" to tagColor(2), "arrow.left.arrow.right" to tagColor(4), "percent" to tagColor(5))
                    .forEach { (icon, tint) -> IconBadge(icon, tint, 40.dp) }
            }
            Title(R.string.plus_benefit_plans)
        }
        Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = gap) {
            SmallTile(Glyphs.Grid, R.string.plus_benefit_subcategories)
            SmallTile(Glyphs.Search, R.string.plus_benefit_search)
            SmallTile(Glyphs.Table, R.string.plus_benefit_csv)
        }
    }
}

@Composable
private fun PairRow(content: @Composable RowScope.() -> Unit) {
    Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp), content = content)
}

@Composable
private fun RowScope.Tile(brush: Brush? = null, content: @Composable ColumnScope.() -> Unit) {
    val card = HamyonTheme.colors.card
    Column(
        Modifier.weight(1f).fillMaxHeight().clip(HamyonShape.L)
            .background(brush ?: Brush.linearGradient(listOf(card, card)))
            .heightIn(min = 100.dp).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.Bottom), content = content,
    )
}

@Composable
private fun RowScope.SmallTile(icon: androidx.compose.ui.graphics.vector.ImageVector, title: Int) {
    val c = HamyonTheme.colors
    Column(
        Modifier.weight(1f).fillMaxHeight().clip(HamyonShape.L).background(c.card).heightIn(min = 96.dp).padding(11.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.Bottom),
    ) {
        Icon(icon, contentDescription = null, tint = c.accent, modifier = Modifier.size(28.dp))
        Text(stringResource(title), fontSize = HamyonType.Label, lineHeight = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun Title(res: Int, color: Color = Color.Unspecified) {
    Text(stringResource(res), fontSize = HamyonType.Body, lineHeight = 17.sp, fontWeight = FontWeight.Bold, color = color)
}
