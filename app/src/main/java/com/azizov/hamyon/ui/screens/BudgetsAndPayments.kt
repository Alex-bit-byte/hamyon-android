package com.azizov.hamyon.ui.screens

import com.azizov.hamyon.logic.GuidePlace
import com.azizov.hamyon.logic.GuideTip
import com.azizov.hamyon.ui.guide.GuideScreen
import com.azizov.hamyon.ui.guide.GuideTipSlot
import com.azizov.hamyon.system.rememberTurnOnReminders
import com.azizov.hamyon.ui.components.changed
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
import com.azizov.hamyon.ui.components.BudgetSummary
import com.azizov.hamyon.ui.components.Card
import com.azizov.hamyon.ui.components.ColorChoice
import com.azizov.hamyon.ui.components.DateRow
import com.azizov.hamyon.ui.components.DateTimeRows
import com.azizov.hamyon.ui.components.DropdownRow
import com.azizov.hamyon.ui.components.EmptyHint
import com.azizov.hamyon.ui.components.FooterText
import com.azizov.hamyon.ui.components.FormScreen
import com.azizov.hamyon.ui.components.FormSection
import com.azizov.hamyon.ui.components.HeroAmount
import com.azizov.hamyon.ui.components.IconBadge
import com.azizov.hamyon.ui.components.MessageDialog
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
import com.azizov.hamyon.ui.components.DirectedMoney
import com.azizov.hamyon.ui.components.SegmentedChoice
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.key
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

private fun Instant.dateOnlyMonthEnd(): Instant = AppCalendar.current.monthRange(this).end

// MARK: Бюджеты

