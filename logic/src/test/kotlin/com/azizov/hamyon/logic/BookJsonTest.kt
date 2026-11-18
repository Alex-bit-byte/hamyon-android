package com.azizov.hamyon.logic

import java.io.File
import java.math.BigDecimal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Файл на год с iPhone (reference/test-data) должен открываться, а после записи читаться так же. */
class BookJsonTest {
    private val file = File("../reference/test-data/Hamyon-тестовые-данные-год.json")

    @Test fun openAYearOfDataFromTheIPhone() {
        val book = BookJson.decode(file.readText())
        assertEquals(2, book.version)
        assertEquals("TJS", book.baseCurrency)
        assertEquals(7, book.accounts.size)
        assertEquals(1071, book.records.size)
        assertEquals(47, book.categories.size)
        assertEquals(2, book.loans?.size)
        assertEquals(BigDecimal("10.95"), book.currencies.first { it.code == "USD" }.rate)
        assertEquals(18, book.loans!!.first().annualRate.toInt())
    }

    @Test fun writeAndReadBackGivesTheSameBook() {
        val book = BookJson.decode(file.readText())
        val again = BookJson.decode(BookJson.encode(book))
        assertEquals(book, again)
    }

    @Test fun idsAreWrittenInCapitalsLikeOnTheIPhone() {
        val text = BookJson.encode(BookJson.decode(file.readText()))
        assertTrue("\"A3D71ADA-8FAC-43BF-B49C-569553750EBF\"" in text)
        assertTrue("\"2025-11-13T14:34:00Z\"" in text)
    }
}
