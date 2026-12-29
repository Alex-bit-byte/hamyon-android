package com.azizov.hamyon.logic

import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Плитка блока «Частые траты»: расход, который записывается одним нажатием, или двумя, когда сумма разная. */
data class FrequentExpense(
    val id: String,
    val name: String,
    val icon: String,
    val color: Int,
    /** Сумма, которую записать сразу. Null, когда каждый раз другая. */
    val amount: Minor?,
    /** Сколько обычно платили, от меньшего к большему. */
    val usual: List<Minor> = emptyList(),
    val accountID: Id,
    val categoryID: Id,
    val payee: String = "",
    val note: String = "",
    val labelIDs: List<Id> = emptyList(),
    val paymentType: PaymentType = PaymentType.Cash,
    /** Своя плитка пользователя — это шаблон; остальные берутся из записей. */
    val templateID: Id? = null,
) {
    fun record(amount: Minor, at: Instant = Instant.now()): Record = Record(
        type = RecordType.Expense, amount = amount, accountID = accountID, categoryID = categoryID, date = at,
        payee = payee, note = note, labelIDs = labelIDs, paymentType = paymentType,
    )
}

/** Все свои траты пользователя, затем самые частые за 90 дней категории, пока плиток не станет `limit`. */
fun Book.frequentExpenses(limit: Int = 5, now: Instant = Instant.now()): List<FrequentExpense> {
    val accounts = sortedAccounts()
    val first = accounts.firstOrNull() ?: return emptyList()
    val start = AppCalendar.current.plus(now, -90, ChronoUnit.DAYS)
    // Платежи по планам, долгам, кредитам и целям вводятся оттуда.
    val recent = records.filter {
        it.type == RecordType.Expense && it.date >= start && it.date <= now && it.categoryID != null &&
            it.plannedPaymentID == null && it.debtID == null && it.loanID == null && it.goalID == null
    }.sortedByDescending { it.date }
    val byCategory = recent.groupBy { it.categoryID }

    /** Как часто платили каждую сумму, в валюте счёта. */
    fun amounts(list: List<Record>, currency: String): List<Pair<Minor, Int>> =
        list.filter { it.originalAmount == null && currencyOf(it.accountID) == currency }
            .groupingBy { it.amount }.eachCount().toList()
            .sortedWith(compareByDescending<Pair<Minor, Int>> { it.second }.thenBy { it.first })

    fun usedAccount(list: List<Record>): Id =
        list.firstOrNull { record -> accounts.any { it.id == record.accountID } }?.accountID ?: first.id

    val result = mutableListOf<FrequentExpense>()
    for (template in templates) {
        if (template.type != RecordType.Expense) continue
        val category = category(template.categoryID) ?: continue
        val list = byCategory[category.id].orEmpty()
        val account = accounts.firstOrNull { it.id == template.accountID }?.id ?: usedAccount(list)
        result += FrequentExpense(
            id = template.id.toString(), name = template.name, icon = category.icon, color = category.color,
            amount = template.amount.takeIf { it > 0 },
            usual = amounts(list, currencyOf(account)).take(6).map { it.first }.sorted(),
            accountID = account, categoryID = category.id, payee = template.payee, note = template.note,
            labelIDs = template.labelIDs, paymentType = template.paymentType, templateID = template.id,
        )
    }

    val own = result.map { it.categoryID }.toSet()
    val often = byCategory.entries.filter { it.key !in own && it.value.size >= 2 }
        .sortedWith(compareByDescending<Map.Entry<UUID?, List<Record>>> { it.value.size }.thenByDescending { it.value[0].date })
    for ((id, list) in often) {
        if (result.size >= limit) break
        val category = category(id) ?: continue
        val account = usedAccount(list)
        val paid = amounts(list, currencyOf(account))
        // Одна сумма в большинстве записей — это цена, спрашивать незачем.
        val fixed = paid.firstOrNull()?.let { (amount, count) -> amount.takeIf { count >= 2 && count * 10 >= list.size * 6 } }
        val last = list.firstOrNull { fixed == null || it.amount == fixed }
        result += FrequentExpense(
            id = category.id.toString(), name = category.name, icon = category.icon, color = category.color, amount = fixed,
            usual = paid.take(6).map { it.first }.sorted(), accountID = account, categoryID = category.id,
            payee = if (fixed == null) "" else last?.payee ?: "", paymentType = last?.paymentType ?: PaymentType.Cash,
        )
    }
    return result
}

/** Только что записанное с плитки, для строки с «Отменить» внизу главной. */
class FrequentEntry(private val clock: () -> Instant = { Instant.now() }) {
    data class Done(val recordID: Id, val tileID: String, val name: String, val amount: Minor, val currency: String, val at: Instant)

    private val state = MutableStateFlow<Done?>(null)
    val done: StateFlow<Done?> = state.asStateFlow()

    fun add(expense: FrequentExpense, amount: Minor, store: Store) {
        // Второе касание двойного нажатия — не второй кофе.
        val last = state.value
        val now = clock()
        if (last != null && last.tileID == expense.id && java.time.Duration.between(last.at, now).toMillis() < 600) return
        val record = expense.record(amount, now)
        store.save(record)
        state.value = Done(record.id, expense.id, expense.name, amount, store.current.currencyOf(expense.accountID), now)
    }

    fun undo(store: Store) {
        val last = state.value ?: return
        store.deleteRecord(last.recordID)
        state.value = null
    }

    fun clear() {
        state.value = null
    }
}

/**
 * Блоки главной с «Частыми тратами» на своём месте. Место хранится на устройстве, а не в книге: старые сборки
 * не прочитали бы файл с блоком, которого не знают.
 */
fun DashboardWidget.Companion.home(saved: List<DashboardWidget>, frequentAt: Int): List<DashboardWidget> {
    val list = saved.filter { it != DashboardWidget.Frequent }.toMutableList()
    if (frequentAt >= 0) list.add(minOf(frequentAt, list.size), DashboardWidget.Frequent)
    return list
}
