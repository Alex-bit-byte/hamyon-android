package com.azizov.hamyon.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.azizov.hamyon.R
import com.azizov.hamyon.logic.Account
import com.azizov.hamyon.logic.Book
import com.azizov.hamyon.logic.Category
import com.azizov.hamyon.logic.CategoryKind
import com.azizov.hamyon.logic.Id
import com.azizov.hamyon.logic.Money
import com.azizov.hamyon.logic.PaymentType
import com.azizov.hamyon.logic.RecordStatus
import com.azizov.hamyon.logic.RecordType
import com.azizov.hamyon.logic.account
import com.azizov.hamyon.logic.balance
import com.azizov.hamyon.logic.category
import com.azizov.hamyon.logic.children
import com.azizov.hamyon.logic.label
import com.azizov.hamyon.logic.sortedAccounts
import com.azizov.hamyon.logic.topCategories
import com.azizov.hamyon.ui.LocalContainer
import com.azizov.hamyon.ui.LocalNavigator
import com.azizov.hamyon.ui.components.guardBack
import com.azizov.hamyon.ui.components.AccountBadge
import com.azizov.hamyon.ui.components.AmountPadState
import com.azizov.hamyon.ui.components.DateTimeRows
import com.azizov.hamyon.ui.components.DropdownRow
import com.azizov.hamyon.ui.components.FormSection
import com.azizov.hamyon.ui.components.FormTextField
import com.azizov.hamyon.ui.components.IconBadge
import com.azizov.hamyon.ui.components.LocalAmountPad
import com.azizov.hamyon.ui.components.PickerRow
import com.azizov.hamyon.ui.components.PillSegments
import com.azizov.hamyon.ui.components.SubScreen
import com.azizov.hamyon.ui.components.dismissInputOnTap
import com.azizov.hamyon.ui.components.pressKey
import com.azizov.hamyon.ui.components.recordTypeTitle
import com.azizov.hamyon.ui.format.CurrencyCatalog
import com.azizov.hamyon.ui.format.Glyphs
import com.azizov.hamyon.ui.format.LocalMoneyFormat
import com.azizov.hamyon.ui.theme.HamyonTheme
import com.azizov.hamyon.ui.theme.tagColor

/** Шаг новой записи. */
private enum class Step { Amount, Category, From, To }

private fun stepsOf(type: RecordType): List<Step> = when (type) {
    RecordType.Expense -> listOf(Step.Amount, Step.Category, Step.From)
    RecordType.Income -> listOf(Step.Amount, Step.From, Step.Category)
    RecordType.Transfer -> listOf(Step.Amount, Step.From, Step.To)
}

