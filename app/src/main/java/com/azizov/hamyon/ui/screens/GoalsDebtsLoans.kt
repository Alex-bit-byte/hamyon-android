package com.azizov.hamyon.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Exposure
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
import com.azizov.hamyon.logic.Book
import com.azizov.hamyon.logic.LoanInstallment
import com.azizov.hamyon.logic.LoanSummary
import com.azizov.hamyon.logic.repaymentType
import com.azizov.hamyon.logic.startOfDay
import com.azizov.hamyon.ui.LocalContainer
import com.azizov.hamyon.ui.LocalNavigator
import com.azizov.hamyon.ui.bookState
import com.azizov.hamyon.ui.components.ActionButton
import com.azizov.hamyon.ui.components.AppDialogSheet
import com.azizov.hamyon.ui.components.Card
import com.azizov.hamyon.ui.components.ColorChoice
import com.azizov.hamyon.ui.components.DateRow
import com.azizov.hamyon.ui.components.DialogChoice
import com.azizov.hamyon.ui.components.DropdownRow
import com.azizov.hamyon.ui.components.EmptyHint
import com.azizov.hamyon.ui.components.FooterText
import com.azizov.hamyon.ui.components.FormScreen
import com.azizov.hamyon.ui.components.FormSection
import com.azizov.hamyon.ui.components.GoalSummary
import com.azizov.hamyon.ui.components.HeroAmount
import com.azizov.hamyon.ui.components.IconBadge
import com.azizov.hamyon.ui.components.IconChoice
import com.azizov.hamyon.ui.components.MessageDialog
import com.azizov.hamyon.ui.components.MoneyText
import com.azizov.hamyon.ui.components.ProgressBar
import com.azizov.hamyon.ui.components.RecordRow
import com.azizov.hamyon.ui.components.SegmentedChoice
import com.azizov.hamyon.ui.components.SubScreen
import com.azizov.hamyon.ui.components.SwipeAction
import com.azizov.hamyon.ui.components.SwipeActionRow
import com.azizov.hamyon.ui.components.TextFieldRow
import com.azizov.hamyon.ui.components.ToggleRow
import com.azizov.hamyon.ui.components.changed
import com.azizov.hamyon.ui.components.recordTint
import com.azizov.hamyon.system.rememberTurnOnReminders
import com.azizov.hamyon.ui.format.CurrencyCatalog
import com.azizov.hamyon.ui.format.Glyphs
import com.azizov.hamyon.ui.format.LocalMoneyFormat
import com.azizov.hamyon.ui.format.dayTitle
import com.azizov.hamyon.ui.format.shortDate
import com.azizov.hamyon.ui.theme.HamyonTheme
import com.azizov.hamyon.ui.theme.HamyonType
import com.azizov.hamyon.ui.theme.tagColor
import java.math.BigDecimal
import java.time.Instant
import kotlin.math.roundToInt

// MARK: Цели

@Composable
fun GoalsScreen(onBack: () -> Unit) {
    val container = LocalContainer.current
    val nav = LocalNavigator.current
    val book by bookState()
    val c = HamyonTheme.colors
    var deleting by remember { mutableStateOf<Goal?>(null) }
    val add = { if (container.entitlements.canAdd(PlusFeature.Goals, book)) nav.openRoute("goalForm?id=") else nav.paywall("Goals") }
    PlanList(stringResource(R.string.plans_goals), onBack, add, stringResource(R.string.goal_new)) {
        if (book.goals.isEmpty()) item {
            Card(Modifier.fillMaxWidth()) {
                EmptyHint(stringResource(R.string.goal_empty_title), stringResource(R.string.goal_empty_message), "flag", actionTitle = stringResource(R.string.goal_new), action = add)
            }
        }
        GoalState.entries.forEach { state ->
            val goals = book.goals.filter { it.state == state }
            if (goals.isEmpty()) return@forEach
            item { PlanHeader(goalStateTitle(state)) }
            item {
                PlanCard(76.dp) {
                    goals.forEach { goal -> key(goal.id) { GoalRow(goal, book.baseCurrency, onDelete = { deleting = goal }) } }
                }
            }
        }
    }
    deleting?.let { goal ->
        DeleteDialog(stringResource(R.string.goal_delete_title, goal.name), stringResource(R.string.goal_delete_message), { container.store.deleteGoal(goal.id) }, { deleting = null })
    }
}

