package com.azizov.hamyon.ui.screens

import com.azizov.hamyon.system.rememberTurnOnReminders
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.azizov.hamyon.logic.AppCalendar
import com.azizov.hamyon.logic.Book
import com.azizov.hamyon.logic.Budget
import com.azizov.hamyon.logic.BudgetAdvice
import com.azizov.hamyon.logic.BudgetPeriod
import com.azizov.hamyon.logic.CategoryKind
import com.azizov.hamyon.logic.Debt
import com.azizov.hamyon.logic.DebtDirection
import com.azizov.hamyon.logic.Goal
import com.azizov.hamyon.logic.Id
import com.azizov.hamyon.logic.Loan
import com.azizov.hamyon.logic.LoanMath
import com.azizov.hamyon.logic.LoanScheme
import com.azizov.hamyon.logic.Money
import com.azizov.hamyon.logic.PlannedPayment
import com.azizov.hamyon.logic.RecordType
import com.azizov.hamyon.logic.RepeatUnit
import com.azizov.hamyon.logic.account
import com.azizov.hamyon.logic.allLoans
import com.azizov.hamyon.logic.category
import com.azizov.hamyon.logic.currencyOf
import com.azizov.hamyon.logic.label
import com.azizov.hamyon.logic.monthlyNeeded
import com.azizov.hamyon.logic.sortedAccounts
import com.azizov.hamyon.logic.typicalSpending
import com.azizov.hamyon.ui.LocalContainer
import com.azizov.hamyon.ui.components.FooterText
import com.azizov.hamyon.ui.bookState
import com.azizov.hamyon.ui.components.AccountBadge
import com.azizov.hamyon.ui.components.ColorChoice
import com.azizov.hamyon.ui.components.DateRow
import com.azizov.hamyon.ui.components.DropdownRow
import com.azizov.hamyon.ui.components.FormSection
import com.azizov.hamyon.ui.components.IconChoice
import com.azizov.hamyon.ui.components.PickerRow
import com.azizov.hamyon.ui.components.PillSegments
import com.azizov.hamyon.ui.components.TextFieldRow
import com.azizov.hamyon.ui.components.ToggleRow
import com.azizov.hamyon.ui.components.recordTypeTitle
import com.azizov.hamyon.ui.format.Glyphs
import com.azizov.hamyon.ui.format.LocalMoneyFormat
import com.azizov.hamyon.ui.theme.HamyonTheme
import com.azizov.hamyon.ui.theme.tagColor
import java.math.BigDecimal
import java.time.Instant
import java.time.temporal.ChronoUnit
import com.azizov.hamyon.ui.theme.HamyonType

// Пошаговое создание в разделе «Планы». Исправление уже созданного — прежние формы на одном экране.

private fun minor(text: String): Long? = Money.parse(text)?.takeIf { it > 0 }

/** Сдвиг даты на месяцы, недели или дни общим календарём. */
private fun shift(date: Instant, amount: Long, unit: ChronoUnit): Instant = AppCalendar.current.plus(date, amount, unit)

// MARK: Бюджет

