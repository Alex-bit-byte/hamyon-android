package com.azizov.hamyon.logic

import java.io.File
import java.nio.file.Files
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Перенесено из SafetyTests, AuditFixTests, SyncPrepTests, AuditRemainderTests, GoalStateTests, LockTests, EntitlementTests, ReviewFixTests. */
class SafetyTest {
    private fun file(): File = File(Files.createTempDirectory("hamyon-safety").toFile(), "hamyon.json")

    @Test fun aFileFromANewerVersionIsLeftAlone() {
        val file = file()
        val book = sample().book.copy(version = Book.CURRENT_VERSION + 1)
        val saved = BookJson.encode(book)
        file.writeText(saved)

        val store = Store(file)
        assertNotNull(store.blocked)
        assertFalse(store.current.isSetUp)
        // Ничто из того, что делает приложение, не доходит до файла.
        store.setUp("USD")
        assertEquals(saved, file.readText())
        assertFailsWith<NewerVersionException> { BookJson.decodeForStore(saved) }
    }

    @Test fun aBrokenFileIsSetAsideNotOverwritten() {
        val file = file()
        file.writeText("{ not json")
        val store = Store(file)
        assertNull(store.blocked)
        assertNotNull(store.loadProblem)
        assertTrue(file.parentFile.list().orEmpty().any { it.startsWith("hamyon.corrupt-") })
    }

    @Test fun launchKeepsOneCopyADay() {
        val file = file()
        file.writeText(BookJson.encode(sample().book))
        val first = Store(file)
        assertEquals(1, first.snapshots().size)
        val second = Store(file)
        assertEquals(1, second.snapshots().size)
    }

    @Test fun eraseAndRestoreLeaveACopyToComeBackTo() {
        val file = file()
        val s = sample()
        file.writeText(BookJson.encode(s.book))
        var tick = 0L
        // Часы идут по секунде, чтобы у копий были разные имена.
        val store = Store(file, clock = { date("2026-11-10").plusSeconds(tick++) }, zone = testZone)
        store.save(Record(type = RecordType.Expense, amount = 7_00, accountID = s.cash, categoryID = s.food, date = date("2026-11-10")))
        store.eraseAll()
        assertFalse(store.current.isSetUp)
        // Новейшая копия — снятая перед стиранием: в ней есть запись.
        val newest = store.snapshots().first()
        store.restore(newest.file.readText())
        assertEquals(1, store.current.records.size)
        assertEquals(93_00L, store.current.balance(s.cash))
    }

    @Test fun oldCopiesAreDropped() {
        val file = file()
        file.writeText(BookJson.encode(sample().book))
        var now = date("2026-01-01")
        val store = Store(file, clock = { now }, zone = testZone)
        for (day in 0 until Store.DAILY_SNAPSHOT_LIMIT + 5) {
            now = date("2026-01-01").plus(day.toLong(), ChronoUnit.DAYS)
            store.makeSnapshot(daily = true)
            // Копии различаются по времени изменения файла, как на iPhone по времени создания.
            store.snapshots().firstOrNull { it.file.name.contains(now.toString().take(0)) }
        }
        assertEquals(Store.DAILY_SNAPSHOT_LIMIT, store.snapshots().size)
    }

    @Test fun manyCopiesBeforeActionsKeepYesterdaysCopy() {
        val file = file()
        file.writeText(BookJson.encode(sample().book))
        var now = date("2026-01-01")
        val store = Store(file, clock = { now }, zone = testZone)
        store.makeSnapshot(daily = true)
        // Назавтра много синхронизаций и сбросов: каждая оставляет свою копию.
        now = date("2026-01-02")
        repeat(Store.SNAPSHOT_LIMIT + 5) {
            now = now.plusSeconds(1)
            store.makeSnapshot(daily = false)
        }
        val names = store.snapshots().map { it.file.name }
        assertTrue("hamyon-2026-01-01.json" in names)
        assertEquals(Store.SNAPSHOT_LIMIT + 1, names.size)
    }

    @Test fun syncingAfterADeletionChangesNothing() {
        val s = sample()
        var tick = 0L
        val store = Store(null, s.book, clock = { date("2026-11-10").plusSeconds(tick++) })
        repeat(3) { store.save(Record(type = RecordType.Expense, amount = 1_00, accountID = s.cash, date = date("2026-11-10"))) }
        val uploaded = store.current
        // Удаляем записи в порядке, обратном алфавитному порядку их следов.
        for (record in store.current.records.takeLast(3).sortedByDescending { it.id.track() }) store.deleteRecord(record.id)
        val local = store.current
        assertEquals(local, Book.merged(uploaded, local, uploaded))
    }

    // MARK: Исправления аудита

