package com.azizov.hamyon.logic

/** Действие на кнопке быстрого доступа (появляется по долгому нажатию на «+»). */
enum class QuickAction { Expense, Income, Transfer, Debt, Budget, Planned, Goal, Loan, Account, Template }

object QuickActions {
    const val SLOTS = 3

    /** Рекомендуемые: то, что записывают часто. Расход и так открывается обычным нажатием. */
    val recommended = listOf(QuickAction.Transfer, QuickAction.Income, QuickAction.Debt)

    /** Из строки настроек. Незнакомое и повторы отбрасываются, пустые места занимают рекомендуемые. */
    fun parse(saved: String): List<QuickAction> {
        val chosen = saved.split(",").mapNotNull { name -> QuickAction.entries.firstOrNull { it.name == name } }.distinct()
        return (chosen + recommended + QuickAction.entries).distinct().take(SLOTS)
    }

    fun format(slots: List<QuickAction>): String = slots.joinToString(",") { it.name }

    /** Ставит действие на кнопку; если оно уже на другой, кнопки меняются местами. */
    fun assign(slots: List<QuickAction>, index: Int, action: QuickAction): List<QuickAction> {
        val next = slots.toMutableList()
        val other = next.indexOf(action)
        if (other >= 0) next[other] = next[index]
        next[index] = action
        return next
    }
}
