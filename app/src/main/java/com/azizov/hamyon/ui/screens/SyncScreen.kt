package com.azizov.hamyon.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.azizov.hamyon.R
import com.azizov.hamyon.system.Access
import com.azizov.hamyon.system.SyncStatus
import com.azizov.hamyon.ui.LocalContainer
import com.azizov.hamyon.ui.components.ConfirmDialog
import com.azizov.hamyon.ui.components.FooterText
import com.azizov.hamyon.ui.components.FormScreen
import com.azizov.hamyon.ui.components.FormSection
import com.azizov.hamyon.ui.components.ListRow
import com.azizov.hamyon.ui.settingsState
import com.azizov.hamyon.ui.theme.HamyonTheme
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.launch

/** Синхронизация между Android-устройствами через скрытую папку приложения в Google Диске. */
@Composable
fun SyncScreen(onBack: () -> Unit) {
    val container = LocalContainer.current
    val settings by settingsState()
    val sync = container.sync
    val status by sync.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var confirmDelete by remember { mutableStateOf(false) }
    var confirmSignOut by remember { mutableStateOf(false) }
    var confirmSignOutDelete by remember { mutableStateOf(false) }
    fun forgetAccount() {
        container.settings.update { it.copy(syncEnabled = false, syncAccount = "", lastSyncAt = 0L) }
        sync.stopWatching()
    }

    suspend fun proceed(access: Access, launch: (android.app.PendingIntent) -> Unit): Unit = when (access) {
        is Access.Granted -> {
            container.settings.update { it.copy(syncEnabled = true, syncAccount = access.account.ifEmpty { it.syncAccount }) }
            sync.startWatching()
            sync.syncNow(access.token, access.account)
            Unit
        }
        is Access.NeedsConsent -> launch(access.intent)
        is Access.Failed -> Unit.also { sync.reportError(access.message) }
    }

    val consent = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) scope.launch { proceed(sync.authorize()) { } }
    }
    fun enable() = scope.launch { proceed(sync.authorize()) { consent.launch(IntentSenderRequest.Builder(it).build()) } }

    FormScreen(stringResource(R.string.sync_title), onBack) {
        FooterText(stringResource(R.string.sync_about))
        if (!settings.syncEnabled) {
            FormSection {
                TextButton(onClick = { enable() }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.sync_enable)) }
            }
            FooterText(stringResource(R.string.sync_not_configured))
        } else {
            FormSection {
                if (settings.syncAccount.isNotEmpty()) ListRow(stringResource(R.string.sync_account, settings.syncAccount))
                val last = if (settings.lastSyncAt == 0L) stringResource(R.string.sync_never)
                else stringResource(R.string.sync_last, DateTimeFormatter.ofPattern("d MMMM, HH:mm", com.azizov.hamyon.system.AppLocale.locale).withZone(ZoneId.systemDefault()).format(Instant.ofEpochMilli(settings.lastSyncAt)))
                ListRow(last)
                ListRow(
                    when (val s = status) {
                        SyncStatus.Idle -> ""
                        SyncStatus.Working -> stringResource(R.string.sync_working)
                        is SyncStatus.Done -> stringResource(R.string.sync_done)
                        is SyncStatus.Error -> if (s.newerVersion) stringResource(R.string.sync_newer) else stringResource(R.string.sync_error, s.message)
                    },
                )
                TextButton(onClick = { enable() }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.sync_now)) }
                TextButton(onClick = { confirmSignOut = true }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.sync_sign_out)) }
                TextButton(onClick = { confirmDelete = true }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.sync_delete_cloud), color = HamyonTheme.colors.expense) }
                TextButton(onClick = { confirmSignOutDelete = true }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.sync_sign_out_delete), color = HamyonTheme.colors.expense) }
            }
            FooterText(stringResource(R.string.sync_merge_note))
        }
    }
    if (confirmDelete) {
        ConfirmDialog(
            stringResource(R.string.sync_delete_cloud_title), stringResource(R.string.sync_delete_cloud_message), stringResource(R.string.delete),
            onConfirm = {
                scope.launch {
                    val access = sync.authorize()
                    if (access is Access.Granted && sync.deleteCloudCopy(access.token)) {
                        container.settings.update { it.copy(syncEnabled = false) }
                        sync.stopWatching()
                    }
                }
            },
            onDismiss = { confirmDelete = false },
        )
    }
    if (confirmSignOut) {
        ConfirmDialog(
            stringResource(R.string.sync_sign_out_title), stringResource(R.string.sync_sign_out_message), stringResource(R.string.sync_sign_out),
            onConfirm = { forgetAccount() },
            onDismiss = { confirmSignOut = false },
        )
    }
    if (confirmSignOutDelete) {
        ConfirmDialog(
            stringResource(R.string.sync_sign_out_delete_title), stringResource(R.string.sync_sign_out_delete_message), stringResource(R.string.delete),
            onConfirm = {
                scope.launch {
                    val access = sync.authorize()
                    if (access is Access.Granted && sync.deleteCloudCopy(access.token)) forgetAccount()
                    else if (access is Access.Failed) sync.reportError(access.message)
                }
            },
            onDismiss = { confirmSignOutDelete = false },
        )
    }
}
