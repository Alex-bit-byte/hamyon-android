package com.azizov.hamyon.logic

import java.math.BigDecimal
import java.time.Duration
import java.time.Instant
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.longOrNull

// Складывает две книги, изменённые порознь (перенос BookMerge.swift). Третья, `base`, — последняя книга,
// что была у обеих: по ней видно, какое устройство изменило поле, поэтому правки разного сохраняются все.
// Без неё (первый обмен) побеждает более поздняя правка объекта, а его списки объединяются.

/** `remote` — что в облаке сейчас, `base` — что там было, когда это устройство обменивалось в прошлый раз. */
fun Book.Companion.merged(base: Book?, local: Book, remote: Book, now: Instant = Instant.now()): Book {
    // Книга, пустая без «Стереть всё», потерялась или не начиналась: против облака ей сказать нечего.
    if (!local.isSetUp && !local.wasErased) return remote
    if (local == remote) return remote
    if (base != null) {
        if (local == base) return remote
        if (remote == base) return local
    } else if (remote.isSetUp && local.isUntouched) {
        return remote
    }
    return BookMerge(base, local, remote, now).run()
}

private const val EVERYTHING = "everything"

/** «Стереть всё» оставило отметку, и с тех пор ничего не начинали. */
val Book.wasErased: Boolean get() = !isSetUp && deleted?.any { it.kind == EVERYTHING } == true

/** Настроена и ещё не использована: стартовые категории и пустые наличные. */
val Book.isUntouched: Boolean
    get() {
        if (!isSetUp || records.isNotEmpty() || planned.isNotEmpty() || goals.isNotEmpty() || debts.isNotEmpty() ||
            !loans.isNullOrEmpty() || !shopping.isNullOrEmpty() || budgets.isNotEmpty() || templates.isNotEmpty() ||
            labels.isNotEmpty() || accounts.size != 1 || !accounts.all { it.isStarting }
        ) return false
        val starting = StartingCategories()
        return categories.size == starting.count && categories.all { starting.has(it) }
    }

/** Наличные, с которых начинается каждая новая книга, какими они были созданы. */
private val Account.isStarting: Boolean
    get() {
        // Другое устройство могло говорить на другом языке.
        val expected = if (name in Language.spellings("Наличные")) name else "Наличные"
        return copy(modified = null) == Account(id = id, name = expected, kind = AccountKind.Cash, currency = currency, color = 0)
    }

/** Категории, с которых начинается каждая книга, на любом языке. */
private class StartingCategories {
    private val made = DefaultData.categories().associateBy { it.id }
    private val names = DefaultData.stableCategories.associate {
        DefaultData.categoryID(it.name, it.kind, it.parent) to Language.spellings(it.name)
    }

    val count get() = made.size

    /** Категорию с тех пор никто не трогал. */
    fun has(category: Category): Boolean {
        var same = made[category.id] ?: return false
        if (names[category.id]?.contains(category.name) == true) same = same.copy(name = category.name)
        return category.copy(modified = null) == same
    }
}

/** Вид объектов книги: всё, что слиянию нужно о них знать. */
private class Kind<T>(
    val name: String,
    val serializer: KSerializer<T>,
    val key: (T) -> String,
    val modified: (T) -> Instant?,
    val stamped: (T, Instant?) -> T,
) {
    fun changedAt(item: T): Instant = modified(item) ?: Instant.MIN
    fun unstamped(item: T): T = stamped(item, null)
    fun stone(item: T) = "$name:${key(item)}"
}

