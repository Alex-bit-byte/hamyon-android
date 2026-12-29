package com.azizov.hamyon.logic

import java.math.BigDecimal
import java.time.Duration
import java.time.Instant
import kotlin.random.Random
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import org.junit.Before
import org.junit.Test

/** Два устройства начали с одной книги, изменили её порознь и встретились (все случаи BookMergeTests.swift). */
class BookMergeTest {
    /** Устройство: правки идут как через `Store`, в заданное время. */
    private class Device(var book: Book) {
        fun edit(minute: Int, change: (Book) -> Book): Device {
            val old = book
            book = change(old).track(old, time(minute))
            return this
        }
    }

    private companion object {
        fun time(minute: Int): Instant = Instant.ofEpochSecond(1_790_000_000L + minute * 60L)
    }

    @Before fun calendar() = useTestCalendar()

    private fun start(change: (Book) -> Book = { it }): Book = Device(Book())
        .edit(0) { DefaultData.book("TJS") }
        .edit(1) { book ->
            change(
                book.copy(
                    currencies = book.currencies + Currency("USD", BigDecimal(10)),
                    accounts = book.accounts + Account(name = "Карта", kind = AccountKind.Card, currency = "TJS", initialBalance = 1000_00, order = 1),
                ),
            )
        }.book

    /** Обе стороны встречи дают те же деньги и те же вещи. */
    private fun meet(base: Book?, a: Book, b: Book): Book {
        val one = Book.merged(base, a, b, time(1000))
        val two = Book.merged(base, b, a, time(1000))
        assertEquals(one.records.map { it.id }.toSet(), two.records.map { it.id }.toSet())
        assertEquals(one.accounts.sumOf { one.balance(it.id) }, two.accounts.sumOf { two.balance(it.id) })
        assertEquals(one.goals.map { it.saved }.sorted(), two.goals.map { it.saved }.sorted())
        // Повторная встреча с той же книгой ничего не меняет.
        assertEquals(one, Book.merged(b, one, b))
        assertEquals(one, Book.merged(base, one, one))
        return one
    }

    private fun expense(amount: Minor, book: Book, minute: Int = 1) =
        Record(type = RecordType.Expense, amount = amount, accountID = book.accounts[0].id, categoryID = book.categories[0].id, date = time(minute))

    private fun Book.record(index: Int, change: (Record) -> Record) = copy(records = records.mapIndexed { i, r -> if (i == index) change(r) else r })
    private fun Book.goal(change: (Goal) -> Goal) = copy(goals = goals.mapIndexed { i, g -> if (i == 0) change(g) else g })
    private fun Book.planned0(change: (PlannedPayment) -> PlannedPayment) = copy(planned = planned.mapIndexed { i, p -> if (i == 0) change(p) else p })
    private fun Book.loan(change: (Loan) -> Loan) = copy(loans = loans!!.mapIndexed { i, l -> if (i == 0) change(l) else l })

    @Test fun recordsAddedApartAreAllKept() {
        val base = start()
        val a = Device(base).edit(10) { it.copy(records = it.records + expense(5_00, base)) }
        val b = Device(base).edit(11) { it.copy(records = it.records + expense(7_00, base)) }
        assertEquals(listOf(5_00L, 7_00L), meet(base, a.book, b.book).records.map { it.amount }.sorted())
    }

    @Test fun differentFieldsOfOneRecordAreBothKept() {
        val base = start { it.copy(records = listOf(expense(5_00, it))) }
        val a = Device(base).edit(10) { book -> book.record(0) { it.copy(amount = 9_00) } }
        val b = Device(base).edit(11) { book -> book.record(0) { it.copy(note = "Обед", categoryID = base.categories[1].id) } }
        val record = meet(base, a.book, b.book).records[0]
        assertEquals(9_00L, record.amount)
        assertEquals("Обед", record.note)
        assertEquals(base.categories[1].id, record.categoryID)
    }

    @Test fun theLaterChangeOfOneFieldWins() {
        val base = start { it.copy(records = listOf(expense(5_00, it))) }
        val a = Device(base).edit(10) { book -> book.record(0) { it.copy(amount = 9_00) } }
        val b = Device(base).edit(11) { book -> book.record(0) { it.copy(amount = 8_00) } }
        assertEquals(8_00L, meet(base, a.book, b.book).records[0].amount)
    }

