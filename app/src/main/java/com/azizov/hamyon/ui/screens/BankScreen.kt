package com.azizov.hamyon.ui.screens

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
    var pending by remember { mutableStateOf(container.suggestions.list) }
    var text by remember { mutableStateOf("") }
    var checked by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<ParsedPayment?>(null) }
    // Вернулись из системных настроек: доступ мог измениться.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        granted = BankNotificationService.accessGranted(context)
        BankNotificationService.ensureConnected(context)
        pending = container.suggestions.list
    }
    LaunchedEffect(Unit) {
        pending = container.suggestions.list
        // Состояние службы обновляется, пока экран открыт: подключение приходит не сразу.
        while (true) {
            connected = BankNotificationService.connected
            kotlinx.coroutines.delay(1000)
        }
    }

    fun openAccessSettings() {
        context.startActivity(Intent(AndroidSettings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    FormScreen(stringResource(R.string.bank_title), onBack) {
        FooterText(stringResource(R.string.bank_about))
        FormSection {
            ToggleRow(stringResource(R.string.bank_switch), settings.bankReadEnabled, { on ->
                if (on && !granted) disclosure = true
                container.settings.update { it.copy(bankReadEnabled = on) }
            })
            Text(
                stringResource(if (granted) R.string.bank_access_granted else R.string.bank_access_missing),
                fontSize = 13.sp, color = if (granted) c.income else c.expense, modifier = Modifier.padding(bottom = 6.dp),
            )
            if (!granted) TextButton(onClick = { openAccessSettings() }) { Text(stringResource(R.string.bank_access_open)) }
            if (granted) {
                Text(
                    stringResource(if (connected) R.string.bank_service_on else R.string.bank_service_off),
                    fontSize = 13.sp, color = if (connected) c.income else c.expense, modifier = Modifier.padding(bottom = 6.dp),
                )
            }
        }
        FooterText(stringResource(R.string.bank_privacy))
        FooterText(stringResource(R.string.bank_blocked_note))

        FormSection(title = stringResource(R.string.bank_test_title)) {
            OutlinedTextField(
                text, { text = it; checked = false }, Modifier.fillMaxWidth().padding(vertical = 6.dp),
                label = { Text(stringResource(R.string.bank_test_hint)) }, minLines = 3,
            )
            TextButton(onClick = { result = BankParser.parse(text); checked = true }, enabled = text.isNotBlank()) { Text(stringResource(R.string.bank_test_parse)) }
            if (checked) {
                val r = result
                if (r == null) {
                    Text(stringResource(R.string.bank_test_none), fontSize = 13.sp, color = c.expense, modifier = Modifier.padding(bottom = 8.dp))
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

        FormSection(title = stringResource(R.string.bank_battery_title)) {
            Text(stringResource(R.string.bank_battery_message), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 8.dp))
            TextButton(onClick = {
                context.startActivity(Intent(AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }) { Text(stringResource(R.string.bank_battery_open)) }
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
