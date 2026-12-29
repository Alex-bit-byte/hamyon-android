package com.azizov.hamyon.logic

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

/** «Сколько отложить на цели»: те же случаи, что `SavingsForecastTests` на iPhone. */
class SavingsForecastTest {
    private class Plain(var book: Book, val cash: Id, val food: Id)

    /** Книга с одним наличным счётом на 1000 TJS и без истории: считаются только планы. */
    private fun plain(): Plain {
        val s = sample()
        val account = s.book.accounts.first { it.id == s.cash }.copy(initialBalance = 1000_00)
        return Plain(s.book.copy(accounts = listOf(account), records = emptyList()), s.cash, s.food)
    }

    private val now = date("2026-11-10")
    private val month get() = Period(PeriodMode.Month, date("2026-11-10")).range()

    @Test fun theExampleFromTheOwner() {
        val p = plain()
        val phone = Category(name = "Связь", icon = "phone", color = 0)
        val book = p.book.copy(
            accounts = listOf(p.book.accounts[0].copy(initialBalance = 10_000_00)),
            categories = p.book.categories + phone,
            // Кредит 1000 в месяц, долг 500, бюджет 4000 и платёж 300 вне бюджета.
            loans = listOf(Loan(name = "Кредит", principal = 12_000_00, annualRate = java.math.BigDecimal.ZERO, termMonths = 12,
                start = date("2026-11-01"), firstPayment = date("2026-11-20"), accountID = p.cash)),
            debts = listOf(Debt(direction = DebtDirection.Borrowed, person = "Али", accountID = p.cash, amount = 500_00, date = date("2026-11-01"), dueDate = date("2026-11-25"))),
            budgets = listOf(Budget(name = "Еда", amount = 4000_00, categoryIDs = listOf(p.food))),
            planned = listOf(PlannedPayment(name = "Связь", amount = 300_00, accountID = p.cash, categoryID = phone.id, startDate = date("2026-11-22"))),
        )
        val forecast = assertNotNull(book.forecast(month, now = now))
        assertEquals(-1000_00L, forecast.loans)
        assertEquals(-500_00L, forecast.debts)
        assertEquals(-4000_00L, forecast.budgets)
        assertEquals(-300_00L, forecast.plannedOutside)
        assertEquals(4200_00L, forecast.remainder)
        assertEquals(840_00L, forecast.savings) // 20 % остатка
        assertEquals(840_00L / forecast.daysLeft, forecast.savingsFor(1))
        assertEquals(840_00L * 7 / forecast.daysLeft, forecast.savingsFor(7))
        assertEquals(840_00L, forecast.savingsFor(Int.MAX_VALUE))
    }

    @Test fun aPaymentAlsoInsideABudgetCountsOnce() {
        val p = plain()
        // Интернет: платёж 100 в месяц и бюджет 100 на ту же категорию.
        val book = p.book.copy(
            planned = listOf(PlannedPayment(name = "Интернет", amount = 100_00, accountID = p.cash, categoryID = p.food, startDate = date("2026-11-20"))),
            budgets = listOf(Budget(name = "Интернет", amount = 100_00, categoryIDs = listOf(p.food))),
        )
        val forecast = assertNotNull(book.forecast(month, now = now))
        assertEquals(-100_00L, forecast.budgets) // бюджет держит платёж: дважды не показан
        assertEquals(0L, forecast.plannedOutside)
        assertEquals(900_00L, forecast.remainder) // 1000 − 100, а не 1000 − 200
    }

    @Test fun aBudgetBeyondItsPaymentKeepsTheRest() {
        val p = plain()
        val book = p.book.copy(
            planned = listOf(PlannedPayment(name = "Интернет", amount = 100_00, accountID = p.cash, categoryID = p.food, startDate = date("2026-11-20"))),
            budgets = listOf(Budget(name = "Еда", amount = 300_00, categoryIDs = listOf(p.food))),
        )
        val forecast = assertNotNull(book.forecast(month, now = now))
        assertEquals(-300_00L, forecast.budgets) // 200 свободно плюс платёж 100 внутри
        assertEquals(0L, forecast.plannedOutside)
        assertEquals(700_00L, forecast.remainder)
    }

