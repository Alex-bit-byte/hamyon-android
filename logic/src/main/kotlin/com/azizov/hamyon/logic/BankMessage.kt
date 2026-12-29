package com.azizov.hamyon.logic

import java.math.BigDecimal
import java.security.MessageDigest
import java.time.Instant
import java.time.LocalDateTime

/*
 * Разбор текста банковского SMS или пуша в предложение записи (слой 2 из HANDOFF: универсальный разбор по ключевым словам).
 * Работает только с текстом на устройстве, ничего не сохраняет и никуда не отправляет.
 */

/** Что произошло по сообщению. */
enum class PaymentKind { Expense, Income, Transfer }

/** Что удалось понять из сообщения. Сумма положительная, направление задаёт `kind`. */
data class ParsedPayment(
    val kind: PaymentKind,
    /** Сумма в валюте сообщения. */
    val amount: Minor,
    /** Код валюты сообщения (TJS, USD...); null, если в сообщении валюты нет. */
    val currency: String?,
    /** Последние четыре цифры карты; при переводе две карты: откуда и куда. */
    val cards: List<String> = emptyList(),
    val payee: String = "",
    /** Время из текста сообщения; null — берётся время получения. */
    val date: Instant? = null,
)

/** Слова, по которым в сообщении узнаются расход, приход, перевод, остаток и название получателя (русский, английский, таджикский, транслит). */
internal object ParseRules {
    val expenseWords: List<String> = listOf(
        "списан", "списание", "оплата", "оплачен", "покупка", "платеж", "платёж", "снятие", "выдача наличных", "выдача",
        "purchase", "payment", "debit", "debited", "withdrawal", "withdrawn", "spent", "charged", "paid",
        "пардохт", "харид", "ситонида",
        // Латиницей (Эсхата и другие банки присылают так).
        "spisanie", "spisano", "spisan", "pokupka", "oplata", "snyatie", "vydacha", "platezh",
    )
    val incomeWords: List<String> = listOf(
        "зачислен", "зачисление", "пополнение", "пополнен", "поступление", "поступил", "получен", "возврат", "зарплата",
        "credit", "credited", "deposit", "received", "refund", "salary",
        "ворид", "пур карда", "бозгашт",
        "popolnenie", "zachislenie", "postuplenie", "vozvrat", "zarplata",
    )
    val transferWords: List<String> = listOf("перевод", "переведено", "перечисление", "transfer", "интиқол", "гузаронидан", "perevod")
    /** С этих слов в предложении начинается остаток или баланс: числа после них не суммы платежа. */
    val balanceWords: List<String> = listOf("баланс", "остаток", "доступно", "available", "balance", "лимит", "limit", "qoldiq", "бақия", "мондa", "dostupno", "ostatok", "balans")
    /** Слова перед названием получателя. */
    val payeeLabels: List<String> = listOf("merchant", "мерчант", "магазин", "торговая точка", "терминал", "получатель", "отправитель", "place", "место", "точка", "описание", "сервис", "service")
}

object BankParser {
    private val currencyTokens: List<Pair<Regex, String>> = listOf(
        Regex("""(?iu)(?<![\p{L}\d])(?:смн|сомони|сомонӣ|сомонї|somoni|tjs)(?![\p{L}\d])""") to "TJS",
        Regex("""(?iu)(?<![\p{L}\d])(?:сом|kgs)(?![\p{L}\d])""") to "KGS",
        Regex("""(?iu)(?:₽|(?<![\p{L}\d])(?:руб(?:л[ейя]*)?\.?|rub|р\.)(?![\p{L}\d]))""") to "RUB",
        Regex("""(?iu)(?:\$|(?<![\p{L}\d])(?:usd|долл?(?:\.|аров)?)(?![\p{L}\d]))""") to "USD",
        Regex("""(?iu)(?:€|(?<![\p{L}\d])(?:eur|евро)(?![\p{L}\d]))""") to "EUR",
        Regex("""(?iu)(?<![\p{L}\d])(?:сум|uzs|so'?m)(?![\p{L}\d])""") to "UZS",
        Regex("""(?iu)(?:₸|(?<![\p{L}\d])(?:kzt|тенге|тг\.?)(?![\p{L}\d]))""") to "KZT",
        Regex("""(?iu)(?:¥|(?<![\p{L}\d])(?:cny|юан[ейя]*)(?![\p{L}\d]))""") to "CNY",
        Regex("""(?iu)(?:₺|(?<![\p{L}\d])(?:try|лир[аы]?)(?![\p{L}\d]))""") to "TRY",
        Regex("""(?iu)(?<![\p{L}\d])(?:aed|дирхам[а-я]*)(?![\p{L}\d])""") to "AED",
    )

