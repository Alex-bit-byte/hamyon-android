package com.azizov.hamyon.logic

import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PlayOffersTest {
    private val price = PricePhase(1_990_000, "P1Y", 0)
    private val free = PricePhase(0, "P1M", 1)

    @Test fun onlyOneFreeMonthIsAnnounced() {
        assertTrue(PlayOffers.isFreeMonth(listOf(free, price)))
        assertFalse(PlayOffers.isFreeMonth(listOf(price)))
        assertFalse(PlayOffers.isFreeMonth(listOf(free.copy(period = "P1W"), price)))
        assertFalse(PlayOffers.isFreeMonth(listOf(free.copy(cycles = 2), price)))
        assertFalse(PlayOffers.isFreeMonth(listOf(free.copy(micros = 990_000), price)))
        assertFalse(PlayOffers.isFreeMonth(emptyList()))
    }

    @Test fun theFreeMonthComesFirstThenTheUsualPrice() {
        val usual = listOf(price)
        val trial = listOf(free, price)
        val discount = listOf(free.copy(micros = 500_000), price)
        assertEquals(trial, PlayOffers.choose(listOf(usual, discount, trial)) { it })
        // Бесплатный месяц уже использован: Play его не присылает, остаётся обычная цена, а не необъявленная скидка.
        assertEquals(usual, PlayOffers.choose(listOf(discount, usual)) { it })
        assertNull(PlayOffers.choose(emptyList<List<PricePhase>>()) { it })
    }
}