@Composable
fun BudgetsScreen(onBack: () -> Unit) {
    val container = LocalContainer.current
    val nav = LocalNavigator.current
    val book by bookState()
    val c = HamyonTheme.colors
    val add = { if (container.entitlements.canAdd(PlusFeature.Budgets, book)) nav.openRoute("budgetForm?id=") else nav.paywall("Budgets") }
    var deleting by remember { mutableStateOf<com.azizov.hamyon.logic.Budget?>(null) }
    deleting?.let { budget ->
        DeleteDialog(
            stringResource(R.string.budget_delete_title, budget.name), stringResource(R.string.budget_delete_message),
            onConfirm = { container.store.deleteBudget(budget.id) }, onDismiss = { deleting = null },
        )
    }
    GuideScreen(GuidePlace.Budgets)
    PlanList(stringResource(R.string.plans_budgets), onBack, add, stringResource(R.string.budget_new), spacing = 6) {
        // «Бюджет по моим тратам»: по подписке; без неё замок и экран подписки.
        item {
            val allowed = container.entitlements.canAdd(PlusFeature.SmartBudget, book)
            Card(Modifier.fillMaxWidth(), onClick = { if (allowed) nav.openRoute("smartBudget") else nav.paywall("SmartBudget") }) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    IconBadge("wand.and.stars", c.accent, 36.dp)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(stringResource(R.string.smart_entry_title), fontWeight = FontWeight.SemiBold)
                        Text(stringResource(R.string.smart_entry_text), fontSize = HamyonType.Label, color = c.note)
                    }
                    Icon(if (allowed) Glyphs.Right else Glyphs.Lock, contentDescription = null, tint = c.note, modifier = Modifier.size(18.dp))
                }
            }
        }
        if (book.budgets.isEmpty()) item {
            Card(Modifier.fillMaxWidth()) {
                EmptyHint(
                    stringResource(R.string.budget_empty_title), stringResource(R.string.budget_empty_message), "gauge",
                    actionTitle = stringResource(R.string.budget_create), action = add,
                )
            }
        }
        book.budgets.forEach { budget ->
            item(key = budget.id) {
                SwipeDeleteCard(onDelete = { deleting = budget }) {
                    Row(
                        Modifier.clickable { nav.openRoute("budget/${budget.id}") }.padding(start = 16.dp, top = 14.dp, bottom = 14.dp, end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        BudgetSummary(budget, book.status(budget), book.baseCurrency, book, Modifier.weight(1f))
                        Icon(Glyphs.Right, contentDescription = null, tint = c.mute, modifier = Modifier.size(20.dp))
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
        SubScreen(stringResource(R.string.plans_budgets), onBack) { Column(Modifier.padding(it)) { EmptyHint(stringResource(R.string.budget_deleted), "", "trash") } }
        return
    }
    val calendar = AppCalendar.current
    val status = book.status(budget, anchor)
    val records = book.records(budget, status.range)
    val unit = when (budget.period) { BudgetPeriod.Week -> ChronoUnit.WEEKS; BudgetPeriod.Month -> ChronoUnit.MONTHS; else -> ChronoUnit.YEARS }
    val last = calendar.plus(status.range.end, -1, ChronoUnit.DAYS)
    // Год в названии только когда это не этот год.
    val pattern = com.azizov.hamyon.ui.format.formatDate(if (calendar.at(last).year == calendar.at(Instant.now()).year) "MMMd" else "yMMMd")
    val title = "${calendar.at(status.range.start).format(pattern)} – ${calendar.at(last).format(pattern)}"
    val now = Instant.now() in status.range
    PlanList(
        budget.name, onBack,
        actions = { ActionButton(onClick = { nav.openRoute("budgetForm?id=$id") }) { Icon(Glyphs.Pencil, contentDescription = stringResource(R.string.edit)) } },
    ) {
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    if (budget.period != BudgetPeriod.Once) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            PlanArrow(Glyphs.Left, stringResource(R.string.budget_previous)) { anchor = calendar.plus(anchor, -1, unit) }
                            Text(title, fontWeight = FontWeight.SemiBold)
                            PlanArrow(Glyphs.Right, stringResource(R.string.budget_next), enabled = !now) { anchor = calendar.plus(anchor, 1, unit) }
                        }
                    } else Text(title, fontWeight = FontWeight.SemiBold)
                    // Сначала прямой ответ: сколько можно потратить, когда плановые платежи уплачены.
                    HeroAmount(
                        stringResource(if (status.freeAfterPlanned >= 0) R.string.budget_free_after_planned else R.string.budget_short_of_planned),
                        kotlin.math.abs(status.freeAfterPlanned), book.baseCurrency,
                    )
                    ProgressBar(if (status.limit > 0) (status.spent + status.planned).toDouble() / status.limit else 0.0, c.accent, warnAt = budget.alertPercent / 100.0)
                    PlanAmountLine(stringResource(R.string.budget_limit_line), status.limit)
                    PlanAmountLine(stringResource(R.string.plans_spent), status.spent, c.expense)
                    PlanAmountLine(stringResource(R.string.budget_planned_until_end), status.planned, c.loan)
                    PlanAmountLine(stringResource(if (status.remaining >= 0) R.string.budget_remaining_without_planned else R.string.budget_overspend), kotlin.math.abs(status.remaining))
                }
            }
        }
        if (now) {
            item { PlanHeader(stringResource(R.string.budget_forecast)) }
            item {
                PlanCard {
                    val line = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                    PlanAmountLine(stringResource(R.string.budget_usual_until_end), status.usual, modifier = line)
                    PlanAmountLine(stringResource(R.string.budget_expected_total), status.predicted, c.loan, line)
                    PlanAmountLine(stringResource(R.string.budget_expected_balance), status.expectedBalance, if (status.expectedBalance >= 0) c.income else c.expense, line)
                }
            }
            item { PlanFooter(stringResource(R.string.budget_forecast_footer)) }
        }
        item { PlanHeader(stringResource(R.string.budget_records)) }
        item {
            PlanCard {
                if (records.isEmpty()) Text(stringResource(R.string.budget_no_records), Modifier.padding(16.dp), color = c.note)
                records.forEach { r -> RecordRow(r, book, Modifier.clickable { openRecord(nav, r, book) }.padding(horizontal = 16.dp)) }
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
    var draft by remember { mutableStateOf(existing) }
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
    FormScreen(stringResource(R.string.budget_edit), onBack, isNew = false, dirty = changed(draft, amountText), onSave = ::save) {
        FormSection {
            TextFieldRow(draft.name, { draft = draft.copy(name = it) }, stringResource(R.string.account_name), autoFocus = draft.name.isEmpty(), placeholder = stringResource(R.string.budget_name_hint))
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
            PlanStepper(
                stringResource(R.string.budget_alert, draft.alertPercent),
                { draft = draft.copy(alertPercent = (draft.alertPercent - 5).coerceAtLeast(10)) },
                { draft = draft.copy(alertPercent = (draft.alertPercent + 5).coerceAtMost(100)) },
            )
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
        FormSection { PlanActionRow(stringResource(R.string.budget_delete), Glyphs.Trash, tint = HamyonTheme.colors.expense) { confirmDelete = true } }
    }
    problem?.let { MessageDialog(stringResource(it), { problem = null }, title = stringResource(R.string.check_budget)) }
    if (confirmDelete) DeleteDialog(
        stringResource(R.string.budget_delete_title, existing.name), stringResource(R.string.budget_delete_message),
        onConfirm = { container.store.deleteBudget(existing.id); onBack(); onBack() }, onDismiss = { confirmDelete = false },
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
    val add = { if (container.entitlements.canAdd(PlusFeature.Payments, book)) nav.openRoute("plannedForm?id=") else nav.paywall("Payments") }
    val active = book.planned.mapNotNull { p -> book.nextDate(p)?.let { p to it } }.sortedBy { it.second }
    val finished = book.planned.filter { book.nextDate(it) == null }
    val dueIds = book.duePayments().map { it.id }.toSet()
    var deleting by remember { mutableStateOf<PlannedPayment?>(null) }
    deleting?.let { payment ->
        DeleteDialog(
            stringResource(R.string.planned_delete_title, payment.name), stringResource(R.string.planned_delete_message),
            onConfirm = { container.store.deletePlanned(payment.id) }, onDismiss = { deleting = null },
        )
    }
    fun record(id: Id) { container.store.confirmPlanned(id); container.inbox.dismiss(com.azizov.hamyon.logic.NoticeTarget.Payment(id)) }
    fun skip(id: Id) { container.store.skipPlanned(id); container.inbox.dismiss(com.azizov.hamyon.logic.NoticeTarget.Payment(id)) }
    PlanList(stringResource(R.string.planned_title), onBack, add, stringResource(R.string.planned_new)) {
        if (book.planned.isEmpty()) item {
            Card(Modifier.fillMaxWidth()) {
                EmptyHint(
                    stringResource(R.string.planned_empty_title), stringResource(R.string.planned_empty_message), "calendar.badge.plus",
                    actionTitle = stringResource(R.string.planned_add), action = add,
                )
            }
        }
        if (active.isNotEmpty()) {
            item {
                val end = Instant.now().dateOnlyMonthEnd()
                val total = book.planned.filter { it.type == RecordType.Expense }.sumOf { p ->
                    book.occurrences(p, DateRange(Instant.now().startOfDay, end)).size.toLong() * book.toBase(p.amount, book.currencyOf(p.accountID))
                }
                Column {
                    Card(Modifier.fillMaxWidth()) { PlanAmountLine(stringResource(R.string.planned_month_total), total, c.expense) }
                    GuideTipSlot(GuideTip.Planned) { tip -> Card(Modifier.fillMaxWidth().padding(top = 10.dp)) { tip() } }
                }
            }
            item { PlanHeader(stringResource(R.string.planned_upcoming)) }
            item {
                PlanCard(68.dp) {
                    active.forEach { (payment, date) ->
                        key(payment.id) {
                            SwipeActionRow(
                                leading = listOf(
                                    SwipeAction(stringResource(R.string.planned_record), Glyphs.Check, c.income) { record(payment.id) },
                                    SwipeAction(stringResource(R.string.planned_skip), Glyphs.Skip, c.loan) { skip(payment.id) },
                                ),
                                trailing = listOf(deleteSwipe { deleting = payment }),
                            ) {
                                WithMenu(
                                    listOf(
                                        MenuEntry(stringResource(R.string.planned_record_now), Glyphs.Check) { record(payment.id) },
                                        MenuEntry(stringResource(R.string.planned_skip_once), Glyphs.Skip) { skip(payment.id) },
                                    ),
                                    onClick = { nav.openRoute("plannedForm?id=${payment.id}") },
                                ) {
                                    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        PlannedRow(payment, date, book)
                                        if (payment.id in dueIds) {
                                            // Крупным шрифтом две кнопки в ряд ломают слова: тогда они друг под другом.
                                            val stacked = androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.15f
                                            androidx.compose.foundation.layout.FlowRow(
                                                Modifier.padding(bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp), maxItemsInEachRow = if (stacked) 1 else 2,
                                            ) {
                                                PlanButton(stringResource(R.string.planned_record), Glyphs.Check, true, Modifier.weight(1f)) { record(payment.id) }
                                                PlanButton(stringResource(R.string.planned_skip), Glyphs.Skip, false, Modifier.weight(1f)) { skip(payment.id) }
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
        if (finished.isNotEmpty()) {
            item { PlanHeader(stringResource(R.string.planned_finished)) }
            item {
                PlanCard {
                    finished.forEach { p ->
                        key(p.id) {
                            SwipeActionRow(trailing = listOf(deleteSwipe { deleting = p })) {
                                Row(
                                    Modifier.fillMaxWidth().clickable { nav.openRoute("plannedForm?id=${p.id}") }.heightIn(min = 52.dp).padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(p.name, Modifier.weight(1f), color = c.note)
                                    DirectedMoney(p.amount, book.currencyOf(p.accountID), p.type)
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
    var draft by remember { mutableStateOf(existing) }
    var amountText by remember { mutableStateOf(Money.editable(draft.amount)) }
    var hasEnd by remember { mutableStateOf(draft.endDate != null) }
    var pickCategory by remember { mutableStateOf(false) }
    var pickLabels by remember { mutableStateOf(false) }
    var problem by remember { mutableStateOf<Int?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    val unitName = stringResource(when (draft.repeatUnit) { RepeatUnit.Day -> R.string.unit_day; RepeatUnit.Week -> R.string.unit_week; RepeatUnit.Month -> R.string.unit_month; else -> R.string.unit_year })

    fun save() {
        val name = draft.name.trim()
        if (name.isEmpty()) { problem = R.string.err_name; return }
        val amount = Money.parse(amountText)?.takeIf { it > 0 } ?: run { problem = R.string.err_amount; return }
        if (book.account(draft.accountID) == null) { problem = R.string.err_account; return }
        if (draft.type == RecordType.Transfer && (draft.toAccountID == null || draft.toAccountID == draft.accountID)) { problem = R.string.err_other_account; return }
        if (draft.type != RecordType.Transfer && book.category(draft.categoryID) == null) { problem = R.string.err_category; return }
        var p = draft.copy(name = name, amount = amount)
        p = p.copy(endDate = if (hasEnd && p.repeatUnit != RepeatUnit.None) p.endDate ?: Instant.now() else null)
        p = if (p.type == RecordType.Transfer) p.copy(categoryID = null) else p.copy(toAccountID = null)
        // Записи, внесённые сами или отменённые, пока форма открыта, остаются как есть.
        container.store.current.planned.firstOrNull { it.id == existing.id }?.let { p = p.copy(handled = it.handled) }
        container.store.save(p)
        onBack()
    }

    FormScreen(stringResource(R.string.planned_edit), onBack, isNew = false, dirty = changed(draft, amountText, hasEnd), onSave = ::save) {
        FormSection {
            SegmentedChoice(
                RecordType.entries.map { it to recordTypeTitle(it) }, draft.type, { draft = draft.copy(type = it) }, Modifier.padding(vertical = 10.dp),
            )
            TextFieldRow(draft.name, { draft = draft.copy(name = it) }, stringResource(R.string.account_name), autoFocus = draft.name.isEmpty(), placeholder = stringResource(R.string.planned_name_hint))
            OutlinedAmountField(amountText, { amountText = Money.sanitize(it) }, recordTint(draft.type), stringResource(R.string.amount), Modifier.padding(vertical = 6.dp))
        }
        FormSection {
            DropdownRow(stringResource(R.string.account), book.account(draft.accountID)?.name ?: stringResource(R.string.choose), book.sortedAccounts().map { it.id to it.name }, { draft = draft.copy(accountID = it) })
            if (draft.type == RecordType.Transfer) {
                DropdownRow(stringResource(R.string.to_account), book.account(draft.toAccountID)?.name ?: stringResource(R.string.choose), book.sortedAccounts().filter { it.id != draft.accountID }.map { it.id to it.name }, { draft = draft.copy(toAccountID = it) })
            } else {
                val category = book.category(draft.categoryID)
                PickerRow(
                    stringResource(R.string.category), category?.name ?: stringResource(R.string.choose),
                    icon = { IconBadge(category?.icon ?: "square.grid.2x2", category?.let { tagColor(it.color) } ?: HamyonTheme.colors.accent, 30.dp) },
                ) { pickCategory = true }
            }
            TextFieldRow(draft.payee, { draft = draft.copy(payee = it) }, stringResource(R.string.payee_hint))
        }
        FormSection(title = stringResource(R.string.planned_schedule)) {
            DateRow(stringResource(R.string.planned_first), draft.startDate) { draft = draft.copy(startDate = it) }
            DropdownRow(stringResource(R.string.planned_repeat), repeatTitle(draft.repeatUnit), RepeatUnit.entries.map { it to repeatTitle(it) }, { draft = draft.copy(repeatUnit = it) })
            if (draft.repeatUnit != RepeatUnit.None) {
                PlanStepper(
                    stringResource(R.string.planned_every, draft.repeatEvery, unitName),
                    { draft = draft.copy(repeatEvery = (draft.repeatEvery - 1).coerceAtLeast(1)) },
                    { draft = draft.copy(repeatEvery = (draft.repeatEvery + 1).coerceAtMost(36)) },
                )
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
        val current = book.planned.firstOrNull { it.id == existing.id }
        val last = current?.let { book.lastHandled(it) }
        if (current != null && last != null) {
            val day = com.azizov.hamyon.ui.format.formatDate("dMMMM").format(AppCalendar.current.at(last.first))
            FormSection {
                PlanActionRow(stringResource(if (last.second == null) R.string.planned_undo_skip else R.string.planned_undo_record, day), Glyphs.Undo) {
                    container.store.undoLastPlanned(existing.id)
                }
            }
            val footer = stringResource(if (last.second == null) R.string.planned_undo_footer else R.string.planned_undo_footer_record)
            FooterText(if (current.autoConfirm) footer + " " + stringResource(R.string.planned_undo_footer_auto) else footer)
        }
        FormSection { PlanActionRow(stringResource(R.string.planned_delete), Glyphs.Trash, tint = HamyonTheme.colors.expense) { confirmDelete = true } }
    }
    if (pickCategory) CategoryPickerDialog(if (draft.type == RecordType.Income) CategoryKind.Income else CategoryKind.Expense, draft.categoryID, { draft = draft.copy(categoryID = it); pickCategory = false }, { pickCategory = false })
    if (pickLabels) LabelPickerDialog(draft.labelIDs, { draft = draft.copy(labelIDs = it) }, { pickLabels = false })
    problem?.let { MessageDialog(stringResource(it), { problem = null }, title = stringResource(R.string.check_payment)) }
    if (confirmDelete) DeleteDialog(
        stringResource(R.string.planned_delete_title, existing.name), stringResource(R.string.planned_delete_message),
        onConfirm = { container.store.deletePlanned(existing.id); onBack() }, onDismiss = { confirmDelete = false },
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
    // Что сделали только что («Записано»): показывается перед возвратом к уведомлениям.
    var done by remember { mutableStateOf<Int?>(null) }
    if (done != null) androidx.compose.runtime.LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(900)
        onBack()
        nav.openRoute("notifications")
    }
    PlanList(stringResource(R.string.payment_screen_title), onBack) {
        item {
            Card(Modifier.fillMaxWidth()) {
                val shown = done
                if (shown != null) {
                    Column(Modifier.fillMaxWidth().padding(vertical = 30.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Glyphs.CheckedCircle, contentDescription = null, tint = c.income, modifier = Modifier.size(52.dp))
                        Text(stringResource(shown), fontWeight = FontWeight.SemiBold)
                    }
                } else if (payment != null && date != null) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        PlannedRow(payment, date, book)
                        Text(stringResource(if (payment.autoConfirm) R.string.payment_hint_auto else R.string.payment_hint_manual), fontSize = HamyonType.Label, color = c.note)
                        PlanButton(stringResource(R.string.planned_record), Glyphs.Check, true, Modifier.fillMaxWidth()) {
                            container.store.confirmPlanned(payment.id); container.inbox.dismiss(com.azizov.hamyon.logic.NoticeTarget.Payment(payment.id))
                            done = R.string.payment_recorded
                        }
                        PlanButton(stringResource(R.string.planned_skip), Glyphs.Skip, false, Modifier.fillMaxWidth()) {
                            container.store.skipPlanned(payment.id); container.inbox.dismiss(com.azizov.hamyon.logic.NoticeTarget.Payment(payment.id))
                            done = R.string.payment_skipped
                        }
                        TextButton(onClick = { nav.openRoute("plannedForm?id=${payment.id}") }, Modifier.fillMaxWidth()) {
                            Icon(Glyphs.Pencil, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.payment_edit))
                        }
                    }
                } else {
                    EmptyHint(stringResource(R.string.payment_done_title), stringResource(R.string.payment_done_message), "checkmark.circle")
                }
            }
        }
    }
}
