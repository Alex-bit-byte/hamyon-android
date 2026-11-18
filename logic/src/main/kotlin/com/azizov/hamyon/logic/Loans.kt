package com.azizov.hamyon.logic

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.temporal.ChronoUnit

/** Один платёж графика кредита. */
data class LoanInstallment(
    /** 0 — первый платёж. */
    val index: Int,
    val date: Instant,
    val payment: Minor,
    /** Часть, которая гасит долг. */
    val principal: Minor,
    val interest: Minor,
    /** Сколько ещё гасить после этого платежа. */
    val balanceAfter: Minor,
    val isPaid: Boolean,
)

class LoanSummary(
    val schedule: List<LoanInstallment>,
    /** Сколько осталось от долга сейчас. */
    val remaining: Minor,
    val paidPrincipal: Minor,
    val paidInterest: Minor,
    /** Проценты, которые ещё впереди. */
    val interestLeft: Minor,
) {
    val nextInstallment: LoanInstallment? get() = schedule.firstOrNull { !it.isPaid }

    /** Все проценты за жизнь кредита. */
    val overpayment: Minor get() = paidInterest + interestLeft
    val paymentsLeft: Int get() = schedule.count { !it.isPaid }
    val progress: Double
        get() {
            val total = paidPrincipal + remaining
            return if (total > 0) paidPrincipal.toDouble() / total.toDouble() else 0.0
        }
}

object LoanMath {
    /** График по одним условиям, пока ничего не оплачено. Им пользуется форма для предпросмотра. */
    fun schedule(
        principal: Minor,
        annualRate: BigDecimal,
        termMonths: Int,
        scheme: LoanScheme,
        firstPayment: Instant,
        extras: List<LoanExtraPayment> = emptyList(),
        handled: Int = 0,
        fixedPayment: Minor? = null,
    ): List<LoanInstallment> {
        if (principal <= 0 || termMonths <= 0) return emptyList()
        val calendar = AppCalendar.current
        val monthly = annualRate.divide(BigDecimal(100), MC).divide(BigDecimal(12), MC)
        var balance = BigDecimal(principal)
        val result = mutableListOf<LoanInstallment>()
        val pendingExtras = extras.sortedBy { it.date }.toMutableList()
        // Остаток и месяцы на последнем перезапуске: платёж считается заново, когда ложится досрочный.
        var anchorBalance = balance
        var anchorMonths = termMonths

        fun annuity(balance: BigDecimal, months: Int): BigDecimal {
            if (monthly.signum() == 0) return balance.divide(BigDecimal(months), MC)
            val growth = power(BigDecimal.ONE.add(monthly), months)
            return balance.multiply(monthly, MC).multiply(growth, MC).divide(growth.subtract(BigDecimal.ONE), MC)
        }

        for (index in 0 until termMonths) {
            val date = calendar.plus(firstPayment, index.toLong(), ChronoUnit.MONTHS)
            // Досрочные платежи до этого уменьшают остаток и перезапускают расчёт.
            var restarted = false
            while (pendingExtras.isNotEmpty() && pendingExtras.first().date <= date) {
                val extra = pendingExtras.removeAt(0)
                balance = balance.subtract(BigDecimal(extra.amount)).max(BigDecimal.ZERO)
                restarted = true
            }
            if (restarted) {
                anchorBalance = balance
                anchorMonths = termMonths - index
            }
            if (balance.signum() <= 0) break

            val interest = whole(balance.multiply(monthly, MC))
            val monthsLeft = termMonths - index
            var principalPart: BigDecimal = when (scheme) {
                LoanScheme.Annuity -> {
                    // Платёж банка, если пользователь его указал, заменяет расчётный.
                    val payment = fixedPayment?.let { BigDecimal(it) } ?: whole(annuity(anchorBalance, anchorMonths))
                    var part = payment.subtract(interest)
                    if (fixedPayment != null) part = part.max(BigDecimal.ZERO)
                    part
                }
                LoanScheme.Differentiated -> whole(anchorBalance.divide(BigDecimal(maxOf(1, anchorMonths)), MC))
            }
            // Последний платёж (или тот, что перекрыл бы остаток) закрывает кредит.
            if (monthsLeft == 1 || principalPart >= balance || (fixedPayment == null && principalPart.signum() < 0)) {
                principalPart = balance
            }
            balance = balance.subtract(principalPart)
            val principalMinor = principalPart.setScale(0, RoundingMode.DOWN).toLong()
            val interestMinor = interest.setScale(0, RoundingMode.DOWN).toLong()
            result += LoanInstallment(
                index = index, date = date, payment = principalMinor + interestMinor,
                principal = principalMinor, interest = interestMinor,
                balanceAfter = balance.setScale(0, RoundingMode.DOWN).toLong(), isPaid = index < handled,
            )
        }
        return result
    }

