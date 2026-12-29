package com.azizov.hamyon.logic

import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ShoppingTest {
    private val list = ShoppingList(name = "Продукты").adding("Молоко").adding("Хлеб")

    @Test
    fun sameNameIsNotAddedTwiceAndBoughtComesBack() {
        val bought = list.toggled(list.items[0].id)
        assertEquals(2, bought.adding(" молоко ").items.size)
        assertTrue(bought.adding("молоко").items.none { it.done })
    }

    @Test
    fun totalCountsOnlyBoughtAndNamesStayInHistory() {
        val priced = list.copy(items = list.items.map { it.copy(price = 500) })
        val bought = priced.toggled(priced.items[0].id)
        assertEquals(500L, bought.doneTotal)
        val left = bought.recorded()
        assertEquals(listOf("Хлеб"), left.items.map { it.name })
        assertEquals(listOf("Хлеб", "Молоко"), left.history)
    }

    @Test
    fun priceIsRememberedForTheNextTime() {
        val priced = list.changing(list.items[0].copy(price = 700))
        val next = priced.toggled(priced.items[0].id).recorded().adding("молоко")
        assertEquals(700L, next.items.last().price)
    }

    @Test
    fun oftenBoughtIsOfferedUntilKept() {
        var often = list
        repeat(3) {
            often = often.adding("Молоко")
            often = often.toggled(often.items.first { it.name == "Молоко" }.id).recorded()
        }
        assertEquals(listOf("Молоко"), often.frequent)
        val kept = often.keeping(listOf(ShoppingItem(name = "Молоко", quantity = "2 л")))
        assertTrue(kept.frequent.isEmpty())
        assertEquals("2 л", kept.addingStaples(kept.staples).items.first { it.name == "Молоко" }.quantity)
    }

    @Test
    fun listSurvivesFileAndOldFileHasNone() {
        val book = Book(shopping = listOf(list))
        assertEquals(book, BookJson.decodeForStore(BookJson.encode(book)))
        assertNull(BookJson.decodeForStore(BookJson.encode(Book())).shopping)
    }

    @Test
    fun deletedListDoesNotComeBackFromOtherDevice() {
        val before = Book(isSetUp = true, shopping = listOf(list)).track(Book(), Instant.ofEpochSecond(1_000_000))
        val after = before.copy(shopping = emptyList()).track(before, Instant.ofEpochSecond(1_000_100))
        assertTrue(Book.merged(before, after, before, Instant.ofEpochSecond(1_000_200)).shopping.isNullOrEmpty())
        // Без общей книги решает отметка об удалении.
        assertTrue(Book.merged(null, after, before, Instant.ofEpochSecond(1_000_200)).shopping.isNullOrEmpty())
        assertEquals(1, Book.merged(null, Book(), before, Instant.ofEpochSecond(1_000_200)).shopping?.size)
    }

    @Test
    fun erasedPriceIsForgotten() {
        var priced = list.changing(list.items[0].copy(price = 700))
        priced = priced.changing(list.items[0].copy(price = null))
        assertNull(priced.prices["молоко"])
    }

    @Test
    fun deletedListDoesNotComeBackAsAlive() {
        val before = Book(shopping = listOf(list)).track(Book(), Instant.ofEpochSecond(1_000_000))
        assertTrue(before.shopping?.first()?.modified != null)
        val after = before.copy(shopping = emptyList()).track(before, Instant.ofEpochSecond(1_000_100))
        assertTrue(after.deleted.orEmpty().any { it.kind == "shopping" })
    }

    @Test
    fun priceIsSharedBetweenLists() {
        val book = Book(shopping = listOf(list.changing(list.items[0].copy(price = 700)), ShoppingList(name = "Дом")))
        assertEquals(700L, book.priceOf(" Молоко "))
    }
}
