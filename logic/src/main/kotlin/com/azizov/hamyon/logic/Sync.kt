package com.azizov.hamyon.logic

import java.math.BigDecimal
import java.security.MessageDigest
import java.time.Duration
import java.time.Instant
import java.util.UUID

// Всё здесь готовит книгу к синхронизации между устройствами: стабильные идентификаторы,
// время последнего изменения у каждого объекта и след удалённого.

/** Одинаковый на всех устройствах идентификатор для одного родителя и метки (SHA-256 от обоих, в виде UUID). */
fun derivedId(parent: UUID, tag: String): UUID = derivedId(parent.toString().uppercase() + "/" + tag)

fun derivedId(text: String): UUID {
    val hash = MessageDigest.getInstance("SHA-256").digest(("hamyon:$text").toByteArray(Charsets.UTF_8))
    val bytes = hash.copyOf(16)
    bytes[6] = ((bytes[6].toInt() and 0x0F) or 0x50).toByte()
    bytes[8] = ((bytes[8].toInt() and 0x3F) or 0x80).toByte()
    var high = 0L
    var low = 0L
    for (i in 0 until 8) high = (high shl 8) or (bytes[i].toLong() and 0xFF)
    for (i in 8 until 16) low = (low shl 8) or (bytes[i].toLong() and 0xFF)
    return UUID(high, low)
}

fun Id.track(): String = toString().uppercase()

/** Стереть всё: запись о том, что всё до этой даты удалено. */
fun everythingTombstone(date: Instant) = Tombstone(kind = "everything", id = "", date = date)

private val TOMBSTONE_LIFE: Duration = Duration.ofDays(365)

/**
 * Вызывает хранилище после каждого изменения, со старой книгой: отмечает изменённое,
 * запоминает исчезнувшее и даёт новым записям курс.
 */
fun Book.track(old: Book, now: Instant = Instant.now()): Book {
    // Целые секунды, чтобы время пережило формат файла без изменений.
    val stamp = Instant.ofEpochSecond(now.epochSecond)
    val rated = fillRates(old)
    val gone = mutableListOf<Tombstone>()
    val alive = mutableSetOf<String>()

    fun <T> pass(items: List<T>, before: List<T>, kind: String, key: (T) -> String, mark: (T) -> T): List<T> {
        val previous = LinkedHashMap<String, T>()
        for (item in before) previous.putIfAbsent(key(item), item)
        val present = HashSet<String>()
        val result = items.map { item ->
            val k = key(item)
            present += k
            alive += "$kind:$k"
            if (previous[k] != item) mark(item) else item
        }
        for (k in previous.keys) if (k !in present) gone += Tombstone(kind, k, stamp)
        return result
    }

    val moment = stamp
    val next = rated.copy(
        currencies = pass(rated.currencies, old.currencies, "currency", { it.code }) { it.copy(modified = moment) },
        accounts = pass(rated.accounts, old.accounts, "account", { it.id.track() }) { it.copy(modified = moment) },
        categories = pass(rated.categories, old.categories, "category", { it.id.track() }) { it.copy(modified = moment) },
        records = pass(rated.records, old.records, "record", { it.id.track() }) { it.copy(modified = moment) },
        labels = pass(rated.labels, old.labels, "label", { it.id.track() }) { it.copy(modified = moment) },
        templates = pass(rated.templates, old.templates, "template", { it.id.track() }) { it.copy(modified = moment) },
        budgets = pass(rated.budgets, old.budgets, "budget", { it.id.track() }) { it.copy(modified = moment) },
        planned = pass(rated.planned, old.planned, "planned", { it.id.track() }) { it.copy(modified = moment) },
        goals = pass(rated.goals, old.goals, "goal", { it.id.track() }) { it.copy(modified = moment) },
        debts = pass(rated.debts, old.debts, "debt", { it.id.track() }) { it.copy(modified = moment) },
        loans = pass(rated.loans ?: emptyList(), old.loans ?: emptyList(), "loan", { it.id.track() }) { it.copy(modified = moment) }
            .let { if (rated.loans != null) it else null },
        shopping = pass(rated.shopping ?: emptyList(), old.shopping ?: emptyList(), "shopping", { it.id.track() }) { it.copy(modified = moment) }
            .let { if (rated.shopping != null) it else null },
    )

    // Изменение могло заменить всю книгу, поэтому прежний след берём с обеих сторон.
    val trace = mutableListOf<Tombstone>()
    val seen = HashSet<String>()
    for (stone in (old.deleted ?: emptyList()) + (next.deleted ?: emptyList()) + gone) {
        val key = stone.kind + ":" + stone.id
        if (key in alive || !seen.add(key)) continue
        if (Duration.between(stone.date, stamp) >= TOMBSTONE_LIFE) continue
        trace += stone
    }
    // Порядок как после слияния: иначе слияние без новых данных давало бы «другую» книгу и лишнюю копию.
    return next.copy(deleted = trace.sortedWith(compareBy({ it.kind }, { it.id })).ifEmpty { null })
}

