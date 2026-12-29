package com.azizov.hamyon.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.azizov.hamyon.ui.components.BrandIcon
import com.azizov.hamyon.ui.components.PrimaryButton
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.azizov.hamyon.ui.components.splashDestination
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.AlertDialog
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
fun OnboardingScreen(onBack: () -> Unit) {
    val container = LocalContainer.current
    val context = LocalContext.current
    val c = HamyonTheme.colors
    var base by remember { mutableStateOf("TJS") }
    var problem by remember { mutableStateOf<String?>(null) }
    var signingIn by remember { mutableStateOf(false) }
    val sync by container.sync.state.collectAsStateWithLifecycle()
    // Вход прямо с первого экрана: данные из облака заменят его сами.
    if (signingIn) {
        BackHandler { signingIn = false }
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
    BackHandler(onBack = onBack)
    AppBackground {
        Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            Column(Modifier.fillMaxSize()) {
                Column(
                    Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(22.dp),
                ) {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        BrandIcon(84.dp, Modifier.splashDestination())
                        Text("Hamyon", fontSize = HamyonType.Number, fontWeight = FontWeight.Bold)
                        Text(
                            stringResource(R.string.onb_subtitle), fontSize = HamyonType.Label, lineHeight = 18.sp, textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Card(Modifier.widthIn(max = 720.dp).fillMaxWidth(), radius = 22.dp) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(stringResource(R.string.onb_base_currency), fontSize = HamyonType.Body, fontWeight = FontWeight.SemiBold)
                            Text(stringResource(R.string.onb_base_hint), fontSize = HamyonType.Subhead, lineHeight = 21.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            // Столбцы не уже 150, как на iPhone.
                            BoxWithConstraints {
                                val columns = maxOf(1, ((maxWidth.value + 10f) / 160f).toInt())
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    CurrencyCatalog.all.chunked(columns).forEach { row ->
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            row.forEach { entry -> CurrencyTile(entry, base == entry.code, Modifier.weight(1f)) { base = entry.code } }
                                            repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Column(
                    Modifier.fillMaxWidth().background(c.bar).padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    PrimaryButton(stringResource(R.string.onb_start)) { container.store.setUp(base); container.guide.begin() }
                    if (!sync.isOn) {
                        TextButton(onClick = { signingIn = true }, Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.sync_have_data), color = c.accent, fontSize = HamyonType.Body, textAlign = TextAlign.Center)
                        }
                    }
                    TextButton(onClick = { picker.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) }, Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.onb_restore), color = c.accent, fontSize = HamyonType.Body, textAlign = TextAlign.Center)
                    }
                }
            }
            BackArrow(onBack)
        }
    }
    problem?.let {
        AlertDialog(
            onDismissRequest = { problem = null },
            confirmButton = { TextButton(onClick = { problem = null }) { Text(stringResource(R.string.ok)) } },
            title = { Text(stringResource(R.string.data_backup)) },
            text = { Text(it) },
        )
    }
}

@Composable
private fun CurrencyTile(entry: CurrencyCatalog.Entry, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = HamyonTheme.colors
    Column(
        modifier
            .clip(HamyonShape.S)
            .background(if (on) c.accent.copy(alpha = 0.18f) else c.card)
            .border(BorderStroke(if (on) 2.dp else 1.dp, if (on) c.accent else c.stroke), HamyonShape.S)
            .selectable(on, role = Role.RadioButton, onClick = onClick)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text("${entry.code} · ${entry.symbol}", fontSize = HamyonType.Body, fontWeight = FontWeight.SemiBold)
        Text(entry.name, fontSize = HamyonType.Caption, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
