package com.azizov.hamyon.ui.screens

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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.azizov.hamyon.R
import com.azizov.hamyon.system.nothingToCheck
import com.azizov.hamyon.system.promptUnlock
import com.azizov.hamyon.ui.theme.HamyonTheme
import com.azizov.hamyon.ui.theme.HamyonType

/** Экран блокировки: закрывает приложение, пока вход не подтверждён отпечатком, лицом или кодом устройства. */
@Composable
fun LockScreen(onNothingToCheck: () -> Unit, onUnlocked: () -> Unit) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val title = stringResource(R.string.unlock_prompt)
    val ask = { if (nothingToCheck(context)) onNothingToCheck() else activity?.let { promptUnlock(it, title, onUnlocked) } ?: Unit }
    LaunchedEffect(Unit) { ask() }
    Column(
        Modifier.fillMaxSize().background(HamyonTheme.colors.top).clickable(enabled = false) {}.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        Icon(Glyphs.Lock, contentDescription = null, modifier = Modifier.size(48.dp))
        Text(stringResource(R.string.unlock_title), fontSize = HamyonType.Title, fontWeight = FontWeight.Bold)
        Button(onClick = { ask() }) { Text(stringResource(R.string.unlock_button)) }
    }
}
