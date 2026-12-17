package com.azizov.hamyon.ui.screens

import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.clickable
import com.azizov.hamyon.logic.BankSources
import androidx.compose.foundation.layout.PaddingValues
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.size
import com.azizov.hamyon.system.BankSetup
import android.content.Intent
import android.net.Uri
import android.provider.Settings as AndroidSettings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.azizov.hamyon.R
import com.azizov.hamyon.logic.BankParser
import com.azizov.hamyon.logic.ParsedPayment
import com.azizov.hamyon.logic.PaymentKind
import com.azizov.hamyon.logic.PaymentSuggestion
import com.azizov.hamyon.system.BankNotificationService
import com.azizov.hamyon.ui.LocalContainer
import com.azizov.hamyon.ui.LocalNavigator
import com.azizov.hamyon.ui.components.ConfirmDialog
import com.azizov.hamyon.ui.components.FooterText
import com.azizov.hamyon.ui.components.FormScreen
import com.azizov.hamyon.ui.components.FormSection
import com.azizov.hamyon.ui.components.ToggleRow
import com.azizov.hamyon.ui.format.LocalMoneyFormat
import com.azizov.hamyon.ui.format.shortDate
import com.azizov.hamyon.ui.settingsState
import com.azizov.hamyon.ui.theme.HamyonTheme
import com.azizov.hamyon.ui.theme.HamyonType

