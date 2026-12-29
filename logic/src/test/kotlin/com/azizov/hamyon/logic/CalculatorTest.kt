package com.azizov.hamyon.logic

import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.Test

class CalculatorTest {
    private fun type(vararg keys: String) = keys.fold("") { text, key -> Calculator.press(text, key) }
    private fun type(text: String) = type(*text.map { it.toString() }.toTypedArray())

    @Test fun multiplicationGoesFirst() = assertEquals(193000L, Calculator.value(type("1250+340×2")))

    @Test fun moneyIsExactAndRounded() {
        assertEquals(30L, Calculator.value(type("0,1+0,2")))
        assertEquals(3333L, Calculator.value(type("100÷3")))
        assertEquals(6667L, Calculator.value(type("200÷3")))
    }

    @Test fun percentOfRunningSum() {
        assertEquals(90000L, Calculator.value(type("1000−10%")))
        assertEquals(110000L, Calculator.value(type("1000+10%")))
        assertEquals(5000L, Calculator.value(type("200×25%")))
        assertEquals(50L, Calculator.value(type("50%")))
    }

    @Test fun unfinishedAndBadInput() {
        assertEquals(1200L, Calculator.value(type("12+")))
        assertNull(Calculator.value(""))
        assertNull(Calculator.value(type("5÷0")))
        assertNull(Calculator.value("мусор"))
        assertNull(Calculator.value("1++2"))
    }

    @Test fun keys() {
        assertEquals("", type("+"))
        assertEquals("12×", type("12+×"))
        assertEquals("0,", type(","))
        assertEquals("1,25", type("1,2,5"))
        assertEquals("1,25", type("1,259"))
        assertEquals("5", type("05"))
        assertEquals("0", type("00"))
        assertEquals("100", type("1", "00"))
        assertEquals("12", Calculator.press("12+", "⌫"))
        assertEquals("", Calculator.press("12+3", "C"))
    }

    @Test fun equalsKeepsResultForNextStep() {
        assertEquals("1930", Calculator.press(type("1250+340×2"), "="))
        assertEquals("−5,5", Calculator.press(type("4,5−10"), "="))
        assertEquals(-450L, Calculator.value("−5,5+1"))
        assertEquals("5÷0", Calculator.press("5÷0", "="))
    }

    @Test fun tooBigIsRefused() {
        val max = "9".repeat(12)
        assertEquals(max, type(max + "9"))
        assertNull(Calculator.value("$max×$max"))
    }

    @Test fun grouping() = assertEquals("1 250 + 340,5 × 2 000", Calculator.pretty("1250+340,5×2000"))

    @Test
    fun recordAmount() {
        val typed = listOf("1", "2", "5", "0", "+", "3", "4", "0", "×", "2").fold("") { text, key -> Calculator.press(text, key) }
        kotlin.test.assertEquals("1930", Calculator.amountForRecord(typed))
        kotlin.test.assertNull(Calculator.amountForRecord(""))
        kotlin.test.assertNull(Calculator.amountForRecord("−5"))
    }
}
