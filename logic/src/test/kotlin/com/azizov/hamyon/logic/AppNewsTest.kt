package com.azizov.hamyon.logic

import kotlin.test.Test
import kotlin.test.assertEquals

class AppNewsTest {
    private val releases = listOf("1.11", "1.10.1", "1.9.2")

    @Test
    fun tellsOnlyWhatCameAfterTheLastVersion() {
        assertEquals(listOf("1.10.1"), AppNews.since("1.9.2", "1.10.1", releases))
        assertEquals(emptyList(), AppNews.since("1.10.1", "1.10.1", releases))
        // Пропущенные версии собираются вместе, а 1.10 новее 1.9.
        assertEquals(listOf("1.11", "1.10.1"), AppNews.since("1.9.9", "1.11.0", releases))
        // До появления окна номер не запоминался; версия новее установленной ещё не вышла.
        assertEquals(listOf("1.10.1", "1.9.2"), AppNews.since("", "1.10.1", releases))
        assertEquals(emptyList(), AppNews.since("1.9", "dev", releases))
    }
}
