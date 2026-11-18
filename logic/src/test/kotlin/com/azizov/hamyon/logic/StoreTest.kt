package com.azizov.hamyon.logic

import java.io.File
import java.nio.file.Files
import java.time.Instant
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Перенесено из GoalAndDebtTests и StoreTests. */
class StoreTest {
    @Test fun storeKeepsGoalStateInStep() {
        val store = Store(null, sample().book)
        val goal = Goal(name = "Ноутбук", target = 100_00)
        store.save(goal)
        store.addToGoal(goal.id, 100_00)
        // Полная, но деньги ещё лежат: цель не закончена.
        assertEquals(GoalState.Active, store.current.goals[0].state)
        assertTrue(store.current.goals[0].isFull)
        store.addToGoal(goal.id, -10_00)
        assertFalse(store.current.goals[0].isFull)
        assertEquals(90_00L, store.current.goals[0].saved)
        // Снятие всего из полной цели заканчивает её.
        store.addToGoal(goal.id, 10_00)
        store.completeGoal(goal.id)
        assertEquals(GoalState.Reached, store.current.goals[0].state)
        assertEquals(0L, store.current.goals[0].saved)
        assertEquals(0L, store.current.goals[0].deposits?.sumOf { it.amount })
        // Повтор начинает заново; деньги в завершённую цель делают то же.
        store.repeatGoal(goal.id)
        assertEquals(GoalState.Active, store.current.goals[0].state)
        store.completeGoal(goal.id)
        store.addToGoal(goal.id, 5_00)
        assertEquals(GoalState.Active, store.current.goals[0].state)
        assertEquals(5_00L, store.current.goals[0].saved)
    }

    @Test fun lentMoneyAndRepayments() {
        val s = sample()
        val store = Store(null, s.book)
        val debt = Debt(direction = DebtDirection.Lent, person = "Фаррух", accountID = s.cash, amount = 40_00, date = date("2026-11-01"))
        store.save(debt)
        assertEquals(60_00L, store.current.balance(s.cash))
        assertEquals(40_00L, store.current.remaining(debt))

        // Правка суммы двигает и открывающую запись.
        val bigger = debt.copy(amount = 50_00)
        store.save(bigger)
        assertEquals(50_00L, store.current.balance(s.cash))
        assertEquals(1, store.current.records.count { it.debtID == debt.id })

        store.addRepayment(debt.id, 20_00, s.cash, date("2026-11-05"))
        assertEquals(30_00L, store.current.remaining(bigger))
        assertEquals(DebtState.Active, store.current.debts[0].state)
        store.addRepayment(debt.id, 30_00, s.cash, date("2026-11-06"))
        assertEquals(DebtState.Closed, store.current.debts[0].state)
        assertEquals(100_00L, store.current.balance(s.cash))

        store.deleteDebt(debt.id)
        assertTrue(store.current.debts.isEmpty())
        assertEquals(3, store.current.records.size)
        assertTrue(store.current.records.all { it.debtID == null })
    }

    @Test fun borrowedMoneyComesIn() {
        val s = sample()
        val store = Store(null, s.book)
        val debt = Debt(direction = DebtDirection.Borrowed, person = "Банк", accountID = s.cash, amount = 40_00, date = date("2026-11-01"))
        store.save(debt)
        assertEquals(140_00L, store.current.balance(s.cash))
        store.addRepayment(debt.id, 10_00, s.cash, date("2026-11-02"))
        assertEquals(130_00L, store.current.balance(s.cash))
        assertEquals(30_00L, store.current.remaining(debt))
    }

    @Test fun overviewSplitsIncomeDebtsLoansAndBudgetPerMonth() {
        val s = sample()
        val debt = UUID.randomUUID()
        val loan = UUID.randomUUID()
        val book = s.book.copy(
            records = listOf(
                Record(type = RecordType.Income, amount = 1000_00, accountID = s.cash, date = date("2026-11-02")),
                Record(type = RecordType.Expense, amount = 100_00, accountID = s.cash, categoryID = s.food, date = date("2026-11-03")),
                Record(type = RecordType.Expense, amount = 300_00, accountID = s.cash, date = date("2026-11-04"), debtID = debt),
                Record(type = RecordType.Income, amount = 50_00, accountID = s.cash, date = date("2026-11-05"), debtID = debt),
                Record(type = RecordType.Expense, amount = 150_00, accountID = s.cash, date = date("2026-11-06"), loanID = loan),
            ),
            budgets = listOf(Budget(name = "Еда", amount = 200_00)),
        )
        val store = Store(null, book)
        val november = store.current.overview(2026)[10]
        assertEquals(1000_00L, november.income)
        assertEquals(300_00L, november.debts)
        assertEquals(150_00L, november.loans)
        assertEquals(200_00L, november.budget)
        // Обычные расходы покрыты бюджетом, отдельно не перечисляются.
        assertEquals(350_00L, november.free)
    }

    @Test fun aMonthWithoutIncomeHasNoFreeMoneyYet() {
        val s = sample()
        val book = s.book.copy(
            budgets = listOf(Budget(name = "Еда", amount = 200_00)),
            records = listOf(Record(type = RecordType.Income, amount = 500_00, accountID = s.cash, date = date("2026-11-02"))),
        )
        val months = book.overview(2026)
        assertEquals(300_00L, months[10].free)
        assertNull(months[11].free, "декабрь: бюджет есть, дохода нет, вычитать не из чего")
        assertEquals(200_00L, months[11].budget, "сам бюджет всё равно виден")
    }

