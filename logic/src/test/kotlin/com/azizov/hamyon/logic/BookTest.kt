package com.azizov.hamyon.logic

import java.math.BigDecimal
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Перенесено из BalanceTests, FilterAndStatisticsTests, CurrencyAndForecastTests, BudgetTests, PlannedPaymentTests. */
class BookTest {
    @Test fun expensesIncomeAndTransfers() {
        val s = sample()
        val book = s.book.copy(records = listOf(
            Record(type = RecordType.Expense, amount = 30_00, accountID = s.cash, categoryID = s.food, date = date("2026-11-02")),
            Record(type = RecordType.Income, amount = 200_00, accountID = s.cash, categoryID = s.salary, date = date("2026-11-03")),
            Record(type = RecordType.Transfer, amount = 100_00, accountID = s.cash, toAccountID = s.card, toAmount = 10_00, date = date("2026-11-04")),
        ))
        assertEquals(100_00L - 30_00 + 200_00 - 100_00, book.balance(s.cash))
        assertEquals(50_00L + 10_00, book.balance(s.card))
        // 170 TJS + 60 USD × 10
        assertEquals(170_00L + 600_00, book.totalBalance())
        // До дня перевода.
        assertEquals(50_00L, book.balance(s.card, date("2026-11-04").startOfDay))
    }

    @Test fun runningBalanceAfterEachRecord() {
        val s = sample()
        val spend = Record(type = RecordType.Expense, amount = 30_00, accountID = s.cash, categoryID = s.food, date = date("2026-11-03"))
        val earn = Record(type = RecordType.Income, amount = 200_00, accountID = s.cash, categoryID = s.salary, date = date("2026-11-02"))
        val move = Record(type = RecordType.Transfer, amount = 50_00, accountID = s.cash, toAccountID = s.card, toAmount = 5_00, date = date("2026-11-04"))
        val book = s.book.copy(records = listOf(spend, earn, move))
        val balances = book.runningBalances(s.cash)
        assertEquals(300_00L, balances[earn.id])
        assertEquals(270_00L, balances[spend.id])
        assertEquals(220_00L, balances[move.id])
        assertEquals(55_00L, book.runningBalances(s.card)[move.id])
        assertEquals(book.balance(s.cash), balances[move.id])
    }

    @Test fun excludedAndArchivedAccountsLeaveTheTotal() {
        val s = sample()
        var book = s.book.copy(accounts = listOf(s.book.accounts[0], s.book.accounts[1].copy(excludedFromStats = true)))
        assertEquals(100_00L, book.totalBalance())
        book = s.book.copy(accounts = listOf(s.book.accounts[0].copy(archived = true), s.book.accounts[1]))
        assertEquals(500_00L, book.totalBalance())
    }

    @Test fun transfersAreNotIncomeOrExpense() {
        val s = sample()
        val book = s.book.copy(records = listOf(
            Record(type = RecordType.Transfer, amount = 10_00, accountID = s.cash, toAccountID = s.card, date = date("2026-11-04")),
        ))
        val month = Period(PeriodMode.Month, date("2026-11-10")).range()
        assertEquals(0L, book.total(RecordType.Expense, month))
        assertEquals(0L, book.total(RecordType.Income, month))
        assertEquals(0L, book.net(book.records))
    }

    @Test fun filterBySubcategoryTextAndLabel() {
        val s = sample()
        val label = RecordLabel(name = "Отпуск")
        val book = s.book.copy(labels = listOf(label), records = listOf(
            Record(type = RecordType.Expense, amount = 5_00, accountID = s.cash, categoryID = s.market, date = date("2026-11-02"), note = "Яблоки"),
            Record(type = RecordType.Expense, amount = 7_00, accountID = s.cash, categoryID = s.food, date = date("2026-11-03"), labelIDs = listOf(label.id)),
            Record(type = RecordType.Expense, amount = 9_00, accountID = s.cash, categoryID = null, date = date("2026-10-03")),
        ))
        assertEquals(2, book.records(RecordFilter(categoryIDs = setOf(s.food))).size)
        assertEquals(1, book.records(RecordFilter(text = "ябл")).size)
        assertEquals(1, book.records(RecordFilter(labelIDs = setOf(label.id))).size)
        assertEquals(1, book.records(RecordFilter(text = "7")).size, "поиск по сумме")
        assertEquals(1, book.records(RecordFilter(text = "9,00")).size)
        assertTrue(book.records(RecordFilter(text = "8")).isEmpty())
        val november = Period(PeriodMode.Month, date("2026-11-15")).range()
        assertEquals(2, book.records(RecordFilter(range = november)).size)
    }