    private val number = """(?<![\d*.,])(\d{1,3}(?:[   ]\d{3})+(?:[.,]\d{1,2})?|\d{1,3}(?:,\d{3})+(?:\.\d{1,2})?|\d+(?:[.,]\d{1,2})?)(?![\d])"""
    private val currencyAlternatives = currencyTokens.joinToString("|") { "(?:" + it.first.pattern.removePrefix("(?iu)") + ")" }
    private val amountThenCurrency = Regex("(?iu)$number\\s?($currencyAlternatives)")
    private val currencyThenAmount = Regex("(?iu)($currencyAlternatives)\\s?[:=]?\\s?$number")
    private val amountAfterWord = Regex("""(?iu)(?:на сумму|сумма|сумме|amount|sum)\s*[:=]?\s*$number""")
    /** Карты: `5058***5608` (начало, звёзды, конец), `карта *1234`, `*1234`. Телефон `992*****8778` (три цифры) картой не считается. */
    private val maskedCard = Regex("""(?<!\d)\d{4,6}[*•xх]{2,}(\d{4})(?!\d)""")
    private val wordCard = Regex("""(?iu)(?<![\p{L}\d*])(?:карт[аыуеой]*|card)\s*(?:№|n|#)?\s*[*xх•]*\s?(\d{4})(?!\d)""")
    private val starCard = Regex("""(?<![\d*•])[*•]{1,}\s?(\d{4})(?!\d)""")
    private val walletWord = Regex("""(?iu)кошел|wallet""")

    /** Карта, с которой связано сообщение; «wallet», если речь о кошельке без карты. */
    private fun cardsOf(text: String): List<String> {
        val found = mutableListOf<Pair<Int, String>>()
        for (p in listOf(maskedCard, wordCard, starCard)) p.findAll(text).forEach { found += it.range.first to it.groupValues[1] }
        val cards = found.sortedBy { it.first }.map { it.second }.distinct()
        return if (cards.isEmpty() && walletWord.containsMatchIn(text)) listOf(WALLET) else cards
    }

    /** Условное имя кошелька вместо номера карты. */
    const val WALLET = "wallet"
    private val dateTime = Regex("""(?<!\d)(\d{2})\.(\d{2})\.(\d{2}|\d{4})[ T,]+(\d{2}):(\d{2})""")
    private val isoDateTime = Regex("""(?<!\d)(\d{4})-(\d{2})-(\d{2})[ T](\d{2}):(\d{2})""")

    /** Оставляет в тексте то, что относится к платежу: отрезает остаток и баланс. */
    private fun withoutBalance(text: String): String {
        val words = ParseRules.balanceWords.joinToString("|") { Regex.escape(it) }
        val cut = Regex("(?iu)(?<![\\p{L}\\d])(?:$words)[^\\n]*")
        // Предложение кончается новой строкой или точкой с пробелом и заглавной буквой.
        return text.split('\n').joinToString("\n") { line ->
            line.split(Regex("""(?<=[.!?])\s+(?=\p{Lu})""")).joinToString(" ") { sentence -> sentence.replace(cut, "").trim() }
        }
    }

    /** Число из текста: пробелы и неразрывные пробелы убираются, десятичный разделитель точка или запятая. */
    fun parseNumber(token: String): Minor? {
        var t = token.replace(Regex("[   ]"), "")
        val comma = t.lastIndexOf(',')
        val dot = t.lastIndexOf('.')
        t = when {
            comma >= 0 && dot >= 0 -> if (comma > dot) t.replace(".", "").replace(',', '.') else t.replace(",", "")
            comma >= 0 -> {
                val after = t.length - comma - 1
                val before = comma
                // «1,234» — тысячи, «0,5» и «12,50» — дробь.
                if (after == 3 && before in 1..3 && t.substring(0, comma) != "0") t.replace(",", "") else t.replace(',', '.')
            }
            else -> t
        }
        val value = t.toBigDecimalOrNull() ?: return null
        if (value.signum() <= 0) return null
        return Money.minor(value)
    }

    private fun currencyCodeOf(token: String): String? =
        currencyTokens.firstOrNull { it.first.containsMatchIn(token) }?.second

