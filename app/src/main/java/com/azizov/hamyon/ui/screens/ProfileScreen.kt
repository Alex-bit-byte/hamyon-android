package com.azizov.hamyon.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.azizov.hamyon.R
import com.azizov.hamyon.logic.Cloud
import com.azizov.hamyon.logic.CloudProblem
import com.azizov.hamyon.logic.Language
import com.azizov.hamyon.logic.SyncProblem
import com.azizov.hamyon.logic.SyncState
import com.azizov.hamyon.ui.LocalContainer
import com.azizov.hamyon.ui.components.AppDialogSheet
import com.azizov.hamyon.ui.components.BrandIcon
import com.azizov.hamyon.ui.components.DialogChoice
import com.azizov.hamyon.ui.components.FooterText
import com.azizov.hamyon.ui.components.FormSection
import com.azizov.hamyon.ui.components.ListRow
import com.azizov.hamyon.ui.components.SubScreen
import com.azizov.hamyon.ui.theme.HamyonShape
import com.azizov.hamyon.ui.theme.HamyonTheme
import com.azizov.hamyon.ui.theme.HamyonType
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.launch

/** Аккаунт, в котором лежат данные: кнопка входа, а после него — своя страница (как `ProfileView` на iPhone). */
@Composable
fun ProfileScreen(onBack: () -> Unit, sheet: Boolean = false, onDone: () -> Unit = {}) {
    val state by LocalContainer.current.sync.state.collectAsStateWithLifecycle()
    val close = if (sheet) stringResource(R.string.sync_close) else null
    SubScreen(stringResource(if (state.isOn) R.string.sync_profile_title else R.string.sync_entry_title), onBack, sheet = sheet, closeTitle = close) { padding ->
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(padding),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (state.isOn) SignedIn(state) else SignIn(state, onDone)
        }
    }
}

/** Первая строка настроек. */
@Composable
fun ProfileRow(onClick: () -> Unit) {
    val state by LocalContainer.current.sync.state.collectAsStateWithLifecycle()
    val c = HamyonTheme.colors
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 10.dp).semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ProfilePicture(state, 46.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(if (state.isOn) profileTitle(state) else stringResource(R.string.sync_sign_in_short), fontWeight = FontWeight.SemiBold)
            Text(
                if (state.isOn) profileSubtitle(state) else stringResource(R.string.sync_ways_google),
                fontSize = HamyonType.Label, color = c.mute,
            )
        }
        if (state.problem != null) Icon(Icons.Rounded.Error, contentDescription = stringResource(R.string.sync_needs_attention), tint = c.expense)
        Icon(com.azizov.hamyon.ui.format.Glyphs.Right, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun profileTitle(state: SyncState): String = state.person?.name ?: state.person?.email ?: stringResource(R.string.sync_drive)

@Composable
private fun profileSubtitle(state: SyncState): String {
    val email = state.person?.email
    return if (state.person?.name != null && email != null) email else stringResource(R.string.sync_google_account)
}

/** Первые буквы имени; значок, когда имени нет. */
@Composable
private fun ProfilePicture(state: SyncState, size: Dp) {
    val c = HamyonTheme.colors
    val letters = (state.person?.name ?: state.person?.email ?: "").split(" ").filter { it.isNotEmpty() }
        .take(2).joinToString("") { it.take(1) }.uppercase()
    Box(Modifier.size(size).clip(CircleShape).background(c.accent.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
        if (state.isOn && letters.isNotEmpty()) {
            Text(letters, fontSize = (size.value * 0.38f).sp, fontWeight = FontWeight.SemiBold, color = c.accent)
        } else {
            Icon(Icons.Rounded.Person, contentDescription = null, tint = c.accent, modifier = Modifier.size(size * 0.5f))
        }
    }
}

@Composable
private fun SignIn(state: SyncState, onDone: () -> Unit) {
    val container = LocalContainer.current
    val c = HamyonTheme.colors
    val waiting = state.signingIn != null
    Column(
        Modifier.widthIn(max = 440.dp).fillMaxWidth().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(28.dp),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            BrandIcon(84.dp)
            Text(stringResource(R.string.sync_welcome_title), fontSize = HamyonType.Screen, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Text(stringResource(R.string.sync_welcome_text), fontSize = HamyonType.Label, lineHeight = 18.sp, color = c.mute, textAlign = TextAlign.Center)
        }
        Row(
            Modifier.fillMaxWidth().heightIn(min = 54.dp).clip(HamyonShape.M).background(c.card).border(1.dp, c.stroke, HamyonShape.M)
                .clickable(enabled = !waiting) {
                    // Вход идёт в области приложения: уход с экрана его не обрывает.
                    container.scope.launch {
                        container.sync.signIn(Cloud.Google, container.signInBridge)
                        if (container.sync.isOn) onDone()
                    }
                },
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                if (waiting) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                else Image(painterResource(R.drawable.ic_google_logo), contentDescription = null, modifier = Modifier.size(24.dp))
            }
            Text(stringResource(R.string.sync_google_button), fontWeight = FontWeight.SemiBold)
        }
        state.problem?.let { Problem(it) }
        Text(stringResource(R.string.sync_without), fontSize = HamyonType.Label, color = c.mute, textAlign = TextAlign.Center)
    }
}

@Composable
private fun Problem(problem: SyncProblem) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = HamyonTheme.colors.expense)
        Text(problemText(problem), fontSize = HamyonType.Label)
    }
}

