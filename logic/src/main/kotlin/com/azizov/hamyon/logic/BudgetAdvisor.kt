package com.azizov.hamyon.logic

import java.time.Instant
import java.time.temporal.ChronoUnit

// «Бюджет по моим тратам»: месячные лимиты по трём последним полным месяцам (reference/ios-model/BudgetAdvisor.swift).
// Всё считается на устройстве по записям.

/** Насколько строгие лимиты. Режутся только категории без отметки «обязательная»; плановое не режется никогда. */
enum class BudgetMode(val cut: Double) {
    Usual(0.0),
    Thrifty(0.1),
    Strict(0.2),
}

data class BudgetSuggestion(
    /** Категория верхнего уровня или `BudgetAdvice.restID` для собранных вместе мелких. */
    val id: Id,
    val name: String,
    val categoryIDs: List<Id>,
    /** Сколько обычно уходит за месяц, в основной валюте. */
    val typical: Minor,
    /** Плановые платежи этих категорий за месяц. */
    val planned: Minor,
    /** Уже есть месячный бюджет ровно на эти категории. */
    val existingID: Id?,
    val existingAmount: Minor?,
    val essentialByDefault: Boolean,
    /** Название более широкого месячного бюджета, в котором эти траты уже считаются: свой бюджет посчитал бы их дважды. */
    val coveredBy: String? = null,
) {
    /** Есть ли что уменьшить: плановые платежи не режутся. */
    val canBeCut: Boolean get() = maxOf(planned, typical) > planned

    /** Предлагаемый лимит: плановая часть целиком, остальное уменьшено по режиму, если категория не обязательная. */
    fun amount(mode: BudgetMode, essential: Boolean): Minor {
        val base = maxOf(planned, typical)
        val cut = if (essential) 0.0 else mode.cut
        val value = planned + ((base - planned).toDouble() * (1 - cut)).roundHalfAway()
        return BudgetAdvice.roundedUp(value)
    }
}

data class BudgetAdvice(
    /** Из скольких полных месяцев числа: 0 — считать не по чему, меньше 3 — рекомендация грубая. */
    val months: Int,
    val items: List<BudgetSuggestion>,
    /** Обычный месячный доход; 0, если говорить не о чем. */
    val income: Minor,
) {
    companion object {
        val restID: Id = derivedId("budget-advice/rest")
        val restName: String get() = Language.tr("Остальное")

        /** Бюджет могли завести, пока приложение было на другом языке. */
        fun isRest(name: String): Boolean = name in Language.spellings("Остальное")

        /** Категория меньше этой доли всех трат своего бюджета не получает. */
        const val SMALL_SHARE = 0.03

        /** Вверх до круглого числа: бюджет 1 180 предлагается как 1 200. */
        fun roundedUp(value: Minor): Minor {
            if (value <= 0) return 0
            val step: Minor = when {
                value < 100_00 -> 5_00
                value < 1_000_00 -> 50_00
                value < 5_000_00 -> 100_00
                else -> 500_00
            }
            return (value + step - 1) / step * step
        }

        fun median(values: List<Minor>): Minor {
            if (values.isEmpty()) return 0
            val sorted = values.sorted()
            val middle = sorted.size / 2
            return if (sorted.size % 2 == 1) sorted[middle] else (sorted[middle - 1] + sorted[middle]) / 2
        }
    }
}

/** Старый месячный бюджет, который считал бы те же траты, что и новые. */
data class OverlappingBudget(
    val budget: Budget,
    /** Всё, что он считает, покрыто новыми бюджетами: если убрать, ничего не потеряется. */
    val whollyReplaced: Boolean,
) {
    val id: Id get() = budget.id
}

/** Один лимит, который надо завести или поправить. */
data class BudgetPlan(val existingID: Id?, val name: String, val categoryIDs: List<Id>, val amount: Minor)

/**
 * Месячные бюджеты по категориям, пересекающиеся с выбранными предложениями, кроме тех, что обновляются.
 * Бюджеты на все траты (без категорий) и недельные, годовые, разовые не трогаются.
 */
fun Book.budgetsOverlapping(chosen: List<BudgetSuggestion>): List<OverlappingBudget> {
    val covered = expandCategories(chosen.flatMap { it.categoryIDs })
    val updated = chosen.mapNotNull { it.existingID }.toSet()
    return budgets.mapNotNull { budget ->
        if (budget.period != BudgetPeriod.Month || budget.categoryIDs.isEmpty() || budget.id in updated) return@mapNotNull null
        val counted = expandCategories(budget.categoryIDs)
        if (counted.none { it in covered }) null else OverlappingBudget(budget, covered.containsAll(counted))
    }
}

/** Обычные траты: вклады в цели, возвраты долгов и платежи по кредитам — не то, для чего нужен бюджет. */
private val Book.everydayExpenses: List<Record>
    get() = records.filter { it.type == RecordType.Expense && it.goalID == null && it.debtID == null && it.loanID == null }

/** Последние полные месяцы (не больше трёх, сначала новые), до начала которых дотягиваются записи. */
private fun Book.advisedMonths(now: Instant): List<DateRange> {
    val calendar = AppCalendar.current
    val first = everydayExpenses.minOfOrNull { it.date } ?: return emptyList()
    return (1..3).mapNotNull { back ->
        val month = Period(PeriodMode.Month, calendar.plus(now, -back.toLong(), ChronoUnit.MONTHS)).range(calendar)
        // Записи должны доходить до начала месяца, плюс-минус неделя.
        if (first < calendar.plus(month.start, 7, ChronoUnit.DAYS)) month else null
    }
}