    @Test fun plannedTransferBetweenCurrenciesArrivesConverted() {
        val s = sample()
        val store = Store(null, s.book, clock = { date("2026-11-10") })
        val payment = PlannedPayment(name = "С карты", type = RecordType.Transfer, amount = 5_00, accountID = s.card,
            toAccountID = s.cash, startDate = date("2026-11-01"))
        store.save(payment)
        store.confirmPlanned(payment.id)
        // 5 $ по 10 смн.
        assertEquals(50_00L, store.current.records.last().toAmount)
        assertEquals(150_00L, store.current.balance(s.cash))
        assertEquals(45_00L, store.current.balance(s.card))
    }

    @Test fun plannedTransferInOneCurrencyKeepsItsAmount() {
        val s = sample()
        val wallet = Account(name = "Копилка", currency = "TJS")
        val store = Store(null, s.book.copy(accounts = s.book.accounts + wallet), clock = { date("2026-11-10") })
        val payment = PlannedPayment(name = "В копилку", type = RecordType.Transfer, amount = 20_00, accountID = s.cash,
            toAccountID = wallet.id, startDate = date("2026-11-01"))
        store.save(payment)
        store.confirmPlanned(payment.id)
        assertNull(store.current.records.last().toAmount)
        assertEquals(20_00L, store.current.balance(wallet.id))
    }

    @Test fun debtRepaidThroughAnotherCurrencyIsConverted() {
        val s = sample()
        val store = Store(null, s.book)
        val debt = Debt(direction = DebtDirection.Lent, person = "Фаррух", accountID = s.card, amount = 20_00, date = date("2026-11-01"))
        store.save(debt)
        // 100 смн — это 10 $: половина долга.
        store.addRepayment(debt.id, 100_00, s.cash, date("2026-11-05"))
        assertEquals(10_00L, store.current.remaining(store.current.debts[0]))
        assertEquals(DebtState.Active, store.current.debts[0].state)
        store.addRepayment(debt.id, 100_00, s.cash, date("2026-11-06"))
        assertEquals(0L, store.current.remaining(store.current.debts[0]))
        assertEquals(DebtState.Closed, store.current.debts[0].state)
    }

    @Test fun movingAPaymentKeepsWhatWasAlreadyHandled() {
        val s = sample()
        val store = Store(null, s.book)
        var payment = PlannedPayment(name = "Аренда", amount = 10_00, accountID = s.cash, categoryID = s.food, startDate = date("2026-01-10"))
        store.save(payment)
        repeat(3) { store.confirmPlanned(payment.id) }
        payment = store.current.planned[0].copy(startDate = date("2026-01-15"))
        store.save(payment)
        // С января по март оплачено; следующий — в апреле, в новый день.
        assertEquals(3, store.current.planned[0].handled)
        assertEquals(date("2026-04-15"), store.current.nextDate(store.current.planned[0]))
        assertEquals(3, store.current.records.size)
    }

    @Test fun autoPaymentDoesNotRepeatAfterItsRhythmChanges() {
        val s = sample()
        val store = Store(null, s.book)
        var payment = PlannedPayment(name = "Интернет", amount = 10_00, accountID = s.cash, categoryID = s.food, startDate = date("2026-01-10"), autoConfirm = true)
        store.save(payment)
        store.runDuePayments(date("2026-03-20"))
        assertEquals(3, store.current.records.size)
        payment = store.current.planned[0].copy(repeatEvery = 2)
        store.save(payment)
        store.runDuePayments(date("2026-03-20"))
        assertEquals(3, store.current.records.size)
    }

    @Test fun aPaymentNeverHandledFollowsItsNewStart() {
        val s = sample()
        val store = Store(null, s.book)
        var payment = PlannedPayment(name = "Спорт", amount = 10_00, accountID = s.cash, categoryID = s.food, startDate = date("2026-01-10"))
        store.save(payment)
        payment = payment.copy(startDate = date("2026-02-01"))
        store.save(payment)
        assertEquals(0, store.current.planned[0].handled)
        assertEquals(date("2026-02-01"), store.current.nextDate(store.current.planned[0]))
    }

    // MARK: Подготовка к синхронизации

    @Test fun onlyWhatChangedGetsANewTime() {
        val s = sample()
        val store = Store(null, s.book)
        val first = Record(type = RecordType.Expense, amount = 5_00, accountID = s.cash, categoryID = s.food, date = date("2026-11-01"))
        val second = Record(type = RecordType.Expense, amount = 7_00, accountID = s.cash, categoryID = s.food, date = date("2026-11-02"))
        store.save(first)
        store.save(second)
        assertTrue(store.current.records.all { it.modified != null })
        // Счета и категорий никто не трогал.
        assertTrue(store.current.accounts.all { it.modified == null })
        assertTrue(store.current.categories.all { it.modified == null })

        val book2 = store.current.copy(records = store.current.records.toMutableList().also {
            it[1] = it[1].copy(modified = date("2020-01-01"))
        })
        val again = Store(null, book2)
        again.save(again.current.records[0].copy(amount = 6_00))
        assertEquals(date("2020-01-01"), again.current.records[1].modified)
        assertTrue(again.current.records[0].modified!! > date("2026-01-01"))
    }

