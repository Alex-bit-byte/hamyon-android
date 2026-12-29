package com.azizov.hamyon.ui.screens

import com.azizov.hamyon.ui.format.recordDeletionMessage
import kotlinx.coroutines.launch
import com.azizov.hamyon.logic.lastCategoryFor
import com.azizov.hamyon.logic.CardAccounts
import com.azizov.hamyon.logic.PaymentKind
import com.azizov.hamyon.logic.PaymentSuggestion
import com.azizov.hamyon.ui.components.dismissInputOnTap
import com.azizov.hamyon.ui.components.guardBack
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.azizov.hamyon.ui.components.AppDialogSheet
import com.azizov.hamyon.ui.components.DateTimePills
import com.azizov.hamyon.ui.components.DialogChoice
import com.azizov.hamyon.ui.components.FormTextField
import com.azizov.hamyon.ui.components.HeaderCapsule
import com.azizov.hamyon.ui.components.MessageDialog
import com.azizov.hamyon.ui.components.SegmentedChoice
import com.azizov.hamyon.ui.format.IconCatalog
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.Icons
import androidx.compose.material3.LocalContentColor
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import com.azizov.hamyon.ui.format.Glyphs
import androidx.compose.material3.Icon
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.azizov.hamyon.R
import com.azizov.hamyon.data.AppContainer
import com.azizov.hamyon.data.PhotoRepository
import com.azizov.hamyon.logic.Account
import com.azizov.hamyon.logic.Book
import com.azizov.hamyon.logic.Category
import com.azizov.hamyon.logic.CategoryKind
import com.azizov.hamyon.logic.Id
import com.azizov.hamyon.logic.Money
import com.azizov.hamyon.logic.PaymentType
import com.azizov.hamyon.logic.PlusFeature
import com.azizov.hamyon.logic.Record
import com.azizov.hamyon.logic.RecordLabel
import com.azizov.hamyon.logic.RecordStatus
import com.azizov.hamyon.logic.RecordTemplate
import com.azizov.hamyon.logic.RecordType
import com.azizov.hamyon.logic.Store
import com.azizov.hamyon.logic.account
import com.azizov.hamyon.logic.category
import com.azizov.hamyon.logic.children
import com.azizov.hamyon.logic.convert
import com.azizov.hamyon.logic.currencyOf
import com.azizov.hamyon.logic.label
import com.azizov.hamyon.logic.rate
import com.azizov.hamyon.logic.sortedAccounts
import com.azizov.hamyon.logic.topCategories
import com.azizov.hamyon.ui.LocalContainer
import com.azizov.hamyon.ui.LocalNavigator
import com.azizov.hamyon.ui.bookState
import com.azizov.hamyon.ui.components.DropdownRow
import com.azizov.hamyon.ui.components.FormSection
import com.azizov.hamyon.ui.components.IconBadge
import com.azizov.hamyon.ui.components.PickerRow
import com.azizov.hamyon.ui.components.SubScreen
import com.azizov.hamyon.ui.components.recordTint
import com.azizov.hamyon.ui.components.recordTypeTitle
import com.azizov.hamyon.ui.format.CurrencyCatalog
import com.azizov.hamyon.ui.format.LocalMoneyFormat
import com.azizov.hamyon.ui.theme.HamyonTheme
import com.azizov.hamyon.ui.theme.tagColor
import java.time.Instant
import java.util.UUID
import com.azizov.hamyon.ui.theme.HamyonType
import com.azizov.hamyon.ui.theme.HamyonShape

@Composable
fun paymentTypeTitle(type: PaymentType): String = stringResource(
    when (type) {
        PaymentType.Cash -> R.string.pay_cash
        PaymentType.DebitCard -> R.string.pay_debit
        PaymentType.CreditCard -> R.string.pay_credit
        PaymentType.BankTransfer -> R.string.pay_bank
        PaymentType.Mobile -> R.string.pay_mobile
        PaymentType.Web -> R.string.pay_web
        PaymentType.Voucher -> R.string.pay_voucher
    },
)

@Composable
fun statusTitle(status: RecordStatus): String = stringResource(
    when (status) {
        RecordStatus.Cleared -> R.string.status_cleared
        RecordStatus.Pending -> R.string.status_pending
        RecordStatus.Reconciled -> R.string.status_reconciled
    },
)