    /** Первая пара «сумма и валюта». Возвращает сумму, валюту и положение в тексте. */
    private class AmountHit(val amount: Minor, val currency: String?, val start: Int, val end: Int)

    private fun findAmount(text: String): AmountHit? {
        val a = amountThenCurrency.find(text)
        val b = currencyThenAmount.find(text)
        val hits = mutableListOf<AmountHit>()
        if (a != null) parseNumber(a.groupValues[1])?.let { hits += AmountHit(it, currencyCodeOf(a.groupValues[2]), a.range.first, a.range.last + 1) }
        if (b != null) parseNumber(b.groupValues[2])?.let { hits += AmountHit(it, currencyCodeOf(b.groupValues[1]), b.range.first, b.range.last + 1) }
        hits.minByOrNull { it.start }?.let { return it }
        val c = amountAfterWord.find(text) ?: return null
        val amount = parseNumber(c.groupValues[1]) ?: return null
        return AmountHit(amount, null, c.range.first, c.range.last + 1)
    }

    private fun firstIndex(lower: String, words: List<String>): Int {
        var best = -1
        for (word in words) {
            val i = Regex("(?<![\\p{L}\\d])" + Regex.escape(word.lowercase())).find(lower)?.range?.first ?: continue
            if (best < 0 || i < best) best = i
        }
        return best
    }

    private fun payeeOf(text: String, kind: PaymentKind, amountEnd: Int = -1): String {
        val end = """(?=[,;\n]|\.(?:\s|$)|\s{2,}|\s(?:баланс|остаток|доступно|balance|available|карт[аыуеой]|card)(?![\p{L}])|$)"""
        val labels = ParseRules.payeeLabels.joinToString("|") { Regex.escape(it) }
        Regex("(?iu)(?<![\\p{L}])(?:$labels)\\s*[:\\-]\\s*(.{2,40}?)$end").find(text)?.let { return clean(it.groupValues[1]) }
        // «… 41.50 CNY, WEIXIN*Panduo platform, CN, 11.11.26 20:39»: название сразу после суммы через запятую.
        if (amountEnd in 0 until text.length) {
            val after = text.substring(amountEnd)
            if (after.trimStart().startsWith(",")) {
                after.split(',').drop(1).map { it.trim() }.firstOrNull { chunk ->
                    chunk.length >= 3 && chunk.any { it.isLetter() } && !Regex("""\d{2}[./]\d{2}[./]\d{2,4}""").containsMatchIn(chunk) && !Regex("""^\p{Lu}{2}$""").matches(chunk) &&
                        // «…, карта *1234, …» — это карта, а не получатель.
                        !Regex("""(?iu)^(?:карт\p{L}*|card|счет\p{L}*|счёт\p{L}*)\s*(?:№\s*)?[*•xх.\d\s]+$""").matches(chunk)
                }?.let { return clean(it) }
            }
        }
        // «в Магазин», «at AMAZON» (название с заглавной буквы, не время и не дата).
        val place = Regex("(?u)(?<![\\p{L}])(?:в|на|at)\\s+(\\p{Lu}[^,;\\n]{1,39}?)$end").find(text)
        if (place != null && kind != PaymentKind.Income) return clean(place.groupValues[1])
        if (kind == PaymentKind.Income) {
            Regex("(?u)(?<![\\p{L}])(?:от|from)\\s+(\\p{Lu}[^,;\\n]{1,39}?)$end").find(text)?.let { return clean(it.groupValues[1]) }
        }
        return ""
    }

    private fun clean(text: String): String =
        text.replace(Regex("""\s+"""), " ").trim().trimEnd('.', ',', ';', ':', '-').take(40)

    private fun dateOf(text: String, zone: java.time.ZoneId): Instant? {
        dateTime.find(text)?.let { m ->
            val year = m.groupValues[3].let { if (it.length == 2) 2000 + it.toInt() else it.toInt() }
            return runCatching { LocalDateTime.of(year, m.groupValues[2].toInt(), m.groupValues[1].toInt(), m.groupValues[4].toInt(), m.groupValues[5].toInt()).atZone(zone).toInstant() }.getOrNull()
        }
        isoDateTime.find(text)?.let { m ->
            return runCatching { LocalDateTime.of(m.groupValues[1].toInt(), m.groupValues[2].toInt(), m.groupValues[3].toInt(), m.groupValues[4].toInt(), m.groupValues[5].toInt()).atZone(zone).toInstant() }.getOrNull()
        }
        return null
    }

