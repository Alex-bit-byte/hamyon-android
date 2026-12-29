package com.azizov.hamyon.logic

import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CategoryIconsTest {
    private val symbols = CategoryIcons.groups.flatMap { group -> group.icons.map { it.symbol } }

    @Test fun everyIconExistsOnce() {
        assertEquals(330, symbols.size)
        assertEquals(symbols.size, symbols.toSet().size)
    }

    @Test fun startingIconsCanBePicked() {
        for (category in DefaultData.categories()) assertTrue(category.icon in symbols, category.name)
    }

    @Test fun nameGivesIcon() {
        val cases = listOf(
            "Животные" to "pawprint.fill", "Корм для кота" to "pawprint.fill", "Пёсик" to "dog.fill", "Газ" to "flame.fill",
            "Газета" to "newspaper.fill", "Садик" to "figure.and.child.holdinghands", "Стоматолог" to "mouth.fill",
            "Страховка машины" to "shield.fill",
        )
        for ((name, icon) in cases) {
            assertEquals(icon, CategoryIcons.best(name, AppLanguage.Ru), name)
            assertEquals(icon, CategoryIcons.suggest(name, language = AppLanguage.Ru).firstOrNull(), name)
        }
    }

    @Test fun unfinishedWordOnlyOffers() {
        assertTrue("pawprint.fill" in CategoryIcons.suggest("жив", language = AppLanguage.Ru))
        assertNull(CategoryIcons.best("жив", AppLanguage.Ru))
        // «Котлеты» — не кот, и для незнакомого слова ничего не выдумывается.
        assertFalse("cat.fill" in CategoryIcons.suggest("Котлеты", language = AppLanguage.Ru))
        assertTrue(CategoryIcons.suggest("  ", language = AppLanguage.Ru).isEmpty())
        assertNull(CategoryIcons.best("Ъыъ", AppLanguage.Ru))
    }

    @Test fun englishWordsOnlyInEnglish() {
        assertEquals("airplane", CategoryIcons.best("travel", AppLanguage.En))
        assertNull(CategoryIcons.best("travel", AppLanguage.Ru))
        assertEquals("flame.fill", CategoryIcons.best("Газ", AppLanguage.En))
    }
}