    @Test fun amountAndAccountComeFromOneDevice() {
        val base = start { book ->
            val with = book.copy(accounts = book.accounts + Account(name = "Доллары", currency = "USD", order = 2))
            with.copy(records = listOf(expense(100_00, with)))
        }
        val a = Device(base).edit(10) { book -> book.record(0) { it.copy(amount = 120_00) } }
        val b = Device(base).edit(11) { book -> book.record(0) { it.copy(accountID = base.accounts[2].id, amount = 10_00) } }
        val record = meet(base, a.book, b.book).records[0]
        assertEquals(base.accounts[2].id, record.accountID)
        assertEquals(10_00L, record.amount)
        assertEquals(BigDecimal(10), record.rate)
    }

    @Test fun aDeletedRecordStaysDeletedAndALaterEditBringsItBack() {
        val base = start { it.copy(records = listOf(expense(1_00, it), expense(2_00, it))) }
        val a = Device(base).edit(10) { it.copy(records = emptyList()) }
        val b = Device(base).edit(9) { book -> book.record(0) { it.copy(note = "раньше") } }
        assertTrue(meet(base, a.book, b.book).records.isEmpty())
        b.edit(12) { book -> book.record(1) { it.copy(amount = 3_00) } }
        assertEquals(listOf(3_00L), meet(base, a.book, b.book).records.map { it.amount })
    }

    @Test fun removingALabelDoesNotBringBackADeletedRecord() {
        val label = RecordLabel(name = "Поездка")
        val base = start { it.copy(labels = listOf(label), records = listOf(expense(1_00, it).copy(labelIDs = listOf(label.id)))) }
        val a = Device(base).edit(10) { it.copy(records = emptyList()) }
        val b = Device(base).edit(20) { book -> book.copy(labels = emptyList()).record(0) { it.copy(labelIDs = emptyList()) } }
        assertTrue(meet(base, a.book, b.book).records.isEmpty())
    }

    @Test fun labelsPutAndTakenApart() {
        val labels = listOf("А", "Б", "В").map { RecordLabel(name = it) }
        val base = start { it.copy(labels = labels, records = listOf(expense(1_00, it).copy(labelIDs = listOf(labels[0].id)))) }
        val a = Device(base).edit(10) { book -> book.record(0) { it.copy(labelIDs = listOf(labels[0].id, labels[1].id)) } }
        val b = Device(base).edit(11) { book -> book.record(0) { it.copy(labelIDs = listOf(labels[2].id)) } }
        assertEquals(setOf(labels[1].id, labels[2].id), meet(base, a.book, b.book).records[0].labelIDs.toSet())
    }

    @Test fun anAccountComesBackWhenTheOtherDeviceWroteToIt() {
        val base = start()
        val card = base.accounts[1].id
        val a = Device(base).edit(10) { book -> book.copy(accounts = book.accounts.filter { it.id != card }) }
        val b = Device(base).edit(9) { it.copy(records = it.records + Record(type = RecordType.Expense, amount = 5_00, accountID = card, date = time(9))) }
        val book = meet(base, a.book, b.book)
        assertNotNull(book.account(card))
        assertEquals(995_00L, book.balance(card))
        assertTrue(book.deleted?.any { it.id == card.track() } != true)
    }

    @Test fun aDeletedCategoryLeavesNoTraceInRecordsAndBudgets() {
        val base = start { book ->
            val child = book.categories.first { it.parentID != null }
            book.copy(budgets = listOf(Budget(name = "Одна", amount = 100_00, categoryIDs = listOf(child.id))))
        }
        val child = base.categories.first { it.parentID != null }
        // Удаление вручную убирает и бюджет без единственной категории.
        val a = Device(base).edit(10) { book -> book.copy(budgets = emptyList(), categories = book.categories.filter { it.id != child.id }) }
        val b = Device(base).edit(11) { book ->
            book.copy(records = book.records + expense(5_00, book).copy(categoryID = child.id), budgets = book.budgets.map { it.copy(amount = 200_00) })
        }
        val book = meet(base, a.book, b.book)
        assertEquals(child.parentID, book.records[0].categoryID)
        assertTrue(book.budgets.isEmpty(), "бюджет без единственной категории считал бы всё")
    }

    @Test fun categoriesNeverMakeACircle() {
        val base = start { it.copy(categories = it.categories + Category(name = "Х", icon = "star", color = 0) + Category(name = "Й", icon = "star", color = 0)) }
        val x = base.categories.first { it.name == "Х" }.id
        val y = base.categories.first { it.name == "Й" }.id
        val a = Device(base).edit(10) { book -> book.copy(categories = book.categories.map { if (it.id == x) it.copy(parentID = y) else it }) }
        val b = Device(base).edit(11) { book -> book.copy(categories = book.categories.map { if (it.id == y) it.copy(parentID = x) else it }) }
        val book = meet(base, a.book, b.book)
        assertEquals(1, listOf(x, y).mapNotNull { book.category(it)?.parentID }.size)
    }

