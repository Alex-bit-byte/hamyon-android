package com.azizov.hamyon.logic

import java.math.BigDecimal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Перенесено из MoneyTests на iPhone (reference/ios-tests/HamyonTests.swift). */
class MoneyTest {
    @Test fun parsesCommonInput() {
        assertEquals(150000L, Money.parse("1500"))
        assertEquals(150050L, Money.parse("1 500,5"))
        assertEquals(150005L, Money.parse("1500.05"))
        assertEquals(10L, Money.parse("0,1"))
        assertNull(Money.parse(""))
        assertNull(Money.parse("-5"))
        assertNull(Money.parse("1,234"))
        assertNull(Money.parse("12a"))
        assertNull(Money.parse("1.2.3"))
    }

    @Test fun sanitizeKeepsOnlyAnAmount() {
        assertEquals("123", Money.sanitize("12a3б"))
        assertEquals("1500,55", Money.sanitize("1 500.555"))
        assertEquals("0,5", Money.sanitize(",5"))
        assertEquals("1,23", Money.sanitize("1,2,3"))
        assertEquals("10,951234", Money.sanitize("10.951234", decimals = 6))
        assertEquals("", Money.sanitize("abc"))
        assertEquals(78_90L, Money.parse(Money.sanitize("7 8,9x")))
    }

    @Test fun editableRoundTrips() {
        for (value in listOf(1L, 10L, 99L, 100L, 150050L, 150005L, 123456789L)) {
            assertEquals(value, Money.parse(Money.editable(value)))
        }
        assertEquals("", Money.editable(0))
        assertEquals("-1500,5", Money.editable(-150050))
    }

    @Test fun roundsHalfAwayFromZero() {
        assertEquals(1L, Money.minor(BigDecimal("0.005")))
        assertEquals(-1L, Money.minor(BigDecimal("-0.005")))
        assertEquals(1095L, Money.minor(BigDecimal("10.95")))
    }
}
