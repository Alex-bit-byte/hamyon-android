package com.azizov.hamyon.ui.screens

import com.azizov.hamyon.system.rememberTurnOnReminders
import com.azizov.hamyon.ui.components.percentText
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.background
import com.azizov.hamyon.ui.components.changed
import com.azizov.hamyon.ui.components.PillSegments
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.clickable
import com.azizov.hamyon.ui.components.ActionButton
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.Icons
import androidx.compose.material3.LocalContentColor
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import com.azizov.hamyon.ui.format.Glyphs
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.Arrangement
import com.azizov.hamyon.ui.components.SwipeAction
import com.azizov.hamyon.ui.components.SwipeActionRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.azizov.hamyon.R
import com.azizov.hamyon.logic.Debt
import com.azizov.hamyon.logic.DebtDirection
import com.azizov.hamyon.logic.DebtState
import com.azizov.hamyon.logic.Goal
import com.azizov.hamyon.logic.GoalState
import com.azizov.hamyon.logic.Id
import com.azizov.hamyon.logic.Loan
import com.azizov.hamyon.logic.LoanMath
import com.azizov.hamyon.logic.LoanScheme
import com.azizov.hamyon.logic.Money
import com.azizov.hamyon.logic.NoticeTarget
import com.azizov.hamyon.logic.PlusFeature
import com.azizov.hamyon.logic.account
import com.azizov.hamyon.logic.allLoans
import com.azizov.hamyon.logic.balance
import com.azizov.hamyon.logic.convert
import com.azizov.hamyon.logic.currencyOf
import com.azizov.hamyon.logic.goalProgress
import com.azizov.hamyon.logic.isFull
import com.azizov.hamyon.logic.loan
import com.azizov.hamyon.logic.monthlyNeeded
import com.azizov.hamyon.logic.remaining
import com.azizov.hamyon.logic.repaid
import com.azizov.hamyon.logic.repayments
import com.azizov.hamyon.logic.sortedAccounts
import com.azizov.hamyon.logic.summary
import com.azizov.hamyon.logic.toBase
import com.azizov.hamyon.ui.LocalContainer
import com.azizov.hamyon.ui.LocalNavigator
import com.azizov.hamyon.ui.bookState
import com.azizov.hamyon.ui.components.AmountLine
import com.azizov.hamyon.ui.components.Card
import com.azizov.hamyon.ui.components.ColorChoice
import com.azizov.hamyon.ui.components.ConfirmDialog
import com.azizov.hamyon.ui.components.DateRow
import com.azizov.hamyon.ui.components.DropdownRow
import com.azizov.hamyon.ui.components.EmptyHint
import com.azizov.hamyon.ui.components.FooterText
import com.azizov.hamyon.ui.components.FormScreen
import com.azizov.hamyon.ui.components.FormSection
import com.azizov.hamyon.ui.components.GoalSummary
import com.azizov.hamyon.ui.components.HeroAmount
import com.azizov.hamyon.ui.components.IconBadge
import com.azizov.hamyon.ui.components.IconChoice
import com.azizov.hamyon.ui.components.ListRow
import com.azizov.hamyon.ui.components.MessageDialog
import com.azizov.hamyon.ui.components.MoneyText
import com.azizov.hamyon.ui.components.ProgressBar
import com.azizov.hamyon.ui.components.RecordRow
import com.azizov.hamyon.ui.components.SubScreen
import com.azizov.hamyon.ui.components.TextFieldRow
import com.azizov.hamyon.ui.components.ToggleRow
import com.azizov.hamyon.ui.format.LocalMoneyFormat
import com.azizov.hamyon.ui.format.dayTitle
import com.azizov.hamyon.ui.format.shortDate
import com.azizov.hamyon.ui.theme.HamyonTheme
import com.azizov.hamyon.ui.theme.tagColor
import java.math.BigDecimal
import java.time.Instant
import kotlin.math.roundToInt
import com.azizov.hamyon.ui.theme.HamyonType

@Composable
private fun ListScreen(title: String, onBack: () -> Unit, onAdd: () -> Unit, content: @Composable (PaddingValues) -> Unit) {
    SubScreen(title, onBack, actions = { ActionButton(onClick = onAdd) { Icon(Glyphs.Plus, contentDescription = stringResource(R.string.add)) } }) { padding ->
        com.azizov.hamyon.ui.components.PullToAdd(Modifier.fillMaxSize(), onAdd = onAdd) { content(padding) }
    }
}

@Composable
private fun listPadding(padding: PaddingValues) = PaddingValues(16.dp, padding.calculateTopPadding() + 4.dp, 16.dp, padding.calculateBottomPadding() + 24.dp)

// MARK: Цели