    @Test fun depositsFromTwoDevicesAddUp() {
        val base = start {
            it.copy(goals = listOf(Goal(name = "Отпуск", target = 1000_00, saved = 100_00, deposits = listOf(GoalEntry(date = time(0), amount = 100_00)))))
        }
        val a = Device(base).edit(10) { book -> book.goal { it.copy(saved = it.saved + 50_00).recordDeposit(time(10)) } }
        val b = Device(base).edit(11) { book -> book.goal { it.copy(saved = it.saved + 70_00, name = "Море").recordDeposit(time(11)) } }
        val goal = meet(base, a.book, b.book).goals[0]
        assertEquals(220_00L, goal.saved)
        assertEquals("Море", goal.name)
        assertEquals(3, goal.deposits?.size)
    }

    @Test fun aGoalEmptiedOnBothDevicesIsEmptyAndStaysCorrect() {
        val base = start {
            it.copy(goals = listOf(Goal(name = "Отпуск", target = 100_00, saved = 100_00, deposits = listOf(GoalEntry(date = time(0), amount = 100_00)))))
        }
        fun empty(minute: Int) = Device(base).edit(minute) { book -> book.goal { it.copy(saved = 0).recordDeposit(time(minute)).copy(state = GoalState.Reached) } }
        var goal = meet(base, empty(10).book, empty(11).book).goals[0]
        assertEquals(0L, goal.saved)
        assertEquals(GoalState.Reached, goal.state)
        goal = goal.copy(saved = 30_00).recordDeposit()
        assertEquals(30_00L, goal.deposits?.last()?.amount)
    }

    @Test fun oneGoalRecordDeletedOnBothDevicesIsTakenOutOnce() {
        val goal = Goal(
            name = "Отпуск", target = 1000_00, saved = 150_00,
            deposits = listOf(GoalEntry(date = time(0), amount = 100_00), GoalEntry(date = time(0), amount = 50_00)),
        )
        val base = start { it.copy(goals = listOf(goal), records = listOf(expense(50_00, it).copy(goalID = goal.id))) }
        // Как при удалении записи на iPhone: вклад получает идентификатор из неё.
        val gone = GoalEntry(id = derivedId(base.records[0].id, "goal.gone"), date = time(12), amount = -50_00)
        fun delete(minute: Int) = Device(base).edit(minute) { book ->
            book.copy(records = emptyList()).goal { it.copy(saved = 100_00, deposits = it.deposits!! + gone) }
        }
        assertEquals(100_00L, meet(base, delete(10).book, delete(11).book).goals[0].saved)
    }

    @Test fun anAutomaticPaymentDoesNotUndoAnEdit() {
        val base = start {
            it.copy(planned = listOf(PlannedPayment(name = "Аренда", amount = 100_00, accountID = it.accounts[0].id, startDate = time(5), autoConfirm = true)))
        }
        val a = Device(base).edit(4) { book -> book.planned0 { it.copy(amount = 120_00) } }
        val b = Device(base).edit(10) { it.runAutoConfirm(time(10)).first }
        val book = meet(base, a.book, b.book)
        assertEquals(120_00L, book.planned[0].amount)
        assertEquals(1, book.planned[0].handled)
        assertEquals(1, book.records.size)
    }

    @Test fun onePaymentRecordedOnBothDevicesIsOneRecord() {
        val base = start { it.copy(planned = listOf(PlannedPayment(name = "Аренда", amount = 100_00, accountID = it.accounts[0].id, startDate = time(5)))) }
        val id = base.planned[0].id
        val a = Device(base).edit(10) { it.confirm(id, time(10)) }
        val b = Device(base).edit(11) { it.confirm(id, time(11)) }
        val book = meet(base, a.book, b.book)
        assertEquals(1, book.records.size)
        assertEquals(1, book.planned[0].handled)
    }

    @Test fun newDatesKeepWhatTheOtherDeviceRecorded() {
        val day = time(0).atZone(testZone).toLocalDate().atStartOfDay(testZone).toInstant()
        val base = start {
            it.copy(planned = listOf(PlannedPayment(name = "Вода", amount = 1_00, accountID = it.accounts[0].id, startDate = day, repeatUnit = RepeatUnit.Day)))
        }
        val a = Device(base).edit(10) { book -> book.planned0 { it.copy(repeatEvery = 2) } }
        val b = Device(base).edit(11) { book -> (0 until 4).fold(book) { next, _ -> next.confirm(next.planned[0].id, time(11)) } }
        val book = meet(base, a.book, b.book)
        assertEquals(2, book.planned[0].repeatEvery)
        // Дни 0–3 записаны, следующий — день 4: это повтор номер 2 у «каждого второго дня».
        assertEquals(2, book.planned[0].handled)
    }

