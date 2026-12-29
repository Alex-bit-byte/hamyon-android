package com.azizov.hamyon.ui.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.azizov.hamyon.R
import com.azizov.hamyon.logic.PlusFeature
import com.azizov.hamyon.ui.LocalContainer
import com.azizov.hamyon.ui.LocalNavigator
import com.azizov.hamyon.ui.format.Glyphs
import com.azizov.hamyon.ui.screens.featureTitle
import com.azizov.hamyon.ui.theme.HamyonShape
import com.azizov.hamyon.ui.theme.HamyonTheme
import com.azizov.hamyon.ui.theme.HamyonType

/**
 * Без подписки показывает содержимое размытым (не выше [height]) с замком посередине; по нажатию на замок
 * открывается экран подписки. С подпиской или при [open] — само содержимое. Блокирует только показ, данные никуда
 * не деваются. [feature] — имя из `PlusFeature`.
 */
@Composable
fun PlusLocked(feature: String, modifier: Modifier = Modifier, height: Dp = 320.dp, open: Boolean = false, content: @Composable () -> Unit) {
    if (open || LocalContainer.current.entitlements.isPlus) {
        Box(modifier) { content() }
        return
    }
    val nav = LocalNavigator.current
    val c = HamyonTheme.colors
    val title = PlusFeature.entries.firstOrNull { it.name == feature }?.let { featureTitle(it) } ?: stringResource(R.string.plus_locked_hint)
    // До Android 12 размытия нет: вместо него содержимое почти закрывается цветом фона.
    val canBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    Box(modifier) {
        Box(Modifier.heightIn(max = height).clipToBounds().wrapContentHeight(Alignment.Top, unbounded = true).clearAndSetSemantics {}) {
            Box(if (canBlur) Modifier.blur(9.dp, BlurredEdgeTreatment.Unbounded) else Modifier) { content() }
        }
        Box(
            Modifier.matchParentSize()
                .then(if (canBlur) Modifier else Modifier.background(c.top.copy(alpha = 0.94f)))
                // Под размытым ничего не нажимается.
                .pointerInput(Unit) { detectTapGestures { } },
            contentAlignment = Alignment.Center,
        ) {
            Column(
                Modifier.padding(horizontal = 16.dp)
                    .shadow(10.dp, HamyonShape.M)
                    .clip(HamyonShape.M)
                    .background(c.card.copy(alpha = 0.92f))
                    .border(1.dp, c.stroke, HamyonShape.M)
                    .clickable(role = Role.Button) { nav.paywall(feature) }
                    .padding(horizontal = 22.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Glyphs.Lock, contentDescription = null, modifier = Modifier.size(24.dp))
                Text(title, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                Text(stringResource(R.string.plus_locked_message), fontSize = HamyonType.Label, color = c.note, textAlign = TextAlign.Center)
            }
        }
    }
}
