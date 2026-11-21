package com.azizov.hamyon.ui.format

import android.content.Context
import com.azizov.hamyon.R
import com.azizov.hamyon.logic.AppCalendar
import com.azizov.hamyon.logic.Period
import com.azizov.hamyon.logic.PeriodMode
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

private val ru = Locale("ru")

private fun fmt(pattern: String): DateTimeFormatter = DateTimeFormatter.ofPattern(pattern, ru)

private fun cap(text: String) = text.replaceFirstChar { it.uppercase(ru) }

/** «Сегодня», «Вчера», «Завтра» или «пн, 3 ноября» (с годом, если не этого года). */
fun dayTitle(context: Context, date: Instant, now: Instant = Instant.now()): String {
    val calendar = AppCalendar.current
    val day = calendar.at(date).toLocalDate()
    val today = calendar.at(now).toLocalDate()
    return when (ChronoUnit.DAYS.between(today, day)) {
        0L -> context.getString(R.string.today)
        -1L -> context.getString(R.string.yesterday)
        1L -> context.getString(R.string.tomorrow)
        else -> day.format(fmt(if (day.year == today.year) "EEE, d MMMM" else "EEE, d MMMM yyyy"))
    }
}

/** «3 нояб. 2026». */
fun shortDate(date: Instant): String = AppCalendar.current.at(date).format(fmt("d MMM yyyy"))

fun shortDayMonth(date: Instant): String = AppCalendar.current.at(date).format(fmt("d MMM"))

fun timeOfDay(date: Instant): String = AppCalendar.current.at(date).format(fmt("HH:mm"))

fun monthTitle(date: Instant): String = cap(AppCalendar.current.at(date).format(fmt("LLLL yyyy")))

fun monthName(date: Instant): String = cap(AppCalendar.current.at(date).format(fmt("LLLL")))

fun monthShort(date: Instant): String = AppCalendar.current.at(date).format(fmt("LLL"))

/** Название периода для переключателя. */
fun periodTitle(context: Context, period: Period): String {
    val calendar = AppCalendar.current
    val range = period.range(calendar)
    val lastDay = calendar.plus(range.end, -1, ChronoUnit.DAYS)
    return when (period.mode) {
        PeriodMode.Week -> "${shortDayMonth(range.start)} – ${shortDayMonth(lastDay)}"
        PeriodMode.Month -> monthTitle(period.anchor)
        PeriodMode.Year -> calendar.at(period.anchor).format(fmt("yyyy"))
        PeriodMode.All -> context.getString(R.string.period_all)
        PeriodMode.Custom -> "${calendar.at(range.start).format(fmt("d MMM yy"))} – ${calendar.at(lastDay).format(fmt("d MMM yy"))}"
    }
}

fun localDate(date: Instant): LocalDate = AppCalendar.current.at(date).toLocalDate()

/** «Сегодня, 14:35» или «пн, 16 ноября, 15:30»: когда был платёж, чтобы понять это, не открывая предложение. */
fun dayAndTime(context: Context, date: Instant): String = dayTitle(context, date) + ", " + timeOfDay(date)

/**
 * Когда был платёж, как его видно в предложении. Если SMS пришло заметно позже покупки, показывается и то и другое
 * («Сегодня, 12:00 · SMS в 14:00»), чтобы сразу было понятно, какая это покупка. Если в тексте SMS времени покупки нет,
 * показывается время прихода сообщения с пояснением.
 */
fun suggestionWhen(context: Context, s: com.azizov.hamyon.logic.PaymentSuggestion): String {
    val received = s.created
    if (!s.dateFromText) return context.getString(R.string.bank_when_unknown, dayAndTime(context, received))
    val late = kotlin.math.abs(java.time.Duration.between(s.date, received).toMinutes()) > 30
    if (!late) return dayAndTime(context, s.date)
    val sameDay = AppCalendar.current.at(s.date).toLocalDate() == AppCalendar.current.at(received).toLocalDate()
    val arrival = if (sameDay) timeOfDay(received) else dayAndTime(context, received)
    return dayAndTime(context, s.date) + " · " + context.getString(R.string.bank_when_late, arrival)
}
