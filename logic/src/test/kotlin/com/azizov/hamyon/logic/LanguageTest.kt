package com.azizov.hamyon.logic

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** Язык один на всё приложение: каждый тест возвращает русский. */
class LanguageTest {
    private fun <T> speaking(language: AppLanguage, check: () -> T): T {
        val before = Language.current
        Language.current = language
        try {
            return check()
        } finally {
            Language.current = before
        }
    }

    @Test
    fun startingCategoriesAreTheSameInEveryLanguage() {
        val russian = DefaultData.book("TJS")
        speaking(AppLanguage.En) {
            val english = DefaultData.book("TJS")
            assertEquals(russian.categories.map { it.id }, english.categories.map { it.id })
            assertFalse(english.categories.any { category -> category.name.any { it.lowercaseChar() in 'а'..'я' } })
            assertEquals(russian.debtsCategoryID(CategoryKind.Expense), english.debtsCategoryID(CategoryKind.Expense))
        }
    }

    @Test
    fun onlyUntouchedNamesFollowTheLanguage() {
        val start = DefaultData.book("TJS")
        var book = start.copy(categories = start.categories.mapIndexed { i, c -> if (i == 1) c.copy(name = "Моё") else c })
        val mine = book.categories[1].id
        val other = book.categories[0].id
        speaking(AppLanguage.En) {
            book = book.translateStartingNames()
            assertEquals("Моё", book.category(mine)?.name)
            assertEquals("Groceries", book.category(other)?.name)
            assertEquals("Cash", book.accounts[0].name)
        }
        book = book.translateStartingNames()
        assertEquals("Продукты", book.category(other)?.name)
        assertEquals("Наличные", book.accounts[0].name)
    }

    @Test
    fun notesOfTheAppAreKnownInEveryLanguage() {
        val russian = extraPaymentNote
        speaking(AppLanguage.En) {
            assertNotEquals(russian, extraPaymentNote)
            assertTrue(isExtraPayment("$russian: Ипотека"))
        }
        assertFalse(isExtraPayment("Обед"))
    }
}