@Composable
fun BudgetWizard(onClose: () -> Unit) {
    val container = LocalContainer.current
    val book by bookState()
    val fmt = LocalMoneyFormat.current
    var draft by remember { mutableStateOf(Budget(name = "", amount = 0, color = book.budgets.size)) }
    var amountText by remember { mutableStateOf("") }
    var typedName by remember { mutableStateOf<String?>(null) }
    var pickAccounts by remember { mutableStateOf(false) }
    var pickLabels by remember { mutableStateOf(false) }

    val chosen = draft.categoryIDs.mapNotNull { book.category(it) }
    val allTitle = stringResource(R.string.wz_budget_all)
    // Название подставляется из выбранных категорий, пока его не набрали руками.
    val name = typedName ?: if (chosen.isEmpty()) allTitle else {
        val top = chosen.filter { it.parentID == null || it.parentID !in draft.categoryIDs }.map { it.name }
        if (top.size <= 2) top.joinToString(", ") else top.take(2).joinToString(", ") + " +${top.size - 2}"
    }
    val icons = chosen.filter { it.parentID == null || it.parentID !in draft.categoryIDs }.map { it.icon to it.color }
    // Выбрано всегда что-то одно. Повторное нажатие снимает: подкатегория возвращает всю категорию, категория — все расходы.
    fun pick(id: Id) {
        val again = draft.categoryIDs.singleOrNull() == id
        draft = draft.copy(categoryIDs = if (again) listOfNotNull(book.category(id)?.parentID) else listOf(id))
    }
    fun once() = draft.period == BudgetPeriod.Once

    WizardScreen(
        stringResource(R.string.budget_new), stringResource(R.string.budget_edit), count = 3,
        dirty = com.azizov.hamyon.ui.components.changed(draft, amountText, typedName),
        onClose = onClose, problemTitle = stringResource(R.string.check_budget),
        problem = { step ->
            when {
                step == 1 && minor(amountText) == null -> R.string.err_limit
                step == 1 && once() && (draft.end ?: Instant.now()) < (draft.start ?: Instant.now()) -> R.string.err_end_before_start
                step == 2 && name.isBlank() -> R.string.err_name
                else -> null
            }
        },
        onSave = {
            var b = draft.copy(name = name.trim(), amount = minor(amountText) ?: 0)
            if (b.period == BudgetPeriod.Once) b = b.copy(start = b.start ?: Instant.now(), end = b.end ?: Instant.now())
            container.store.save(b)
            onClose()
        },
    ) { step ->
        when (step) {
            0 -> StepScroll {
                Question(stringResource(R.string.wz_budget_what), stringResource(R.string.wz_budget_many))
                CategoryTiles(book, CategoryKind.Expense, draft.categoryIDs, ::pick, onCreated = ::pick, lockSubcategories = false)
            }
            1 -> {
                SummaryBar(name, icons)
                PillSegments(BudgetPeriod.entries.map { budgetPeriodTitle(it) }, draft.period.ordinal) { draft = draft.copy(period = BudgetPeriod.entries[it]) }
                if (once()) FormSection {
                    DateRow(stringResource(R.string.budget_from), draft.start ?: Instant.now()) { draft = draft.copy(start = it) }
                    DateRow(stringResource(R.string.budget_to), draft.end ?: Instant.now()) { draft = draft.copy(end = it) }
                }
                val typical = if (draft.period == BudgetPeriod.Month) book.typicalSpending(draft.categoryIDs, draft.accountIDs, draft.labelIDs) else null
                BigAmount(amountText, book.baseCurrency, { amountText = it }) {
                    if (typical != null) Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Glyphs.Bulb, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                        Text(stringResource(R.string.budget_typical_hint, fmt.money(typical, book.baseCurrency)), Modifier.weight(1f, fill = false), fontSize = HamyonType.Label, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        TextButton(onClick = { amountText = Money.editable(BudgetAdvice.roundedUp(typical)) }) { Text(stringResource(R.string.budget_typical_apply), fontWeight = FontWeight.SemiBold) }
                    }
                }
            }
            else -> {
                val per = stringResource(
                    when (draft.period) {
                        BudgetPeriod.Week -> R.string.wz_per_week
                        BudgetPeriod.Month -> R.string.wz_per_month
                        BudgetPeriod.Year -> R.string.wz_per_year
                        BudgetPeriod.Once -> R.string.wz_once
                    },
                )
                SummaryBar(fmt.money(minor(amountText) ?: 0, book.baseCurrency), icons, per)
                StepScroll {
                    Question(stringResource(R.string.wz_check))
                    TextFieldRow(name, { typedName = it }, stringResource(R.string.account_name))
                    FormSection {
                        StepperRow(
                            stringResource(R.string.budget_alert, draft.alertPercent),
                            { draft = draft.copy(alertPercent = (draft.alertPercent - 5).coerceAtLeast(10)) },
                            { draft = draft.copy(alertPercent = (draft.alertPercent + 5).coerceAtMost(100)) },
                        )
                        PickerRow(
                            stringResource(R.string.filter_accounts),
                            draft.accountIDs.mapNotNull { book.account(it)?.name }.joinToString(", ").ifEmpty { stringResource(R.string.wz_accounts_all) },
                        ) { pickAccounts = true }
                        if (book.labels.isNotEmpty()) PickerRow(
                            stringResource(R.string.filter_labels),
                            draft.labelIDs.mapNotNull { book.label(it)?.name }.joinToString(", ").ifEmpty { stringResource(R.string.wz_labels_any) },
                        ) { pickLabels = true }
                    }
                    ColorChoice(draft.color) { draft = draft.copy(color = it) }
                }
            }
        }
    }

    fun toggle(list: List<Id>, id: Id) = if (id in list) list - id else list + id
    if (pickAccounts) CheckSheet(stringResource(R.string.filter_accounts), stringResource(R.string.budget_accounts_footer), { pickAccounts = false }) {
        book.sortedAccounts().forEach { account ->
            CheckRow(account.name, null, tagColor(account.color), account.id in draft.accountIDs, false, badge = { AccountBadge(account, 28.dp) }) { draft = draft.copy(accountIDs = toggle(draft.accountIDs, account.id)) }
        }
    }
    if (pickLabels) CheckSheet(stringResource(R.string.filter_labels), null, { pickLabels = false }) {
        book.labels.forEach { label -> CheckRow(label.name, "tag", tagColor(label.color), label.id in draft.labelIDs, false) { draft = draft.copy(labelIDs = toggle(draft.labelIDs, label.id)) } }
    }
}

