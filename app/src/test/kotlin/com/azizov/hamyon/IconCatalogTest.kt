package com.azizov.hamyon

import com.azizov.hamyon.logic.CategoryIcons
import com.azizov.hamyon.logic.DefaultData
import com.azizov.hamyon.ui.format.IconCatalog
import com.azizov.hamyon.ui.format.iconGroupTitle
import com.azizov.hamyon.ui.format.iconTitle
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull

class IconCatalogTest {
    private val symbols = CategoryIcons.groups.flatMap { group -> group.icons.map { it.symbol } }

    @Test fun everyNameHasItsOwnGlyph() {
        val names = symbols + DefaultData.categories().map { it.icon }
        for (name in names) assertNotNull(IconCatalog.find(name), name)
        // Разные имена каталога не должны рисоваться одним и тем же.
        assertEquals(symbols.size, symbols.map { IconCatalog.vector(it).name }.toSet().size)
    }

    @Test fun everyIconAndGroupHasATitle() {
        for (name in symbols) assertNotEquals(R.string.category_icon, iconTitle(name), name)
        for (group in CategoryIcons.groups) assertNotEquals(R.string.category_icon, iconGroupTitle(group.title), group.title)
    }
}
