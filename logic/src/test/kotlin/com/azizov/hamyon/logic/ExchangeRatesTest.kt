package com.azizov.hamyon.logic

import java.math.BigDecimal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class ExchangeRatesTest {
    private val json = """{"date":"2026-11-20","usd":{"tjs":9.2,"cny":6.6,"rub":82.0,"usd":1,"eur":0.91,"broken":-1}}"""

    @Test fun parsesTheSourceFile() {
        val r = assertNotNull(ExchangeRates.parse(json))
        assertEquals("2026-11-20", r.date)
        assertEquals(setOf("TJS", "CNY", "RUB", "USD", "EUR"), r.codes)
        assertNull(ExchangeRates.parse("не json"))
        assertNull(ExchangeRates.parse("""{"date":"x"}"""))
    }

    @Test fun rateBetweenAnyPair() {
        val r = assertNotNull(ExchangeRates.parse(json))
        // Основная TJS: один юань стоит 9,2 / 6,6 сомони.
        assertEquals(BigDecimal("1.3939394"), r.rate("CNY", "TJS"))
        assertEquals(BigDecimal("9.2"), r.rate("USD", "TJS"))
        // Основная RUB: один сомони стоит 82 / 9,2 рубля.
        assertEquals(BigDecimal("8.9130435"), r.rate("TJS", "RUB"))
        assertEquals(BigDecimal("1"), r.rate("rub", "RUB"))
        assertNull(r.rate("XYZ", "TJS"))
        assertNull(r.rate("CNY", "XYZ"))
    }

    @Test fun storeTakesNewRatesAndKeepsUnknownOnes() {
        val s = sample()
        val store = Store(null, s.book.copy(currencies = s.book.currencies + Currency("XYZ", BigDecimal("2"))))
        val r = assertNotNull(ExchangeRates.parse(json))
        val result = store.applyRates(r)
        assertEquals(listOf("USD"), result.updated)
        assertEquals(listOf("XYZ"), result.missing)
        assertEquals(BigDecimal("9.2"), store.current.rate("USD"))
        assertEquals(BigDecimal("2"), store.current.rate("XYZ"))
        // Новая валюта по коду добавляется вместе с курсом.
        val added = store.applyRates(r, listOf("CNY"))
        assertEquals(listOf("CNY"), added.updated)
        assertEquals(BigDecimal("1.3939394"), store.current.rate("CNY"))
    }

    @Test fun cheapCurrenciesKeepTheirPrecision() {
        // 1 VND = 1 / 25300 USD = 0.000039525692: шесть знаков после запятой дали бы 0.000040 (ошибка 1,2 %).
        val r = assertNotNull(ExchangeRates.parse("""{"date":"2026-11-20","usd":{"usd":1,"vnd":25300,"tjs":9.2}}"""))
        val rate = assertNotNull(r.rate("VND", "USD"))
        assertEquals(BigDecimal("0.000039525692"), rate)
        // Миллион донгов в долларах: 39,53 USD (3953 цента); с шестью знаками было бы ровно 40,00.
        val inUsd = Money.minor(Money.decimal(1_000_000_00L).multiply(rate))
        assertEquals(39_53L, inUsd)
    }
}
