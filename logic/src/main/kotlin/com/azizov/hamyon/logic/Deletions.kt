package com.azizov.hamyon.logic

import java.time.Instant

// Что следует за правкой или удалением руками: долг, цель или кредит за записью, бюджеты, что считали
// только удалённое, и из чего складывается вопрос перед удалением (слова берёт экран из ресурсов).

/** С этого начинается примечание досрочного платежа по кредиту. */
val extraPaymentNote: String get() = Language.tr("Досрочный платёж")

/** Примечание могли записать, пока приложение было на другом языке. */
fun isExtraPayment(note: String): Boolean = Language.spellings("Досрочный платёж").any { note.startsWith(it) }

/**
 * Приводит долги, цели и кредиты в согласие с их записями после того, как записи изменили или удалили.
 * `old` — книга до изменения.
 */
fun Book.settle(old: Book, now: Instant = Instant.now()): Book {
    fun linked(book: Book): Map<Id, Record> {
        val result = LinkedHashMap<Id, Record>()
        for (record in book.records) {
            if (record.debtID != null || record.goalID != null || record.loanID != null) result.putIfAbsent(record.id, record)
        }
        return result
    }
    val before = linked(old)
    val after = linked(this)
    var book = this
    val debtIDs = LinkedHashSet(old.debts.zip(debts).filter { it.first != it.second }.map { it.second.id })
    val goalMoves = LinkedHashMap<Id, Minor>()
    // Одна запись, удалённая на двух устройствах, забирает деньги из цели один раз: у вкладов один идентификатор.
    val goalGone = LinkedHashMap<Id, MutableList<GoalEntry>>()
    for (id in before.keys + after.keys) {
        val was = before[id]
        var current = after[id]
        if (was == current) continue
        was?.debtID?.let { debtIDs += it }
        current?.debtID?.let { debtIDs += it }
        val wasGoal = was?.goalID
        if (was != null && wasGoal != null) {
            val share = goalShare(was, wasGoal, exact = current == null)
            goalMoves[wasGoal] = (goalMoves[wasGoal] ?: 0) - share
            if (current == null) goalGone.getOrPut(wasGoal) { mutableListOf() } += GoalEntry(id = derivedId(id, "goal.gone"), date = now, amount = -share)
        }
        val goal = current?.goalID
        if (current != null && goal != null) {
            // Счёт в другой валюте берёт курс той валюты, а его вписывают после этого.
            if (was != null && currencyOf(was.accountID) != currencyOf(current.accountID)) current = current.copy(rate = null)
            goalMoves[goal] = (goalMoves[goal] ?: 0) + goalShare(current, goal, exact = false)
        }
        val loan = was?.loanID
        if (was != null && loan != null) book = book.settleLoan(loan, was, current)
    }
    book = book.copy(goals = book.goals.map { goal ->
        val moved = goalMoves[goal.id] ?: 0
        if (moved == 0L) return@map goal
        var next = goal.copy(saved = maxOf(0L, goal.saved + moved))
        val known = next.deposits.orEmpty().map { it.id }.toSet()
        val gone = goalGone[goal.id].orEmpty().filter { it.id !in known && it.amount != 0L }
        if (gone.isNotEmpty()) next = next.copy(deposits = next.deposits.orEmpty() + gone.sortedBy { it.id.track() })
        next = next.recordDeposit(now)
        if (next.state == GoalState.Reached && next.saved > 0) next = next.copy(state = GoalState.Active)
        next
    })
    for (id in debtIDs) book = book.settleDebt(id, old)
    // Отменённый платёж записался бы снова при следующем запуске: он ждёт подтверждения вместо этого.
    val loans = book.loans?.map { loan ->
        val earlier = old.loan(loan.id)
        if (!loan.autoPay || earlier == null || loan.handled >= earlier.handled) return@map loan
        val next = book.summary(loan).nextInstallment
        if (next == null || next.date > now) loan else loan.copy(autoPay = false)
    }
    return book.copy(loans = loans)
}

/**
 * Открывает закрытый долг, когда возвращено меньше, чем было, и закрывает открытый, когда ничего не осталось.
 * Долг, закрытый руками, остаётся закрытым, пока возвраты не уменьшаются.
 */
private fun Book.settleDebt(id: Id, old: Book): Book {
    val debt = debts.firstOrNull { it.id == id } ?: return this
    val earlier = old.debts.firstOrNull { it.id == id } ?: return this
    val left = remaining(debt)
    val state = when {
        debt.state == DebtState.Closed && left > 0 && (repaid(debt) < old.repaid(earlier) || debt.amount > earlier.amount) -> DebtState.Active
        debt.state == DebtState.Active && left == 0L && old.remaining(earlier) > 0 -> DebtState.Closed
        else -> return this
    }
    return copy(debts = debts.map { if (it.id == id) it.copy(state = state) else it })
}

/**
 * Что запись положила в цель (отрицательное — забрала), в основной валюте.
 * `exact` ищет вклад, который она сделала, чтобы округлённый пересчёт ничего не оставил.
 */