    @Test fun structureGroupsSubcategoriesUnderTheirParent() {
        val s = sample()
        val book = s.book.copy(records = listOf(
            Record(type = RecordType.Expense, amount = 30_00, accountID = s.cash, categoryID = s.market, date = date("2026-11-02")),
            Record(type = RecordType.Expense, amount = 1_00, accountID = s.card, categoryID = s.food, date = date("2026-11-02")),
            Record(type = RecordType.Expense, amount = 60_00, accountID = s.cash, categoryID = null, date = date("2026-11-02")),
        ))
        val shares = book.structure(RecordType.Expense, Period(PeriodMode.Month, date("2026-11-02")).range())
        assertEquals(2, shares.size)
        // 60 без категории, 30 + 1 USD × 10 = 40 на группу «Продукты».
        assertTrue(shares[0].category == null && shares[0].amount == 60_00L)
        assertTrue(shares[1].category?.id == s.food && shares[1].amount == 40_00L)
        assertTrue(abs(shares.sumOf { it.share } - 1) < 0.0001)
    }

    @Test fun changeAgainstPreviousPeriod() {
        assertEquals(25.0, changeAgainst(1000, 800))
        assertEquals(-25.0, changeAgainst(600, 800))
        assertEquals(150.0, changeAgainst(50, -100))
        assertNull(changeAgainst(10, 0))
    }

    @Test fun cashFlowHasADayPerDayOfTheMonth() {
        val s = sample()
        val book = s.book.copy(records = listOf(
            Record(type = RecordType.Expense, amount = 10_00, accountID = s.cash, categoryID = s.food, date = date("2026-02-03")),
            Record(type = RecordType.Income, amount = 50_00, accountID = s.cash, categoryID = s.salary, date = date("2026-02-03")),
        ))
        val points = book.cashFlow(Period(PeriodMode.Month, date("2026-02-10")))
        assertEquals(28, points.size)
        assertTrue(points[2].expense == 10_00L && points[2].income == 50_00L)
        assertEquals(12, book.cashFlow(Period(PeriodMode.Year, date("2026-02-10"))).size)
    }

    @Test fun convertsThroughTheBaseCurrency() {
        val s = sample()
        val book = s.book.copy(currencies = s.book.currencies + Currency("EUR", BigDecimal(12)))
        assertEquals(100_00L, book.convert(10_00, "USD", "TJS"))
        assertEquals(10_00L, book.convert(100_00, "TJS", "USD"))
        assertEquals(12_00L, book.convert(10_00, "EUR", "USD"))
        assertEquals(5_55L, book.convert(5_55, "TJS", "TJS"))
    }

    @Test fun changingTheBaseCurrencyKeepsTheMoneyTheSame() {
        val s = sample()
        val book = s.book.copy(
            currencies = s.book.currencies + Currency("EUR", BigDecimal(12)),
            budgets = listOf(Budget(name = "Еда", amount = 1000_00)),
            goals = listOf(Goal(name = "Отпуск", target = 500_00, saved = 100_00)),
        )
        val before = book.totalBalance()
        val changed = assertNotNull(book.changeBaseCurrency("USD"))
        assertEquals("USD", changed.baseCurrency)
        assertEquals(0, BigDecimal.ONE.compareTo(changed.rate("USD")))
        assertEquals(0, BigDecimal("0.1").compareTo(changed.rate("TJS")))
        assertEquals(0, BigDecimal("1.2").compareTo(changed.rate("EUR")))
        // 100 TJS + 50 USD = 600 TJS до, 60 USD после.
        assertEquals(60_00L, changed.totalBalance())
        assertEquals(60_00L, Money.minor(Money.decimal(before).divide(BigDecimal(10))))
        assertEquals(100_00L, changed.budgets[0].amount)
        assertTrue(changed.goals[0].target == 50_00L && changed.goals[0].saved == 10_00L)
        assertTrue(changed.balance(s.cash) == 100_00L && changed.balance(s.card) == 50_00L, "счета хранят свои деньги")
        assertNull(changed.changeBaseCurrency("GBP"), "нет курса — нет смены")
    }

