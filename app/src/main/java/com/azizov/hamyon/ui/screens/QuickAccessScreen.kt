package com.azizov.hamyon.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.azizov.hamyon.R
import com.azizov.hamyon.logic.QuickAction
import com.azizov.hamyon.logic.QuickActions
import com.azizov.hamyon.ui.LocalContainer
import com.azizov.hamyon.ui.components.Card
import com.azizov.hamyon.ui.components.ListRow
import com.azizov.hamyon.ui.components.SectionHeader
import com.azizov.hamyon.ui.components.SubScreen
import com.azizov.hamyon.ui.format.Glyphs
import com.azizov.hamyon.ui.icon
import com.azizov.hamyon.ui.longTitle
import com.azizov.hamyon.ui.settingsState
import com.azizov.hamyon.ui.shortTitle
import com.azizov.hamyon.ui.theme.HamyonTheme
import com.azizov.hamyon.ui.theme.quickColor
import com.azizov.hamyon.ui.theme.HamyonType
import com.azizov.hamyon.ui.theme.HamyonShape

/** Настройки быстрого доступа: как это выглядит и что висит на каждой из трёх кнопок. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickAccessScreen(onBack: () -> Unit) {
    val container = LocalContainer.current
    val settings by settingsState()
    val slots = remember(settings.quickActions) { QuickActions.parse(settings.quickActions) }
    var editing by remember { mutableStateOf<Int?>(null) }
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    fun save(next: List<QuickAction>) = container.settings.update { it.copy(quickActions = QuickActions.format(next)) }

    SubScreen(stringResource(R.string.quick_access), onBack) { padding ->
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(padding).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Card(Modifier.fillMaxWidth()) {
                QuickDemo(slots)
                Text(
                    stringResource(R.string.quick_access_hint), fontSize = HamyonType.Label, color = muted,
                    textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                )
            }
            SectionHeader(stringResource(R.string.quick_access_buttons))
            Card(Modifier.fillMaxWidth()) {
                slots.forEachIndexed { index, action ->
                    ListRow(
                        stringResource(action.longTitle),
                        subtitle = stringResource(R.string.quick_access_button, index + 1),
                        leading = { ActionBadge(action, 38) },
                        detail = stringResource(R.string.quick_access_change),
                        trailing = { Icon(Glyphs.Right, contentDescription = null, tint = muted) },
                    ) { editing = index }
                }
            }
            if (slots != QuickActions.recommended) {
                TextButton(onClick = { save(QuickActions.recommended) }, Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.quick_access_reset), fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    editing?.let { index ->
        ModalBottomSheet(onDismissRequest = { editing = null }, containerColor = HamyonTheme.colors.top) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp)) {
                Text(stringResource(R.string.quick_access_button, index + 1), fontSize = HamyonType.Title, fontWeight = FontWeight.Bold)
                QuickAction.entries.forEach { action ->
                    ListRow(
                        stringResource(action.longTitle),
                        leading = { ActionBadge(action, 34) },
                        detail = if (action in QuickActions.recommended) stringResource(R.string.quick_access_recommended) else null,
                        trailing = {
                            Box(Modifier.size(22.dp), contentAlignment = Alignment.Center) {
                                if (slots[index] == action) Icon(Glyphs.Check, contentDescription = null, tint = HamyonTheme.colors.accent)
                            }
                        },
                    ) { save(QuickActions.assign(slots, index, action)); editing = null }
                }
            }
        }
    }
}

@Composable
private fun ActionBadge(action: QuickAction, size: Int) {
    Box(Modifier.size(size.dp).clip(CircleShape).background(quickColor(action)), contentAlignment = Alignment.Center) {
        Icon(action.icon, contentDescription = null, tint = Color.White, modifier = Modifier.size((size * 0.56f).dp))
    }
}

/** Живой пример: кнопки с номерами вылетают из «+», как на главном экране. */
@Composable
private fun QuickDemo(slots: List<QuickAction>) {
    val c = HamyonTheme.colors
    val fly = remember { Animatable(0f) }
    LaunchedEffect(slots) {
        fly.snapTo(0f)
        kotlinx.coroutines.delay(250)
        fly.animateTo(1f, spring(0.6f, 220f))
    }
    BoxWithConstraints(Modifier.fillMaxWidth().height(256.dp).clip(HamyonShape.M).background(c.top)) {
        // Центр «+» в правом нижнем углу; точки дуги — как у настоящего меню.
        val plusX = maxWidth.value - 48f
        val plusY = 256f - 46f
        val places = listOf(-14f to -138f, -102f to -104f, -150f to -26f)
        slots.forEachIndexed { index, action ->
            val (dx, dy) = places[index]
            Column(
                Modifier
                    .offset((plusX + dx * fly.value - 40f).dp, (plusY + dy * fly.value - 46f).dp)
                    .width(80.dp)
                    .graphicsLayer { alpha = fly.value.coerceIn(0f, 1f) },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(stringResource(action.shortTitle), fontSize = HamyonType.Label, lineHeight = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                Spacer(Modifier.height(4.dp))
                Box {
                    ActionBadge(action, 52)
                    Box(Modifier.align(Alignment.TopEnd).size(20.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) {
                        Text("${index + 1}", fontSize = HamyonType.Label, fontWeight = FontWeight.Bold, color = quickColor(action))
                    }
                }
            }
        }
        Box(
            Modifier.offset((plusX - 28f).dp, (plusY - 28f).dp).size(56.dp).clip(CircleShape).background(c.accentStrong),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Rounded.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp)) }
    }
}