/** Цель в списке: сводка, широкая кнопка под ней, свайпы и меню по долгому нажатию. */
@Composable
private fun GoalRow(goal: Goal, currency: String, onDelete: () -> Unit) {
    val container = LocalContainer.current
    val nav = LocalNavigator.current
    val book by bookState()
    val c = HamyonTheme.colors
    val reached = goal.state == GoalState.Reached
    val money = { nav.openRoute("goalMoney/${goal.id}?withdraw=${goal.isFull}") }
    val deposit = SwipeAction(stringResource(R.string.goal_deposit), Glyphs.Plus, c.savingsButton) { nav.openRoute("goalMoney/${goal.id}?withdraw=false") }
    val menu = if (reached) listOf(
        MenuEntry(stringResource(R.string.goal_repeat), Glyphs.Repeat) {
            if (container.entitlements.canAdd(PlusFeature.Goals, book)) container.store.repeatGoal(goal.id) else nav.paywall("Goals")
        },
        MenuEntry(stringResource(R.string.delete), Glyphs.Trash, destructive = true, action = onDelete),
    ) else listOfNotNull(
        MenuEntry(stringResource(if (goal.isFull) R.string.goal_withdraw else R.string.goal_put_or_take), Icons.Rounded.Exposure, action = money),
        if (goal.state == GoalState.Active) MenuEntry(stringResource(R.string.goal_pause), Glyphs.Pause) { container.store.save(goal.copy(state = GoalState.Paused)) }
        else MenuEntry(stringResource(R.string.goal_resume), Glyphs.Play) { container.store.save(goal.copy(state = GoalState.Active)) },
    )
    SwipeActionRow(leading = if (reached || goal.isFull) emptyList() else listOf(deposit), trailing = listOf(deleteSwipe(onDelete))) {
        WithMenu(menu, onClick = { nav.openRoute("goalForm?id=${goal.id}") }) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GoalSummary(goal, currency)
                // Под целью и на виду: свайп и долгое нажатие легко пропустить. У достигнутой кнопки нет.
                when {
                    reached -> Unit
                    // Добавлять нечего: деньги можно забрать.
                    goal.isFull -> PlanTintButton(stringResource(R.string.goal_withdraw), null, c.income, stringResource(R.string.goal_withdraw_from, goal.name), onClick = money)
                    else -> PlanTintButton(stringResource(R.string.goal_deposit), Glyphs.Plus, c.savingsButton, stringResource(R.string.goal_deposit_into, goal.name)) {
                        nav.openRoute("goalMoney/${goal.id}?withdraw=false")
                    }
                }
            }
        }
    }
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
    var draft by remember { mutableStateOf(existing) }
    var targetText by remember { mutableStateOf(Money.editable(draft.target)) }
    var savedText by remember { mutableStateOf(Money.editable(draft.saved)) }
    var hasDate by remember { mutableStateOf(draft.desiredDate != null) }
    var problem by remember { mutableStateOf<Int?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    fun save() {
        val name = draft.name.trim()
        if (name.isEmpty()) { problem = R.string.err_name; return }
        val target = Money.parse(targetText)?.takeIf { it > 0 } ?: run { problem = R.string.err_goal_target; return }
        val saved = if (savedText.isBlank()) 0L else Money.parse(savedText) ?: run { problem = R.string.err_goal_saved; return }
        container.store.save(draft.copy(name = name, target = target, saved = saved, desiredDate = if (hasDate) draft.desiredDate ?: Instant.now() else null))
        onBack()
    }
    FormScreen(stringResource(R.string.goal_edit), onBack, isNew = false, dirty = changed(draft, targetText, savedText, hasDate), onSave = ::save) {
        FormSection {
            TextFieldRow(draft.name, { draft = draft.copy(name = it) }, stringResource(R.string.account_name), autoFocus = draft.name.isEmpty(), placeholder = stringResource(R.string.goal_name_hint))
            OutlinedAmountField(targetText, { targetText = Money.sanitize(it) }, HamyonTheme.colors.savingsButton, stringResource(R.string.goal_target), Modifier.padding(vertical = 6.dp))
            PlanValueField(stringResource(R.string.goal_already_saved), savedText, { savedText = Money.sanitize(it) })
            ToggleRow(stringResource(R.string.goal_desired_date), hasDate, { hasDate = it })
            if (hasDate) DateRow(stringResource(R.string.goal_by_date), draft.desiredDate ?: Instant.now()) { draft = draft.copy(desiredDate = it) }
            // «Достигнута» получается снятием всей накопленной цели, здесь её не выбирают.
            if (draft.state != GoalState.Reached) {
                DropdownRow(stringResource(R.string.goal_state), goalStateTitle(draft.state), listOf(GoalState.Active, GoalState.Paused).map { it to goalStateTitle(it) }, { draft = draft.copy(state = it) })
            }
        }
        FormSection(title = stringResource(R.string.category_icon)) { IconChoice(draft.icon, tagColor(draft.color)) { draft = draft.copy(icon = it) } }
        FormSection(title = stringResource(R.string.account_color)) { ColorChoice(draft.color) { draft = draft.copy(color = it) } }
        FormSection { TextFieldRow(draft.note, { draft = draft.copy(note = it) }, stringResource(R.string.goal_note), singleLine = false) }
        FormSection { PlanActionRow(stringResource(R.string.goal_delete), Glyphs.Trash, tint = HamyonTheme.colors.expense) { confirmDelete = true } }
    }
    problem?.let { MessageDialog(stringResource(it), { problem = null }, title = stringResource(R.string.check_goal)) }
    if (confirmDelete) DeleteDialog(stringResource(R.string.goal_delete_title, existing.name), null, { container.store.deleteGoal(existing.id); onBack() }, { confirmDelete = false })
}