    /**
     * Разбор сообщения. Null, если это не похоже на платёж: нет суммы или нет слова о движении денег.
     * `bankZone` — часовой пояс, в котором банк пишет время в тексте; по умолчанию пояс телефона.
     */
    fun parse(message: String, bankZone: java.time.ZoneId? = null): ParsedPayment? {
        val text = withoutBalance(message).trim()
        if (text.isEmpty()) return null
        val hit = findAmount(text) ?: return null
        val amount = hit.amount
        val currency = hit.currency
        val amountAt = hit.start
        val lower = text.lowercase()

        val expenseAt = firstIndex(lower, ParseRules.expenseWords)
        val incomeAt = firstIndex(lower, ParseRules.incomeWords)
        val transferAt = firstIndex(lower, ParseRules.transferWords)
        if (expenseAt < 0 && incomeAt < 0 && transferAt < 0) return null

        val cards = cardsOf(text)

        var kind = when {
            transferAt >= 0 && (expenseAt < 0 || transferAt <= expenseAt) && (incomeAt < 0 || transferAt <= incomeAt) -> PaymentKind.Transfer
            expenseAt >= 0 && (incomeAt < 0 || expenseAt <= incomeAt) -> PaymentKind.Expense
            else -> PaymentKind.Income
        }
        if (kind == PaymentKind.Transfer) {
            // Две карты — перевод между своими; иначе по направлению: «от» человека — приход, остальное — расход.
            val between = cards.size >= 2 || Regex("(?iu)между (?:своими|собственными)|own accounts").containsMatchIn(lower)
            if (!between) {
                kind = if (Regex("(?iu)(?<![\\p{L}])(?:от|from|зачислен|получен|поступил)(?![\\p{L}])").containsMatchIn(lower)) PaymentKind.Income else PaymentKind.Expense
            }
        }
        // Сумма стоит в тексте после слова о движении денег или рядом: порядок слов нам не нужен, достаточно того, что оба есть.
        if (amountAt < 0) return null
        return ParsedPayment(kind, amount, currency, cards, payeeOf(text, kind, hit.end), dateOf(text, bankZone ?: AppCalendar.current.zone))
    }

    /** Отпечаток текста, чтобы одно и то же сообщение не предлагать дважды. Сам текст не хранится. */
    fun fingerprint(message: String): String {
        val normalized = message.lowercase().replace(Regex("""\s+"""), " ").trim()
        val digest = MessageDigest.getInstance("SHA-256").digest(normalized.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }.take(24)
    }
}

/** Категория, которую пользователь выбирал для этого получателя в последний раз. */
fun Book.lastCategoryFor(payee: String, type: RecordType): Id? {
    val name = payee.trim().lowercase()
    if (name.isEmpty()) return null
    return records.filter { it.type == type && it.payee.trim().lowercase() == name && it.categoryID != null }
        .maxByOrNull { it.date }?.categoryID
}

/**
 * Запись, внесённая вручную и подходящая к сообщению (тот же тип, та же сумма) вблизи его времени: человек успел внести
 * её сам, предлагать ещё раз не нужно. Записи из `ignoring` не берутся: это записи, созданные из предложений, и записи,
 * которые уже «погасили» другое сообщение. Поэтому две одинаковые покупки подряд, из которых вручную внесена одна,
 * дают одно предложение, а не ноль.
 */
fun Book.findSimilarRecord(kind: PaymentKind, amount: Minor, near: Instant, windowMinutes: Long = 20, ignoring: Set<String> = emptySet()): Record? {
    val type = when (kind) {
        PaymentKind.Expense -> RecordType.Expense
        PaymentKind.Income -> RecordType.Income
        PaymentKind.Transfer -> RecordType.Transfer
    }
    val from = near.minusSeconds(windowMinutes * 60)
    val to = near.plusSeconds(windowMinutes * 60)
    return records.filter {
        it.type == type && it.date in from..to && (it.amount == amount || it.originalAmount == amount) &&
            it.id.toString().uppercase() !in ignoring
    }.minByOrNull { kotlin.math.abs(java.time.Duration.between(it.date, near).seconds) }
}

fun Book.hasSimilarRecord(kind: PaymentKind, amount: Minor, near: Instant, windowMinutes: Long = 20, ignoring: Set<String> = emptySet()): Boolean =
    findSimilarRecord(kind, amount, near, windowMinutes, ignoring) != null
