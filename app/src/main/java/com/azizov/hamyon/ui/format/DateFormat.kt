package com.azizov.hamyon.ui.format

import android.content.Context
import android.text.format.DateFormat as AndroidDates
import com.azizov.hamyon.system.AppLocale
import com.azizov.hamyon.R
import com.azizov.hamyon.logic.AppCalendar
import com.azizov.hamyon.logic.Period
import com.azizov.hamyon.logic.PeriodMode
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

private val formatters = java.util.concurrent.ConcurrentHashMap<Pair<Locale, String>, DateTimeFormatter>()

/**
 * Дата на языке приложения по набору частей («yMMMd»): порядок и знаки берутся из правил языка, как
 * `Date.FormatStyle` на iPhone («3 нояб. 2026 г.», «3 Nov 2026»).
 */
fun formatDate(skeleton: String): DateTimeFormatter {
    val locale = AppLocale.locale
    return formatters.getOrPut(locale to skeleton) { DateTimeFormatter.ofPattern(AndroidDates.getBestDateTimePattern(locale, skeleton), locale) }
}

private fun cap(text: String) = text.replaceFirstChar { it.uppercase(AppLocale.locale) }

/** «Сегодня», «Вчера», «Завтра» или «пн, 3 ноября» (с годом, если не этого года). */
fun dayTitle(context: Context, date: Instant, now: Instant = Instant.now()): String {
    val calendar = AppCalendar.current
    val day = calendar.at(date).toLocalDate()
    val today = calendar.at(now).toLocalDate()
    return when (ChronoUnit.DAYS.between(today, day)) {
        0L -> context.getString(R.string.today)
        -1L -> context.getString(R.string.yesterday)
        1L -> context.getString(R.string.tomorrow)
        else -> cap(day.format(formatDate(if (day.year == today.year) "EEEMMMMd" else "yEEEMMMMd")))
    }
}

/** «3 нояб. 2026 г.». */
fun shortDate(date: Instant): String = AppCalendar.current.at(date).format(formatDate("yMMMd"))

fun shortDayMonth(date: Instant): String = AppCalendar.current.at(date).format(formatDate("MMMd"))

fun timeOfDay(date: Instant): String = AppCalendar.current.at(date).format(formatDate("Hm"))

fun monthTitle(date: Instant): String = cap(AppCalendar.current.at(date).format(formatDate("yMMMM")))

/** Дата в шапке главной: «Сб, 12 декабря». */
fun todayCaption(): String = cap(AppCalendar.current.at(Instant.now()).format(formatDate("EEEMMMMd")))

fun monthShort(date: Instant): String = AppCalendar.current.at(date).format(DateTimeFormatter.ofPattern("LLL", AppLocale.locale))

/** Название периода для переключателя. */
fun periodTitle(context: Context, period: Period): String {
    val calendar = AppCalendar.current
    val range = period.range(calendar)
    val lastDay = calendar.plus(range.end, -1, ChronoUnit.DAYS)
    return when (period.mode) {
        PeriodMode.Week -> "${shortDayMonth(range.start)} – ${shortDayMonth(lastDay)}"
        PeriodMode.Month -> monthTitle(period.anchor)
        PeriodMode.Year -> calendar.at(period.anchor).format(formatDate("y"))
        PeriodMode.All -> context.getString(R.string.period_all)
        PeriodMode.Custom -> "${calendar.at(range.start).format(formatDate("yyMMMd"))} – ${calendar.at(lastDay).format(formatDate("yyMMMd"))}"
    }
}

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