@Composable
private fun StepperRow(title: String, onMinus: () -> Unit, onPlus: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
        Text(title, Modifier.weight(1f))
        TextButton(onClick = onMinus) { Icon(Glyphs.Minus, contentDescription = null) }
        TextButton(onClick = onPlus) { Icon(Glyphs.Plus, contentDescription = stringResource(R.string.add)) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CheckSheet(title: String, footer: String?, onDismiss: () -> Unit, rows: @Composable () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = HamyonTheme.colors.top) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp)) {
            Text(title, fontSize = HamyonType.Title, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 8.dp))
            rows()
            if (footer != null) Text(footer, fontSize = HamyonType.Label, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
        }
    }
}

// MARK: Плановый платёж

private enum class PayStep { Amount, Category, From, To, When }

@Composable
fun PlannedWizard(onClose: () -> Unit) {
    val container = LocalContainer.current
    val turnOnReminders = rememberTurnOnReminders()
    val book by bookState()
    val fmt = LocalMoneyFormat.current
    var draft by remember {
        mutableStateOf(
            PlannedPayment(name = "", amount = 0, accountID = book.sortedAccounts().firstOrNull()?.id ?: java.util.UUID.randomUUID(), startDate = Instant.now(), remind = true),
        )
    }
    var amountText by remember { mutableStateOf("") }
    var typedName by remember { mutableStateOf<String?>(null) }
    var more by remember { mutableStateOf(false) }
    var pickLabels by remember { mutableStateOf(false) }

    // Порядок как в новой записи: у дохода сначала счёт.
    val steps = when (draft.type) {
        RecordType.Expense -> listOf(PayStep.Amount, PayStep.Category, PayStep.From, PayStep.When)
        RecordType.Income -> listOf(PayStep.Amount, PayStep.From, PayStep.Category, PayStep.When)
        RecordType.Transfer -> listOf(PayStep.Amount, PayStep.From, PayStep.To, PayStep.When)
    }
    val category = book.category(draft.categoryID)
    val transferTitle = recordTypeTitle(RecordType.Transfer)
    val name = typedName ?: if (draft.type == RecordType.Transfer) transferTitle else category?.name.orEmpty()
    val currency = book.currencyOf(draft.accountID)
    fun setType(type: RecordType) { draft = draft.copy(type = type, categoryID = null, toAccountID = null) }

    WizardScreen(
        stringResource(R.string.planned_new), recordTypeTitle(draft.type), count = steps.size,
        dirty = com.azizov.hamyon.ui.components.changed(draft, amountText, typedName),
        onClose = onClose, problemTitle = stringResource(R.string.check_payment),
        problem = { step ->
            when (steps[step]) {
                PayStep.Amount -> if (minor(amountText) == null) R.string.err_amount else null
                PayStep.Category -> if (category == null) R.string.err_category else null
                PayStep.From -> if (book.account(draft.accountID) == null) R.string.err_account else null
                PayStep.To -> if (draft.toAccountID == null || draft.toAccountID == draft.accountID) R.string.err_other_account else null
                PayStep.When -> if (name.isBlank()) R.string.err_name else null
            }
        },
        onSave = {
            var p = draft.copy(name = name.trim(), amount = minor(amountText) ?: 0)
            if (p.repeatUnit == RepeatUnit.None) p = p.copy(endDate = null)
            p = if (p.type == RecordType.Transfer) p.copy(categoryID = null) else p.copy(toAccountID = null)
            container.store.save(p)
            onClose()
        },
    ) { step ->
        val shown = steps[step]
        val money = fmt.money(minor(amountText) ?: 0, currency)
        val summaryIcons = category?.let { listOf(it.icon to it.color) }.orEmpty()
        if (shown != PayStep.Amount) SummaryBar(money, summaryIcons, category?.name.orEmpty())
        when (shown) {
            PayStep.Amount -> {
                PillSegments(RecordType.entries.map { recordTypeTitle(it) }, draft.type.ordinal) { setType(RecordType.entries[it]) }
                BigAmount(amountText, currency, { amountText = it })
            }
            PayStep.Category -> StepScroll {
                Question(stringResource(R.string.category))
                val pick: (Id) -> Unit = { draft = draft.copy(categoryID = it) }
                val kind = if (draft.type == RecordType.Income) CategoryKind.Income else CategoryKind.Expense
                CategoryTiles(book, kind, listOfNotNull(draft.categoryID), pick, onCreated = pick)
            }
            PayStep.From -> StepScroll {
                Question(stringResource(if (draft.type == RecordType.Income) R.string.wz_receive_to else R.string.wz_pay_from))
                AccountTiles(book, draft.accountID) { draft = draft.copy(accountID = it) }
            }
            PayStep.To -> StepScroll {
                Question(stringResource(R.string.wizard_where))
                AccountTiles(book, draft.toAccountID, draft.accountID) { draft = draft.copy(toAccountID = it) }
            }
            PayStep.When -> StepScroll {
                Question(stringResource(R.string.wz_how_often))
                val units = listOf(RepeatUnit.Month, RepeatUnit.Week, RepeatUnit.Year, RepeatUnit.None)
                Chips(
                    listOf(R.string.wz_every_month, R.string.wz_week, R.string.wz_year, R.string.wz_one_time).map { stringResource(it) },
                    if (draft.repeatEvery == 1) units.indexOf(draft.repeatUnit) else -1,
                ) { draft = draft.copy(repeatUnit = units[it], repeatEvery = 1) }
                FormSection { DateRow(stringResource(R.string.planned_first), draft.startDate) { draft = draft.copy(startDate = it) } }
                TextFieldRow(name, { typedName = it }, stringResource(R.string.account_name))
                FormSection {
                    ToggleRow(stringResource(R.string.wz_auto), draft.autoConfirm, { draft = draft.copy(autoConfirm = it) })
                    ToggleRow(stringResource(R.string.wz_remind), draft.remind, { draft = draft.copy(remind = it); if (it) turnOnReminders { s -> s.copy(remindPayments = true) } })
                    PickerRow(stringResource(R.string.details), "", expanded = more) { more = !more }
                    if (more) {
                        DropdownRow(stringResource(R.string.planned_repeat), repeatTitle(draft.repeatUnit), RepeatUnit.entries.map { it to repeatTitle(it) }, { draft = draft.copy(repeatUnit = it) })
                        if (draft.repeatUnit != RepeatUnit.None) {
                            val unit = stringResource(when (draft.repeatUnit) { RepeatUnit.Day -> R.string.unit_day; RepeatUnit.Week -> R.string.unit_week; RepeatUnit.Month -> R.string.unit_month; else -> R.string.unit_year })
                            StepperRow(
                                stringResource(R.string.planned_every, draft.repeatEvery, unit),
                                { draft = draft.copy(repeatEvery = (draft.repeatEvery - 1).coerceAtLeast(1)) },
                                { draft = draft.copy(repeatEvery = (draft.repeatEvery + 1).coerceAtMost(36)) },
                            )
                            ToggleRow(stringResource(R.string.planned_has_end), draft.endDate != null, { draft = draft.copy(endDate = if (it) shift(draft.startDate, 12, ChronoUnit.MONTHS) else null) })
                            draft.endDate?.let { end -> DateRow(stringResource(R.string.planned_last_not_later), end) { draft = draft.copy(endDate = it) } }
                        }
                        if (draft.remind) {
                            ToggleRow(stringResource(R.string.planned_remind_before), draft.remindsDayBefore, { draft = draft.copy(remindDayBefore = it) })
                            ToggleRow(stringResource(R.string.planned_remind_day), draft.remindsOnDay, { draft = draft.copy(remindOnDay = it) })
                            ReminderTimeRow(draft.reminderMinutes) { draft = draft.copy(remindMinutes = it) }
                        }
                        TextFieldRow(draft.payee, { draft = draft.copy(payee = it) }, stringResource(R.string.payee_hint))
                        TextFieldRow(draft.note, { draft = draft.copy(note = it) }, stringResource(R.string.note_hint), singleLine = false)
                        PickerRow(stringResource(R.string.labels), draft.labelIDs.mapNotNull { book.label(it)?.name }.joinToString(", ").ifEmpty { stringResource(R.string.labels_none) }) { pickLabels = true }
                    }
                }
            }
        }
    }
    if (pickLabels) LabelPickerDialog(draft.labelIDs, { draft = draft.copy(labelIDs = it) }, { pickLabels = false })
}