    @Test fun paidInAnotherCurrencyMovesTheAccountByTheConvertedAmount() {
        val s = sample()
        val store = Store(null, s.book)
        // 20 USD, оплачено с наличных в TJS: уходит 200 TJS.
        store.save(Record(type = RecordType.Expense, amount = 200_00, accountID = s.cash, categoryID = s.food, date = date("2026-11-01"),
            originalAmount = 20_00, originalCurrency = "USD"))
        assertEquals(100_00L - 200_00, store.current.balance(s.cash))
        assertEquals("USD", store.current.records[0].originalCurrency)
        // Своя валюта счёта или перевод не хранят оригинал.
        store.save(Record(type = RecordType.Expense, amount = 1_00, accountID = s.card, date = date("2026-11-01"), originalAmount = 1_00, originalCurrency = "USD"))
        store.save(Record(type = RecordType.Transfer, amount = 1_00, accountID = s.cash, toAccountID = s.card, date = date("2026-11-01"), originalAmount = 9, originalCurrency = "USD"))
        assertNull(store.current.records[1].originalAmount)
        assertNull(store.current.records[2].originalAmount)
    }

    @Test fun forecastIsBalancePlannedPaymentsAndSpendingPace() {
        val s = sample()
        var book = s.book.copy(accounts = listOf(s.book.accounts[0])) // только наличные, 100 TJS на старте
        // 90 дней назад: каждый день уходило 10 и приходило 20 без планов.
        val now = date("2026-11-16")
        val records = mutableListOf<Record>()
        for (back in 1..90) {
            val day = AppCalendar.current.plus(now, -back.toLong(), java.time.temporal.ChronoUnit.DAYS)
            records += Record(type = RecordType.Expense, amount = 10_00, accountID = s.cash, categoryID = s.food, date = day)
            records += Record(type = RecordType.Income, amount = 20_00, accountID = s.cash, categoryID = s.salary, date = day)
        }
        book = book.copy(records = records, planned = listOf(
            PlannedPayment(name = "Аренда", amount = 300_00, accountID = s.cash, categoryID = s.food, startDate = date("2026-11-25")),
        ))
        val month = Period(PeriodMode.Month, now).range()
        val forecast = assertNotNull(book.forecast(month, now = now))
        assertEquals(1000_00L, forecast.now) // 100 на старте, +10 в день, 90 дней
        assertEquals(-300_00L, forecast.planned)
        assertEquals(15, forecast.daysLeft)
        // Темп — траты только за последние 30 дней (10 в день); приходящие деньги не учитываются.
        assertEquals(-150_00L, forecast.usual)
        assertEquals(550_00L, forecast.end) // 1000 − 300 аренда − 150 трат
        // Нет бюджетов и долгов: все траты вне бюджетов, остаётся 550, и 20 % из них идёт на цели.
        assertEquals(0L, forecast.budgets)
        assertEquals(-300_00L, forecast.plannedOutside)
        assertEquals(-150_00L, forecast.uncovered)
        assertEquals(550_00L, forecast.remainder)
        assertEquals(110_00L, forecast.savings)
        // У прошедшего периода прогноза нет.
        assertNull(book.forecast(Period(PeriodMode.Month, date("2026-10-10")).range(), now = now))
    }

    // MARK: Бюджеты

    @Test fun spentCountsMatchingExpensesOnly() {
        val s = sample()
        val budget = Budget(name = "Еда", amount = 100_00, categoryIDs = listOf(s.food))
        val book = s.book.copy(budgets = listOf(budget), records = listOf(
            Record(type = RecordType.Expense, amount = 20_00, accountID = s.cash, categoryID = s.market, date = date("2026-11-02")),
            Record(type = RecordType.Expense, amount = 1_00, accountID = s.card, categoryID = s.food, date = date("2026-11-03")),
            Record(type = RecordType.Expense, amount = 50_00, accountID = s.cash, categoryID = null, date = date("2026-11-03")),
            Record(type = RecordType.Income, amount = 99_00, accountID = s.cash, categoryID = s.salary, date = date("2026-11-03")),
            Record(type = RecordType.Expense, amount = 70_00, accountID = s.cash, categoryID = s.food, date = date("2026-10-30")),
        ))
        val status = book.status(budget, date("2026-11-20"))
        assertEquals(30_00L, status.spent)
        assertEquals(70_00L, status.remaining)
    }