    @Test fun extraLoanPaymentsFromTwoDevicesAreKept() {
        val base = start {
            it.copy(
                loans = listOf(
                    Loan(name = "Кредит", principal = 1200_00, annualRate = BigDecimal.ZERO, termMonths = 12, start = time(0), firstPayment = time(0), accountID = it.accounts[0].id),
                ),
            )
        }
        fun extra(minute: Int, amount: Minor) = LoanExtraPayment(date = time(minute), amount = amount, afterPayments = 0)
        val a = Device(base).edit(10) { book -> book.loan { it.copy(extras = it.extras + extra(10, 100_00)) } }
        val b = Device(base).edit(11) { book -> book.loan { it.copy(extras = it.extras + extra(11, 50_00), handled = 1) } }
        val loan = meet(base, a.book, b.book).loans!![0]
        assertEquals(listOf(50_00L, 100_00L), loan.extras.map { it.amount }.sorted())
        assertEquals(1, loan.handled)
    }

    @Test fun repaymentsMadeApartCloseTheDebt() {
        val base = start {
            it.copy(debts = listOf(Debt(direction = DebtDirection.Lent, person = "Али", accountID = it.accounts[0].id, amount = 100_00, date = time(0))))
        }
        fun pay(minute: Int) = Device(base).edit(minute) {
            it.copy(records = it.records + Record(type = RecordType.Income, amount = 50_00, accountID = it.accounts[0].id, date = time(10), debtID = it.debts[0].id))
        }
        assertEquals(DebtState.Closed, meet(base, pay(10).book, pay(11).book).debts[0].state)
    }

    @Test fun aShoppingListFilledAndTickedApart() {
        val milk = ShoppingItem(name = "Молоко")
        val bread = ShoppingItem(name = "Хлеб")
        val base = start { it.copy(shopping = listOf(ShoppingList(name = "Дом", items = listOf(milk, bread), bought = mapOf("молоко" to 2)))) }
        val list = base.shopping!![0].id
        val a = Device(base).edit(10) { book -> book.updatingShopping(list) { it.toggled(milk.id).recorded().adding("Сыр") } }
        val b = Device(base).edit(11) { book -> book.updatingShopping(list) { it.toggled(milk.id).adding("сыр").adding("Чай") } }
        val merged = meet(base, a.book, b.book).shopping!![0]
        assertEquals(listOf("сыр", "хлеб", "чай"), merged.items.map { it.name.lowercase() }.sorted())
        assertEquals(3, merged.bought["молоко"])
    }

    @Test fun aNewBaseCurrencyOnOneDeviceKeepsTheOthersEdits() {
        val base = start {
            it.copy(
                goals = listOf(Goal(name = "Отпуск", target = 1000_00)),
                budgets = listOf(Budget(name = "Еда", amount = 500_00), Budget(name = "Дом", amount = 300_00)),
                records = listOf(expense(100_00, it)),
            )
        }
        val a = Device(base).edit(10) { it.changeBaseCurrency("USD")!! }
        val b = Device(base).edit(9) { book ->
            book.copy(budgets = book.budgets.mapIndexed { i, v -> if (i == 0) v.copy(amount = 700_00) else v }, records = book.records + expense(20_00, base))
        }
        val book = meet(base, a.book, b.book)
        assertEquals("USD", book.baseCurrency)
        assertEquals(listOf(70_00L, 30_00L), book.budgets.map { it.amount })
        assertEquals(100_00L, book.goals[0].target)
        assertEquals(listOf(2_00L, 10_00L), book.records.map { book.inBase(it) }.sorted())
        assertEquals(0, book.rate("TJS").compareTo(BigDecimal("0.1")))
    }

    @Test fun aFreshPhoneTakesTheCloudAsItIs() {
        val cloud = start { it.copy(records = listOf(expense(5_00, it))) }
        val phone = Device(Book()).edit(50) { DefaultData.book("USD") }
        assertEquals(cloud, Book.merged(null, phone.book, cloud))
        assertEquals(cloud, Book.merged(null, Book(), cloud))
    }