/** Во сколько обходится плановый платёж в средний месяц. */
private fun Book.monthlyValue(payment: PlannedPayment): Minor {
    val amount = toBase(payment.amount, currencyOf(payment.accountID)).toDouble()
    val every = maxOf(1, payment.repeatEvery).toDouble()
    return when (payment.repeatUnit) {
        RepeatUnit.None -> 0
        RepeatUnit.Day -> (amount * 365 / 12 / every).roundHalfAway()
        RepeatUnit.Week -> (amount * 52 / 12 / every).roundHalfAway()
        RepeatUnit.Month -> (amount / every).roundHalfAway()
        RepeatUnit.Year -> (amount / 12 / every).roundHalfAway()
    }
}

/** Обычные траты в месяц для фильтров бюджета. Null, пока нет ни одного полного месяца. */
fun Book.typicalSpending(categoryIDs: List<Id>, accountIDs: List<Id> = emptyList(), labelIDs: List<Id> = emptyList(), now: Instant = Instant.now()): Minor? {
    val months = advisedMonths(now)
    if (months.isEmpty()) return null
    val filter = Budget(name = "", amount = 0, categoryIDs = categoryIDs, accountIDs = accountIDs, labelIDs = labelIDs)
    val matching = everydayExpenses.filter { matches(filter, it.type, it.accountID, it.categoryID, it.labelIDs) }
    val totals = months.map { month -> matching.filter { it.date in month }.sumOf { inBase(it) } }
    return BudgetAdvice.median(totals).takeIf { it > 0 }
}

fun Book.budgetAdvice(now: Instant = Instant.now()): BudgetAdvice {
    val months = advisedMonths(now)
    if (months.isEmpty()) return BudgetAdvice(0, emptyList(), 0)

    // Траты по категориям верхнего уровня и месяцам.
    val byCategory = HashMap<Id, MutableList<Minor>>()
    val expenses = everydayExpenses
    months.forEachIndexed { index, month ->
        for (record in expenses) {
            if (record.date !in month) continue
            val root = rootCategory(record.categoryID) ?: continue
            val values = byCategory.getOrPut(root.id) { MutableList(months.size) { 0L } }
            values[index] = values[index] + inBase(record)
        }
    }
    val plannedBy = HashMap<Id, Minor>()
    for (payment in planned) {
        if (payment.type != RecordType.Expense || nextDate(payment) == null) continue
        val root = rootCategory(payment.categoryID) ?: continue
        plannedBy[root.id] = (plannedBy[root.id] ?: 0) + monthlyValue(payment)
    }

    val essentialIDs = listOf("Жильё", "Связь и интернет", "Здоровье", "Финансовые расходы")
        .map { DefaultData.categoryID(it, CategoryKind.Expense) }.toSet()

    val roots = topCategories(CategoryKind.Expense).filter { byCategory[it.id] != null || (plannedBy[it.id] ?: 0) > 0 }
    val bases = roots.map { maxOf(plannedBy[it.id] ?: 0, BudgetAdvice.median(byCategory[it.id] ?: emptyList())) }
    val total = bases.sum()

    val items = mutableListOf<BudgetSuggestion>()
    val restIDs = mutableListOf<Id>()
    var restTypical = 0L
    val plain = budgets.filter { it.period == BudgetPeriod.Month && it.accountIDs.isEmpty() && it.labelIDs.isEmpty() && it.categoryIDs.isNotEmpty() }
    for ((category, base) in roots.zip(bases)) {
        val ids = listOf(category.id) + children(category.id).map { it.id }
        val plannedAmount = plannedBy[category.id] ?: 0
        if (base == 0L || base.toDouble() < total.toDouble() * BudgetAdvice.SMALL_SHARE) {
            // Редкая или мелкая: её среднее уходит в общий бюджет.
            val values = byCategory[category.id] ?: emptyList()
            restTypical += maxOf(plannedAmount, values.sum() / months.size)
            restIDs += ids
            continue
        }
        val existing = plain.firstOrNull { expandCategories(it.categoryIDs) == expandCategories(listOf(category.id)) }
        // Месячный бюджет на несколько категорий, уже включающий эту.
        val wider = if (existing == null) plain.firstOrNull { category.id in expandCategories(it.categoryIDs) } else null
        items += BudgetSuggestion(
            id = category.id, name = category.name, categoryIDs = ids,
            typical = BudgetAdvice.median(byCategory[category.id] ?: emptyList()), planned = plannedAmount,
            existingID = existing?.id, existingAmount = existing?.amount,
            essentialByDefault = category.id in essentialIDs || plannedAmount * 2 >= base,
            coveredBy = wider?.name,
        )
    }
    val sorted = items.sortedByDescending { maxOf(it.planned, it.typical) }.toMutableList()

    if (restTypical > 0) {
        val existing = budgets.firstOrNull { it.period == BudgetPeriod.Month && BudgetAdvice.isRest(it.name) }
        sorted += BudgetSuggestion(
            id = BudgetAdvice.restID, name = BudgetAdvice.restName, categoryIDs = restIDs, typical = restTypical, planned = 0,
            existingID = existing?.id, existingAmount = existing?.amount, essentialByDefault = false,
        )
    }

    val incomes = months.map { month ->
        records.filter { it.type == RecordType.Income && it.goalID == null && it.debtID == null && it.loanID == null && it.date in month }
            .sumOf { inBase(it) }
    }
    return BudgetAdvice(months.size, sorted, BudgetAdvice.median(incomes))
}
