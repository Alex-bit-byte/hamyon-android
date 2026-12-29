package com.azizov.hamyon.logic

import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class HomeChartsTest {
    private fun day(text: String): Instant {
        useTestCalendar()
        return date(text)
    }

    private fun book(vararg spent: Pair<Instant, Minor>): Book {
        useTestCalendar()
        val account = Account(name = "Наличные", currency = "TJS")
        return Book(
            accounts = listOf(account),
            records = spent.map { Record(type = RecordType.Expense, amount = it.second, accountID = account.id, date = it.first) },
        )
    }

    private fun dayOfMonth(at: Instant) = AppCalendar.current.at(at).dayOfMonth

    @Test
    fun paceComparesTheSameDayOfTheMonthBefore() {
        val pace = book(day("2026-11-02") to 100_00L, day("2026-11-20") to 900_00L, day("2026-12-03") to 150_00L)
            .spendingPace(day("2026-12-10"))
        assertEquals(10, pace.now.size)
        assertEquals(150_00L, pace.spent)
        assertEquals(100_00L, pace.spentBefore)
        assertEquals(10, dayOfMonth(pace.comparedDay))
    }

    @Test
    fun paceOnTheLastDayAfterAShorterMonth() {
        val pace = book(day("2026-02-28") to 70_00L, day("2026-03-31") to 50_00L).spendingPace(day("2026-03-31"))
        assertEquals(70_00L, pace.spentBefore)
        assertEquals(28, dayOfMonth(pace.comparedDay))
    }

    @Test
    fun nothingToCompareWithoutThePreviousMonth() {
        assertNull(book(day("2026-12-03") to 150_00L).spendingPace(day("2026-12-10")).spentBefore)
    }

    @Test
    fun monthsBeforeTheFirstRecordAreLeftOut() {
        val now = day("2026-12-10")
        assertEquals(4, book(day("2026-09-03") to 1_00L).monthlyFlow(now = now).size)
        assertEquals(3, book(day("2026-12-03") to 1_00L).monthlyFlow(now = now).size)
        assertEquals(6, book(day("2025-01-03") to 1_00L, day("2026-07-03") to 1_00L).monthlyFlow(now = now).size)
    }

    @Test
    fun oneLargeDayDoesNotFlattenTheRest() {
        val days = listOf<Minor>(10, 0, 12, 11, 500, 0, 9)
        val top = dailyCeiling(days)
        assertEquals(44L, top)
        assertEquals(listOf(4), labelledDays(days, top))
        assertEquals(1L, dailyCeiling(listOf(0, 0)))
        assertEquals(500L, dailyCeiling(listOf(5, 500)))
    }

    @Test
    fun forecastJoinsAnOldSetOnceAfterTheBalance() {
        assertEquals(
            listOf(HomeChart.Days, HomeChart.Balance, HomeChart.Forecast, HomeChart.Pace),
            HomeChart.addingForecast(listOf(HomeChart.Days, HomeChart.Balance, HomeChart.Pace)),
        )
        assertEquals(listOf(HomeChart.Forecast, HomeChart.Days), HomeChart.addingForecast(listOf(HomeChart.Days)))
        assertEquals(listOf(HomeChart.Forecast, HomeChart.Days), HomeChart.addingForecast(listOf(HomeChart.Forecast, HomeChart.Days)))
    }

    @Test
    fun theLargestDayIsLabelledFirst() {
        assertEquals(listOf(2, 7), labelledDays(listOf(90, 0, 200, 0, 0, 0, 0, 80), 50))
    }
}
