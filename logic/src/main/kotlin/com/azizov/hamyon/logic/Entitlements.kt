package com.azizov.hamyon.logic

/** Цвета интерфейса (сами цвета рисует тема; здесь только список, чтобы права знали, какой бесплатный). */
enum class ThemeColor { Teal, Green, Blue, Purple, Pink, Orange, Red, Yellow, White }

/** Режим оформления: системный, светлый, тёмный и чёрный. */
enum class AppearanceMode { System, Light, Dark, Black }

/**
 * Что открывает подписка «Hamyon Плюс». Экраны спрашивают у [Entitlements], разрешено ли что-то,
 * а не куплена ли подписка, поэтому правила живут в одном месте.
 */
enum class PlusFeature(val freeLimit: Int? = null) {
    Accounts(3), Budgets(3), Payments(3), Goals(1), Debts(3), Loans(1),
    Subcategories, Theme, Charts, Overview, AmountSearch, Photos, Csv, SmartBudget,
}

object PhotoLimits {
    /** Свободное место под фото без подписки. */
    const val FREE_BYTES = 20 * 1_048_576
    /** Место под фото с подпиской. */
    const val MAX_TOTAL_BYTES = 300 * 1_048_576
}

class Entitlements(var isPlus: Boolean = false) {
    /** Сколько считается против бесплатного лимита. Архивные счета, законченные платежи, достигнутые цели, закрытые долги и погашенные кредиты не считаются. */
    fun count(feature: PlusFeature, book: Book): Int = when (feature) {
        PlusFeature.Accounts -> book.accounts.count { !it.archived }
        PlusFeature.Budgets -> book.budgets.size
        PlusFeature.Payments -> book.planned.count { book.nextDate(it) != null }
        PlusFeature.Goals -> book.goals.count { it.state != GoalState.Reached }
        PlusFeature.Debts -> book.debts.count { it.state == DebtState.Active }
        PlusFeature.Loans -> book.allLoans.count { book.summary(it).remaining > 0 }
        else -> 0
    }

    /** Можно ли создать ещё один. Ограничено только создание: то, что есть, остаётся. */
    fun canAdd(feature: PlusFeature, book: Book): Boolean {
        if (isPlus) return true
        val limit = feature.freeLimit ?: return false
        return count(feature, book) < limit
    }

    /** Сколько места могут занять фото сейчас. */
    val photoLimitBytes: Int get() = if (isPlus) PhotoLimits.MAX_TOTAL_BYTES else PhotoLimits.FREE_BYTES

    /** Диаграмма по категориям: текущий месяц бесплатный, другие периоды — по подписке. */
    fun allowsCategoryChart(period: Period, now: java.time.Instant = java.time.Instant.now()): Boolean =
        isPlus || (period.mode == PeriodMode.Month && now in period.range())

    /** Месяцы рядом — это маленький платный обзор. */
    fun allows(chart: HomeChart): Boolean = isPlus || chart != HomeChart.Months

    fun allows(color: ThemeColor): Boolean = isPlus || color == FREE_COLOR
    fun allows(appearance: AppearanceMode): Boolean = isPlus || appearance != AppearanceMode.Black

    companion object {
        val FREE_COLOR = ThemeColor.Teal
    }
}

/** Блокировка при входе: короткий возврат в приложение не требует проверки. */
object AppLock {
    /** Возврат в течение этого числа секунд не просит снова. */
    const val GRACE_SECONDS = 15L

    fun stillTrusted(leftAt: java.time.Instant?, now: java.time.Instant): Boolean {
        if (leftAt == null) return false
        val gap = java.time.Duration.between(leftAt, now).toMillis()
        return gap >= 0 && gap < GRACE_SECONDS * 1000
    }
}