    @Test fun predictionAddsPlannedAndUsualSpending() {
        val s = sample()
        val budget = Budget(name = "Еда", amount = 300_00, categoryIDs = listOf(s.food))
        // Три прошлых месяца по 90, значит обычный месяц — 90.
        val records = listOf("2026-08-10", "2026-09-10", "2026-10-10").map {
            Record(type = RecordType.Expense, amount = 90_00, accountID = s.cash, categoryID = s.food, date = date(it))
        } + Record(type = RecordType.Expense, amount = 10_00, accountID = s.cash, categoryID = s.food, date = date("2026-11-02"))
        val book = s.book.copy(budgets = listOf(budget), records = records, planned = listOf(
            PlannedPayment(name = "Доставка", amount = 25_00, accountID = s.cash, categoryID = s.food,
                startDate = date("2026-11-25"), repeatUnit = RepeatUnit.Month),
        ))
        val status = book.status(budget, date("2026-11-16"))
        assertEquals(10_00L, status.spent)
        assertEquals(25_00L, status.planned)
        // Осталось 15 дней из 30: половина от 90 — 45, меньше чем 90 − 10.
        assertEquals(45_00L, status.usual)
        assertEquals(265_00L, status.freeAfterPlanned) // 300 − 10 потрачено − 25 план, без догадок
        assertEquals(80_00L, status.predicted)
        assertEquals(220_00L, status.expectedBalance)
    }

    @Test fun choosingSubcategoriesForABudget() {
        val s = sample()
        val shop = Category(name = "Магазин", parentID = s.food, icon = "basket", color = 0)
        val book = s.book.copy(categories = s.book.categories + shop)
        // Отметка родителя — это вся категория: подкатегории сами не отмечаются.
        var chosen = book.toggling(s.food, emptyList())
        assertEquals(setOf(s.food), chosen.toSet())
        // Выбор подкатегории оставляет только её вместо всей категории.
        chosen = book.toggling(s.market, chosen)
        assertEquals(setOf(s.market), chosen.toSet())
        // Сняли последнюю выбранную — снова вся категория.
        chosen = book.toggling(s.market, chosen)
        assertEquals(setOf(s.food), chosen.toSet())
        // Все подкатегории по одной — отмечен и родитель.
        chosen = book.toggling(shop.id, book.toggling(s.market, chosen))
        assertEquals(setOf(s.food, s.market, shop.id), chosen.toSet())
        // Родитель снимает всё.
        chosen = book.toggling(s.food, chosen)
        assertTrue(chosen.isEmpty())
    }

    @Test fun oneTimeBudgetUsesItsDates() {
        val s = sample()
        val budget = Budget(name = "Отпуск", amount = 1000_00, period = BudgetPeriod.Once, start = date("2026-07-01"), end = date("2026-07-10"))
        val book = s.book.copy(records = listOf(
            Record(type = RecordType.Expense, amount = 5_00, accountID = s.cash, categoryID = s.food, date = date("2026-07-10")),
            Record(type = RecordType.Expense, amount = 7_00, accountID = s.cash, categoryID = s.food, date = date("2026-07-11")),
        ))
        assertEquals(5_00L, book.status(budget, date("2026-11-01")).spent)
    }

    // MARK: Плановые платежи

    @Test fun monthlyOn31stFallsOnTheLastDayAndComesBack() {
        val s = sample()
        val payment = PlannedPayment(name = "Аренда", amount = 1, accountID = s.cash, startDate = date("2026-01-31"), repeatUnit = RepeatUnit.Month)
        val days = (0 until 4).mapNotNull { s.book.occurrence(it, payment) }.map { AppCalendar.current.at(it).dayOfMonth }
        assertEquals(listOf(31, 28, 31, 30), days)
    }

    @Test fun endDateAndOneOff() {
        val s = sample()
        var payment = PlannedPayment(name = "Курс", amount = 1, accountID = s.cash, startDate = date("2026-01-10"), repeatUnit = RepeatUnit.Week)
        payment = payment.copy(endDate = date("2026-01-24"))
        assertEquals(3, s.book.occurrences(payment, DateRange.Everything).size)
        payment = payment.copy(repeatUnit = RepeatUnit.None)
        assertEquals(1, s.book.occurrences(payment, DateRange.Everything).size)
    }

