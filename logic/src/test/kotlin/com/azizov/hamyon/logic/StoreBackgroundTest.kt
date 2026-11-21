package com.azizov.hamyon.logic

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class StoreBackgroundTest {
    @Test fun manyQuickEditsEndUpInTheFileAfterFlush() {
        val s = sample()
        val dir = java.nio.file.Files.createTempDirectory("hamyon-store").toFile()
        val file = File(dir, "hamyon.json")
        val store = Store(file, s.book, background = true)
        for (i in 1..200) store.save(Record(type = RecordType.Expense, amount = i * 100L, accountID = s.cash, categoryID = s.food, date = date("2026-11-10")))
        store.flush()
        // Файл содержит последнее состояние целиком, временного файла не осталось.
        val reopened = Store(file)
        assertEquals(200, reopened.current.records.size)
        assertEquals(store.current, reopened.current)
        assertFalse(File(dir, "hamyon.json.tmp").exists())
        dir.deleteRecursively()
    }

    @Test fun snapshotCopiesTheLatestFileNotAnOldOne() {
        val s = sample()
        val dir = java.nio.file.Files.createTempDirectory("hamyon-store").toFile()
        val file = File(dir, "hamyon.json")
        val store = Store(file, s.book, background = true)
        store.save(Record(type = RecordType.Expense, amount = 5_00, accountID = s.cash, categoryID = s.food, date = date("2026-11-10")))
        // Копия делается сразу после правки: до записи в фоне файл мог быть старым.
        val snapshot = assertNotNullFile(store.makeSnapshot(daily = false))
        assertEquals(1, Store(snapshot).current.records.size)
        dir.deleteRecursively()
    }

    private fun assertNotNullFile(file: File?): File {
        assertTrue(file != null && file.exists())
        return file!!
    }
}
