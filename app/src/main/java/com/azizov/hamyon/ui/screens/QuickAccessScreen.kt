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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.azizov.hamyon.R
import com.azizov.hamyon.logic.QuickAction
import com.azizov.hamyon.logic.QuickActions
import com.azizov.hamyon.ui.LocalContainer
import com.azizov.hamyon.ui.components.Card
import com.azizov.hamyon.ui.components.SubScreen
import com.azizov.hamyon.ui.icon
import com.azizov.hamyon.ui.longTitle
import com.azizov.hamyon.ui.settingsState
import com.azizov.hamyon.ui.theme.HamyonTheme
import com.azizov.hamyon.ui.theme.quickColor
import com.azizov.hamyon.ui.theme.HamyonType
import com.azizov.hamyon.ui.theme.HamyonShape
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import com.azizov.hamyon.ui.QuickButton
import com.azizov.hamyon.ui.quickCenter
import com.azizov.hamyon.ui.components.FittedSheet
import com.azizov.hamyon.ui.components.FooterText
import com.azizov.hamyon.ui.format.IconCatalog
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Настройки быстрого доступа: открытое меню как есть, нажатие на кнопку в нём меняет её действие. */
@Composable
fun QuickAccessScreen(onBack: () -> Unit) {
    val container = LocalContainer.current
    val settings by settingsState()
    val slots = remember(settings.quickActions) { QuickActions.parse(settings.quickActions) }
    var editing by remember { mutableStateOf<Int?>(null) }
    fun save(next: List<QuickAction>) = container.settings.update { it.copy(quickActions = QuickActions.format(next)) }

    SubScreen(stringResource(R.string.quick_access), onBack) { padding ->
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(padding).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Card(Modifier.fillMaxWidth(), padding = PaddingValues(0.dp)) { QuickDemo(slots) { editing = it } }
            FooterText(stringResource(R.string.quick_access_hint))
            if (slots != QuickActions.recommended) {
                Card(Modifier.fillMaxWidth(), onClick = { save(QuickActions.recommended) }) {
                    Text(stringResource(R.string.quick_access_reset), color = HamyonTheme.colors.accent, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    editing?.let { index ->
        FittedSheet(stringResource(R.string.quick_access_button, index + 1), { editing = null }) { close ->
            // Две колонки: лист остаётся низким, и пример над ним виден.
            Column(
                Modifier.verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                QuickAction.entries.chunked(2).forEach { pair ->
                    Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEach { action ->
                            Choice(action, selected = slots[index] == action, Modifier.weight(1f).fillMaxHeight()) {
                                save(QuickActions.assign(slots, index, action))
                                close { editing = null }
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun Choice(action: QuickAction, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = HamyonTheme.colors
    Row(
        modifier.clip(HamyonShape.M)
            .background(if (selected) c.accent.copy(alpha = 0.14f) else c.card)
            .then(if (selected) Modifier.border(1.5.dp, c.accent, HamyonShape.M) else Modifier)
            .selectable(selected, role = Role.RadioButton, onClick = onClick)
            .heightIn(min = 58.dp).padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(Modifier.size(38.dp).clip(CircleShape).background(quickColor(action)), contentAlignment = Alignment.Center) {
            Icon(action.icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
        }
        Column {
            Text(stringResource(action.longTitle), fontSize = 14.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 2)
            if (action in QuickActions.recommended) Text(stringResource(R.string.quick_access_recommended), fontSize = HamyonType.Caption, color = c.note)
        }
    }
}

/**
 * Угол экрана с открытым меню в настоящем размере. Кнопки вылетают как там же; нажатие на кнопку меняет её,
 * нажатие на крестик проигрывает вылет ещё раз.
 */
@Composable
private fun QuickDemo(slots: List<QuickAction>, change: (Int) -> Unit) {
    val c = HamyonTheme.colors
    val scope = rememberCoroutineScope()
    var out by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { delay(350); out = true }
    val turn by animateFloatAsState(if (out) 45f else 0f, spring(0.8f, 320f), label = "cross")
    BoxWithConstraints(Modifier.fillMaxWidth().height(296.dp).clip(HamyonShape.M).background(c.top)) {
        val density = LocalDensity.current
        val wide = maxWidth
        val plus = with(density) { Offset((wide - 48.dp).toPx(), 250.dp.toPx()) }
        // Нижняя панель под затемнением.
        Row(
            Modifier.offset(12.dp, 222.dp).width((wide - 100.dp).coerceAtLeast(0.dp)).height(56.dp).clip(CircleShape).background(c.card),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            listOf("house.fill", "list.bullet.rectangle.fill", "chart.pie.fill", "calendar").forEach { name ->
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Icon(IconCatalog.vector(name), contentDescription = null, tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f), modifier = Modifier.size(22.dp))
                }
            }
        }
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.62f)))
        slots.forEachIndexed { index, action ->
            val fly = remember { Animatable(0f) }
            LaunchedEffect(out) {
                if (out) { delay(index * 60L); fly.animateTo(1f, spring(0.65f, 260f)) } else fly.animateTo(0f, tween(200))
            }
            val place = with(density) { quickCenter(plus, index) }
            QuickButton(
                action, plus + (place - plus) * fly.value, { fly.value }, number = index + 1,
                label = stringResource(R.string.quick_access_change, index + 1, stringResource(action.longTitle)),
            ) { change(index) }
        }
        Box(
            Modifier.offset(wide - 76.dp, 222.dp).size(56.dp).clip(CircleShape).background(c.card)
                .clickable { scope.launch { out = false; delay(450); out = true } },
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Rounded.Add, contentDescription = null, tint = c.accent, modifier = Modifier.size(28.dp).rotate(turn)) }
    }
}