private val CURRENCY = Kind("currency", Currency.serializer(), { it.code }, { it.modified }, { it, m -> it.copy(modified = m) })
private val ACCOUNT = Kind("account", Account.serializer(), { it.id.track() }, { it.modified }, { it, m -> it.copy(modified = m) })
private val CATEGORY = Kind("category", Category.serializer(), { it.id.track() }, { it.modified }, { it, m -> it.copy(modified = m) })
private val RECORD = Kind("record", Record.serializer(), { it.id.track() }, { it.modified }, { it, m -> it.copy(modified = m) })
private val LABEL = Kind("label", RecordLabel.serializer(), { it.id.track() }, { it.modified }, { it, m -> it.copy(modified = m) })
private val TEMPLATE = Kind("template", RecordTemplate.serializer(), { it.id.track() }, { it.modified }, { it, m -> it.copy(modified = m) })
private val BUDGET = Kind("budget", Budget.serializer(), { it.id.track() }, { it.modified }, { it, m -> it.copy(modified = m) })
private val PLANNED = Kind("planned", PlannedPayment.serializer(), { it.id.track() }, { it.modified }, { it, m -> it.copy(modified = m) })
private val GOAL = Kind("goal", Goal.serializer(), { it.id.track() }, { it.modified }, { it, m -> it.copy(modified = m) })
private val DEBT = Kind("debt", Debt.serializer(), { it.id.track() }, { it.modified }, { it, m -> it.copy(modified = m) })
private val LOAN = Kind("loan", Loan.serializer(), { it.id.track() }, { it.modified }, { it, m -> it.copy(modified = m) })
private val SHOPPING = Kind("shopping", ShoppingList.serializer(), { it.id.track() }, { it.modified }, { it, m -> it.copy(modified = m) })

private val treeJson = Json {
    encodeDefaults = true
    explicitNulls = false
}

/** Поля, имеющие смысл только вместе, и списки идентификаторов, где «пусто» значит своё. */
private class Rules(val groups: List<List<String>> = emptyList(), val keepsSets: Boolean = false)

/** Удалённое на одной стороне: по идентификатору или через «Стереть всё». */
private class Stones(stones: List<Tombstone>?, wipes: Boolean, known: Set<Tombstone>) {
    private val dates = HashMap<String, Instant>()
    private var wiped: Instant? = null

    init {
        for (stone in stones.orEmpty()) {
            if (stone.kind == EVERYTHING) {
                if (wipes && stone !in known) wiped = latest(wiped, stone.date)
            } else {
                val key = stone.kind + ":" + stone.id
                dates[key] = latest(dates[key], stone.date)
            }
        }
    }

    private fun latest(a: Instant?, b: Instant) = if (a == null || b > a) b else a

    fun date(key: String): Instant? = listOfNotNull(dates[key], wiped).maxOrNull()
}

/** Изменения, что следуют из другого (порядок, автоплатёж, снятая метка), не возвращают удалённое. */
private val QUIET_FIELDS = setOf(
    "modified", "order", "labelIDs", "categoryID", "rate", "handled", "autoPay", "plannedPaymentID", "debtID", "loanID", "goalID",
)

private class BookMerge(private var base: Book?, private var local: Book, private var remote: Book, private val now: Instant) {
    // «Стереть всё» считается только между книгами, уже связанными, и только до первого обмена:
    // старое не должно стирать то, что устройство принесло на первый обмен.
    private val known = base?.deleted.orEmpty().filter { it.kind == EVERYTHING }.toSet()
    private val localStones = Stones(local.deleted, base != null, known)
    private val remoteStones = Stones(remote.deleted, base != null, known)