/**
 * Новая запись (или перенесённая на счёт в другой валюте) запоминает сегодняшний курс,
 * чтобы поздние изменения курса не переписывали статистику прошлого.
 */
private fun Book.fillRates(old: Book): Book {
    val before = LinkedHashMap<Id, Record>()
    for (record in old.records) before.putIfAbsent(record.id, record)
    val currencies = LinkedHashMap<Id, String>()
    for (account in accounts) currencies.putIfAbsent(account.id, account.currency)
    val updated = records.map { record ->
        val currency = currencies[record.accountID] ?: baseCurrency
        val earlier = before[record.id]
        if (earlier != null) {
            if (earlier.accountID == record.accountID || old.currencyOf(earlier.accountID) == currency) record
            else record.copy(rate = if (currency == baseCurrency) null else rate(currency))
        } else if (record.rate == null && currency != baseCurrency) {
            record.copy(rate = rate(currency))
        } else record
    }
    return copy(records = updated)
}

/** Сумма записи в основной валюте: по курсу, с которым она сделана, или по сегодняшнему, если курса нет. */
fun Book.inBase(record: Record): Minor {
    val rate = record.rate
    if (rate != null) return Money.minor(Money.decimal(record.amount).multiply(rate))
    return toBase(record.amount, currencyOf(record.accountID))
}

// MARK: Стабильные идентификаторы

/** Категория, куда пишутся записи долгов и кредитов: встроенная или названная так же пользователем. */
fun Book.debtsCategoryID(kind: CategoryKind): Id? {
    val stable = DefaultData.categoryID(DefaultData.DEBTS_CATEGORY_NAME, kind)
    if (categories.any { it.id == stable }) return stable
    val names = Language.spellings(DefaultData.DEBTS_CATEGORY_NAME)
    return categories.firstOrNull { it.name in names && it.parentID == null && it.kind == kind }?.id
}

/** Категория для денег, ушедших в цель и вернувшихся из неё: создаётся при первом использовании. */
fun Book.goalsCategory(kind: CategoryKind): Pair<Book, Id> {
    val stable = DefaultData.categoryID(DefaultData.GOALS_CATEGORY_NAME, kind)
    if (categories.any { it.id == stable }) return this to stable
    val names = Language.spellings(DefaultData.GOALS_CATEGORY_NAME)
    categories.firstOrNull { it.name in names && it.parentID == null && it.kind == kind }
        ?.let { return this to it.id }
    val added = Category(id = stable, name = Language.tr(DefaultData.GOALS_CATEGORY_NAME), kind = kind, icon = "flag.fill", color = 3)
    return copy(categories = categories + added) to stable
}

/**
 * Категория для денег неизвестно откуда: «Прочее» или «Другой доход», названная так же пользователем или
 * созданная заново, если её удалили. Одна и та же на всех устройствах.
 */
