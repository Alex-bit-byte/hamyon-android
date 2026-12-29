package com.azizov.hamyon.logic

import java.io.File
import java.math.BigDecimal
import java.time.Instant
import java.time.temporal.ChronoUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** Находки второй проверки декабря 2026 (AuditCodeTests iPhone; облачная часть — в тестах синхронизации). */
class AuditCodeTest {
    private class Audit(val book: Book, val cash: Id, val card: Id, val food: Id)

    private fun audit(): Audit {
        useTestCalendar()
        val cash = Account(name = "Наличные", currency = "TJS", initialBalance = 1_000_00)
        val card = Account(name = "Карта", kind = AccountKind.Card, currency = "USD")
        val food = Category(name = "Продукты", icon = "cart", color = 0)
        val book = Book(
            isSetUp = true,
            currencies = listOf(Currency("TJS", BigDecimal.ONE), Currency("USD", BigDecimal(10))),
            accounts = listOf(cash, card),
            categories = listOf(food),
        )
        return Audit(book, cash.id, card.id, food.id)
    }

    private fun record(type: RecordType, amount: Minor, account: Id, on: Instant, category: Id? = null) =
        Record(type = type, amount = amount, accountID = account, categoryID = category, date = on)

    @Test
    fun aFailedWriteIsKnownAndRepeated() {
        val folder = kotlin.io.path.createTempDirectory("hamyon").toFile()
        try {
            // На месте папки лежит файл: записать нельзя, пока он там.
            val blocker = File(folder, "data")
            val file = File(blocker, "hamyon.json")
            val store = Store(file)
            assertTrue(store.flush())
            blocker.writeText("")
            val book = audit().book
            store.update { book }
            assertFalse(store.flush())
            blocker.delete()
            assertTrue(store.flush())
            assertEquals(2, BookJson.decodeForStore(file.readText()).accounts.size)
        } finally {
            folder.deleteRecursively()
        }
    }

    @Test
    fun aPaymentRecordedWhileItsFormWasOpenStaysRecorded() {
        val a = audit()
        val store = Store(null, a.book)
        val payment = PlannedPayment(
            name = "Связь", amount = 10_00, accountID = a.cash, categoryID = a.food,
            startDate = Instant.now().minus(1, ChronoUnit.DAYS), autoConfirm = true,
        )
        store.save(payment)
        store.runDuePayments()
        assertEquals(1, store.current.records.size)
        store.save(payment.copy(note = "новая заметка"))
        store.runDuePayments()
        assertEquals(1, store.current.records.size)
        assertEquals("новая заметка", store.current.planned[0].note)
    }

    @Test
    fun monthlyBudgetsAreSetAsideForEveryMonthOfThePeriod() {
        val a = audit()
        var book = a.book.copy(budgets = listOf(Budget(name = "Еда", amount = 300_00, categoryIDs = listOf(a.food))))
        val now = date("2026-10-10")
        val year = DateRange(date("2026-01-01").startOfDay, date("2027-01-01").startOfDay)
        assertEquals(-900_00L, book.forecast(year, now = now)?.budgets)
        // Половина ноября — это половина лимита.
        assertEquals(-450_00L, book.forecast(DateRange(now, date("2026-11-16").startOfDay), now = now)?.budgets)
        // Платёж внутри бюджета и в следующих месяцах не считается дважды.
        book = book.copy(planned = listOf(PlannedPayment(name = "Рынок", amount = 100_00, accountID = a.cash, categoryID = a.food, startDate = date("2026-10-20"))))
        val forecast = book.forecast(year, now = now)
        assertEquals(-900_00L, forecast?.budgets)
        assertEquals(100_00L, forecast?.remainder)
    }

    @Test
    fun aPeriodAheadCountsTheDaysBeforeItToo() {
        val a = audit()
        val now = date("2026-10-11")
        val book = a.book.copy(records = (1..10).map { record(RecordType.Expense, 10_00, a.cash, date("2026-10-%02d".format(it)), a.food) })
        val ahead = DateRange(date("2026-11-01").startOfDay, date("2026-12-01").startOfDay)
        val forecast = book.forecast(ahead, now = now)
        assertEquals(51, forecast?.daysLeft)
        assertEquals(-510_00L, forecast?.usual)
    }