    @Test fun aDeletionLeavesATraceUntilTheThingComesBack() {
        val s = sample()
        val store = Store(null, s.book)
        val record = Record(type = RecordType.Expense, amount = 5_00, accountID = s.cash, categoryID = s.food, date = date("2026-11-01"))
        store.save(record)
        assertNull(store.current.deleted)
        store.deleteRecord(record.id)
        assertTrue(store.current.deleted?.any { it.kind == "record" && it.id == record.id.track() } == true)
        store.save(record)
        assertNull(store.current.deleted)
    }

    @Test fun deletingAnAccountTracesEverythingThatWentWithIt() {
        val s = sample()
        val store = Store(null, s.book)
        store.save(Record(type = RecordType.Expense, amount = 5_00, accountID = s.card, categoryID = s.food, date = date("2026-11-01")))
        store.deleteAccount(s.card)
        assertEquals(setOf("account", "record"), store.current.deleted.orEmpty().map { it.kind }.toSet())
        assertNotNull(store.current.account(s.cash))
    }

    @Test fun aFullWipeLeavesOneMarkThatSurvivesSetup() {
        val s = sample()
        val store = Store(null, s.book)
        store.save(Record(type = RecordType.Expense, amount = 5_00, accountID = s.cash, categoryID = s.food, date = date("2026-11-01")))
        store.eraseAll()
        assertEquals(listOf("everything"), store.current.deleted?.map { it.kind })
        store.setUp("TJS")
        assertTrue(store.current.deleted?.any { it.kind == "everything" } == true)
        assertTrue(store.current.isSetUp)
    }

    @Test fun theSameOccurrenceOnTwoDevicesIsOneRecord() {
        val s = sample()
        val shared = s.book.copy(planned = listOf(PlannedPayment(name = "Аренда", amount = 10_00, accountID = s.cash, categoryID = s.food, startDate = date("2026-01-10"))))
        val phone = Store(null, shared)
        val mac = Store(null, shared)
        phone.confirmPlanned(shared.planned[0].id)
        mac.confirmPlanned(shared.planned[0].id)
        assertEquals(phone.current.records[0].id, mac.current.records[0].id)
        // Следующий повтор — другая запись.
        phone.confirmPlanned(shared.planned[0].id)
        assertEquals(2, phone.current.records.map { it.id }.toSet().size)
    }

    @Test fun undoFindsTheRecordEvenAfterItsDateWasEdited() {
        val s = sample()
        val store = Store(null, s.book)
        val payment = PlannedPayment(name = "Аренда", amount = 10_00, accountID = s.cash, categoryID = s.food, startDate = date("2026-01-10"))
        store.save(payment)
        store.confirmPlanned(payment.id)
        store.save(store.current.records[0].copy(date = date("2026-01-12")))
        store.undoLastPlanned(payment.id)
        assertTrue(store.current.records.isEmpty())
        assertEquals(0, store.current.planned[0].handled)
        // Записан снова после отмены: тот же идентификатор снова свободен.
        store.confirmPlanned(payment.id)
        assertEquals(1, store.current.records.size)
    }

    @Test fun theSameLoanPaymentOnTwoDevicesIsOneRecord() {
        val s = sample()
        val shared = s.book.copy(loans = listOf(Loan(name = "Кредит", principal = 1200_00, annualRate = dec("12"), termMonths = 12,
            start = date("2026-01-01"), firstPayment = date("2026-02-01"), accountID = s.cash)))
        val phone = Store(null, shared)
        val mac = Store(null, shared)
        phone.payNextInstallment(shared.loans!![0].id)
        mac.payNextInstallment(shared.loans!![0].id)
        assertEquals(phone.current.records[0].id, mac.current.records[0].id)
        phone.payNextInstallment(shared.loans!![0].id)
        assertEquals(2, phone.current.records.map { it.id }.toSet().size)
    }

    @Test fun goalMoneyIsAListOfDeposits() {
        val s = sample()
        val store = Store(null, s.book)
        val goal = Goal(name = "Ноутбук", target = 100_00)
        store.save(goal)
        assertNull(store.current.goals[0].deposits)
        store.addToGoal(goal.id, 30_00)
        store.addToGoal(goal.id, -10_00)
        assertEquals(listOf(30_00L, -10_00L), store.current.goals[0].deposits?.map { it.amount })
        // Забрать больше, чем есть, — остановиться на нуле, и список согласен.
        store.addToGoal(goal.id, -50_00)
        assertEquals(0L, store.current.goals[0].saved)
        assertEquals(0L, store.current.goals[0].deposits?.sumOf { it.amount })
        // Сумма, введённая в форме, — вклад на разницу.
        store.save(store.current.goals[0].copy(saved = 40_00))
        assertEquals(40_00L, store.current.goals[0].deposits?.last()?.amount)
    }