@Composable
fun GoalsScreen(onBack: () -> Unit) {
    val container = LocalContainer.current
    val nav = LocalNavigator.current
    val book by bookState()
    val c = HamyonTheme.colors
    var deleting by remember { mutableStateOf<Goal?>(null) }
    val add = { if (container.entitlements.canAdd(PlusFeature.Goals, book)) nav.openRoute("goalForm?id=") else nav.paywall("Goals") }
    ListScreen(stringResource(R.string.plans_goals), onBack, add) { padding ->
        LazyColumn(Modifier.fillMaxSize(), contentPadding = listPadding(padding), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (book.goals.isEmpty()) item {
                Card(Modifier.fillMaxWidth()) {
                    EmptyHint(stringResource(R.string.goal_empty_title), stringResource(R.string.goal_empty_message), "flag")
                    TextButton(onClick = add, Modifier.fillMaxWidth()) { Text(stringResource(R.string.goal_add)) }
                }
            }
            GoalState.entries.forEach { state ->
                val goals = book.goals.filter { it.state == state }
                if (goals.isNotEmpty()) {
                    item { Text(goalStateTitle(state), fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    goals.forEach { goal ->
                        item(key = goal.id) {
                            val deposit = SwipeAction(stringResource(R.string.goal_deposit), Glyphs.Plus, c.savingsButton) { nav.openRoute("goalMoney/${goal.id}?withdraw=false") }
                            val trailing = when (state) {
                                GoalState.Reached -> listOf(
                                    SwipeAction(stringResource(R.string.goal_repeat), Glyphs.Repeat, c.balance) {
                                        if (container.entitlements.canAdd(PlusFeature.Goals, book)) container.store.repeatGoal(goal.id) else nav.paywall("Goals")
                                    },
                                    SwipeAction(stringResource(R.string.delete), Glyphs.Trash, c.expense) { deleting = goal },
                                )
                                GoalState.Active -> listOf(SwipeAction(stringResource(R.string.goal_pause), Glyphs.Pause, c.loan) { container.store.save(goal.copy(state = GoalState.Paused)) }, deleteSwipe { deleting = goal })
                                GoalState.Paused -> listOf(SwipeAction(stringResource(R.string.goal_resume), Glyphs.Play, c.income) { container.store.save(goal.copy(state = GoalState.Active)) }, deleteSwipe { deleting = goal })
                            }
                            Card(Modifier.fillMaxWidth(), padding = PaddingValues(0.dp)) {
                                SwipeActionRow(leading = if (state == GoalState.Reached) emptyList() else listOf(deposit), trailing = trailing, fullSwipe = false) {
                                    Column(Modifier.padding(16.dp)) {
                                        GoalSummary(goal, book.baseCurrency) { nav.openRoute("goalForm?id=${goal.id}") }
                                        val monthly = monthlyNeeded(goal)
                                        if (state == GoalState.Active && monthly != null) {
                                            Text(stringResource(R.string.goal_monthly, LocalMoneyFormat.current.money(monthly, book.baseCurrency)), fontSize = HamyonType.Label, color = c.savingsButton, modifier = Modifier.padding(top = 6.dp))
                                        }
                                        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            if (state != GoalState.Reached) {
                                                if (goal.saved > 0) Button(onClick = { nav.openRoute("goalMoney/${goal.id}?withdraw=true") }, colors = ButtonDefaults.buttonColors(containerColor = c.stroke, contentColor = MaterialTheme.colorScheme.onSurface)) { Text(stringResource(R.string.goal_withdraw)) }
                                                Button(onClick = { nav.openRoute("goalMoney/${goal.id}?withdraw=false") }, colors = ButtonDefaults.buttonColors(containerColor = c.savingsButton, contentColor = androidx.compose.ui.graphics.Color.White)) {
                                                    Icon(Glyphs.Plus, contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.goal_deposit))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    deleting?.let { goal -> ConfirmDialog(stringResource(R.string.goal_delete_title, goal.name), stringResource(R.string.goal_delete_message), stringResource(R.string.delete), { container.store.deleteGoal(goal.id) }, { deleting = null }, showMessage = false) }
}

@Composable
fun goalStateTitle(state: GoalState) = stringResource(
    when (state) {
        GoalState.Active -> R.string.goal_state_active
        GoalState.Paused -> R.string.goal_state_paused
        GoalState.Reached -> R.string.goal_state_reached
    },
)

@Composable
fun GoalForm(id: String, onBack: () -> Unit) {
    val container = LocalContainer.current
    val book by bookState()
    val existing = remember(id) { uuid(id)?.let { u -> container.store.current.goals.firstOrNull { it.id == u } } }
    // Новое создаётся по шагам, исправление — одной формой.
    if (existing == null) {
        GoalWizard(onBack)
        return
    }
    var draft by remember { mutableStateOf(existing ?: Goal(name = "", target = 0, color = book.goals.size)) }
    var targetText by remember { mutableStateOf(Money.editable(draft.target)) }
    var savedText by remember { mutableStateOf(Money.editable(draft.saved)) }
    var hasDate by remember { mutableStateOf(draft.desiredDate != null) }
    var problem by remember { mutableStateOf<Int?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    fun save() {
        val name = draft.name.trim()
        if (name.isEmpty()) { problem = R.string.err_name; return }
        val target = Money.parse(targetText)?.takeIf { it > 0 } ?: run { problem = R.string.err_goal_target; return }
        val saved = if (savedText.isBlank()) 0L else Money.parse(savedText) ?: 0L
        container.store.save(draft.copy(name = name, target = target, saved = saved, desiredDate = if (hasDate) draft.desiredDate ?: Instant.now() else null))
        onBack()
    }
    FormScreen(stringResource(if (existing == null) R.string.goal_new else R.string.goal_edit), onBack, dirty = changed(draft, targetText, savedText, hasDate), onSave = ::save) {
        FormSection {
            TextFieldRow(draft.name, { draft = draft.copy(name = it) }, stringResource(R.string.account_name), autoFocus = existing == null, placeholder = stringResource(R.string.goal_name_hint))
            OutlinedAmountField(targetText, { targetText = Money.sanitize(it) }, HamyonTheme.colors.savingsButton, stringResource(R.string.goal_target), Modifier.padding(vertical = 6.dp))
            OutlinedAmountField(savedText, { savedText = Money.sanitize(it) }, MaterialTheme.colorScheme.onSurface, stringResource(R.string.goal_already_saved), Modifier.padding(vertical = 6.dp))
            ToggleRow(stringResource(R.string.goal_desired_date), hasDate, { hasDate = it })
            if (hasDate) DateRow(stringResource(R.string.goal_by_date), draft.desiredDate ?: Instant.now()) { draft = draft.copy(desiredDate = it) }
            if (existing != null) DropdownRow(stringResource(R.string.goal_state), goalStateTitle(draft.state), GoalState.entries.map { it to goalStateTitle(it) }, { draft = draft.copy(state = it) })
        }
        FormSection(title = stringResource(R.string.category_icon)) { IconChoice(draft.icon, tagColor(draft.color)) { draft = draft.copy(icon = it) } }
        FormSection(title = stringResource(R.string.account_color)) { ColorChoice(draft.color) { draft = draft.copy(color = it) } }
        FormSection { TextFieldRow(draft.note, { draft = draft.copy(note = it) }, stringResource(R.string.goal_note), singleLine = false) }
        if (existing != null) FormSection { TextButton(onClick = { confirmDelete = true }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.goal_delete), color = HamyonTheme.colors.expense) } }
    }
    problem?.let { MessageDialog(stringResource(it), { problem = null }, title = stringResource(R.string.check_goal)) }
    if (confirmDelete && existing != null) ConfirmDialog(stringResource(R.string.goal_delete_title, existing.name), stringResource(R.string.goal_delete_message), stringResource(R.string.delete), { container.store.deleteGoal(existing.id); onBack() }, { confirmDelete = false }, showMessage = false)
}

/** Внести деньги в цель или снять; со счётом деньги реально двигаются. */
@Composable
fun GoalMoneyScreen(id: String, withdrawStart: Boolean, onBack: () -> Unit) {
    val container = LocalContainer.current
    val book by bookState()
    val goal = book.goals.firstOrNull { it.id.toString() == id }
    var withdrawing by remember { mutableStateOf(withdrawStart) }
    var amountText by remember { mutableStateOf("") }
    var accountId by remember { mutableStateOf<Id?>(null) }
    if (goal == null) { onBack(); return }
    FormScreen(goal.name, onBack, dirty = changed(amountText, accountId), onSave = {
        val amount = Money.parse(amountText)?.takeIf { it > 0 } ?: return@FormScreen
        container.store.addToGoal(goal.id, if (withdrawing) -amount else amount, accountId)
        onBack()
    }, saveLabel = stringResource(R.string.done)) {
        FormSection {
            PillSegments(
                listOf(stringResource(R.string.goal_deposit), stringResource(R.string.goal_withdraw)), if (withdrawing) 1 else 0,
                Modifier.padding(vertical = 6.dp), enabled = { it == 0 || goal.saved > 0 },
            ) { withdrawing = it == 1 }
            OutlinedAmountField(amountText, { amountText = Money.sanitize(it) }, HamyonTheme.colors.savingsButton, stringResource(R.string.goal_amount), Modifier.padding(vertical = 6.dp), autoActivate = true)
            DropdownRow(
                stringResource(if (withdrawing) R.string.goal_to_account else R.string.goal_from_account),
                book.account(accountId)?.name ?: stringResource(R.string.goal_dont_move),
                listOf<Pair<Id?, String>>(null to stringResource(R.string.goal_dont_move)) + book.sortedAccounts().map { it.id to it.name },
                { accountId = it },
            )
        }
        if (goal.saved > 0) {
            FormSection {
                TextButton(onClick = { container.store.completeGoal(goal.id, accountId); onBack() }, Modifier.fillMaxWidth()) { Icon(Glyphs.Check, contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.goal_complete)) }
            }
            FooterText(stringResource(R.string.goal_complete_hint))
        }
        FormSection { GoalSummary(goal, book.baseCurrency) }
    }
}

// MARK: Долги

@Composable
fun debtDirectionTitle(d: DebtDirection) = stringResource(if (d == DebtDirection.Lent) R.string.debt_lent else R.string.debt_borrowed)

@Composable
fun DebtsScreen(onBack: () -> Unit) {
    val container = LocalContainer.current
    val nav = LocalNavigator.current
    val book by bookState()
    val fmt = LocalMoneyFormat.current
    val add = { if (container.entitlements.canAdd(PlusFeature.Debts, book)) nav.openRoute("debtForm?id=") else nav.paywall("Debts") }
    val active = book.debts.filter { it.state == DebtState.Active }
    val closed = book.debts.filter { it.state != DebtState.Active }
    var deleting by remember { mutableStateOf<Debt?>(null) }
    deleting?.let { debt ->
        ConfirmDialog(stringResource(R.string.debt_delete_title), stringResource(R.string.debt_delete_message), stringResource(R.string.delete), { container.store.deleteDebt(debt.id) }, { deleting = null }, showMessage = false)
    }
    ListScreen(stringResource(R.string.plans_debts), onBack, add) { padding ->
        LazyColumn(Modifier.fillMaxSize(), contentPadding = listPadding(padding), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (book.debts.isEmpty()) item {
                Card(Modifier.fillMaxWidth()) {
                    EmptyHint(stringResource(R.string.debt_empty_title), stringResource(R.string.debt_empty_message), "arrow.left.arrow.right")
                    TextButton(onClick = add, Modifier.fillMaxWidth()) { Text(stringResource(R.string.debt_add)) }
                }
            }
            listOf(DebtDirection.Lent, DebtDirection.Borrowed).forEach { direction ->
                val list = active.filter { it.direction == direction }
                if (list.isNotEmpty()) {
                    item { Text(debtDirectionTitle(direction), fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    item { DebtsCard(list, book, { deleting = it }) { nav.openRoute("debt/${it.id}") } }
                }
            }
            if (closed.isNotEmpty()) {
                item { Text(stringResource(R.string.debt_closed_section), fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                item { DebtsCard(closed, book, { deleting = it }) { nav.openRoute("debt/${it.id}") } }
            }
        }
    }
}

/** Долги одной карточкой; каждую строку можно смахнуть влево. */
@Composable
private fun DebtsCard(debts: List<Debt>, book: com.azizov.hamyon.logic.Book, onDelete: (Debt) -> Unit, onOpen: (Debt) -> Unit) {
    Card(Modifier.fillMaxWidth(), padding = PaddingValues(0.dp)) {
        debts.forEach { debt ->
            androidx.compose.runtime.key(debt.id) {
                SwipeActionRow(trailing = listOf(deleteSwipe { onDelete(debt) })) {
                    Box(Modifier.padding(horizontal = 16.dp)) { DebtRow(debt, book) { onOpen(debt) } }
                }
            }
        }
    }
}

@Composable
private fun DebtRow(debt: Debt, book: com.azizov.hamyon.logic.Book, onClick: () -> Unit) {
    val c = HamyonTheme.colors
    val currency = book.currencyOf(debt.accountID)
    val subtitle = when (debt.state) {
        DebtState.Active -> debt.dueDate?.let { stringResource(R.string.debt_return_until, shortDate(it)) } ?: stringResource(if (debt.direction == DebtDirection.Lent) R.string.debt_verb_lent else R.string.debt_verb_borrowed)
        DebtState.Closed -> stringResource(R.string.debt_closed)
        DebtState.Forgiven -> stringResource(R.string.debt_forgiven)
    }
    ListRow(
        debt.person, subtitle = subtitle,
        leading = { IconBadge("arrow.left.arrow.right", c.loan, 38.dp) },
        trailing = {
            Column(horizontalAlignment = Alignment.End) {
                MoneyText(if (debt.state == DebtState.Active) book.remaining(debt) else debt.amount, currency)
                Text(stringResource(R.string.debt_of, LocalMoneyFormat.current.money(debt.amount, currency)), fontSize = HamyonType.Caption, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        onClick = onClick,
    )
}

@Composable
fun DebtDetailScreen(id: String, onBack: () -> Unit) {
    val container = LocalContainer.current
    val nav = LocalNavigator.current
    val book by bookState()
    val c = HamyonTheme.colors
    val debt = book.debts.firstOrNull { it.id.toString() == id }
    var confirm by remember { mutableStateOf<String?>(null) }
    if (debt == null) { SubScreen(stringResource(R.string.plans_debts), onBack) {}; return }
    val currency = book.currencyOf(debt.accountID)
    SubScreen(debt.person, onBack, actions = { ActionButton(onClick = { nav.openRoute("debtForm?id=$id") }) { Icon(Glyphs.Pencil, contentDescription = stringResource(R.string.edit)) } }) { padding ->
        LazyColumn(Modifier.fillMaxSize(), contentPadding = listPadding(padding), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Card(Modifier.fillMaxWidth()) {
                    HeroAmount(debtDirectionTitle(debt.direction), book.remaining(debt), currency)
                    ProgressBar(if (debt.amount > 0) book.repaid(debt).toDouble() / debt.amount else 0.0, c.income, Modifier.padding(vertical = 8.dp))
                    AmountLine(stringResource(R.string.debt_amount), debt.amount, currency)
                    AmountLine(stringResource(R.string.debt_repaid), book.repaid(debt), currency, c.income)
                    debt.dueDate?.let { Text(stringResource(R.string.debt_return_until, shortDate(it)), Modifier.padding(top = 8.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            }
            item {
                Card(Modifier.fillMaxWidth()) {
                    if (debt.state == DebtState.Active) {
                        TextButton(onClick = { nav.openRoute("repayment/$id") }, Modifier.fillMaxWidth()) { Icon(Glyphs.Plus, contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.debt_add_repayment)) }
                        if (debt.direction == DebtDirection.Lent) TextButton(onClick = { confirm = "forgive" }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.debt_forgive)) }
                        TextButton(onClick = { confirm = "close" }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.debt_close)) }
                    } else {
                        TextButton(onClick = { container.store.setDebtState(DebtState.Active, debt.id) }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.debt_reopen)) }
                    }
                }
            }
            item {
                Card(Modifier.fillMaxWidth(), padding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)) {
                    Text(stringResource(R.string.debt_repayments), fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(vertical = 6.dp))
                    val repayments = book.repayments(debt)
                    if (repayments.isEmpty()) Text(stringResource(R.string.debt_no_repayments), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 8.dp))
                    repayments.forEach { r -> RecordRow(r, book) { nav.openRecord(r.id.toString(), null, null) } }
                }
            }
            item {
                Card(Modifier.fillMaxWidth()) {
                    TextButton(onClick = { confirm = "delete" }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.debt_delete), color = c.expense) }
                }
            }
        }
    }
    when (confirm) {
        "close" -> ConfirmDialog(stringResource(R.string.debt_close), "", stringResource(R.string.debt_close), { container.store.setDebtState(DebtState.Closed, debt.id) }, { confirm = null }, destructive = false)
        "forgive" -> ConfirmDialog(stringResource(R.string.debt_forgive), "", stringResource(R.string.debt_forgive), { container.store.setDebtState(DebtState.Forgiven, debt.id) }, { confirm = null }, destructive = false)
        "delete" -> ConfirmDialog(stringResource(R.string.debt_delete_title), stringResource(R.string.debt_delete_message), stringResource(R.string.delete), { container.store.deleteDebt(debt.id); onBack() }, { confirm = null }, showMessage = false)
    }
}

@Composable
fun DebtForm(id: String, onBack: () -> Unit) {
    val container = LocalContainer.current
    val book by bookState()
    val existing = remember(id) { uuid(id)?.let { u -> container.store.current.debts.firstOrNull { it.id == u } } }
    // Новое создаётся по шагам, исправление — одной формой.
    if (existing == null) {
        DebtWizard(onBack)
        return
    }
    var draft by remember { mutableStateOf(existing ?: Debt(direction = DebtDirection.Lent, person = "", accountID = book.sortedAccounts().firstOrNull()?.id ?: java.util.UUID.randomUUID(), amount = 0, date = Instant.now())) }
    var amountText by remember { mutableStateOf(Money.editable(draft.amount)) }
    var hasDue by remember { mutableStateOf(draft.dueDate != null) }
    var problem by remember { mutableStateOf<Int?>(null) }
    fun save() {
        val person = draft.person.trim()
        if (person.isEmpty()) { problem = R.string.err_debt_person; return }
        val amount = Money.parse(amountText)?.takeIf { it > 0 } ?: run { problem = R.string.err_debt_amount; return }
        container.store.save(draft.copy(person = person, amount = amount, dueDate = if (hasDue) draft.dueDate ?: Instant.now() else null))
        onBack()
    }
    FormScreen(stringResource(if (existing == null) R.string.debt_new else R.string.debt_edit), onBack, dirty = changed(draft, amountText, hasDue), onSave = ::save) {
        FormSection {
            PillSegments(DebtDirection.entries.map { debtDirectionTitle(it) }, draft.direction.ordinal, Modifier.padding(vertical = 6.dp)) { draft = draft.copy(direction = DebtDirection.entries[it]) }
            TextFieldRow(draft.person, { draft = draft.copy(person = it) }, stringResource(R.string.debt_person), autoFocus = existing == null, placeholder = stringResource(R.string.debt_person_hint))
            OutlinedAmountField(amountText, { amountText = Money.sanitize(it) }, HamyonTheme.colors.loan, stringResource(R.string.debt_amount), Modifier.padding(vertical = 6.dp))
            DropdownRow(
                stringResource(if (draft.direction == DebtDirection.Lent) R.string.debt_from_account else R.string.debt_to_account),
                book.account(draft.accountID)?.name ?: "", book.sortedAccounts().map { it.id to it.name }, { draft = draft.copy(accountID = it) },
            )
            DateRow(stringResource(R.string.debt_date), draft.date) { draft = draft.copy(date = it) }
            ToggleRow(stringResource(R.string.debt_due), hasDue, { hasDue = it })
            if (hasDue) DateRow(stringResource(R.string.debt_return_by), draft.dueDate ?: Instant.now()) { draft = draft.copy(dueDate = it) }
        }
        FormSection { TextFieldRow(draft.note, { draft = draft.copy(note = it) }, stringResource(R.string.note_hint), singleLine = false) }
    }
    problem?.let { MessageDialog(stringResource(it), { problem = null }, title = stringResource(R.string.check_debt)) }
}

@Composable
fun RepaymentScreen(id: String, onBack: () -> Unit) {
    val container = LocalContainer.current
    val book by bookState()
    val debt = book.debts.firstOrNull { it.id.toString() == id }
    var amountText by remember { mutableStateOf("") }
    var accountId by remember { mutableStateOf(debt?.accountID) }
    var date by remember { mutableStateOf(Instant.now()) }
    if (debt == null) { onBack(); return }
    FormScreen(stringResource(R.string.debt_add_repayment), onBack, dirty = changed(amountText, accountId, date), onSave = {
        val amount = Money.parse(amountText)?.takeIf { it > 0 } ?: return@FormScreen
        val account = accountId ?: return@FormScreen
        container.store.addRepayment(debt.id, amount, account, date)
        container.inbox.dismiss(NoticeTarget.Debt(debt.id))
        onBack()
    }) {
        FormSection {
            OutlinedAmountField(amountText, { amountText = Money.sanitize(it) }, HamyonTheme.colors.income, stringResource(R.string.goal_amount), Modifier.padding(vertical = 6.dp), autoActivate = true)
            TextButton(onClick = { amountText = Money.editable(book.convert(book.remaining(debt), book.currencyOf(debt.accountID), book.currencyOf(accountId))) }) {
                Text(stringResource(if (debt.direction == DebtDirection.Lent) R.string.debt_take_all_lent else R.string.debt_take_all_borrowed))
            }
            DropdownRow(
                stringResource(if (debt.direction == DebtDirection.Lent) R.string.debt_repay_to else R.string.debt_repay_from),
                book.account(accountId)?.name ?: "", book.sortedAccounts().map { it.id to it.name }, { accountId = it },
            )
            com.azizov.hamyon.ui.components.DateTimeRows(date, { date = it })
        }
    }
}

// MARK: Кредиты

@Composable
fun LoansScreen(onBack: () -> Unit) {
    val container = LocalContainer.current
    val nav = LocalNavigator.current
    val book by bookState()
    val c = HamyonTheme.colors
    val fmt = LocalMoneyFormat.current
    val add = { if (container.entitlements.canAdd(PlusFeature.Loans, book)) nav.openRoute("loanForm?id=") else nav.paywall("Loans") }
    var deleting by remember { mutableStateOf<com.azizov.hamyon.logic.Loan?>(null) }
    deleting?.let { loan ->
        ConfirmDialog(stringResource(R.string.loan_delete_title, loan.name), stringResource(R.string.loan_delete_message), stringResource(R.string.delete), { container.store.deleteLoan(loan.id) }, { deleting = null }, showMessage = false)
    }
    ListScreen(stringResource(R.string.plans_loans), onBack, add) { padding ->
        LazyColumn(Modifier.fillMaxSize(), contentPadding = listPadding(padding), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (book.allLoans.isEmpty()) item {
                Card(Modifier.fillMaxWidth()) {
                    EmptyHint(stringResource(R.string.loan_empty_title), stringResource(R.string.loan_empty_message), "percent")
                    TextButton(onClick = add, Modifier.fillMaxWidth()) { Text(stringResource(R.string.loan_add)) }
                }
            }
            book.allLoans.forEach { loan ->
                item(key = loan.id) {
                    val summary = book.summary(loan)
                    val currency = book.currencyOf(loan.accountID)
                    SwipeDeleteCard(onDelete = { deleting = loan }) {
                    Column(Modifier.fillMaxWidth().clickable { nav.openRoute("loan/${loan.id}") }.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            IconBadge("percent", tagColor(loan.color), 38.dp)
                            Column(Modifier.weight(1f)) {
                                Text(loan.name, fontWeight = FontWeight.SemiBold)
                                if (loan.lender.isNotEmpty()) Text(loan.lender, fontSize = HamyonType.Label, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(percentText(summary.progress.toDouble()), fontWeight = FontWeight.Bold)
                        }
                        ProgressBar(summary.progress, tagColor(loan.color), Modifier.padding(vertical = 8.dp))
                        Row {
                            Text(stringResource(R.string.loan_remaining), Modifier.weight(1f), fontSize = HamyonType.Label, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(fmt.money(summary.remaining, currency), fontWeight = FontWeight.SemiBold)
                        }
                        summary.nextInstallment?.let { next ->
                            Row {
                                Text(stringResource(R.string.loan_next_payment) + " · " + shortDate(next.date), Modifier.weight(1f), fontSize = HamyonType.Label, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(fmt.money(next.payment, currency), fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                    }
                }
            }
        }
    }
}

@Composable
fun LoanDetailScreen(id: String, onBack: () -> Unit) {
    val container = LocalContainer.current
    val nav = LocalNavigator.current
    val book by bookState()
    val c = HamyonTheme.colors
    val fmt = LocalMoneyFormat.current
    val loan = book.allLoans.firstOrNull { it.id.toString() == id }
    var confirmDelete by remember { mutableStateOf(false) }
    if (loan == null) { SubScreen(stringResource(R.string.plans_loans), onBack) {}; return }
    val summary = remember(book, loan) { book.summary(loan) }
    val currency = book.currencyOf(loan.accountID)
    SubScreen(loan.name, onBack, actions = { ActionButton(onClick = { nav.openRoute("loanForm?id=$id") }) { Icon(Glyphs.Pencil, contentDescription = stringResource(R.string.edit)) } }) { padding ->
        LazyColumn(Modifier.fillMaxSize(), contentPadding = listPadding(padding), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                com.azizov.hamyon.ui.components.HeroCard(stringResource(R.string.loan_remaining), summary.remaining, currency) {
                    Box(Modifier.padding(top = 10.dp).fillMaxWidth().height(7.dp).clip(androidx.compose.foundation.shape.CircleShape).background(androidx.compose.ui.graphics.Color.White.copy(alpha = 0.25f))) {
                        Box(Modifier.fillMaxWidth(summary.progress.coerceIn(0.0, 1.0).toFloat()).height(7.dp).background(androidx.compose.ui.graphics.Color.White))
                    }
                }
                Card(Modifier.fillMaxWidth().padding(top = 12.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        AmountLine(stringResource(R.string.loan_paid_principal), summary.paidPrincipal, currency, c.income)
                        AmountLine(stringResource(R.string.loan_paid_interest), summary.paidInterest, currency)
                        AmountLine(stringResource(R.string.loan_interest_left), summary.interestLeft, currency, c.loan)
                        AmountLine(stringResource(R.string.loan_overpayment), summary.overpayment, currency, c.expense)
                        Row { Text(stringResource(R.string.loan_payments_left), Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant); Text(summary.paymentsLeft.toString(), fontWeight = FontWeight.SemiBold) }
                    }
                }
            }
            summary.nextInstallment?.let { next ->
                item {
                    Card(Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.loan_next_payment) + " · " + dayTitle(androidx.compose.ui.platform.LocalContext.current, next.date), fontWeight = FontWeight.SemiBold)
                        MoneyText(next.payment, currency, fontSize = HamyonType.Title.value, weight = FontWeight.Bold, modifier = Modifier.padding(vertical = 6.dp))
                        Button(onClick = { container.store.payNextInstallment(loan.id); container.inbox.dismiss(NoticeTarget.Loan(loan.id)) }, Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = c.button, contentColor = androidx.compose.ui.graphics.Color.White)) { Icon(Glyphs.Check, contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.loan_payment_record)) }
                        TextButton(onClick = { nav.openRoute("loanExtra/$id") }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.loan_extra)) }
                    }
                }
            }
            item {
                Card(Modifier.fillMaxWidth(), padding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)) {
                    Text(stringResource(R.string.loan_schedule), fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(vertical = 6.dp))
                    summary.schedule.forEach { i ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(shortDate(i.date), color = if (i.isPaid) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface)
                                Text(stringResource(R.string.loan_installment_row, "#${i.index + 1}", fmt.money(i.principal, currency), fmt.money(i.interest, currency)), fontSize = HamyonType.Caption, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(fmt.money(i.payment, currency), fontWeight = FontWeight.SemiBold, color = if (i.isPaid) c.income else MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
            item { Card(Modifier.fillMaxWidth()) { TextButton(onClick = { confirmDelete = true }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.loan_delete), color = c.expense) } } }
        }
    }
    if (confirmDelete) ConfirmDialog(stringResource(R.string.loan_delete_title, loan.name), stringResource(R.string.loan_delete_message), stringResource(R.string.delete), { container.store.deleteLoan(loan.id); onBack() }, { confirmDelete = false }, showMessage = false)
}

@Composable
fun LoanForm(id: String, onBack: () -> Unit) {
    val container = LocalContainer.current
    val book by bookState()
    val existing = remember(id) { uuid(id)?.let { u -> container.store.current.loan(u) } }
    // Новое создаётся по шагам, исправление — одной формой.
    if (existing == null) {
        LoanWizard(onBack)
        return
    }
    var draft by remember {
        mutableStateOf(existing ?: Loan(name = "", principal = 0, annualRate = BigDecimal.ZERO, termMonths = 12, start = Instant.now(), firstPayment = Instant.now(), accountID = book.sortedAccounts().firstOrNull()?.id ?: java.util.UUID.randomUUID(), color = book.allLoans.size))
    }
    var principalText by remember { mutableStateOf(Money.editable(draft.principal)) }
    var rateText by remember { mutableStateOf(java.text.DecimalFormat("0.##", java.text.DecimalFormatSymbols(java.util.Locale("ru"))).format(draft.annualRate)) }
    var termText by remember { mutableStateOf(draft.termMonths.toString()) }
    var customText by remember { mutableStateOf(draft.customPayment?.let { Money.editable(it) } ?: "") }
    var credit by remember { mutableStateOf(false) }
    var problem by remember { mutableStateOf<Int?>(null) }
    val fmt = LocalMoneyFormat.current
    val turnOnReminders = rememberTurnOnReminders()
    val principal = Money.parse(principalText) ?: 0L
    val rate = rateText.replace(',', '.').toBigDecimalOrNull() ?: BigDecimal.ZERO
    val term = termText.toIntOrNull() ?: 0
    val calculated = remember(principal, rate, term, draft.scheme, draft.firstPayment) { LoanMath.calculatedPayment(principal, rate, term, draft.scheme, draft.firstPayment) }
    fun save() {
        val name = draft.name.trim()
        if (name.isEmpty()) { problem = R.string.err_name; return }
        if (principal <= 0) { problem = R.string.err_loan_principal; return }
        if (term <= 0) { problem = R.string.err_loan_term; return }
        if (rateText.isNotBlank() && rateText.replace(',', '.').toBigDecimalOrNull() == null) { problem = R.string.err_loan_rate; return }
        val custom = if (draft.scheme == LoanScheme.Annuity) Money.parse(customText)?.takeIf { it > 0 } else null
        var result = draft.copy(name = name, principal = principal, annualRate = rate, termMonths = term, customPayment = custom)
        // Платежи, записанные сами, пока форма была открыта, остаются записанными.
        container.store.current.loan(existing.id)?.let { current ->
            if (result.handled == existing.handled) result = result.copy(handled = current.handled)
            result = result.copy(extras = current.extras)
        }
        // Срок короче уже внесённых платежей ничего не оставил бы платить.
        container.store.save(result.copy(handled = minOf(result.handled, term)), creditToAccount = false)
        onBack()
    }
    FormScreen(stringResource(if (existing == null) R.string.loan_new else R.string.loan_edit), onBack, dirty = changed(draft, principalText, rateText, termText, customText, credit), onSave = ::save) {
        FormSection {
            TextFieldRow(draft.name, { draft = draft.copy(name = it) }, stringResource(R.string.account_name), autoFocus = existing == null, placeholder = stringResource(R.string.loan_name_hint))
            TextFieldRow(draft.lender, { draft = draft.copy(lender = it) }, stringResource(R.string.loan_lender))
            OutlinedAmountField(principalText, { principalText = Money.sanitize(it) }, HamyonTheme.colors.expense, stringResource(R.string.loan_principal), Modifier.padding(vertical = 6.dp))
            OutlinedAmountField(rateText, { rateText = Money.sanitize(it) }, MaterialTheme.colorScheme.onSurface, stringResource(R.string.loan_rate), Modifier.padding(vertical = 6.dp))
            TextFieldRow(termText, { termText = it.filter(Char::isDigit).take(3) }, stringResource(R.string.loan_term), numeric = true)
            DropdownRow(
                stringResource(R.string.loan_scheme),
                stringResource(if (draft.scheme == LoanScheme.Annuity) R.string.loan_annuity else R.string.loan_differentiated),
                listOf(LoanScheme.Annuity to stringResource(R.string.loan_annuity), LoanScheme.Differentiated to stringResource(R.string.loan_differentiated)),
                { draft = draft.copy(scheme = it) },
            )
            Text(stringResource(if (draft.scheme == LoanScheme.Annuity) R.string.loan_annuity_hint else R.string.loan_differentiated_hint), fontSize = HamyonType.Label, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        FormSection {
            DateRow(stringResource(R.string.loan_received), draft.start) { draft = draft.copy(start = it) }
            DateRow(stringResource(R.string.loan_first_payment), draft.firstPayment) { draft = draft.copy(firstPayment = it) }
            DropdownRow(stringResource(R.string.loan_account), book.account(draft.accountID)?.name ?: "", book.sortedAccounts().map { it.id to it.name }, { draft = draft.copy(accountID = it) })
            if (existing == null) ToggleRow(stringResource(R.string.loan_credit_to_account), credit, { credit = it })
        }
        calculated?.let { FooterText(stringResource(R.string.loan_calculated, fmt.money(it, book.currencyOf(draft.accountID)))) }
        if (draft.scheme == LoanScheme.Annuity) FormSection {
            OutlinedAmountField(customText, { customText = Money.sanitize(it) }, MaterialTheme.colorScheme.onSurface, stringResource(R.string.loan_own_payment), Modifier.padding(vertical = 6.dp))
        }
        FormSection {
            PaidPaymentsRow(draft.handled, term) { draft = draft.copy(handled = it) }
            ToggleRow(stringResource(R.string.loan_remind), draft.remind, { draft = draft.copy(remind = it); if (it) turnOnReminders { s -> s.copy(remindLoans = true) } })
            ToggleRow(stringResource(R.string.loan_auto_pay), draft.autoPay, { draft = draft.copy(autoPay = it) })
        }
        FormSection { TextFieldRow(draft.note, { draft = draft.copy(note = it) }, stringResource(R.string.note_hint), singleLine = false) }
        FormSection(title = stringResource(R.string.account_color)) { ColorChoice(draft.color) { draft = draft.copy(color = it) } }
    }
    problem?.let { MessageDialog(stringResource(it), { problem = null }, title = stringResource(R.string.check_loan)) }
}

@Composable
fun LoanExtraScreen(id: String, onBack: () -> Unit) {
    val container = LocalContainer.current
    val loan = container.store.current.loan(java.util.UUID.fromString(id))
    var amountText by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(Instant.now()) }
    if (loan == null) { onBack(); return }
    FormScreen(stringResource(R.string.loan_extra), onBack, dirty = changed(amountText, date), onSave = {
        val amount = Money.parse(amountText)?.takeIf { it > 0 } ?: return@FormScreen
        container.store.addExtraPayment(loan.id, amount, date)
        onBack()
    }) {
        FormSection {
            OutlinedAmountField(amountText, { amountText = Money.sanitize(it) }, HamyonTheme.colors.expense, stringResource(R.string.goal_amount), Modifier.padding(vertical = 6.dp), autoActivate = true)
            com.azizov.hamyon.ui.components.DateTimeRows(date, { date = it })
        }
        FooterText(stringResource(R.string.loan_extra_hint))
    }
}
