package com.azizov.hamyon.logic

import java.io.File
import java.time.Duration
import java.time.Instant
import java.util.UUID
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking

/** Облако в памяти. */
class MemoryCloud : CloudDrive {
    var file: ByteArray? = null
    var tag: String? = null
    val photos = HashMap<String, ByteArray>()
    var owner = "me"
    var failure: CloudProblem? = null
    var writes = 0
    var signedOut = 0
    /** Выполняется один раз прямо перед следующей записью, будто другое устройство успело раньше. */
    var beforeWrite: (suspend () -> Unit)? = null

    fun put(data: ByteArray) {
        file = data
        tag = UUID.randomUUID().toString()
    }

    override suspend fun signOut() { signedOut += 1 }

    override suspend fun account(): String {
        failure?.let { throw it }
        return owner
    }

    override suspend fun read(since: String?): CloudContent {
        val data = file ?: return CloudContent.Empty
        val now = tag ?: return CloudContent.Empty
        return if (now == since) CloudContent.Unchanged else CloudContent.Data(data, now)
    }

    override suspend fun write(data: ByteArray, replacing: String?): String {
        beforeWrite?.let { beforeWrite = null; it() }
        if (tag != replacing) throw CloudProblem.Changed
        put(data)
        writes += 1
        return tag!!
    }

    override suspend fun photo(name: String) = photos[name]
    override suspend fun putPhoto(name: String, data: ByteArray) { photos[name] = data }
    override suspend fun removePhotos(names: List<String>) { names.forEach { photos.remove(it) } }
    override suspend fun removeBook() {
        file = null
        tag = null
    }
}

class MemoryPhotos : SyncPhotos, PhotoFiles {
    private val files = HashMap<String, ByteArray>()
    override fun exists(name: String) = name in files
    override fun read(name: String) = files[name]
    override fun write(name: String, data: ByteArray) { files[name] = data }
    override fun delete(names: List<String>) { names.forEach { files.remove(it) } }
    override fun copy(name: String): String? = null
}

class TestDevice(val store: Store, val sync: CloudSync, val gate: FormGate, val photos: MemoryPhotos) {
    val problem get() = sync.state.value.problem
}

class SyncScope(private val scope: CoroutineScope) {
    fun device(drives: Map<Cloud, CloudDrive>, book: Book = DefaultData.book("TJS"), folder: File? = null): TestDevice {
        val photos = MemoryPhotos()
        val store = Store(null, book = book, photos = photos)
        val gate = FormGate()
        // Отложенная отправка в тестах не должна срабатывать сама.
        return TestDevice(store, CloudSync(store, drives, folder, scope, photos, gate, Duration.ofHours(1)), gate, photos)
    }

    /** Обмен поверх готового хранилища: со своим файлом книги. */
    fun sync(store: Store, cloud: CloudDrive, folder: File?) =
        CloudSync(store, mapOf(Cloud.ICloud to cloud), folder, scope, delayAfterEdit = Duration.ofHours(1))

    fun device(cloud: CloudDrive, book: Book = DefaultData.book("TJS"), folder: File? = null) = device(mapOf(Cloud.ICloud to cloud), book, folder)
}

fun Store.spend(amount: Minor) = save(Record(type = RecordType.Expense, amount = amount, accountID = current.accounts[0].id, date = Instant.now()))

fun syncTest(body: suspend SyncScope.() -> Unit) = runBlocking {
    val scope = CoroutineScope(coroutineContext + SupervisorJob())
    try {
        SyncScope(scope).body()
    } finally {
        scope.cancel()
    }
}