/** Внести деньги в цель или снять; со счётом деньги реально двигаются. У накопленной цели только снятие. */
@Composable
fun GoalMoneyScreen(id: String, withdrawStart: Boolean, onBack: () -> Unit) {
    val container = LocalContainer.current
    val book by bookState()
    val goal = book.goals.firstOrNull { it.id.toString() == id }
    // Решается при открытии: окно не должно перестраиваться, пока оно уезжает после снятия.
    val withdrawOnly = remember { goal?.isFull == true }
    var withdrawing by remember { mutableStateOf(withdrawStart || withdrawOnly) }
    var amountText by remember { mutableStateOf("") }
    // Счёт, откуда деньги идут или куда вернутся; без счёта это только отметка суммы.
    var accountId by remember { mutableStateOf(container.store.current.sortedAccounts().firstOrNull()?.id) }
    if (goal == null) {
        androidx.compose.runtime.LaunchedEffect(Unit) { onBack() }
        return
    }
    FormScreen(goal.name, onBack, dirty = changed(amountText), saveLabel = stringResource(R.string.done), onSave = {
        val amount = Money.parse(amountText)?.takeIf { it > 0 }
        if (amount != null) container.store.addToGoal(goal.id, if (withdrawing) -amount else amount, accountId)
        onBack()
    }) {
        FormSection {
            if (!withdrawOnly) {
                SegmentedChoice(
                    listOf(false to stringResource(R.string.goal_deposit), true to stringResource(R.string.goal_withdraw)), withdrawing,
                    { withdrawing = it }, Modifier.padding(vertical = 10.dp),
                )
            }
            OutlinedAmountField(
                amountText, { amountText = Money.sanitize(it) }, if (withdrawing) HamyonTheme.colors.expense else HamyonTheme.colors.savingsButton,
                stringResource(if (withdrawOnly) R.string.goal_how_much_take else R.string.amount), Modifier.padding(vertical = 6.dp), autoActivate = true,
            )
            DropdownRow(
                stringResource(if (withdrawing) R.string.goal_to_account else R.string.goal_from_account),
                book.account(accountId)?.name ?: stringResource(R.string.goal_dont_move),
                listOf<Pair<Id?, String>>(null to stringResource(R.string.goal_dont_move)) + book.sortedAccounts().map { it.id to it.name },
                { accountId = it },
            )
        }
        val where = stringResource(
            if (accountId == null) R.string.goal_hint_no_account else if (withdrawing) R.string.goal_hint_income else R.string.goal_hint_expense,
        )
        FooterText(if (withdrawOnly) stringResource(R.string.goal_hint_full) + " " + where else where)
        if (withdrawOnly) {
            FormSection { PlanActionRow(stringResource(R.string.goal_complete), Icons.Rounded.CheckCircle) { container.store.completeGoal(goal.id, accountId); onBack() } }
            FooterText(stringResource(R.string.goal_complete_hint))
        }
        FormSection { GoalSummary(goal, book.baseCurrency, Modifier.padding(vertical = 12.dp)) }
    }
}

// MARK: Долги

@Composable
fun debtDirectionTitle(d: DebtDirection) = stringResource(if (d == DebtDirection.Lent) R.string.debt_lent else R.string.debt_borrowed)

@Composable
private fun debtVerb(d: DebtDirection) = stringResource(if (d == DebtDirection.Lent) R.string.debt_verb_lent else R.string.debt_verb_borrowed)

@Composable
fun DebtsScreen(onBack: () -> Unit) {
    val container = LocalContainer.current
    val nav = LocalNavigator.current
    val book by bookState()
    val fmt = LocalMoneyFormat.current
    val add = { if (container.entitlements.canAdd(PlusFeature.Debts, book)) nav.openRoute("debtForm?id=") else nav.paywall("Debts") }
    val closed = book.debts.filter { it.state != DebtState.Active }
    var deleting by remember { mutableStateOf<Debt?>(null) }
    deleting?.let { debt ->
        DeleteDialog(stringResource(R.string.debt_delete_title, debt.person), stringResource(R.string.debt_delete_message), { container.store.deleteDebt(debt.id) }, { deleting = null })
    }
    PlanList(stringResource(R.string.plans_debts), onBack, add, stringResource(R.string.debt_new)) {
        if (book.debts.isEmpty()) item {
            Card(Modifier.fillMaxWidth()) {
                EmptyHint(stringResource(R.string.debt_empty_title), stringResource(R.string.debt_empty_message), "person.2.fill", actionTitle = stringResource(R.string.debt_new), action = add)
            }
        }
        DebtDirection.entries.forEach { direction ->
            val list = book.debts.filter { it.direction == direction && it.state == DebtState.Active }
            if (list.isEmpty()) return@forEach
            item {
                val total = list.sumOf { book.toBase(book.remaining(it), book.currencyOf(it.accountID)) }
                PlanHeader(debtDirectionTitle(direction), fmt.money(total, book.baseCurrency))
            }
            item { DebtsCard(list, book, { deleting = it }) { nav.openRoute("debt/${it.id}") } }
        }
        if (closed.isNotEmpty()) {
            item { PlanHeader(stringResource(R.string.debt_closed_section)) }
            item { DebtsCard(closed, book, { deleting = it }) { nav.openRoute("debt/${it.id}") } }
        }
    }
}

/** Долги одной карточкой; каждую строку можно смахнуть влево. */
@Composable
private fun DebtsCard(debts: List<Debt>, book: Book, onDelete: (Debt) -> Unit, onOpen: (Debt) -> Unit) {
    PlanCard(68.dp) {
        debts.forEach { debt ->
            key(debt.id) { SwipeActionRow(trailing = listOf(deleteSwipe { onDelete(debt) })) { DebtRow(debt, book) { onOpen(debt) } } }
        }
    }
}

@Composable
private fun DebtRow(debt: Debt, book: Book, onClick: () -> Unit) {
    val c = HamyonTheme.colors
    val fmt = LocalMoneyFormat.current
    val currency = book.currencyOf(debt.accountID)
    val lent = debt.direction == DebtDirection.Lent
    val overdue = debt.state == DebtState.Active && debt.dueDate?.let { it < Instant.now().startOfDay } == true
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        IconBadge(if (lent) "arrow.up.forward" else "arrow.down.backward", if (lent) c.loan else c.balance, 40.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(debt.person, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val line = when (debt.state) {
                DebtState.Active -> debt.dueDate?.let { stringResource(R.string.debt_return_until, shortDate(it)) } ?: debtVerb(debt.direction)
                DebtState.Closed -> stringResource(R.string.debt_closed)
                DebtState.Forgiven -> stringResource(R.string.debt_forgiven)
            }
            Text(line, fontSize = HamyonType.Label, color = if (overdue) c.expense else c.note)
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
            MoneyText(book.remaining(debt), currency)
            Text(stringResource(R.string.debt_of, fmt.money(debt.amount, currency)), fontSize = HamyonType.Label, color = c.note)
        }
        Icon(Glyphs.Right, contentDescription = null, tint = c.mute, modifier = Modifier.size(20.dp))
    }
}

private enum class DebtAction { Close, Forgive, Delete }

