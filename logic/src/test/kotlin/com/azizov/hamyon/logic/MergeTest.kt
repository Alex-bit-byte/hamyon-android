package com.azizov.hamyon.logic

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MergeTest {
    private val now = date("2026-11-20")

    private fun rec(s: Sample, amount: Long, modified: String? = null, id: Id = java.util.UUID.randomUUID()) =
        Record(id = id, type = RecordType.Expense, amount = amount, accountID = s.cash, date = date("2026-11-01"), modified = modified?.let { date(it) })

    @Test fun differentRecordsOnTwoDevicesAreBothKept() {
        val s = sample()
        val a = s.book.copy(records = listOf(rec(s, 1_00, "2026-11-02")))
        val b = s.book.copy(records = listOf(rec(s, 2_00, "2026-11-03")))
        assertEquals(2, mergeBooks(a, b, now).records.size)
    }

    @Test fun theLaterEditWins() {
        val s = sample()
        val id = java.util.UUID.randomUUID()
        val a = s.book.copy(records = listOf(rec(s, 1_00, "2026-11-02", id)))
        val b = s.book.copy(records = listOf(rec(s, 9_00, "2026-11-05", id)))
        assertEquals(9_00L, mergeBooks(a, b, now).records.single().amount)
        assertEquals(9_00L, mergeBooks(b, a, now).records.single().amount)
    }

    @Test fun aDeletionBeatsAnOlderEditButNotANewerOne() {
        val s = sample()
        val id = java.util.UUID.randomUUID()
        val withRecord = s.book.copy(records = listOf(rec(s, 1_00, "2026-11-02", id)))
        val deleted = s.book.copy(deleted = listOf(Tombstone("record", id.track(), date("2026-11-04"))))
        assertTrue(mergeBooks(withRecord, deleted, now).records.isEmpty())
        // Запись изменена после удаления: объект создан заново, он остаётся, а след пропадает.
        val newer = s.book.copy(records = listOf(rec(s, 5_00, "2026-11-10", id)))
        val merged = mergeBooks(newer, deleted, now)
        assertEquals(1, merged.records.size)
        assertNull(merged.deleted)
    }

    @Test fun aFullWipeRemovesWhatWasChangedBeforeIt() {
        val s = sample()
        val old = s.book.copy(records = listOf(rec(s, 1_00, "2026-11-02")))
        val wiped = Book(isSetUp = false, deleted = listOf(everythingTombstone(date("2026-11-08"))))
        val merged = mergeBooks(old, wiped, now)
        assertTrue(merged.records.isEmpty())
        assertTrue(merged.accounts.isEmpty() || merged.accounts.all { (it.modified ?: java.time.Instant.EPOCH) >= date("2026-11-08") })
        val after = s.book.copy(records = listOf(rec(s, 3_00, "2026-11-12")))
        assertEquals(1, mergeBooks(after, wiped, now).records.size)
    }

    @Test fun mergingTwiceChangesNothing() {
        val s = sample()
        val a = s.book.copy(records = listOf(rec(s, 1_00, "2026-11-02")))
        val b = s.book.copy(records = listOf(rec(s, 2_00, "2026-11-03")))
        val once = mergeBooks(a, b, now)
        assertEquals(once, mergeBooks(once, b, now))
        assertEquals(once, mergeBooks(a, once, now))
    }

    @Test fun anUnsetLocalBookTakesTheCloudOne() {
        val s = sample()
        val merged = mergeBooks(Book(), s.book, now)
        assertTrue(merged.isSetUp)
        assertEquals(s.book.accounts.size, merged.accounts.size)
    }

    @Test fun editMadeWhileSyncWasRunningIsKept() {
        val s = sample()
        val store = Store(null, s.book)
        val remoteRecord = Record(type = RecordType.Expense, amount = 5_00, accountID = s.cash, categoryID = s.food, date = date("2026-11-10"), modified = date("2026-11-10"))
        val remote = s.book.copy(records = listOf(remoteRecord))
        // Синхронизация начала работу с этой копией книги...
        val copyTakenAtStart = store.current
        // ...а пока шла сеть, человек добавил запись.
        val typed = Record(type = RecordType.Expense, amount = 7_00, accountID = s.cash, categoryID = s.food, date = date("2026-11-11"))
        store.save(typed)
        assertFalse(copyTakenAtStart.records.any { it.id == typed.id })
        val merged = store.mergeRemote(remote)
        // Новая запись не потерялась, а запись из облака добавилась.
        assertTrue(store.current.records.any { it.id == typed.id })
        assertTrue(store.current.records.any { it.id == remoteRecord.id })
        assertEquals(merged, store.current)
    }
}
