package com.azizov.hamyon.ui.screens

import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntOffset
import com.azizov.hamyon.logic.PlusFeature
import com.azizov.hamyon.ui.LocalContainer
import com.azizov.hamyon.ui.LocalNavigator
import com.azizov.hamyon.ui.components.AppDialogSheet
import com.azizov.hamyon.ui.components.Card
import com.azizov.hamyon.ui.components.DateTimePills
import com.azizov.hamyon.ui.components.DialogChoice
import com.azizov.hamyon.ui.components.SegmentedChoice
import com.azizov.hamyon.ui.format.Glyphs
import com.azizov.hamyon.ui.format.IconCatalog
import kotlin.math.abs
import com.azizov.hamyon.logic.updatingShopping
import com.azizov.hamyon.logic.recorded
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.azizov.hamyon.R
import com.azizov.hamyon.logic.Book
import com.azizov.hamyon.logic.Category
import com.azizov.hamyon.logic.CategoryKind
import com.azizov.hamyon.logic.Id
import com.azizov.hamyon.logic.Money
import com.azizov.hamyon.logic.RecordType
import com.azizov.hamyon.logic.account
import com.azizov.hamyon.logic.category
import com.azizov.hamyon.ui.components.guardBack
import com.azizov.hamyon.ui.components.AccountBadge
import com.azizov.hamyon.ui.components.AmountPadState
import com.azizov.hamyon.ui.components.FormSection
import com.azizov.hamyon.ui.components.IconBadge
import com.azizov.hamyon.ui.components.LocalAmountPad
import com.azizov.hamyon.ui.components.SubScreen
import com.azizov.hamyon.ui.components.dismissInputOnTap
import com.azizov.hamyon.ui.components.recordTypeTitle
import com.azizov.hamyon.ui.format.CurrencyCatalog
import com.azizov.hamyon.ui.format.LocalMoneyFormat
import com.azizov.hamyon.ui.theme.HamyonTheme
import com.azizov.hamyon.ui.theme.tagColor
import com.azizov.hamyon.ui.theme.HamyonType
import com.azizov.hamyon.ui.theme.HamyonShape

/** Шаг новой записи. */
private enum class Step { Amount, Category, From, To }

private fun stepsOf(type: RecordType): List<Step> = when (type) {
    RecordType.Expense -> listOf(Step.Amount, Step.Category, Step.From)
    RecordType.Income -> listOf(Step.Amount, Step.From, Step.Category)
    RecordType.Transfer -> listOf(Step.Amount, Step.From, Step.To)
}

/**
 * Новая запись по шагам, как `RecordSteps` на iPhone: сумма, затем категория и счёт (для дохода сначала счёт),
 * для перевода — откуда и куда. Дата, подробности и фото — на последнем шаге. Исправление остаётся одной формой.
 */
