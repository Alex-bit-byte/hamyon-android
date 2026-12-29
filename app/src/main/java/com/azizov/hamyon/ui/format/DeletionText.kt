package com.azizov.hamyon.ui.format

import android.content.Context
import com.azizov.hamyon.R
import com.azizov.hamyon.logic.AppCalendar
import com.azizov.hamyon.logic.Book
import com.azizov.hamyon.logic.Category
import com.azizov.hamyon.logic.DeletionNote
import com.azizov.hamyon.logic.Id
import com.azizov.hamyon.logic.accountDeletion
import com.azizov.hamyon.logic.budgetsOnly
import com.azizov.hamyon.logic.deletionNotes
import com.azizov.hamyon.logic.withChildren
import java.time.Instant

// Слова вопросов перед удалением; что именно изменится, считает `Deletions.kt`.

/** « Удалятся и бюджеты, которые считали только это: «…».» или пусто. */
fun budgetsNote(context: Context, book: Book, removing: Set<Id>): String {
    val names = book.budgetsOnly(removing).joinToString(", ") { "«${it.name}»" }
    return if (names.isEmpty()) "" else " " + context.getString(R.string.del_budgets, names)
}

/** Что ещё изменит удаление записей: цели, долги, кредиты. Начинается с пробела или пуста. */
private fun deletionNote(context: Context, book: Book, ids: Set<Id>): String = book.deletionNotes(ids).joinToString("") { note ->
    " " + when (note) {
        is DeletionNote.GoalRecounted -> context.getString(R.string.del_goal, note.name)
        is DeletionNote.DebtReopens -> context.getString(R.string.del_debt, note.person)
        is DeletionNote.LoanRecounted -> context.getString(R.string.del_loan, note.name) +
            if (note.stopsAutoPay) " " + context.getString(R.string.del_loan_auto) else ""
    }
}

fun recordDeletionMessage(context: Context, book: Book, id: Id): String =
    context.getString(R.string.del_record_message) + deletionNote(context, book, setOf(id))

/** Добавка к вопросу о стирании записей месяца. */
fun monthDeletionNote(context: Context, book: Book, month: Instant): String {
    val range = AppCalendar.current.monthRange(month)
    return deletionNote(context, book, book.records.filter { it.date in range }.map { it.id }.toSet())
}

fun categoryDeletionMessage(context: Context, book: Book, category: Category): String =
    context.getString(if (category.parentID == null) R.string.del_category_top else R.string.del_category_child) +
        budgetsNote(context, book, book.withChildren(category.id))

/** Всё, что уйдёт вместе со счётом. */
fun accountDeletionMessage(context: Context, book: Book, id: Id): String {
    val gone = book.accountDeletion(id)
    val others = listOf(R.string.del_planned to gone.planned, R.string.del_debts to gone.debts, R.string.del_loans to gone.loans)
        .filter { it.second > 0 }.joinToString(", ") { context.getString(it.first, it.second) }
    val parts = buildList {
        if (gone.records > 0) add(context.getString(R.string.del_account_records, gone.records))
        if (others.isNotEmpty()) add(context.getString(R.string.del_account_also, others))
        if (gone.transfers > 0) add(context.getString(R.string.del_account_transfers, gone.transfers))
        if (isEmpty()) add(context.getString(R.string.del_account_none))
    }
    return parts.joinToString(" ") + budgetsNote(context, book, setOf(id)) + " " + context.getString(R.string.del_backup)
}
