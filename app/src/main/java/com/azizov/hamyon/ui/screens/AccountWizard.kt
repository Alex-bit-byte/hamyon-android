package com.azizov.hamyon.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.azizov.hamyon.R
import com.azizov.hamyon.ui.theme.HamyonType
import com.azizov.hamyon.ui.format.IconCatalog
import com.azizov.hamyon.ui.components.FittedSheet
import com.azizov.hamyon.ui.components.DialogChoice
import com.azizov.hamyon.ui.components.AppDialogSheet
import com.azizov.hamyon.logic.sortedAccounts
import com.azizov.hamyon.logic.OpeningMoney
import androidx.compose.foundation.layout.Column
import com.azizov.hamyon.logic.Account
import com.azizov.hamyon.logic.AccountKind
import com.azizov.hamyon.logic.Money
import com.azizov.hamyon.ui.LocalContainer
import com.azizov.hamyon.ui.bookState
import com.azizov.hamyon.ui.components.Card
import com.azizov.hamyon.ui.components.ColorChoice
import com.azizov.hamyon.ui.components.TextFieldRow
import com.azizov.hamyon.ui.components.ToggleRow
import com.azizov.hamyon.ui.format.CurrencyCatalog
import com.azizov.hamyon.ui.format.Glyphs
import com.azizov.hamyon.ui.theme.HamyonTheme

/** Счета, на которых обычно лежит долг. */
private val AccountKind.isDebt: Boolean get() = this == AccountKind.Credit || this == AccountKind.Loan

private fun kindIcon(kind: AccountKind): String = when (kind) {
    AccountKind.Cash -> "banknote"
    AccountKind.Current -> "building.columns"
    AccountKind.Card -> "creditcard"
    AccountKind.Savings -> "banknote.fill"
    AccountKind.Credit -> "creditcard.trianglebadge.exclamationmark"
    AccountKind.Loan -> "percent"
    AccountKind.Investment -> "chart.line.uptrend.xyaxis"
    AccountKind.Other -> "wallet.bifold"
}

@Composable
private fun nameIdeas(kind: AccountKind): List<String> = when (kind) {
    AccountKind.Cash -> listOf(R.string.kind_cash, R.string.home_idea_wallet)
    AccountKind.Current -> listOf(R.string.kind_current, R.string.home_idea_salary_account)
    AccountKind.Card -> listOf(R.string.kind_card, R.string.home_idea_salary_card)
    AccountKind.Savings -> listOf(R.string.home_idea_piggy, R.string.kind_savings, R.string.home_idea_deposit)
    AccountKind.Credit -> listOf(R.string.kind_credit)
    AccountKind.Loan -> listOf(R.string.kind_loan, R.string.home_idea_installments)
    AccountKind.Investment -> listOf(R.string.kind_investment, R.string.home_idea_brokerage)
    AccountKind.Other -> listOf(R.string.home_idea_other)
}.map { stringResource(it) }

