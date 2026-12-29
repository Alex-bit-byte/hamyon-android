package com.azizov.hamyon.logic

import java.io.File
import java.math.BigDecimal
import java.time.Instant
import java.time.temporal.ChronoUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Находки проверки декабря 2026, по тесту на каждую (AuditDecemberTests iPhone). */
class AuditDecemberTest {
    private class Audit(val store: Store, val cash: Id, val card: Id, val food: Id)

    /** Основная TJS, наличные, карта в USD (курс 10), одна категория расходов. */
    private fun book(): Book {
        useTestCalendar()
        val cash = Account(name = "Наличные", currency = "TJS", initialBalance = 1_000_00)
        val card = Account(name = "Карта", kind = AccountKind.Card, currency = "USD", initialBalance = 1_000_00)
        val food = Category(name = "Продукты", icon = "cart", color = 0)
        return Book(
            isSetUp = true,
            currencies = listOf(Currency("TJS", BigDecimal.ONE), Currency("USD", BigDecimal(10))),
            accounts = listOf(cash, card),
            categories = listOf(food, Category(name = "Рынок", parentID = food.id, icon = "carrot", color = 0)),
        )
    }

    private fun audit(): Audit {
        val book = book()
        return Audit(Store(null, book), book.accounts[0].id, book.accounts[1].id, book.categories[0].id)
    }

    private fun days(count: Long): Instant = Instant.now().plus(count, ChronoUnit.DAYS)

    private fun loan(account: Id, firstPayment: Instant) = Loan(
        name = "Кредит", principal = 10_000_00, annualRate = BigDecimal(24), termMonths = 12,
        start = firstPayment, firstPayment = firstPayment, accountID = account,
    )

    private fun Store.summary() = current.summary(current.allLoans[0])

    // MARK: Кредиты

    @Test
    fun paymentsBeforeTodayCountAsMade() {
        useTestCalendar()
        val first = AppCalendar.current.plus(Instant.now(), -11, ChronoUnit.MONTHS)
        assertEquals(11, LoanMath.pastPayments(first, 24))
        assertEquals(6, LoanMath.pastPayments(first, 6))
        assertEquals(0, LoanMath.pastPayments(Instant.now(), 24))
    }

    @Test
    fun anExtraPaymentDoesNotChangeAPaymentMadeEarly() {
        val a = audit()
        val item = loan(a.cash, days(3))
        a.store.save(item)
        a.store.payNextInstallment(item.id)
        val paid = a.store.current.records.last().amount
        val before = a.store.summary().remaining
        a.store.addExtraPayment(item.id, 5_000_00, Instant.now())
        val after = a.store.summary()
        assertEquals(paid, after.schedule[0].payment)
        assertEquals(before - 5_000_00, after.remaining)
    }

    @Test
    fun aDeletedLoanPaymentIsOwedAgain() {
        val a = audit()
        val item = loan(a.cash, days(3))
        a.store.save(item)
        a.store.payNextInstallment(item.id)
        a.store.addExtraPayment(item.id, 5_000_00, Instant.now())
        a.store.deleteRecord(a.store.current.records.first { !it.note.startsWith(extraPaymentNote) }.id)
        assertEquals(0, a.store.current.allLoans[0].handled)
        assertEquals(5_000_00L, a.store.summary().remaining)
        a.store.deleteRecord(a.store.current.records[0].id)
        assertTrue(a.store.current.allLoans[0].extras.isEmpty())
        assertEquals(10_000_00L, a.store.summary().remaining)
    }

    @Test
    fun aDeletedAutomaticPaymentDoesNotComeBackByItself() {
        val a = audit()
        a.store.save(loan(a.cash, days(-1)).copy(autoPay = true))
        a.store.runDuePayments()
        val made = a.store.current.records.first()
        val notes = a.store.current.deletionNotes(setOf(made.id))
        assertTrue(notes.any { it is DeletionNote.LoanRecounted && it.stopsAutoPay })
        a.store.deleteRecord(made.id)
        a.store.runDuePayments()
        assertTrue(a.store.current.records.isEmpty())
        assertEquals(0, a.store.current.allLoans[0].handled)
        assertFalse(a.store.current.allLoans[0].autoPay)
    }

    @Test
    fun aLongScheduleStillClosesTheDebt() {
        useTestCalendar()
        val start = Instant.ofEpochSecond(1_800_000_000)
        val schedule = LoanMath.schedule(
            500_000_00, BigDecimal(18), 360, LoanScheme.Annuity, start,
            extras = listOf(LoanExtraPayment(date = start.plus(400, ChronoUnit.DAYS), amount = 100_000_00)),
        )
        assertEquals(0L, schedule.last().balanceAfter)
        assertEquals(400_000_00L, schedule.sumOf { it.principal })
        assertEquals(1, schedule.take(13).map { it.payment }.toSet().size)
        assertTrue(schedule[20].payment < schedule[0].payment)
    }