    fun run(): Book {
        alignCurrencies()
        if (base == null) ageStartingCategories()

        val base = base
        val accounts = list(ACCOUNT, base?.accounts, local.accounts, remote.accounts, Rules(listOf(listOf("currency", "initialBalance"))))
        val records = list(
            RECORD, base?.records, local.records, remote.records,
            Rules(listOf(listOf("type", "amount", "accountID", "toAccountID", "toAmount", "originalAmount", "originalCurrency", "rate"))),
        ) { _, mine, theirs, record ->
            // Категория относится к виду, для которого её выбрали.
            val category = when {
                record.type == RecordType.Transfer -> null
                mine.type != theirs.type -> (if (record.type == mine.type) mine else theirs).categoryID
                else -> record.categoryID
            }
            record.copy(categoryID = category, labelIDs = record.labelIDs.take(Record.MAX_LABELS))
        }
        val loans = list(
            LOAN, base?.loans, local.loans.orEmpty(), remote.loans.orEmpty(),
            Rules(listOf(listOf("principal", "annualRate", "termMonths", "scheme", "start", "firstPayment", "accountID", "customPayment"))),
        ) { earlier, mine, theirs, loan ->
            val handled = maxOf(0, minOf(loan.termMonths, count(earlier?.handled, mine.handled, theirs.handled)))
            loan.copy(handled = handled)
        }.map { loan ->
            // Досрочный платёж не стоит после платежа, который ещё не сделан.
            loan.copy(extras = loan.extras.map { it.copy(afterPayments = it.afterPayments?.let { n -> minOf(n, loan.handled) }) })
        }
        val shopping = list(SHOPPING, base?.shopping, local.shopping.orEmpty(), remote.shopping.orEmpty(), fix = ::joinShopping)

        var book = remote.copy(
            version = maxOf(local.version, remote.version),
            widgets = if (remote.widgets == base?.widgets) local.widgets else remote.widgets,
            currencies = list(CURRENCY, base?.currencies, local.currencies, remote.currencies),
            accounts = accounts,
            categories = list(CATEGORY, base?.categories, local.categories, remote.categories),
            records = records,
            labels = list(LABEL, base?.labels, local.labels, remote.labels),
            templates = list(
                TEMPLATE, base?.templates, local.templates, remote.templates,
                Rules(listOf(listOf("type", "amount", "accountID", "toAccountID", "categoryID"))),
            ),
            // Пустой список у бюджета значит «всё», поэтому списки не обрезаются до пустых.
            budgets = list(BUDGET, base?.budgets, local.budgets, remote.budgets, Rules(listOf(listOf("period", "start", "end")), keepsSets = true)),
            planned = list(
                PLANNED, base?.planned, local.planned, remote.planned,
                Rules(listOf(listOf("type", "amount", "accountID", "toAccountID", "categoryID"), listOf("startDate", "repeatUnit", "repeatEvery"))),
                ::joinSchedules,
            ),
            goals = list(GOAL, base?.goals, local.goals, remote.goals) { _, _, _, goal -> recount(goal) },
            debts = list(DEBT, base?.debts, local.debts, remote.debts, Rules(listOf(listOf("direction", "accountID", "amount")))),
            loans = loans.ifEmpty { null },
            shopping = shopping.ifEmpty { null },
        )

        book = dropSpareCash(book)
        book = repair(book)
        book = settleDebts(book)
        // Курсы одной записью: после пересчёта 1.0 и 1 должны считаться одним и тем же.
        book = book.copy(
            currencies = book.currencies.map { it.copy(rate = plain(it.rate)) },
            records = book.records.map { r -> r.rate?.let { r.copy(rate = plain(it)) } ?: r },
        )
        return book.copy(deleted = trace(book), isSetUp = book.accounts.isNotEmpty())
    }

    private fun plain(rate: BigDecimal) = BigDecimal(rate.stripTrailingZeros().toPlainString())

    // MARK: До слияния

    /** Бюджеты, цели и курсы хранятся в основной валюте, поэтому все три книги сначала приводятся к одной. */
    private fun alignCurrencies() {
        // У стёртой книги своей валюты нет.
        if (local.wasErased) local = local.copy(baseCurrency = remote.baseCurrency, currencies = emptyList())
        if (remote.wasErased) remote = remote.copy(baseCurrency = local.baseCurrency, currencies = emptyList())
        val known = base
        if (local.baseCurrency == remote.baseCurrency) {
            // Оба устройства перешли на одну и ту же.
            base = known?.adoptBase(remote, null)
            return
        }
        if (known != null && known.baseCurrency == remote.baseCurrency) {
            // Изменило только это устройство.
            base = known.adoptBase(local, known)
            remote = remote.adoptBase(local, known)
        } else {
            base = known?.adoptBase(remote, known)
            local = local.adoptBase(remote, known?.takeIf { it.baseCurrency == local.baseCurrency })
        }
    }

