package com.azizov.hamyon.ui.screens

import com.azizov.hamyon.system.rememberTurnOnReminders
import com.azizov.hamyon.ui.components.changed
import com.azizov.hamyon.ui.components.PillSegments
import com.azizov.hamyon.logic.typicalSpending
import com.azizov.hamyon.logic.BudgetAdvice
import com.azizov.hamyon.ui.components.ActionButton
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.Icons
import androidx.compose.material3.LocalContentColor
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import com.azizov.hamyon.ui.format.Glyphs
import androidx.compose.material3.Icon
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.azizov.hamyon.R
import com.azizov.hamyon.logic.AppCalendar
import com.azizov.hamyon.logic.Budget
import com.azizov.hamyon.logic.BudgetPeriod
import com.azizov.hamyon.logic.CategoryKind
import com.azizov.hamyon.logic.DateRange
import com.azizov.hamyon.logic.Id
import com.azizov.hamyon.logic.Money
import com.azizov.hamyon.logic.PlannedPayment
import com.azizov.hamyon.logic.PlusFeature
import com.azizov.hamyon.logic.RecordType
import com.azizov.hamyon.logic.RepeatUnit
import com.azizov.hamyon.logic.account
import com.azizov.hamyon.logic.budgetCategories
import com.azizov.hamyon.logic.category
import com.azizov.hamyon.logic.children
import com.azizov.hamyon.logic.currencyOf
import com.azizov.hamyon.logic.duePayments
import com.azizov.hamyon.logic.expandCategories
import com.azizov.hamyon.logic.label
import com.azizov.hamyon.logic.lastHandled
import com.azizov.hamyon.logic.nextDate
import com.azizov.hamyon.logic.occurrences
import com.azizov.hamyon.logic.records
import com.azizov.hamyon.logic.sortedAccounts
import com.azizov.hamyon.logic.startOfDay
import com.azizov.hamyon.logic.status
import com.azizov.hamyon.logic.toBase
import com.azizov.hamyon.logic.toggling
import com.azizov.hamyon.logic.topCategories
import com.azizov.hamyon.logic.Period
import com.azizov.hamyon.logic.PeriodMode
import com.azizov.hamyon.ui.LocalContainer
import com.azizov.hamyon.ui.LocalNavigator
import com.azizov.hamyon.ui.bookState
import com.azizov.hamyon.ui.components.AccountBadge
import com.azizov.hamyon.ui.components.AmountLine
import com.azizov.hamyon.ui.components.BudgetSummary
import com.azizov.hamyon.ui.components.Card
import com.azizov.hamyon.ui.components.ColorChoice
import com.azizov.hamyon.ui.components.ConfirmDialog
import com.azizov.hamyon.ui.components.DateRow
import com.azizov.hamyon.ui.components.DateTimeRows
import com.azizov.hamyon.ui.components.DropdownRow
import com.azizov.hamyon.ui.components.EmptyHint
import com.azizov.hamyon.ui.components.FooterText
import com.azizov.hamyon.ui.components.FormScreen
import com.azizov.hamyon.ui.components.FormSection
import com.azizov.hamyon.ui.components.HeroAmount
import com.azizov.hamyon.ui.components.IconBadge
import com.azizov.hamyon.ui.components.ListRow
import com.azizov.hamyon.ui.components.MessageDialog
import com.azizov.hamyon.ui.components.MoneyText
import com.azizov.hamyon.ui.components.PickerRow
import com.azizov.hamyon.ui.components.PlannedRow
import com.azizov.hamyon.ui.components.ProgressBar
import com.azizov.hamyon.ui.components.RecordRow
import com.azizov.hamyon.ui.components.SubScreen
import com.azizov.hamyon.ui.components.TextFieldRow
import com.azizov.hamyon.ui.components.ToggleRow
import com.azizov.hamyon.ui.components.recordTint
import com.azizov.hamyon.ui.components.recordTypeTitle
import com.azizov.hamyon.ui.format.LocalMoneyFormat
import com.azizov.hamyon.ui.format.dayTitle
import com.azizov.hamyon.ui.format.shortDayMonth
import com.azizov.hamyon.ui.theme.HamyonTheme
import com.azizov.hamyon.ui.theme.tagColor
import java.time.Instant
import java.time.temporal.ChronoUnit
import com.azizov.hamyon.ui.theme.HamyonType

