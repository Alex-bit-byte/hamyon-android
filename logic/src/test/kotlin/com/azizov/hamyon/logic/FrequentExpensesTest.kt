package com.azizov.hamyon.logic

import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FrequentExpensesTest {
    private val now = date("2026-12-20")
    private val cash = Account(name = "Наличные", kind = AccountKind.Cash, currency = "TJS")
    private val card = Account(name = "Карта", kind = AccountKind.Card, currency = "TJS")

    private fun ago(days: Long): Instant = now.minus(days, ChronoUnit.DAYS)

    private class Frequent(val book: Book, val coffee: Id, val market: Id, val taxi: Id)

    private fun frequent(): Frequent {
        useTestCalendar()
        val book = DefaultData.book("TJS").copy(accounts = listOf(cash, card))
        val ids = book.categories.filter { it.kind == CategoryKind.Expense }.take(3).map { it.id }
        return Frequent(book, ids[0], ids[1], ids[2])
    }

    private fun spend(amount: Minor, category: Id, days: Long, from: Id = cash.id) =
        Record(type = RecordType.Expense, amount = amount, accountID = from, categoryID = category, date = ago(days))

    @Test
    fun theMostUsedComeFirstWithTheirPriceOrAmounts() {
        val f = frequent()
        val book = f.book.copy(
            records = listOf(
                spend(18_00, f.coffee, 1, card.id), spend(18_00, f.coffee, 2), spend(18_00, f.coffee, 3), spend(20_00, f.coffee, 4),
                spend(60_00, f.market, 1), spend(30_00, f.market, 2), spend(45_00, f.market, 3),
                spend(25_00, f.taxi, 1),
            ),
        )
        val list = book.frequentExpenses(now = now)
        assertEquals(listOf(f.coffee, f.market), list.map { it.categoryID }, "одна поездка на такси — не частая")
        assertEquals(18_00L, list[0].amount)
        assertEquals(card.id, list[0].accountID, "счёт, которым платили последний раз")
        assertNull(list[1].amount)
        assertEquals(listOf(30_00L, 45_00L, 60_00L), list[1].usual)
    }

    @Test
    fun plansOldOnesAndOtherTypesDoNotCount() {
        val f = frequent()
        val planned = spend(10_00, f.coffee, 1).copy(plannedPaymentID = UUID.randomUUID())
        val loan = spend(10_00, f.coffee, 2).copy(loanID = UUID.randomUUID())
        val income = spend(10_00, f.taxi, 1).copy(type = RecordType.Income)
        val book = f.book.copy(records = listOf(planned, loan, income, income, spend(5_00, f.market, 100), spend(5_00, f.market, 101)))
        assertTrue(book.frequentExpenses(now = now).isEmpty())
    }

    @Test
    fun ownExpensesGoFirstAndReplaceTheirCategory() {
        val f = frequent()
        var book = f.book.copy(
            records = listOf(spend(18_00, f.coffee, 1), spend(18_00, f.coffee, 2), spend(7_00, f.market, 1), spend(7_00, f.market, 2)),
            templates = listOf(
                RecordTemplate(name = "Капучино", amount = 22_00, accountID = UUID.randomUUID(), categoryID = f.coffee),
                RecordTemplate(name = "Зарплата", type = RecordType.Income, amount = 1_00, categoryID = f.coffee),
                RecordTemplate(name = "Без категории", amount = 1_00),
            ),
        )
        val list = book.frequentExpenses(now = now)
        assertEquals("Капучино", list.map { it.name }.first())
        assertEquals(listOf(f.coffee, f.market), list.map { it.categoryID })
        assertEquals(22_00L, list[0].amount)
        assertEquals(cash.id, list[0].accountID, "удалённый счёт заменяется используемым")
        assertEquals(1, book.frequentExpenses(limit = 1, now = now).size)
        book = book.copy(accounts = emptyList())
        assertTrue(book.frequentExpenses(now = now).isEmpty())
    }

    @Test
    fun aTileMakesAnExpenseThatCanBeTakenBack() {
        val f = frequent()
        val book = f.book.copy(records = listOf(spend(18_00, f.coffee, 1), spend(18_00, f.coffee, 2)))
        val store = Store(null, clock = { now })
        store.update { book }
        val entry = FrequentEntry { now }
        val tile = store.current.frequentExpenses(now = now)[0]
        entry.add(tile, 18_00, store)
        entry.add(tile, 18_00, store)
        assertEquals(3, store.current.records.size, "двойное нажатие записывает один раз")
        assertEquals(-54_00L, store.current.balance(cash.id, now = now))
        entry.undo(store)
        assertEquals(2, store.current.records.size)
        assertNull(entry.done.value)
    }

    @Test
    fun theBlockHasAPlaceButIsNotSavedInTheBook() {
        val records = DashboardWidget.LastRecords
        assertEquals(listOf(records, DashboardWidget.Frequent, DashboardWidget.Goals), DashboardWidget.home(listOf(records, DashboardWidget.Goals), 1))
        assertEquals(listOf(records, DashboardWidget.Frequent), DashboardWidget.home(listOf(records), 9))
        assertEquals(listOf(records), DashboardWidget.home(listOf(records), -1))
        val store = Store(null)
        assertEquals(1, store.setWidgets(listOf(DashboardWidget.Goals, DashboardWidget.Frequent, DashboardWidget.Budgets)))
        assertEquals(listOf(DashboardWidget.Goals, DashboardWidget.Budgets), store.current.widgets)
        assertEquals(-1, store.setWidgets(listOf(DashboardWidget.Goals)))
    }
}
