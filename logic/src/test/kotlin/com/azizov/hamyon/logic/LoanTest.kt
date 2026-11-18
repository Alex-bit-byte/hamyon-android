package com.azizov.hamyon.logic

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Перенесено из LoanTests (и части ReminderOptionTests). */
class LoanTest {
    private fun loan(cash: Id, scheme: LoanScheme = LoanScheme.Annuity, first: String = "2026-12-10") = Loan(
        name = "Автокредит", principal = 30_000_00, annualRate = dec("18"), termMonths = 24, scheme = scheme,
        start = date("2026-11-10"), firstPayment = date(first), accountID = cash,
    )

    @Test fun annuityPaymentAndScheduleCloseTheDebt() {
        sample()
        val schedule = LoanMath.schedule(30_000_00, dec("18"), 24, LoanScheme.Annuity, date("2026-12-10"))
        assertEquals(24, schedule.size)
        assertEquals(1_497_72L, schedule[0].payment)
        assertEquals(450_00L, schedule[0].interest) // 30 000 × 1,5 %
        assertEquals(0L, schedule.last().balanceAfter)
        assertEquals(30_000_00L, schedule.sumOf { it.principal })
    }

    @Test fun differentiatedPaymentsFall() {
        sample()
        val schedule = LoanMath.schedule(12_000_00, dec("12"), 12, LoanScheme.Differentiated, date("2026-12-10"))
        assertEquals(1_000_00L, schedule[0].principal)
        assertEquals(120_00L, schedule[0].interest)
        assertTrue(schedule[1].payment < schedule[0].payment)
        assertEquals(0L, schedule.last().balanceAfter)
    }

    @Test fun ownPaymentShortensTheTerm() {
        sample()
        val own = LoanMath.schedule(30_000_00, dec("18"), 24, LoanScheme.Annuity, date("2026-12-10"), fixedPayment = 1_600_00)
        assertTrue(own.size < 24)
        assertEquals(1_600_00L, own[0].payment)
        assertEquals(0L, own.last().balanceAfter)
    }

    @Test fun summaryAfterPaymentsAndAnExtraPayment() {
        val s = sample()
        var item = loan(s.cash).copy(handled = 2)
        var withLoan = s.book.copy(loans = listOf(item))
        val summary = withLoan.summary(item)
        assertEquals(27_888_84L, summary.remaining)
        assertEquals(22, summary.paymentsLeft)
        item = item.copy(extras = listOf(LoanExtraPayment(date = date("2026-12-20"), amount = 5_000_00)))
        withLoan = s.book.copy(loans = listOf(item))
        val after = withLoan.summary(item)
        assertTrue(after.remaining < summary.remaining - 4_000_00)
    }

    @Test fun payingAnInstallmentRecordsItAndMovesOn() {
        val s = sample()
        val item = loan(s.cash, first = "2026-11-10")
        val store = Store(null, s.book.copy(loans = listOf(item)), clock = { date("2026-11-10") })
        store.payNextInstallment(item.id)
        assertEquals(1, store.current.loan(item.id)?.handled)
        val record = store.current.records.first { it.loanID == item.id }
        assertEquals(1_497_72L, record.amount)
        assertEquals(s.cash, record.accountID)
        assertEquals(100_00L - 1_497_72, store.current.balance(s.cash))
    }

    @Test fun autoPayRecordsDueInstallmentsOnce() {
        val s = sample()
        val item = loan(s.cash, first = "2026-09-10").copy(autoPay = true)
        var book = s.book.copy(loans = listOf(item))
        val now = date("2026-11-11")
        val (first, made1) = book.runLoanAutoPay(now)
        assertEquals(3, made1) // 10 сен, 10 окт, 10 ноя
        book = first
        val (second, made2) = book.runLoanAutoPay(now)
        assertEquals(0, made2)
        assertEquals(3, second.records.count { it.loanID == item.id })
    }

    @Test fun overviewListRunsPastDecemberWhileALoanIsPaid() {
        val s = sample()
        val withLoan = s.book.copy(loans = listOf(loan(s.cash))) // последний платёж в ноябре 2028
        val now = date("2026-11-11")
        val months = withLoan.overview(2026, now = now)
        assertEquals(35, months.size)
        assertTrue(months[11].loans == 1_497_72L && months[12].loans == 1_497_72L)
        assertEquals(2028, AppCalendar.current.year(months.last().start))
        assertEquals(12, withLoan.overview(2025, now = now).size, "прошлые годы остаются на двенадцати месяцах")
    }

    @Test fun overviewShowsYearsOneAtATimeAndKnowsWhenThereIsMore() {
        val s = sample()
        val withLoan = s.book.copy(loans = listOf(loan(s.cash))) // платежи до ноября 2028
        val now = date("2026-11-11")
        assertEquals(12, withLoan.overview(2026, now = now, extend = false).size)
        assertTrue(withLoan.hasOverviewData(2027, now = now))
        assertTrue(withLoan.hasOverviewData(2028, now = now))
        assertFalse(withLoan.hasOverviewData(2029, now = now), "показывать больше нечего")
        // Одни бюджеты данными не считаются.
        val onlyBudget = s.book.copy(budgets = listOf(Budget(name = "Еда", amount = 100_00)))
        assertFalse(onlyBudget.hasOverviewData(2027, now = now))
    }

    @Test fun newPaymentsAndLoansDoNotRemindByDefault() {
        val s = sample()
        assertFalse(PlannedPayment(name = "A", amount = 1, accountID = s.cash, startDate = date("2026-11-10")).remind)
        assertFalse(Loan(name = "L", principal = 1, annualRate = dec("0"), termMonths = 1, start = date("2026-11-10"),
            firstPayment = date("2026-11-10"), accountID = s.cash).remind)
    }
}