    // MARK: Цели и долги

    @Test
    fun aDeletedDepositLeavesTheGoal() {
        val a = audit()
        val goal = Goal(name = "Отпуск", target = 1_000_00)
        a.store.save(goal)
        a.store.addToGoal(goal.id, 100_00, a.cash)
        // 33,33 не делится на доллары ровно: ничего не должно остаться.
        a.store.addToGoal(goal.id, 33_33, a.card)
        a.store.deleteRecord(a.store.current.records.last().id)
        assertEquals(100_00L, a.store.current.goals[0].saved)
        val record = a.store.current.records.first().copy(amount = 60_00)
        a.store.save(record)
        assertEquals(60_00L, a.store.current.goals[0].saved)
        a.store.deleteRecord(record.id)
        assertEquals(0L, a.store.current.goals[0].saved)
        assertEquals(0L, a.store.current.goals[0].deposits?.sumOf { it.amount })
    }

    @Test
    fun aDeletedWithdrawalReturnsToTheGoal() {
        val a = audit()
        val goal = Goal(name = "Отпуск", target = 100_00)
        a.store.save(goal)
        a.store.addToGoal(goal.id, 100_00, a.cash)
        a.store.completeGoal(goal.id, a.cash)
        a.store.deleteRecord(a.store.current.records.last().id)
        assertEquals(100_00L, a.store.current.goals[0].saved)
        assertEquals(GoalState.Active, a.store.current.goals[0].state)
    }

    @Test
    fun aDebtFollowsItsRepayments() {
        val a = audit()
        val debt = Debt(direction = DebtDirection.Lent, person = "Фаррух", accountID = a.cash, amount = 100_00, date = Instant.now())
        a.store.save(debt)
        a.store.addRepayment(debt.id, 100_00, a.cash, Instant.now())
        assertEquals(DebtState.Closed, a.store.current.debts[0].state)
        var repayment = a.store.current.records.last().copy(amount = 40_00)
        a.store.save(repayment)
        assertEquals(DebtState.Active, a.store.current.debts[0].state)
        repayment = repayment.copy(amount = 100_00)
        a.store.save(repayment)
        assertEquals(DebtState.Closed, a.store.current.debts[0].state)
        a.store.eraseRecords(Instant.now())
        assertEquals(DebtState.Active, a.store.current.debts[0].state)
    }

    @Test
    fun aDebtClosedByHandStaysClosed() {
        val a = audit()
        val debt = Debt(direction = DebtDirection.Lent, person = "Фаррух", accountID = a.cash, amount = 100_00, date = Instant.now())
        a.store.save(debt)
        a.store.addRepayment(debt.id, 40_00, a.cash, Instant.now())
        a.store.setDebtState(DebtState.Closed, debt.id)
        a.store.save(a.store.current.records.last().copy(note = "Наличными"))
        assertEquals(DebtState.Closed, a.store.current.debts[0].state)
    }

    // MARK: Бюджеты, шаблоны, цены, курсы

    @Test
    fun aBudgetWithoutItsOnlyFilterGoesInsteadOfCountingEverything() {
        val a = audit()
        val market = a.store.current.children(a.food).first().id
        val label = RecordLabel(name = "Дача", color = 0)
        a.store.save(label)
        a.store.save(Budget(name = "Еда", amount = 1_00, categoryIDs = listOf(a.food)))
        a.store.save(Budget(name = "Рынок", amount = 1_00, categoryIDs = listOf(market)))
        a.store.save(Budget(name = "Карта", amount = 1_00, accountIDs = listOf(a.card)))
        a.store.save(Budget(name = "Дача", amount = 1_00, labelIDs = listOf(label.id)))
        a.store.save(Budget(name = "Всё", amount = 1_00))
        assertEquals(listOf("Рынок"), a.store.current.budgetsOnly(setOf(market)).map { it.name })
        a.store.deleteCategory(a.food)
        assertEquals(listOf("Карта", "Дача", "Всё"), a.store.current.budgets.map { it.name })
        assertEquals(listOf("Карта"), a.store.current.accountDeletion(a.card).budgets)
        a.store.deleteAccount(a.card)
        a.store.deleteLabel(label.id)
        assertEquals(listOf("Всё"), a.store.current.budgets.map { it.name })
    }

    @Test
    fun aTemplateForgetsADeletedAccount() {
        val a = audit()
        a.store.save(RecordTemplate(name = "На карту", type = RecordType.Transfer, accountID = a.cash, toAccountID = a.card))
        a.store.deleteAccount(a.card)
        assertNull(a.store.current.templates[0].toAccountID)
        assertEquals(a.cash, a.store.current.templates[0].accountID)
    }

