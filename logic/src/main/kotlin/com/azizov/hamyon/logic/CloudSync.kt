package com.azizov.hamyon.logic

import java.io.ByteArrayOutputStream
import java.io.File
import java.time.Duration
import java.time.Instant
import java.util.Base64
import java.util.zip.Deflater
import java.util.zip.Inflater
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Что мешает обмену; экран сам подбирает слова. */
sealed interface SyncProblem {
    data class Failed(val problem: CloudProblem) : SyncProblem
    /** Вошёл другой аккаунт: вышли, данные остались. */
    data object OtherAccount : SyncProblem
    /** Данные из облака удалили. */
    data object DataGone : SyncProblem
    /** Книга в облаке записана более новой версией. */
    data object NewerVersion : SyncProblem
    /** Книга не записалась на устройстве. */
    data object NotSaved : SyncProblem
    data class MemoryNotSaved(val reason: String) : SyncProblem
}

data class SyncState(
    /** Облака, которые можно предложить. */
    val clouds: List<Cloud> = emptyList(),
    /** Облако, в которое вошли; null — пока никто не вошёл и данные только здесь. */
    val current: Cloud? = null,
    /** Облако, чья страница входа открыта. */
    val signingIn: Cloud? = null,
    val isWorking: Boolean = false,
    val problem: SyncProblem? = null,
    /** Облако отпустило человека: ничего не движется, пока он не войдёт снова. */
    val needsSignIn: Boolean = false,
    val person: CloudPerson? = null,
    val lastExchange: Instant? = null,
) {
    val isOn: Boolean get() = current != null
}

private class NotSavedException : Exception()

/**
 * Держит книгу одинаковой на всех устройствах человека через его облако (перенос CloudSync.swift).
 *
 * Один обмен: прочитать облако, слить новое с книгой здесь (`Book.merged`), записать итог обратно.
 * Если другое устройство успело записать, запись отвергается и обмен начинается заново.
 * Всё вызывается из одного потока — того, что у `scope` (в приложении главный).
 *
 * `folder` null держит память только пока приложение работает (тесты).
 */