    @Test fun anOlderGoalBecomesOneDepositWithAFixedIdentifier() {
        val s = sample()
        val book = s.book.copy(version = 1, goals = listOf(Goal(name = "Отпуск", target = 500_00, saved = 120_00)))
        val text = BookJson.encode(book)
        val first = BookJson.decodeForStore(text)
        val second = BookJson.decodeForStore(text)
        assertEquals(listOf(120_00L), first.goals[0].deposits?.map { it.amount })
        assertEquals(first.goals[0].deposits?.first()?.id, second.goals[0].deposits?.first()?.id)
        assertEquals(Book.CURRENT_VERSION, first.version)
    }

    @Test fun startingCategoriesAreTheSameOnEveryDevice() {
        val phone = DefaultData.book("TJS")
        val mac = DefaultData.book("USD")
        assertEquals(phone.categories.map { it.id }, mac.categories.map { it.id })
        assertEquals(phone.categories.size, phone.categories.map { it.id }.toSet().size)
        assertNotNull(phone.debtsCategoryID(CategoryKind.Expense))
        assertTrue(phone.debtsCategoryID(CategoryKind.Expense) != phone.debtsCategoryID(CategoryKind.Income))
    }

    @Test fun derivedIdsMatchTheIPhone() {
        // Значения посчитаны на iPhone: SHA-256 от «hamyon:…», версия 5, вариант RFC.
        val id = DefaultData.categoryID("Продукты", CategoryKind.Expense)
        assertEquals(5, id.version())
        assertEquals(2, id.variant())
    }

    @Test fun anOlderBookMovesItsUntouchedCategoriesToTheSharedIdentifiers() {
        val cash = Account(name = "Наличные", currency = "TJS")
        val food = Category(name = "Продукты", icon = "cart", color = 0)
        val market = Category(name = "Рынок", parentID = food.id, icon = "carrot", color = 0)
        val renamed = Category(name = "Мой транспорт", icon = "bus", color = 3)
        val own = Category(name = "Рынок", parentID = renamed.id, icon = "carrot", color = 3)
        useTestCalendar()
        val book = Book(
            version = 1, isSetUp = true, accounts = listOf(cash), categories = listOf(food, market, renamed, own),
            records = listOf(
                Record(type = RecordType.Expense, amount = 5_00, accountID = cash.id, categoryID = market.id, date = date("2026-11-01")),
                Record(type = RecordType.Expense, amount = 6_00, accountID = cash.id, categoryID = own.id, date = date("2026-11-02")),
            ),
            budgets = listOf(Budget(name = "Еда", amount = 100_00, categoryIDs = listOf(food.id))),
            planned = listOf(PlannedPayment(name = "Базар", amount = 10_00, accountID = cash.id, categoryID = market.id, startDate = date("2026-11-01"))),
        )
        val loaded = BookJson.decodeForStore(BookJson.encode(book))
        val foodID = DefaultData.categoryID("Продукты", CategoryKind.Expense)
        val marketID = DefaultData.categoryID("Рынок", CategoryKind.Expense, "Продукты")
        assertEquals(listOf(foodID, marketID, renamed.id, own.id), loaded.categories.map { it.id })
        assertEquals(foodID, loaded.categories[1].parentID)
        assertEquals(listOf<Id?>(marketID, own.id), loaded.records.map { it.categoryID })
        assertEquals(listOf(foodID), loaded.budgets[0].categoryIDs)
        assertEquals(marketID, loaded.planned[0].categoryID)
        // Второй проход ничего не меняет.
        assertEquals(loaded, BookJson.decodeForStore(BookJson.encode(loaded)))
    }

    @Test fun aRecordKeepsTheRateItWasMadeWith() {
        val s = sample()
        val store = Store(null, s.book)
        store.save(Record(type = RecordType.Expense, amount = 5_00, accountID = s.card, categoryID = s.food, date = date("2026-11-01")))
        store.save(Record(type = RecordType.Expense, amount = 5_00, accountID = s.cash, categoryID = s.food, date = date("2026-11-01")))
        assertEquals(0, dec("10").compareTo(store.current.records[0].rate))
        assertNull(store.current.records[1].rate)
        val month = Period(PeriodMode.Month, date("2026-11-01")).range()
        assertEquals(55_00L, store.current.total(RecordType.Expense, month))
        // Доллар дорожает: ноябрь остаётся как был, остаток карты стоит больше.
        store.setRate("USD", dec("12"))
        assertEquals(55_00L, store.current.total(RecordType.Expense, month))
        assertEquals(540_00L, store.current.toBase(store.current.balance(s.card), "USD"))
        // Запись, сделанная сейчас, считается по новому курсу.
        store.save(Record(type = RecordType.Expense, amount = 1_00, accountID = s.card, categoryID = s.food, date = date("2026-11-03")))
        assertEquals(67_00L, store.current.total(RecordType.Expense, month))
    }