// MARK: Цель

private class Preset(val title: Int, val icon: String, val color: Int, val name: Int? = title)

private val goalPresets = listOf(
    Preset(R.string.wz_goal_vacation, "airplane", 2), Preset(R.string.wz_goal_phone, "iphone", 3), Preset(R.string.wz_goal_car, "car.fill", 4),
    Preset(R.string.wz_goal_repair, "wrench.and.screwdriver.fill", 1), Preset(R.string.wz_goal_wedding, "heart.fill", 5), Preset(R.string.wz_goal_cushion, "leaf.fill", 0),
    Preset(R.string.wz_goal_study, "graduationcap.fill", 6), Preset(R.string.wz_goal_home, "house.fill", 9), Preset(R.string.wz_own_goal, "star.fill", 7, name = null),
)

@Composable
private fun PresetTiles(presets: List<Preset>, selected: Int, onPick: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        presets.indices.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { i ->
                    val preset = presets[i]
                    Tile(preset.icon, tagColor(preset.color), stringResource(preset.title), i == selected, Modifier.weight(1f)) { onPick(i) }
                }
            }
        }
    }
}

@Composable
fun GoalWizard(onClose: () -> Unit) {
    val container = LocalContainer.current
    val book by bookState()
    val fmt = LocalMoneyFormat.current
    var draft by remember { mutableStateOf(Goal(name = "", target = 0, color = book.goals.size)) }
    var targetText by remember { mutableStateOf("") }
    var savedText by remember { mutableStateOf("") }
    var preset by remember { mutableIntStateOf(-1) }
    var editingSaved by remember { mutableStateOf(false) }
    // Срок в месяцах: -1 — без срока, 0 — своя дата.
    var months by remember { mutableIntStateOf(6) }
    var date by remember { mutableStateOf(shift(Instant.now(), 6, ChronoUnit.MONTHS)) }
    var more by remember { mutableStateOf(false) }
    val names = goalPresets.map { p -> p.name?.let { stringResource(it) }.orEmpty() }
    val target = minor(targetText) ?: 0L
    val saved = minor(savedText) ?: 0L
    fun withAmounts() = draft.copy(name = draft.name.trim(), target = target, saved = saved, desiredDate = if (months < 0) null else date)

    WizardScreen(
        stringResource(R.string.goal_new), stringResource(R.string.goal_edit), count = 3,
        dirty = com.azizov.hamyon.ui.components.changed(draft, targetText, savedText, months, date),
        onClose = onClose, problemTitle = stringResource(R.string.check_goal),
        problem = { step ->
            when {
                step == 0 && draft.name.isBlank() -> R.string.err_name
                step == 1 && target <= 0 -> R.string.err_goal_target
                else -> null
            }
        },
        onSave = { container.store.save(withAmounts()); onClose() },
    ) { step ->
        val icons = listOf(draft.icon to draft.color)
        when (step) {
            0 -> StepScroll {
                Question(stringResource(R.string.wz_goal_what))
                PresetTiles(goalPresets, preset) { i ->
                    preset = i
                    draft = draft.copy(icon = goalPresets[i].icon, color = goalPresets[i].color, name = names[i])
                }
                TextFieldRow(draft.name, { draft = draft.copy(name = it) }, stringResource(R.string.account_name), placeholder = stringResource(R.string.goal_name_hint))
            }
            1 -> {
                SummaryBar(draft.name, icons)
                Question(stringResource(if (editingSaved) R.string.wz_goal_already else R.string.wz_goal_how_much))
                BigAmount(if (editingSaved) savedText else targetText, book.baseCurrency, { if (editingSaved) savedText = it else targetText = it }) {
                    val other = if (editingSaved) stringResource(R.string.wz_goal_back_to_target, fmt.money(target, book.baseCurrency))
                    else if (saved > 0) stringResource(R.string.goal_already_saved) + ": " + fmt.money(saved, book.baseCurrency)
                    else stringResource(R.string.wz_goal_has_some)
                    Column(Modifier.padding(top = 10.dp)) { Chips(listOf(other), -1) { editingSaved = !editingSaved } }
                }
            }
            else -> {
                SummaryBar(fmt.money(target, book.baseCurrency), icons, draft.name)
                StepScroll {
                    Question(stringResource(R.string.wz_goal_when))
                    val options = listOf(3, 6, 12, -1)
                    Chips(
                        listOf(R.string.wz_3_months, R.string.wz_6_months, R.string.wz_year, R.string.wz_no_date).map { stringResource(it) },
                        options.indexOf(months),
                    ) {
                        months = options[it]
                        if (months > 0) date = shift(Instant.now(), months.toLong(), ChronoUnit.MONTHS)
                    }
                    if (months >= 0) FormSection { DateRow(stringResource(R.string.wz_save_by), date) { date = it; months = 0 } }
                    monthlyNeeded(withAmounts())?.let {
                        ResultCard(stringResource(R.string.wz_put_aside), "≈ " + fmt.money(it, book.baseCurrency), stringResource(R.string.wz_left_to_save, fmt.money(target - saved, book.baseCurrency)))
                    }
                    FormSection {
                        PickerRow(stringResource(R.string.wz_color_note), "", expanded = more) { more = !more }
                        if (more) {
                            ColorChoice(draft.color) { draft = draft.copy(color = it) }
                            IconChoice(draft.icon, tagColor(draft.color)) { draft = draft.copy(icon = it) }
                            TextFieldRow(draft.note, { draft = draft.copy(note = it) }, stringResource(R.string.goal_note), singleLine = false)
                        }
                    }
                }
            }
        }
    }
}