/**
 * Новая запись по шагам: сумма, затем категория и счёт (для дохода сначала счёт), для перевода —
 * откуда и куда. Дата, подробности и фото — на последнем шаге, рядом с «Сохранить».
 * Исправление записи и записи из банковских сообщений остаются одной формой.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordWizard(vm: RecordFormViewModel, book: Book, onClose: () -> Unit, pickTemplate: Boolean) {
    val draft = vm.draft
    val steps = stepsOf(draft.type)
    var index by rememberSaveable { mutableIntStateOf(0) }
    val step = steps[index.coerceIn(0, steps.lastIndex)]
    val last = index >= steps.lastIndex
    var templates by rememberSaveable { mutableStateOf(pickTemplate && book.templates.isNotEmpty()) }
    var pickLabels by remember { mutableStateOf(false) }
    val pad = remember { AmountPadState() }

    val leave = guardBack(vm.dirty) { vm.discard(); onClose() }
    fun back() {
        pad.active = null
        if (index > 0) index-- else leave()
    }

    /** Что мешает уйти с шага; номер сообщения или null. */
    fun stepProblem(): Int? = when (step) {
        Step.Amount -> if ((Money.parse(vm.amountText) ?: 0) <= 0) R.string.err_amount
        else if (draft.type != RecordType.Transfer && vm.paidInOtherCurrency && book.currencies.none { it.code == vm.typedCurrency }) R.string.err_currency_missing
        else null
        Step.Category -> if (book.category(draft.categoryID) == null) R.string.err_category else null
        Step.From -> if (book.account(draft.accountID) == null) R.string.err_account else null
        Step.To -> null
    }

    fun next() {
        pad.active = null
        val problem = stepProblem()
        if (problem != null) { vm.problem = problem; return }
        if (!last) index++ else if (vm.save()) onClose()
    }

    // Стоит после guardBack и поэтому первым получает «назад»: сначала возврат на шаг.
    BackHandler { back() }

    CompositionLocalProvider(LocalAmountPad provides pad) {
        com.azizov.hamyon.ui.components.KeyboardHost(pad) {
        SubScreen(
            // На первом шаге тип виден в переключателе под шапкой — в шапке его не повторяем.
            title = if (steps[index.coerceIn(0, steps.lastIndex)] == Step.Amount) "" else recordTypeTitle(draft.type),
            onBack = ::back,
            sheet = index == 0,
            bottomBar = {
                if (pad.active == null) BigButton(stringResource(if (last) R.string.save else R.string.keypad_next), ::next)
            },
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
                Progress(index, steps.size)
                AnimatedContent(
                    targetState = index,
                    transitionSpec = {
                        val forward = targetState > initialState
                        slideInHorizontally { if (forward) it else -it } togetherWith slideOutHorizontally { if (forward) -it else it }
                    },
                    modifier = Modifier.weight(1f),
                    label = "step",
                ) { page ->
                    val shown = steps[page.coerceIn(0, steps.lastIndex)]
                    if (shown == Step.Amount) {
                        AmountStep(vm, book) { templates = true }
                    } else {
                        Column(
                            Modifier.fillMaxSize().dismissInputOnTap().verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Summary(vm, book, shown)
                            when (shown) {
                                Step.Category -> {
                                    Question(stringResource(R.string.category))
                                    Categories(vm, book)
                                }
                                Step.From -> {
                                    Question(
                                        stringResource(
                                            when (draft.type) {
                                                RecordType.Income -> R.string.wizard_to_which_account
                                                else -> R.string.wizard_from
                                            },
                                        ),
                                    )
                                    Accounts(book, draft.accountID, null) { vm.setAccount(it) }
                                    DebitedField(vm)
                                }
                                Step.To -> {
                                    Question(stringResource(R.string.wizard_where))
                                    Accounts(book, draft.toAccountID, draft.accountID) { vm.draft = vm.draft.copy(toAccountID = it) }
                                    ArrivedField(vm, book)
                                }
                                Step.Amount -> Unit
                            }
                            if (page == steps.lastIndex) Extras(vm, book) { pickLabels = true }
                            Box(Modifier.height(8.dp))
                        }
                    }
                }
            }
        }
        }
    }

    if (templates) {
        ModalBottomSheet(onDismissRequest = { templates = false }, containerColor = HamyonTheme.colors.top) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp)) {
                Text(stringResource(R.string.from_template), fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 8.dp))
                book.templates.forEach { template ->
                    Text(
                        template.name, fontSize = 17.sp,
                        modifier = Modifier.fillMaxWidth().clickable { vm.applyTemplate(template); templates = false }.padding(vertical = 14.dp),
                    )
                }
            }
        }
    }
    if (pickLabels) LabelPickerDialog(vm.draft.labelIDs, { vm.draft = vm.draft.copy(labelIDs = it) }, { pickLabels = false })
    vm.problem?.let { message ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { vm.problem = null },
            title = { Text(stringResource(R.string.check_record)) },
            text = { Text(stringResource(message)) },
            confirmButton = { androidx.compose.material3.TextButton(onClick = { vm.problem = null }) { Text(stringResource(R.string.ok)) } },
        )
    }
}

@Composable
private fun Progress(index: Int, count: Int) {
    val c = HamyonTheme.colors
    Row(Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(count) { i ->
            Box(Modifier.weight(1f).height(4.dp).clip(CircleShape).background(if (i <= index) c.accent else c.stroke))
        }
    }
}

@Composable
private fun BigButton(title: String, onClick: () -> Unit) {
    val c = HamyonTheme.colors
    Box(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.linearGradient(listOf(c.accentStrong, androidx.compose.ui.graphics.lerp(c.accentStrong, c.accent, 0.55f))))
            .clickable(onClick = onClick)
            .heightIn(min = 54.dp),
        contentAlignment = Alignment.Center,
    ) { Text(title, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold) }
}

@Composable
private fun Question(text: String) {
    Text(text, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 4.dp))
}