@Composable
private fun problemText(problem: SyncProblem): String = when (problem) {
    SyncProblem.OtherAccount -> stringResource(R.string.sync_problem_other_account)
    SyncProblem.DataGone -> stringResource(R.string.sync_problem_gone)
    SyncProblem.NewerVersion -> stringResource(R.string.sync_problem_newer)
    SyncProblem.NotSaved -> stringResource(R.string.sync_problem_failed, stringResource(R.string.sync_problem_not_saved))
    is SyncProblem.MemoryNotSaved -> stringResource(R.string.sync_problem_memory, problem.reason)
    is SyncProblem.Failed -> when (val cause = problem.problem) {
        CloudProblem.Changed -> stringResource(R.string.sync_problem_changed)
        CloudProblem.Offline -> stringResource(R.string.sync_problem_offline)
        CloudProblem.Busy -> stringResource(R.string.sync_problem_busy)
        CloudProblem.NoAccount -> stringResource(R.string.sync_problem_account)
        CloudProblem.Full -> stringResource(R.string.sync_problem_full)
        CloudProblem.Cancelled -> stringResource(R.string.sync_problem_cancelled)
        CloudProblem.Denied -> stringResource(R.string.sync_problem_denied)
        is CloudProblem.Other -> {
            val status = cause.status
            val reason = if (status == null) cause.reason
            else stringResource(R.string.sync_problem_status, status) + if (cause.reason.isEmpty()) "" else ": ${cause.reason}"
            stringResource(R.string.sync_problem_failed, reason)
        }
    }
}

/** Кто вошёл, насколько свежи данные и как выйти. */
@Composable
private fun SignedIn(state: SyncState) {
    val container = LocalContainer.current
    val c = HamyonTheme.colors
    var confirmingExit by remember { mutableStateOf(false) }
    var confirmingDelete by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        FormSection {
            Column(
                Modifier.fillMaxWidth().padding(vertical = 14.dp).semantics(mergeDescendants = true) {},
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ProfilePicture(state, 84.dp)
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(profileTitle(state), fontSize = HamyonType.Title, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    Text(profileSubtitle(state), fontSize = HamyonType.Label, color = c.mute, textAlign = TextAlign.Center)
                }
            }
        }
        state.problem?.let { problem ->
            FormSection {
                Column {
                    Box(Modifier.padding(vertical = 10.dp)) { Problem(problem) }
                    if (state.needsSignIn) {
                        ActionRow(stringResource(R.string.sync_again), Icons.Rounded.Person, enabled = state.signingIn == null) {
                            container.scope.launch { container.sync.signInAgain(container.signInBridge) }
                        }
                    }
                }
            }
        }
        FormSection {
            Column {
                ListRow(stringResource(R.string.sync_data), detail = stringResource(R.string.sync_drive))
                ListRow(stringResource(R.string.sync_updated), detail = freshness(state))
                ActionRow(stringResource(R.string.sync_now), Icons.Rounded.Refresh, enabled = !state.isWorking) {
                    container.scope.launch { container.sync.sync() }
                }
            }
        }
        FooterText(stringResource(R.string.sync_footer))
        FormSection {
            Column {
                ActionRow(stringResource(R.string.sync_sign_out), Icons.AutoMirrored.Rounded.Logout) { confirmingExit = true }
                ActionRow(stringResource(R.string.sync_delete_row), Icons.Rounded.Delete, enabled = !state.isWorking, destructive = true) { confirmingDelete = true }
            }
        }
    }
    val exit = stringResource(R.string.sync_sign_out)
    val delete = stringResource(R.string.delete)
    if (confirmingExit) AppDialogSheet(
        stringResource(R.string.sync_sign_out_title), stringResource(R.string.sync_sign_out_message),
        listOf(DialogChoice(exit, Icons.AutoMirrored.Rounded.Logout) { container.scope.launch { container.sync.signOut() } }),
    ) { confirmingExit = false }
    if (confirmingDelete) AppDialogSheet(
        stringResource(R.string.sync_delete_title), stringResource(R.string.sync_delete_message),
        listOf(DialogChoice(delete, Icons.Rounded.Delete) { container.scope.launch { container.sync.deleteCloudCopy() } }),
    ) { confirmingDelete = false }
}

/** Строка-кнопка со значком, как `Label` в форме на iPhone. */
@Composable
private fun ActionRow(title: String, icon: ImageVector, enabled: Boolean = true, destructive: Boolean = false, onClick: () -> Unit) {
    val tint = when {
        !enabled -> HamyonTheme.colors.mute
        destructive -> HamyonTheme.colors.expense
        else -> HamyonTheme.colors.accent
    }
    Row(
        Modifier.fillMaxWidth().clickable(enabled = enabled, onClick = onClick).padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Text(title, color = tint)
    }
}

/** «обновляется…», «сегодня, 14:05» или «3 ноября, 14:05». */
@Composable
private fun freshness(state: SyncState): String {
    if (state.isWorking) return stringResource(R.string.sync_working)
    val date = state.lastExchange ?: return stringResource(R.string.sync_never)
    val zone = ZoneId.systemDefault()
    val locale = Locale(Language.current.code)
    val moment = date.atZone(zone)
    val time = DateTimeFormatter.ofPattern("HH:mm", locale).format(moment)
    if (moment.toLocalDate() == Instant.now().atZone(zone).toLocalDate()) return stringResource(R.string.sync_today, time)
    return DateTimeFormatter.ofPattern("d MMMM", locale).format(moment) + ", " + time
}