    @Test
    fun aPlannedTransferOutOfTheStatisticsLowersTheForecast() {
        val a = audit()
        val now = date("2026-10-11")
        val book = a.book.copy(
            accounts = listOf(a.book.accounts[0], a.book.accounts[1].copy(excludedFromStats = true)),
            planned = listOf(PlannedPayment(name = "В копилку", type = RecordType.Transfer, amount = 200_00, accountID = a.cash, toAccountID = a.card, startDate = date("2026-10-20"))),
        )
        val month = Period(PeriodMode.Month, now).range()
        assertEquals(800_00L, book.forecast(month, now = now)?.end)
        val counted = book.copy(accounts = listOf(a.book.accounts[0], a.book.accounts[1]))
        assertEquals(1_000_00L, counted.forecast(month, now = now)?.end)
    }

    @Test
    fun aLongOwnPeriodIsShownByMonths() {
        val a = audit()
        val book = a.book.copy(records = listOf(record(RecordType.Expense, 7_00, a.cash, date("2026-12-20"), a.food)))
        fun custom(from: String, to: String) = Period(PeriodMode.Custom, date(from), customStart = date(from), customEnd = date(to))
        val points = book.cashFlow(custom("2025-01-15", "2026-12-31"))
        assertEquals(24, points.size)
        assertEquals(7_00L, points.last().expense)
        assertEquals(31, book.cashFlow(custom("2026-12-01", "2026-12-31")).size)
    }

    @Test
    fun aRepaymentKeepsItsRate() {
        val a = audit()
        val debt = Debt(direction = DebtDirection.Lent, person = "Али", accountID = a.cash, amount = 1_000_00, date = Instant.now())
        val repayment = record(RecordType.Income, 50_00, a.card, Instant.now()).copy(debtID = debt.id, rate = BigDecimal(10))
        var book = a.book.copy(debts = listOf(debt), records = listOf(repayment))
        assertEquals(500_00L, book.remaining(debt))
        book = book.copy(currencies = listOf(book.currencies[0], Currency("USD", BigDecimal(20))))
        assertEquals(500_00L, book.remaining(debt))
    }

    @Test
    fun anExtraPaymentCountsAtOnceWhenAnotherIsOverdue() {
        val a = audit()
        val store = Store(null, a.book)
        val loan = Loan(
            name = "Кредит", principal = 12_000_00, annualRate = BigDecimal.ZERO, termMonths = 12,
            start = Instant.now().minus(40, ChronoUnit.DAYS), firstPayment = Instant.now().minus(5, ChronoUnit.DAYS), accountID = a.cash,
        )
        store.save(loan)
        store.addExtraPayment(loan.id, 2_000_00, Instant.now())
        assertEquals(10_000_00L, store.current.summary(store.current.allLoans[0]).remaining)
    }

    @Test
    fun nextMonthsBudgetAlertIsAnotherOne() {
        val a = audit()
        val book = a.book.copy(budgets = listOf(Budget(name = "Еда", amount = 100_00, categoryIDs = listOf(a.food))))
        fun alert(day: String): String? {
            val after = book.copy(records = book.records + record(RecordType.Expense, 150_00, a.cash, date(day), a.food))
            return Reminders.budgetAlerts(book, after, date(day)).firstOrNull()?.id
        }
        assertEquals(alert("2026-10-05"), alert("2026-10-20"))
        assertNotEquals(alert("2026-10-05"), alert("2026-11-05"))
    }

    @Test
    fun theExportTellsWhatArrived() {
        val a = audit()
        val book = a.book.copy(records = listOf(record(RecordType.Transfer, 100_00, a.cash, Instant.now()).copy(toAccountID = a.card, toAmount = 9_50)))
        val row = CsvExport.records(book).split("\n")[1].trimEnd('\r')
        assertTrue(row.endsWith(";\"9,5\";USD") || row.endsWith(";\"9,50\";USD") || row.endsWith(";9,50;USD") || row.endsWith(";9,5;USD"), row)
    }

    /** На iPhone день перелистывает снимок виджета; на Android виджеты и экраны считают из книги. */
    @Test
    fun aNewDayIsAnnouncedOnce() {
        val a = audit()
        var now = date("2026-10-30")
        val store = Store(null, a.book, clock = { now })
        assertTrue(store.dayChanged())
        val book = store.current
        assertFalse(store.dayChanged())
        now = date("2026-10-31")
        assertTrue(store.dayChanged())
        assertNotEquals(book, store.current)
        // Для слияния с облаком день ничего не значит.
        val here = store.current
        val cloud = here.copy(day = 0)
        assertEquals(cloud, Book.merged(cloud, here, cloud))
        assertTrue(store.adopt(cloud, replacing = here))
        assertEquals(here, store.current)
    }
}
