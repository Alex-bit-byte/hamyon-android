package com.azizov.hamyon.ui.screens

import com.azizov.hamyon.ui.format.recordDeletionMessage
import com.azizov.hamyon.ui.components.ActionButton
import com.azizov.hamyon.ui.components.dismissInputOnTap
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.Icons
import androidx.compose.material3.LocalContentColor
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import com.azizov.hamyon.ui.format.Glyphs
import androidx.compose.material3.Icon
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import com.azizov.hamyon.ui.components.SwipeAction
import com.azizov.hamyon.ui.components.SwipeActionRow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.azizov.hamyon.R
import com.azizov.hamyon.logic.AppCalendar
import com.azizov.hamyon.logic.Book
import com.azizov.hamyon.logic.Id
import com.azizov.hamyon.logic.Money
import com.azizov.hamyon.logic.Period
import com.azizov.hamyon.logic.PeriodMode
import com.azizov.hamyon.logic.Record
import com.azizov.hamyon.logic.RecordFilter
import com.azizov.hamyon.logic.RecordType
import com.azizov.hamyon.logic.groupedByDay
import com.azizov.hamyon.logic.net
import com.azizov.hamyon.logic.records
import com.azizov.hamyon.logic.sortedAccounts
import com.azizov.hamyon.logic.startOfDay
import com.azizov.hamyon.logic.toBase
import com.azizov.hamyon.logic.topCategories
import com.azizov.hamyon.logic.CategoryKind
import com.azizov.hamyon.logic.currencyOf
import com.azizov.hamyon.ui.LocalContainer
import com.azizov.hamyon.ui.LocalNavigator
import com.azizov.hamyon.ui.bookState
import com.azizov.hamyon.ui.components.AccountBadge
import com.azizov.hamyon.ui.components.Card
import com.azizov.hamyon.ui.components.EmptyHint
import com.azizov.hamyon.ui.components.IconBadge
import com.azizov.hamyon.ui.components.MoneyText
import com.azizov.hamyon.ui.components.PeriodBar
import com.azizov.hamyon.ui.components.RecordRow
import com.azizov.hamyon.ui.components.TabScreen
import com.azizov.hamyon.ui.components.recordTint
import com.azizov.hamyon.ui.components.recordTypeTitle
import com.azizov.hamyon.ui.format.LocalMoneyFormat
import com.azizov.hamyon.ui.format.dayTitle
import com.azizov.hamyon.ui.settingsState
import com.azizov.hamyon.ui.theme.HamyonTheme
import com.azizov.hamyon.ui.theme.tagColor
import java.time.Instant
import java.time.temporal.ChronoUnit
import com.azizov.hamyon.ui.theme.HamyonType
import com.azizov.hamyon.ui.theme.HamyonShape

class RecordsViewModel(initialMode: PeriodMode) : ViewModel() {
    var period by mutableStateOf(Period(initialMode, Instant.now()))
    var filter by mutableStateOf(RecordFilter())
    var search by mutableStateOf("")
    var calendarShown by mutableStateOf(false)
    var selectedDay by mutableStateOf<Instant?>(null)
}