    /** Первый платёж по одним условиям: число, которое предлагает форма. */
    fun calculatedPayment(
        principal: Minor, annualRate: BigDecimal, termMonths: Int, scheme: LoanScheme, firstPayment: Instant,
    ): Minor? = schedule(principal, annualRate, termMonths, scheme, firstPayment).firstOrNull()?.payment

    private fun whole(value: BigDecimal): BigDecimal = value.setScale(0, RoundingMode.HALF_UP)

    private fun power(base: BigDecimal, exponent: Int): BigDecimal {
        var result = BigDecimal.ONE
        repeat(maxOf(0, exponent)) { result = result.multiply(base, MC) }
        return result
    }
}

val Loan.interestRatePercent: Double get() = annualRate.toDouble()

val Book.allLoans: List<Loan> get() = loans ?: emptyList()

fun Book.loan(id: Id): Loan? = allLoans.firstOrNull { it.id == id }

fun Book.summary(loan: Loan): LoanSummary {
    val schedule = LoanMath.schedule(
        loan.principal, loan.annualRate, loan.termMonths, loan.scheme, loan.firstPayment,
        loan.extras, loan.handled, if (loan.scheme == LoanScheme.Annuity) loan.customPayment else null,
    )
    val paid = schedule.filter { it.isPaid }
    // Долг до следующего платежа, с уже снятыми досрочными.
    val remaining = schedule.firstOrNull { !it.isPaid }?.let { it.balanceAfter + it.principal } ?: 0L
    val extrasPaid = loan.extras.sumOf { it.amount }
    return LoanSummary(
        schedule = schedule,
        remaining = remaining,
        paidPrincipal = paid.sumOf { it.principal } + extrasPaid,
        paidInterest = paid.sumOf { it.interest },
        interestLeft = schedule.filter { !it.isPaid }.sumOf { it.interest },
    )
}

/** Кредиты с платежом сегодня или раньше. */
fun Book.dueLoans(now: Instant = Instant.now()): List<Pair<Loan, LoanInstallment>> {
    val endOfToday = AppCalendar.current.plus(now.startOfDay, 1, ChronoUnit.DAYS)
    return allLoans.mapNotNull { loan ->
        val next = summary(loan).nextInstallment
        if (next != null && next.date < endOfToday) loan to next else null
    }
}

/** Неоплаченные платежи всех кредитов в промежутке, в основной валюте: деньги, которые планово уйдут. */
fun Book.loanPayments(range: DateRange, accounts: Set<Id>): Minor {
    var total = 0L
    for (loan in allLoans) {
        if (loan.accountID !in accounts) continue
        for (installment in summary(loan).schedule) {
            if (!installment.isPaid && installment.date in range) {
                total += toBase(installment.payment, currencyOf(loan.accountID))
            }
        }
    }
    return total
}

/** Запись для оплаты одного платежа. */
fun Book.paymentRecord(loan: Loan, installment: LoanInstallment, on: Instant = Instant.now()): Record {
    val category = debtsCategoryID(CategoryKind.Expense)
    // Один платёж, записанный на двух устройствах, — одна запись; уже занятый номер получает новый идентификатор.
    val derived = loanRecordID(loan, installment.index)
    val id = if (records.any { it.id == derived }) java.util.UUID.randomUUID() else derived
    return Record(
        id = id, type = RecordType.Expense, amount = installment.payment, accountID = loan.accountID, categoryID = category,
        date = on, note = "Платёж по кредиту: ${loan.name}", payee = loan.lender, loanID = loan.id,
    )
}

/** Записывает каждый платёж кредита с автоплатежом, которому пора, на его дату. Возвращает книгу и число записей. */
fun Book.runLoanAutoPay(now: Instant = Instant.now()): Pair<Book, Int> {
    var book = this
    var made = 0
    for (loan in allLoans.filter { it.autoPay }) {
        while (made < 1000) {
            val current = book.allLoans.firstOrNull { it.id == loan.id } ?: break
            val next = book.summary(current).nextInstallment ?: break
            if (next.date > now) break
            book = book.copy(
                records = book.records + book.paymentRecord(current, next, next.date),
                loans = book.allLoans.map { if (it.id == current.id) it.copy(handled = it.handled + 1) else it },
            )
            made += 1
        }
    }
    return book to made
}