@Composable
fun budgetPeriodTitle(p: BudgetPeriod) = stringResource(
    when (p) {
        BudgetPeriod.Week -> R.string.budget_period_week
        BudgetPeriod.Month -> R.string.budget_period_month
        BudgetPeriod.Year -> R.string.budget_period_year
        BudgetPeriod.Once -> R.string.budget_period_once
    },
)

@Composable
fun repeatTitle(u: RepeatUnit) = stringResource(
    when (u) {
        RepeatUnit.None -> R.string.repeat_none
        RepeatUnit.Day -> R.string.repeat_day
        RepeatUnit.Week -> R.string.repeat_week
        RepeatUnit.Month -> R.string.repeat_month
        RepeatUnit.Year -> R.string.repeat_year
    },
)

/** Заголовок раздела планов: «+» создаёт новое, если лимит подписки позволяет, иначе открывается экран подписки. */
@Composable
private fun PlanListScreen(title: String, onBack: () -> Unit, onAdd: () -> Unit, content: @Composable (PaddingValues) -> Unit) {
    SubScreen(title, onBack, actions = { ActionButton(onClick = onAdd) { Icon(Glyphs.Plus, contentDescription = stringResource(R.string.add)) } }) { padding ->
        com.azizov.hamyon.ui.components.PullToAdd(Modifier.fillMaxSize(), onAdd = onAdd) { content(padding) }
    }
}

private fun Instant.dateOnlyMonthEnd(): Instant = AppCalendar.current.monthRange(this).end

// MARK: Бюджеты