    /** Берёт основную валюту другой книги. Курс — из общей книги, чтобы нетронутое пересчиталось одинаково. */
    private fun Book.adoptBase(other: Book, known: Book?): Book {
        val code = other.baseCurrency
        if (code == baseCurrency) return this
        fun listed(book: Book?): BigDecimal? = book?.takeIf { it.baseCurrency == baseCurrency }
            ?.currencies?.firstOrNull { it.code == code && it.rate.signum() > 0 }?.rate
        val back = other.currencies.firstOrNull { it.code == baseCurrency && it.rate.signum() > 0 }
            ?.let { BigDecimal.ONE.divide(it.rate, MC) }
        val rate = listed(known) ?: listed(this) ?: back ?: BigDecimal.ONE
        val prepared = copy(currencies = currencies.filter { it.code != code } + Currency(code, rate))
        return prepared.changeBaseCurrency(code) ?: this
    }

    /** На первом обмене нетронутая стартовая категория не должна победить переименованную на другом устройстве. */
    private fun ageStartingCategories() {
        val starting = StartingCategories()
        fun age(book: Book) = book.copy(categories = book.categories.map { if (starting.has(it)) it.copy(modified = null) else it })
        local = age(local)
        remote = age(remote)
    }

    // MARK: Списки объектов

    private fun <T> list(
        kind: Kind<T>, base: List<T>?, local: List<T>, remote: List<T>, rules: Rules = Rules(),
        fix: ((T?, T, T, T) -> T)? = null,
    ): List<T> {
        fun table(items: List<T>) = LinkedHashMap<String, T>().apply { items.forEach { putIfAbsent(kind.key(it), it) } }
        val before = table(base.orEmpty())
        val mine = table(local)
        val theirs = table(remote)
        val result = ArrayList<T>(maxOf(local.size, remote.size))
        for (item in remote) {
            val key = kind.key(item)
            val earlier = before[key]
            val own = mine[key]
            if (own != null) result += join(kind, earlier, own, item, rules, fix)
            else if (survives(kind, item, earlier, localStones.date(kind.stone(item)), certain = false)) result += item
        }
        for (item in local) {
            val key = kind.key(item)
            if (key !in theirs && survives(kind, item, before[key], remoteStones.date(kind.stone(item)), certain = true)) result += item
        }
        return result
    }

    /**
     * Остаётся ли объект, что есть только на одной стороне. `certain`: отсутствие на другой — удаление и без отметки;
     * свой файл мог и потерять объект, там считается только отметка.
     */
    private fun <T> survives(kind: Kind<T>, item: T, earlier: T?, deletedAt: Instant?, certain: Boolean): Boolean {
        val later = deletedAt?.let { kind.changedAt(item) >= it } ?: true
        if (earlier == null) return later
        if (deletedAt == null && !certain) return true
        if (kind.unstamped(item) == kind.unstamped(earlier)) return false
        val new = treeJson.encodeToJsonElement(kind.serializer, item) as JsonObject
        val old = treeJson.encodeToJsonElement(kind.serializer, earlier) as JsonObject
        if ((new.keys + old.keys).all { new[it] == old[it] || it in QUIET_FIELDS }) return false
        return later
    }

    private fun <T> join(kind: Kind<T>, earlier: T?, mine: T, theirs: T, rules: Rules, fix: ((T?, T, T, T) -> T)?): T {
        val own = kind.unstamped(mine)
        val other = kind.unstamped(theirs)
        if (own == other) return if (kind.changedAt(mine) > kind.changedAt(theirs)) mine else theirs
        val old = earlier?.let { kind.unstamped(it) }
        if (old != null) {
            if (own == old) return theirs
            if (other == old) return mine
        }
        val localWins = kind.changedAt(mine) > kind.changedAt(theirs)
        fun tree(item: T) = treeJson.encodeToJsonElement(kind.serializer, item)
        val joined = joinTree(old?.let(::tree), tree(own), tree(other), old != null, localWins, rules.groups, rules.keepsSets)
        var result = joined?.let { runCatching { treeJson.decodeFromJsonElement(kind.serializer, it) }.getOrNull() }
            ?: if (localWins) mine else theirs
        if (fix != null) result = fix(earlier, mine, theirs, result)
        return kind.stamped(result, listOfNotNull(kind.modified(mine), kind.modified(theirs)).maxOrNull())
    }

