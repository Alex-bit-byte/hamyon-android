package com.azizov.hamyon.logic

import java.nio.file.Files
import java.util.Base64
import java.util.UUID
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.Test

/** Два устройства и одно облако в памяти: весь обмен без Google (все случаи CloudSyncTests.swift). */
class CloudSyncTest {
    private fun spend(amount: Minor, device: TestDevice) = device.store.spend(amount)
    private fun amounts(device: TestDevice) = device.store.current.records.map { it.amount }.sorted()

    @Test fun twoDevicesSeeEachOther() = syncTest {
        val cloud = MemoryCloud()
        val phone = device(cloud)
        val mac = device(cloud)
        spend(1_00, phone)
        phone.sync.signIn(Cloud.ICloud)
        mac.sync.signIn(Cloud.ICloud)
        assertEquals(listOf(1_00L), amounts(mac))
        spend(2_00, mac)
        spend(3_00, phone)
        mac.sync.sync()
        phone.sync.sync()
        mac.sync.sync()
        assertEquals(listOf(1_00L, 2_00L, 3_00L), amounts(phone))
        assertEquals(listOf(1_00L, 2_00L, 3_00L), amounts(mac))
        assertNull(phone.problem)
        assertNull(mac.problem)
        // Нового нет — ничего не пишется.
        val writes = cloud.writes
        phone.sync.sync()
        mac.sync.sync()
        assertEquals(writes, cloud.writes)
    }

    @Test fun aWriteThatCameSecondIsMergedAndRepeated() = syncTest {
        val cloud = MemoryCloud()
        val phone = device(cloud)
        val mac = device(cloud)
        phone.sync.signIn(Cloud.ICloud)
        mac.sync.signIn(Cloud.ICloud)
        spend(1_00, phone)
        spend(2_00, mac)
        cloud.beforeWrite = { mac.sync.sync() }
        phone.sync.sync()
        assertEquals(listOf(1_00L, 2_00L), amounts(phone))
        mac.sync.sync()
        assertEquals(listOf(1_00L, 2_00L), amounts(mac))
    }

    @Test fun offlineEditsGoOutLater() = syncTest {
        val cloud = MemoryCloud()
        val phone = device(cloud)
        val mac = device(cloud)
        phone.sync.signIn(Cloud.ICloud)
        mac.sync.signIn(Cloud.ICloud)
        cloud.failure = CloudProblem.Offline
        spend(1_00, phone)
        phone.sync.sync()
        assertEquals(SyncProblem.Failed(CloudProblem.Offline), phone.problem)
        cloud.failure = null
        phone.sync.sync()
        mac.sync.sync()
        assertEquals(listOf(1_00L), amounts(mac))
        assertNull(phone.problem)
    }

    @Test fun leavingTheAppSendsWhatWaits() = syncTest {
        val cloud = MemoryCloud()
        val phone = device(cloud)
        phone.sync.signIn(Cloud.ICloud)
        val writes = cloud.writes
        spend(1_00, phone)
        phone.sync.hurry()
        assertEquals(writes + 1, cloud.writes)
    }

    @Test fun anotherPersonsCloudIsNotTouched() = syncTest {
        val cloud = MemoryCloud()
        val phone = device(cloud)
        phone.sync.signIn(Cloud.ICloud)
        val writes = cloud.writes
        cloud.owner = "someone else"
        spend(1_00, phone)
        phone.sync.sync()
        assertTrue(!phone.sync.isOn)
        assertEquals(SyncProblem.OtherAccount, phone.problem)
        assertEquals(writes, cloud.writes)
        assertEquals(listOf(1_00L), amounts(phone))
    }

    @Test fun deletingTheCloudCopyLeavesTheDevicesAlone() = syncTest {
        val cloud = MemoryCloud()
        val phone = device(cloud)
        val mac = device(cloud)
        spend(1_00, phone)
        phone.sync.signIn(Cloud.ICloud)
        mac.sync.signIn(Cloud.ICloud)
        phone.sync.deleteCloudCopy()
        assertNull(cloud.file)
        mac.sync.sync()
        assertTrue(!mac.sync.isOn && !phone.sync.isOn)
        assertEquals(SyncProblem.DataGone, mac.problem)
        assertNull(cloud.file)
        assertEquals(listOf(1_00L), amounts(mac))
        assertEquals(listOf(1_00L), amounts(phone))
    }

