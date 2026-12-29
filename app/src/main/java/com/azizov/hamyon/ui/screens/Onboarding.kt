package com.azizov.hamyon.ui.screens

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.azizov.hamyon.ui.components.splashDestination
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.azizov.hamyon.R
import com.azizov.hamyon.logic.StoreIssue
import com.azizov.hamyon.ui.LocalContainer
import com.azizov.hamyon.ui.components.AppBackground
import com.azizov.hamyon.ui.components.Card
import com.azizov.hamyon.ui.format.CurrencyCatalog
import com.azizov.hamyon.ui.theme.HamyonTheme
import com.azizov.hamyon.ui.theme.HamyonType
import com.azizov.hamyon.ui.theme.HamyonShape

/** Первый запуск: выбор основной валюты; приложение заведёт счёт «Наличные» и стартовые категории. */
@Composable
fun OnboardingScreen() {
    val container = LocalContainer.current
    val context = LocalContext.current
    val c = HamyonTheme.colors
    var base by remember { mutableStateOf("TJS") }
    var problem by remember { mutableStateOf<String?>(null) }
    var signingIn by remember { mutableStateOf(false) }
    val sync by container.sync.state.collectAsStateWithLifecycle()
    // Вход прямо с первого экрана: данные из облака заменят его сами.
    if (signingIn) {
        androidx.activity.compose.BackHandler { signingIn = false }
        ProfileScreen(onBack = { signingIn = false }, sheet = true, onDone = { signingIn = false })
        return
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        try {
            val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: error("empty")
            container.store.restore(text)
        } catch (e: Exception) {
            problem = context.getString(R.string.restore_failed) + ": " + (e.message ?: "")
        }
    }
    AppBackground {
        Column(Modifier.windowInsetsPadding(WindowInsets.safeDrawing)) {
            LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(24.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                item {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        com.azizov.hamyon.ui.components.BrandIcon(84.dp, Modifier.splashDestination())
                        Text("Finance", fontSize = HamyonType.Number, fontWeight = FontWeight.Bold)
                        Text(
                            stringResource(R.string.onb_subtitle), fontSize = HamyonType.Label, lineHeight = 18.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                item {
                    Card(Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.onb_base_currency), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(stringResource(R.string.onb_base_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 8.dp))
                        CurrencyCatalog.all.chunked(2).forEach { pair ->
                            Row(Modifier.padding(vertical = 5.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                pair.forEach { entry ->
                                    val selected = base == entry.code
                                    Column(
                                        Modifier
                                            .weight(1f)
                                            .clip(HamyonShape.M)
                                            .background(if (selected) c.soft else c.stroke.copy(alpha = if (c.dark) 0.65f else 1f))
                                            .border(BorderStroke(2.dp, if (selected) c.accent else androidx.compose.ui.graphics.Color.Transparent), HamyonShape.M)
                                            .clickable { base = entry.code }
                                            .padding(12.dp),
                                    ) {
                                        Text("${entry.code} · ${entry.symbol}", fontWeight = FontWeight.Bold)
                                        Text(entry.name, fontSize = HamyonType.Label, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                    }
                                }
                                if (pair.size == 1) androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
            Column(Modifier.padding(horizontal = 24.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                com.azizov.hamyon.ui.components.PrimaryButton(stringResource(R.string.onb_start)) { container.store.setUp(base); container.guide.begin() }
                if (!sync.isOn) {
                    TextButton(onClick = { signingIn = true }, Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.sync_have_data), color = c.accent, fontSize = HamyonType.Label, fontWeight = FontWeight.SemiBold)
                    }
                }
                TextButton(onClick = { picker.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) }, Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.onb_restore), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = HamyonType.Label, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
    problem?.let {
        AlertDialog(
            onDismissRequest = { problem = null },
            confirmButton = { TextButton(onClick = { problem = null }) { Text(stringResource(R.string.ok)) } },
            text = { Text(it) },
        )
    }
}

/** Файл с данными нельзя трогать (новее приложения или не открылся): ничего не сохраняется. */
@Composable
fun DataBlockedScreen(issue: StoreIssue) {
    AppBackground {
        Column(
            Modifier.windowInsetsPadding(WindowInsets.safeDrawing).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp, androidx.compose.ui.Alignment.CenterVertically),
        ) {
            Text(stringResource(R.string.data_blocked_title), fontSize = HamyonType.Screen, fontWeight = FontWeight.Bold)
            Text(issueText(issue), style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
fun issueText(issue: StoreIssue): String = when (issue.kind) {
    StoreIssue.Kind.NewerVersion -> stringResource(R.string.issue_newer)
    StoreIssue.Kind.Unreadable -> stringResource(R.string.issue_unreadable)
    StoreIssue.Kind.CorruptBlocked -> stringResource(R.string.issue_corrupt_blocked)
    StoreIssue.Kind.CorruptSetAside -> stringResource(R.string.issue_corrupt_set_aside, issue.detail)
    StoreIssue.Kind.SaveFailed -> stringResource(R.string.issue_save_failed, issue.detail)
}