/** Настройка «Платежи из сообщений банка»: доступ к уведомлениям, проверка текста, предложения (HANDOFF, «Запись платежей из SMS»). */
@Composable
fun BankScreen(onBack: () -> Unit) {
    val container = LocalContainer.current
    val nav = LocalNavigator.current
    val context = LocalContext.current
    val settings by settingsState()
    val fmt = LocalMoneyFormat.current
    val c = HamyonTheme.colors
    val walletWord = stringResource(R.string.bank_wallet)
    var granted by remember { mutableStateOf(BankNotificationService.accessGranted(context)) }
    var disclosure by remember { mutableStateOf(false) }
    var connected by remember { mutableStateOf(BankNotificationService.connected) }
    var postGranted by remember { mutableStateOf(BankSetup.postPermissionGranted(context)) }
    var batteryOk by remember { mutableStateOf(BankSetup.batteryUnrestricted(context)) }
    var testState by remember { mutableStateOf(TestState.Idle) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val postLauncher = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { postGranted = it }
    var pending by remember { mutableStateOf(container.suggestions.list) }
    var text by remember { mutableStateOf("") }
    var checked by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<ParsedPayment?>(null) }
    // Вернулись из системных настроек: доступ мог измениться.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        granted = BankNotificationService.accessGranted(context)
        postGranted = BankSetup.postPermissionGranted(context)
        batteryOk = BankSetup.batteryUnrestricted(context)
        BankNotificationService.ensureConnected(context)
        pending = container.suggestions.list
    }
    LaunchedEffect(Unit) {
        pending = container.suggestions.list
        // Состояние службы обновляется, пока экран открыт: подключение приходит не сразу.
        while (true) {
            connected = BankNotificationService.connected
            granted = BankNotificationService.accessGranted(context)
            batteryOk = BankSetup.batteryUnrestricted(context)
            kotlinx.coroutines.delay(1000)
        }
    }

    fun openAccessSettings() = BankSetup.openAccessSettings(context)

    fun runTest() {
        if (!BankSetup.postTest(context)) { testState = TestState.NoPost; return }
        testState = TestState.Waiting
        scope.launch {
            var waited = 0
            while (waited < 8000 && BankSetup.testSeenAt == 0L) { kotlinx.coroutines.delay(250); waited += 250 }
            testState = when {
                BankSetup.testSeenAt == 0L -> TestState.Fail
                BankSetup.testParsed -> TestState.Ok
                else -> TestState.NotParsed
            }
            BankSetup.cancelTest(context)
        }
    }

    FormScreen(stringResource(R.string.bank_title), onBack) {
        FooterText(stringResource(R.string.bank_about))
        FormSection {
            ToggleRow(stringResource(R.string.bank_switch), settings.bankReadEnabled, { on ->
                if (on && !granted) disclosure = true
                container.settings.update { it.copy(bankReadEnabled = on) }
            })
        }
        FooterText(stringResource(R.string.bank_privacy))
        FooterText(stringResource(R.string.bank_blocked_note))

        // Мастер настройки: шаги проверяются сами и меняют вид, когда выполнены.
        FormSection(title = stringResource(R.string.bank_wizard_title)) {
            Text(stringResource(R.string.bank_wizard_hint), fontSize = HamyonType.Label, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 8.dp))
            if (android.os.Build.VERSION.SDK_INT >= 33) {
                WizardStep(stringResource(R.string.bank_step_post), stringResource(R.string.bank_step_post_text), postGranted,
                    stringResource(R.string.bank_action_grant)) { postLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS) }
            }
            WizardStep(stringResource(R.string.bank_step_access), stringResource(R.string.bank_step_access_text), granted,
                stringResource(R.string.bank_action_open)) { openAccessSettings() }
            if (!granted && BankSetup.mayBeRestricted(context)) {
                Text(stringResource(R.string.bank_step_restricted), fontSize = HamyonType.Label, color = c.expense, modifier = Modifier.padding(start = 34.dp, bottom = 4.dp))
                TextButton(onClick = { BankSetup.openAppSettings(context) }, Modifier.padding(start = 26.dp)) { Text(stringResource(R.string.bank_battery_open)) }
            }
            WizardStep(stringResource(R.string.bank_step_service), stringResource(R.string.bank_step_service_text), connected && granted,
                stringResource(R.string.bank_action_connect), enabled = granted) { BankNotificationService.ensureConnected(context) }
            WizardStep(stringResource(R.string.bank_step_battery), stringResource(R.string.bank_step_battery_text), batteryOk,
                stringResource(R.string.bank_action_open)) { BankSetup.openBatterySettings(context) }
            BankSetup.maker()?.let { maker ->
                WizardStep(stringResource(R.string.bank_step_autostart, stringResource(maker.label)), stringResource(R.string.bank_step_autostart_text), settings.bankAutostartDone,
                    stringResource(R.string.bank_action_open)) { BankSetup.openAutostart(context) }
                if (!settings.bankAutostartDone) {
                    TextButton(onClick = { container.settings.update { it.copy(bankAutostartDone = true) } }, Modifier.padding(start = 26.dp)) { Text(stringResource(R.string.bank_step_autostart_done)) }
                } else {
                    TextButton(onClick = { container.settings.update { it.copy(bankAutostartDone = false) } }, Modifier.padding(start = 26.dp)) { Text(stringResource(R.string.cancel)) }
                }
            }
            val testDone = testState == TestState.Ok
            WizardStep(stringResource(R.string.bank_step_test), stringResource(R.string.bank_step_test_text), testDone,
                stringResource(R.string.bank_step_test_run), enabled = testState != TestState.Waiting) { runTest() }
            val (message, tint) = when (testState) {
                TestState.Idle -> null to c.income
                TestState.Waiting -> stringResource(R.string.bank_step_test_waiting) to MaterialTheme.colorScheme.onSurfaceVariant
                TestState.Ok -> stringResource(R.string.bank_step_test_ok) to c.income
                TestState.NotParsed -> stringResource(R.string.bank_step_test_seen_not_parsed) to c.expense
                TestState.Fail -> stringResource(R.string.bank_step_test_fail) to c.expense
                TestState.NoPost -> stringResource(R.string.bank_step_test_no_post) to c.expense
            }
            message?.let { Text(it, fontSize = HamyonType.Label, color = tint, modifier = Modifier.padding(start = 34.dp, bottom = 8.dp)) }
        }

        BankSourcesSection()

        FormSection(title = stringResource(R.string.bank_test_title)) {
            OutlinedTextField(
                text, { text = it; checked = false }, Modifier.fillMaxWidth().padding(vertical = 6.dp),
                label = { Text(stringResource(R.string.bank_test_hint)) }, minLines = 3,
            )
            TextButton(onClick = { result = BankParser.parse(text); checked = true }, enabled = text.isNotBlank()) { Text(stringResource(R.string.bank_test_parse)) }
            if (checked) {
                val r = result
                if (r == null) {
                    Text(stringResource(R.string.bank_test_none), fontSize = HamyonType.Label, color = c.expense, modifier = Modifier.padding(bottom = 8.dp))
                } else {
                    Column(Modifier.padding(bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(stringResource(R.string.bank_test_kind, stringResource(kindTitle(r.kind))))
                        Text(stringResource(R.string.bank_test_amount, fmt.money(r.amount, r.currency ?: container.store.current.baseCurrency, masked = false)), fontWeight = FontWeight.SemiBold)
                        if (r.cards.isNotEmpty()) Text(stringResource(R.string.bank_test_card, r.cards.joinToString(", ") { if (it == BankParser.WALLET) walletWord else "*$it" }))
                        if (r.payee.isNotEmpty()) Text(stringResource(R.string.bank_test_payee, r.payee))
                        r.date?.let { Text(stringResource(R.string.bank_test_date, shortDate(it))) }
                    }
                    Button(
                        onClick = {
                            val s = PaymentSuggestion(
                                kind = r.kind, amount = r.amount, currency = r.currency, cards = r.cards, payee = r.payee,
                                date = r.date ?: java.time.Instant.now(), fingerprint = BankParser.fingerprint(text), source = "manual", created = java.time.Instant.now(),
                            )
                            container.suggestions.put(s)
                            nav.openRoute("record?suggestion=${s.id}")
                        },
                        Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = c.accentStrong, contentColor = Color.White),
                    ) { Text(stringResource(R.string.bank_test_create)) }
                }
            }
        }

        FormSection(title = stringResource(R.string.bank_pending)) {
            if (pending.isEmpty()) {
                Text(stringResource(R.string.bank_pending_none), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 10.dp))
            } else {
                pending.forEach { s ->
                    androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        TextButton(onClick = { nav.openRoute("record?suggestion=${s.id}") }, Modifier.weight(1f)) {
                            Text(
                                stringResource(kindTitle(s.kind)).replaceFirstChar { it.uppercase() } + " · " + fmt.money(s.amount, s.currency ?: container.store.current.baseCurrency, masked = false) +
                                    " · " + com.azizov.hamyon.ui.format.suggestionWhen(context, s) +
                                    (s.payee.takeIf { it.isNotEmpty() }?.let { " · $it" } ?: ""),
                                maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            )
                        }
                        androidx.compose.material3.IconButton(onClick = { container.dismissSuggestion(s.id); pending = container.suggestions.list }) {
                            androidx.compose.material3.Icon(com.azizov.hamyon.ui.format.Glyphs.Close, contentDescription = stringResource(R.string.bank_suggestion_delete))
                        }
                    }
                }
                TextButton(onClick = { container.dismissAllSuggestions(); pending = emptyList() }) { Text(stringResource(R.string.bank_pending_clear), color = c.expense) }
            }
        }
    }

    if (disclosure) {
        ConfirmDialog(
            stringResource(R.string.bank_disclosure_title), stringResource(R.string.bank_disclosure_message), stringResource(R.string.bank_disclosure_open),
            onConfirm = { disclosure = false; openAccessSettings() },
            onDismiss = { disclosure = false; container.settings.update { it.copy(bankReadEnabled = false) } },
            destructive = false,
        )
    }
}