@Composable
fun RecordWizard(vm: RecordFormViewModel, book: Book, onClose: () -> Unit, pickTemplate: Boolean, onSaved: () -> Unit = onClose) {
    val container = LocalContainer.current
    val nav = LocalNavigator.current
    val draft = vm.draft
    val steps = stepsOf(draft.type)
    // Сумма из сообщения банка или из списка покупок уже есть — сразу к категории.
    var index by rememberSaveable { mutableIntStateOf(if (vm.suggestion != null || (vm.shoppingId != null && vm.amountText.isNotEmpty())) 1 else 0) }
    val last = index >= steps.lastIndex
    var pickLabels by remember { mutableStateOf(false) }
    var unknownCurrency by rememberSaveable { mutableStateOf<String?>(null) }
    val pad = remember { AmountPadState() }

    val leave = guardBack(vm.isDirty(pastAmount = index > 0)) { vm.discard(); onClose() }
    fun back() {
        pad.active = null
        if (index > 0) index-- else leave()
    }

    // Вернулись с ввода курса или с нового счёта: созданное сразу выбирается.
    LaunchedEffect(book) {
        vm.waitingCurrency?.let { code ->
            if (book.currencies.any { it.code == code }) { vm.paidCurrency = code; vm.waitingCurrency = null }
        }
        vm.newAccount?.let { (before, target) ->
            book.accounts.firstOrNull { it.id !in before }?.let { made ->
                if (target) vm.draft = vm.draft.copy(toAccountID = made.id) else vm.setAccount(made.id)
                vm.newAccount = null
            }
        }
    }

    fun makeAccount(target: Boolean) {
        if (!container.entitlements.canAdd(PlusFeature.Accounts, book)) { nav.paywall("Accounts"); return }
        vm.newAccount = book.accounts.map { it.id }.toSet() to target
        nav.openRoute("accountForm?id=")
    }

    /** Что мешает уйти с шага; номер сообщения или null. */
    fun stepProblem(): Int? = when (steps[index.coerceIn(0, steps.lastIndex)]) {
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
        if (!last) index++ else if (vm.save()) {
            acceptSuggestion(container, vm)
            // Купленное записано расходом: из списка уходит, чтобы не посчитать второй раз.
            vm.shoppingId?.let { id -> container.store.update { it.updatingShopping(id) { list -> list.recorded() } } }
            container.recordedByHand()
            onSaved()
        }
    }

    // Стоит после guardBack и поэтому первым получает «назад»: сначала возврат на шаг.
    BackHandler { back() }

    CompositionLocalProvider(LocalAmountPad provides pad) {
        com.azizov.hamyon.ui.components.KeyboardHost(pad) {
        SubScreen(
            // На первом шаге тип виден в переключателе под шапкой — в шапке его не повторяем.
            title = if (index == 0) "" else recordTypeTitle(draft.type),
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
                        val move = tween<IntOffset>(250, easing = LinearOutSlowInEasing)
                        slideInHorizontally(move) { if (forward) it else -it } togetherWith slideOutHorizontally(move) { if (forward) -it else it }
                    },
                    modifier = Modifier.weight(1f),
                    label = "step",
                ) { page ->
                    val shown = steps[page.coerceIn(0, steps.lastIndex)]
                    if (shown == Step.Amount) {
                        AmountStep(vm, book, pickTemplate) { unknownCurrency = it }
                    } else {
                        Column(
                            Modifier.fillMaxSize().dismissInputOnTap().verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Summary(vm, book, shown)
                            when (shown) {
                                Step.Category -> {
                                    Question(stringResource(R.string.category))
                                    val pick: (Id) -> Unit = { vm.draft = vm.draft.copy(categoryID = it) }
                                    val kind = if (draft.type == RecordType.Income) CategoryKind.Income else CategoryKind.Expense
                                    CategoryTiles(book, kind, listOfNotNull(draft.categoryID), onPick = pick, onCreated = pick)
                                }
                                Step.From -> {
                                    Question(stringResource(if (draft.type == RecordType.Income) R.string.wizard_to_which_account else R.string.wizard_from))
                                    AccountTiles(book, draft.accountID, onNew = { makeAccount(false) }) { vm.newAccount = null; vm.setAccount(it) }
                                    DebitedField(vm)
                                }
                                Step.To -> {
                                    Question(stringResource(R.string.wizard_where))
                                    AccountTiles(book, draft.toAccountID, draft.accountID, onNew = { makeAccount(true) }) { vm.newAccount = null; vm.draft = vm.draft.copy(toAccountID = it) }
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

    if (pickLabels) LabelPickerDialog(vm.draft.labelIDs, { vm.draft = vm.draft.copy(labelIDs = it) }, { pickLabels = false })
    unknownCurrency?.let { code -> UnknownCurrencyDialog(vm, code) { unknownCurrency = null } }
    RecordProblem(vm)
}

/** Выбрана валюта, которой в книге ещё нет: взять курс из интернета или ввести вручную. */
@Composable
private fun UnknownCurrencyDialog(vm: RecordFormViewModel, code: String, onDismiss: () -> Unit) {
    val container = LocalContainer.current
    val nav = LocalNavigator.current
    val failed = stringResource(R.string.currency_fetch_failed, code)
    AppDialogSheet(
        stringResource(R.string.currency_new_title, code),
        stringResource(R.string.currency_new_message),
        listOf(
            DialogChoice(stringResource(R.string.currency_from_internet), IconCatalog.vector("arrow.down.circle"), destructive = false) {
                vm.addCurrencyFromInternet(code, failed)
            },
            DialogChoice(stringResource(R.string.currency_manually), Glyphs.Pencil, destructive = false) {
                vm.waitingCurrency = code
                nav.openRoute("currencyForm/$code")
            },
        ),
        onDismiss = onDismiss,
    )
}

@Composable
private fun AmountStep(vm: RecordFormViewModel, book: Book, pickTemplate: Boolean, onUnknownCurrency: (String) -> Unit) {
    val draft = vm.draft
    val haptic = LocalHapticFeedback.current
    var templates by rememberSaveable { mutableStateOf(pickTemplate && book.templates.isNotEmpty()) }
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        SegmentedChoice(RecordType.entries.map { it to recordTypeTitle(it) }, draft.type, { vm.setType(it) })
        // Сумма занимает всё свободное место и стоит по его середине. Свайп по ней перелистывает тип.
        Column(
            Modifier.weight(1f).fillMaxWidth()
                .pointerInput(vm) {
                    var x = 0f
                    var y = 0f
                    detectDragGestures(
                        onDragStart = { x = 0f; y = 0f },
                        onDragEnd = {
                            if (abs(x) > 50.dp.toPx() && abs(x) > abs(y) * 1.5f) {
                                val next = RecordType.entries.getOrNull(vm.draft.type.ordinal + if (x < 0) 1 else -1)
                                if (next != null) {
                                    haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                    vm.setType(next)
                                }
                            }
                        },
                    ) { change, drag -> change.consume(); x += drag.x; y += drag.y }
                },
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
        ) {
            val shown = vm.amountText.ifEmpty { "0" }
            val size = if (shown.length > 9) 40.sp else 58.sp
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                BasicText(
                    shown, Modifier.weight(1f, fill = false).alignByBaseline(),
                    style = LocalTextStyle.current.merge(fontSize = size, fontWeight = FontWeight.Bold, color = if (vm.amountText.isEmpty()) HamyonTheme.colors.mute else MaterialTheme.colorScheme.onSurface),
                    maxLines = 1, autoSize = TextAutoSize.StepBased(minFontSize = 24.sp, maxFontSize = size),
                )
                Text(CurrencyCatalog.symbol(vm.typedCurrency), Modifier.alignByBaseline(), fontSize = 22.sp, color = HamyonTheme.colors.mute)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (draft.type != RecordType.Transfer) CurrencyChip(vm, book, onUnknownCurrency)
                if (book.templates.isNotEmpty()) {
                    Box {
                        Chip(stringResource(R.string.from_template)) { templates = true }
                        DropdownMenu(templates, { templates = false }) {
                            book.templates.forEach { template ->
                                DropdownMenuItem(text = { Text(template.name) }, onClick = { templates = false; vm.applyTemplate(template) })
                            }
                        }
                    }
                }
            }
            if (draft.type != RecordType.Transfer && vm.paidInOtherCurrency && book.currencies.none { it.code == vm.typedCurrency }) {
                MissingCurrencyCard(vm.typedCurrency, vm.fromCurrency)
            }
        }
        BigKeypad(vm.amountText) { vm.amountText = it }
    }
}

/** Чип с кодом валюты: валюты книги и «Другая валюта» со всеми остальными. */
@Composable
private fun CurrencyChip(vm: RecordFormViewModel, book: Book, onUnknown: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    var all by remember { mutableStateOf(false) }
    Box {
        Chip(vm.typedCurrency) { all = false; open = true }
        DropdownMenu(open, { open = false }) {
            if (all) {
                CurrencyCatalog.all.filter { entry -> book.currencies.none { it.code == entry.code } }.forEach { entry ->
                    DropdownMenuItem(text = { Text("${entry.code} · ${entry.name}") }, onClick = { open = false; onUnknown(entry.code) })
                }
            } else {
                book.currencies.forEach { currency ->
                    DropdownMenuItem(
                        text = { Text("${currency.code} · ${CurrencyCatalog.name(currency.code)}") },
                        onClick = { open = false; vm.paidCurrency = if (currency.code == vm.fromCurrency) null else currency.code },
                    )
                }
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.other_currency)) },
                    trailingIcon = { Icon(Glyphs.Right, contentDescription = null) },
                    onClick = { all = true },
                )
            }
        }
    }
}

