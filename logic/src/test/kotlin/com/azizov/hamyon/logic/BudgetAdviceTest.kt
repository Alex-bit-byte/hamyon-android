package com.azizov.hamyon.logic

import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** «Бюджет по моим тратам»: те же случаи, что `BudgetAdviceTests` на iPhone. */
class BudgetAdviceTest {
    private val now = date("2026-11-20")

    private class Plain(var book: Book, val cash: Id, val food: Id, val cafe: Id)

    /** Один наличный счёт; траты с августа, поэтому август, сентябрь и октябрь полные. */
    private fun plain(): Plain {
        val s = sample()
        val cafe = Category(name = "Кафе", icon = "fork.knife", color = 1)
        val book = s.book.copy(accounts = s.book.accounts.filter { it.id == s.cash }, records = emptyList(), categories = s.book.categories + cafe)
        return Plain(book, s.cash, s.food, cafe.id)
    }

    private fun Plain.spend(amount: Minor, category: Id, day: String) {
        book = book.copy(records = book.records + Record(type = RecordType.Expense, amount = amount, accountID = cash, categoryID = category, date = date(day)))
    }

    private val threeDays = listOf("2026-08-01", "2026-09-01", "2026-10-01")

    @Test fun theMiddleMonthIsUsedNotTheAverage() {
        val p = plain()
        p.spend(1000_00, p.food, "2026-08-01")
        p.spend(1100_00, p.food, "2026-09-10")
        p.spend(3000_00, p.food, "2026-10-10")
        p.spend(500_00, p.food, "2026-11-05") // текущий месяц не считается
        val advice = p.book.budgetAdvice(now)
        assertEquals(3, advice.months)
        assertEquals(1100_00L, advice.items.first().typical)
        assertEquals(1100_00L, advice.items.first().amount(BudgetMode.Usual, false))
    }

    @Test fun modesCutOnlyWhatIsNotEssential() {
        val p = plain()
        for (day in threeDays) p.spend(1000_00, p.food, day)
        val item = p.book.budgetAdvice(now).items[0]
        assertEquals(900_00L, item.amount(BudgetMode.Thrifty, false))
        assertEquals(800_00L, item.amount(BudgetMode.Strict, false))
        assertEquals(1000_00L, item.amount(BudgetMode.Strict, true))
    }

    @Test fun aPlannedPaymentIsNeitherCutNorCountedTwice() {
        val p = plain()
        for (day in threeDays) p.spend(1000_00, p.food, day)
        // 600 из этой тысячи — плановый платёж.
        p.book = p.book.copy(planned = listOf(PlannedPayment(name = "Доставка", amount = 600_00, accountID = p.cash, categoryID = p.food, startDate = date("2026-12-01"))))
        val item = p.book.budgetAdvice(now).items[0]
        assertEquals(600_00L, item.planned)
        assertEquals(1000_00L, item.amount(BudgetMode.Usual, false)) // не 1600
        assertEquals(950_00L, item.amount(BudgetMode.Strict, false)) // 600 + 80 % от 400 = 920, вверх
    }

    @Test fun aFullyPlannedCategoryHasNothingToCut() {
        val p = plain()
        for (day in threeDays) p.spend(600_00, p.food, day)
        p.book = p.book.copy(planned = listOf(PlannedPayment(name = "Доставка", amount = 600_00, accountID = p.cash, categoryID = p.food, startDate = date("2026-12-01"))))
        val item = p.book.budgetAdvice(now).items[0]
        assertFalse(item.canBeCut)
        assertEquals(item.amount(BudgetMode.Usual, false), item.amount(BudgetMode.Strict, false))
    }

    @Test fun goalsDebtsAndLoansAreLeftOut() {
        val p = plain()
        for (day in threeDays) {
            p.spend(100_00, p.food, day)
            p.book = p.book.copy(records = p.book.records + listOf(
                Record(type = RecordType.Expense, amount = 900_00, accountID = p.cash, categoryID = p.food, date = date(day), goalID = UUID.randomUUID()),
                Record(type = RecordType.Expense, amount = 900_00, accountID = p.cash, categoryID = p.food, date = date(day), debtID = UUID.randomUUID()),
                Record(type = RecordType.Expense, amount = 900_00, accountID = p.cash, categoryID = p.food, date = date(day), loanID = UUID.randomUUID()),
            ))
        }
        assertEquals(100_00L, p.book.budgetAdvice(now).items.first().typical)
        assertEquals(100_00L, p.book.typicalSpending(listOf(p.food), now = now))
    }