private fun Book.goalShare(record: Record, goalID: Id, exact: Boolean): Minor {
    val worth = when (record.type) {
        RecordType.Expense -> inBase(record)
        RecordType.Income -> -inBase(record)
        RecordType.Transfer -> return 0
    }
    val code = currencyOf(record.accountID)
    val deposits = goals.firstOrNull { it.id == goalID }?.deposits
    if (!exact || code == baseCurrency || deposits == null) return worth
    val slack = Money.minor(rate(code).movePointLeft(2)) + 1
    return deposits.firstOrNull { kotlin.math.abs(it.amount - worth) <= slack }?.amount ?: worth
}

private fun Book.settleLoan(id: Id, was: Record, now: Record?): Book {
    val loan = loan(id)
    if (was.type != RecordType.Expense || loan == null) return this
    val extra = loan.extras.indexOfFirst { it.amount == was.amount && it.date == was.date }
    val changed = if (extra >= 0) {
        val extras = loan.extras.toMutableList()
        if (now != null) {
            if (now.type != RecordType.Expense || currencyOf(now.accountID) != currencyOf(loan.accountID)) return this
            extras[extra] = extras[extra].copy(amount = now.amount, date = now.date)
        } else {
            extras.removeAt(extra)
        }
        loan.copy(extras = extras)
    } else if (now == null && !isExtraPayment(was.note)) {
        loan.settingHandled(loan.handled - 1)
    } else {
        loan
    }
    return copy(loans = loans?.map { if (it.id == id) changed else it })
}

/** Число внесённых платежей; досрочный никогда не стоит после платежа, которого ещё не было. */
fun Loan.settingHandled(count: Int): Loan {
    val handled = maxOf(0, count)
    return copy(handled = handled, extras = extras.map { it.copy(afterPayments = it.afterPayments?.let { n -> minOf(n, handled) }) })
}

// MARK: - Бюджеты

/**
 * Бюджеты, что считают только по данным категориям, счетам или меткам. Пустой список значит «любой»,
 * поэтому без них такой бюджет начал бы считать все траты.
 */
fun Book.budgetsOnly(ids: Set<Id>): List<Budget> = budgets.filter { budget ->
    listOf(budget.categoryIDs, budget.accountIDs, budget.labelIDs).any { it.isNotEmpty() && ids.containsAll(it) }
}

/** Убирает удалённые категории, счета и метки из бюджетов; бюджет, оставшийся без единственного фильтра, уходит тоже. */
fun Book.removingFromBudgets(ids: Set<Id>): Book {
    val gone = budgetsOnly(ids).map { it.id }.toSet()
    return copy(budgets = budgets.filter { it.id !in gone }.map { budget ->
        budget.copy(
            categoryIDs = budget.categoryIDs.filter { it !in ids },
            accountIDs = budget.accountIDs.filter { it !in ids },
            labelIDs = budget.labelIDs.filter { it !in ids },
        )
    })
}

/** Категория вместе с подкатегориями. */
fun Book.withChildren(category: Id): Set<Id> = setOf(category) + children(category).map { it.id }

// MARK: - Из чего складывается вопрос перед удалением

/** Что ещё изменит удаление записей, кроме остатка счёта. */
sealed class DeletionNote {
    /** «Накопленное в цели «…» пересчитается.» */
    data class GoalRecounted(val name: String) : DeletionNote()
    /** «Долг «…» снова откроется.» */
    data class DebtReopens(val person: String) : DeletionNote()
    /** «Кредит «…» пересчитается.», и при `stopsAutoPay` — что списание перестанет быть автоматическим. */
    data class LoanRecounted(val name: String, val stopsAutoPay: Boolean) : DeletionNote()
}

fun Book.deletionNotes(ids: Set<Id>, now: Instant = Instant.now()): List<DeletionNote> {
    val after = copy(records = records.filter { it.id !in ids }).settle(this, now)
    val notes = mutableListOf<DeletionNote>()
    for (goal in goals) {
        if (after.goals.firstOrNull { it.id == goal.id }?.saved != goal.saved) notes += DeletionNote.GoalRecounted(goal.name)
    }
    for (debt in debts) {
        if (after.debts.firstOrNull { it.id == debt.id }?.state != debt.state) notes += DeletionNote.DebtReopens(debt.person)
    }
    for (loan in allLoans) {
        val changed = after.loan(loan.id) ?: continue
        if (changed != loan) notes += DeletionNote.LoanRecounted(loan.name, changed.autoPay != loan.autoPay)
    }
    return notes
}

/** Всё, что уходит вместе со счётом. */
class AccountDeletion(
    /** Записи, что удалятся. */
    val records: Int,
    /** Переводы на другие счета и с них: останутся там доходом или расходом. */
    val transfers: Int,
    val planned: Int,
    val debts: Int,
    val loans: Int,
    /** Бюджеты, что считали только этот счёт. */
    val budgets: List<String>,
)

fun Book.accountDeletion(id: Id): AccountDeletion {
    val all = records.filter { it.accountID == id || it.toAccountID == id }
    val transfers = all.count { it.type == RecordType.Transfer && it.toAccountID != null && it.toAccountID != it.accountID }
    return AccountDeletion(
        records = all.size - transfers,
        transfers = transfers,
        planned = planned.count { it.accountID == id || it.toAccountID == id },
        debts = debts.count { it.accountID == id },
        loans = allLoans.count { it.accountID == id },
        budgets = budgetsOnly(setOf(id)).map { it.name },
    )
}
