package com.azizov.hamyon.ui.guide

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.azizov.hamyon.R
import com.azizov.hamyon.logic.GuideTip
import com.azizov.hamyon.ui.LocalContainer
import com.azizov.hamyon.ui.theme.HamyonTheme
import com.azizov.hamyon.ui.theme.HamyonType

/** Пора ли показать подсказку: гид её экрана закончен, и её ещё не закрыли. */
@Composable
fun guideTipDue(tip: GuideTip): Boolean {
    val state by LocalContainer.current.guide.state.collectAsStateWithLifecycle()
    return tip in state.tips && state.step == null && tip.tour !in state.pending
}

/**
 * Разовая подсказка внутри экрана. Не пора — не занимает места; закрытая сворачивается. [wrap] даёт ей подложку
 * того экрана, где она стоит; внутри готовой карточки хватает `{ it() }`.
 */
@Composable
fun GuideTipSlot(tip: GuideTip, modifier: Modifier = Modifier, show: Boolean = true, wrap: @Composable (content: @Composable () -> Unit) -> Unit) {
    AnimatedVisibility(show && guideTipDue(tip), modifier, exit = fadeOut(tween(250)) + shrinkVertically(tween(250))) {
        wrap { GuideTipCard(tip) }
    }
}

/** Содержимое подсказки: значок, две строки и крестик. */
@Composable
fun GuideTipCard(tip: GuideTip, modifier: Modifier = Modifier) {
    val container = LocalContainer.current
    val sync by container.sync.state.collectAsStateWithLifecycle()
    val c = HamyonTheme.colors
    val title = when (tip) {
        GuideTip.Records -> R.string.guide_tip_records_title
        GuideTip.Frequent -> R.string.guide_tip_frequent_title
        GuideTip.Planned -> R.string.guide_tip_planned_title
        GuideTip.Backup -> if (sync.isOn) R.string.guide_tip_backup_title else R.string.guide_tip_backup_title_local
    }
    val text = when (tip) {
        GuideTip.Records -> R.string.guide_tip_records_text
        GuideTip.Frequent -> R.string.guide_tip_frequent_text
        GuideTip.Planned -> R.string.guide_tip_planned_text
        GuideTip.Backup -> R.string.guide_tip_backup_text
    }
    val icon = when (tip) {
        GuideTip.Records -> Icons.Rounded.TouchApp
        GuideTip.Frequent -> Icons.Rounded.Bolt
        GuideTip.Planned -> Icons.Rounded.EventRepeat
        GuideTip.Backup -> Icons.Rounded.Storage
    }
    val hide = stringResource(R.string.guide_tip_hide)
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.width(26.dp), contentAlignment = Alignment.TopCenter) {
            Icon(icon, contentDescription = null, tint = c.accent, modifier = Modifier.size(22.dp))
        }
        Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(stringResource(title), fontSize = HamyonType.Body, fontWeight = FontWeight.Bold)
            Text(stringResource(text), fontSize = HamyonType.Label, color = c.note)
        }
        Box(
            Modifier.size(32.dp).clip(CircleShape).clickable(role = Role.Button) { container.guide.dismiss(tip) },
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Rounded.Close, contentDescription = hide, tint = c.note, modifier = Modifier.size(16.dp)) }
    }
}