/** Новый счёт по шагам: что это, как назвать и в какой валюте, сколько на нём. */
@Composable
fun AccountWizard(onClose: () -> Unit) {
    val container = LocalContainer.current
    val book by bookState()
    val c = HamyonTheme.colors
    var draft by remember { mutableStateOf(Account(name = "", currency = book.baseCurrency, color = book.accounts.size)) }
    var balanceText by remember { mutableStateOf("") }
    var negative by remember { mutableStateOf(false) }
    var adding by remember { mutableStateOf<String?>(null) }
    var known by remember { mutableStateOf(book.currencies.map { it.code }) }
    // Добавленная отсюда валюта и есть та, в которой нужен счёт.
    LaunchedEffect(book.currencies) {
        val codes = book.currencies.map { it.code }
        codes.firstOrNull { it !in known }?.let { draft = draft.copy(currency = it) }
        known = codes
    }

    var askingSource by remember { mutableStateOf(false) }
    var pickingAccount by remember { mutableStateOf(false) }
    // Функция, а не значение: `::save` в мастере запоминается, и захваченная сумма осталась бы нулём.
    fun balance(): Long = (Money.parse(balanceText) ?: 0L).let { if (negative) -it else it }

    fun finish(money: OpeningMoney) {
        container.store.open(draft.copy(name = draft.name.trim()), balance(), money)
        onClose()
    }

    // Пустой счёт, долг и первые счета новой книги ни о чём не спрашивают: их сумма — то, что было до учёта.
    fun save() {
        if (balance() > 0 && !draft.kind.isDebt && container.store.current.records.isNotEmpty()) askingSource = true else finish(OpeningMoney.Existing)
    }

    val icons = listOf(kindIcon(draft.kind) to draft.color)
    WizardScreen(
        firstTitle = stringResource(R.string.home_new_account),
        title = stringResource(R.string.account),
        count = 3,
        dirty = draft.name.isNotEmpty() || balanceText.isNotEmpty(),
        onClose = onClose,
        problem = { step ->
            when {
                step == 1 && draft.name.isBlank() -> R.string.err_account_name
                step == 2 && balanceText.isNotEmpty() && Money.parse(balanceText) == null -> R.string.home_wizard_bad_balance
                else -> null
            }
        },
        problemTitle = stringResource(R.string.check_account),
        onSave = ::save,
        saveTitle = stringResource(R.string.home_wizard_create),
    ) { step ->
        when (step) {
            0 -> {
                Question(stringResource(R.string.home_wizard_kind))
                StepScroll {
                    AccountKind.entries.chunked(3).forEach { row ->
                        Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { kind ->
                                Tile(kindIcon(kind), c.accent, accountKindTitle(kind), draft.kind == kind, Modifier.weight(1f).fillMaxHeight()) {
                                    draft = draft.copy(kind = kind)
                                    negative = kind.isDebt
                                }
                            }
                            repeat(3 - row.size) { Box(Modifier.weight(1f)) }
                        }
                    }
                }
            }
            1 -> {
                SummaryBar(accountKindTitle(draft.kind), icons)
                StepScroll {
                    Question(stringResource(R.string.home_wizard_name))
                    val ideas = nameIdeas(draft.kind)
                    Card(Modifier.fillMaxWidth(), padding = androidx.compose.foundation.layout.PaddingValues(14.dp)) {
                        TextFieldRow(draft.name, { draft = draft.copy(name = it) }, stringResource(R.string.home_wizard_name_field), placeholder = stringResource(R.string.home_wizard_name_hint, ideas[0]))
                    }
                    Chips(ideas, ideas.indexOf(draft.name)) { draft = draft.copy(name = ideas[it]) }
                    Caption(stringResource(R.string.home_wizard_currency))
                    val codes = book.currencies.map { it.code }
                    Chips(codes, codes.indexOf(draft.currency), trailing = { AddCurrency(codes) { adding = it } }) { draft = draft.copy(currency = codes[it]) }
                    Caption(stringResource(R.string.home_wizard_color))
                    Card(Modifier.fillMaxWidth(), padding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 6.dp)) {
                        ColorChoice(draft.color) { draft = draft.copy(color = it) }
                    }
                    Card(Modifier.fillMaxWidth(), padding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 6.dp)) {
                        ToggleRow(stringResource(R.string.account_exclude), draft.excludedFromStats, { draft = draft.copy(excludedFromStats = it) })
                    }
                }
            }
            else -> {
                SummaryBar(draft.name, icons, note = draft.currency)
                Question(
                    stringResource(if (draft.kind.isDebt) R.string.home_wizard_owe else R.string.home_wizard_how_much),
                    hint = stringResource(R.string.home_wizard_balance_hint),
                )
                BigAmount(balanceText, draft.currency, { balanceText = it }, color = if (negative) c.expense else MaterialTheme.colorScheme.onSurface) {
                    if (!draft.kind.isDebt) Chips(listOf(stringResource(R.string.home_wizard_negative)), if (negative) 0 else -1) { negative = !negative }
                }
            }
        }
    }

    if (askingSource) {
        val sources = buildList {
            add(DialogChoice(stringResource(R.string.money_existing), Glyphs.Check, destructive = false) { finish(OpeningMoney.Existing) })
            add(DialogChoice(stringResource(R.string.money_record_income), IconCatalog.vector("square.and.pencil"), destructive = false) { finish(OpeningMoney.Income) })
            if (book.sortedAccounts().isNotEmpty()) {
                add(DialogChoice(stringResource(R.string.money_transfer), IconCatalog.vector("arrow.left.arrow.right"), destructive = false) { pickingAccount = true })
            }
        }
        AppDialogSheet(stringResource(R.string.money_source_title), stringResource(R.string.money_source_message), sources) { askingSource = false }
    }
    if (pickingAccount) FittedSheet(stringResource(R.string.money_from_account), { pickingAccount = false }) { close ->
        Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (book.sortedAccounts().any { it.currency != draft.currency }) {
                Text(stringResource(R.string.money_other_currency), Modifier.padding(horizontal = 4.dp), fontSize = HamyonType.Label, color = c.note)
            }
            // Нажатие на счёт и есть ответ.
            AccountTiles(book, selection = null) { id -> close { finish(OpeningMoney.Transfer(id)) } }
        }
    }

    adding?.let { code ->
        Dialog(onDismissRequest = { adding = null }, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
            // У окна диалога свои значки системных панелей: по умолчанию белые, на светлой теме их не видно.
            val view = LocalView.current
            val light = !HamyonTheme.colors.dark
            SideEffect {
                val window = (view.parent as? DialogWindowProvider)?.window ?: return@SideEffect
                WindowCompat.getInsetsController(window, view).run { isAppearanceLightStatusBars = light; isAppearanceLightNavigationBars = light }
            }
            CurrencyForm(code) { adding = null }
        }
    }
}

@Composable
private fun Caption(text: String) {
    Text(text, Modifier.padding(start = 4.dp, top = 4.dp), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = HamyonTheme.colors.note)
}

/** «+» после валют книги: остальные из списка, с выбором курса. */
@Composable
private fun AddCurrency(taken: List<String>, onPick: (String) -> Unit) {
    val c = HamyonTheme.colors
    var menu by remember { mutableStateOf(false) }
    val label = stringResource(R.string.home_wizard_add_currency)
    Box {
        Box(
            Modifier.size(44.dp, 37.dp).clip(RoundedCornerShape(14.dp)).background(c.accent.copy(alpha = 0.16f))
                .clickable(onClickLabel = label, role = Role.Button) { menu = true },
            contentAlignment = Alignment.Center,
        ) { Icon(Glyphs.Plus, contentDescription = label, tint = c.accent, modifier = Modifier.size(18.dp)) }
        DropdownMenu(menu, { menu = false }) {
            CurrencyCatalog.all.filter { it.code !in taken }.forEach { entry ->
                DropdownMenuItem({ Text("${entry.code} · ${entry.name}") }, { menu = false; onPick(entry.code) })
            }
        }
    }
}
