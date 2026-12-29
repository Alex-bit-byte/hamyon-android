package com.azizov.hamyon.logic

import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.UUID
import kotlinx.serialization.Serializable

/** Куда ведёт уведомление при нажатии. Ключ вида `payment:ID`. */
sealed class NoticeTarget(val prefix: String, val id: UUID) {
    class Payment(id: UUID) : NoticeTarget("payment", id)
    class Loan(id: UUID) : NoticeTarget("loan", id)
    class Debt(id: UUID) : NoticeTarget("debt", id)
    class Budget(id: UUID) : NoticeTarget("budget", id)
    /** Предложение записи по банковскому сообщению. */
    class Suggestion(id: UUID) : NoticeTarget("suggestion", id)

    val key: String get() = "$prefix:${id.toString().uppercase()}"

    override fun equals(other: Any?): Boolean = other is NoticeTarget && other.key == key
    override fun hashCode(): Int = key.hashCode()
    override fun toString(): String = key

    companion object {
        fun parse(key: String): NoticeTarget? {
            val parts = key.split(":", limit = 2)
            if (parts.size != 2) return null
            val id = try { UUID.fromString(parts[1]) } catch (e: IllegalArgumentException) { return null }
            return when (parts[0]) {
                "payment" -> Payment(id)
                "loan" -> Loan(id)
                "debt" -> Debt(id)
                "budget" -> Budget(id)
                "suggestion" -> Suggestion(id)
                else -> null
            }
        }
    }
}

/** Есть ли ещё в книге то, о чём уведомление: после сброса или удаления — нет. Предложения по банку в книге не лежат. */
fun Book.has(target: NoticeTarget): Boolean = when (target) {
    is NoticeTarget.Payment -> planned.any { it.id == target.id }
    is NoticeTarget.Loan -> loan(target.id) != null
    is NoticeTarget.Debt -> debts.any { it.id == target.id }
    is NoticeTarget.Budget -> budgets.any { it.id == target.id }
    is NoticeTarget.Suggestion -> true
}

/** Вид уведомления. Текст по виду и полям собирает экран из строковых ресурсов. */
@Serializable
enum class NoticeKind { PaymentBefore, PaymentDay, LoanBefore, LoanDay, DebtBefore, DebtDay, BudgetOver, BudgetWarn }

/** Одно уведомление. */
@Serializable
data class Notice(
    val id: String,
    val targetKey: String,
    val date: Time,
    val kind: NoticeKind,
    /** Название платежа, кредита, бюджета или имя человека по долгу. */
    val name: String,
    /** Сумма: платёж, остаток долга или потрачено (бюджет). */
    val amount: Minor = 0,
    val currency: String = "",
    /** Платёж запишется сам (`autoConfirm`, `autoPay`). */
    val auto: Boolean = false,
    /** Долг: мне должны. */
    val lent: Boolean = false,
    /** Бюджет: доля потраченного, в процентах. */
    val percent: Int = 0,
    /** Бюджет: лимит. */
    val limit: Minor = 0,
) {
    val target: NoticeTarget get() = NoticeTarget.parse(targetKey) ?: error("Нет цели у уведомления $id")
}

object Reminders {
    /** Система хранит не больше 64 ожидающих уведомлений на приложение; оставляем место для срочных. */
    const val LIMIT = 60