    @Test fun twoUsedPhonesMeetingForTheFirstTime() {
        var a = start { book ->
            book.copy(records = listOf(expense(5_00, book)), categories = book.categories.mapIndexed { i, c -> if (i == 0) c.copy(name = "Еда") else c })
        }
        val b = Device(Book()).edit(50) { DefaultData.book("TJS") }
            .edit(51) { it.copy(records = listOf(Record(type = RecordType.Expense, amount = 3_00, accountID = it.accounts[0].id, date = time(51)))) }
        // Старое «Стереть всё» на одном не должно трогать то, что приносит другой.
        a = a.copy(deleted = listOf(everythingTombstone(time(500))))
        val book = meet(null, a, b.book)
        assertEquals(2, book.records.size)
        assertEquals(3, book.accounts.size)
        assertEquals(DefaultData.categories().size, book.categories.size)
        assertTrue(book.categories.any { it.name == "Еда" })
    }

    @Test fun aWipeReachesTheOtherDeviceButSparesLaterRecords() {
        val base = start { it.copy(records = listOf(expense(5_00, it))) }
        val wiped = Book(deleted = listOf(everythingTombstone(time(10))))
        assertEquals(wiped, Book.merged(base, base, wiped))
        assertEquals(wiped, Book.merged(base, wiped, base))

        val other = Device(base).edit(20) { it.copy(records = it.records + expense(7_00, base)) }
        val book = meet(base, wiped, other.book)
        assertEquals(listOf(7_00L), book.records.map { it.amount })
        assertTrue(book.isSetUp)
        assertNotNull(book.account(book.records[0].accountID))

        val earlier = Device(base).edit(5) { it.copy(records = it.records + expense(7_00, base)) }
        assertTrue(!meet(base, wiped, earlier.book).isSetUp)
    }

    @Test fun aLostFileDoesNotEmptyTheCloud() {
        val base = start { it.copy(records = listOf(expense(5_00, it))) }
        assertEquals(base, Book.merged(base, Book(), base))
        // Файл вернулся в прошлое без единой отметки об удалении.
        val old = base.copy(records = emptyList())
        val cloud = Device(base).edit(10) { it.copy(records = it.records + expense(6_00, base)) }
        assertEquals(2, Book.merged(base, old, cloud.book).records.size)
    }

    /** Три устройства правят наугад и обмениваются через одно облако. В конце книга у всех одна и ничего не пропало. */
    @Test fun randomEditsConverge() {
        for (seed in 0 until 12) {
            val random = Random(seed * 7919 + 1)
            var cloud = start { book ->
                book.copy(goals = listOf(Goal(name = "Цель", target = 1000_00)), records = (0 until 20).map { expense((it + 1) * 100L, book) })
            }
            val devices = Array(3) { Device(cloud) to cloud }
            val made = cloud.records.map { it.id }.toMutableSet()
            val gone = mutableSetOf<Id>()
            var put: Minor = 0
            fun exchange(who: Int, minute: Int) {
                val merged = Book.merged(devices[who].second, devices[who].first.book, cloud, time(minute))
                devices[who] = Device(merged) to merged
                cloud = merged
            }
            for (step in 2 until 200) {
                val who = random.nextInt(3)
                val device = devices[who].first
                when (random.nextInt(6)) {
                    0 -> {
                        val record = expense(random.nextLong(1, 900_00), device.book, step)
                        made += record.id
                        device.edit(step) { it.copy(records = it.records + record) }
                    }
                    1 -> device.edit(step) { book ->
                        if (book.records.isEmpty()) book else book.record(random.nextInt(book.records.size)) { it.copy(amount = it.amount + 1) }
                    }
                    2 -> device.edit(step) { book ->
                        if (book.records.isEmpty()) return@edit book
                        val record = book.records[random.nextInt(book.records.size)]
                        gone += record.id
                        book.copy(records = book.records - record)
                    }
                    3 -> {
                        put += 1_00
                        device.edit(step) { book -> book.goal { it.copy(saved = it.saved + 1_00).recordDeposit(time(step)) } }
                    }
                    else -> exchange(who, step)
                }
            }
            for (who in listOf(0, 1, 2, 0, 1, 2)) exchange(who, 300)
            assertTrue(devices.all { it.first.book == cloud }, "seed $seed")
            assertTrue(cloud.records.map { it.id }.toSet().containsAll(made - gone), "seed $seed")
            assertEquals(put, cloud.goals[0].saved, "seed $seed")
        }
    }

    @Test fun aBigBookMergesQuickly() {
        val base = start { book -> book.copy(records = (0 until 20_000).map { expense(it + 1L, book) }) }
        val a = Device(base).edit(10) { it.copy(records = it.records + expense(5_00, base)) }
        val b = Device(base).edit(11) { book -> book.record(5) { it.copy(amount = 1) } }
        val began = Instant.now()
        val book = Book.merged(base, a.book, b.book)
        assertEquals(20_001, book.records.size)
        assertTrue(Duration.between(began, Instant.now()).seconds < 3)
    }
}
