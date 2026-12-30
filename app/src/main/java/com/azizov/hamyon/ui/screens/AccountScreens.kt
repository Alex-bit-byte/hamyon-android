package com.azizov.hamyon.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.azizov.hamyon.R
import com.azizov.hamyon.ui.format.IconCatalog
import com.azizov.hamyon.ui.components.DialogChoice
import com.azizov.hamyon.ui.components.AppDialogSheet
import com.azizov.hamyon.logic.Account
import com.azizov.hamyon.logic.AccountKind
import com.azizov.hamyon.logic.Book
import com.azizov.hamyon.logic.Money
import com.azizov.hamyon.logic.Period
import com.azizov.hamyon.logic.PeriodMode
import com.azizov.hamyon.logic.RecordFilter
import com.azizov.hamyon.logic.account
import com.azizov.hamyon.logic.allLoans
import com.azizov.hamyon.logic.balance
import com.azizov.hamyon.logic.expected
import com.azizov.hamyon.logic.groupedByDay
import com.azizov.hamyon.logic.records
import com.azizov.hamyon.logic.runningBalances
import com.azizov.hamyon.logic.sortedAccounts
import com.azizov.hamyon.logic.toBase
import com.azizov.hamyon.logic.totalBalance
import com.azizov.hamyon.ui.LocalContainer
import com.azizov.hamyon.ui.LocalNavigator
import com.azizov.hamyon.ui.bookState
import com.azizov.hamyon.ui.components.AccountBadge
import com.azizov.hamyon.ui.components.ActionButton
import com.azizov.hamyon.ui.components.Card
import com.azizov.hamyon.ui.components.ColorChoice
import com.azizov.hamyon.ui.components.ConfirmDialog
import com.azizov.hamyon.ui.components.DropdownRow
import com.azizov.hamyon.ui.components.EmptyHint
import com.azizov.hamyon.ui.components.FooterText
import com.azizov.hamyon.ui.components.FormScreen
import com.azizov.hamyon.ui.components.FormSection
import com.azizov.hamyon.ui.components.ListRow
import com.azizov.hamyon.ui.components.MessageDialog
import com.azizov.hamyon.ui.components.PeriodBar
import com.azizov.hamyon.ui.components.RecordRow
import com.azizov.hamyon.ui.components.SplitAmount
import com.azizov.hamyon.ui.components.SubScreen
import com.azizov.hamyon.ui.components.TextFieldRow
import com.azizov.hamyon.ui.components.ToggleRow
import com.azizov.hamyon.ui.components.changed
import com.azizov.hamyon.ui.components.fabSurface
import com.azizov.hamyon.ui.components.rememberReorderState
import com.azizov.hamyon.ui.components.reorderable
import com.azizov.hamyon.ui.format.CurrencyCatalog
import com.azizov.hamyon.ui.format.Glyphs
import com.azizov.hamyon.ui.format.LocalMoneyFormat
import com.azizov.hamyon.ui.format.accountDeletionMessage
import com.azizov.hamyon.ui.format.dayTitle
import com.azizov.hamyon.ui.theme.HamyonTheme
import com.azizov.hamyon.ui.theme.HamyonType
import java.time.Instant
import java.util.UUID
import kotlin.math.abs