private fun kindTitle(kind: PaymentKind): Int = when (kind) {
    PaymentKind.Expense -> R.string.bank_kind_expense
    PaymentKind.Income -> R.string.bank_kind_income
    PaymentKind.Transfer -> R.string.bank_kind_transfer
}

private enum class TestState { Idle, Waiting, Ok, NotParsed, Fail, NoPost }

/** Один шаг мастера: галочка или пустой кружок, заголовок, пояснение и кнопка, пока шаг не выполнен. */
@Composable
private fun WizardStep(title: String, text: String, done: Boolean, action: String, enabled: Boolean = true, onAction: () -> Unit) {
    val c = HamyonTheme.colors
    androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        androidx.compose.material3.Icon(
            if (done) com.azizov.hamyon.ui.format.Glyphs.Check else com.azizov.hamyon.ui.format.Glyphs.Circle,
            contentDescription = null, tint = if (done) c.income else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp).size(22.dp),
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold, color = if (done) c.income else MaterialTheme.colorScheme.onSurface)
            if (!done) {
                Text(text, fontSize = HamyonType.Label, color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(onClick = onAction, enabled = enabled, contentPadding = PaddingValues(0.dp)) { Text(action) }
            }
        }
    }
}

/** Плашка на главной: чтение включено, но не работает. */
@Composable
fun BankProblemBanner(onFix: () -> Unit) {
    val container = LocalContainer.current
    val context = LocalContext.current
    val settings by settingsState()
    var problem by remember { mutableStateOf(false) }
    // Подключение службы приходит не сразу после запуска: плашка появляется, только если за несколько секунд служба так и не ожила.
    LaunchedEffect(settings.bankReadEnabled) {
        problem = false
        if (!settings.bankReadEnabled) return@LaunchedEffect
        kotlinx.coroutines.delay(4000)
        while (true) {
            problem = !BankNotificationService.accessGranted(context) || !BankNotificationService.connected
            kotlinx.coroutines.delay(2000)
        }
    }
    if (problem && settings.bankReadEnabled) {
        com.azizov.hamyon.ui.components.Card(Modifier.fillMaxWidth(), onClick = onFix) {
            Text(stringResource(R.string.bank_banner_title), fontWeight = FontWeight.SemiBold, color = HamyonTheme.colors.expense)
            Text(stringResource(R.string.bank_banner_text), fontSize = HamyonType.Label, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp, bottom = 4.dp))
            Text(stringResource(R.string.bank_banner_fix), fontWeight = FontWeight.SemiBold, color = HamyonTheme.colors.accent)
        }
    }
}