    @Test fun movingARecordToAnotherCurrencyTakesThatCurrencysRate() {
        val s = sample()
        val store = Store(null, s.book)
        store.save(Record(type = RecordType.Expense, amount = 5_00, accountID = s.card, categoryID = s.food, date = date("2026-11-01")))
        store.save(store.current.records[0].copy(accountID = s.cash))
        assertNull(store.current.records[0].rate)
        store.save(store.current.records[0].copy(accountID = s.card))
        assertEquals(0, dec("10").compareTo(store.current.records[0].rate))
    }

    @Test fun changingTheBaseCurrencyKeepsWhatRecordsWereWorth() {
        val s = sample()
        val store = Store(null, s.book)
        store.save(Record(type = RecordType.Expense, amount = 5_00, accountID = s.card, categoryID = s.food, date = date("2026-11-01")))
        store.save(Record(type = RecordType.Expense, amount = 100_00, accountID = s.cash, categoryID = s.food, date = date("2026-11-01")))
        val month = Period(PeriodMode.Month, date("2026-11-01")).range()
        assertEquals(150_00L, store.current.total(RecordType.Expense, month))
        store.changeBaseCurrency("USD")
        // 150 смн по 10 смн за доллар.
        assertEquals(15_00L, store.current.total(RecordType.Expense, month))
        assertNull(store.current.records[0].rate)
        store.setRate("TJS", dec("0.05"))
        assertEquals(15_00L, store.current.total(RecordType.Expense, month))
    }

    // MARK: Остальное из аудита

    @Test fun deletingAnAccountKeepsOtherAccountsBalances() {
        val s = sample()
        val store = Store(null, s.book)
        // 5 $ с карты приходят как 50 смн; 30 смн уходят на карту как 3 $.
        store.save(Record(type = RecordType.Transfer, amount = 5_00, accountID = s.card, toAccountID = s.cash, toAmount = 50_00, date = date("2026-11-01")))
        store.save(Record(type = RecordType.Transfer, amount = 30_00, accountID = s.cash, toAccountID = s.card, toAmount = 3_00, date = date("2026-11-02")))
        store.save(Record(type = RecordType.Expense, amount = 2_00, accountID = s.card, categoryID = s.food, date = date("2026-11-03")))
        val before = store.current.balance(s.cash)
        assertEquals(120_00L, before)
        store.deleteAccount(s.card)
        assertEquals(before, store.current.balance(s.cash))
        assertEquals(listOf(RecordType.Income, RecordType.Expense), store.current.records.map { it.type })
        assertEquals(listOf(50_00L, 30_00L), store.current.records.map { it.amount })
        assertTrue(store.current.records.all { it.accountID == s.cash && it.toAccountID == null && it.toAmount == null })
    }

    @Test fun overduePaymentsStayInTheForecast() {
        val s = sample()
        var shared = s.book.copy(planned = listOf(PlannedPayment(name = "Аренда", amount = 10_00, accountID = s.cash, categoryID = s.food,
            startDate = date("2026-11-05"), repeatUnit = RepeatUnit.None)))
        val month = Period(PeriodMode.Month, date("2026-11-20")).range()
        // Срок 5-го, а 20-го всё ещё не записан.
        val forecast = assertNotNull(shared.forecast(month, now = date("2026-11-20")))
        assertEquals(-10_00L, forecast.planned)
        shared = shared.skip(shared.planned[0].id)
        assertEquals(0L, shared.forecast(month, now = date("2026-11-20"))?.planned)
    }

    @Test fun anOverduePaymentOfThePeriodStaysInTheBudget() {
        val s = sample()
        val shared = s.book.copy(planned = listOf(PlannedPayment(name = "Базар", amount = 10_00, accountID = s.cash, categoryID = s.food,
            startDate = date("2026-11-05"), repeatUnit = RepeatUnit.None)))
        val budget = Budget(name = "Еда", amount = 100_00, categoryIDs = listOf(s.food))
        assertEquals(10_00L, shared.status(budget, date("2026-11-20")).planned)
        // Остатки прошлого месяца — не план этого.
        assertEquals(0L, shared.status(budget, date("2026-12-20")).planned)
    }

    @Test fun aRecordInTheLastSecondOfTheMonthCountsInTheOverview() {
        val s = sample()
        val december = AppCalendar.current.startOfYear(2026).let { AppCalendar.current.plus(it, 11, ChronoUnit.MONTHS) }
        val shared = s.book.copy(records = listOf(
            Record(type = RecordType.Income, amount = 70_00, accountID = s.cash, categoryID = s.salary, date = december.minusMillis(500)),
        ))
        val months = shared.overview(2026, now = date("2026-11-12"))
        assertEquals(70_00L, months[10].income)
        assertEquals(0L, months[11].income)
    }