    /** Складывает две версии значения. `known`: есть ранняя версия для сравнения, и это `base` (null — поля не было). */
    private fun joinTree(
        base: JsonElement?, mine: JsonElement?, theirs: JsonElement?, known: Boolean, localWins: Boolean,
        groups: List<List<String>> = emptyList(), keepsSets: Boolean = false, name: String = "",
    ): JsonElement? {
        if (mine == theirs) return mine
        if (known) {
            if (mine == base) return theirs
            if (theirs == base) return mine
        }
        val winner = if (localWins) mine else theirs
        // Сколько раз покупали: покупки обоих устройств считаются.
        if (name == "bought.") {
            fun number(e: JsonElement?) = (e as? JsonPrimitive)?.longOrNull ?: 0
            val a = number(mine)
            val b = number(theirs)
            return JsonPrimitive(if (known) maxOf(0, a + b - number(base)) else maxOf(a, b))
        }
        if (mine is JsonObject && theirs is JsonObject) {
            val old = base as? JsonObject ?: JsonObject(emptyMap())
            val result = LinkedHashMap<String, JsonElement>()
            val done = HashSet<String>()
            for (group in groups) {
                val own = group.map { mine[it] }
                val foreign = group.map { theirs[it] }
                val earlier = group.map { old[it] }
                val fromLocal = when {
                    own == foreign -> localWins
                    known && own == earlier -> false
                    known && foreign == earlier -> true
                    else -> localWins
                }
                for (key in group) (if (fromLocal) mine[key] else theirs[key])?.let { result[key] = it }
                done += group
            }
            for (key in mine.keys + theirs.keys + old.keys) {
                if (key in done) continue
                joinTree(
                    old[key], mine[key], theirs[key], known, localWins, keepsSets = keepsSets,
                    name = if (name == "bought") "bought." else key,
                )?.let { result[key] = it }
            }
            return JsonObject(result)
        }
        if (mine is JsonArray && theirs is JsonArray) {
            val old = base as? JsonArray ?: JsonArray(emptyList())
            if (mine.all { id(it) != null } && theirs.all { id(it) != null }) return JsonArray(joinItems(old, mine, theirs, known, localWins))
            if (name !in setOf("labelIDs", "categoryIDs", "accountIDs", "photos", "history")) return winner
            return joinSet(old, mine, theirs, known, name, keepsSets) ?: winner
        }
        return winner
    }

    private fun id(element: JsonElement): String? = ((element as? JsonObject)?.get("id") as? JsonPrimitive)?.takeIf { it.isString }?.content

    /** Списки вещей с идентификаторами: вклады, досрочные платежи, покупки. */
    private fun joinItems(base: List<JsonElement>, mine: List<JsonElement>, theirs: List<JsonElement>, known: Boolean, localWins: Boolean): List<JsonElement> {
        fun table(items: List<JsonElement>) = LinkedHashMap<String, JsonElement>().apply { items.forEach { putIfAbsent(id(it).orEmpty(), it) } }
        val before = table(base)
        val own = table(mine)
        val foreign = table(theirs)
        // Пропало на другом устройстве: остаётся, только если здесь изменено. Отметка в корзине не считается.
        fun stays(item: JsonElement): Boolean {
            val old = before[id(item).orEmpty()]
            if (!known || old == null) return true
            fun fields(e: JsonElement) = (e as JsonObject).filterKeys { it != "done" }
            return fields(item) != fields(old)
        }
        val result = mutableListOf<JsonElement>()
        for (item in theirs) {
            val key = id(item).orEmpty()
            val here = own[key]
            if (here != null) joinTree(before[key], here, item, known && before[key] != null, localWins)?.let { result += it }
            else if (stays(item)) result += item
        }
        return result + mine.filter { id(it).orEmpty() !in foreign && stays(it) }
    }