@Composable
fun BudgetsScreen(onBack: () -> Unit) {
    val container = LocalContainer.current
    val nav = LocalNavigator.current
    val book by bookState()
    val add = { if (container.entitlements.canAdd(PlusFeature.Budgets, book)) nav.openRoute("budgetForm?id=") else nav.paywall("Budgets") }
    var deleting by remember { mutableStateOf<com.azizov.hamyon.logic.Budget?>(null) }
    deleting?.let { budget ->
        ConfirmDialog(
            stringResource(R.string.budget_delete_title, budget.name), stringResource(R.string.budget_delete_message), stringResource(R.string.delete),
            onConfirm = { container.store.deleteBudget(budget.id) }, onDismiss = { deleting = null }, showMessage = false,
        )
    }
    PlanListScreen(stringResource(R.string.plans_budgets), onBack, add) { padding ->
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp, padding.calculateTopPadding() + 4.dp, 16.dp, padding.calculateBottomPadding() + 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // «Бюджет по моим тратам»: по подписке; без неё замок и экран подписки.
            item {
                val allowed = container.entitlements.canAdd(PlusFeature.SmartBudget, book)
                Card(Modifier.fillMaxWidth(), color = HamyonTheme.colors.soft, onClick = { if (allowed) nav.openRoute("smartBudget") else nav.paywall("SmartBudget") }) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        IconBadge("wand.and.stars", HamyonTheme.colors.accent, 36.dp)
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(R.string.smart_entry_title), fontWeight = FontWeight.SemiBold)
                            Text(stringResource(R.string.smart_entry_text), fontSize = HamyonType.Label, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(if (allowed) Glyphs.Right else Glyphs.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                    }
                }
            }
            if (book.budgets.isEmpty()) item {
                Card(Modifier.fillMaxWidth()) {
                    EmptyHint(stringResource(R.string.budget_empty_title), stringResource(R.string.budget_empty_message), "gauge")
                    TextButton(onClick = add, Modifier.fillMaxWidth()) { Text(stringResource(R.string.budget_create)) }
                }
            }
            book.budgets.forEach { budget ->
                item(key = budget.id) {
                    SwipeDeleteCard(onDelete = { deleting = budget }) {
                        BudgetSummary(budget, book.status(budget), book.baseCurrency, book, Modifier.clickable { nav.openRoute("budget/${budget.id}") }.padding(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun BudgetDetailScreen(id: String, onBack: () -> Unit) {
    val book by bookState()
    val nav = LocalNavigator.current
    val c = HamyonTheme.colors
    val budget = book.budgets.firstOrNull { it.id.toString() == id }
    var anchor by remember { mutableStateOf(Instant.now()) }
    if (budget == null) {
        SubScreen(stringResource(R.string.plans_budgets), onBack) { Column(Modifier.padding(it)) { EmptyHint(stringResource(R.string.budget_deleted), "", "questionmark") } }
        return
    }
    val calendar = AppCalendar.current
    val status = book.status(budget, anchor)
    val records = book.records(budget, status.range)
    val unit = when (budget.period) { BudgetPeriod.Week -> ChronoUnit.WEEKS; BudgetPeriod.Month -> ChronoUnit.MONTHS; else -> ChronoUnit.YEARS }
    val last = calendar.plus(status.range.end, -1, ChronoUnit.DAYS)
    val title = "${shortDayMonth(status.range.start)} – ${shortDayMonth(last)}"
    val fmt = LocalMoneyFormat.current
    SubScreen(budget.name, onBack, actions = { ActionButton(onClick = { nav.openRoute("budgetForm?id=$id") }) { Icon(Glyphs.Pencil, contentDescription = stringResource(R.string.edit)) } }) { padding ->
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp, padding.calculateTopPadding() + 4.dp, 16.dp, padding.calculateBottomPadding() + 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Card(Modifier.fillMaxWidth()) {
                    if (budget.period != BudgetPeriod.Once) {
                        val atNow = Instant.now() in status.range
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            TextButton(onClick = { anchor = calendar.plus(anchor, -1, unit) }) { Icon(Glyphs.Left, contentDescription = null) }
                            Text(title, fontWeight = FontWeight.SemiBold)
                            TextButton(onClick = { anchor = calendar.plus(anchor, 1, unit) }, enabled = !atNow) { Icon(Glyphs.Right, contentDescription = null) }
                        }
                    } else Text(title, fontWeight = FontWeight.SemiBold)
                    HeroAmount(
                        stringResource(if (status.freeAfterPlanned >= 0) R.string.budget_free_after_planned else R.string.budget_short_of_planned),
                        kotlin.math.abs(status.freeAfterPlanned), book.baseCurrency, Modifier.padding(vertical = 8.dp),
                    )
                    ProgressBar(if (status.limit > 0) (status.spent + status.planned).toDouble() / status.limit else 0.0, c.accent, warnAt = budget.alertPercent / 100.0)
                    Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        AmountLine(stringResource(R.string.budget_limit_line), status.limit, book.baseCurrency)
                        AmountLine(stringResource(R.string.plans_spent), status.spent, book.baseCurrency, c.expense)
                        AmountLine(stringResource(R.string.budget_planned_until_end), status.planned, book.baseCurrency, c.loan)
                        AmountLine(stringResource(if (status.remaining >= 0) R.string.budget_remaining_without_planned else R.string.budget_overspend), kotlin.math.abs(status.remaining), book.baseCurrency)
                    }
                }
            }
            if (Instant.now() in status.range) item {
                Card(Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.budget_forecast), fontWeight = FontWeight.SemiBold)
                    Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        AmountLine(stringResource(R.string.budget_usual_until_end), status.usual, book.baseCurrency)
                        AmountLine(stringResource(R.string.budget_expected_total), status.predicted, book.baseCurrency, c.loan)
                        AmountLine(stringResource(R.string.budget_expected_balance), status.expectedBalance, book.baseCurrency, if (status.expectedBalance >= 0) c.income else c.expense)
                    }
                    FooterText(stringResource(R.string.budget_forecast_footer), Modifier.padding(top = 8.dp))
                }
            }
            item {
                Card(Modifier.fillMaxWidth(), padding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)) {
                    Text(stringResource(R.string.budget_records), fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(vertical = 6.dp))
                    if (records.isEmpty()) Text(stringResource(R.string.budget_no_records), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 8.dp))
                    records.forEach { r -> RecordRow(r, book) { nav.openRecord(r.id.toString(), null, null) } }
                }
            }
        }
    }
}