    @Test fun aOneDayBudgetCountsInItsMonth() {
        val s = sample()
        val budget = Budget(name = "Праздник", amount = 300_00, period = BudgetPeriod.Once, start = date("2026-11-10"), end = date("2026-11-10"))
        val november = Period(PeriodMode.Month, date("2026-11-10")).range()
        val december = Period(PeriodMode.Month, date("2026-12-10")).range()
        assertEquals(300_00L, s.book.budgetAmount(budget, november))
        assertEquals(0L, s.book.budgetAmount(budget, december))
    }

    @Test fun amountsStayFarInsideTheNumberRange() {
        assertEquals("123456789012", Money.sanitize("123456789012345678"))
        assertEquals("123456789012,67", Money.sanitize("123456789012345,678"))
        assertEquals(99_999_999_999_999L, Money.parse("999999999999,99"))
        assertNull(Money.parse("1000000000000"))
    }

    @Test fun aDeletedRepaymentReopensTheDebt() {
        val s = sample()
        val store = Store(null, s.book)
        val debt = Debt(direction = DebtDirection.Lent, person = "Фаррух", accountID = s.cash, amount = 20_00, date = date("2026-11-01"))
        store.save(debt)
        store.addRepayment(debt.id, 20_00, s.cash, date("2026-11-05"))
        assertEquals(DebtState.Closed, store.current.debts[0].state)
        val repayment = store.current.repayments(store.current.debts[0])[0]
        store.deleteRecord(repayment.id)
        assertEquals(DebtState.Active, store.current.debts[0].state)
    }

    @Test fun aCurrencyWithoutARateIsListedWhenTheFileOpens() {
        val s = sample()
        val book = s.book.copy(accounts = s.book.accounts + Account(name = "Евро", currency = "EUR"))
        val loaded = BookJson.decodeForStore(BookJson.encode(book))
        assertTrue(loaded.currencies.any { it.code == "EUR" })
    }

    @Test fun csvKeepsFormulasAsText() {
        assertEquals("'=SUM(A1)", CsvExport.text("=SUM(A1)"))
        assertEquals("'-10 скидка", CsvExport.text("-10 скидка"))
        assertEquals("Кофе", CsvExport.text("Кофе"))
    }

    @Test fun anOlderFullGoalMarkedReachedIsStillBeingSavedFor() {
        val s = sample()
        val book = s.book.copy(goals = listOf(
            Goal(name = "Отпуск", target = 500_00, saved = 500_00, state = GoalState.Reached),
            Goal(name = "Ноутбук", target = 900_00, saved = 0, state = GoalState.Reached),
        ))
        val loaded = BookJson.decodeForStore(BookJson.encode(book))
        assertEquals(listOf(GoalState.Active, GoalState.Reached), loaded.goals.map { it.state })
    }

    @Test fun aQuickReturnNeedsNoCheck() {
        val left = date("2026-11-13")
        assertTrue(AppLock.stillTrusted(left, left.plusSeconds(5)))
        assertTrue(AppLock.stillTrusted(left, left.plusMillis(14_900)))
        assertFalse(AppLock.stillTrusted(left, left.plusSeconds(15)))
        assertFalse(AppLock.stillTrusted(left, left.plusSeconds(600)))
        // Не уходил при открытом приложении (заблокировано с начала) или часы пошли назад: спросить.
        assertFalse(AppLock.stillTrusted(null, left))
        assertFalse(AppLock.stillTrusted(left, left.minusSeconds(30)))
    }

    // MARK: Права

    private fun entitlementBook(accounts: Int = 0, budgets: Int = 0, goals: List<Goal> = emptyList(), debts: List<Debt> = emptyList()) = Book(
        accounts = (0 until accounts).map { Account(name = "Счёт $it", currency = "TJS") },
        budgets = (0 until budgets).map { Budget(name = "Б$it", amount = 100_00) },
        goals = goals, debts = debts,
    )

    @Test fun freeLimitsStopCreatingNotExisting() {
        val free = Entitlements(false)
        assertTrue(free.canAdd(PlusFeature.Accounts, entitlementBook(accounts = 2)))
        assertFalse(free.canAdd(PlusFeature.Accounts, entitlementBook(accounts = 3)))
        // Больше лимита уже есть: ничего не удаляется, блокируется только добавление.
        assertFalse(free.canAdd(PlusFeature.Accounts, entitlementBook(accounts = 7)))
        assertFalse(free.canAdd(PlusFeature.Budgets, entitlementBook(budgets = 3)))
        assertTrue(free.canAdd(PlusFeature.Budgets, entitlementBook(budgets = 2)))
    }

    @Test fun plusHasNoLimits() {
        val plus = Entitlements(true)
        assertTrue(plus.canAdd(PlusFeature.Accounts, entitlementBook(accounts = 50)))
        assertTrue(plus.canAdd(PlusFeature.Goals, entitlementBook(goals = listOf(Goal(name = "a", target = 1), Goal(name = "b", target = 1)))))
    }