/** Все записи периода по дням, с поиском, фильтром и календарём месяца. */
@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun RecordsScreen() {
    val container = LocalContainer.current
    val settings by settingsState()
    val vm: RecordsViewModel = viewModel(factory = viewModelFactory { initializer { RecordsViewModel(container.settings.current.recordsPeriod) } })
    val book by bookState()
    val nav = LocalNavigator.current
    val context = LocalContext.current
    val plus = container.entitlements.isPlus
    var editingFilter by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<Record?>(null) }
    val calendar = AppCalendar.current

    val records = remember(book, vm.period, vm.filter, vm.search, plus) {
        book.records(vm.filter.copy(range = vm.period.range(calendar), text = vm.search, searchAmounts = plus))
    }
    val allDays = remember(records) { book.groupedByDay(records) }
    val days = if (vm.calendarShown && vm.selectedDay != null) allDays.filter { it.day == vm.selectedDay } else allDays
    val showsAmountHint = !plus && Money.parse(vm.search.trim())?.let { it > 0 } == true

    TabScreen(
        title = stringResource(R.string.tab_records),
        actions = {
            ActionButton(onClick = {
                vm.calendarShown = !vm.calendarShown
                vm.selectedDay = null
                if (vm.calendarShown && vm.period.mode != PeriodMode.Month) vm.period = Period(PeriodMode.Month, Instant.now())
            }) { Icon(if (vm.calendarShown) Glyphs.List else Glyphs.Calendar, contentDescription = stringResource(if (vm.calendarShown) R.string.as_list else R.string.calendar)) }
            ActionButton(onClick = { editingFilter = true }) {
                Icon(if (vm.filter.isNarrowed) Glyphs.FilterOn else Glyphs.Filter, contentDescription = stringResource(R.string.filter), tint = if (vm.filter.isNarrowed) HamyonTheme.colors.accent else MaterialTheme.colorScheme.onSurface)
            }
        },
    ) { padding ->
        // Клавиатура поиска уходит от касания мимо поля, от прокрутки списка и от кнопки «Поиск».
        val listState = androidx.compose.foundation.lazy.rememberLazyListState()
        val dismissInput = com.azizov.hamyon.ui.components.rememberDismissInput()
        androidx.compose.runtime.LaunchedEffect(listState) {
            androidx.compose.runtime.snapshotFlow { listState.isScrollInProgress }.collect { if (it) dismissInput() }
        }
        LazyColumn(
            Modifier.fillMaxWidth().dismissInputOnTap(),
            state = listState,
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 96.dp + com.azizov.hamyon.ui.components.LocalBarInset.current),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                OutlinedTextField(
                    vm.search, { vm.search = it }, Modifier.fillMaxWidth(), singleLine = true,
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Search),
                    keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSearch = { dismissInput() }),
                    placeholder = { Text(stringResource(if (plus) R.string.search_hint_plus else R.string.search_hint_free), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) },
                    leadingIcon = { Icon(Glyphs.Search, contentDescription = null) },
                    trailingIcon = { if (vm.search.isNotEmpty()) TextButton(onClick = { vm.search = "" }) { Icon(Glyphs.Close, contentDescription = null) } },
                    shape = RoundedCornerShape(50),
                )
            }
            if (showsAmountHint) {
                item { TextButton(onClick = { nav.paywall("AmountSearch") }) { Icon(Glyphs.Lock, contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.search_amount_locked)) } }
            }
            item { PeriodBar(vm.period, { vm.period = it; vm.selectedDay = null }) }
            item { SummaryCard(records, book) }
            if (vm.calendarShown) {
                item {
                    Card(Modifier.fillMaxWidth()) {
                        MonthCalendar(vm.period.anchor, records, book, vm.selectedDay) { vm.selectedDay = it }
                    }
                }
            }
            // Под календарём, чтобы месяц оставался на месте с записями и без них.
            if (days.isEmpty()) {
                item {
                    Card(Modifier.fillMaxWidth()) {
                        EmptyHint(
                            title = stringResource(if (book.records.isEmpty()) R.string.empty_records_title else R.string.nothing_found_title),
                            message = stringResource(if (book.records.isEmpty()) R.string.records_empty_message else R.string.nothing_found_message),
                            icon = if (book.records.isEmpty()) "square.and.pencil" else "questionmark",
                        )
                    }
                }
            }
            days.forEach { group ->
                item(key = "h" + group.day.epochSecond) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp)) {
                        Text(dayTitle(context, group.day), Modifier.weight(1f), fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        val net = book.net(group.records)
                        if (net != 0L) MoneyText(net, book.baseCurrency, sign = true, fontSize = HamyonType.Body.value)
                    }
                }
                item(key = "d" + group.day.epochSecond) {
                    Card(Modifier.fillMaxWidth(), padding = PaddingValues(0.dp)) {
                        group.records.forEach { record ->
                            var menu by remember { mutableStateOf(false) }
                            val delete = SwipeAction(stringResource(R.string.delete), Glyphs.Trash, HamyonTheme.colors.expense) { deleting = record }
                            val copy = SwipeAction(stringResource(R.string.copy), Glyphs.Copy, HamyonTheme.colors.balance) { container.store.duplicate(record.id) }
                            Box {
                                SwipeActionRow(trailing = listOf(delete, copy), fullSwipe = false) {
                                    Box(Modifier.combinedClickable(onClick = { nav.openRecord(record.id.toString(), null, null) }, onLongClick = { menu = true }).padding(horizontal = 16.dp)) {
                                        RecordRow(record, book)
                                    }
                                }
                                DropdownMenu(menu, { menu = false }) {
                                    DropdownMenuItem(text = { Text(stringResource(R.string.edit)) }, leadingIcon = { Icon(Glyphs.Pencil, null) }, onClick = { menu = false; nav.openRecord(record.id.toString(), null, null) })
                                    DropdownMenuItem(text = { Text(stringResource(R.string.make_copy)) }, leadingIcon = { Icon(Glyphs.Copy, null) }, onClick = { menu = false; container.store.duplicate(record.id) })
                                    DropdownMenuItem(text = { Text(stringResource(R.string.delete), color = HamyonTheme.colors.expense) }, leadingIcon = { Icon(Glyphs.Trash, null, tint = HamyonTheme.colors.expense) }, onClick = { menu = false; deleting = record })
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (editingFilter) FilterSheet(vm.filter, { vm.filter = it }, { editingFilter = false })
    deleting?.let { record ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(stringResource(R.string.delete_record_title)) },
            text = { Text(recordDeletionMessage(LocalContext.current, container.store.current, record.id)) },
            confirmButton = { TextButton(onClick = { deleting = null; container.store.deleteRecord(record.id) }) { Text(stringResource(R.string.delete), color = HamyonTheme.colors.expense) } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@Composable
private fun SummaryCard(records: List<Record>, book: Book) {
    val income = records.filter { it.type == RecordType.Income }.sumOf { book.toBase(it.amount, book.currencyOf(it.accountID)) }
    val expense = records.filter { it.type == RecordType.Expense }.sumOf { book.toBase(it.amount, book.currencyOf(it.accountID)) }
    val c = HamyonTheme.colors
    Card(Modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Column {
                Text(stringResource(R.string.incomes), fontSize = HamyonType.Label, color = MaterialTheme.colorScheme.onSurfaceVariant)
                MoneyText(income, book.baseCurrency, color = c.income, sign = true)
            }
            Column {
                Text(stringResource(R.string.expenses), fontSize = HamyonType.Label, color = MaterialTheme.colorScheme.onSurfaceVariant)
                MoneyText(expense, book.baseCurrency, color = c.expense)
            }
            Spacer(Modifier.weight(1f))
            Column(horizontalAlignment = Alignment.End) {
                Text(stringResource(R.string.total_net), fontSize = HamyonType.Label, color = MaterialTheme.colorScheme.onSurfaceVariant)
                MoneyText(income - expense, book.baseCurrency)
            }
        }
    }
}

/** Какие типы, счета, категории и метки показывает список. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilterSheet(filter: RecordFilter, onApply: (RecordFilter) -> Unit, onDismiss: () -> Unit) {
    val book by bookState()
    var draft by remember { mutableStateOf(filter) }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = HamyonTheme.colors.top) {
        androidx.compose.foundation.lazy.LazyColumn(Modifier.padding(horizontal = 16.dp), contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            item { Text(stringResource(R.string.filter_types), fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(vertical = 8.dp)) }
            items(RecordType.entries) { type ->
                ToggleRow(recordTypeTitle(type), "arrow.left.arrow.right", recordTint(type), type in draft.types) {
                    draft = draft.copy(types = draft.types.symmetric(type))
                }
            }
            item { Text(stringResource(R.string.filter_accounts), fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(vertical = 8.dp)) }
            items(book.sortedAccounts(true)) { account ->
                ToggleRow(account.name, null, tagColor(account.color), account.id in draft.accountIDs, badge = { AccountBadge(account, 28.dp) }) {
                    draft = draft.copy(accountIDs = draft.accountIDs.symmetric(account.id))
                }
            }
            item { Text(stringResource(R.string.filter_categories), fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(vertical = 8.dp)) }
            items(book.topCategories(CategoryKind.Expense) + book.topCategories(CategoryKind.Income)) { category ->
                ToggleRow(category.name, category.icon, tagColor(category.color), category.id in draft.categoryIDs) {
                    draft = draft.copy(categoryIDs = draft.categoryIDs.symmetric(category.id))
                }
            }
            if (book.labels.isNotEmpty()) {
                item { Text(stringResource(R.string.filter_labels), fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(vertical = 8.dp)) }
                items(book.labels) { label ->
                    ToggleRow(label.name, "tag", tagColor(label.color), label.id in draft.labelIDs) {
                        draft = draft.copy(labelIDs = draft.labelIDs.symmetric(label.id))
                    }
                }
            }
            item {
                Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = { onApply(RecordFilter()); onDismiss() }) { Text(stringResource(R.string.reset)) }
                    TextButton(onClick = { onApply(draft); onDismiss() }) { Text(stringResource(R.string.show), fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

private fun <T> Set<T>.symmetric(item: T): Set<T> = if (item in this) this - item else this + item

@Composable
private fun ToggleRow(title: String, icon: String?, tint: androidx.compose.ui.graphics.Color, on: Boolean, badge: (@Composable () -> Unit)? = null, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        if (badge != null) badge() else if (icon != null) IconBadge(icon, tint, 28.dp)
        Text(title, Modifier.weight(1f))
        Icon(if (on) Glyphs.RadioOn else Glyphs.Radio, contentDescription = null, tint = if (on) HamyonTheme.colors.accent else MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Месяц сеткой дней, с понедельника: что пришло и ушло в каждый день. Нажатие показывает записи дня. */
@Composable
private fun MonthCalendar(month: Instant, records: List<Record>, book: Book, selected: Instant?, onSelect: (Instant?) -> Unit) {
    val calendar = AppCalendar.current
    val c = HamyonTheme.colors
    val fmt = LocalMoneyFormat.current
    val range = Period(PeriodMode.Month, month).range(calendar)
    val firstWeekday = calendar.at(range.start).dayOfWeek.value - 1 // понедельник — 0
    val dayCount = range.days(calendar)
    val totals = HashMap<Instant, Pair<Long, Long>>()
    for (record in records) {
        if (record.type == RecordType.Transfer) continue
        val value = book.toBase(record.amount, book.currencyOf(record.accountID))
        val day = record.date.startOfDay
        val (i, e) = totals[day] ?: (0L to 0L)
        totals[day] = if (record.type == RecordType.Income) (i + value) to e else i to (e + value)
    }
    val weekdays = stringResource(R.string.weekdays_short).split(",")
    val today = Instant.now().startOfDay
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row { weekdays.forEach { Text(it, Modifier.weight(1f), fontSize = HamyonType.Label, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = androidx.compose.ui.text.style.TextAlign.Center) } }
        val cells = List(firstWeekday) { -1 } + (0 until dayCount).toList()
        cells.chunked(7).forEach { week ->
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                week.forEach { offset ->
                    if (offset < 0) {
                        Spacer(Modifier.weight(1f).height(66.dp))
                    } else {
                        val day = calendar.plus(range.start, offset.toLong(), ChronoUnit.DAYS)
                        val (income, expense) = totals[day] ?: (0L to 0L)
                        val isSelected = selected == day
                        val isToday = day == today
                        Column(
                            Modifier
                                .weight(1f).height(66.dp)
                                .clip(HamyonShape.S)
                                .background(if (isSelected) c.accent.copy(alpha = 0.2f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f))
                                .then(if (isToday) Modifier.border(BorderStroke(1.dp, c.accent.copy(alpha = 0.6f)), HamyonShape.S) else Modifier)
                                .clickable { onSelect(if (isSelected) null else day) },
                            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                        ) {
                            Text("${offset + 1}", fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium, color = if (isToday) c.accent else MaterialTheme.colorScheme.onSurface)
                            Text(if (income > 0) "+" + fmt.compact(income) else " ", fontSize = HamyonType.Caption, color = c.income, maxLines = 1, fontWeight = FontWeight.SemiBold)
                            Text(if (expense > 0) "−" + fmt.compact(expense) else " ", fontSize = HamyonType.Caption, color = c.expense, maxLines = 1, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        if (selected != null) TextButton(onClick = { onSelect(null) }) { Text(stringResource(R.string.show_whole_month)) }
    }
}
