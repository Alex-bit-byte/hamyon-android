package com.azizov.hamyon.ui.components

import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.Icons
import androidx.compose.material3.LocalContentColor
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import com.azizov.hamyon.ui.format.Glyphs
import androidx.compose.material3.Icon
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.azizov.hamyon.R
import com.azizov.hamyon.ui.LocalContainer
import com.azizov.hamyon.ui.LocalNavigator
import com.azizov.hamyon.ui.theme.HamyonTheme
import com.azizov.hamyon.ui.theme.HamyonShape

/**
 * Без подписки показывает содержимое размытым, с замком; по нажатию открывается экран подписки.
 * С подпиской — само содержимое. Блокирует только показ нового, данные никуда не деваются.
 */
@Composable
fun PlusLocked(feature: String, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val plus = LocalContainer.current.entitlements.isPlus
    if (plus) {
        Box(modifier) { content() }
        return
    }
    val nav = LocalNavigator.current
    Box(modifier.clip(HamyonShape.M).clickable { nav.paywall(feature) }) {
        Box(Modifier.blur(14.dp)) { content() }
        Box(
            Modifier.matchParentSize().background(HamyonTheme.colors.card.copy(alpha = 0.35f)),
            contentAlignment = Alignment.Center,
        ) {
            androidx.compose.foundation.layout.Row(
                Modifier.clip(RoundedCornerShape(50)).background(HamyonTheme.colors.accentStrong).padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Glyphs.Lock, contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.plus_locked_hint), color = androidx.compose.ui.graphics.Color.White, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