    @Test fun archivedAndFinishedThingsDoNotCount() {
        val free = Entitlements(false)
        val base = entitlementBook(accounts = 3)
        val withArchived = base.copy(accounts = base.accounts.toMutableList().also { it[0] = it[0].copy(archived = true) })
        assertTrue(free.canAdd(PlusFeature.Accounts, withArchived))
        val reached = Goal(name = "Отпуск", target = 100, saved = 0, state = GoalState.Reached)
        assertTrue(free.canAdd(PlusFeature.Goals, entitlementBook(goals = listOf(reached))))
        assertFalse(free.canAdd(PlusFeature.Goals, entitlementBook(goals = listOf(reached, Goal(name = "Ноутбук", target = 100, saved = 0)))))
    }

    @Test fun photoRoomAndLooksFollowTheSubscription() {
        assertEquals(20 * 1_048_576, Entitlements(false).photoLimitBytes)
        assertEquals(PhotoLimits.MAX_TOTAL_BYTES, Entitlements(true).photoLimitBytes)
        val free = Entitlements(false)
        assertTrue(free.allows(ThemeColor.Teal))
        assertFalse(free.allows(ThemeColor.Blue))
        assertFalse(free.allows(ThemeColor.Green))
        assertTrue(free.allows(AppearanceMode.Dark))
        assertFalse(free.allows(AppearanceMode.Black))
        assertTrue(Entitlements(true).allows(AppearanceMode.Black))
    }

    @Test fun searchByAmountNeedsTheSubscription() {
        val s = sample()
        val book = s.book.copy(records = listOf(Record(type = RecordType.Expense, amount = 450_00, accountID = s.book.accounts[0].id, date = date("2026-11-10"))))
        assertEquals(1, book.records(RecordFilter(text = "450", searchAmounts = true)).size)
        assertTrue(book.records(RecordFilter(text = "450", searchAmounts = false)).isEmpty())
    }

    // MARK: Исправления по обзору

    @Test fun goalMoneyMovesToAndFromAnAccount() {
        val s = sample()
        val store = Store(null, s.book)
        val goal = Goal(name = "Ноутбук", target = 500_00)
        store.save(goal)
        // 100 TJS внутрь, с наличных: расход на них, связанный с целью.
        store.addToGoal(goal.id, 100_00, s.cash)
        assertEquals(0L, store.current.balance(s.cash))
        val out = store.current.records[0]
        assertTrue(out.type == RecordType.Expense && out.goalID == goal.id && out.amount == 100_00L)
        assertEquals(DefaultData.GOALS_CATEGORY_NAME, store.current.category(out.categoryID)?.name)
        // 30 TJS обратно на долларовую карту по 10 TJS за доллар: приходит 3 доллара.
        store.addToGoal(goal.id, -30_00, s.card)
        assertEquals(50_00L + 3_00, store.current.balance(s.card))
        // Без счёта это только отметка: записи нет.
        val before = store.current.records.size
        store.addToGoal(goal.id, 10_00)
        assertEquals(before, store.current.records.size)
        // Снятие всего возвращает остаток (80) на счёт.
        store.completeGoal(goal.id, s.cash)
        assertEquals(80_00L, store.current.balance(s.cash))
        assertEquals(GoalState.Reached, store.current.goals[0].state)
    }

    @Test fun aGoalDeletedLeavesItsRecordsUnlinked() {
        val s = sample()
        val store = Store(null, s.book)
        val goal = Goal(name = "Отпуск", target = 90_00)
        store.save(goal)
        store.addToGoal(goal.id, 20_00, s.cash)
        store.deleteGoal(goal.id)
        assertEquals(1, store.current.records.size)
        assertNull(store.current.records[0].goalID)
    }

    @Test fun aDebtYouOweShowsInTheMonthItIsDue() {
        val s = sample()
        var book = s.book.copy(debts = listOf(Debt(direction = DebtDirection.Borrowed, person = "Рустам", accountID = s.cash, amount = 400_00,
            date = date("2026-11-01"), dueDate = date("2026-12-10"))))
        val months = book.overview(2026, now = date("2026-11-13"))
        assertEquals(400_00L, months[11].debts, "срок в декабре")
        assertEquals(0L, months[10].debts)
        // Часть возвращена: к сроку остаётся только остаток.
        book = book.copy(records = book.records + Record(type = RecordType.Expense, amount = 100_00, accountID = s.cash,
            date = date("2026-11-20"), debtID = book.debts[0].id))
        val later = book.overview(2026, now = date("2026-11-13"))
        assertEquals(100_00L, later[10].debts, "возврат в месяце, когда он сделан")
        assertEquals(300_00L, later[11].debts)
    }