// MARK: Долг

@Composable
fun DebtWizard(onClose: () -> Unit) {
    val container = LocalContainer.current
    val book by bookState()
    val fmt = LocalMoneyFormat.current
    var draft by remember {
        mutableStateOf(Debt(direction = DebtDirection.Lent, person = "", accountID = book.sortedAccounts().firstOrNull()?.id ?: java.util.UUID.randomUUID(), amount = 0, date = Instant.now()))
    }
    var amountText by remember { mutableStateOf("") }
    // Срок: 0 — неделя, 1 — месяц, 2 — своя дата, 3 — без срока. Неделя и месяц считаются от даты долга.
    var due by remember { mutableIntStateOf(1) }
    var customDue by remember { mutableStateOf(shift(Instant.now(), 1, ChronoUnit.MONTHS)) }
    val lent = draft.direction == DebtDirection.Lent
    val money = fmt.money(minor(amountText) ?: 0, book.currencyOf(draft.accountID))
    fun dueDate(): Instant? = when (due) {
        0 -> shift(draft.date, 1, ChronoUnit.WEEKS)
        1 -> shift(draft.date, 1, ChronoUnit.MONTHS)
        2 -> customDue
        else -> null
    }

    WizardScreen(
        stringResource(R.string.debt_new), stringResource(R.string.debt_edit), count = 3,
        dirty = com.azizov.hamyon.ui.components.changed(draft, amountText, due, customDue),
        onClose = onClose, problemTitle = stringResource(R.string.check_debt),
        problem = { step ->
            when {
                step == 0 && minor(amountText) == null -> R.string.err_debt_amount
                step == 1 && draft.person.isBlank() -> R.string.err_debt_person
                step == 2 && book.account(draft.accountID) == null -> R.string.err_account
                else -> null
            }
        },
        onSave = {
            container.store.save(draft.copy(person = draft.person.trim(), amount = minor(amountText) ?: 0, dueDate = dueDate()))
            onClose()
        },
    ) { step ->
        when (step) {
            0 -> {
                PillSegments(listOf(stringResource(R.string.wz_i_lent), stringResource(R.string.wz_i_borrowed)), draft.direction.ordinal) { draft = draft.copy(direction = DebtDirection.entries[it]) }
                BigAmount(amountText, book.currencyOf(draft.accountID), { amountText = it }, HamyonTheme.colors.loan)
            }
            1 -> {
                SummaryBar(money, note = stringResource(if (lent) R.string.wz_lent_short else R.string.wz_borrowed_short))
                StepScroll {
                    Question(stringResource(if (lent) R.string.wz_to_whom else R.string.wz_from_whom))
                    TextFieldRow(draft.person, { draft = draft.copy(person = it) }, stringResource(R.string.wz_name), placeholder = stringResource(R.string.debt_person_hint), autoFocus = draft.person.isEmpty())
                    val people = book.debts.sortedByDescending { it.date }.map { it.person }.distinct().take(8)
                    if (people.isNotEmpty()) {
                        Text(stringResource(R.string.wz_used_before), fontSize = HamyonType.Label, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Chips(people, people.indexOf(draft.person)) { draft = draft.copy(person = people[it]) }
                    }
                }
            }
            else -> {
                SummaryBar(money, note = "→ " + draft.person.trim())
                StepScroll {
                    Question(stringResource(if (lent) R.string.wz_from_account_q else R.string.wz_to_account_q))
                    AccountTiles(book, draft.accountID) { draft = draft.copy(accountID = it) }
                    Text(stringResource(R.string.debt_return_by), fontSize = HamyonType.Label, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Chips(listOf(R.string.wz_week_due, R.string.wz_month_due, R.string.wz_date, R.string.wz_no_date).map { stringResource(it) }, due) { due = it }
                    FormSection {
                        if (due == 2) DateRow(stringResource(R.string.debt_return_by), customDue) { customDue = it }
                        DateRow(stringResource(R.string.wz_debt_date), draft.date) { draft = draft.copy(date = it) }
                    }
                    TextFieldRow(draft.note, { draft = draft.copy(note = it) }, stringResource(R.string.note_hint), singleLine = false)
                }
            }
        }
    }
}

// MARK: Кредит

private val loanPresets = listOf(
    Preset(R.string.wz_loan_phone, "iphone", 3, R.string.wz_loan_name_phone), Preset(R.string.wz_loan_car, "car.fill", 4, R.string.wz_loan_name_car),
    Preset(R.string.wz_loan_mortgage, "house.fill", 2, R.string.wz_loan_mortgage), Preset(R.string.wz_loan_installment, "bag.fill", 7, R.string.wz_loan_installment),
    Preset(R.string.wz_loan_cash, "banknote.fill", 0, R.string.wz_loan_name_cash), Preset(R.string.wz_loan_own, "star.fill", 9, name = null),
)

private val rateOptions = listOf("0", "18", "24", "28")
private val termOptions = listOf(6, 12, 18, 24)

@Composable
fun LoanWizard(onClose: () -> Unit) {
    val container = LocalContainer.current
    val book by bookState()
    val fmt = LocalMoneyFormat.current
    var draft by remember {
        val now = Instant.now()
        mutableStateOf(
            Loan(
                name = "", principal = 0, annualRate = BigDecimal.ZERO, termMonths = 12, start = now, firstPayment = shift(now, 1, ChronoUnit.MONTHS),
                accountID = book.sortedAccounts().firstOrNull()?.id ?: java.util.UUID.randomUUID(), color = book.allLoans.size, remind = true,
            ),
        )
    }
    var principalText by remember { mutableStateOf("") }
    var rateText by remember { mutableStateOf("24") }
    var termText by remember { mutableStateOf("12") }
    var ownRate by remember { mutableStateOf(false) }
    var ownTerm by remember { mutableStateOf(false) }
    var customText by remember { mutableStateOf("") }
    var ownPayment by remember { mutableStateOf(false) }
    var credit by remember { mutableStateOf(false) }
    var preset by remember { mutableIntStateOf(-1) }
    // Пока дату первого платежа не трогали, она идёт через месяц после получения.
    var firstTouched by remember { mutableStateOf(false) }
    // Платежи до сегодняшнего дня у взятого раньше кредита сделаны мимо приложения, если пользователь не сказал иначе.
    var paidByHand by remember { mutableStateOf<Int?>(null) }

    val names = loanPresets.map { p -> p.name?.let { stringResource(it) }.orEmpty() }
    val principal = minor(principalText) ?: 0L
    val rate = rateText.replace(',', '.').toBigDecimalOrNull()
    val term = termText.toIntOrNull() ?: 0
    val annuity = draft.scheme == LoanScheme.Annuity
    val custom = if (annuity) minor(customText) else null
    val currency = book.currencyOf(draft.accountID)
    val schedule = remember(principal, rate, term, draft.scheme, draft.firstPayment, custom) {
        LoanMath.schedule(principal, rate ?: BigDecimal.ZERO, term, draft.scheme, draft.firstPayment, fixedPayment = custom)
    }
    val payment = schedule.firstOrNull()?.payment ?: 0L
    val pastCount = LoanMath.pastPayments(draft.firstPayment, term)
    val paid = minOf(paidByHand ?: pastCount, term)
    val turnOnReminders = rememberTurnOnReminders()
    val icon = loanPresets.getOrNull(preset)?.let { listOf(it.icon to it.color) }.orEmpty()

    WizardScreen(
        stringResource(R.string.loan_new), stringResource(R.string.loan_edit), count = 4,
        dirty = com.azizov.hamyon.ui.components.changed(draft, principalText, rateText, termText, customText, credit),
        onClose = onClose, problemTitle = stringResource(R.string.check_loan),
        problem = { step ->
            when {
                step == 0 && principal <= 0 -> R.string.err_loan_principal
                step == 1 && draft.name.isBlank() -> R.string.err_name
                step == 2 && rate == null -> R.string.err_loan_rate
                step == 2 && term <= 0 -> R.string.err_loan_term
                step == 3 && book.account(draft.accountID) == null -> R.string.err_account
                else -> null
            }
        },
        onSave = {
            container.store.save(
                draft.copy(name = draft.name.trim(), principal = principal, annualRate = rate ?: BigDecimal.ZERO, termMonths = term, customPayment = custom, handled = paid),
                creditToAccount = credit,
            )
            onClose()
        },
    ) { step ->
        when (step) {
            0 -> {
                Question(stringResource(R.string.wz_loan_how_much))
                BigAmount(principalText, currency, { principalText = it }, HamyonTheme.colors.expense)
            }
            1 -> {
                SummaryBar(fmt.money(principal, currency))
                StepScroll {
                    Question(stringResource(R.string.wz_loan_which))
                    PresetTiles(loanPresets, preset) { i ->
                        preset = i
                        draft = draft.copy(name = names[i], color = loanPresets[i].color)
                    }
                    TextFieldRow(draft.name, { draft = draft.copy(name = it) }, stringResource(R.string.account_name), placeholder = stringResource(R.string.loan_name_hint))
                    TextFieldRow(draft.lender, { draft = draft.copy(lender = it) }, stringResource(R.string.wz_bank_optional))
                }
            }
            2 -> {
                SummaryBar(fmt.money(principal, currency), icon, loanPresets.getOrNull(preset)?.let { stringResource(it.title) }.orEmpty())
                StepScroll {
                    Question(stringResource(R.string.wz_rate))
                    Chips(rateOptions.map { "$it %" } + stringResource(R.string.wz_own_rate), if (ownRate) rateOptions.size else rateOptions.indexOf(rateText)) {
                        ownRate = it == rateOptions.size
                        rateText = if (ownRate) "" else rateOptions[it]
                    }
                    if (ownRate) TextFieldRow(rateText, { rateText = Money.sanitize(it) }, stringResource(R.string.loan_rate), numeric = true, autoFocus = true)
                    Question(stringResource(R.string.wz_term))
                    Chips(termOptions.map { stringResource(R.string.wz_term_months, it) } + stringResource(R.string.wz_own_term), if (ownTerm) termOptions.size else termOptions.indexOf(term)) {
                        ownTerm = it == termOptions.size
                        termText = if (ownTerm) "" else termOptions[it].toString()
                    }
                    if (ownTerm) TextFieldRow(termText, { termText = it.filter(Char::isDigit).take(3) }, stringResource(R.string.loan_term), numeric = true, autoFocus = true)
                    PillSegments(listOf(stringResource(R.string.wz_equal), stringResource(R.string.wz_declining)), draft.scheme.ordinal) { draft = draft.copy(scheme = LoanScheme.entries[it]) }
                    if (payment > 0) {
                        val total = schedule.sumOf { it.payment }
                        ResultCard(
                            stringResource(R.string.wz_monthly_payment), "≈ " + fmt.money(payment, currency),
                            stringResource(R.string.wz_total_over, fmt.money(total, currency), fmt.money((total - principal).coerceAtLeast(0), currency)),
                        )
                    }
                    if (annuity) {
                        FormSection { PickerRow(stringResource(R.string.wz_bank_differs), stringResource(R.string.wz_specify), expanded = ownPayment) { ownPayment = !ownPayment } }
                        if (ownPayment) OutlinedAmountField(customText, { customText = Money.sanitize(it) }, MaterialTheme.colorScheme.onSurface, stringResource(R.string.loan_own_payment))
                    }
                }
            }
            else -> {
                SummaryBar(fmt.money(payment, currency), icon, stringResource(R.string.wz_month_term, term))
                StepScroll {
                    Question(stringResource(R.string.wz_pay_from_q))
                    AccountTiles(book, draft.accountID) { draft = draft.copy(accountID = it) }
                    FormSection {
                        DateRow(stringResource(R.string.wz_received), draft.start) {
                            draft = draft.copy(start = it, firstPayment = if (firstTouched) draft.firstPayment else shift(it, 1, ChronoUnit.MONTHS))
                        }
                        DateRow(stringResource(R.string.loan_first_payment), draft.firstPayment) { firstTouched = true; draft = draft.copy(firstPayment = it) }
                    }
                    if (pastCount > 0 || paid > 0) {
                        FormSection { PaidPaymentsRow(paid, term) { paidByHand = it } }
                        FooterText(stringResource(R.string.loan_paid_wizard_footer))
                    }
                    FormSection {
                        ToggleRow(stringResource(R.string.wz_credit), credit, { credit = it })
                        ToggleRow(stringResource(R.string.wz_remind), draft.remind, { draft = draft.copy(remind = it); if (it) turnOnReminders { s -> s.copy(remindLoans = true) } })
                        ToggleRow(stringResource(R.string.wz_autopay), draft.autoPay, { draft = draft.copy(autoPay = it) })
                    }
                    TextFieldRow(draft.note, { draft = draft.copy(note = it) }, stringResource(R.string.note_hint), singleLine = false)
                }
            }
        }
    }
}

/** «Уже выплачено платежей: N» с кнопками «меньше» и «больше». */
@Composable
internal fun PaidPaymentsRow(paid: Int, term: Int, onChange: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.loan_paid_count, paid), Modifier.weight(1f))
        TextButton(onClick = { onChange((paid - 1).coerceAtLeast(0)) }) { Icon(Glyphs.Minus, contentDescription = stringResource(R.string.remove)) }
        TextButton(onClick = { onChange((paid + 1).coerceAtMost(maxOf(1, term))) }) { Icon(Glyphs.Plus, contentDescription = stringResource(R.string.add)) }
    }
}