@Composable
private fun Chip(title: String, onClick: () -> Unit) {
    val c = HamyonTheme.colors
    Box(
        Modifier.clip(HamyonShape.S).border(1.dp, c.stroke, HamyonShape.S).clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 9.dp),
    ) { Text(title, fontSize = HamyonType.Label, fontWeight = FontWeight.SemiBold, color = c.accent, maxLines = 1) }
}

/** Что уже выбрано: сумма и выбор предыдущего шага. */
@Composable
private fun Summary(vm: RecordFormViewModel, book: Book, step: Step) {
    val c = HamyonTheme.colors
    val fmt = LocalMoneyFormat.current
    val draft = vm.draft
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        Modifier.fillMaxWidth().clip(HamyonShape.M).background(c.card).heightIn(min = 46.dp).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(fmt.money(Money.parse(vm.amountText) ?: 0, vm.typedCurrency), Modifier.weight(1f), fontSize = HamyonType.Heading, fontWeight = FontWeight.Bold, maxLines = 1)
        if (draft.type == RecordType.Expense && step == Step.From) {
            book.category(draft.categoryID)?.let {
                IconBadge(it.icon, tagColor(it.color), 26.dp)
                Text(it.name, Modifier.widthIn(max = 180.dp), color = muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if ((draft.type == RecordType.Income && step == Step.Category) || (draft.type == RecordType.Transfer && step == Step.To)) {
            book.account(draft.accountID)?.let {
                AccountBadge(it, 26.dp)
                Text(it.name + if (draft.type == RecordType.Transfer) " →" else "", Modifier.widthIn(max = 180.dp), color = muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** Заплачено в другой валюте: сколько списалось со счёта. */
@Composable
private fun DebitedField(vm: RecordFormViewModel) {
    if (vm.draft.type == RecordType.Transfer || !vm.paidInOtherCurrency) return
    Card(Modifier.fillMaxWidth(), padding = PaddingValues(14.dp)) {
        OutlinedAmountField(
            value = vm.debitedText, onChange = { vm.debitedText = Money.sanitize(it) }, tint = HamyonTheme.colors.accent,
            label = stringResource(R.string.debited_from_in, CurrencyCatalog.symbol(vm.fromCurrency)), placeholder = vm.suggestedDebit(), size = 20.sp,
        )
    }
}

/** Перевод между валютами: сколько пришло на второй счёт. */
@Composable
private fun ArrivedField(vm: RecordFormViewModel, book: Book) {
    if (!vm.crossCurrency) return
    Card(Modifier.fillMaxWidth(), padding = PaddingValues(14.dp)) {
        OutlinedAmountField(
            value = vm.toAmountText, onChange = { vm.toAmountText = Money.sanitize(it) }, tint = HamyonTheme.colors.accent,
            label = stringResource(
                R.string.arrived_to_in, book.account(vm.draft.toAccountID)?.name ?: stringResource(R.string.account_word),
                CurrencyCatalog.symbol(vm.toCurrency),
            ),
            placeholder = vm.suggestedToAmount(), size = 20.sp,
        )
    }
}

/** Дата, подробности и фото на последнем шаге. */
@Composable
private fun Extras(vm: RecordFormViewModel, book: Book, onLabels: () -> Unit) {
    FormSection {
        DateTimePills(vm.draft.date) { vm.draft = vm.draft.copy(date = it) }
        // Времени покупки в сообщении банка не было: подставлено время получения, его нужно поправить.
        if (vm.suggestion != null && !vm.suggestion.dateFromText) {
            Text(stringResource(R.string.bank_date_hint), fontSize = HamyonType.Label, color = HamyonTheme.colors.loan, modifier = Modifier.padding(vertical = 8.dp))
        }
        DetailsRows(vm, book, verticalChevron = true, onLabels = onLabels)
    }
    // Фото видно сразу, не открывая подробности.
    PhotoSection(vm, inline = true)
}
