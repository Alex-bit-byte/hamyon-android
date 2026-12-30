package com.azizov.hamyon.logic

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Итог периода и суммы, введённые вручную: `HamyonTests.swift` на iPhone. */
class TypedBalanceTest {
    @Test
    fun periodResultAddsUp() {
        val s = sample()
        val month = DateRange(date("2026-11-01").startOfDay, date("2026-12-01").startOfDay)
        val book = s.book.copy(records = listOf(
            Record(type = RecordType.Expense, amount = 10_00, accountID = s.cash, categoryID = s.food, date = date("2026-10-20")),
            Record(type = RecordType.Income, amount = 40_00, accountID = s.cash, categoryID = s.salary, date = date("2026-11-02")),
            Record(type = RecordType.Expense, amount = 100_00, accountID = s.cash, categoryID = s.food, date = date("2026-11-03")),
            Record(type = RecordType.Expense, amount = 5_00, accountID = s.cash, categoryID = s.food, date = date("2026-12-02")),
        ))
        // Потрачено больше, чем пришло: остальное из того, что было. 90 TJS + 50 USD × 10.
        val result = book.result(month, date("2026-12-20"))
        assertEquals(PeriodResult(590_00, 40_00, 100_00, 530_00, false), result)
        assertEquals(0L, result.other)
        assertTrue(book.result(month, date("2026-11-02")).isAhead)
        // За всё время: от начальных остатков до всего записанного.
        val all = book.result(DateRange.Everything, date("2026-12-20"))
        assertEquals(600_00L, all.start)
        assertEquals(525_00L, all.end)
        assertEquals(0L, all.other)
        assertFalse(all.isAhead)
        // Перевод на счёт вне статистики — не доход и не расход.
        val moved = book.copy(
            accounts = book.accounts.map { if (it.id == s.card) it.copy(excludedFromStats = true) else it },
            records = book.records + Record(type = RecordType.Transfer, amount = 20_00, accountID = s.cash, toAccountID = s.card, toAmount = 2_00, date = date("2026-11-04")),
        ).result(month, date("2026-12-20"))
        assertEquals(-20_00L, moved.other)
        assertEquals(moved.end, moved.start + moved.income - moved.expense + moved.other)
    }

    @Test
    fun aBalanceTypedByHandIsRecordedOrCorrected() {
        val s = sample()
        val now = date("2026-12-10")
        val book = s.book.copy(records = listOf(
            Record(type = RecordType.Expense, amount = 30_00, accountID = s.cash, categoryID = s.food, date = date("2026-12-02")),
        ))
        // На счёте 70. Исправлено: записи нет, сдвигается начальный остаток.
        val corrected = book.setBalance(s.cash, 100_00, recorded = false, now = now)
        assertEquals(1, corrected.records.size)
        assertEquals(130_00L, corrected.account(s.cash)?.initialBalance)
        assertEquals(100_00L, corrected.balance(s.cash, now = now))
        // Записано: больше — доход, меньше — расход, начальный остаток на месте.
        val more = book.setBalance(s.cash, 100_00, recorded = true, now = now)
        assertEquals(RecordType.Income, more.records.last().type)
        assertEquals(30_00L, more.records.last().amount)
        assertEquals(CategoryKind.Income, more.category(more.records.last().categoryID)?.kind)
        val less = more.setBalance(s.cash, 40_00, recorded = true, now = now)
        assertEquals(RecordType.Expense, less.records.last().type)
        assertEquals(60_00L, less.records.last().amount)
        assertEquals(CategoryKind.Expense, less.category(less.records.last().categoryID)?.kind)
        assertEquals(100_00L, less.account(s.cash)?.initialBalance)
        assertEquals(40_00L, less.balance(s.cash, now = now))
        // Та же сумма ничего не меняет.
        assertEquals(less, less.setBalance(s.cash, 40_00, recorded = true, now = now))
    }

    @Test
    fun moneyOnANewAccountIsOldIncomeOrTransfer() {
        val s = sample()
        val now = date("2026-12-10")
        val new = Account(name = "Новая", currency = "USD")
        val before = s.book.totalBalance(now = now)
        // Уже были: только начальный остаток.
        val old = s.book.open(new, 5_00, OpeningMoney.Existing, now)
        assertTrue(old.records.isEmpty())
        assertEquals(5_00L, old.account(new.id)?.initialBalance)
        // Доход: запись, а счёт начинается с нуля.
        val income = s.book.open(new, 5_00, OpeningMoney.Income, now)
        assertEquals(listOf(RecordType.Income), income.records.map { it.type })
        assertEquals(income.otherCategory(CategoryKind.Income).second, income.records.first().categoryID)
        assertEquals(0L, income.account(new.id)?.initialBalance)
        assertEquals(5_00L, income.balance(new.id, now = now))
        // Перевод со счёта в другой валюте: общая сумма прежняя.
        val moved = s.book.open(new, 5_00, OpeningMoney.Transfer(s.cash), now)
        assertEquals(50_00L, moved.balance(s.cash, now = now))
        assertEquals(5_00L, moved.balance(new.id, now = now))
        assertEquals(before, moved.totalBalance(now = now))
        // Счёт в минусе доходом не бывает.
        val owed = s.book.open(new, -5_00, OpeningMoney.Income, now)
        assertTrue(owed.records.isEmpty())
        assertEquals(-5_00L, owed.account(new.id)?.initialBalance)
    }
}
