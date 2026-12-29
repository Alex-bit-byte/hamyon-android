package com.azizov.hamyon.logic

import java.util.UUID
import kotlinx.serialization.Serializable

// Облако пользователя глазами приложения (перенос CloudDrive.swift).

/** Где может лежать книга. Человек входит в одно; на Android предлагается только Google. */
enum class Cloud(val raw: String) { ICloud("icloud"), Google("google") }

/** Почему обмен с облаком не состоялся. */
sealed class CloudProblem : Exception() {
    /** Другое устройство записало раньше: прочитать заново, слить, записать. */
    data object Changed : CloudProblem()
    data object Offline : CloudProblem()
    data object Busy : CloudProblem()
    data object NoAccount : CloudProblem()
    data object Full : CloudProblem()
    /** Человек закрыл страницу входа. */
    data object Cancelled : CloudProblem()
    /** Вошёл, но не разрешил приложению держать там файл. */
    data object Denied : CloudProblem()
    /** `status` — код ответа Диска, если отказ от него. */
    data class Other(val reason: String, val status: Int? = null) : CloudProblem()
}

sealed interface CloudContent {
    data object Empty : CloudContent
    /** То же, что у читающего уже есть. */
    data object Unchanged : CloudContent
    class Data(val bytes: ByteArray, val tag: String) : CloudContent
    /** Книги нового вида ещё нет, но лежит `hamyon.json` прежней версии Android: читается как первый обмен. */
    class Old(val bytes: ByteArray) : CloudContent
}

/** Человек, каким его знает облако. */
@Serializable
data class CloudPerson(val name: String? = null, val email: String? = null)

/** То, чем приложение показывает страницы входа; у логики об этом нет знаний. */
interface SignInUi

/**
 * Облако пользователя: вся книга одним файлом и фото рядом. Запись проходит, только если файл всё ещё тот,
 * что читал пишущий, поэтому устройства не затирают друг друга.
 */
interface CloudDrive {
    /** Чьё это облако: данные одного человека не должны попасть к другому. */
    suspend fun account(): String
    suspend fun read(since: String?): CloudContent
    /** Возвращает метку нового файла; бросает [CloudProblem.Changed], когда файл уже не тот, что с меткой `replacing`. */
    suspend fun write(data: ByteArray, replacing: String?): String
    suspend fun photo(name: String): ByteArray?
    suspend fun putPhoto(name: String, data: ByteArray)
    suspend fun removePhotos(names: List<String>)
    /** Удаляет книгу из облака. Фото удаляются раньше, через [removePhotos]. */
    suspend fun removeBook()

    suspend fun signIn(ui: SignInUi?) {}
    /** Забывает аккаунт на этом устройстве. */
    suspend fun signOut() {}
    suspend fun person(): CloudPerson? = null
}

/** Файлы фото, как они нужны обмену. */
interface SyncPhotos {
    fun exists(name: String): Boolean
    fun read(name: String): ByteArray?
    fun write(name: String, data: ByteArray)
    fun delete(names: List<String>)
}

/** Знает, открыта ли форма. Форма правит копию, поэтому книгу под ней менять нельзя. */
class FormGate {
    private val open = mutableSetOf<UUID>()
    var onAllClosed: (() -> Unit)? = null
    val isAnyOpen: Boolean get() = open.isNotEmpty()

    fun opened(id: UUID) { open += id }
    fun closed(id: UUID) {
        if (open.remove(id) && open.isEmpty()) onAllClosed?.invoke()
    }
}