    /**
     * Напоминания о плановых платежах (за день и в день, в выбранное время), кредитах и сроках долгов,
     * на ближайшие 60 дней, ранние первыми.
     */
    fun notices(
        book: Book,
        payments: Boolean = true,
        debts: Boolean = true,
        loans: Boolean = true,
        now: Instant = Instant.now(),
    ): List<Notice> {
        val calendar = AppCalendar.current
        val horizon = DateRange(now, calendar.plus(now, 60, ChronoUnit.DAYS))
        val result = mutableListOf<Notice>()

        fun at(day: Instant, hour: Int, minute: Int = 0, dayOffset: Long): Instant =
            calendar.at(day.startOfDay).plusDays(dayOffset).withHour(hour).withMinute(minute).withSecond(0).toInstant()

        if (payments) {
            for (payment in book.planned.filter { it.remind }) {
                val wide = DateRange(now.startOfDay, horizon.end)
                val currency = book.currencyOf(payment.accountID)
                for (date in book.occurrences(payment, wide).take(3)) {
                    val hour = payment.reminderMinutes / 60
                    val minute = payment.reminderMinutes % 60
                    val base = "payment.${payment.id.track()}.${date.epochSecond}"
                    val before = at(date, hour, minute, -1)
                    if (payment.remindsDayBefore && before in horizon) {
                        result += Notice("$base.before", NoticeTarget.Payment(payment.id).key, before, NoticeKind.PaymentBefore,
                            payment.name, payment.amount, currency, auto = payment.autoConfirm)
                    }
                    val onDay = at(date, hour, minute, 0)
                    if (payment.remindsOnDay && onDay in horizon) {
                        result += Notice("$base.day", NoticeTarget.Payment(payment.id).key, onDay, NoticeKind.PaymentDay,
                            payment.name, payment.amount, currency, auto = payment.autoConfirm)
                    }
                }
            }
        }

        if (loans) {
            for (loan in book.allLoans.filter { it.remind }) {
                val currency = book.currencyOf(loan.accountID)
                for (installment in book.summary(loan).schedule.filter { !it.isPaid }.take(3)) {
                    val base = "loan.${loan.id.track()}.${installment.index}"
                    val before = at(installment.date, 10, dayOffset = -1)
                    if (before in horizon) {
                        result += Notice("$base.before", NoticeTarget.Loan(loan.id).key, before, NoticeKind.LoanBefore,
                            loan.name, installment.payment, currency, auto = loan.autoPay)
                    }
                    val onDay = at(installment.date, 9, dayOffset = 0)
                    if (onDay in horizon) {
                        result += Notice("$base.day", NoticeTarget.Loan(loan.id).key, onDay, NoticeKind.LoanDay,
                            loan.name, installment.payment, currency, auto = loan.autoPay)
                    }
                }
            }
        }

        if (debts) {
            for (debt in book.debts.filter { it.state == DebtState.Active }) {
                val due = debt.dueDate ?: continue
                val left = book.remaining(debt)
                val currency = book.currencyOf(debt.accountID)
                val lent = debt.direction == DebtDirection.Lent
                val base = "debt.${debt.id.track()}"
                val before = at(due, 10, dayOffset = -1)
                if (before in horizon) {
                    result += Notice("$base.before", NoticeTarget.Debt(debt.id).key, before, NoticeKind.DebtBefore,
                        debt.person, left, currency, lent = lent)
                }
                val onDay = at(due, 9, dayOffset = 0)
                if (onDay in horizon) {
                    result += Notice("$base.day", NoticeTarget.Debt(debt.id).key, onDay, NoticeKind.DebtDay,
                        debt.person, left, currency, lent = lent)
                }
            }
        }

        return result.sortedBy { it.date }.take(LIMIT)
    }

    /** Бюджеты, которые изменение подвело к доле предупреждения или за лимит: по одной строке. */
    fun budgetAlerts(before: Book, after: Book, now: Instant = Instant.now()): List<Notice> =
        after.budgets.mapNotNull { budget ->
            val old = before.budgets.firstOrNull { it.id == budget.id } ?: return@mapNotNull null
            val was = before.status(old, now)
            val current = after.status(budget, now)
            if (now !in current.range) return@mapNotNull null
            val warn = budget.alertPercent / 100.0
            val currency = after.baseCurrency
            val key = NoticeTarget.Budget(budget.id).key
            // Период входит в идентификатор: предупреждение следующего месяца — другое.
            val base = "budget.${budget.id.track()}.${current.range.start.epochSecond}"
            if (was.progress <= 1 && current.progress > 1) {
                Notice("$base.over", key, now, NoticeKind.BudgetOver, budget.name, current.spent, currency, limit = current.limit)
            } else if (was.progress < warn && current.progress >= warn && current.progress <= 1) {
                Notice("$base.warn", key, now, NoticeKind.BudgetWarn, budget.name, current.spent, currency,
                    percent = (current.progress * 100).roundHalfAway().toInt(), limit = current.limit)
            } else null
        }
}
