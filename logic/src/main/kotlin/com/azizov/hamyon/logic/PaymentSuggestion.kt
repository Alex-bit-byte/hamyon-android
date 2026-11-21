package com.azizov.hamyon.logic

import java.time.Duration
import java.time.Instant
import java.util.UUID
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Предложение записи по банковскому сообщению. Текст сообщения не хранится: только то, что разобрано,
 * и отпечаток текста, чтобы не предлагать одно и то же дважды.
 */
@Serializable
data class PaymentSuggestion(
    val id: String = UUID.randomUUID().toString().uppercase(),
    val kind: PaymentKind,
    val amount: Minor,
    val currency: String? = null,
    val cards: List<String> = emptyList(),
    val payee: String = "",
    /** Когда был платёж: время из сообщения или время его получения. */
    val date: Time,
    /** Время платежа взято из текста сообщения (иначе это время получения SMS, а покупка могла быть раньше). */
    val dateFromText: Boolean = true,
    val fingerprint: String,
    /** Откуда пришло (пакет приложения), чтобы пользователь мог отключить источник. */
    val source: String = "",
    val created: Time,
)

/**
 * Список предложений, которые ещё не записаны и не отклонены, и недавние отпечатки сообщений.
 * Хранится в файле рядом с книгой; книга и синхронизация о нём не знают.
 */
class SuggestionInbox(private val storage: NoticeStorage? = null, private val clock: () -> Instant = { Instant.now() }) {
    @Serializable
    private class Saved(val pending: List<PaymentSuggestion>, val seen: Map<String, Time>, val accepted: List<String> = emptyList())

    private var pending = mutableListOf<PaymentSuggestion>()
    private var seen = mutableMapOf<String, Time>()
    /** Записи, созданные из предложений: при проверке на дубль они не считаются «внесённым вручную». */
    private var accepted = mutableListOf<String>()

    init {
        storage?.load()?.let { text ->
            try {
                val saved = Json.decodeFromString(Saved.serializer(), text)
                pending = saved.pending.toMutableList()
                seen = saved.seen.toMutableMap()
                accepted = saved.accepted.toMutableList()
            } catch (e: Exception) {
                // Повреждённый список не страшен: предложения придут новые.
            }
        }
    }

    /** Новые первыми. */
    val list: List<PaymentSuggestion> @Synchronized get() = pending.sortedByDescending { it.created }

    @Synchronized
    fun get(id: String): PaymentSuggestion? = pending.firstOrNull { it.id.equals(id, ignoreCase = true) }

    /**
     * Добавляет предложение, если такое сообщение ещё не встречалось и такой записи ещё нет в книге.
     * `now` — время самого сообщения. Возвращает добавленное или null, если это повтор или сообщение слишком старое.
     */
    @Synchronized
    fun add(parsed: ParsedPayment, fingerprint: String, source: String, book: Book, now: Instant = clock()): PaymentSuggestion? {
        // «Видели» считается по часам телефона, а не по времени сообщения: иначе отпечаток старого сообщения, которое SMS-приложение
        // держит в уведомлении, стирается раньше, чем оно перестаёт приходить, и сообщение предлагается заново.
        val seenAt = clock()
        trim(seenAt)
        // Давнее сообщение (например, из старой переписки в том же уведомлении) предлагать уже не нужно.
        if (now < seenAt.minus(Duration.ofDays(STALE_DAYS))) return null
        if (fingerprint in seen) return null
        seen[fingerprint] = seenAt
        val date = parsed.date ?: now
        val manual = book.findSimilarRecord(parsed.kind, parsed.amount, date, ignoring = accepted.toSet())
        if (manual != null) {
            // Это сообщение о записи, которую человек уже внёс сам; одна запись гасит только одно сообщение.
            markAccepted(manual.id.toString())
            return null
        }
        val suggestion = PaymentSuggestion(
            kind = parsed.kind, amount = parsed.amount, currency = parsed.currency, cards = parsed.cards,
            payee = parsed.payee, date = date, dateFromText = parsed.date != null, fingerprint = fingerprint, source = source, created = now,
        )
        pending += suggestion
        save()
        return suggestion
    }

    /** Кладёт предложение как есть, без проверки на повтор: когда человек сам вставил текст сообщения. */
    @Synchronized
    fun put(suggestion: PaymentSuggestion) {
        pending += suggestion
        save()
    }

    /** Запись сохранена из предложения: запоминаем её, чтобы следующее такое же сообщение не считалось дублем. */
    @Synchronized
    fun markAccepted(recordId: String) {
        accepted += recordId.uppercase()
        if (accepted.size > 200) accepted = accepted.takeLast(200).toMutableList()
        save()
    }

    @Synchronized
    fun remove(id: String) {
        pending.removeAll { it.id.equals(id, ignoreCase = true) }
        save()
    }

    @Synchronized
    fun clear() {
        pending.clear()
        save()
    }

    private fun trim(now: Instant) {
        val cutoff = now.minus(Duration.ofDays(SEEN_DAYS))
        seen.entries.removeAll { it.value < cutoff }
        pending.removeAll { it.created < now.minus(Duration.ofDays(PENDING_DAYS)) }
    }

    private fun save() {
        storage?.save(Json.encodeToString(Saved.serializer(), Saved(pending.toList(), seen.toMap(), accepted.toList())))
    }

    companion object {
        /** Сообщения старше этого числа дней не предлагаются. */
        const val STALE_DAYS = 2L
        /** Сколько дней помнить отпечаток сообщения. */
        const val SEEN_DAYS = 14L
        /** Сколько дней ждёт нерассмотренное предложение. */
        const val PENDING_DAYS = 30L
    }
}

/** Какая карта к какому счёту: «1234=ID;5678=ID». Запоминается, когда человек записывает платёж с этой картой. */
object CardAccounts {
    fun parse(text: String): Map<String, Id> =
        text.split(';').mapNotNull { part ->
            val pieces = part.split('=', limit = 2)
            if (pieces.size != 2) return@mapNotNull null
            val id = runCatching { UUID.fromString(pieces[1].trim()) }.getOrNull() ?: return@mapNotNull null
            pieces[0].trim().takeIf { it.length == 4 || it == BankParser.WALLET }?.let { it to id }
        }.toMap()

    fun format(map: Map<String, Id>): String = map.entries.joinToString(";") { "${it.key}=${it.value}" }

    fun with(text: String, card: String, account: Id): String = format(parse(text) + (card to account))
}

/**
 * Весь путь одного сообщения: разбор текста, отпечаток (текст и время получения), проверка на повтор и на уже внесённую запись.
 * Служба уведомлений зовёт только это, поэтому всё правило проверяется тестами без Android.
 * Возвращает новое предложение или null (не платёж, повтор, слишком старое, уже внесено вручную).
 */
fun SuggestionInbox.offer(
    text: String,
    receivedAt: Instant,
    source: String,
    book: Book,
    bankZone: java.time.ZoneId? = null,
): PaymentSuggestion? {
    val parsed = BankParser.parse(text, bankZone) ?: return null
    return add(parsed, BankParser.fingerprint(text + "|" + receivedAt.toEpochMilli()), source, book, receivedAt)
}