/** Состояние формы записи; живёт в ViewModel, чтобы пережить поворот экрана. */
/** Запись, заполненная по предложению: тип, счёт (по карте или по валюте), получатель, категория как в прошлый раз, дата. */
internal fun suggestedRecord(book: Book, s: PaymentSuggestion, cardAccounts: Map<String, Id>): Record {
    val type = when (s.kind) { PaymentKind.Expense -> RecordType.Expense; PaymentKind.Income -> RecordType.Income; PaymentKind.Transfer -> RecordType.Transfer }
    val accounts = book.sortedAccounts()
    fun byCard(card: String?): Id? = card?.let { cardAccounts[it] }?.takeIf { id -> accounts.any { it.id == id } }
    val account = byCard(s.cards.firstOrNull())
        ?: s.currency?.let { code -> accounts.firstOrNull { book.currencyOf(it.id) == code }?.id }
        ?: accounts.firstOrNull()?.id ?: UUID.randomUUID()
    val to = if (type == RecordType.Transfer) byCard(s.cards.getOrNull(1))?.takeIf { it != account } else null
    return Record(
        type = type, amount = 0, accountID = account, toAccountID = to,
        categoryID = if (type == RecordType.Transfer) null else book.lastCategoryFor(s.payee, type),
        date = s.date, payee = s.payee,
    )
}

/** Валюта сообщения, если она не совпадает с валютой счёта: тогда сумма вводится в ней и пересчитывается по курсу. */
internal fun suggestedPaidCurrency(book: Book, accountId: Id, s: PaymentSuggestion): String? {
    val code = s.currency ?: return null
    if (s.kind == PaymentKind.Transfer) return null
    // Валюты может не быть среди валют книги: форма предложит её добавить с курсом.
    return code.takeIf { it != book.currencyOf(accountId) }
}