    @Test fun confirmSkipAndAutoConfirmAreIdempotent() {
        val s = sample()
        val manual = PlannedPayment(name = "Связь", amount = 3_00, accountID = s.cash, categoryID = s.food, startDate = date("2026-11-01"))
        val auto = PlannedPayment(name = "Подписка", amount = 2_00, accountID = s.cash, categoryID = s.food, startDate = date("2026-09-05"), autoConfirm = true)
        var book = s.book.copy(planned = listOf(manual, auto))

        val now = date("2026-11-08")
        assertTrue(book.duePayments(now).any { it.id == manual.id })
        val (first, made1) = book.runAutoConfirm(now)
        assertEquals(3, made1) // 5 сен, 5 окт, 5 ноя
        book = first
        val (second, made2) = book.runAutoConfirm(now)
        assertEquals(0, made2)
        book = second
        assertEquals(3, book.records.count { it.plannedPaymentID == auto.id })

        book = book.confirm(manual.id)
        assertEquals(1, book.records.count { it.plannedPaymentID == manual.id })
        assertEquals(12, book.nextDate(book.planned[0])?.let { AppCalendar.current.at(it).monthValue })
        book = book.skip(manual.id)
        assertEquals(1, book.records.count { it.plannedPaymentID == manual.id })
        assertEquals(2, book.planned[0].handled)
        assertEquals(100_00L - 3 * 2_00 - 3_00, book.balance(s.cash))
    }

    @Test fun monthlyAmountForAGoal() {
        sample()
        val goal = Goal(name = "Отпуск", target = 1200_00, saved = 200_00, desiredDate = date("2027-05-08"))
        assertEquals(166_67L, monthlyNeeded(goal, date("2026-11-08")))
        assertTrue(goalProgress(goal) > 0.16 && goalProgress(goal) < 0.17)
        val reached = goal.copy(saved = 1200_00)
        assertNull(monthlyNeeded(reached, date("2026-11-08")))
    }

    @Test
    fun moneyByCurrencyAddsUpToTheTotal() {
        val s = sample()
        var book = s.book
        val sums = book.balancesByCurrency()
        kotlin.test.assertEquals(listOf("TJS", "USD"), sums.map { it.currency })
        kotlin.test.assertEquals(book.totalBalance(), sums.sumOf { book.toBase(it.amount, it.currency) })
        // Счёт вне статистики не в итоге, значит и не здесь.
        book = book.copy(accounts = book.accounts.map { if (it.id == s.card) it.copy(excludedFromStats = true) else it })
        kotlin.test.assertEquals(listOf("TJS"), book.balancesByCurrency().map { it.currency })
    }

    @Test
    fun aRecordDatedAheadWaitsForItsDay() {
        val s = sample()
        val before = s.book.totalBalance()
        val tomorrow = java.time.Instant.now().endOfDay
        val book = s.book.copy(records = listOf(
            Record(type = RecordType.Expense, amount = 5_00, accountID = s.cash, categoryID = s.food, date = tomorrow.minusSeconds(1)),
            Record(type = RecordType.Expense, amount = 20_00, accountID = s.cash, categoryID = s.food, date = tomorrow),
        ))
        // Поздний вечер — ещё сегодня; завтра ждёт.
        kotlin.test.assertEquals(95_00L, book.balance(s.cash))
        kotlin.test.assertEquals(before - 5_00, book.totalBalance())
        kotlin.test.assertEquals(-20_00L, book.expected(s.cash))
        kotlin.test.assertNull(book.expected(s.card))
        kotlin.test.assertEquals(75_00L, book.balance(s.cash, at = tomorrow.endOfDay))
        kotlin.test.assertEquals(book.totalBalance(), book.balanceTrend(Period(PeriodMode.Month, java.time.Instant.now())).last().balance)
    }

    @Test
    fun categoryChartIsFreeForThisMonthOnly() {
        val free = Entitlements(isPlus = false)
        val month = Period(PeriodMode.Month, java.time.Instant.now())
        kotlin.test.assertTrue(free.allowsCategoryChart(month))
        kotlin.test.assertFalse(free.allowsCategoryChart(month.shifted(-1)))
        kotlin.test.assertFalse(free.allowsCategoryChart(Period(PeriodMode.Year, java.time.Instant.now())))
        kotlin.test.assertTrue(Entitlements(isPlus = true).allowsCategoryChart(month.shifted(-1)))
    }
}