    @Test fun smallAndRareCategoriesShareOneBudget() {
        val p = plain()
        for (day in threeDays) p.spend(5000_00, p.food, day)
        p.spend(90_00, p.cafe, "2026-09-02") // раз за три месяца
        val advice = p.book.budgetAdvice(now)
        assertEquals(2, advice.items.size)
        val rest = advice.items.last()
        assertEquals(BudgetAdvice.restID, rest.id)
        assertEquals(30_00L, rest.typical)
        assertTrue(p.cafe in rest.categoryIDs)
    }

    @Test fun withoutAFullMonthThereIsNoAdvice() {
        val p = plain()
        p.spend(100_00, p.food, "2026-11-02")
        assertEquals(0, p.book.budgetAdvice(now).months)
        assertNull(p.book.typicalSpending(listOf(p.food), now = now))
    }

    private fun plans(advice: BudgetAdvice) = advice.items.map { BudgetPlan(it.existingID, it.name, it.categoryIDs, it.amount(BudgetMode.Usual, false)) }

    @Test fun applyingUpdatesAnExistingBudgetAndAddsTheOthers() {
        val p = plain()
        for (day in threeDays) { p.spend(1000_00, p.food, day); p.spend(400_00, p.cafe, day) }
        p.book = p.book.copy(budgets = listOf(Budget(name = "Еда", amount = 700_00, categoryIDs = listOf(p.food))))
        val advice = p.book.budgetAdvice(now)
        assertEquals(700_00L, advice.items[0].existingAmount)
        val store = Store(null, p.book)
        store.applyBudgets(plans(advice))
        assertEquals(2, store.current.budgets.size)
        assertEquals("Еда", store.current.budgets[0].name)
        assertEquals(1000_00L, store.current.budgets[0].amount)
        assertEquals(400_00L, store.current.budgets[1].amount)
        // Повторный запрос находит оба, поэтому ничего не удваивается.
        assertTrue(store.current.budgetAdvice(now).items.all { it.existingID != null })
    }

    @Test fun aCategoryInsideAWiderBudgetSaysSo() {
        val p = plain()
        for (day in threeDays) { p.spend(1000_00, p.food, day); p.spend(400_00, p.cafe, day) }
        p.book = p.book.copy(budgets = listOf(Budget(name = "Еда", amount = 2000_00, categoryIDs = listOf(p.food, p.cafe))))
        assertTrue(p.book.budgetAdvice(now).items.all { it.coveredBy == "Еда" && it.existingID == null })
    }

    @Test fun oldBudgetsOfTheSameSpendingAreReplacedNotDoubled() {
        val p = plain()
        for (day in threeDays) { p.spend(1000_00, p.food, day); p.spend(400_00, p.cafe, day) }
        val other = Category(name = "Такси", icon = "car", color = 2)
        p.book = p.book.copy(
            categories = p.book.categories + other,
            budgets = listOf(
                Budget(name = "Еда", amount = 2000_00, categoryIDs = listOf(p.food, p.cafe)), // покрыт целиком
                Budget(name = "Еда и такси", amount = 900_00, categoryIDs = listOf(p.food, other.id)), // только частью
                Budget(name = "Всё", amount = 5000_00), // все траты: не трогаем
                Budget(name = "Неделя", amount = 100_00, period = BudgetPeriod.Week, categoryIDs = listOf(p.food)), // другой период
            ),
        )
        val advice = p.book.budgetAdvice(now)
        val overlapping = p.book.budgetsOverlapping(advice.items)
        assertEquals(listOf("Еда", "Еда и такси"), overlapping.map { it.budget.name })
        assertEquals(listOf(true, false), overlapping.map { it.whollyReplaced })

        val store = Store(null, p.book)
        store.applyBudgets(plans(advice), removing = overlapping.filter { it.whollyReplaced }.map { it.id }.toSet())
        val names = store.current.budgets.map { it.name }
        assertFalse("Еда" in names)
        assertTrue("Еда и такси" in names && "Всё" in names && "Неделя" in names)
        assertTrue(store.current.budgetAdvice(now).items.all { it.existingID != null })
    }

    @Test fun theLimitIsRoundedUpToARoundNumber() {
        assertEquals(1_200_00L, BudgetAdvice.roundedUp(1_180_00))
        assertEquals(450_00L, BudgetAdvice.roundedUp(430_00))
        assertEquals(65_00L, BudgetAdvice.roundedUp(62_00))
        assertEquals(0L, BudgetAdvice.roundedUp(0))
    }
}