@Composable
fun BudgetForm(id: String, onBack: () -> Unit) {
    val container = LocalContainer.current
    val book by bookState()
    val existing = remember(id) { uuid(id)?.let { u -> container.store.current.budgets.firstOrNull { it.id == u } } }
    // Новое создаётся по шагам, исправление — одной формой.
    if (existing == null) {
        BudgetWizard(onBack)
        return
    }
    var draft by remember { mutableStateOf(existing ?: Budget(name = "", amount = 0, color = book.budgets.size)) }
    var amountText by remember { mutableStateOf(Money.editable(draft.amount)) }
    var problem by remember { mutableStateOf<Int?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    fun toggle(list: List<Id>, id: Id) = if (id in list) list - id else list + id
    fun save() {
        val name = draft.name.trim()
        if (name.isEmpty()) { problem = R.string.err_name; return }
        val amount = Money.parse(amountText)?.takeIf { it > 0 } ?: run { problem = R.string.err_limit; return }
        if (draft.period == BudgetPeriod.Once && (draft.end ?: Instant.now()) < (draft.start ?: Instant.now())) { problem = R.string.err_end_before_start; return }
        var b = draft.copy(name = name, amount = amount)
        if (b.period == BudgetPeriod.Once) b = b.copy(start = b.start ?: Instant.now(), end = b.end ?: Instant.now())
        container.store.save(b)
        onBack()
    }
    FormScreen(stringResource(if (existing == null) R.string.budget_new else R.string.budget_edit), onBack, dirty = changed(draft, amountText), onSave = ::save) {
        FormSection {
            TextFieldRow(draft.name, { draft = draft.copy(name = it) }, stringResource(R.string.account_name), autoFocus = existing == null, placeholder = stringResource(R.string.budget_name_hint))
            OutlinedAmountField(amountText, { amountText = Money.sanitize(it) }, HamyonTheme.colors.accent, stringResource(R.string.budget_limit), Modifier.padding(vertical = 6.dp))
            // Подсказка по прошлым тратам бесплатна.
            if (draft.period == BudgetPeriod.Month) {
                val fmt = LocalMoneyFormat.current
                book.typicalSpending(draft.categoryIDs, draft.accountIDs, draft.labelIDs)?.let { typical ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Glyphs.Bulb, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                        Text(stringResource(R.string.budget_typical_hint, fmt.money(typical, book.baseCurrency)), Modifier.weight(1f), fontSize = HamyonType.Label, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        TextButton(onClick = { amountText = Money.editable(BudgetAdvice.roundedUp(typical)) }) { Text(stringResource(R.string.budget_typical_apply), fontWeight = FontWeight.SemiBold) }
                    }
                }
            }
            DropdownRow(stringResource(R.string.budget_period), budgetPeriodTitle(draft.period), BudgetPeriod.entries.map { it to budgetPeriodTitle(it) }, { draft = draft.copy(period = it) })
            if (draft.period == BudgetPeriod.Once) {
                DateRow(stringResource(R.string.budget_from), draft.start ?: Instant.now()) { draft = draft.copy(start = it) }
                DateRow(stringResource(R.string.budget_to), draft.end ?: Instant.now()) { draft = draft.copy(end = it) }
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
                Text(stringResource(R.string.budget_alert, draft.alertPercent), Modifier.weight(1f))
                TextButton(onClick = { draft = draft.copy(alertPercent = (draft.alertPercent - 5).coerceAtLeast(10)) }) { Icon(Glyphs.Minus, contentDescription = null) }
                TextButton(onClick = { draft = draft.copy(alertPercent = (draft.alertPercent + 5).coerceAtMost(100)) }) { Icon(Glyphs.Plus, contentDescription = stringResource(R.string.add)) }
            }
        }
        FormSection(title = stringResource(R.string.budget_categories)) {
            book.topCategories(CategoryKind.Expense).forEach { category ->
                CheckRow(category.name, category.icon, tagColor(category.color), category.id in draft.categoryIDs, false) { draft = draft.copy(categoryIDs = book.toggling(category.id, draft.categoryIDs)) }
                val children = book.children(category.id)
                if (category.id in draft.categoryIDs || children.any { it.id in draft.categoryIDs }) {
                    children.forEach { child ->
                        CheckRow(child.name, child.icon, tagColor(child.color), child.id in draft.categoryIDs, true) { draft = draft.copy(categoryIDs = book.toggling(child.id, draft.categoryIDs)) }
                    }
                }
            }
        }
        FooterText(stringResource(R.string.budget_categories_footer))
        FormSection(title = stringResource(R.string.filter_accounts)) {
            book.sortedAccounts().forEach { account ->
                CheckRow(account.name, null, tagColor(account.color), account.id in draft.accountIDs, false, badge = { AccountBadge(account, 28.dp) }) { draft = draft.copy(accountIDs = toggle(draft.accountIDs, account.id)) }
            }
        }
        FooterText(stringResource(R.string.budget_accounts_footer))
        if (book.labels.isNotEmpty()) FormSection(title = stringResource(R.string.filter_labels)) {
            book.labels.forEach { label -> CheckRow(label.name, "tag", tagColor(label.color), label.id in draft.labelIDs, false) { draft = draft.copy(labelIDs = toggle(draft.labelIDs, label.id)) } }
        }
        FormSection(title = stringResource(R.string.account_color)) { ColorChoice(draft.color) { draft = draft.copy(color = it) } }
        if (existing != null) FormSection { TextButton(onClick = { confirmDelete = true }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.budget_delete), color = HamyonTheme.colors.expense) } }
    }
    problem?.let { MessageDialog(stringResource(it), { problem = null }, title = stringResource(R.string.check_budget)) }
    if (confirmDelete && existing != null) ConfirmDialog(
        stringResource(R.string.budget_delete_title, existing.name), stringResource(R.string.budget_delete_message), stringResource(R.string.delete),
        onConfirm = { container.store.deleteBudget(existing.id); onBack(); onBack() }, onDismiss = { confirmDelete = false }, showMessage = false,
    )
}