class RecordFormViewModel(
    private val store: Store, private val photos: PhotoRepository, existing: Record?, type: RecordType, accountId: Id?,
    /** Предложение по банковскому сообщению: заполняет сумму, тип, счёт, получателя, категорию и дату. */
    val suggestion: PaymentSuggestion? = null,
    /** Карты, уже привязанные к счетам (из настроек). */
    cardAccounts: Map<String, Id> = emptyMap(),
    /** Сумма, уже набранная в калькуляторе виджета или посчитанная по списку покупок. */
    startAmount: String = "",
    /** Список покупок, из которого записывают расход: после записи купленное из него уходит. */
    val shoppingId: Id? = null,
) : ViewModel() {
    val isNew = existing == null
    private val fromSuggestion: Record? = if (existing == null) suggestion?.let { suggestedRecord(store.current, it, cardAccounts) } else null
    private val original: Record = existing ?: fromSuggestion ?: Record(
        type = type, amount = 0,
        accountID = accountId ?: store.current.sortedAccounts().firstOrNull()?.id ?: UUID.randomUUID(),
        date = Instant.now(),
    )
    private val book: Book get() = store.current

    private var draftState by mutableStateOf(original)
    private var amountState by mutableStateOf(
        suggestion?.takeIf { fromSuggestion != null }?.let { Money.editable(it.amount) }
            ?: Money.editable(original.originalAmount ?: original.amount).ifEmpty { Money.sanitize(startAmount) },
    )
    private var paidState by mutableStateOf(
        suggestion?.takeIf { fromSuggestion != null }?.let { suggestedPaidCurrency(store.current, original.accountID, it) }
            ?: if (original.originalAmount == null) null else original.originalCurrency,
    )
    var toAmountText by mutableStateOf(original.toAmount?.let { Money.editable(it) } ?: "")
    var debitedText by mutableStateOf(if (original.originalAmount == null) "" else Money.editable(original.amount))

    var draft: Record
        get() = draftState
        set(value) = recounting { draftState = value }
    var amountText: String
        get() = amountState
        set(value) = recounting { amountState = value }
    var paidCurrency: String?
        get() = paidState
        set(value) = recounting { paidState = value }

    var showDetails by mutableStateOf((!isNew || fromSuggestion != null) && (original.note.isNotEmpty() || original.payee.isNotEmpty() || original.labelIDs.isNotEmpty()))
    var problem by mutableStateOf<Int?>(null)
    /** Готовый текст вместо `problem`, когда в нём есть подстановка. */
    var problemText by mutableStateOf<String?>(null)

    /** Валюта, курс которой сейчас вводят вручную: появится в книге — станет валютой суммы. */
    var waitingCurrency by mutableStateOf<String?>(null)
    /** Счета до перехода к созданию нового и куда его выбрать (`true` — «Куда»). */
    var newAccount by mutableStateOf<Pair<Set<Id>, Boolean>?>(null)

    init {
        // Цены в списке — в основной валюте; если счёт в другой, сумма остаётся в основной и пересчитывается.
        val base = store.current.baseCurrency
        if (shoppingId != null && base != store.current.currencyOf(original.accountID)) paidCurrency = base
    }

    /** Списанное и пришедшее в другой валюте относятся к той сумме, для которой их набрали: новая сумма или валюта считается по курсу заново. */
    private inline fun recounting(change: () -> Unit) {
        val paid = Triple(amountState, typedCurrency, fromCurrency)
        val moved = Triple(amountState, fromCurrency, toCurrency)
        change()
        if (paid != Triple(amountState, typedCurrency, fromCurrency)) debitedText = ""
        if (moved != Triple(amountState, fromCurrency, toCurrency)) toAmountText = ""
    }

    /** Всё, что набирает пользователь. Суммы числами: «5» и «5,00» — одно и то же. */
    private data class Entry(val record: Record, val amount: Long, val debited: Long, val arrived: Long, val currency: String?)

    private fun entry() = Entry(draft, Money.parse(amountText) ?: 0, Money.parse(debitedText) ?: 0, Money.parse(toAmountText) ?: 0, paidCurrency)

    /** Фото, сохранённые, пока форма открыта: отмена убирает их снова. */
    private val addedPhotos = mutableStateListOf<String>()
    private val originalPhotos = original.photoNames

    val fromCurrency: String get() = book.currencyOf(draft.accountID)
    val toCurrency: String get() = book.currencyOf(draft.toAccountID)
    val crossCurrency: Boolean get() = draft.type == RecordType.Transfer && draft.toAccountID != null && fromCurrency != toCurrency
    val typedCurrency: String get() = if (draft.type == RecordType.Transfer) fromCurrency else (paidCurrency ?: fromCurrency)
    val paidInOtherCurrency: Boolean get() = typedCurrency != fromCurrency

    fun suggestedDebit(): String {
        val typed = Money.parse(amountText)?.takeIf { it > 0 } ?: return "0"
        return Money.editable(book.convert(typed, typedCurrency, fromCurrency))
    }

    fun suggestedToAmount(): String {
        val amount = Money.parse(amountText) ?: return ""
        val inBase = Money.decimal(amount).multiply(book.rate(fromCurrency))
        return Money.editable(Money.minor(inBase.divide(book.rate(toCurrency), java.math.MathContext(38))))
    }

    // Сумма из калькулятора виджета уже набрана руками, поэтому начальной считается пустая.
    private val opened = entry().let { if (isNew && suggestion == null && shoppingId == null && startAmount.isNotEmpty()) it.copy(amount = 0) else it }

    /**
     * Введено ли что-то с открытия формы. Один переключатель типа у новой записи не стоит вопроса, и сумма,
     * пока открыт первый шаг ([pastAmount] = false), тоже.
     */
    fun isDirty(pastAmount: Boolean = true): Boolean {
        val now = entry()
        var before = opened
        if (isNew) before = before.copy(record = before.record.copy(type = now.record.type))
        if (isNew && !pastAmount) before = before.copy(amount = now.amount, debited = now.debited, arrived = now.arrived, currency = now.currency)
        return before != now || addedPhotos.isNotEmpty()
    }

    /** Курс новой валюты из интернета; валюта добавляется в книгу и становится валютой суммы. */
    fun addCurrencyFromInternet(code: String, failed: String) {
        viewModelScope.launch {
            val rate = com.azizov.hamyon.system.RatesClient.fetch()?.rate(code, store.current.baseCurrency)
            if (rate == null) problemText = failed else { store.setRate(code, rate); paidCurrency = code }
        }
    }

    fun setType(type: RecordType) {
        var next = draft.copy(type = type)
        val category = book.category(next.categoryID)
        if (category != null && category.kind != (if (type == RecordType.Income) CategoryKind.Income else CategoryKind.Expense)) next = next.copy(categoryID = null)
        if (type == RecordType.Transfer && next.toAccountID == next.accountID) next = next.copy(toAccountID = null)
        draft = next
    }

    fun setAccount(id: Id) {
        var next = draft.copy(accountID = id)
        if (next.toAccountID == id) next = next.copy(toAccountID = null)
        draft = next
        if (paidCurrency == book.currencyOf(id)) paidCurrency = null
    }

    fun applyTemplate(template: RecordTemplate) {
        paidCurrency = null
        draft = draft.copy(
            type = template.type,
            accountID = template.accountID?.takeIf { book.account(it) != null } ?: draft.accountID,
            toAccountID = template.toAccountID?.takeIf { book.account(it) != null }, categoryID = template.categoryID,
            payee = template.payee, note = template.note, labelIDs = template.labelIDs, paymentType = template.paymentType,
        )
        debitedText = ""
        if (template.amount > 0) amountText = Money.editable(template.amount)
    }

    /** Сохраняет запись. Возвращает true, если всё верно; иначе в `problem` лежит номер сообщения. */
    fun save(): Boolean {
        val amount = Money.parse(amountText)?.takeIf { it > 0 }
        if (amount == null) { problem = R.string.err_amount; return false }
        if (book.account(draft.accountID) == null) { problem = R.string.err_account; return false }
        if (draft.type != RecordType.Transfer && paidInOtherCurrency && book.currencies.none { it.code == typedCurrency }) { problem = R.string.err_currency_missing; return false }
        if (draft.type != RecordType.Transfer && book.category(draft.categoryID) == null) { problem = R.string.err_category; return false }
        var record = draft.copy(amount = amount, originalAmount = null, originalCurrency = null)
        if (record.type != RecordType.Transfer && paidInOtherCurrency) {
            // Счёт двигается на пересчитанную сумму; что заплачено, хранится для списка.
            val typedDebit = Money.parse(debitedText) ?: 0
            val converted = if (typedDebit > 0) typedDebit else book.convert(amount, typedCurrency, fromCurrency)
            if (converted <= 0) { problem = R.string.err_small_amount; return false }
            record = record.copy(amount = converted, originalAmount = amount, originalCurrency = typedCurrency)
        }
        if (record.type == RecordType.Transfer) {
            val to = record.toAccountID
            if (to == null || to == record.accountID || book.account(to) == null) { problem = R.string.err_transfer_target; return false }
            record = if (crossCurrency) {
                val typed = Money.parse(toAmountText)?.takeIf { it > 0 }
                record.copy(toAmount = typed ?: Money.parse(suggestedToAmount()))
            } else record.copy(toAmount = null)
        }
        store.save(record)
        // Фото, снятые с записи, уходят; добавленные остаются.
        photos.delete((originalPhotos + addedPhotos).filter { it !in record.photoNames })
        addedPhotos.clear()
        draft = record
        return true
    }

    fun delete() = store.deleteRecord(draft.id)

    fun duplicate() = store.duplicate(draft.id)

    /** Уже сохранённый файл фото прикрепляется к записи. */
    fun attach(name: String) {
        draft = draft.copy(photos = draft.photoNames + name)
        addedPhotos += name
    }

    fun removePhoto(name: String) {
        draft = draft.copy(photos = (draft.photoNames - name).ifEmpty { null })
        if (name in addedPhotos) { photos.delete(listOf(name)); addedPhotos.remove(name) }
    }

    /** Отмена формы: фото, сохранённые в ней и не бывшие у записи, удаляются. */
    fun discard() {
        photos.delete(addedPhotos.filter { it !in originalPhotos })
        addedPhotos.clear()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
/** Запись по сообщению банка сохранена: карта запоминается за счётом, само предложение уходит. */
internal fun acceptSuggestion(container: AppContainer, vm: RecordFormViewModel) {
    val done = vm.suggestion ?: return
    var cards = container.settings.current.cardAccounts
    done.cards.firstOrNull()?.let { cards = CardAccounts.with(cards, it, vm.draft.accountID) }
    vm.draft.toAccountID?.let { to -> done.cards.getOrNull(1)?.let { cards = CardAccounts.with(cards, it, to) } }
    container.settings.update { it.copy(cardAccounts = cards) }
    container.suggestions.markAccepted(vm.draft.id.toString())
    container.dismissSuggestion(done.id)
}

@Composable
fun RecordFormScreen(recordId: String, type: String, accountId: String, suggestionId: String = "", pickTemplate: Boolean = false, startAmount: String = "", shoppingId: String = "", onClose: () -> Unit, onSaved: () -> Unit = onClose) {
    val container = LocalContainer.current
    val nav = LocalNavigator.current
    val book by bookState()
    val fmt = LocalMoneyFormat.current
    val existing = remember(recordId) { recordId.takeIf { it.isNotEmpty() }?.let { id -> container.store.current.records.firstOrNull { it.id.toString() == id } } }
    val suggestion = remember(suggestionId) { suggestionId.takeIf { it.isNotEmpty() }?.let { container.suggestions.get(it) } }
    val vm: RecordFormViewModel = viewModel(
        key = "record-$recordId-$type-$accountId-$suggestionId-$startAmount-$shoppingId",
        factory = viewModelFactory {
            initializer {
                RecordFormViewModel(
                    container.store, container.photos, existing,
                    when (type) { "income" -> RecordType.Income; "transfer" -> RecordType.Transfer; else -> RecordType.Expense },
                    accountId.takeIf { it.isNotEmpty() }?.let { runCatching { UUID.fromString(it) }.getOrNull() },
                    suggestion, CardAccounts.parse(container.settings.current.cardAccounts), startAmount,
                    shoppingId.takeIf { it.isNotEmpty() }?.let { runCatching { UUID.fromString(it) }.getOrNull() },
                )
            }
        },
    )
    // Новую запись, в том числе по сообщению банка, приложение ведёт по шагам; исправление — одна форма.
    if (vm.isNew) {
        RecordWizard(vm, book, onClose, pickTemplate, onSaved)
        return
    }
    ClassicRecordForm(vm, book, onClose)
}

/** Исправление записи одной формой, как `classicForm` на iPhone. */
@Composable
private fun ClassicRecordForm(vm: RecordFormViewModel, book: Book, onClose: () -> Unit) {
    val container = LocalContainer.current
    val context = LocalContext.current
    val draft = vm.draft
    val c = HamyonTheme.colors
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    var confirmDelete by remember { mutableStateOf(false) }
    var pickCategory by remember { mutableStateOf(false) }
    var pickLabels by remember { mutableStateOf(false) }
    val accounts = remember(book, draft.accountID, draft.toAccountID) {
        val list = book.sortedAccounts().toMutableList()
        for (id in listOfNotNull(draft.accountID, draft.toAccountID)) if (list.none { it.id == id }) book.account(id)?.let { list += it }
        list
    }
    val tint = recordTint(draft.type)
    fun accountName(account: Account) = "${account.name} · ${CurrencyCatalog.symbol(account.currency)}"

    val pad = remember { com.azizov.hamyon.ui.components.AmountPadState() }
    val leave = guardBack(vm.isDirty(), false) { vm.discard(); onClose() }

    androidx.compose.runtime.CompositionLocalProvider(com.azizov.hamyon.ui.components.LocalAmountPad provides pad) {
    com.azizov.hamyon.ui.components.KeyboardHost(pad) {
    SubScreen(
        title = stringResource(R.string.record_edit),
        onBack = leave,
        actions = { HeaderCapsule(stringResource(R.string.save), { if (vm.save()) onClose() }) },
        sheet = true,
    ) { padding ->
        Column(
            Modifier.fillMaxSize().dismissInputOnTap().verticalScroll(rememberScrollState()).padding(padding).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            FormSection {
                SegmentedChoice(RecordType.entries.map { it to recordTypeTitle(it) }, draft.type, { vm.setType(it) }, Modifier.padding(vertical = 10.dp))
                Row(Modifier.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedAmountField(
                        value = vm.amountText, onChange = { vm.amountText = Money.sanitize(it) }, tint = tint,
                        label = null, modifier = Modifier.weight(1f), size = 34.sp,
                    )
                    Text(CurrencyCatalog.symbol(vm.typedCurrency), Modifier.padding(start = 10.dp), fontSize = HamyonType.Title, fontWeight = FontWeight.SemiBold, color = tint.copy(alpha = 0.8f))
                }
                if (draft.type != RecordType.Transfer && (book.currencies.size > 1 || vm.paidInOtherCurrency)) {
                    if (vm.paidInOtherCurrency && book.currencies.none { it.code == vm.typedCurrency }) {
                        MissingCurrencyCard(vm.typedCurrency, vm.fromCurrency)
                    }
                    CurrencyRow(vm, book)
                    if (vm.paidInOtherCurrency) {
                        Row(Modifier.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(R.string.debited_from_account), Modifier.weight(1f), color = muted)
                            OutlinedAmountField(
                                value = vm.debitedText, onChange = { vm.debitedText = Money.sanitize(it) }, tint = tint,
                                label = null, placeholder = vm.suggestedDebit(), modifier = Modifier.weight(1f),
                                size = 20.sp, align = androidx.compose.ui.text.style.TextAlign.End,
                            )
                            Text(CurrencyCatalog.symbol(vm.fromCurrency), Modifier.padding(start = 10.dp), color = muted)
                        }
                    }
                }
                if (vm.crossCurrency) {
                    Row(Modifier.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedAmountField(
                            value = vm.toAmountText, onChange = { vm.toAmountText = Money.sanitize(it) }, tint = tint,
                            label = stringResource(R.string.arrived_to, book.account(draft.toAccountID)?.name ?: stringResource(R.string.account_word)),
                            placeholder = vm.suggestedToAmount(), modifier = Modifier.weight(1f), size = HamyonType.Title,
                        )
                        Text(CurrencyCatalog.symbol(vm.toCurrency), Modifier.padding(start = 10.dp), color = muted)
                    }
                }
            }

            FormSection {
                DropdownRow(
                    title = stringResource(if (draft.type == RecordType.Transfer) R.string.from_account else R.string.account),
                    value = book.account(draft.accountID)?.let { accountName(it) } ?: "",
                    options = accounts.map { it.id to accountName(it) },
                    onSelect = { vm.setAccount(it) },
                    icon = { Icon(IconCatalog.vector("wallet.bifold"), contentDescription = null, tint = c.accent, modifier = Modifier.size(22.dp)) },
                )
                if (draft.type == RecordType.Transfer) {
                    DropdownRow(
                        title = stringResource(R.string.to_account),
                        value = book.account(draft.toAccountID)?.let { accountName(it) } ?: stringResource(R.string.choose),
                        options = accounts.filter { it.id != draft.accountID }.map { it.id to accountName(it) },
                        onSelect = { vm.draft = vm.draft.copy(toAccountID = it) },
                        icon = { Icon(Glyphs.Right, contentDescription = null, tint = c.accent, modifier = Modifier.size(22.dp)) },
                    )
                } else {
                    val category = book.category(draft.categoryID)
                    PickerRow(
                        stringResource(R.string.category), category?.name ?: stringResource(R.string.choose),
                        icon = { IconBadge(category?.icon ?: "square.grid.2x2", category?.let { tagColor(it.color) } ?: c.accent, 30.dp) },
                    ) { pickCategory = true }
                }
                DateTimePills(draft.date) { vm.draft = vm.draft.copy(date = it) }
            }

            FormSection { DetailsRows(vm, book) { pickLabels = true } }

            PhotoSection(vm)

            FormSection {
                ActionRow(Glyphs.Copy, stringResource(R.string.save_and_copy), c.accent) { if (vm.save()) { vm.duplicate(); onClose() } }
                ActionRow(Glyphs.Trash, stringResource(R.string.delete_record), c.expense) { confirmDelete = true }
            }
        }
    }
    }
    }

    if (pickCategory) {
        CategoryPickerDialog(
            kind = if (draft.type == RecordType.Income) CategoryKind.Income else CategoryKind.Expense,
            selection = draft.categoryID,
            onPick = { vm.draft = vm.draft.copy(categoryID = it); pickCategory = false },
            onDismiss = { pickCategory = false },
        )
    }
    if (pickLabels) {
        LabelPickerDialog(draft.labelIDs, { vm.draft = vm.draft.copy(labelIDs = it) }, { pickLabels = false })
    }
    RecordProblem(vm)
    if (confirmDelete) {
        AppDialogSheet(
            stringResource(R.string.delete_record_title),
            recordDeletionMessage(context, container.store.current, vm.draft.id),
            listOf(DialogChoice(stringResource(R.string.delete), Glyphs.Trash) { vm.delete(); onClose() }),
            onDismiss = { confirmDelete = false },
        )
    }
}

/** «Проверьте запись»: что мешает сохранить. */
@Composable
internal fun RecordProblem(vm: RecordFormViewModel) {
    val text = vm.problemText ?: vm.problem?.let { stringResource(it) } ?: return
    MessageDialog(text, { vm.problem = null; vm.problemText = null }, title = stringResource(R.string.check_record))
}

/** Получатель, заметка, метки, способ оплаты и статус под строкой «Подробности». */
@Composable
internal fun DetailsRows(vm: RecordFormViewModel, book: Book, verticalChevron: Boolean = false, onLabels: () -> Unit) {
    val draft = vm.draft
    PickerRow(stringResource(R.string.details), "", expanded = vm.showDetails, vertical = verticalChevron) { vm.showDetails = !vm.showDetails }
    if (vm.showDetails) {
        FormTextField(draft.payee, { vm.draft = vm.draft.copy(payee = it) }, stringResource(R.string.payee_hint))
        FormTextField(draft.note, { vm.draft = vm.draft.copy(note = it) }, stringResource(R.string.note_hint), singleLine = false)
        PickerRow(
            stringResource(R.string.labels),
            draft.labelIDs.mapNotNull { book.label(it)?.name }.joinToString(", ").ifEmpty { stringResource(R.string.labels_none) },
            icon = { Icon(IconCatalog.vector("tag"), contentDescription = null, tint = HamyonTheme.colors.accent, modifier = Modifier.size(22.dp)) },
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

/** Капсула «Валюта: TJS»: в другой валюте, чем у счёта, ниже показывается пересчитанная сумма. */
@Composable
private fun CurrencyRow(vm: RecordFormViewModel, book: Book) {
    val c = HamyonTheme.colors
    var open by remember { mutableStateOf(false) }
    val spoken = stringResource(R.string.currency_amount, CurrencyCatalog.name(vm.typedCurrency))
    Row(Modifier.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box {
            Row(
                Modifier.clip(CircleShape).background(c.accent.copy(alpha = 0.14f)).clickable { open = true }
                    .semantics { contentDescription = spoken }.padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(stringResource(R.string.currency_label, vm.typedCurrency), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = c.accent, maxLines = 1)
                Icon(Glyphs.Down, contentDescription = null, tint = c.accent, modifier = Modifier.size(16.dp))
            }
            DropdownMenu(open, { open = false }) {
                book.currencies.forEach { currency ->
                    DropdownMenuItem(
                        text = { Text("${currency.code} · ${CurrencyCatalog.name(currency.code)}") },
                        trailingIcon = { if (currency.code == vm.typedCurrency) Icon(Glyphs.Check, contentDescription = null) },
                        onClick = { open = false; vm.paidCurrency = if (currency.code == vm.fromCurrency) null else currency.code },
                    )
                }
            }
        }
        if (vm.paidInOtherCurrency) {
            Text(stringResource(R.string.currency_hint), Modifier.weight(1f), fontSize = HamyonType.Caption, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
        }
    }
}

@Composable
private fun ActionRow(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, tint: androidx.compose.ui.graphics.Color, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).heightIn(min = 48.dp).padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Text(title, color = tint)
    }
}

/** Поле суммы: крупная ячейка, которую набирают на клавиатуре под формой. */
@Composable
fun OutlinedAmountField(
    value: String,
    onChange: (String) -> Unit,
    tint: androidx.compose.ui.graphics.Color,
    label: String?,
    modifier: Modifier = Modifier,
    placeholder: String = "0",
    decimals: Int = 2,
    autoActivate: Boolean = false,
    size: androidx.compose.ui.unit.TextUnit? = null,
    align: androidx.compose.ui.text.style.TextAlign = androidx.compose.ui.text.style.TextAlign.Start,
) {
    com.azizov.hamyon.ui.components.AmountCell(value, onChange, tint, modifier, placeholder, label, decimals = decimals, autoActivate = autoActivate, size = size, align = align)
}

/** Два уровня категорий: верхние сеткой, нажатие на ту, у которой есть подкатегории, открывает их. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryPickerDialog(kind: CategoryKind, selection: Id?, onPick: (Id) -> Unit, onDismiss: () -> Unit, allowParentOnly: Boolean = true) {
    val book by bookState()
    val container = LocalContainer.current
    val nav = LocalNavigator.current
    var opened by remember { mutableStateOf(book.category(selection)?.parentID?.let { book.category(it) }) }
    androidx.compose.material3.ModalBottomSheet(onDismissRequest = onDismiss, containerColor = HamyonTheme.colors.top) {
        Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val parent = opened
            SheetTitle(parent?.name ?: stringResource(R.string.category))
            if (parent != null) {
                TextButton(onClick = { opened = null }) { Icon(Glyphs.Left, contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.all_categories)) }
                CategoryGrid(
                    listOf(parent to stringResource(R.string.whole_category)) +
                        book.children(parent.id).filter { !it.hidden }.map { it to it.name },
                    selection, locked = { it.parentID != null && !container.entitlements.isPlus && selection != it.id },
                    onPick = { cat, isLocked -> if (isLocked) nav.paywall("Subcategories") else onPick(cat.id) },
                )
            } else {
                CategoryGrid(
                    book.topCategories(kind).filter { !it.hidden }.map { it to it.name }, selection, locked = { false },
                    onPick = { cat, _ -> if (book.children(cat.id).isNotEmpty()) opened = cat else onPick(cat.id) },
                )
            }
        }
    }
}

@Composable
private fun CategoryGrid(
    items: List<Pair<Category, String>>,
    selection: Id?,
    locked: (Category) -> Boolean,
    onPick: (Category, Boolean) -> Unit,
) {
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        items.chunked(4).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { (category, title) ->
                    val isLocked = locked(category)
                    Column(
                        Modifier.weight(1f).clickable { onPick(category, isLocked) }.padding(4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box {
                            val tint = tagColor(category.color)
                            Box(
                                Modifier.size(54.dp).clip(CircleShape).background(if (selection == category.id) tint else tint.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center,
                            ) { Icon(com.azizov.hamyon.ui.format.IconCatalog.vector(category.icon), contentDescription = null, tint = if (selection == category.id) androidx.compose.ui.graphics.Color.White else tint) }
                            if (isLocked) Icon(Glyphs.Lock, contentDescription = null, modifier = Modifier.align(Alignment.BottomEnd).size(16.dp))
                        }
                        Text(title, fontSize = HamyonType.Label, maxLines = 2, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.padding(top = 4.dp))
                    }
                }
                repeat(4 - row.size) { androidx.compose.foundation.layout.Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun SheetTitle(text: String) {
    Text(text, Modifier.fillMaxWidth(), fontWeight = FontWeight.SemiBold, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
}

/** Метки списком, не больше пяти, с полем для новой. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LabelPickerDialog(selection: List<Id>, onChange: (List<Id>) -> Unit, onDismiss: () -> Unit) {
    val book by bookState()
    val store = LocalContainer.current.store
    var newName by remember { mutableStateOf("") }
    androidx.compose.material3.ModalBottomSheet(onDismissRequest = onDismiss, containerColor = HamyonTheme.colors.top) {
        Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SheetTitle(stringResource(R.string.labels))
            val labels = book.labels.filter { !it.archived || it.id in selection }
            if (labels.isEmpty()) Text(stringResource(R.string.labels_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
            labels.forEach { label ->
                Row(
                    Modifier.fillMaxWidth().clickable {
                        onChange(if (label.id in selection) selection - label.id else if (selection.size < Record.MAX_LABELS) selection + label.id else selection)
                    }.padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(Modifier.size(12.dp).clip(CircleShape).background(tagColor(label.color)))
                    Text(label.name, Modifier.weight(1f))
                    if (label.id in selection) Icon(Glyphs.Check, contentDescription = null, tint = HamyonTheme.colors.accent)
                }
            }
            Text(stringResource(R.string.labels_footer, Record.MAX_LABELS), fontSize = HamyonType.Label, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FormTextField(newName, { newName = it }, stringResource(R.string.new_label), Modifier.weight(1f))
                TextButton(
                    enabled = newName.isNotBlank(),
                    onClick = {
                        val label = RecordLabel(name = newName.trim(), color = book.labels.size)
                        store.save(label)
                        if (selection.size < Record.MAX_LABELS) onChange(selection + label.id)
                        newName = ""
                    },
                ) { Text(stringResource(R.string.add)) }
            }
        }
    }
}

/** Валюты платежа нет среди валют книги: добавить её с курсом из интернета или ввести курс вручную. */
@Composable
internal fun MissingCurrencyCard(code: String, accountCurrency: String) {
    val container = LocalContainer.current
    val nav = LocalNavigator.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var loading by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(R.string.rates_currency_missing, code), fontSize = HamyonType.Label, color = MaterialTheme.colorScheme.onSurfaceVariant)
        androidx.compose.material3.TextButton(
            enabled = !loading,
            onClick = {
                loading = true; message = context.getString(R.string.rates_updating)
                scope.launch {
                    val rates = com.azizov.hamyon.system.RatesClient.fetch()
                    loading = false
                    // Курс считается к основной валюте книги, как у остальных валют.
                    val value = rates?.rate(code, container.store.current.baseCurrency)
                    message = when {
                        rates == null -> context.getString(R.string.rates_failed)
                        value == null -> context.getString(R.string.rates_unknown_code, code)
                        else -> { container.store.setRate(code, value); null }
                    }
                }
            },
        ) { Text(stringResource(R.string.rates_add_currency, code)) }
        androidx.compose.material3.TextButton(onClick = { nav.openRoute("currencyForm/$code") }) { Text(stringResource(R.string.rates_enter_manually)) }
        message?.let { Text(it, fontSize = HamyonType.Label, color = if (loading) MaterialTheme.colorScheme.onSurfaceVariant else HamyonTheme.colors.expense) }
    }
}
