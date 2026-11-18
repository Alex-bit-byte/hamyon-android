package com.azizov.hamyon.logic

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PeriodTest {
    private val calendar = AppCalendar(ZoneId.of("Asia/Dushanbe"))

    private fun date(text: String): Instant =
        LocalDate.parse(text).atTime(12, 0).atZone(calendar.zone).toInstant()

    /** Из customPeriodIncludesItsLastDayAndShiftsByItsLength. */
    @Test fun customPeriodIncludesItsLastDayAndShiftsByItsLength() {
        val period = Period.custom(date("2026-11-10"), date("2026-11-03"), calendar)
        val range = period.range(calendar)
        assertEquals(8, range.days(calendar))
        assertTrue(date("2026-11-10") in range)
        assertFalse(date("2026-11-11") in range)
        val before = period.shifted(-1, calendar)
        assertEquals(calendar.startOfDay(date("2026-10-26")), before.range(calendar).start)
        assertEquals(8, before.range(calendar).days(calendar))
    }

    @Test fun weekStartsOnMonday() {
        // 12 ноября 2026 — четверг.
        val range = Period(PeriodMode.Week, date("2026-11-12")).range(calendar)
        assertEquals(calendar.startOfDay(date("2026-11-09")), range.start)
        assertEquals(calendar.startOfDay(date("2026-11-16")), range.end)
    }

    @Test fun monthAndYearRanges() {
        val month = Period(PeriodMode.Month, date("2026-02-10")).range(calendar)
        assertEquals(28, month.days(calendar))
        val year = Period(PeriodMode.Year, date("2026-02-10")).range(calendar)
        assertEquals(365, year.days(calendar))
    }

    @Test fun monthShiftsAcrossYears() {
        val next = Period(PeriodMode.Month, date("2026-12-15")).shifted(1, calendar).range(calendar)
        assertEquals(calendar.startOfDay(date("2027-01-01")), next.start)
    }
}