/** Один счёт: остаток, что ожидается и его записи за период. */
@Composable
fun AccountDetailScreen(id: String, onBack: () -> Unit) {
    val book by bookState()
    val nav = LocalNavigator.current
    val context = LocalContext.current
    val c = HamyonTheme.colors
    val accountId = remember(id) { runCatching { UUID.fromString(id) }.getOrNull() }
    val account = book.account(accountId)
    var period by remember { mutableStateOf(Period(PeriodMode.Month, Instant.now())) }
    var existed by rememberSaveable { mutableStateOf(false) }
    // Счёт удалён из его же формы: экран закрывается сам.
    LaunchedEffect(account == null) { if (account != null) existed = true else if (existed) onBack() }
    if (account == null || accountId == null) {
        SubScreen(stringResource(R.string.settings_accounts), onBack) {
            Box(Modifier.fillMaxSize().padding(it)) { EmptyHint(stringResource(R.string.account_deleted_title), stringResource(R.string.account_deleted_message), "trash") }
        }
        return
    }
    val records = remember(book, period, accountId) { book.records(RecordFilter(range = period.range(), accountIDs = setOf(accountId))) }
    val days = remember(records) { book.groupedByDay(records) }
    val balances = remember(book, accountId) { book.runningBalances(accountId) }
    val latest = remember(book, accountId) { book.records(RecordFilter(accountIDs = setOf(accountId))).firstOrNull()?.date }
    val add = { nav.openRecord(null, "expense", id) }
    val edit = { nav.openRoute("accountForm?id=$id") }
    SubScreen(
        account.name, onBack,
        actions = { ActionButton(onClick = edit) { Icon(Glyphs.Pencil, contentDescription = stringResource(R.string.edit)) } },
        floatingActionButton = {
            Box(Modifier.size(62.dp).fabSurface().clickable(onClick = add), contentAlignment = Alignment.Center) {
                Icon(Glyphs.Plus, contentDescription = stringResource(R.string.add), tint = Color.White, modifier = Modifier.size(30.dp))
            }
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = padding.calculateTopPadding() + 8.dp, bottom = padding.calculateBottomPadding() + 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                val hint = stringResource(R.string.home_edit_account_hint)
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth().clickable(onClickLabel = hint, role = Role.Button, onClick = edit), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            AccountBadge(account, 40.dp)
                            Column {
                                Text(accountKindTitle(account.kind), fontSize = 15.sp, color = c.note)
                                if (account.excludedFromStats) IconLine(Glyphs.EyeSlash, stringResource(R.string.home_not_in_stats_long), 12)
                            }
                        }
                        Column {
                            val balance = book.balance(accountId)
                            val ink = if (balance < 0) c.expense else MaterialTheme.colorScheme.onSurface
                            Text(stringResource(R.string.home_balance), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = c.note)
                            Box(Modifier.shrinkToFit()) { Text(LocalMoneyFormat.current.money(balance, account.currency), fontSize = 34.sp, fontWeight = FontWeight.Bold, color = ink, maxLines = 1, softWrap = false) }
                        }
                        if (account.currency != book.baseCurrency) {
                            Text("≈ " + LocalMoneyFormat.current.money(book.toBase(book.balance(accountId), account.currency), book.baseCurrency), fontSize = 15.sp, color = c.note)
                        }
                        book.expected(accountId)?.let { expected ->
                            val amount = (if (expected < 0) "−" else "+") + LocalMoneyFormat.current.money(abs(expected), account.currency)
                            IconLine(Icons.Rounded.Schedule, stringResource(R.string.balance_expected, amount), 15)
                        }
                    }
                }
            }
            item { PeriodBar(period, { period = it }, latest = latest) }
            if (days.isEmpty()) item {
                Card(Modifier.fillMaxWidth()) {
                    EmptyHint(stringResource(R.string.no_records_title), stringResource(R.string.no_records_account), "tray", actionTitle = stringResource(R.string.home_new_record), action = add)
                }
            }
            days.forEach { group ->
                item {
                    Text(
                        dayTitle(context, group.day).replaceFirstChar { it.uppercase() },
                        Modifier.padding(start = 16.dp, top = 12.dp).semantics { heading() },
                        fontSize = HamyonType.Body, fontWeight = FontWeight.SemiBold, color = c.note,
                    )
                }
                item {
                    Card(Modifier.fillMaxWidth(), padding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
                        group.records.forEachIndexed { index, record ->
                            // Разделитель начинается под названием, а не под значком.
                            if (index > 0) HorizontalDivider(Modifier.padding(start = 52.dp), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f))
                            RecordRow(record, book, accountID = accountId, balanceAfter = balances[record.id]) { openRecord(nav, record, book) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IconLine(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, size: Int) {
    val note = HamyonTheme.colors.note
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Icon(icon, contentDescription = null, tint = note, modifier = Modifier.size(size.dp))
        Text(text, fontSize = size.sp, color = note)
    }
}

/** «Все счета»: общий баланс и список; порядок меняется удержанием. */
@Composable
fun AllAccountsScreen(onBack: () -> Unit) {
    val container = LocalContainer.current
    val nav = LocalNavigator.current
    val book by bookState()
    val c = HamyonTheme.colors
    val money = LocalMoneyFormat.current
    val accounts = book.sortedAccounts()
    val byId = accounts.associateBy { it.id }
    val add = rememberAddAccount(book) { nav.openRoute("accountForm?id=") }
    SubScreen(
        stringResource(R.string.home_all_accounts), onBack,
        actions = { ActionButton(onClick = add) { Icon(Glyphs.Plus, contentDescription = stringResource(R.string.home_new_account)) } },
    ) { padding ->
        val order = rememberReorderState(accounts.map { it.id }) { container.store.moveAccounts(it) }
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(c.accent.copy(alpha = 0.12f)).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(Modifier.size(42.dp).clip(CircleShape).background(c.accent.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Layers, contentDescription = null, tint = c.accent, modifier = Modifier.size(23.dp))
                }
                Column {
                    Text(stringResource(R.string.total_balance), fontSize = 13.sp, color = c.note)
                    SplitAmount(money.money(book.totalBalance(), book.baseCurrency), 25.sp, MaterialTheme.colorScheme.onSurface, c.note)
                }
            }
            order.items.forEach { accountId ->
                val account = byId[accountId] ?: return@forEach
                key(accountId) {
                    AccountLine(account, book, Modifier.reorderable(order, accountId)) {
                        if (order.dragged == null) nav.openRoute("account/$accountId")
                    }
                }
            }
            if (accounts.any { it.excludedFromStats }) {
                IconLine(Glyphs.EyeSlash, stringResource(R.string.home_excluded_footer), 13)
            }
        }
    }
}

@Composable
private fun AccountLine(account: Account, book: Book, modifier: Modifier, onClick: () -> Unit) {
    val c = HamyonTheme.colors
    val balance = book.balance(account.id)
    Card(modifier.fillMaxWidth(), padding = PaddingValues(horizontal = 14.dp, vertical = 12.dp), onClick = onClick, radius = 18.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AccountBadge(account, 38.dp)
            Text(account.name, Modifier.weight(1f), fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (account.excludedFromStats) Icon(Glyphs.EyeSlash, contentDescription = stringResource(R.string.home_not_in_stats), tint = c.note, modifier = Modifier.size(15.dp))
            Text(
                LocalMoneyFormat.current.money(balance, account.currency), fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1,
                color = if (balance < 0) c.expense else MaterialTheme.colorScheme.onSurface,
            )
            Icon(Glyphs.Right, contentDescription = null, tint = c.mute, modifier = Modifier.size(18.dp))
        }
    }
}

/** Новый счёт заводится по шагам, исправляется формой. */
@Composable
fun AccountForm(id: String, onBack: () -> Unit) {
    if (id.isEmpty()) AccountWizard(onBack) else AccountEdit(id, onBack)
}

@Composable
private fun AccountEdit(id: String, onBack: () -> Unit) {
    val container = LocalContainer.current
    val book by bookState()
    val existing = remember(id) { runCatching { UUID.fromString(id) }.getOrNull()?.let { container.store.current.account(it) } }
    if (existing == null) {
        LaunchedEffect(Unit) { onBack() }
        return
    }
    var draft by remember { mutableStateOf(existing) }
    val currentBalance = remember { book.balance(existing.id) }
    var balanceText by remember { mutableStateOf(Money.editable(abs(currentBalance))) }
    var negative by remember { mutableStateOf(currentBalance < 0) }
    var problem by remember { mutableStateOf<Int?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    // Суммы держатся в валюте счёта: под ними она меняться не может.
    val used = book.records.any { it.accountID == draft.id || it.toAccountID == draft.id } ||
        book.planned.any { it.accountID == draft.id || it.toAccountID == draft.id } ||
        book.allLoans.any { it.accountID == draft.id } || book.debts.any { it.accountID == draft.id }

    /** Счёт и введённый остаток ждут ответа, откуда разница. */
    var correction by remember { mutableStateOf<Pair<Account, Long>?>(null) }

    fun save() {
        val name = draft.name.trim()
        if (name.isEmpty()) { problem = R.string.err_account_name; return }
        val amount = if (balanceText.isBlank()) 0L else Money.parse(balanceText) ?: run { problem = R.string.err_account_balance; return }
        val entered = if (negative) -amount else amount
        val account = draft.copy(name = name)
        // Введённое — остаток сейчас. Откуда разница, знает только пользователь.
        val difference = entered - book.balance(existing.id)
        if (difference != 0L && account.currency == existing.currency) { correction = account to entered; return }
        container.store.save(account.copy(initialBalance = existing.initialBalance + difference))
        onBack()
    }

    FormScreen(stringResource(R.string.account), onBack, dirty = changed(draft, Money.parse(balanceText) ?: 0L, negative), isNew = false, onSave = ::save) {
        FormSection {
            TextFieldRow(draft.name, { draft = draft.copy(name = it) }, stringResource(R.string.account_name), autoFocus = draft.name.isEmpty(), placeholder = stringResource(R.string.account_name_hint))
            DropdownRow(stringResource(R.string.account_type), accountKindTitle(draft.kind), AccountKind.entries.map { it to accountKindTitle(it) }, { draft = draft.copy(kind = it) })
            if (!used) {
                DropdownRow(stringResource(R.string.account_currency), "${draft.currency} · ${CurrencyCatalog.name(draft.currency)}", book.currencies.map { it.code to "${it.code} · ${CurrencyCatalog.name(it.code)}" }, { draft = draft.copy(currency = it) })
            } else {
                ListRow(stringResource(R.string.account_currency), detail = draft.currency)
            }
        }
        FormSection(title = stringResource(R.string.account_balance_header_edit)) {
            OutlinedAmountField(
                balanceText, { balanceText = Money.sanitize(it) }, if (negative) HamyonTheme.colors.expense else HamyonTheme.colors.income,
                stringResource(R.string.account_current_balance), Modifier.padding(vertical = 6.dp),
            )
            ToggleRow(stringResource(R.string.account_balance_negative), negative, { negative = it })
        }
        FooterText(stringResource(R.string.account_balance_footer_edit))
        FormSection(title = stringResource(R.string.account_color)) { ColorChoice(draft.color) { draft = draft.copy(color = it) } }
        FormSection {
            ToggleRow(stringResource(R.string.account_exclude), draft.excludedFromStats, { draft = draft.copy(excludedFromStats = it) })
            ToggleRow(stringResource(R.string.account_archive), draft.archived, { draft = draft.copy(archived = it) })
        }
        FooterText(stringResource(R.string.account_flags_footer))
        FormSection {
            TextButton(onClick = { confirmDelete = true }, enabled = book.accounts.size > 1, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.account_delete), color = if (book.accounts.size > 1) HamyonTheme.colors.expense else HamyonTheme.colors.mute)
            }
        }
        if (book.accounts.size <= 1) FooterText(stringResource(R.string.account_delete_last))
    }
    problem?.let { MessageDialog(stringResource(it), { problem = null }, title = stringResource(R.string.check_account)) }
    correction?.let { (account, entered) ->
        val difference = entered - book.balance(account.id)
        val more = difference > 0
        fun finish(recorded: Boolean) { container.store.save(account, entered, recorded); onBack() }
        AppDialogSheet(
            stringResource(if (more) R.string.balance_more else R.string.balance_less, LocalMoneyFormat.current.money(abs(difference), account.currency)),
            stringResource(if (more) R.string.balance_more_message else R.string.balance_less_message),
            listOf(
                DialogChoice(stringResource(if (more) R.string.money_record_income else R.string.money_record_expense), IconCatalog.vector("square.and.pencil"), destructive = false) { finish(true) },
                DialogChoice(stringResource(R.string.balance_correct), Glyphs.Check, destructive = false) { finish(false) },
            ),
        ) { correction = null }
    }
    if (confirmDelete) {
        ConfirmDialog(
            stringResource(R.string.account_delete_title, existing.name), accountDeletionMessage(LocalContext.current, book, existing.id),
            stringResource(R.string.account_delete_confirm),
            onConfirm = { container.store.deleteAccount(existing.id); onBack() }, onDismiss = { confirmDelete = false },
        )
    }
}