@Composable
fun CheckRow(title: String, icon: String?, tint: androidx.compose.ui.graphics.Color, on: Boolean, indented: Boolean, badge: (@Composable () -> Unit)? = null, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(start = if (indented) 28.dp else 0.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (badge != null) badge() else if (icon != null) IconBadge(icon, tint, if (indented) 24.dp else 28.dp)
        Text(title, Modifier.weight(1f), fontSize = HamyonType.Body)
        Icon(if (on) Glyphs.RadioOn else Glyphs.Radio, contentDescription = null, tint = if (on) HamyonTheme.colors.accent else MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

// MARK: Плановые платежи

@Composable
fun PlannedPaymentsScreen(onBack: () -> Unit) {
    val container = LocalContainer.current
    val nav = LocalNavigator.current
    val book by bookState()
    val c = HamyonTheme.colors
    val context = LocalContext.current
    val add = { if (container.entitlements.canAdd(PlusFeature.Payments, book)) nav.openRoute("plannedForm?id=") else nav.paywall("Payments") }
    val active = book.planned.mapNotNull { p -> book.nextDate(p)?.let { p to it } }.sortedBy { it.second }
    val finished = book.planned.filter { book.nextDate(it) == null }
    val dueIds = book.duePayments().map { it.id }.toSet()
    var deleting by remember { mutableStateOf<PlannedPayment?>(null) }
    deleting?.let { payment ->
        ConfirmDialog(
            stringResource(R.string.planned_delete_title, payment.name), stringResource(R.string.planned_delete_message), stringResource(R.string.delete),
            onConfirm = { container.store.deletePlanned(payment.id) }, onDismiss = { deleting = null }, showMessage = false,
        )
    }
    PlanListScreen(stringResource(R.string.plans_payments), onBack, add) { padding ->
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp, padding.calculateTopPadding() + 4.dp, 16.dp, padding.calculateBottomPadding() + 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (book.planned.isEmpty()) item {
                Card(Modifier.fillMaxWidth()) {
                    EmptyHint(stringResource(R.string.planned_empty_title), stringResource(R.string.planned_empty_message), "calendar")
                    TextButton(onClick = add, Modifier.fillMaxWidth()) { Text(stringResource(R.string.planned_add)) }
                }
            }
            if (active.isNotEmpty()) {
                item {
                    val end = Instant.now().dateOnlyMonthEnd()
                    val total = book.planned.filter { it.type == RecordType.Expense }.sumOf { p ->
                        book.occurrences(p, DateRange(Instant.now().startOfDay, end)).size.toLong() * book.toBase(p.amount, book.currencyOf(p.accountID))
                    }
                    Card(Modifier.fillMaxWidth()) { AmountLine(stringResource(R.string.planned_month_total), total, book.baseCurrency, c.expense) }
                }
                item { Text(stringResource(R.string.planned_upcoming), fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                active.forEach { (payment, date) ->
                    item(key = payment.id) {
                        val recordAction = SwipeAction(stringResource(R.string.planned_record), Glyphs.Check, c.income) {
                            container.store.confirmPlanned(payment.id); container.inbox.dismiss(com.azizov.hamyon.logic.NoticeTarget.Payment(payment.id))
                        }
                        val skipAction = SwipeAction(stringResource(R.string.planned_skip), Glyphs.Skip, c.loan) {
                            container.store.skipPlanned(payment.id); container.inbox.dismiss(com.azizov.hamyon.logic.NoticeTarget.Payment(payment.id))
                        }
                        Card(Modifier.fillMaxWidth(), padding = PaddingValues(0.dp)) {
                            SwipeActionRow(leading = listOf(recordAction, skipAction), trailing = listOf(deleteSwipe { deleting = payment })) {
                                Column(Modifier.padding(16.dp)) {
                                    val line = stringResource(if (payment.autoConfirm) R.string.planned_auto else R.string.planned_manual)
                                    PlannedRow(payment, date, book, onClick = { nav.openRoute("plannedForm?id=${payment.id}") })
                                    Text(line, fontSize = HamyonType.Label, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (payment.id in dueIds) {
                                        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Button(onClick = recordAction.onClick, Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = c.button, contentColor = androidx.compose.ui.graphics.Color.White)) {
                                                Icon(Glyphs.Check, contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.planned_record))
                                            }
                                            Button(onClick = skipAction.onClick, Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = c.stroke, contentColor = MaterialTheme.colorScheme.onSurface)) { Text(stringResource(R.string.planned_skip)) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (finished.isNotEmpty()) {
                item { Text(stringResource(R.string.planned_finished), fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                item {
                    Card(Modifier.fillMaxWidth()) {
                        finished.forEach { p ->
                            androidx.compose.runtime.key(p.id) {
                                SwipeActionRow(trailing = listOf(deleteSwipe { deleting = p })) {
                                    ListRow(p.name, trailing = { com.azizov.hamyon.ui.components.DirectedMoney(p.amount, book.currencyOf(p.accountID), p.type) }) { nav.openRoute("plannedForm?id=${p.id}") }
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
fun PlannedForm(id: String, onBack: () -> Unit) {
    val container = LocalContainer.current
    val turnOnReminders = rememberTurnOnReminders()
    val book by bookState()
    val existing = remember(id) { uuid(id)?.let { u -> container.store.current.planned.firstOrNull { it.id == u } } }
    // Новое создаётся по шагам, исправление — одной формой.
    if (existing == null) {
        PlannedWizard(onBack)
        return
    }
    var draft by remember {
        mutableStateOf(existing ?: PlannedPayment(name = "", amount = 0, accountID = book.sortedAccounts().firstOrNull()?.id ?: java.util.UUID.randomUUID(), startDate = Instant.now()))
    }
    var amountText by remember { mutableStateOf(Money.editable(draft.amount)) }
    var hasEnd by remember { mutableStateOf(draft.endDate != null) }
    var pickCategory by remember { mutableStateOf(false) }
    var pickLabels by remember { mutableStateOf(false) }
    var problem by remember { mutableStateOf<Int?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val unitName = stringResource(when (draft.repeatUnit) { RepeatUnit.Day -> R.string.unit_day; RepeatUnit.Week -> R.string.unit_week; RepeatUnit.Month -> R.string.unit_month; else -> R.string.unit_year })

    fun save() {
        val name = draft.name.trim()
        if (name.isEmpty()) { problem = R.string.err_name; return }
        val amount = Money.parse(amountText)?.takeIf { it > 0 } ?: run { problem = R.string.err_amount; return }
        if (book.account(draft.accountID) == null) { problem = R.string.err_account; return }
        if (draft.type == RecordType.Transfer && (draft.toAccountID == null || draft.toAccountID == draft.accountID)) { problem = R.string.err_other_account; return }
        if (draft.type != RecordType.Transfer && book.category(draft.categoryID) == null) { problem = R.string.err_category; return }
        var p = draft.copy(name = name, amount = amount)
        if (!hasEnd || p.repeatUnit == RepeatUnit.None) p = p.copy(endDate = null)
        p = if (p.type == RecordType.Transfer) p.copy(categoryID = null) else p.copy(toAccountID = null)
        container.store.save(p)
        onBack()
    }

    FormScreen(stringResource(if (existing == null) R.string.planned_new else R.string.planned_edit), onBack, dirty = changed(draft, amountText, hasEnd), onSave = ::save) {
        FormSection {
            PillSegments(RecordType.entries.map { recordTypeTitle(it) }, draft.type.ordinal, Modifier.padding(vertical = 6.dp)) { draft = draft.copy(type = RecordType.entries[it]) }
            TextFieldRow(draft.name, { draft = draft.copy(name = it) }, stringResource(R.string.account_name), autoFocus = existing == null, placeholder = stringResource(R.string.planned_name_hint))
            OutlinedAmountField(amountText, { amountText = Money.sanitize(it) }, recordTint(draft.type), stringResource(R.string.amount), Modifier.padding(vertical = 6.dp))
        }
        FormSection {
            DropdownRow(stringResource(R.string.account), book.account(draft.accountID)?.name ?: stringResource(R.string.choose), book.sortedAccounts().map { it.id to it.name }, { draft = draft.copy(accountID = it) })
            if (draft.type == RecordType.Transfer) {
                DropdownRow(stringResource(R.string.to_account), book.account(draft.toAccountID)?.name ?: stringResource(R.string.choose), book.sortedAccounts().filter { it.id != draft.accountID }.map { it.id to it.name }, { draft = draft.copy(toAccountID = it) })
            } else {
                PickerRow(stringResource(R.string.category), book.category(draft.categoryID)?.name ?: stringResource(R.string.choose)) { pickCategory = true }
            }
            TextFieldRow(draft.payee, { draft = draft.copy(payee = it) }, stringResource(R.string.payee_hint))
        }
        FormSection(title = stringResource(R.string.planned_schedule)) {
            DateRow(stringResource(R.string.planned_first), draft.startDate) { draft = draft.copy(startDate = it) }
            DropdownRow(stringResource(R.string.planned_repeat), repeatTitle(draft.repeatUnit), RepeatUnit.entries.map { it to repeatTitle(it) }, { draft = draft.copy(repeatUnit = it) })
            if (draft.repeatUnit != RepeatUnit.None) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.planned_every, draft.repeatEvery, unitName), Modifier.weight(1f))
                    TextButton(onClick = { draft = draft.copy(repeatEvery = (draft.repeatEvery - 1).coerceAtLeast(1)) }) { Icon(Glyphs.Minus, contentDescription = null) }
                    TextButton(onClick = { draft = draft.copy(repeatEvery = (draft.repeatEvery + 1).coerceAtMost(36)) }) { Icon(Glyphs.Plus, contentDescription = stringResource(R.string.add)) }
                }
                ToggleRow(stringResource(R.string.planned_has_end), hasEnd, { hasEnd = it })
                if (hasEnd) DateRow(stringResource(R.string.planned_last_not_later), draft.endDate ?: Instant.now()) { draft = draft.copy(endDate = it) }
            }
            ToggleRow(stringResource(R.string.planned_auto_toggle), draft.autoConfirm, { draft = draft.copy(autoConfirm = it) })
            ToggleRow(stringResource(R.string.planned_remind), draft.remind, { draft = draft.copy(remind = it); if (it) turnOnReminders { s -> s.copy(remindPayments = true) } })
            if (draft.remind) {
                ToggleRow(stringResource(R.string.planned_remind_before), draft.remindsDayBefore, { draft = draft.copy(remindDayBefore = it) })
                ToggleRow(stringResource(R.string.planned_remind_day), draft.remindsOnDay, { draft = draft.copy(remindOnDay = it) })
                ReminderTimeRow(draft.reminderMinutes) { draft = draft.copy(remindMinutes = it) }
            }
        }
        FooterText(stringResource(if (draft.autoConfirm) R.string.planned_footer_auto else R.string.planned_footer_manual))
        FormSection {
            TextFieldRow(draft.note, { draft = draft.copy(note = it) }, stringResource(R.string.note_hint), singleLine = false)
            PickerRow(stringResource(R.string.labels), draft.labelIDs.mapNotNull { book.label(it)?.name }.joinToString(", ").ifEmpty { stringResource(R.string.labels_none) }) { pickLabels = true }
        }
        if (existing != null) {
            val current = book.planned.firstOrNull { it.id == existing.id }
            val last = current?.let { book.lastHandled(it) }
            if (current != null && last != null) {
                FormSection {
                    val day = com.azizov.hamyon.ui.format.shortDayMonth(last.first)
                    TextButton(onClick = { container.store.undoLastPlanned(existing.id) }, Modifier.fillMaxWidth()) {
                        Icon(Glyphs.Undo, contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text(stringResource(if (last.second == null) R.string.planned_undo_skip else R.string.planned_undo_record, day))
                    }
                }
                FooterText(stringResource(R.string.planned_undo_footer))
            }
            FormSection { TextButton(onClick = { confirmDelete = true }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.planned_delete), color = HamyonTheme.colors.expense) } }
        }
    }
    if (pickCategory) CategoryPickerDialog(if (draft.type == RecordType.Income) CategoryKind.Income else CategoryKind.Expense, draft.categoryID, { draft = draft.copy(categoryID = it); pickCategory = false }, { pickCategory = false })
    if (pickLabels) LabelPickerDialog(draft.labelIDs, { draft = draft.copy(labelIDs = it) }, { pickLabels = false })
    problem?.let { MessageDialog(stringResource(it), { problem = null }, title = stringResource(R.string.check_payment)) }
    if (confirmDelete && existing != null) ConfirmDialog(
        stringResource(R.string.planned_delete_title, existing.name), stringResource(R.string.planned_delete_message), stringResource(R.string.delete),
        onConfirm = { container.store.deletePlanned(existing.id); onBack() }, onDismiss = { confirmDelete = false }, showMessage = false,
    )
}

/** Время напоминания: часы и минуты в двух нажатиях. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun ReminderTimeRow(minutes: Int, onChange: (Int) -> Unit) {
    var picking by remember { mutableStateOf(false) }
    PickerRow(stringResource(R.string.time_label), "%02d:%02d".format(minutes / 60, minutes % 60)) { picking = true }
    if (picking) {
        val state = androidx.compose.material3.rememberTimePickerState(minutes / 60, minutes % 60, is24Hour = true)
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { picking = false },
            confirmButton = { TextButton(onClick = { onChange(state.hour * 60 + state.minute); picking = false }) { Text(stringResource(R.string.done)) } },
            dismissButton = { TextButton(onClick = { picking = false }) { Text(stringResource(R.string.cancel)) } },
            text = { androidx.compose.material3.TimePicker(state) },
        )
    }
}

/** Куда ведёт напоминание о платеже: платёж с кнопками «Записать» и «Пропустить». */
@Composable
fun PaymentConfirmScreen(id: String, onBack: () -> Unit) {
    val container = LocalContainer.current
    val nav = LocalNavigator.current
    val book by bookState()
    val c = HamyonTheme.colors
    val payment = book.planned.firstOrNull { it.id.toString() == id }
    val date = payment?.let { book.nextDate(it) }
    SubScreen(stringResource(R.string.payment_screen_title), onBack) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Card(Modifier.fillMaxWidth()) {
                if (payment != null && date != null) {
                    PlannedRow(payment, date, book)
                    Text(stringResource(if (payment.autoConfirm) R.string.payment_hint_auto else R.string.payment_hint_manual), fontSize = HamyonType.Label, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 10.dp))
                    Button(onClick = { container.store.confirmPlanned(payment.id); container.inbox.dismiss(com.azizov.hamyon.logic.NoticeTarget.Payment(payment.id)); onBack() }, Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = c.button, contentColor = androidx.compose.ui.graphics.Color.White)) { Icon(Glyphs.Check, contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.planned_record)) }
                    Button(onClick = { container.store.skipPlanned(payment.id); container.inbox.dismiss(com.azizov.hamyon.logic.NoticeTarget.Payment(payment.id)); onBack() }, Modifier.fillMaxWidth().padding(top = 8.dp), colors = ButtonDefaults.buttonColors(containerColor = c.stroke, contentColor = MaterialTheme.colorScheme.onSurface)) { Text(stringResource(R.string.planned_skip)) }
                    TextButton(onClick = { nav.openRoute("plannedForm?id=${payment.id}") }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.payment_edit)) }
                } else {
                    EmptyHint(stringResource(R.string.payment_done_title), stringResource(R.string.payment_done_message), "checkmark")
                }
            }
        }
    }
}
