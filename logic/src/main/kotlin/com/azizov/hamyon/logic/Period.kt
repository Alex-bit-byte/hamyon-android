package com.azizov.hamyon.logic

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

/** Календарь для всех расчётов дат: неделя с понедельника, часовой пояс устройства. */
class AppCalendar(val zone: ZoneId = ZoneId.systemDefault()) {
    companion object {
        /** Общий календарь. Тесты подставляют свой часовой пояс. */
        var current: AppCalendar = AppCalendar()
    }

    fun at(instant: Instant): ZonedDateTime = instant.atZone(zone)
    fun startOfDay(instant: Instant): Instant = at(instant).truncatedTo(ChronoUnit.DAYS).toInstant()
    fun plus(instant: Instant, amount: Long, unit: ChronoUnit): Instant = at(instant).plus(amount, unit).toInstant()

    /** Первое число месяца, в котором лежит `instant`, и первое число следующего. */
    fun monthRange(instant: Instant): DateRange {
        val start = at(instant).truncatedTo(ChronoUnit.DAYS).withDayOfMonth(1)
        return DateRange(start.toInstant(), start.plusMonths(1).toInstant())
    }

    fun startOfYear(year: Int): Instant = LocalDate.of(year, 1, 1).atStartOfDay(zone).toInstant()

    fun year(instant: Instant): Int = at(instant).year

    /** Сколько полных месяцев от `from` до `to` (как `dateComponents([.month])`). */
    fun monthsBetween(from: Instant, to: Instant): Int = ChronoUnit.MONTHS.between(at(from), at(to)).toInt()

    fun isSameMinute(a: Instant, b: Instant): Boolean =
        at(a).truncatedTo(ChronoUnit.MINUTES) == at(b).truncatedTo(ChronoUnit.MINUTES)
}

/** Начало суток по общему календарю. */
val Instant.startOfDay: Instant get() = AppCalendar.current.startOfDay(this)

/** Первое мгновение после этого дня: запись раньше него относится к этому дню или более раннему. */
val Instant.endOfDay: Instant get() = AppCalendar.current.plus(startOfDay, 1, ChronoUnit.DAYS)

enum class PeriodMode { Week, Month, Year, All, Custom }

/** Полуоткрытый промежуток: `start` входит, `end` нет. */
data class DateRange(val start: Instant, val end: Instant) {
    operator fun contains(date: Instant): Boolean = date >= start && date < end

    fun days(calendar: AppCalendar = AppCalendar.current): Int =
        maxOf(1, ChronoUnit.DAYS.between(calendar.at(start), calendar.at(end)).toInt())

    companion object {
        val Everything = DateRange(Instant.MIN, Instant.MAX)
    }
}

/** Период в записях и статистике: режим и дата, которую он содержит. */
data class Period(
    val mode: PeriodMode = PeriodMode.Month,
    val anchor: Instant,
    /** Только `Custom`: выбранные дни, последний включён. */
    val customStart: Instant? = null,
    val customEnd: Instant? = null,
) {
    /** Графики доходов и расходов показывают такой период по месяцам: сотни дней ничего не говорят. */
    val flowsByMonth: Boolean get() = mode == PeriodMode.Year || mode == PeriodMode.All || (mode == PeriodMode.Custom && range().days() > 120)

    fun range(calendar: AppCalendar = AppCalendar.current): DateRange {
        val zoned = calendar.at(anchor)
        val day = zoned.truncatedTo(ChronoUnit.DAYS)
        return when (mode) {
            PeriodMode.All -> DateRange.Everything
            PeriodMode.Custom -> {
                val start = calendar.startOfDay(customStart ?: anchor)
                val lastDay = calendar.startOfDay(customEnd ?: anchor)
                DateRange(start, calendar.plus(lastDay, 1, ChronoUnit.DAYS))
            }
            PeriodMode.Week -> {
                val start = day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                DateRange(start.toInstant(), start.plusWeeks(1).toInstant())
            }
            PeriodMode.Month -> {
                val start = day.withDayOfMonth(1)
                DateRange(start.toInstant(), start.plusMonths(1).toInstant())
            }
            PeriodMode.Year -> {
                val start = day.withDayOfYear(1)
                DateRange(start.toInstant(), start.plusYears(1).toInstant())
            }
        }
    }

    fun shifted(steps: Int, calendar: AppCalendar = AppCalendar.current): Period = when (mode) {
        PeriodMode.All -> this
        PeriodMode.Week -> copy(anchor = calendar.plus(anchor, steps.toLong(), ChronoUnit.WEEKS))
        PeriodMode.Month -> copy(anchor = calendar.plus(anchor, steps.toLong(), ChronoUnit.MONTHS))
        PeriodMode.Year -> copy(anchor = calendar.plus(anchor, steps.toLong(), ChronoUnit.YEARS))
        PeriodMode.Custom -> {
            // Столько же дней, сразу до или после.
            val range = range(calendar)
            val length = range.days(calendar)
            val days = length.toLong() * steps
            val start = calendar.plus(range.start, days, ChronoUnit.DAYS)
            val end = calendar.plus(range.start, days + length - 1, ChronoUnit.DAYS)
            custom(start, end, calendar)
        }
    }

    /** Период такой же длины сразу перед этим, для «в сравнении с». */
    fun previous(calendar: AppCalendar = AppCalendar.current): Period = shifted(-1, calendar)

    fun isCurrent(now: Instant = Instant.now(), calendar: AppCalendar = AppCalendar.current): Boolean = now in range(calendar)

    companion object {
        /** Целые дни от `start` до `end`, оба включены. */
        fun custom(start: Instant, end: Instant, calendar: AppCalendar = AppCalendar.current): Period {
            val first = calendar.startOfDay(minOf(start, end))
            val last = calendar.startOfDay(maxOf(start, end))
            return Period(PeriodMode.Custom, anchor = start, customStart = first, customEnd = last)
        }
    }
}