    @Test fun spendingAlreadyDoneInABudgetIsNotReservedAgain() {
        val p = plain()
        val book = p.book.copy(
            records = listOf(Record(type = RecordType.Expense, amount = 120_00, accountID = p.cash, categoryID = p.food, date = date("2026-11-05"))),
            budgets = listOf(Budget(name = "Еда", amount = 300_00, categoryIDs = listOf(p.food))),
        )
        val forecast = assertNotNull(book.forecast(month, now = now))
        // 1000 на старте − 120 потрачено = 880; в бюджете осталось 180.
        assertEquals(-180_00L, forecast.budgets)
        assertEquals(700_00L, forecast.remainder)
    }

    @Test fun aBudgetInsideABroaderOneIsSkipped() {
        val p = plain()
        val book = p.book.copy(budgets = listOf(
            Budget(name = "Всё", amount = 500_00),
            Budget(name = "Еда", amount = 200_00, categoryIDs = listOf(p.food)),
        ))
        val forecast = assertNotNull(book.forecast(month, now = now))
        assertEquals(-500_00L, forecast.budgets) // резервируется только широкий
        assertEquals(500_00L, forecast.remainder)
    }

    @Test fun owingDebtsDueInThePeriodAreSubtractedButLentOnesAreNot() {
        val p = plain()
        val book = p.book.copy(debts = listOf(
            Debt(direction = DebtDirection.Borrowed, person = "Али", accountID = p.cash, amount = 150_00, date = date("2026-11-01"), dueDate = date("2026-11-25")),
            Debt(direction = DebtDirection.Borrowed, person = "Боб", accountID = p.cash, amount = 80_00, date = date("2026-11-01"), dueDate = date("2026-12-25")),
            Debt(direction = DebtDirection.Lent, person = "Вали", accountID = p.cash, amount = 200_00, date = date("2026-11-01"), dueDate = date("2026-11-20")),
        ))
        val forecast = assertNotNull(book.forecast(month, now = now))
        assertEquals(-150_00L, forecast.debts)
        assertEquals(850_00L, forecast.remainder)
    }

    @Test fun nothingIsOfferedWhenTheRemainderIsNegative() {
        val p = plain()
        val book = p.book.copy(planned = listOf(PlannedPayment(name = "Аренда", amount = 1500_00, accountID = p.cash, categoryID = p.food, startDate = date("2026-11-20"))))
        val forecast = assertNotNull(book.forecast(month, now = now))
        assertEquals(-500_00L, forecast.remainder)
        assertEquals(0L, forecast.savings)
    }

    @Test fun goalDepositsAreNotEverydaySpending() {
        val p = plain()
        val goal = Goal(name = "Отпуск", target = 5000_00)
        val book = p.book.copy(
            goals = listOf(goal),
            records = listOf(Record(type = RecordType.Expense, amount = 300_00, accountID = p.cash, categoryID = null, date = date("2026-11-05"), goalID = goal.id)),
        )
        val forecast = assertNotNull(book.forecast(month, now = now))
        assertEquals(0L, forecast.usual)
        assertEquals(0L, forecast.uncovered)
    }

    @Test
    fun aRecordDatedAheadIsInTheForecastOnce() {
        val p = plain()
        var book = p.book.copy(records = listOf(
            Record(type = RecordType.Expense, amount = 200_00, accountID = p.cash, categoryID = p.food, date = date("2026-11-20")),
            Record(type = RecordType.Expense, amount = 300_00, accountID = p.cash, categoryID = p.food, date = date("2026-12-05")),
        ))
        val forecast = book.forecast(month, now = now)
        kotlin.test.assertEquals(1000_00L, forecast?.now)
        kotlin.test.assertEquals(-200_00L, forecast?.scheduled) // декабрь уже за периодом
        kotlin.test.assertEquals(800_00L, forecast?.end)
        kotlin.test.assertEquals(800_00L, forecast?.remainder)
        // Бюджет категории уже считает это потраченным: из 500 в нём осталось 500 − 200.
        book = book.copy(budgets = listOf(Budget(name = "Еда", amount = 500_00, categoryIDs = listOf(p.food))))
        kotlin.test.assertEquals(500_00L, book.forecast(month, now = now)?.remainder)
    }
}
