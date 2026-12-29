package com.azizov.hamyon.logic

import java.time.Duration
import java.time.Instant
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Где inbox хранит себя между запусками (на Android — DataStore или файл). */
interface NoticeStorage {
    fun load(): String?
    fun save(text: String)
}

/**
 * Список на экране «Уведомления»: только то, что уже пришло и не смахнуто. Помнит расписание с прошлой синхронизации,
 * поэтому напоминание, время которого настало при закрытом приложении, попадёт сюда при следующей синхронизации.
 */
class NoticeInbox(private val storage: NoticeStorage? = null) {
    @Serializable
    private class Saved(val arrived: List<Notice>, val scheduled: List<Notice>, val dismissed: Set<String>)

    private var arrived = mutableListOf<Notice>()
    private var scheduled = listOf<Notice>()
    private var dismissed = mutableSetOf<String>()

    init {
        storage?.load()?.let { text ->
            try {
                val saved = Json.decodeFromString(Saved.serializer(), text)
                arrived = saved.arrived.toMutableList()
                scheduled = saved.scheduled
                dismissed = saved.dismissed.toMutableSet()
            } catch (e: Exception) {
                // Повреждённый список не страшен: он соберётся заново.
            }
        }
    }

    /** Переносит в список напоминания, чьё время настало, и запоминает новое расписание. */
    @Synchronized
    fun sync(book: Book, now: Instant = Instant.now(), payments: Boolean = true, debts: Boolean = false, loans: Boolean = true) {
        for (notice in scheduled) {
            if (notice.date <= now && notice.id !in dismissed && arrived.none { it.id == notice.id }) arrived += notice
        }
        // Стёртое и удалённое уходит из списка тоже.
        arrived.removeAll { !book.has(it.target) }
        scheduled = Reminders.notices(book, payments, debts, loans, now)
        trim(now)
        save()
    }

    /** Убирает пришедшие и ждущие напоминания о том, чего в книге больше нет. */
    @Synchronized
    fun removeOrphans(book: Book) {
        val gone = arrived.removeAll { !book.has(it.target) }
        val left = scheduled.filter { book.has(it.target) }
        if (!gone && left.size == scheduled.size) return
        scheduled = left
        save()
    }

    /** Предупреждения, которые срабатывают сразу (бюджеты). */
    @Synchronized
    fun add(notices: List<Notice>) {
        for (notice in notices) {
            if (notice.id !in dismissed && arrived.none { it.id == notice.id }) arrived += notice
        }
        save()
    }

    @Synchronized
    fun dismiss(id: String) {
        arrived.removeAll { it.id == id }
        dismissed += id
        save()
    }

    /** То, о чём напоминали, уже сделано: его напоминания уходят. */
    @Synchronized
    fun dismiss(target: NoticeTarget) {
        for (notice in arrived) if (notice.target == target) dismissed += notice.id
        arrived.removeAll { it.target == target }
        save()
    }

    @Synchronized
    fun dismissAll() {
        for (notice in arrived) dismissed += notice.id
        arrived.clear()
        save()
    }

    /** Новые первыми. */
    val list: List<Notice> @Synchronized get() = arrived.sortedByDescending { it.date }

    private fun trim(now: Instant) {
        val cutoff = now.minus(Duration.ofDays(30))
        arrived.removeAll { it.date < cutoff }
        // Смахивание помним, пока напоминание может вернуться.
        val known = scheduled.map { it.id }.toSet() + arrived.map { it.id }
        dismissed = dismissed.filter { it in known }.toMutableSet()
    }

    private fun save() {
        val target = storage ?: return
        target.save(Json.encodeToString(Saved.serializer(), Saved(arrived, scheduled, dismissed)))
    }
}
