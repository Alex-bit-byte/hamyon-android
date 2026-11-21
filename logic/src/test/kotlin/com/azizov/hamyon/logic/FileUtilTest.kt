package com.azizov.hamyon.logic

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse

class FileUtilTest {
    private fun folder(): File = java.nio.file.Files.createTempDirectory("hamyon-file").toFile()

    @Test fun writesAndReplacesWholeFile() {
        val dir = folder()
        val target = File(dir, "inbox.json")
        writeAtomically(target, "один")
        writeAtomically(target, "два, с кириллицей")
        assertEquals("два, с кириллицей", target.readText())
        assertFalse(File(dir, "inbox.json.tmp").exists())
        dir.deleteRecursively()
    }

    @Test fun failedWriteKeepsTheOldFile() {
        val dir = folder()
        val target = File(dir, "inbox.json")
        writeAtomically(target, "старое")
        // Временное имя занято папкой: запись падает, прежний файл остаётся целым.
        File(dir, "inbox.json.tmp").mkdir()
        assertFailsWith<java.io.IOException> { writeAtomically(target, "новое") }
        assertEquals("старое", target.readText())
        dir.deleteRecursively()
    }
}