/** «Откуда читать»: SMS-приложение телефона всегда, плюс приложения, которые выбрал пользователь; выключатель «все приложения». */
@Composable
private fun BankSourcesSection() {
    val container = LocalContainer.current
    val context = LocalContext.current
    val settings by settingsState()
    val c = HamyonTheme.colors
    val chosen = BankSources.parse(settings.bankSources)
    var picking by remember { mutableStateOf(false) }
    val pm = context.packageManager
    fun label(pkg: String): String =
        try { pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString() } catch (e: Exception) { pkg }
    val sms = BankNotificationService.defaultSmsApp(context)
    FormSection(title = stringResource(R.string.bank_sources_title)) {
        Text(stringResource(R.string.bank_sources_about), fontSize = HamyonType.Label, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 8.dp))
        androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            androidx.compose.material3.Icon(com.azizov.hamyon.ui.format.Glyphs.Check, contentDescription = null, tint = c.income, modifier = Modifier.size(22.dp))
            Text(stringResource(R.string.bank_sources_sms) + ": " + (sms?.let { label(it) } ?: stringResource(R.string.bank_sources_sms_unknown)), Modifier.weight(1f))
        }
        chosen.forEach { pkg ->
            androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                androidx.compose.material3.Icon(com.azizov.hamyon.ui.format.Glyphs.Check, contentDescription = null, tint = c.income, modifier = Modifier.size(22.dp))
                Text(label(pkg), Modifier.weight(1f), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                androidx.compose.material3.IconButton(onClick = { container.settings.update { it.copy(bankSources = BankSources.format(chosen - pkg)) } }) {
                    androidx.compose.material3.Icon(com.azizov.hamyon.ui.format.Glyphs.Close, contentDescription = stringResource(R.string.bank_sources_remove))
                }
            }
        }
        TextButton(onClick = { picking = true }) { Text(stringResource(R.string.bank_sources_add)) }
        ToggleRow(stringResource(R.string.bank_read_all), settings.bankReadAll, { on -> container.settings.update { it.copy(bankReadAll = on) } })
    }
    FooterText(stringResource(R.string.bank_read_all_note))
    FormSection {
        val zones = listOf("" to stringResource(R.string.bank_zone_phone)) + listOf(
            "Asia/Dushanbe", "Asia/Tashkent", "Asia/Almaty", "Asia/Bishkek", "Asia/Ashgabat", "Asia/Baku", "Asia/Yerevan", "Europe/Moscow",
            "Europe/Minsk", "Europe/Kyiv", "Europe/Istanbul", "Asia/Dubai", "Asia/Tbilisi", "Asia/Kolkata", "Europe/Berlin", "Europe/London", "America/New_York",
        ).map { it to it.substringAfter('/').replace('_', ' ') + " (" + it + ")" }
        com.azizov.hamyon.ui.components.DropdownRow(
            title = stringResource(R.string.bank_zone_title),
            value = zones.firstOrNull { it.first == settings.bankZone }?.second ?: settings.bankZone,
            options = zones,
            onSelect = { zone -> container.settings.update { it.copy(bankZone = zone) } },
        )
    }
    FooterText(stringResource(R.string.bank_zone_note))
    if (picking) {
        val excluded = chosen.toSet() + BankSources.MESSENGERS + context.packageName
        @Suppress("DEPRECATION")
        val apps = remember {
            pm.queryIntentActivities(android.content.Intent(android.content.Intent.ACTION_MAIN).addCategory(android.content.Intent.CATEGORY_LAUNCHER), 0)
                .map { it.activityInfo.packageName to it.loadLabel(pm).toString() }
                .distinctBy { it.first }
                .sortedBy { it.second.lowercase() }
        }
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { picking = false },
            confirmButton = { TextButton(onClick = { picking = false }) { Text(stringResource(R.string.cancel)) } },
            title = { Text(stringResource(R.string.bank_sources_pick)) },
            text = {
                androidx.compose.foundation.lazy.LazyColumn(Modifier.heightIn(max = 420.dp)) {
                    items(apps.filter { it.first !in excluded }, key = { it.first }) { (pkg, name) ->
                        Column(Modifier.fillMaxWidth().clickable {
                            container.settings.update { it.copy(bankSources = BankSources.format(chosen + pkg)) }
                            picking = false
                        }.padding(vertical = 10.dp)) {
                            Text(name)
                            Text(pkg, fontSize = HamyonType.Caption, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        }
                    }
                }
            },
        )
    }
}