    /** Списки без порядка: добавленное каждым добавлено, убранное убрано. Null — когда это не различить. */
    private fun joinSet(base: List<JsonElement>, mine: List<JsonElement>, theirs: List<JsonElement>, known: Boolean, name: String, keepsSets: Boolean): JsonElement? {
        if (!known && name != "photos" && name != "history") return null
        if (keepsSets && (base.isEmpty() || mine.isEmpty() || theirs.isEmpty())) return null
        val result = LinkedHashSet<JsonElement>()
        for (item in theirs + mine) {
            if (known && item in base && (item !in mine || item !in theirs)) continue
            result += item
        }
        return if (keepsSets && result.isEmpty()) null else JsonArray(result.toList())
    }

    // MARK: Отдельные объекты

    /** Платежи, записанные на обоих устройствах, — одни и те же, поэтому не складываются. */
    private fun count(earlier: Int?, mine: Int, theirs: Int): Int = when {
        earlier == null -> maxOf(mine, theirs)
        mine == earlier -> theirs
        theirs == earlier -> mine
        mine < earlier && theirs < earlier -> minOf(mine, theirs)
        else -> maxOf(mine, theirs)
    }

    private fun joinSchedules(earlier: PlannedPayment?, mine: PlannedPayment, theirs: PlannedPayment, payment: PlannedPayment): PlannedPayment {
        fun same(a: PlannedPayment, b: PlannedPayment) = a.startDate == b.startDate && a.repeatUnit == b.repeatUnit && a.repeatEvery == b.repeatEvery
        if (same(mine, theirs)) return payment.copy(handled = count(earlier?.handled, mine.handled, theirs.handled))
        // Счётчик принадлежит датам, по которым считали. Записанное на старых датах другим остаётся обработанным.
        val (kept, other) = if (same(payment, mine)) mine to theirs else theirs to mine
        var result = payment.copy(handled = kept.handled)
        val calendar = Book()
        val next = if (other.handled > (earlier?.handled ?: 0)) calendar.nextDate(other) else null
        if (next != null) result = result.copy(handled = maxOf(kept.handled, calendar.occurrencesHandled(result, next)))
        return result
    }

    private fun joinShopping(earlier: ShoppingList?, mine: ShoppingList, theirs: ShoppingList, list: ShoppingList): ShoppingList {
        val seen = HashSet<String>()
        return list.copy(
            items = withoutTwins(list.items, mine.items, theirs.items),
            staples = withoutTwins(list.staples, mine.staples, theirs.staples),
            history = list.history.filter { seen.add(it.trim().lowercase()) }.take(30),
        )
    }

    /** Одно и то же, записанное на обоих устройствах, — одна строка, если количество не спорит. */
    private fun withoutTwins(items: List<ShoppingItem>, mine: List<ShoppingItem>, theirs: List<ShoppingItem>): List<ShoppingItem> {
        val own = mine.map { it.id }.toSet()
        val foreign = theirs.map { it.id }.toSet()
        fun same(a: ShoppingItem, b: ShoppingItem) = a.name.trim().lowercase() == b.name.trim().lowercase() &&
            (a.quantity == b.quantity || a.quantity.isEmpty() || b.quantity.isEmpty())
        val result = mutableListOf<ShoppingItem>()
        for (item in items) {
            val twin = if (item.id in own && item.id !in foreign) result.indexOfFirst { it.id !in own && same(it, item) } else -1
            if (twin < 0) {
                result += item
            } else {
                val found = result[twin]
                result[twin] = found.copy(
                    quantity = found.quantity.ifEmpty { item.quantity },
                    price = found.price ?: item.price,
                    done = found.done && item.done,
                )
            }
        }
        return result
    }

    /** Вклады — правда, `saved` — их сумма. Снятое дважды ушло бы в минус: поправка выравнивает, одна на всех. */
    private fun recount(goal: Goal): Goal {
        var list = goal.deposits.orEmpty()
        val sum = list.sumOf { it.amount }
        var deposits = goal.deposits
        if (sum < 0) {
            val tag = list.map { it.id.track() }.sorted().joinToString("")
            list = list + GoalEntry(id = derivedId(goal.id, "goal.even.$tag"), date = list.maxOfOrNull { it.date } ?: now, amount = -sum)
            deposits = list
        }
        val saved = maxOf(0L, sum)
        val state = if (goal.state == GoalState.Reached && saved > 0) GoalState.Active else goal.state
        return goal.copy(deposits = deposits, saved = saved, state = state)
    }