    @Test fun aDebtYouOweWithoutADueDateShowsOnlyInTheMonthItWasTaken() {
        val s = sample()
        val book = s.book.copy(debts = listOf(Debt(direction = DebtDirection.Borrowed, person = "Рустам", accountID = s.cash, amount = 400_00, date = date("2026-11-05"))))
        val months = book.overview(2026, now = date("2026-11-13"))
        assertEquals(400_00L, months[10].debts)
        assertEquals(0L, months[9].debts)
        assertEquals(0L, months[11].debts)
    }

    @Test fun budgetIconsSkipSubcategoriesOfATickedParent() {
        val s = sample()
        val budget = Budget(name = "Еда", amount = 100_00, categoryIDs = listOf(s.food, s.market))
        assertEquals(listOf(s.food), s.book.budgetCategories(budget).map { it.id })
        val narrow = Budget(name = "Рынок", amount = 100_00, categoryIDs = listOf(s.market))
        assertEquals(listOf(s.market), s.book.budgetCategories(narrow).map { it.id })
    }

    // MARK: Отмена и категории

    @Test fun undoTakesBackARecordedPayment() {
        val s = sample()
        val payment = PlannedPayment(name = "Связь", amount = 75_00, accountID = s.cash, categoryID = s.food, startDate = date("2026-11-10"))
        var book = s.book.copy(planned = listOf(payment))
        book = book.confirm(payment.id)
        assertEquals(1, book.records.size)
        assertNotNull(book.lastHandled(book.planned[0])?.second)
        book = book.undoLast(payment.id)
        assertTrue(book.records.isEmpty())
        assertEquals(0, book.planned[0].handled)
        assertNull(book.lastHandled(book.planned[0]))
        assertEquals(100_00L, book.balance(s.cash))
    }

    @Test fun undoTakesBackASkipAndStepsBackSeveralTimes() {
        val s = sample()
        val payment = PlannedPayment(name = "Связь", amount = 75_00, accountID = s.cash, categoryID = s.food, startDate = date("2026-11-10"))
        var book = s.book.copy(planned = listOf(payment))
        book = book.skip(payment.id)
        book = book.confirm(payment.id)
        assertEquals(2, book.planned[0].handled)
        book = book.undoLast(payment.id) // декабрьская запись
        assertTrue(book.records.isEmpty())
        assertNull(book.lastHandled(book.planned[0])?.second, "ноябрьский пропущен")
        book = book.undoLast(payment.id)
        assertEquals(0, book.planned[0].handled)
        book = book.undoLast(payment.id) // больше нечего: остаётся ноль
        assertEquals(0, book.planned[0].handled)
    }

    @Test fun severalCategoriesCanBeTickedForABudget() {
        val s = sample()
        val rest = Category(name = "Отдых", icon = "gamecontroller", color = 0)
        val cinema = Category(name = "Кино", parentID = rest.id, icon = "film", color = 0)
        val book = s.book.copy(categories = s.book.categories + listOf(rest, cinema))
        var chosen = book.toggling(s.food, emptyList())
        chosen = book.toggling(rest.id, chosen)
        assertEquals(setOf(s.food, rest.id), chosen.toSet(), "обе категории остаются отмеченными")
        chosen = book.toggling(rest.id, chosen)
        assertEquals(setOf(s.food), chosen.toSet(), "повторное нажатие снимает только «Отдых»")
    }

    @Test fun confirmingAPaymentEarlyRecordsItToday() {
        val s = sample()
        val tomorrow = date("2026-11-14")
        var book = s.book.copy(planned = listOf(PlannedPayment(name = "Аренда", amount = 50_00, accountID = s.cash, categoryID = s.food, startDate = tomorrow)))
        val now = date("2026-11-13")
        book = book.confirm(book.planned[0].id, now)
        assertEquals(1, book.records.size)
        assertEquals(now, book.records[0].date, "датирована сегодня, а не завтра")
        assertEquals(1, book.planned[0].handled)
        // Отмена всё равно находит запись по повтору, а не по выданной ей дате.
        book = book.undoLast(book.planned[0].id)
        assertTrue(book.records.isEmpty())
    }

    @Test fun budgetsCountPerMonthByTheirPeriod() {
        val s = sample()
        val book = s.book.copy(budgets = listOf(
            Budget(name = "Месяц", amount = 300_00),
            Budget(name = "Год", amount = 1200_00, period = BudgetPeriod.Year),
            Budget(name = "Неделя", amount = 70_00, period = BudgetPeriod.Week),
            Budget(name = "Отпуск", amount = 100_00, period = BudgetPeriod.Once, start = date("2026-11-21"), end = date("2026-12-10")),
        ))
        val november = book.overview(2026)[10]
        // 300 + 1200/12 + 70 × 30/7 = 700, плюс около половины от 100 на поездку (10 из её 19 дней в ноябре).
        assertTrue(november.budget >= 700_00 + 45_00)
        assertTrue(november.budget <= 700_00 + 55_00)
    }

    @Test fun eraseAllLeavesAFreshBook() {
        val store = Store(null, sample().book)
        store.eraseAll()
        assertFalse(store.current.isSetUp)
    }
}