    @Test fun erasingEverythingReachesTheOtherDevice() = syncTest {
        val cloud = MemoryCloud()
        val phone = device(cloud)
        val mac = device(cloud)
        spend(1_00, phone)
        phone.sync.signIn(Cloud.ICloud)
        mac.sync.signIn(Cloud.ICloud)
        phone.store.eraseAll()
        phone.sync.sync()
        mac.sync.sync()
        assertTrue(!mac.store.current.isSetUp && mac.store.current.records.isEmpty())
        // Начать заново на одном — оба приходят к той же новой книге.
        phone.store.setUp("USD")
        phone.sync.sync()
        mac.sync.sync()
        assertTrue(mac.store.current.isSetUp && mac.store.current.baseCurrency == "USD")
    }

    @Test fun erasingWithSyncOffDoesNotEmptyTheCloudLater() = syncTest {
        val cloud = MemoryCloud()
        val phone = device(cloud)
        spend(1_00, phone)
        phone.sync.signIn(Cloud.ICloud)
        phone.sync.signOut()
        phone.store.eraseAll()
        phone.store.setUp("TJS")
        phone.sync.signIn(Cloud.ICloud)
        assertEquals(listOf(1_00L), amounts(phone))
    }

    @Test fun aBookFromANewerVersionIsLeftAlone() = syncTest {
        val cloud = MemoryCloud()
        val phone = device(cloud)
        spend(1_00, phone)
        cloud.put(CloudSync.pack(DefaultData.book("TJS").copy(version = Book.CURRENT_VERSION + 1)))
        phone.sync.signIn(Cloud.ICloud)
        assertEquals(SyncProblem.NewerVersion, phone.problem)
        assertEquals(0, cloud.writes)
        assertEquals(listOf(1_00L), amounts(phone))
    }

    @Test fun anOpenFormHoldsTheMerge() = syncTest {
        val cloud = MemoryCloud()
        val phone = device(cloud)
        val mac = device(cloud)
        phone.sync.signIn(Cloud.ICloud)
        mac.sync.signIn(Cloud.ICloud)
        spend(1_00, phone)
        phone.sync.sync()
        val form = UUID.randomUUID()
        mac.gate.opened(form)
        mac.sync.sync()
        assertTrue(amounts(mac).isEmpty())
        mac.gate.closed(form)
        mac.sync.sync()
        assertEquals(listOf(1_00L), amounts(mac))
    }

    @Test fun theMemorySurvivesARelaunch() = syncTest {
        val folder = Files.createTempDirectory("sync").toFile()
        try {
            val cloud = MemoryCloud()
            val phone = device(cloud, folder = folder)
            val mac = device(cloud)
            spend(1_00, phone)
            spend(2_00, phone)
            phone.sync.signIn(Cloud.ICloud)
            mac.sync.signIn(Cloud.ICloud)
            // Без связи: одна сторона удаляет, другая добавляет; первая тем временем запущена заново.
            phone.store.deleteRecord(phone.store.current.records[0].id)
            val again = device(cloud, book = BookJson.decodeForStore(BookJson.encode(phone.store.current)), folder = folder)
            spend(3_00, mac)
            mac.sync.sync()
            assertTrue(again.sync.isOn, "вход помнится")
            again.sync.sync()
            assertEquals(listOf(2_00L, 3_00L), amounts(again))
            mac.sync.sync()
            assertEquals(listOf(2_00L, 3_00L), amounts(mac))
        } finally {
            folder.deleteRecursively()
        }
    }

    @Test fun photosTravelWithTheRecords() = syncTest {
        val cloud = MemoryCloud()
        val phone = device(cloud)
        val mac = device(cloud)
        phone.photos.write("a.jpg", "receipt".toByteArray())
        val record = Record(type = RecordType.Expense, amount = 1_00, accountID = phone.store.current.accounts[0].id, date = java.time.Instant.now(), photos = listOf("a.jpg"))
        phone.store.save(record)
        phone.sync.signIn(Cloud.ICloud)
        mac.sync.signIn(Cloud.ICloud)
        assertTrue(mac.photos.exists("a.jpg"))
        mac.store.deleteRecord(record.id)
        mac.sync.sync()
        assertTrue(cloud.photos.isEmpty())
        phone.sync.sync()
        assertTrue(phone.store.current.records.isEmpty())
        assertTrue(!phone.photos.exists("a.jpg"))
    }