    @Test
    fun shoppingPricesFollowTheBaseCurrency() {
        val a = audit()
        a.store.update {
            it.copy(
                shopping = listOf(
                    ShoppingList(
                        name = "Дом", items = listOf(ShoppingItem(name = "Рис", price = 50_00)),
                        staples = listOf(ShoppingItem(name = "Чай", price = 20_00)), prices = mapOf("рис" to 50_00L),
                    ),
                ),
            )
        }
        a.store.changeBaseCurrency("USD")
        val list = a.store.current.shopping.orEmpty()[0]
        assertEquals(5_00L, list.items[0].price)
        assertEquals(2_00L, list.staples[0].price)
        assertEquals(5_00L, list.prices["рис"])
    }

    @Test
    fun aCopyTakesTodaysRateAndIsNotASecondRepayment() {
        val a = audit()
        a.store.save(Record(type = RecordType.Expense, amount = 10_00, accountID = a.card, categoryID = a.food, date = days(-1)))
        a.store.setRate("USD", BigDecimal(12))
        val original = a.store.current.records[0]
        assertEquals(100_00L, a.store.current.inBase(original))
        a.store.duplicate(original.id)
        assertEquals(120_00L, a.store.current.inBase(a.store.current.records.last()))
        val debt = Debt(direction = DebtDirection.Borrowed, person = "Брат", accountID = a.card, amount = 50_00, date = Instant.now())
        a.store.save(debt)
        a.store.addRepayment(debt.id, 10_00, a.card, Instant.now())
        a.store.duplicate(a.store.current.records.last().id)
        assertEquals(40_00L, a.store.current.remaining(a.store.current.debts[0]))
    }

    // MARK: Сохранность

    @Test
    fun deletingAnAccountSaysWhatGoesAndKeepsACopy() {
        val folder = kotlin.io.path.createTempDirectory("hamyon").toFile()
        try {
            val a = audit()
            val store = Store(File(folder, "hamyon.json"), a.store.current)
            store.save(Debt(direction = DebtDirection.Lent, person = "Фаррух", accountID = a.card, amount = 1_00, date = Instant.now()))
            store.save(loan(a.card, days(1)))
            val message = store.current.accountDeletion(a.card)
            assertEquals(1, message.debts)
            assertEquals(1, message.loans)
            store.deleteAccount(a.card)
            val copy = BookJson.decodeForStore(store.snapshots().first().file.readText())
            assertEquals(1, copy.debts.size)
            assertEquals(1, copy.loans?.size)
            store.flush()
            assertEquals(1, Store(File(folder, "hamyon.json")).current.accounts.size)
        } finally {
            folder.deleteRecursively()
        }
    }

    @Test
    fun manyChangesInARowEndUpInTheFile() {
        val folder = kotlin.io.path.createTempDirectory("hamyon").toFile()
        try {
            val a = audit()
            val file = File(folder, "hamyon.json")
            val store = Store(file, a.store.current, background = true)
            for (amount in 1..50) {
                store.save(Record(type = RecordType.Expense, amount = amount.toLong(), accountID = a.cash, categoryID = a.food, date = Instant.now()))
            }
            assertTrue(store.flush())
            assertEquals((1L..50L).toList(), BookJson.decodeForStore(file.readText()).records.map { it.amount })
        } finally {
            folder.deleteRecursively()
        }
    }

    @Test
    fun aPhotoNameCannotLeaveTheFolder() {
        val folder = File("/data/photos")
        for (name in listOf("../victim.json", "../../a.jpg", "..", ".", "", "/", "/etc/hosts", "a/../../b.jpg", "..\\x")) {
            val path = File(folder, photoFileName(name)).canonicalFile
            assertEquals(folder.canonicalFile, path.parentFile, name)
            assertTrue(path != folder.canonicalFile, name)
        }
        assertEquals("a.jpg", photoFileName("a.jpg"))
    }

    @Test
    fun namesAreNotFormulasInTheTable() {
        val a = audit()
        val label = RecordLabel(name = "=1+1", color = 0)
        a.store.save(label)
        a.store.update {
            it.copy(
                accounts = listOf(it.accounts[0].copy(name = "@счёт")) + it.accounts.drop(1),
                categories = listOf(it.categories[0].copy(name = "+еда")) + it.categories.drop(1),
            )
        }
        a.store.save(Record(type = RecordType.Expense, amount = 1_00, accountID = a.cash, categoryID = a.food, date = Instant.now(), labelIDs = listOf(label.id)))
        val row = CsvExport.records(a.store.current).split("\n").filter { it.isNotBlank() }[1]
        assertTrue(";'=1+1;" in row && ";'@счёт;" in row && ";'+еда;" in row, row)
    }
}