    // MARK: После слияния

    /** Устройство, настроенное порознь, приносит ещё одни пустые «Наличные»: они убираются, пока не нужны. */
    private fun dropSpareCash(merged: Book): Book {
        var book = merged
        val known = base?.accounts.orEmpty().map { it.id }.toSet()
        for ((own, others) in listOf(local to remote, remote to local)) {
            val foreign = others.accounts.map { it.id }.toSet()
            for (account in own.accounts.filter { it.isStarting && it.id !in known && it.id !in foreign }) {
                if (book.accounts.size <= 1 || book.accounts.none { it.id in foreign } || book.uses(account.id)) continue
                book = book.copy(accounts = book.accounts.filter { it.id != account.id })
            }
        }
        return book
    }

    private fun Book.uses(id: Id): Boolean =
        records.any { it.accountID == id || it.toAccountID == id } || planned.any { it.accountID == id || it.toAccountID == id } ||
            debts.any { it.accountID == id } || loans.orEmpty().any { it.accountID == id } ||
            templates.any { it.accountID == id || it.toAccountID == id } || budgets.any { id in it.accountIDs }

    /** Ничто не указывает на пропавшее. Счёт возвращается, если другое устройство по нему писало: деньги не теряются. */
    private fun repair(merged: Book): Book {
        var book = merged
        val sources = listOfNotNull(local, remote, base)
        val accounts = book.accounts.map { it.id }.toMutableSet()
        val needed = book.debts.map { it.accountID } + book.loans.orEmpty().map { it.accountID } +
            book.records.map { it.accountID } + book.records.mapNotNull { it.toAccountID } +
            book.planned.map { it.accountID } + book.planned.mapNotNull { it.toAccountID }
        val returned = mutableListOf<Account>()
        for (id in needed) {
            if (id in accounts) continue
            val account = sources.firstNotNullOfOrNull { it.account(id) } ?: continue
            returned += account
            accounts += id
        }
        book = book.copy(accounts = book.accounts + returned)

        // Только два уровня: пропавший родитель или ставший подкатегорией оставляет категорию наверху.
        val tree = book.categories.toMutableList()
        for (index in tree.indices) {
            val parentID = tree[index].parentID ?: continue
            val parent = tree.firstOrNull { it.id == parentID }
            tree[index] = if (parent != null && parent.parentID == null && parent.id != tree[index].id) tree[index].copy(kind = parent.kind)
            else tree[index].copy(parentID = null)
        }
        book = book.copy(categories = tree)
        val categories = tree.map { it.id }.toSet()
        val replaced = HashMap<Id, Id?>()
        fun category(id: Id?): Id? {
            if (id == null || id in categories) return id
            if (id in replaced) return replaced[id]
            // Как при удалении вручную: записи переходят к родителю.
            val parent = sources.firstNotNullOfOrNull { it.category(id) }?.parentID
            return parent?.takeIf { it in categories }.also { replaced[id] = it }
        }
        val labels = book.labels.map { it.id }.toSet()
        val planned = book.planned.map { it.id }.toSet()
        val debts = book.debts.map { it.id }.toSet()
        val loans = book.loans.orEmpty().map { it.id }.toSet()
        val goals = book.goals.map { it.id }.toSet()
        book = book.copy(
            records = book.records.map { r ->
                r.copy(
                    categoryID = category(r.categoryID),
                    labelIDs = r.labelIDs.filter { it in labels },
                    plannedPaymentID = r.plannedPaymentID?.takeIf { it in planned },
                    debtID = r.debtID?.takeIf { it in debts },
                    loanID = r.loanID?.takeIf { it in loans },
                    goalID = r.goalID?.takeIf { it in goals },
                )
            },
            planned = book.planned.map { p -> p.copy(categoryID = category(p.categoryID), labelIDs = p.labelIDs.filter { it in labels }) },
            templates = book.templates.map { t ->
                t.copy(
                    categoryID = category(t.categoryID), labelIDs = t.labelIDs.filter { it in labels },
                    accountID = t.accountID?.takeIf { it in accounts }, toAccountID = t.toAccountID?.takeIf { it in accounts },
                )
            },
        )
        val gone = book.budgets.flatMap { it.categoryIDs + it.accountIDs + it.labelIDs }.toSet() - accounts - categories - labels
        book = book.copy(
            // Бюджет, оставшийся без единственного фильтра, считал бы всё, поэтому он уходит.
            budgets = book.budgets.filterNot { b -> listOf(b.categoryIDs, b.accountIDs, b.labelIDs).any { it.isNotEmpty() && gone.containsAll(it) } }
                .map { b ->
                    b.copy(
                        categoryIDs = b.categoryIDs.filter { it !in gone }, accountIDs = b.accountIDs.filter { it !in gone },
                        labelIDs = b.labelIDs.filter { it !in gone },
                    )
                },
        )

        // У каждого счёта есть валюта, и основная всегда стоит единицу.
        val currencies = book.currencies.toMutableList()
        for (code in listOf(book.baseCurrency) + book.accounts.map { it.currency }) {
            if (currencies.any { it.code == code }) continue
            currencies += sources.firstNotNullOfOrNull { s -> s.currencies.firstOrNull { it.code == code } } ?: Currency(code, BigDecimal.ONE)
        }
        val index = currencies.indexOfFirst { it.code == book.baseCurrency }
        if (index >= 0) currencies[index] = currencies[index].copy(rate = BigDecimal.ONE)
        if (book.accounts.isEmpty()) currencies.retainAll { it.code == book.baseCurrency }
        return book.copy(currencies = currencies)
    }