fun Book.otherCategory(kind: CategoryKind): Pair<Book, Id> {
    val income = kind == CategoryKind.Income
    val name = if (income) DefaultData.OTHER_INCOME_NAME else DefaultData.OTHER_EXPENSE_NAME
    val stable = DefaultData.categoryID(name, kind)
    if (categories.any { it.id == stable }) return this to stable
    val names = Language.spellings(name)
    categories.firstOrNull { it.name in names && it.parentID == null && it.kind == kind }?.let { return this to it.id }
    val added = Category(
        id = stable, name = Language.tr(name), kind = kind,
        icon = if (income) "plus.circle.fill" else "square.grid.2x2.fill", color = if (income) 2 else 6,
    )
    return copy(categories = categories + added) to stable
}

/** Запись планового платежа за дату `date` получает этот идентификатор на каждом устройстве. */
fun Book.plannedRecordID(payment: PlannedPayment, date: Instant): UUID =
    derivedId(payment.id, "planned.${date.epochSecond}")

fun Book.loanRecordID(loan: Loan, installment: Int): UUID = derivedId(loan.id, "loan.$installment")

// MARK: Открытие старых файлов

/** Приводит книгу из старого файла к текущему формату. На текущей безопасно. */
fun Book.migrate(): Book {
    var book = this
    if (book.version < 2) book = book.adoptStableCategoryIDs()
    book = book.copy(goals = book.goals.map { goal ->
        var g = goal
        if (g.deposits == null && g.saved != 0L) {
            g = g.copy(deposits = listOf(GoalEntry(id = derivedId(g.id, "goal.initial"), date = Instant.ofEpochSecond(0), amount = g.saved)))
        }
        // В старых файлах цель считалась достигнутой, едва заполнившись; теперь это значит, что деньги сняты.
        if (g.state == GoalState.Reached && g.saved > 0) g = g.copy(state = GoalState.Active)
        g
    })
    // Счёт в валюте, на которую в файле нет курса, молча считался бы один к одному:
    // заводим валюту, чтобы её было видно и можно было задать курс.
    val known = book.currencies.map { it.code }.toMutableSet()
    val added = mutableListOf<Currency>()
    for (code in book.accounts.map { it.currency }.toSortedSet()) {
        if (code != book.baseCurrency && known.add(code)) added += Currency(code, BigDecimal.ONE)
    }
    return book.copy(currencies = book.currencies + added, version = maxOf(book.version, Book.CURRENT_VERSION))
}

/** Нетронутые стартовые категории получают идентификаторы, общие для всех устройств; всё, что на них ссылается, следует. */
fun Book.adoptStableCategoryIDs(): Book {
    val moved = HashMap<Id, Id>()
    val taken = categories.map { it.id }.toSet()
    for (seed in DefaultData.stableCategories) {
        val stable = DefaultData.categoryID(seed.name, seed.kind, seed.parent)
        if (stable in taken) continue
        val parentID = seed.parent?.let { DefaultData.categoryID(it, seed.kind) }
        val match = categories.firstOrNull {
            it.name == seed.name && it.kind == seed.kind && moved[it.id] == null &&
                it.parentID?.let { p -> moved[p] ?: p } == parentID
        } ?: continue
        moved[match.id] = stable
    }
    if (moved.isEmpty()) return this
    fun new(id: Id?): Id? = id?.let { moved[it] ?: it }
    return copy(
        categories = categories.map { it.copy(id = moved[it.id] ?: it.id, parentID = new(it.parentID)) },
        records = records.map { it.copy(categoryID = new(it.categoryID)) },
        planned = planned.map { it.copy(categoryID = new(it.categoryID)) },
        templates = templates.map { it.copy(categoryID = new(it.categoryID)) },
        budgets = budgets.map { b -> b.copy(categoryIDs = b.categoryIDs.map { moved[it] ?: it }) },
    )
}

// MARK: Цели

/** Вся цель отложена и ещё не снята. */
val Goal.isFull: Boolean get() = target > 0 && saved >= target

/** Держит список вкладов в согласии с `saved` после его изменения: разница становится новым вкладом. */
fun Goal.recordDeposit(now: Instant = Instant.now()): Goal {
    val sum = (deposits ?: emptyList()).sumOf { it.amount }
    if (sum == saved) return this
    return copy(deposits = (deposits ?: emptyList()) + GoalEntry(date = now, amount = saved - sum))
}