class CloudSync(
    private val store: Store,
    private val drives: Map<Cloud, CloudDrive>,
    private val folder: File?,
    private val scope: CoroutineScope,
    private val photos: SyncPhotos? = null,
    private val gate: FormGate = FormGate(),
    /** Сколько ждать после правки: несколько подряд уходят вместе. */
    private val delayAfterEdit: Duration = Duration.ofSeconds(3),
) {
    /** Что устройство помнит об облаке между запусками. */
    @Serializable
    private data class Memory(
        val account: String? = null,
        val tag: String? = null,
        /** Файл с этой меткой в Base64: то общее, что было у обеих сторон, основа следующего слияния. */
        val file: String? = null,
        /** Фото, о которых известно, что они в облаке. */
        val photos: Set<String> = emptySet(),
        val date: Long? = null,
    )

    private val status = MutableStateFlow(SyncState())
    val state: StateFlow<SyncState> = status.asStateFlow()

    /** У каждого облака своя память: возвращаясь, продолжают с того же места. */
    private val memories = HashMap<Cloud, Memory>()
    /** Книга, какой она сошлась с облаком; null, когда это надо выяснить. */
    private val settled = HashMap<Cloud, Book>()
    private var pending: Job? = null
    private var work: Job? = null
    private var again = false
    private var adopting = false
    /** Фото, которых в облаке не нашлось, и когда спрашивали. */
    private val absentPhotos = HashMap<String, Instant>()

    private val current: Cloud? get() = status.value.current
    val isOn: Boolean get() = current != null

    init {
        for (cloud in drives.keys) {
            val file = memoryFile(cloud) ?: continue
            if (file.exists()) runCatching { json.decodeFromString(Memory.serializer(), file.readText()) }.onSuccess { memories[cloud] = it }
        }
        val saved = currentFile?.takeIf { it.exists() }?.readText()
        val chosen = drives.keys.firstOrNull { it.raw == saved }
        status.value = SyncState(clouds = Cloud.entries.filter { it in drives }, current = chosen, lastExchange = chosen?.let(::exchangedAt))
        store.onEdit = ::bookChanged
        gate.onAllClosed = { if (isOn && again) scope.launch { sync() } }
        if (chosen != null) scope.launch {
            val found = drives.getValue(chosen).person()
            if (current == chosen) status.update { it.copy(person = found) }
        }
    }

    // MARK: Вход и выход

    /** Входит в одно из облаков; с этого момента оно единственное. */
    suspend fun signIn(cloud: Cloud, ui: SignInUi? = null) {
        val drive = drives[cloud] ?: return
        if (current != null || status.value.signingIn != null) return
        status.update { it.copy(problem = null, signingIn = cloud) }
        try {
            // Вход, оставшийся от прежней установки, был бы принят без вопроса.
            drive.signOut()
            drive.signIn(ui)
            // Другой аккаунт выбрали нарочно: книги складываются как при первом обмене.
            val account = drive.account()
            memories[cloud]?.account?.let { if (it != account) forget(cloud) }
            val person = drive.person()
            status.update { it.copy(person = person, signingIn = null) }
        } catch (e: Exception) {
            drive.signOut()
            val problem = if (e == CloudProblem.Cancelled || e is CancellationException) null else problem(e)
            status.update { it.copy(signingIn = null, problem = problem) }
            if (e is CancellationException) throw e
            return
        }
        setCurrent(cloud)
        sync()
    }

    /** Облако больше не принимает аккаунт: человек подтверждает его ещё раз. */
    suspend fun signInAgain(ui: SignInUi? = null) {
        val cloud = current ?: return
        val drive = drives[cloud] ?: return
        if (status.value.signingIn != null) return
        status.update { it.copy(signingIn = cloud) }
        try {
            drive.signOut()
            drive.signIn(ui)
            val person = drive.person()
            status.update { it.copy(person = person ?: it.person, signingIn = null) }
        } catch (e: Exception) {
            status.update { it.copy(signingIn = null) }
            if (e is CancellationException) throw e
            if (e != CloudProblem.Cancelled) {
                report(e, cloud)
                status.update { it.copy(needsSignIn = true) }
            }
            return
        }
        sync()
    }

    /** Забывает аккаунт здесь. Данные остаются и тут, и в облаке; общее помнится, и повторный вход ничего не теряет. */
    suspend fun signOut() {
        val cloud = current ?: return
        pending?.cancel()
        pending = null
        setCurrent(null)
        drives[cloud]?.signOut()
    }

    /** Удаляет данные из облака и выходит. Устройства свои сохраняют. */
    suspend fun deleteCloudCopy() {
        val cloud = current ?: return
        val drive = drives[cloud] ?: return
        if (status.value.isWorking) return
        status.update { it.copy(isWorking = true) }
        try {
            val names = memories[cloud]?.photos.orEmpty() + store.current.records.flatMap { it.photoNames }
            drive.removePhotos(names.toList())
            drive.removeBook()
            forget(cloud)
            signOut()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            report(e, cloud)
        } finally {
            status.update { it.copy(isWorking = false) }
        }
    }

    private fun setCurrent(cloud: Cloud?) {
        status.update {
            it.copy(
                problem = null, needsSignIn = false, current = cloud, person = if (cloud == null) null else it.person,
                lastExchange = cloud?.let(::exchangedAt),
            )
        }
        val file = currentFile ?: return
        runCatching { if (cloud == null) file.delete() else writeAtomically(file, cloud.raw) }
    }

    private suspend fun stop(cloud: Cloud, reason: SyncProblem) {
        forget(cloud)
        signOut()
        status.update { it.copy(problem = reason) }
    }

    private fun forget(cloud: Cloud) {
        settled.remove(cloud)
        memories.remove(cloud)
        if (current == cloud) status.update { it.copy(lastExchange = null) }
        memoryFile(cloud)?.delete()
    }

    private val currentFile: File? get() = folder?.let { File(it, "current") }
    private fun memoryFile(cloud: Cloud): File? = folder?.let { File(it, cloud.raw + ".json") }
    private fun exchangedAt(cloud: Cloud): Instant? = memories[cloud]?.date?.let(Instant::ofEpochMilli)

    private fun saveMemory(cloud: Cloud) {
        val file = memoryFile(cloud) ?: return
        val memory = memories[cloud] ?: return
        try {
            writeAtomically(file, json.encodeToString(Memory.serializer(), memory))
        } catch (e: Exception) {
            // Старая память лишь сравнит следующее слияние с книгой постарше: ничего не теряется.
            status.update { it.copy(problem = SyncProblem.MemoryNotSaved(e.message.orEmpty())) }
        }
    }

    // MARK: Когда обмениваться

    private fun bookChanged() {
        if (adopting) return
        // Стёрто: это уходит в то облако, что в ходу. Выключенное потом не опустошается.
        if (store.current.wasErased) for (cloud in drives.keys) if (cloud != current) forget(cloud)
        if (!isOn) return
        pending?.cancel()
        pending = scope.launch {
            delay(delayAfterEdit.toMillis())
            pending = null
            sync()
        }
    }

    /** Пока приложение на экране: чужие изменения ищутся раз в минуту. */
    suspend fun watch() {
        while (true) {
            sync()
            delay(60_000)
        }
    }

    /** Из приложения уходят: то, что ждёт, уходит сразу. */
    suspend fun hurry() {
        if (pending != null) {
            pending?.cancel()
            pending = null
            sync()
        }
        work?.join()
    }

    suspend fun sync() {
        // Пока открыта страница входа, спрашивать облако не о чем.
        if (!isOn || status.value.signingIn != null) return
        if (status.value.isWorking) {
            again = true
            return
        }
        status.update { it.copy(isWorking = true) }
        // Отдельно от вызвавшего: уход с экрана отменяет его, а обмен на полпути пришлось бы начинать заново.
        val job = scope.launch {
            try {
                while (true) {
                    val cloud = current ?: break
                    val drive = drives[cloud] ?: break
                    if (store.blocked != null) break
                    sync(cloud, drive)
                    // Пока слали фото, вошли в другое облако или попросили ещё раз.
                    if (current == cloud && (!again || gate.isAnyOpen)) break
                }
            } finally {
                status.update { it.copy(isWorking = false) }
                work = null
            }
        }
        if (job.isActive) work = job
        job.join()
    }

    private suspend fun sync(cloud: Cloud, drive: CloudDrive) {
        try {
            do {
                again = false
                if (!exchange(cloud, drive)) return
            } while (again)
            exchangePhotos(cloud, drive)
            if (current != cloud) return
            val now = Instant.now()
            status.update { it.copy(problem = null, needsSignIn = false, lastExchange = now) }
            memories[cloud]?.let { memories[cloud] = it.copy(date = now.toEpochMilli()) }
            saveMemory(cloud)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (current == cloud) report(e, cloud)
        }
    }

    private fun report(error: Exception, cloud: Cloud) {
        status.update { it.copy(problem = problem(error), needsSignIn = cloud == Cloud.Google && error == CloudProblem.NoAccount) }
    }

    private fun problem(error: Exception): SyncProblem = when (error) {
        is CloudProblem -> SyncProblem.Failed(error)
        is NewerVersionException -> SyncProblem.NewerVersion
        is NotSavedException -> SyncProblem.NotSaved
        else -> SyncProblem.Failed(CloudProblem.Other(error.message ?: error.toString()))
    }

    // MARK: Один обмен

    /** False, когда пришлось отложить или синхронизацию выключили. */
    private suspend fun exchange(cloud: Cloud, drive: CloudDrive): Boolean {
        val account = drive.account()
        if (current != cloud) return false
        val known = memories[cloud]?.account
        if (known != null && known != account) {
            stop(cloud, SyncProblem.OtherAccount)
            return false
        }
        repeat(8) {
            if (current != cloud) return false
            val content = drive.read(memories[cloud]?.tag)
            if (current != cloud) return false
            val hadBook = memories[cloud]?.tag != null
            when (content) {
                CloudContent.Unchanged -> Unit
                is CloudContent.Data -> if (!take(content.bytes, content.tag, account, cloud)) return false
                CloudContent.Empty -> if (hadBook) {
                    stop(cloud, SyncProblem.DataGone)
                    return false
                }
                is CloudContent.Old -> {
                    if (hadBook) {
                        stop(cloud, SyncProblem.DataGone)
                        return false
                    }
                    if (!take(content.bytes, null, account, cloud)) return false
                }
            }
            if (current != cloud) return false
            if (agrees(cloud)) return true
            val book = store.current
            // Ненастроенной книге слать нечего.
            if (!book.isSetUp && !book.wasErased) return true
            val file = pack(book)
            keep()
            try {
                val tag = drive.write(file, memories[cloud]?.tag)
                remember(file, tag, account, cloud)
                settled[cloud] = book.copy(day = 0)
                return true
            } catch (e: CloudProblem.Changed) {
                // Другое устройство записало раньше: читаем заново.
            }
        }
        throw CloudProblem.Changed
    }

    /**
     * Вливает книгу из облака в здешнюю. False, когда открыта форма: у неё копия того, что она правит, и сохранение
     * поверх изменившейся книги отменило бы работу другого устройства. `tag` null — старый `hamyon.json`:
     * он не общая основа, новую книгу всё равно надо записать.
     */
    private suspend fun take(file: ByteArray, tag: String?, account: String, cloud: Cloud): Boolean {
        val remote = if (tag == null) withContext(Dispatchers.Default) { BookJson.decodeForStore(file.toString(Charsets.UTF_8)) } else unpack(file)
        val base = memories[cloud]?.file?.let { unpack(Base64.getDecoder().decode(it)) }
        while (true) {
            val before = store.current
            // Такой, какой прочтётся из файла: время в целых секундах, как у двух других.
            val local = unpack(pack(before))
            if (current != cloud) return false
            if (gate.isAnyOpen) {
                again = true
                return false
            }
            if (store.current !== before) continue
            val merged = withContext(Dispatchers.Default) { Book.merged(base, local, remote) }
            if (current != cloud) return false
            if (gate.isAnyOpen) {
                again = true
                return false
            }
            if (merged != local) {
                // Копий мало, поэтому делается, только когда меняется многое.
                if (base == null || !merged.isSetUp || merged.records.size < local.records.size - 20) store.makeSnapshot(daily = false)
                adopting = true
                val adopted = try {
                    store.adopt(merged, replacing = before)
                } finally {
                    adopting = false
                }
                if (!adopted) continue
            }
            // Сначала книга: устройство, помнящее больше, чем имеет, приняло бы разницу за свои правки.
            keep()
            // Файлы записей, удалённых на другом устройстве: больше их здесь никто не уберёт.
            val gone = before.records.flatMap { it.photoNames }.toSet() - merged.records.flatMap { it.photoNames }.toSet()
            photos?.delete(gone.toList())
            if (tag == null) {
                settled.remove(cloud)
                return true
            }
            remember(file, tag, account, cloud)
            if (merged == remote) settled[cloud] = merged else settled.remove(cloud)
            return true
        }
    }

    /** Книга должна быть в файле раньше, чем запомнен обмен: иначе после перезапуска старый файл выглядел бы правками. */
    private fun keep() {
        if (!store.flush()) throw NotSavedException()
    }

    /** То ли самое в книге здесь, что в облаке. */
    private suspend fun agrees(cloud: Cloud): Boolean {
        val book = store.current.copy(day = 0)
        settled[cloud]?.let { return it == book }
        val file = memories[cloud]?.file ?: return false
        if (unpack(pack(book)) != unpack(Base64.getDecoder().decode(file))) return false
        settled[cloud] = book
        return true
    }

    private fun remember(file: ByteArray, tag: String, account: String, cloud: Cloud) {
        val memory = memories[cloud] ?: Memory()
        memories[cloud] = memory.copy(file = Base64.getEncoder().encodeToString(file), tag = tag, account = account)
        saveMemory(cloud)
    }

    // MARK: Фото

    private fun known(cloud: Cloud, change: (Set<String>) -> Set<String>) {
        memories[cloud]?.let { memories[cloud] = it.copy(photos = change(it.photos)) }
    }

    private suspend fun exchangePhotos(cloud: Cloud, drive: CloudDrive) {
        val files = photos ?: return
        val used = store.current.records.flatMap { it.photoNames }.toSet()
        try {
            for (name in used.sorted()) {
                if (current != cloud) return
                if (files.exists(name)) {
                    if (memories[cloud]?.photos?.contains(name) == true) continue
                    drive.putPhoto(name, withContext(Dispatchers.IO) { files.read(name) } ?: continue)
                    known(cloud) { it + name }
                } else {
                    val asked = absentPhotos[name]
                    if (asked != null && Duration.between(asked, Instant.now()).seconds < 600) continue
                    val data = drive.photo(name)
                    if (data == null) {
                        absentPhotos[name] = Instant.now()
                        continue
                    }
                    withContext(Dispatchers.IO) { files.write(name, data) }
                    known(cloud) { it + name }
                }
            }
            if (current != cloud) return
            val spare = memories[cloud]?.photos.orEmpty() - used
            if (spare.isNotEmpty()) {
                drive.removePhotos(spare.toList())
                known(cloud) { it - spare }
            }
        } finally {
            saveMemory(cloud)
        }
    }

    companion object {
        private val json = Json { ignoreUnknownKeys = true }

        // MARK: Файл

        /**
         * Книга, сжатая так же, как на iPhone: `.zlib` у Apple — это сырой DEFLATE без заголовка и контрольной суммы
         * zlib, поэтому `nowrap = true`.
         */
        suspend fun pack(book: Book): ByteArray = withContext(Dispatchers.Default) { deflate(BookJson.encode(book).toByteArray(Charsets.UTF_8)) }

        suspend fun unpack(file: ByteArray): Book = withContext(Dispatchers.Default) { BookJson.decodeForStore(inflate(file).toString(Charsets.UTF_8)) }

        fun deflate(data: ByteArray): ByteArray {
            val deflater = Deflater(Deflater.DEFAULT_COMPRESSION, true)
            try {
                deflater.setInput(data)
                deflater.finish()
                val out = ByteArrayOutputStream()
                val buffer = ByteArray(65_536)
                while (!deflater.finished()) out.write(buffer, 0, deflater.deflate(buffer))
                return out.toByteArray()
            } finally {
                deflater.end()
            }
        }

        fun inflate(data: ByteArray): ByteArray {
            val inflater = Inflater(true)
            try {
                // Без заголовка `Inflater` просит в конце один лишний байт (из его описания).
                inflater.setInput(data.copyOf(data.size + 1))
                val out = ByteArrayOutputStream()
                val buffer = ByteArray(65_536)
                while (!inflater.finished()) {
                    val count = inflater.inflate(buffer)
                    if (count == 0 && !inflater.finished()) throw CloudProblem.Other("damaged file")
                    out.write(buffer, 0, count)
                }
                return out.toByteArray()
            } finally {
                inflater.end()
            }
        }
    }
}