    /** Возвраты порознь могут вместе закрыть долг, а удалённый на другом устройстве возврат — открыть снова. */
    private fun settleDebts(merged: Book): Book {
        if (merged.debts.isEmpty()) return merged
        fun light(book: Book) = book.copy(records = book.records.filter { it.debtID != null })
        val all = light(merged)
        val sides = listOf(light(local), light(remote))
        return merged.copy(debts = merged.debts.map { debt ->
            val own = sides.mapNotNull { side ->
                side.debts.firstOrNull { it.id == debt.id }?.let { Triple(it, side.repaid(it), side.remaining(it)) }
            }
            val repaid = all.repaid(debt)
            val left = all.remaining(debt)
            var state = debt.state
            if (state == DebtState.Active && left == 0L && own.isNotEmpty() && own.all { it.third > 0 }) {
                state = DebtState.Closed
            } else if (state == DebtState.Closed && left > 0) {
                val closed = own.filter { it.first.state == DebtState.Closed }
                if (closed.isNotEmpty() && closed.all { repaid < it.second || debt.amount > it.first.amount }) state = DebtState.Active
            }
            debt.copy(state = state)
        })
    }

    /** Отметки обеих книг без того, что снова живо, и без устаревших. */
    private fun trace(book: Book): List<Tombstone>? {
        val alive = HashSet<String>()
        fun <T> add(kind: Kind<T>, items: List<T>) = items.forEach { alive += kind.stone(it) }
        add(CURRENCY, book.currencies); add(ACCOUNT, book.accounts); add(CATEGORY, book.categories); add(RECORD, book.records)
        add(LABEL, book.labels); add(TEMPLATE, book.templates); add(BUDGET, book.budgets); add(PLANNED, book.planned)
        add(GOAL, book.goals); add(DEBT, book.debts); add(LOAN, book.loans.orEmpty()); add(SHOPPING, book.shopping.orEmpty())
        val own = local.deleted.orEmpty().filter { base != null || it.kind != EVERYTHING }
        val latest = LinkedHashMap<String, Tombstone>()
        for (stone in remote.deleted.orEmpty() + own) {
            val key = stone.kind + ":" + stone.id
            if (key in alive || Duration.between(stone.date, now) >= Duration.ofDays(365)) continue
            val known = latest[key]
            if (known == null || stone.date > known.date) latest[key] = stone
        }
        return latest.values.toList().ifEmpty { null }
    }
}