@Composable
private fun AmountStep(vm: RecordFormViewModel, book: Book, onTemplate: () -> Unit) {
    val c = HamyonTheme.colors
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val haptic = LocalHapticFeedback.current
    val draft = vm.draft
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        PillSegments(RecordType.entries.map { recordTypeTitle(it) }, draft.type.ordinal) { vm.setType(RecordType.entries[it]) }
        // Сумма занимает всё свободное место и стоит по его середине.
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
        ) {
            val shown = vm.amountText.ifEmpty { "0" }
            Row(verticalAlignment = Alignment.Bottom) {
                Text(shown, fontSize = if (shown.length > 9) 38.sp else 56.sp, fontWeight = FontWeight.Bold, maxLines = 1, color = if (vm.amountText.isEmpty()) muted else MaterialTheme.colorScheme.onSurface)
                Text(" " + CurrencyCatalog.symbol(vm.typedCurrency), fontSize = 22.sp, color = muted, modifier = Modifier.padding(bottom = 8.dp))
            }
            Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (draft.type != RecordType.Transfer && (book.currencies.size > 1 || vm.paidInOtherCurrency)) {
                    var open by remember { mutableStateOf(false) }
                    Box {
                        Chip(vm.typedCurrency) { open = true }
                        DropdownMenu(open, { open = false }) {
                            book.currencies.forEach { currency ->
                                DropdownMenuItem(
                                    text = { Text("${currency.code} · ${CurrencyCatalog.name(currency.code)}") },
                                    onClick = { vm.paidCurrency = if (currency.code == vm.fromCurrency) null else currency.code; open = false },
                                )
                            }
                        }
                    }
                }
                if (book.templates.isNotEmpty()) Chip(stringResource(R.string.from_template), onTemplate)
            }
            if (draft.type != RecordType.Transfer && vm.paidInOtherCurrency && book.currencies.none { it.code == vm.typedCurrency }) {
                MissingCurrencyCard(vm.typedCurrency, vm.fromCurrency)
            }
        }
        listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf(",", "0", "⌫")).forEach { row ->
            Row(Modifier.padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { key ->
                    Box(
                        Modifier.weight(1f).heightIn(min = 56.dp).clip(RoundedCornerShape(18.dp)).background(c.card)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                vm.amountText = pressKey(vm.amountText, key, 2)
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (key == "⌫") Icon(Icons.AutoMirrored.Rounded.Backspace, contentDescription = stringResource(R.string.keypad_erase))
                        else Text(key, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun Chip(title: String, onClick: () -> Unit) {
    val c = HamyonTheme.colors
    Box(
        Modifier.clip(RoundedCornerShape(14.dp)).border(1.dp, c.stroke, RoundedCornerShape(14.dp)).clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 9.dp),
    ) { Text(title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }
}

/** Что уже выбрано: сумма и значок следующего по порядку выбора. */
@Composable
private fun Summary(vm: RecordFormViewModel, book: Book, step: Step) {
    val c = HamyonTheme.colors
    val fmt = LocalMoneyFormat.current
    val draft = vm.draft
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(c.card).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(fmt.money(Money.parse(vm.amountText) ?: 0, vm.typedCurrency), Modifier.weight(1f), fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        if (draft.type == RecordType.Expense && step == Step.From) {
            book.category(draft.categoryID)?.let {
                IconBadge(it.icon, tagColor(it.color), 26.dp)
                Text(it.name, color = muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if ((draft.type == RecordType.Income && step == Step.Category) || (draft.type == RecordType.Transfer && step == Step.To)) {
            book.account(draft.accountID)?.let {
                AccountBadge(it, 26.dp)
                Text(it.name + if (draft.type == RecordType.Transfer) " →" else "", color = muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** Категории сеткой по три; у выбранной с подкатегориями под её рядом появляется уточнение. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Categories(vm: RecordFormViewModel, book: Book) {
    val container = LocalContainer.current
    val nav = LocalNavigator.current
    val c = HamyonTheme.colors
    val kind = if (vm.draft.type == RecordType.Income) CategoryKind.Income else CategoryKind.Expense
    val selected = book.category(vm.draft.categoryID)
    val parentId: Id? = selected?.parentID ?: selected?.id
    fun pick(id: Id) { vm.draft = vm.draft.copy(categoryID = id) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        book.topCategories(kind).filter { !it.hidden }.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { category -> CategoryTile(category, category.id == parentId, Modifier.weight(1f)) { pick(category.id) } }
                repeat(3 - row.size) { Box(Modifier.weight(1f)) }
            }
            val parent = row.firstOrNull { it.id == parentId }
            val children = parent?.let { book.children(it.id).filter { child -> !child.hidden } }.orEmpty()
            if (parent != null && children.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    (listOf(parent) + children).forEach { item ->
                        val locked = item.parentID != null && !container.entitlements.isPlus && vm.draft.categoryID != item.id
                        val on = vm.draft.categoryID == item.id
                        Row(
                            Modifier.clip(RoundedCornerShape(14.dp))
                                .background(if (on) c.accent.copy(alpha = 0.16f) else Color.Transparent)
                                .border(1.dp, if (on) c.accent else c.stroke, RoundedCornerShape(14.dp))
                                .clickable { if (locked) nav.paywall("Subcategories") else pick(item.id) }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(if (item.id == parent.id) stringResource(R.string.whole_category) else item.name, fontSize = 13.sp, color = if (on) c.accent else MaterialTheme.colorScheme.onSurface)
                            if (locked) Icon(Glyphs.Lock, contentDescription = null, modifier = Modifier.size(13.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryTile(category: Category, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = HamyonTheme.colors
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier.clip(shape)
            .background(if (selected) c.accent.copy(alpha = 0.16f) else c.card)
            .border(2.dp, if (selected) c.accent else Color.Transparent, shape)
            .selectable(selected, onClick = onClick)
            .heightIn(min = 96.dp)
            .padding(horizontal = 4.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        IconBadge(category.icon, tagColor(category.color), 44.dp)
        Text(category.name, fontSize = 12.sp, lineHeight = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, textAlign = TextAlign.Center, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 5.dp))
    }
}

/** Счета плитками, как на главной, только меньше. `blocked` — счёт, который выбрать нельзя (откуда переводим). */
@Composable
private fun Accounts(book: Book, selection: Id?, blocked: Id?, onPick: (Id) -> Unit) {
    val accounts: List<Account> = book.sortedAccounts()
    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        accounts.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                row.forEach { account -> SmallAccountTile(account, book.balance(account.id), account.id == selection, account.id != blocked, Modifier.weight(1f)) { onPick(account.id) } }
                repeat(2 - row.size) { Box(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun SmallAccountTile(account: Account, balance: Long, selected: Boolean, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = HamyonTheme.colors
    val fmt = LocalMoneyFormat.current
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier.alpha(if (enabled) 1f else 0.35f).clip(shape)
            .background(if (selected) c.accent.copy(alpha = 0.16f) else c.card)
            .border(2.dp, if (selected) c.accent else Color.Transparent, shape)
            .selectable(selected, enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AccountBadge(account, 30.dp)
            Text(account.name, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(fmt.money(balance, account.currency), fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, color = if (balance < 0) c.expense else MaterialTheme.colorScheme.onSurface)
    }
}

/** Заплачено в другой валюте: сколько списалось со счёта. */
@Composable
private fun DebitedField(vm: RecordFormViewModel) {
    if (vm.draft.type == RecordType.Transfer || !vm.paidInOtherCurrency) return
    FormSection {
        Column(Modifier.padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.currency_hint), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedAmountField(
                value = vm.debitedText, onChange = { vm.debitedText = Money.sanitize(it) }, tint = HamyonTheme.colors.accent,
                label = stringResource(R.string.debited_from_account) + ", " + CurrencyCatalog.symbol(vm.fromCurrency), placeholder = vm.suggestedDebit(),
            )
        }
    }
}

/** Перевод между валютами: сколько пришло на второй счёт. */
@Composable
private fun ArrivedField(vm: RecordFormViewModel, book: Book) {
    if (!vm.crossCurrency) return
    FormSection {
        Column(Modifier.padding(vertical = 8.dp)) {
            OutlinedAmountField(
                value = vm.toAmountText, onChange = { vm.toAmountText = Money.sanitize(it) }, tint = HamyonTheme.colors.accent,
                label = stringResource(R.string.arrived_to, book.account(vm.draft.toAccountID)?.name ?: "") + ", " + CurrencyCatalog.symbol(vm.toCurrency),
                placeholder = vm.suggestedToAmount(),
            )
        }
    }
}

/** Дата, подробности и фото на последнем шаге. */
@Composable
private fun Extras(vm: RecordFormViewModel, book: Book, onLabels: () -> Unit) {
    val draft = vm.draft
    FormSection {
        DateTimeRows(draft.date, { vm.draft = vm.draft.copy(date = it) })
        PickerRow(stringResource(R.string.details), "", expanded = vm.showDetails) { vm.showDetails = !vm.showDetails }
        if (vm.showDetails) {
            FormTextField(draft.payee, { vm.draft = vm.draft.copy(payee = it) }, stringResource(R.string.payee_hint))
            FormTextField(draft.note, { vm.draft = vm.draft.copy(note = it) }, stringResource(R.string.note_hint), singleLine = false)
            PickerRow(
                stringResource(R.string.labels),
                draft.labelIDs.mapNotNull { book.label(it)?.name }.joinToString(", ").ifEmpty { stringResource(R.string.labels_none) },
            ) { onLabels() }
            DropdownRow(
                stringResource(R.string.payment_method), paymentTypeTitle(draft.paymentType),
                PaymentType.entries.map { it to paymentTypeTitle(it) }, { vm.draft = vm.draft.copy(paymentType = it) },
            )
            DropdownRow(
                stringResource(R.string.status), statusTitle(draft.status),
                RecordStatus.entries.map { it to statusTitle(it) }, { vm.draft = vm.draft.copy(status = it) },
            )
        }
    }
    if (vm.showDetails) PhotoSection(vm)
}