    /** Диск полон на втором устройстве: после перезапуска его старая книга не должна отменить сделанное первым. */
    @Test fun whatCouldNotBeSavedIsNotRemembered() = syncTest {
        val folder = Files.createTempDirectory("sync").toFile()
        try {
            val cloud = MemoryCloud()
            val first = device(cloud)
            first.sync.signIn(Cloud.ICloud)
            val old = first.store.current
            val memory = java.io.File(folder, "Sync")
            // На месте папки файла лежит файл: записать книгу нельзя.
            val blocker = java.io.File(folder, "data").apply { writeText("") }
            val second = Store(java.io.File(blocker, "hamyon.json"), book = old)
            val secondSync = sync(second, cloud, memory)
            secondSync.signIn(Cloud.ICloud)
            first.store.spend(5_00)
            first.sync.sync()
            second.update { book -> book.copy(accounts = book.accounts.map { it.copy(name = "Кошелёк") }) }
            secondSync.sync()
            assertEquals(SyncProblem.NotSaved, secondSync.state.value.problem)

            val again = Store(null, book = old)
            val againSync = sync(again, cloud, memory)
            // Вход помнится в той же папке, что и общая книга.
            assertEquals(Cloud.ICloud, againSync.state.value.current)
            againSync.sync()
            assertEquals(listOf(5_00L), again.current.records.map { it.amount })
            first.sync.sync()
            assertEquals(listOf(5_00L), amounts(first))
        } finally {
            folder.deleteRecursively()
        }
    }

    /** Вход мог остаться от прежней установки: спрашивать надо заново, а не брать старый аккаунт. */
    @Test fun signingInStartsAnew() = syncTest {
        val cloud = MemoryCloud()
        val phone = device(cloud)
        phone.sync.signIn(Cloud.ICloud)
        assertEquals(1, cloud.signedOut)
        assertEquals(Cloud.ICloud, phone.sync.state.value.current)
    }

    @Test fun anUntouchedBookIsKnownInAnyLanguage() {
        val before = Language.current
        try {
            Language.current = AppLanguage.En
            val english = DefaultData.book("TJS")
            Language.current = AppLanguage.Ru
            assertTrue(english.isUntouched)
            val book = DefaultData.book("TJS")
            assertTrue(book.isUntouched)
            assertTrue(!book.copy(categories = book.categories.mapIndexed { i, c -> if (i == 0) c.copy(name = "Моё") else c }).isUntouched)
        } finally {
            Language.current = before
        }
    }

    /** День показа — не правка: в облако из-за него ничего не уходит. */
    @Test fun aNewDayWritesNothing() = syncTest {
        val cloud = MemoryCloud()
        val phone = device(cloud)
        phone.sync.signIn(Cloud.ICloud)
        val writes = cloud.writes
        assertTrue(phone.store.dayChanged())
        phone.sync.sync()
        assertEquals(writes, cloud.writes)
        phone.store.spend(1_00)
        phone.sync.sync()
        assertEquals(writes + 1, cloud.writes)
        assertNull(phone.problem)
    }

    // MARK: Совместимость сжатия с iPhone

    /** Эталон сделан на macOS: `NSData.compressed(using: .zlib)` от текста книги. */
    private val fromSwift = "jVLLTuMwFP0V5HU8SsMUTbObUpCYbcNmEAvXvhQLx45sh6FCXbOYbxi+ASSQkEYz32D+iHuTlHaDxFEWvi/7nHNzy67BB+0sK4uMLUSAw9Z7sHLFSlb9mLOMyT6hIbDy7JZJp+C95kXEYLTO3vOn89k2n3+ZjDNWO6UvNCisFnlxwEcFLybVKC9z+n6y9XnGhJSutbF/QlPraAAvEHwfwb8i+HgH+JIVNT2b/qSH9De9vN6lf6+/0zNWrrSle6QIl1sVW1na6qiFmQojrOzIErDRGedZiSe4kaZVoI69q+dRELkLYQIgWy8v9TUpGhLOK6AhkiJR+9L53i+MPUgs7yj7PoBPEfwQwWcIfrQDJBhXDSmDmwZsAEyImixi5ZhoDoadzD5vleqWst3BtyqflPv9DtBI11XTfXpMz+lpL/3/6IDNjVgBdePRiAWYk9kgFgs12Fj13AfvA5rXBooNCI+2kU3d3DAVoW4MshvCRauWEDc34n4sWU3B0onNjILFpuWX3vTjH9yts8JdK4YlHeYQTxtWRt/C+g0="

    @Test fun whatIPhoneCompressedIsRead() = syncTest {
        val book = CloudSync.unpack(Base64.getDecoder().decode(fromSwift))
        assertEquals(listOf(500L), book.records.map { it.amount })
        assertEquals("Обед обед обед обед", book.records[0].note)
        assertEquals("Наличные", book.accounts[0].name)
    }

    @Test fun packedBookIsRawDeflate() = syncTest {
        val data = "hamyon ".repeat(100_000).toByteArray()
        val packed = CloudSync.deflate(data)
        // У потока zlib первый байт 0x78; у Apple заголовка нет.
        assertTrue(packed[0] != 0x78.toByte())
        assertContentEquals(data, CloudSync.inflate(packed))
    }
}
