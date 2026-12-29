package com.azizov.hamyon.logic

import java.time.Instant
import kotlin.math.abs

/**
 * Графики карусели вверху главной. Какие и в каком порядке, хранится на устройстве (`Settings.homeCharts`, имена
 * значений); есть ли карусель вообще — `DashboardWidget.BalanceTrend` в книге, поэтому старые сборки читают файл.
 */
enum class HomeChart {
    Balance, Forecast, Days, Pace, Months, Categories;

    companion object {
        /** Категорий сначала нет: «Куда ушли деньги» уже показывает их на главной. */
        val usual = listOf(Balance, Forecast, Days, Pace, Months)

        /** Из настроек; null — набор ещё не выбирали. Незнакомые имена пропускаются. */
        fun parse(saved: List<String>?): List<HomeChart> =
            saved?.mapNotNull { name -> entries.firstOrNull { it.name == name } } ?: usual

        /**
         * Прогноз раньше стоял под каруселью у всех. Набор, выбранный до того, как он стал страницей, получает его
         * один раз, после баланса; убранный потом, он не возвращается.
         */
        fun addingForecast(charts: List<HomeChart>): List<HomeChart> {
            if (Forecast in charts) return charts
            val result = charts.toMutableList()
            result.add(charts.indexOf(Balance) + 1, Forecast)
            return result
        }
    }
}

/** Траты по дням, сложенные с первого числа. */
data class SpendingPace(
    /** Каждый день этого месяца по сегодня и каждый день прошлого. */
    val now: List<Minor>,
    val before: List<Minor>,
    /** Последний день прошлого месяца, с которым сравнивается сегодня. */
    val comparedDay: Instant,
) {
    val spent: Minor get() = now.lastOrNull() ?: 0

    /** Сколько ушло к тому же дню прошлого месяца. Null, если ничего. */
    val spentBefore: Minor?
        get() {
            if (now.isEmpty() || before.isEmpty()) return null
            return before[minOf(now.size, before.size) - 1].takeIf { it > 0 }
        }
}

fun Book.spendingPace(now: Instant = Instant.now()): SpendingPace {
    fun addedUp(points: List<FlowPoint>): List<Minor> {
        var sum = 0L
        return points.map { sum += it.expense; sum }
    }
    val month = Period(PeriodMode.Month, now)
    val previous = month.previous()
    val today = addedUp(cashFlow(month, now = now).filter { it.start <= now })
    val before = cashFlow(previous, now = now)
    val index = minOf(today.size, before.size) - 1
    return SpendingPace(today, addedUp(before), if (index >= 0) before[index].start else previous.range().start)
}

/**
 * Доходы и расходы последних месяцев, текущий последним. Месяцы до первой записи пропускаются, но не меньше трёх
 * остаётся, чтобы график не превратился в одну пару столбиков.
 */
fun Book.monthlyFlow(count: Int = 6, now: Instant = Instant.now()): List<FlowPoint> {
    var period = Period(PeriodMode.Month, now)
    val result = ArrayDeque<FlowPoint>()
    repeat(count) {
        val range = period.range()
        result.addFirst(FlowPoint(range.start, total(RecordType.Income, range), total(RecordType.Expense, range)))
        period = period.previous()
    }
    while (result.size > 3 && result.first().income == 0L && result.first().expense == 0L) result.removeFirst()
    return result.toList()
}

/** Какие дни выше шкалы подписаны суммой: крупные первыми, не ближе четырёх дней друг к другу. */
fun labelledDays(days: List<Minor>, above: Minor): List<Int> {
    val chosen = mutableListOf<Int>()
    for (index in days.indices.filter { days[it] > above }.sortedByDescending { days[it] }) {
        if (chosen.all { abs(it - index) > 3 }) chosen += index
    }
    return chosen
}

/** Верх шкалы дневных столбиков: один большой платёж (аренда) не должен прижимать все остальные дни. */
fun dailyCeiling(days: List<Minor>): Minor {
    val paid = days.filter { it > 0 }.sorted()
    val most = paid.lastOrNull() ?: return 1
    if (paid.size <= 2) return most
    return minOf(most, paid[paid.size / 2] * 4)
}