@Composable
fun DebtDetailScreen(id: String, onBack: () -> Unit) {
    val container = LocalContainer.current
    val nav = LocalNavigator.current
    val book by bookState()
    val c = HamyonTheme.colors
    val debt = book.debts.firstOrNull { it.id.toString() == id }
    var confirm by remember { mutableStateOf<DebtAction?>(null) }
    if (debt == null) {
        SubScreen(stringResource(R.string.plans_debts), onBack) { Column(Modifier.padding(it)) { EmptyHint(stringResource(R.string.debt_deleted), "", "trash") } }
        return
    }
    val currency = book.currencyOf(debt.accountID)
    val lent = debt.direction == DebtDirection.Lent
    PlanList(
        debt.person, onBack, spacing = 12,
        actions = { ActionButton(onClick = { nav.openRoute("debtForm?id=$id") }) { Icon(Glyphs.Pencil, contentDescription = stringResource(R.string.edit)) } },
    ) {
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(if (lent) R.string.debt_owes_you else R.string.debt_you_owe, debt.person), fontWeight = FontWeight.SemiBold, color = c.note)
                    HeroAmount(stringResource(R.string.plans_left), book.remaining(debt), currency)
                    ProgressBar(if (debt.amount > 0) book.repaid(debt).toDouble() / debt.amount else 0.0, c.income, warnAt = 2.0)
                    PlanAmountLine(stringResource(R.string.debt_amount), debt.amount)
                    PlanAmountLine(stringResource(R.string.debt_repaid), book.repaid(debt), c.income)
                    debt.dueDate?.let { PlanValueLine(stringResource(R.string.debt_term), shortDate(it)) }
                    if (debt.note.isNotEmpty()) Text(debt.note, color = c.note)
                }
            }
        }
        item {
            PlanCard {
                if (debt.state == DebtState.Active) {
                    PlanActionRow(stringResource(if (lent) R.string.debt_get_part else R.string.debt_return_part), Icons.AutoMirrored.Rounded.Undo, ringed = true) { nav.openRoute("repayment/$id") }
                    if (lent) PlanActionRow(stringResource(R.string.debt_forgive), Icons.Rounded.FavoriteBorder) { confirm = DebtAction.Forgive }
                    PlanActionRow(stringResource(R.string.debt_close), Icons.Outlined.Verified) { confirm = DebtAction.Close }
                } else {
                    PlanActionRow(stringResource(R.string.debt_reopen), Icons.Rounded.RestartAlt) { container.store.setDebtState(DebtState.Active, debt.id) }
                }
            }
        }
        item { PlanHeader(stringResource(R.string.debt_repayments)) }
        item {
            PlanCard {
                val repayments = book.repayments(debt)
                if (repayments.isEmpty()) Text(stringResource(R.string.debt_no_repayments), Modifier.padding(16.dp), color = c.note)
                repayments.forEach { r -> RecordRow(r, book, Modifier.clickable { nav.openRecord(r.id.toString(), null, null) }.padding(horizontal = 16.dp)) }
            }
        }
        item { PlanCard { PlanActionRow(stringResource(R.string.debt_delete), Icons.Outlined.Delete, tint = c.expense) { confirm = DebtAction.Delete } } }
    }
    when (confirm) {
        DebtAction.Close -> AppDialogSheet(
            stringResource(R.string.debt_close_title), stringResource(R.string.debt_close_message),
            listOf(DialogChoice(stringResource(R.string.debt_close_button), Icons.Rounded.Verified, destructive = false) { container.store.setDebtState(DebtState.Closed, debt.id) }),
        ) { confirm = null }
        DebtAction.Forgive -> AppDialogSheet(
            stringResource(R.string.debt_forgive_title), stringResource(R.string.debt_forgive_message),
            listOf(DialogChoice(stringResource(R.string.debt_forgive_button), Icons.Rounded.FavoriteBorder, destructive = false) { container.store.setDebtState(DebtState.Forgiven, debt.id) }),
        ) { confirm = null }
        DebtAction.Delete -> DeleteDialog(
            stringResource(R.string.debt_delete_question), stringResource(R.string.debt_delete_full_message),
            { onBack(); container.store.deleteDebt(debt.id) }, { confirm = null },
        )
        null -> Unit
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
    var draft by remember { mutableStateOf(existing) }
    var amountText by remember { mutableStateOf(Money.editable(draft.amount)) }
    var hasDue by remember { mutableStateOf(draft.dueDate != null) }
    var problem by remember { mutableStateOf<Int?>(null) }
    fun save() {
        val person = draft.person.trim()
        if (person.isEmpty()) { problem = R.string.err_debt_person; return }
        val amount = Money.parse(amountText)?.takeIf { it > 0 } ?: run { problem = R.string.err_amount; return }
        if (book.account(draft.accountID) == null) { problem = R.string.err_account; return }
        container.store.save(draft.copy(person = person, amount = amount, dueDate = if (hasDue) draft.dueDate ?: Instant.now() else null))
        onBack()
    }
    val lent = draft.direction == DebtDirection.Lent
    FormScreen(stringResource(R.string.debt_edit), onBack, isNew = false, dirty = changed(draft, amountText, hasDue), onSave = ::save) {
        FormSection {
            // Направление у заведённого долга не меняется.
            SegmentedChoice(
                DebtDirection.entries.map { it to debtVerb(it) }, draft.direction, {}, Modifier.padding(vertical = 10.dp).alpha(0.5f), enabled = { it == draft.direction },
            )
            TextFieldRow(draft.person, { draft = draft.copy(person = it) }, stringResource(if (lent) R.string.debt_to_whom else R.string.debt_from_whom), autoFocus = draft.person.isEmpty())
            OutlinedAmountField(amountText, { amountText = Money.sanitize(it) }, if (lent) HamyonTheme.colors.loan else HamyonTheme.colors.balance, stringResource(R.string.amount), Modifier.padding(vertical = 6.dp))
            DropdownRow(
                stringResource(if (lent) R.string.debt_from_account else R.string.debt_to_account),
                book.account(draft.accountID)?.name ?: stringResource(R.string.choose), book.sortedAccounts().map { it.id to it.name }, { draft = draft.copy(accountID = it) },
            )
            DateRow(stringResource(R.string.debt_date), draft.date) { draft = draft.copy(date = it) }
            ToggleRow(stringResource(R.string.debt_due), hasDue, { hasDue = it })
            if (hasDue) DateRow(stringResource(R.string.debt_return_by), draft.dueDate ?: Instant.now()) { draft = draft.copy(dueDate = it) }
            TextFieldRow(draft.note, { draft = draft.copy(note = it) }, stringResource(R.string.debt_for_what), singleLine = false)
        }
        FooterText(stringResource(if (lent) R.string.debt_footer_lent else R.string.debt_footer_borrowed))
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
    if (debt == null) {
        androidx.compose.runtime.LaunchedEffect(Unit) { onBack() }
        return
    }
    val lent = debt.direction == DebtDirection.Lent
    FormScreen(stringResource(if (lent) R.string.debt_repay_title_lent else R.string.debt_repay_title_borrowed), onBack, dirty = changed(amountText), onSave = {
        val amount = Money.parse(amountText)?.takeIf { it > 0 } ?: return@FormScreen
        val account = accountId ?: return@FormScreen
        container.store.addRepayment(debt.id, amount, account, date)
        container.inbox.dismiss(NoticeTarget.Debt(debt.id))
        onBack()
    }) {
        FormSection {
            OutlinedAmountField(
                amountText, { amountText = Money.sanitize(it) }, recordTint(repaymentType(debt.direction)),
                stringResource(if (lent) R.string.debt_how_much_got else R.string.debt_how_much_returned), Modifier.padding(vertical = 6.dp), autoActivate = true,
            )
            DropdownRow(
                stringResource(if (lent) R.string.debt_repay_to else R.string.debt_repay_from),
                book.account(accountId)?.name ?: "", book.sortedAccounts().map { it.id to it.name },
                { next ->
                    // Сумма набрана в валюте счёта: для другого счёта она пересчитывается.
                    Money.parse(amountText)?.let { amountText = Money.editable(book.convert(it, book.currencyOf(accountId), book.currencyOf(next))) }
                    accountId = next
                },
            )
            com.azizov.hamyon.ui.components.DateTimeRows(date, { date = it })
        }
        val left = LocalMoneyFormat.current.money(book.remaining(debt), book.currencyOf(debt.accountID))
        FooterText(stringResource(if (lent) R.string.debt_left_to_get else R.string.debt_left_to_return, left) + " " + stringResource(R.string.debt_parts_hint))
        FormSection {
            PlanActionRow(stringResource(if (lent) R.string.debt_take_all_lent else R.string.debt_take_all_borrowed), Icons.Rounded.DoneAll) {
                amountText = Money.editable(book.convert(book.remaining(debt), book.currencyOf(debt.accountID), book.currencyOf(accountId)))
            }
        }
    }
}

// MARK: Кредиты

private fun rateText(rate: BigDecimal): String =
    java.text.DecimalFormat("0.##", java.text.DecimalFormatSymbols(com.azizov.hamyon.system.AppLocale.locale)).format(rate)

/** Ставка из поля: пусто — 0, не число или вне 0…1000 — null. */
private fun parseRate(text: String): BigDecimal? {
    if (text.isBlank()) return BigDecimal.ZERO
    val value = text.replace(',', '.').trim().toBigDecimalOrNull() ?: return null
    return value.takeIf { it >= BigDecimal.ZERO && it <= BigDecimal(1000) }
}

@Composable
private fun termTitle(months: Int): String {
    val years = months / 12
    val rest = months % 12
    return when {
        years == 0 -> stringResource(R.string.loan_months_short, rest)
        rest == 0 -> androidx.compose.ui.res.pluralStringResource(R.plurals.loan_years, years, years)
        else -> stringResource(R.string.loan_years_months, years, rest)
    }
}

@Composable
fun LoansScreen(onBack: () -> Unit) {
    val container = LocalContainer.current
    val nav = LocalNavigator.current
    val book by bookState()
    val fmt = LocalMoneyFormat.current
    val add = { if (container.entitlements.canAdd(PlusFeature.Loans, book)) nav.openRoute("loanForm?id=") else nav.paywall("Loans") }
    var deleting by remember { mutableStateOf<Loan?>(null) }
    deleting?.let { loan ->
        DeleteDialog(stringResource(R.string.loan_delete_title, loan.name), stringResource(R.string.loan_delete_list_message), { container.store.deleteLoan(loan.id) }, { deleting = null })
    }
    // График каждого кредита считается один раз: всё ниже читает его.
    val loans = remember(book) { book.allLoans.map { it to book.summary(it) } }
    val (active, closed) = loans.partition { it.second.remaining > 0 }
    PlanList(stringResource(R.string.plans_loans), onBack, add, stringResource(R.string.loan_new)) {
        if (loans.isEmpty()) item {
            Card(Modifier.fillMaxWidth()) {
                EmptyHint(stringResource(R.string.loan_empty_title), stringResource(R.string.loan_empty_message), "percent", actionTitle = stringResource(R.string.loan_add), action = add)
            }
        }
        if (active.isNotEmpty()) {
            item {
                val total = active.sumOf { book.toBase(it.second.remaining, book.currencyOf(it.first.accountID)) }
                PlanHeader(stringResource(R.string.loans_active), fmt.money(total, book.baseCurrency))
            }
            item {
                PlanCard(60.dp) {
                    active.forEach { (loan, summary) ->
                        key(loan.id) {
                            SwipeActionRow(trailing = listOf(deleteSwipe { deleting = loan })) {
                                Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    LoanRow(loan, summary, book) { nav.openRoute("loan/${loan.id}") }
                                    val due = summary.nextInstallment
                                    if (due != null && due.date.startOfDay <= Instant.now().startOfDay) {
                                        PlanButton(stringResource(R.string.loan_payment_record_sum, fmt.money(due.payment, book.currencyOf(loan.accountID))), Glyphs.Check, true, Modifier.fillMaxWidth()) {
                                            container.store.payNextInstallment(loan.id); container.inbox.dismiss(NoticeTarget.Loan(loan.id))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        if (closed.isNotEmpty()) {
            item { PlanHeader(stringResource(R.string.loans_paid_off)) }
            item {
                PlanCard(60.dp) {
                    closed.forEach { (loan, summary) ->
                        key(loan.id) {
                            SwipeActionRow(trailing = listOf(deleteSwipe { deleting = loan })) {
                                Box(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) { LoanRow(loan, summary, book) { nav.openRoute("loan/${loan.id}") } }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LoanRow(loan: Loan, summary: LoanSummary, book: Book, onClick: () -> Unit) {
    val c = HamyonTheme.colors
    val fmt = LocalMoneyFormat.current
    val currency = book.currencyOf(loan.accountID)
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                IconBadge("percent", tagColor(loan.color), 34.dp)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(loan.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val about = listOf(loan.lender, stringResource(R.string.loan_per_year, rateText(loan.annualRate))).filter { it.isNotEmpty() }.joinToString(" · ")
                    Text(about, fontSize = HamyonType.Label, color = c.note, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text("${(summary.progress * 100).roundToInt()}\u00A0%", fontWeight = FontWeight.SemiBold)
            }
            ProgressBar(summary.progress, tagColor(loan.color), warnAt = 2.0)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                val next = summary.nextInstallment
                Text(
                    if (next == null) stringResource(R.string.loan_paid_off_word)
                    else stringResource(R.string.loan_row_payment, fmt.money(next.payment, currency), dayTitle(androidx.compose.ui.platform.LocalContext.current, next.date).lowercase()),
                    Modifier.weight(1f), fontSize = HamyonType.Label, color = c.note,
                )
                Text(stringResource(R.string.left_amount, fmt.money(summary.remaining, currency)), fontSize = HamyonType.Label, fontWeight = FontWeight.SemiBold, color = c.note)
            }
        }
        Icon(Glyphs.Right, contentDescription = null, tint = c.mute, modifier = Modifier.size(20.dp))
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
    if (loan == null) {
        SubScreen(stringResource(R.string.plans_loans), onBack) { Column(Modifier.padding(it)) { EmptyHint(stringResource(R.string.loan_deleted), "", "trash") } }
        return
    }
    val summary = remember(book, loan) { book.summary(loan) }
    val currency = book.currencyOf(loan.accountID)
    val next = summary.nextInstallment
    PlanList(
        loan.name, onBack, spacing = 12,
        actions = { ActionButton(onClick = { nav.openRoute("loanForm?id=$id") }) { Icon(Glyphs.Pencil, contentDescription = stringResource(R.string.edit)) } },
    ) {
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    val terms = stringResource(R.string.loan_per_year_term, rateText(loan.annualRate), termTitle(loan.termMonths))
                    Text(listOf(loan.lender, terms).filter { it.isNotEmpty() }.joinToString(" · "), fontWeight = FontWeight.SemiBold, color = c.note)
                    HeroAmount(stringResource(R.string.loan_remaining), summary.remaining, currency)
                    ProgressBar(summary.progress, tagColor(loan.color), warnAt = 2.0)
                    PlanAmountLine(stringResource(R.string.loan_principal), loan.principal)
                    PlanAmountLine(stringResource(R.string.loan_paid_principal), summary.paidPrincipal, c.income)
                    PlanAmountLine(stringResource(R.string.loan_paid_interest), summary.paidInterest, c.loan)
                    PlanAmountLine(stringResource(R.string.loan_overpayment), summary.overpayment, c.expense)
                    PlanValueLine(
                        stringResource(R.string.loan_payment_type),
                        stringResource(
                            if (loan.scheme == LoanScheme.Annuity && loan.customPayment != null) R.string.loan_annuity_manual
                            else if (loan.scheme == LoanScheme.Annuity) R.string.loan_annuity else R.string.loan_differentiated,
                        ),
                    )
                    PlanValueLine(stringResource(R.string.loan_charging), stringResource(if (loan.autoPay) R.string.loan_charging_auto else R.string.loan_charging_manual))
                    if (loan.note.isNotEmpty()) Text(loan.note, color = c.note)
                }
            }
        }
        if (next != null) {
            item {
                PlanCard {
                    PlanActionRow(stringResource(R.string.loan_payment_record), Icons.Rounded.CheckCircleOutline, fmt.money(next.payment, currency)) {
                        container.store.payNextInstallment(loan.id); container.inbox.dismiss(NoticeTarget.Loan(loan.id))
                    }
                    PlanActionRow(stringResource(R.string.loan_extra), Icons.Outlined.Bolt) { nav.openRoute("loanExtra/$id") }
                }
            }
            item { PlanFooter(stringResource(R.string.loan_next_footer, shortDate(next.date), book.account(loan.accountID)?.name.orEmpty())) }
        }
        item { PlanHeader(stringResource(R.string.loan_schedule)) }
        item {
            PlanCard(50.dp) { summary.schedule.forEach { InstallmentRow(it, it.index == next?.index, currency) } }
        }
        item { PlanCard { PlanActionRow(stringResource(R.string.loan_delete), Icons.Outlined.Delete, tint = c.expense) { confirmDelete = true } } }
    }
    if (confirmDelete) DeleteDialog(
        stringResource(R.string.loan_delete_title, loan.name), stringResource(R.string.loan_delete_message),
        { onBack(); container.store.deleteLoan(loan.id) }, { confirmDelete = false },
    )
}

@Composable
private fun InstallmentRow(row: LoanInstallment, isNext: Boolean, currency: String) {
    val c = HamyonTheme.colors
    val fmt = LocalMoneyFormat.current
    Row(
        Modifier.fillMaxWidth().alpha(if (row.isPaid) 0.6f else 1f).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            if (row.isPaid) Glyphs.CheckedCircle else if (isNext) Icons.Rounded.RadioButtonChecked else Glyphs.Circle,
            contentDescription = null, tint = if (row.isPaid) c.income else if (isNext) c.accent else c.note, modifier = Modifier.size(22.dp),
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(shortDate(row.date), fontWeight = if (isNext) FontWeight.SemiBold else FontWeight.Normal)
            Text(stringResource(R.string.loan_row_principal, fmt.money(row.principal, currency)), fontSize = HamyonType.Label, color = c.note, maxLines = 1)
            Text(stringResource(R.string.loan_row_interest, fmt.money(row.interest, currency)), fontSize = HamyonType.Label, color = c.note, maxLines = 1)
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            MoneyText(row.payment, currency)
            Text(stringResource(R.string.loan_row_balance, fmt.money(row.balanceAfter, currency)), fontSize = HamyonType.Label, color = c.note)
        }
    }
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
    var draft by remember { mutableStateOf(existing) }
    var principalText by remember { mutableStateOf(Money.editable(draft.principal)) }
    var rate by remember { mutableStateOf(rateText(draft.annualRate)) }
    // Свой платёж банка: пока его не набирали, в поле стоит расчётный.
    var paymentText by remember { mutableStateOf(existing.customPayment?.let { Money.editable(it) } ?: "") }
    var paymentEdited by remember { mutableStateOf(existing.customPayment != null) }
    var problem by remember { mutableStateOf<Int?>(null) }
    val fmt = LocalMoneyFormat.current
    val turnOnReminders = rememberTurnOnReminders()
    val currency = book.currencyOf(draft.accountID)
    val principal = Money.parse(principalText)?.takeIf { it > 0 }
    val annual = parseRate(rate)
    val calculated = remember(principal, annual, draft.termMonths, draft.scheme, draft.firstPayment) {
        if (principal == null || annual == null) null else LoanMath.calculatedPayment(principal, annual, draft.termMonths, draft.scheme, draft.firstPayment)
    }
    // Свой платёж считается, только если он отличается от расчётного: тот следует за условиями сам.
    val custom = Money.parse(paymentText)?.takeIf { draft.scheme == LoanScheme.Annuity && paymentEdited && it > 0 && it != calculated }
    fun save() {
        val name = draft.name.trim()
        if (name.isEmpty()) { problem = R.string.err_loan_name; return }
        if (principal == null) { problem = R.string.err_loan_principal; return }
        if (annual == null) { problem = R.string.err_loan_rate; return }
        if (draft.termMonths < 1) { problem = R.string.err_loan_term; return }
        if (book.account(draft.accountID) == null) { problem = R.string.err_account; return }
        // Платёж меньше процентов за первый месяц никогда не погасил бы кредит.
        if (custom != null && BigDecimal(custom) * BigDecimal(1200) <= BigDecimal(principal) * annual) { problem = R.string.err_loan_payment_small; return }
        var result = draft.copy(name = name, lender = draft.lender.trim(), principal = principal, annualRate = annual, customPayment = custom)
        // Платежи, записанные сами, пока форма была открыта, остаются записанными.
        container.store.current.loan(existing.id)?.let { current ->
            if (result.handled == existing.handled) result = result.copy(handled = current.handled)
            result = result.copy(extras = current.extras)
        }
        // Срок короче уже внесённых платежей ничего не оставил бы платить.
        container.store.save(result.copy(handled = minOf(result.handled, result.termMonths)), creditToAccount = false)
        onBack()
    }
    FormScreen(stringResource(R.string.loan_edit), onBack, isNew = false, dirty = changed(draft, principalText, rate, custom), onSave = ::save) {
        FormSection {
            TextFieldRow(draft.name, { draft = draft.copy(name = it) }, stringResource(R.string.account_name), autoFocus = draft.name.isEmpty(), placeholder = stringResource(R.string.loan_name_hint))
            OutlinedAmountField(principalText, { principalText = Money.sanitize(it) }, HamyonTheme.colors.loan, stringResource(R.string.loan_principal), Modifier.padding(vertical = 6.dp))
            PlanValueField(stringResource(R.string.loan_rate), rate, { rate = Money.sanitize(it) })
            TextFieldRow(draft.lender, { draft = draft.copy(lender = it) }, stringResource(R.string.loan_lender))
        }
        FormSection(title = stringResource(R.string.loan_term)) {
            val years = draft.termMonths / 12
            val months = draft.termMonths % 12
            PlanStepper(
                stringResource(R.string.loan_years_field, years),
                { draft = draft.copy(termMonths = maxOf(1, (years - 1).coerceAtLeast(0) * 12 + months)) },
                { draft = draft.copy(termMonths = maxOf(1, (years + 1).coerceAtMost(40) * 12 + months)) },
            )
            PlanStepper(
                stringResource(R.string.loan_months_field, months),
                { draft = draft.copy(termMonths = maxOf(1, years * 12 + (months - 1).coerceAtLeast(0))) },
                { draft = draft.copy(termMonths = maxOf(1, years * 12 + (months + 1).coerceAtMost(11))) },
            )
            DropdownRow(
                stringResource(R.string.loan_scheme),
                stringResource(if (draft.scheme == LoanScheme.Annuity) R.string.loan_annuity else R.string.loan_differentiated),
                listOf(LoanScheme.Annuity to stringResource(R.string.loan_annuity), LoanScheme.Differentiated to stringResource(R.string.loan_differentiated)),
                { draft = draft.copy(scheme = it) },
            )
        }
        FooterText(stringResource(if (draft.scheme == LoanScheme.Annuity) R.string.loan_annuity_hint else R.string.loan_differentiated_hint))
        if (calculated != null) {
            FormSection {
                if (draft.scheme == LoanScheme.Annuity) {
                    PlanValueField(
                        stringResource(R.string.loan_monthly), if (paymentEdited) paymentText else Money.editable(calculated),
                        { paymentText = Money.sanitize(it); paymentEdited = true }, CurrencyCatalog.symbol(currency),
                    )
                    if (custom != null) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(R.string.loan_by_calculation, fmt.money(calculated, currency)), Modifier.weight(1f), fontSize = HamyonType.Label, color = HamyonTheme.colors.note)
                            TextButton(onClick = { paymentEdited = false }) { Text(stringResource(R.string.loan_back_to_calculated), fontSize = HamyonType.Label) }
                        }
                    }
                } else {
                    PlanValueLine(stringResource(R.string.loan_first_payment), fmt.money(calculated, currency), Modifier.padding(vertical = 14.dp))
                }
            }
            FooterText(stringResource(if (draft.scheme == LoanScheme.Annuity) R.string.loan_payment_footer else R.string.loan_payment_footer_diff))
        }
        FormSection {
            DropdownRow(stringResource(R.string.loan_account), book.account(draft.accountID)?.name ?: "", book.sortedAccounts().map { it.id to it.name }, { draft = draft.copy(accountID = it) })
            DateRow(stringResource(R.string.loan_received), draft.start) { draft = draft.copy(start = it) }
            DateRow(stringResource(R.string.loan_first_payment), draft.firstPayment) { draft = draft.copy(firstPayment = it) }
            PaidPaymentsRow(draft.handled, draft.termMonths) { draft = draft.copy(handled = it) }
            ToggleRow(stringResource(R.string.loan_remind), draft.remind, { draft = draft.copy(remind = it); if (it) turnOnReminders { s -> s.copy(remindLoans = true) } })
            ToggleRow(stringResource(R.string.loan_auto_pay), draft.autoPay, { draft = draft.copy(autoPay = it) })
            TextFieldRow(draft.note, { draft = draft.copy(note = it) }, stringResource(R.string.note_hint), singleLine = false)
        }
        FooterText(
            stringResource(R.string.loan_paid_footer) + "\n" + stringResource(if (draft.autoPay) R.string.loan_auto_footer else R.string.loan_manual_footer),
        )
        if (principal != null && annual != null) {
            val schedule = LoanMath.schedule(principal, annual, draft.termMonths, draft.scheme, draft.firstPayment, fixedPayment = custom)
            if (schedule.isNotEmpty()) {
                val total = schedule.sumOf { it.payment }
                FormSection(title = stringResource(R.string.loan_calculation)) {
                    val line = Modifier.padding(vertical = 14.dp)
                    if (draft.scheme == LoanScheme.Annuity) {
                        PlanAmountLine(stringResource(R.string.loan_monthly), schedule.first().payment, modifier = line)
                    } else {
                        PlanAmountLine(stringResource(R.string.loan_first_payment), schedule.first().payment, modifier = line)
                        PlanAmountLine(stringResource(R.string.loan_last_payment), schedule.last().payment, modifier = line)
                    }
                    PlanAmountLine(stringResource(R.string.loan_total_paid), total, modifier = line)
                    PlanAmountLine(stringResource(R.string.loan_over), total - principal, HamyonTheme.colors.expense, line)
                }
            }
        }
        FormSection(title = stringResource(R.string.account_color)) { ColorChoice(draft.color) { draft = draft.copy(color = it) } }
    }
    problem?.let { MessageDialog(stringResource(it), { problem = null }, title = stringResource(R.string.check_loan)) }
}

@Composable
fun LoanExtraScreen(id: String, onBack: () -> Unit) {
    val container = LocalContainer.current
    val book by bookState()
    val loan = uuid(id)?.let { book.loan(it) }
    var amountText by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(Instant.now()) }
    var problem by remember { mutableStateOf<Int?>(null) }
    if (loan == null) {
        androidx.compose.runtime.LaunchedEffect(Unit) { onBack() }
        return
    }
    val summary = book.summary(loan)
    FormScreen(stringResource(R.string.loan_extra), onBack, dirty = changed(amountText), saveLabel = stringResource(R.string.loan_extra_record), onSave = save@{
        val amount = Money.parse(amountText)?.takeIf { it > 0 }
        if (amount == null) { problem = R.string.err_amount; return@save }
        if (amount > summary.remaining) { problem = R.string.err_loan_extra_big; return@save }
        container.store.addExtraPayment(loan.id, amount, date)
        onBack()
    }) {
        FormSection {
            OutlinedAmountField(amountText, { amountText = Money.sanitize(it) }, HamyonTheme.colors.loan, stringResource(R.string.loan_extra_amount), Modifier.padding(vertical = 6.dp), autoActivate = true)
            DateRow(stringResource(R.string.debt_date), date) { date = it }
        }
        FooterText(stringResource(R.string.loan_extra_hint, LocalMoneyFormat.current.money(summary.remaining, book.currencyOf(loan.accountID))))
        FormSection { PlanActionRow(stringResource(R.string.loan_pay_all), Icons.Rounded.DoneAll) { amountText = Money.editable(summary.remaining) } }
    }
    problem?.let { MessageDialog(stringResource(it), { problem = null }, title = stringResource(R.string.check_payment)) }
}