    @Test fun erasingAMonthKeepsOtherMonthsAndAccounts() {
        val s = sample()
        val book = s.book.copy(records = listOf(
            Record(type = RecordType.Expense, amount = 1_00, accountID = s.cash, categoryID = s.food, date = date("2026-11-02")),
            Record(type = RecordType.Expense, amount = 1_00, accountID = s.cash, categoryID = s.food, date = date("2026-11-30")),
            Record(type = RecordType.Expense, amount = 1_00, accountID = s.cash, categoryID = s.food, date = date("2026-10-31")),
        ))
        val store = Store(null, book, zone = testZone)
        val removed = store.eraseRecords(date("2026-11-15"))
        assertEquals(2, removed)
        assertEquals(1, store.current.records.size)
        assertEquals(book.accounts.size, store.current.accounts.size)
        store.eraseAll()
        assertFalse(store.current.isSetUp)
        assertTrue(store.current.records.isEmpty())
    }

    @Test fun deletingAnAccountRemovesItsRecordsButNotTheLastAccount() {
        val s = sample()
        val book = s.book.copy(
            records = listOf(
                Record(type = RecordType.Expense, amount = 1_00, accountID = s.cash, categoryID = s.food, date = date("2026-11-02")),
                Record(type = RecordType.Transfer, amount = 1_00, accountID = s.cash, toAccountID = s.card, date = date("2026-11-02")),
                Record(type = RecordType.Expense, amount = 1_00, accountID = s.card, categoryID = s.food, date = date("2026-11-02")),
            ),
            budgets = listOf(Budget(name = "B", amount = 1, accountIDs = listOf(s.card, s.cash))),
        )
        val store = Store(null, book)
        store.deleteAccount(s.card)
        assertEquals(1, store.current.accounts.size)
        // Собственный расход карты уходит; перевод на неё остаётся на наличных расходом.
        assertEquals(listOf(RecordType.Expense, RecordType.Expense), store.current.records.map { it.type })
        assertTrue(store.current.records.all { it.accountID == s.cash })
        assertEquals(listOf(s.cash), store.current.budgets[0].accountIDs)
        store.deleteAccount(s.cash)
        assertEquals(1, store.current.accounts.size)
    }

    @Test fun deletingASubcategoryMovesRecordsToTheParent() {
        val s = sample()
        val book = s.book.copy(records = listOf(
            Record(type = RecordType.Expense, amount = 1_00, accountID = s.cash, categoryID = s.market, date = date("2026-11-02")),
        ))
        val store = Store(null, book)
        store.deleteCategory(s.market)
        assertEquals(s.food, store.current.records[0].categoryID)
        store.deleteCategory(s.food)
        assertNull(store.current.records[0].categoryID)
        assertEquals(1, store.current.categories.size)
    }

    @Test fun savingCleansTransferFieldsAndLimitsLabels() {
        val s = sample()
        val store = Store(null, s.book)
        val labels = (0 until 7).map { UUID.randomUUID() }
        store.save(Record(type = RecordType.Expense, amount = 1, accountID = s.cash, toAccountID = s.card, toAmount = 5,
            categoryID = s.food, date = date("2026-11-02"), labelIDs = labels))
        assertNull(store.current.records[0].toAccountID)
        assertEquals(Record.MAX_LABELS, store.current.records[0].labelIDs.size)
        store.save(Record(type = RecordType.Transfer, amount = 1, accountID = s.cash, toAccountID = s.card,
            categoryID = s.food, date = date("2026-11-02")))
        assertNull(store.current.records[1].categoryID)
    }

    @Test fun fileRoundTripAndCorruptFileIsSetAside() {
        val folder = Files.createTempDirectory("hamyon").toFile()
        try {
            val file = File(folder, "hamyon.json")
            val store = Store(file)
            store.setUp("USD")
            val account = store.current.accounts[0].id
            store.save(Record(type = RecordType.Expense, amount = 12_34, accountID = account, date = date("2026-11-02"), note = "Тест"))
            val reopened = Store(file)
            assertEquals(store.current, reopened.current)
            assertEquals("USD", reopened.current.baseCurrency)

            file.writeText("{ not json")
            val broken = Store(file)
            assertNotNull(broken.loadProblem)
            assertFalse(broken.current.isSetUp)
            assertTrue(folder.list().orEmpty().any { it.startsWith("hamyon.corrupt-") })
        } finally {
            folder.deleteRecursively()
        }
    }

    @Test fun freshBookHasCategoriesAndACashAccount() {
        val book = DefaultData.book("TJS")
        assertEquals(1, book.accounts.size)
        assertTrue(book.topCategories(CategoryKind.Expense).isNotEmpty())
        assertTrue(book.topCategories(CategoryKind.Income).isNotEmpty())
        assertTrue(book.categories.any { it.parentID != null })
    }

    @Test fun csvEscapesSeparators() {
        assertEquals("просто", CsvExport.escape("просто"))
        assertEquals("\"а;б\"", CsvExport.escape("а;б"))
        assertEquals("\"он сказал \"\"да\"\"\"", CsvExport.escape("он сказал \"да\""))
        val s = sample()
        val book = s.book.copy(records = listOf(
            Record(type = RecordType.Expense, amount = 1_50, accountID = s.cash, categoryID = s.food, date = date("2026-11-02"), note = "кофе; булка"),
        ))
        val lines = CsvExport.records(book).split("\n").filter { it.isNotEmpty() }
        assertEquals(2, lines.size)
        assertTrue("\"-1,5\"" in lines[1])
        assertTrue("\"кофе; булка\"" in lines[1])
    }
}
