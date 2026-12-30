package com.azizov.hamyon.logic

import java.math.BigDecimal
import java.math.MathContext
import java.time.Instant
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToLong

// MARK: - Поиск и валюты

fun Book.account(id: Id?): Account? = id?.let { key -> accounts.firstOrNull { it.id == key } }

fun Book.category(id: Id?): Category? = id?.let { key -> categories.firstOrNull { it.id == key } }

fun Book.label(id: Id): RecordLabel? = labels.firstOrNull { it.id == id }

/** Счета в порядке пользователя; архивные только по просьбе. */
fun Book.sortedAccounts(includeArchived: Boolean = false): List<Account> =
    accounts.filter { includeArchived || !it.archived }.sortedWith(compareBy({ it.order }, { it.name }))

fun Book.topCategories(kind: CategoryKind): List<Category> =
    categories.filter { it.parentID == null && it.kind == kind }

fun Book.children(id: Id): List<Category> = categories.filter { it.parentID == id }

/** Категория верхнего уровня, под которой запись считается в диаграммах. */
fun Book.rootCategory(id: Id?): Category? {
    val category = category(id) ?: return null
    return category.parentID?.let { category(it) } ?: category
}

/** Сама категория и все её подкатегории, для фильтров и бюджетов. */
fun Book.expandCategories(ids: Collection<Id>): Set<Id> {
    val result = ids.toMutableSet()
    for (id in ids) result += children(id).map { it.id }
    return result
}

/**
 * Нажатие на категорию в множественном выборе (бюджеты). Отметить можно любое число категорий.
 * Нажатие на родителя отмечает только его — это вся категория, с подкатегориями (или снимает всё семейство);
 * нажатие на подкатегорию отмечает только её вместо всей категории. Сняли последнюю выбранную — снова вся категория.
 */
fun Book.toggling(id: Id, selection: List<Id>): List<Id> {
    val category = category(id) ?: return selection
    val result = selection.filter { category(it) != null }.toMutableList()
    val parentID = category.parentID
    if (parentID != null) {
        if (id in result) result.removeAll { it == id } else result += id
        val siblings = children(parentID).map { it.id }
        result.removeAll { it == parentID }
        if (siblings.isNotEmpty() && siblings.all { it in result }) result += parentID
        else if (parentID !in selection && id in selection && siblings.none { it in result }) result += parentID
    } else {
        val family = children(id).map { it.id } + id
        if (family.any { it in result }) result.removeAll { it in family } else result += id
    }
    return result
}

/** Категории бюджета для значков: подкатегория опускается, если отмечен и её родитель. */
fun Book.budgetCategories(budget: Budget): List<Category> {
    val chosen = budget.categoryIDs.mapNotNull { category(it) }
    val ids = chosen.map { it.id }.toSet()
    return chosen.filter { it.parentID?.let { p -> p in ids } != true }
}

fun Book.rate(code: String): BigDecimal {
    if (code == baseCurrency) return BigDecimal.ONE
    return currencies.firstOrNull { it.code == code }?.rate ?: BigDecimal.ONE
}

/** Сумма в одной валюте, пересчитанная в другую через основную и округлённая до минимальных единиц. */
fun Book.convert(amount: Minor, from: String, to: String): Minor {
    if (from == to) return amount
    return Money.minor(Money.decimal(amount).multiply(rate(from)).divide(rate(to), MC))
}

/** Сумма в валюте `code`, пересчитанная в основную. */
fun Book.toBase(amount: Minor, code: String): Minor =
    if (code == baseCurrency) amount else Money.minor(Money.decimal(amount).multiply(rate(code)))

fun Book.currencyOf(accountID: Id?): String = account(accountID)?.currency ?: baseCurrency

/** Точность вычислений как у `Decimal` на iPhone (38 цифр). */
internal val MC = MathContext(38)

// MARK: - Основная валюта

/**
 * Делает другую валюту основной. Курсы пересчитываются к ней, суммы в основной валюте (бюджеты, цели, цены покупок)
 * переводятся; записи и счета сохраняют свои валюты. Нужен курс новой основной. Null, если его нет.
 */
fun Book.changeBaseCurrency(code: String): Book? {
    if (code == baseCurrency) return null
    val newRate = currencies.firstOrNull { it.code == code }?.rate ?: return null
    if (newRate.signum() <= 0) return null
    return restate(code, newRate)
}

/** Переводит всю книгу в валюту `code`, единица которой стоит `newRate` нынешней основной. */
fun Book.restate(code: String, newRate: BigDecimal): Book {
    if (code == baseCurrency || newRate.signum() <= 0) return this
    fun restate(amount: Minor): Minor = Money.minor(Money.decimal(amount).divide(newRate, MC))
    val all = if (currencies.any { it.code == code }) currencies else currencies + Currency(code, newRate)
    val newCurrencies = all.map {
        it.copy(rate = if (it.code == code) BigDecimal.ONE else it.rate.divide(newRate, MC))
    }
    val newBudgets = budgets.map { it.copy(amount = restate(it.amount)) }
    val newGoals = goals.map { goal ->
        var g = goal.copy(target = restate(goal.target), saved = restate(goal.saved))
        g.deposits?.let { deposits ->
            val restated = deposits.map { it.copy(amount = restate(it.amount)) }
            // Округлённые по одному, вклады могут расходиться с итогом на дирам: итог следует за ними.
            g = g.copy(deposits = restated, saved = restated.sumOf { it.amount })
        }
        g
    }
    val newShopping = shopping?.map { list ->
        list.copy(
            items = list.items.map { it.copy(price = it.price?.let(::restate)) },
            staples = list.staples.map { it.copy(price = it.price?.let(::restate)) },
            prices = list.prices.mapValues { restate(it.value) },
        )
    }
    // Записи сохраняют свою ценность: их курсы пересчитываются к новой основной.
    val oldBase = baseCurrency
    val newRecords = records.map { record ->
        val currency = currencyOf(record.accountID)
        val rate = record.rate
        when {
            currency == code -> record.copy(rate = null)
            rate != null -> record.copy(rate = rate.divide(newRate, MC))
            currency == oldBase -> record.copy(rate = BigDecimal.ONE.divide(newRate, MC))
            else -> record
        }
    }
    return copy(
        currencies = newCurrencies, budgets = newBudgets, goals = newGoals,
        records = newRecords, baseCurrency = code, shopping = newShopping,
    )
}

// MARK: - Остатки

/** Как запись меняет остаток одного счёта, в валюте этого счёта. */
fun Book.effect(record: Record, accountID: Id): Minor = when (record.type) {
    RecordType.Expense -> if (record.accountID == accountID) -record.amount else 0
    RecordType.Income -> if (record.accountID == accountID) record.amount else 0
    RecordType.Transfer -> {
        var change = 0L
        if (record.accountID == accountID) change -= record.amount
        if (record.toAccountID == accountID) change += record.toAmount ?: record.amount
        change
    }
}

/**
 * Начальный остаток плюс все записи до `date`. Если null — по конец сегодняшнего дня: запись с будущей датой
 * меняет остаток только в свой день.
 */
fun Book.balance(accountID: Id, at: Instant? = null, now: Instant = Instant.now()): Minor {
    val account = account(accountID) ?: return 0
    val limit = at ?: now.endOfDay
    var sum = account.initialBalance
    for (record in records) {
        if (record.date < limit) sum += effect(record, accountID)
    }
    return sum
}

/** Что изменят на счёте записи с датой позже сегодняшней; null, если их нет. */
fun Book.expected(accountID: Id, now: Instant = Instant.now()): Minor? {
    val end = now.endOfDay
    val ahead = records.filter { it.date >= end && (it.accountID == accountID || it.toAccountID == accountID) }
    return if (ahead.isEmpty()) null else ahead.sumOf { effect(it, accountID) }
}

/** Остаток счёта сразу после каждой его записи, от старых к новым, как в банковской выписке. */
fun Book.runningBalances(accountID: Id): Map<Id, Minor> {
    val account = account(accountID) ?: return emptyMap()
    val ordered = records.withIndex()
        .filter { it.value.accountID == accountID || it.value.toAccountID == accountID }
        .sortedWith(compareBy({ it.value.date }, { it.index }))
    var balance = account.initialBalance
    val result = LinkedHashMap<Id, Minor>()
    for ((_, record) in ordered) {
        balance += effect(record, accountID)
        result[record.id] = balance
    }
    return result
}

/** Счета, которые входят в итоги: не архивные и не «вне статистики». */
val Book.statsAccountIDs: Set<Id>
    get() = accounts.filter { !it.archived && !it.excludedFromStats }.map { it.id }.toSet()

/** Сумма учитываемых счетов в основной валюте до `date` (по конец сегодняшнего дня, если null). */
fun Book.totalBalance(at: Instant? = null, ids: Set<Id>? = null, now: Instant = Instant.now()): Minor {
    val counted = ids ?: statsAccountIDs
    return accounts.filter { it.id in counted }.sumOf { toBase(balance(it.id, at, now), it.currency) }
}

// MARK: - Сумма, введённая вручную

/** Откуда деньги на новом счёте. */
sealed interface OpeningMoney {
    /** Были до начала учёта: это начальный остаток. */
    data object Existing : OpeningMoney
    /** Доход сегодняшним числом, в «Другой доход». */
    data object Income : OpeningMoney
    /** Перевод сегодняшним числом с другого счёта. */
    data class Transfer(val from: Id) : OpeningMoney
}

/** Добавляет счёт, на котором сейчас `amount`. Долг (сумма меньше нуля) всегда остаётся начальным остатком. */
fun Book.open(account: Account, amount: Minor, money: OpeningMoney, now: Instant = Instant.now()): Book {
    val new = account.copy(order = (accounts.maxOfOrNull { it.order } ?: -1) + 1, initialBalance = 0)
    val opened = copy(accounts = accounts + new)
    if (amount > 0 && money is OpeningMoney.Income) {
        val (book, category) = opened.otherCategory(CategoryKind.Income)
        return book.copy(records = book.records + Record(type = RecordType.Income, amount = amount, accountID = new.id, categoryID = category, date = now))
    }
    if (amount > 0 && money is OpeningMoney.Transfer && account(money.from) != null) {
        val currency = currencyOf(money.from)
        val taken = convert(amount, new.currency, currency)
        return opened.copy(records = opened.records + Record(
            type = RecordType.Transfer, amount = taken, accountID = money.from, toAccountID = new.id,
            toAmount = if (currency == new.currency) null else amount, date = now,
        ))
    }
    return copy(accounts = accounts + new.copy(initialBalance = amount))
}

/**
 * На счёте сегодня должно быть `amount`. С `recorded` разница пишется сегодняшним доходом или расходом, иначе
 * сдвигается начальный остаток, а с ним остаток каждого прошлого дня.
 */
fun Book.setBalance(accountID: Id, amount: Minor, recorded: Boolean, now: Instant = Instant.now()): Book {
    if (account(accountID) == null) return this
    val difference = amount - balance(accountID, now = now)
    if (difference == 0L) return this
    if (!recorded) return copy(accounts = accounts.map { if (it.id == accountID) it.copy(initialBalance = it.initialBalance + difference) else it })
    val more = difference > 0
    val (book, category) = otherCategory(if (more) CategoryKind.Income else CategoryKind.Expense)
    return book.copy(records = book.records + Record(
        type = if (more) RecordType.Income else RecordType.Expense, amount = abs(difference), accountID = accountID,
        categoryID = category, date = now, note = Language.tr("Изменение суммы на счёте"),
    ))
}

// MARK: - Итог периода

/** Что было на счетах, что изменил период и что осталось: `start + income − expense + other = end`. */
data class PeriodResult(
    val start: Minor,
    val income: Minor,
    val expense: Minor,
    val end: Minor,
    /** В периоде есть записи с датой позже сегодняшней: `end` ещё впереди. */
    val isAhead: Boolean,
) {
    /**
     * Что не объясняют доходы и расходы: записи на счетах вне статистики, переводы на них и с них, и валюта,
     * которую остаток считает по сегодняшнему курсу, а запись по своему.
     */
    val other: Minor get() = end - start - income + expense
}

/** Суммы периода между остатком до него и остатком после; записи с будущей датой входят, как и в доходы и расходы. */
fun Book.result(range: DateRange, now: Instant = Instant.now()): PeriodResult {
    val inside = records.filter { it.date in range }
    return PeriodResult(
        start = totalBalance(at = range.start),
        income = inside.filter { it.type == RecordType.Income }.sumOf { inBase(it) },
        expense = inside.filter { it.type == RecordType.Expense }.sumOf { inBase(it) },
        end = totalBalance(at = range.end),
        isAhead = inside.any { it.date >= now.endOfDay },
    )
}

class CurrencyAmount(val currency: String, val amount: Minor)

/**
 * Те же деньги, что в [totalBalance], без пересчёта: сумма по каждой валюте, основная первой, дальше крупные.
 * Валюты, где пусто, пропускаются.
 */
fun Book.balancesByCurrency(now: Instant = Instant.now()): List<CurrencyAmount> {
    val ids = statsAccountIDs
    val sums = LinkedHashMap<String, Minor>()
    for (account in accounts) if (account.id in ids) sums[account.currency] = (sums[account.currency] ?: 0) + balance(account.id, now = now)
    return sums.filter { it.value != 0L }.map { CurrencyAmount(it.key, it.value) }
        .sortedWith(
            compareByDescending<CurrencyAmount> { it.currency == baseCurrency }
                .thenByDescending { abs(toBase(it.amount, it.currency)) }
                .thenBy { it.currency },
        )
}

// MARK: - Фильтры

data class RecordFilter(
    val range: DateRange = DateRange.Everything,
    /** Пусто — все счета. */
    val accountIDs: Set<Id> = emptySet(),
    /** Пусто — все категории. Родители включают подкатегории. */
    val categoryIDs: Set<Id> = emptySet(),
    val labelIDs: Set<Id> = emptySet(),
    val types: Set<RecordType> = emptySet(),
    val text: String = "",
    /** Число в тексте находит и записи с такой суммой. Функция подписки; поиск по тексту бесплатный. */
    val searchAmounts: Boolean = true,
) {
    val isNarrowed: Boolean get() = accountIDs.isNotEmpty() || categoryIDs.isNotEmpty() || labelIDs.isNotEmpty() || types.isNotEmpty()
}

/** Подходящие записи, новые первыми. */
fun Book.records(filter: RecordFilter): List<Record> {
    val categoriesSet = expandCategories(filter.categoryIDs)
    val needle = filter.text.trim().lowercase()
    // «450» или «1 500,5» находит и записи с точно такой суммой, в любой из их валют.
    val amountNeedle = if (filter.searchAmounts) Money.parse(needle)?.takeIf { it > 0 } else null
    return records.filter { record ->
        if (record.date !in filter.range) return@filter false
        if (filter.accountIDs.isNotEmpty() && record.accountID !in filter.accountIDs &&
            record.toAccountID?.let { it in filter.accountIDs } != true) return@filter false
        if (categoriesSet.isNotEmpty() && record.categoryID?.let { it in categoriesSet } != true) return@filter false
        if (filter.labelIDs.isNotEmpty() && filter.labelIDs.none { it in record.labelIDs }) return@filter false
        if (filter.types.isNotEmpty() && record.type !in filter.types) return@filter false
        if (needle.isNotEmpty()) {
            val haystack = listOf(record.note, record.payee, category(record.categoryID)?.name ?: "").joinToString(" ").lowercase()
            val amountMatches = amountNeedle?.let { it == record.amount || it == record.originalAmount || it == record.toAmount } ?: false
            if (needle !in haystack && !amountMatches) return@filter false
        }
        true
    }.sortedByDescending { it.date }
}

class DayGroup(val day: Instant, val records: List<Record>)

/** Записи по дням, новый день первым. */
fun Book.groupedByDay(records: List<Record>): List<DayGroup> =
    records.groupBy { it.date.startOfDay }.entries.sortedByDescending { it.key }
        .map { DayGroup(it.key, it.value.sortedByDescending { r -> r.date }) }

/** Знаковая сумма набора записей в основной валюте; переводы не считаются (они двигают деньги, а не тратят). */
fun Book.net(records: List<Record>): Minor = records.sumOf { record ->
    val value = inBase(record)
    when (record.type) {
        RecordType.Expense -> -value
        RecordType.Income -> value
        RecordType.Transfer -> 0L
    }
}

// MARK: - Статистика

class CategoryShare(val category: Category?, val amount: Minor, val share: Double)

class FlowPoint(val start: Instant, val income: Minor, val expense: Minor)

class BalancePoint(val date: Instant, val balance: Minor)

/** Записи, которые считаются в статистике: в промежутке, на учитываемых счетах, не переводы. */
fun Book.statRecords(range: DateRange, accounts: Set<Id>? = null): List<Record> {
    val ids = accounts ?: statsAccountIDs
    return records.filter { it.type != RecordType.Transfer && it.date in range && it.accountID in ids }
}

fun Book.total(type: RecordType, range: DateRange, accounts: Set<Id>? = null): Minor =
    statRecords(range, accounts).filter { it.type == type }.sumOf { inBase(it) }

/** Расходы (или доходы) по категориям верхнего уровня, крупные первыми, доли в сумме дают 1. */
fun Book.structure(type: RecordType, range: DateRange, accounts: Set<Id>? = null): List<CategoryShare> {
    val sums = LinkedHashMap<Id?, Minor>()
    for (record in statRecords(range, accounts)) {
        if (record.type != type) continue
        val key = rootCategory(record.categoryID)?.id
        sums[key] = (sums[key] ?: 0L) + inBase(record)
    }
    val total = sums.values.sum()
    if (total <= 0) return emptyList()
    return sums.map { CategoryShare(category(it.key), it.value, it.value.toDouble() / total.toDouble()) }
        .sortedByDescending { it.amount }
}

/** Приход и уход по отрезкам (день, а для длинного периода — месяц). */
fun Book.cashFlow(period: Period, accounts: Set<Id>? = null, now: Instant = Instant.now()): List<FlowPoint> {
    val calendar = AppCalendar.current
    var range = period.range(calendar)
    if (period.mode == PeriodMode.All) {
        val first = records.minOfOrNull { it.date } ?: return emptyList()
        range = DateRange(first, now)
    }
    val unit = if (period.flowsByMonth) ChronoUnit.MONTHS else ChronoUnit.DAYS
    val points = mutableListOf<FlowPoint>()
    // Целые календарные месяцы, даже если период начинается с середины.
    var cursor = if (unit == ChronoUnit.MONTHS) calendar.monthRange(range.start).start else range.start
    val counted = statRecords(range, accounts)
    while (cursor < range.end && points.size < 400) {
        val next = calendar.plus(cursor, 1, unit)
        val bucket = DateRange(cursor, next)
        val inBucket = counted.filter { it.date in bucket }
        points += FlowPoint(
            start = cursor,
            income = inBucket.filter { it.type == RecordType.Income }.sumOf { inBase(it) },
            expense = inBucket.filter { it.type == RecordType.Expense }.sumOf { inBase(it) },
        )
        cursor = next
    }
    return points
}

/** Общий остаток на конец каждого дня периода (до сегодняшнего для текущего). */
fun Book.balanceTrend(period: Period, accounts: Set<Id>? = null, now: Instant = Instant.now()): List<BalancePoint> {
    val calendar = AppCalendar.current
    var range = period.range(calendar)
    if (period.mode == PeriodMode.All) {
        val first = records.minOfOrNull { it.date } ?: return emptyList()
        range = DateRange(first.startOfDay, now.endOfDay)
    }
    val last = minOf(range.end, now.endOfDay)
    val unit = if (range.days(calendar) > 120) ChronoUnit.WEEKS else ChronoUnit.DAYS
    val points = mutableListOf<BalancePoint>()
    var cursor = range.start
    while (cursor < last && points.size < 400) {
        val next = minOf(calendar.plus(cursor, 1, unit), last)
        points += BalancePoint(cursor, totalBalance(next, accounts))
        cursor = next
    }
    return points
}

/** Изменение к предыдущему периоду: (текущий − прежний) ÷ |прежний| × 100. Null, если прежний ноль. */
fun changeAgainst(current: Minor, previous: Minor): Double? {
    if (previous == 0L) return null
    return (current - previous).toDouble() / abs(previous).toDouble() * 100
}

// MARK: - Прогноз

class BalanceForecast(
    /** Учитываемый остаток сегодня. */
    val now: Minor,
    /** Платежи по кредитам до конца периода: ноль или меньше. */
    val loans: Minor,
    /** Все плановые платежи до конца периода, доходы минус расходы. */
    val planned: Minor,
    /** Уже внесённые записи с будущей датой, до конца периода, доходы минус расходы. */
    val scheduled: Minor,
    /** Часть плановых расходов, лежащая внутри идущего бюджета (положительная сумма): бюджет её уже покрывает. */
    val plannedInBudgets: Minor,
    /** Долги, которые должен пользователь и срок которых до конца периода: ноль или меньше. */
    val debts: Minor,
    /** Обычные траты (не плановые платежи, долги, кредиты и вклады в цели) на оставшиеся дни в темпе 30 дней: ноль или меньше. */
    val usual: Minor,
    /** Сколько ещё держат идущие бюджеты на остаток периода, плановые платежи внутри них включены: ноль или меньше. */
    val budgets: Minor,
    /** Траты вне бюджетов на оставшиеся дни в том же темпе: ноль или меньше. */
    val uncovered: Minor,
    val daysLeft: Int,
) {
    /** Плановые платежи, которые не лежат ни в одном бюджете (со знаком: расходы отрицательные). */
    val plannedOutside: Minor get() = planned + plannedInBudgets
    /** Куда идёт остаток, если обычные траты продолжатся в обычном темпе. */
    val end: Minor get() = now + loans + planned + scheduled + debts + usual
    /** Что остаётся на счетах, когда отложены все платежи, долги, бюджеты и траты вне бюджетов. */
    val remainder: Minor get() = now + loans + scheduled + debts + budgets + plannedOutside + uncovered
    /** Сколько из остатка предлагается отложить на цели. */
    val savings: Minor get() = if (remainder > 0) Math.floor(remainder.toDouble() * SAVINGS_SHARE).toLong() else 0

    /** Доля `savings`, приходящаяся на `days` дней из оставшихся; вниз, чтобы не обещать лишнего. */
    fun savingsFor(days: Int): Minor = if (days >= daysLeft) savings else savings * days / daysLeft

    companion object {
        /** Доля остатка, которую предлагается отложить на цели; остальное остаётся запасом. */
        const val SAVINGS_SHARE = 0.2
    }
}

/**
 * Куда идёт учитываемый остаток к концу `range` и сколько из него можно отложить на цели.
 * Каждое обязательство считается один раз: плановый платёж берётся целиком, а бюджет только на остаток сверх
 * плановых платежей внутри него, поэтому «интернет 100» в бюджете и платежом это 100, а не 200.
 * Деньги, которые придут вне планов, и выданные в долг не учитываются. Null, если промежуток уже прошёл.
 */
fun Book.forecast(range: DateRange, accounts: Set<Id>? = null, now: Instant = Instant.now()): BalanceForecast? {
    if (range.end <= now || range.end == DateRange.Everything.end) return null
    val ids = accounts ?: statsAccountIDs
    val calendar = AppCalendar.current
    val today = now.startOfDay
    // От сегодня, даже если период начинается позже: по пути к нему деньги тоже тратятся.
    val rest = DateRange(today, range.end)
    // Всё, что ещё не записано и не пропущено до конца периода, просроченные платежи тоже: эти деньги ещё сдвинутся.
    val due = DateRange(Instant.MIN, range.end)
    val running = budgets.filter { now in budgetRange(it, now) }

    var plannedSum = 0L
    var inBudgets = 0L
    for (payment in planned) {
        if (payment.type == RecordType.Transfer || payment.accountID !in ids) continue
        val value = toBase(payment.amount, currencyOf(payment.accountID)) * occurrences(payment, due).size.toLong()
        plannedSum += if (payment.type == RecordType.Income) value else -value
        if (payment.type == RecordType.Expense &&
            running.any { matches(it, RecordType.Expense, payment.accountID, payment.categoryID, payment.labelIDs) }
        ) inBudgets += value
    }

    // Плановый перевод между учитываемым счётом и счётом вне статистики тоже меняет остаток.
    for (payment in planned) {
        if (payment.type != RecordType.Transfer) continue
        val leaves = payment.accountID in ids
        val arrives = payment.toAccountID?.let { it in ids } ?: false
        if (leaves == arrives) continue
        val value = toBase(payment.amount, currencyOf(payment.accountID)) * occurrences(payment, due).size.toLong()
        plannedSum += if (arrives) value else -value
    }

    val loansSum = -loanPayments(due, ids)

    // Долги, которые должен пользователь и вернуть до конца периода (просроченные тоже).
    var debtsSum = 0L
    for (debt in debts) {
        if (debt.state != DebtState.Active || debt.direction != DebtDirection.Borrowed || debt.accountID !in ids) continue
        val dueDate = debt.dueDate ?: continue
        if (dueDate >= range.end) continue
        debtsSum -= toBase(remaining(debt), currencyOf(debt.accountID))
    }

    val days = rest.days(calendar)
    val budgetsLeft = budgetReserve(range.end, now)

    val lookBack = DateRange(calendar.plus(today, -30, ChronoUnit.DAYS), today)
    val spending = statRecords(lookBack, ids).filter {
        it.type == RecordType.Expense && it.plannedPaymentID == null && it.debtID == null && it.loanID == null && it.goalID == null
    }
    var usual = 0L
    var uncovered = 0L
    val first = spending.minOfOrNull { it.date }
    if (first != null) {
        // У нового пользователя меньше 30 дней истории: делим на реально прошедшие дни.
        val span = minOf(30, maxOf(1, DateRange(first.startOfDay, today).days(calendar))).toDouble()
        val outside = spending.filter { record ->
            running.none { matches(it, record.type, record.accountID, record.categoryID, record.labelIDs) }
        }
        val total = spending.sumOf { inBase(it) }
        val outsideTotal = outside.sumOf { inBase(it) }
        usual = -(total.toDouble() / span * days.toDouble()).roundHalfAway()
        uncovered = -(outsideTotal.toDouble() / span * days.toDouble()).roundHalfAway()
    }
    val balance = totalBalance(now.endOfDay, ids)
    return BalanceForecast(
        now = balance, loans = loansSum, planned = plannedSum, scheduled = totalBalance(range.end, ids) - balance,
        plannedInBudgets = inBudgets,
        debts = debtsSum, usual = usual, budgets = -(budgetsLeft + inBudgets), uncovered = uncovered, daysLeft = days,
    )
}

/**
 * Сколько ещё позволяют потратить до `end` бюджеты, которые идут сейчас, не считая плановых платежей
 * внутри них (их берут отдельно). Не меньше нуля. Бюджет целиком внутри более широкого с тем же периодом
 * пропускается: его траты уже ограничены там.
 */
private fun Book.budgetReserve(end: Instant, now: Instant): Minor {
    val calendar = AppCalendar.current
    val daysLeft = DateRange(now.startOfDay, end).days(calendar)
    val running = budgets.filter { now in budgetRange(it, now) }
    var total = 0L
    for ((index, budget) in running.withIndex()) {
        val skipped = running.withIndex().any { (otherIndex, other) ->
            otherIndex != index && other.period == budget.period && covers(other, budget) &&
                (!covers(budget, other) || otherIndex < index)
        }
        if (skipped) continue
        val status = status(budget, now)
        val free = maxOf(0L, status.limit - status.spent - status.planned)
        val left = maxOf(1, DateRange(now.startOfDay, status.range.end).days(calendar))
        total += when (budget.period) {
            // Остаток этой недели или месяца и тот же лимит на следующие.
            BudgetPeriod.Week, BudgetPeriod.Month -> free + laterReserve(budget, status.range.end, end)
            // Равномерно на то, что осталось от бюджета.
            BudgetPeriod.Year, BudgetPeriod.Once -> (free.toDouble() * minOf(1.0, daysLeft.toDouble() / left.toDouble())).roundHalfAway()
        }
    }
    return total
}

/** Лимиты следующих периодов повторяющегося бюджета, последний по доле дней, каждый без плановых платежей внутри. */
private fun Book.laterReserve(budget: Budget, start: Instant, end: Instant): Minor {
    if (start >= end) return 0
    val rest = DateRange(start, end)
    val due = planned
        .filter { matches(budget, it.type, it.accountID, it.categoryID, it.labelIDs) }
        .flatMap { payment ->
            val value = toBase(payment.amount, currencyOf(payment.accountID))
            occurrences(payment, rest).map { it to value }
        }
    var total = 0L
    var cursor = start
    while (cursor < end) {
        val whole = budgetRange(budget, cursor)
        if (whole.end <= cursor) break
        val part = DateRange(cursor, minOf(whole.end, end))
        val limit = (budget.amount.toDouble() * part.days() / maxOf(1, whole.days())).roundHalfAway()
        total += maxOf(0L, limit - due.sumOf { if (it.first in part) it.second else 0L })
        cursor = whole.end
    }
    return total
}

/** Верно, когда всё, что считает `narrow`, считает и `broad`. */
private fun Book.covers(broad: Budget, narrow: Budget): Boolean {
    val accountsOk = broad.accountIDs.isEmpty() || (narrow.accountIDs.isNotEmpty() && broad.accountIDs.containsAll(narrow.accountIDs))
    val categoriesOk = broad.categoryIDs.isEmpty() ||
        (narrow.categoryIDs.isNotEmpty() && expandCategories(broad.categoryIDs).containsAll(expandCategories(narrow.categoryIDs)))
    val labelsOk = broad.labelIDs.isEmpty() || (narrow.labelIDs.isNotEmpty() && broad.labelIDs.containsAll(narrow.labelIDs))
    return accountsOk && categoriesOk && labelsOk
}

/** Округление до целого, половина — от нуля (как `.rounded()` в Swift). */
internal fun Double.roundHalfAway(): Long = if (this >= 0) Math.floor(this + 0.5).toLong() else -Math.floor(-this + 0.5).toLong()

// MARK: - Бюджеты

class BudgetStatus(
    val range: DateRange,
    val limit: Minor,
    val spent: Minor,
    /** Плановые платежи, которые ещё предстоят в периоде. */
    val planned: Minor,
    /** Остаток обычных трат по среднему трёх прошлых периодов. */
    val usual: Minor,
) {
    val remaining: Minor get() = limit - spent

    /** Сколько остаётся, когда плановые платежи периода оплачены: просто число, без догадок. */
    val freeAfterPlanned: Minor get() = limit - spent - planned
    val predicted: Minor get() = spent + planned + usual
    val expectedBalance: Minor get() = limit - predicted
    val progress: Double get() = if (limit > 0) spent.toDouble() / limit.toDouble() else 0.0
}

fun Book.budgetRange(budget: Budget, at: Instant): DateRange {
    val calendar = AppCalendar.current
    return when (budget.period) {
        BudgetPeriod.Week -> Period(PeriodMode.Week, at).range(calendar)
        BudgetPeriod.Month -> Period(PeriodMode.Month, at).range(calendar)
        BudgetPeriod.Year -> Period(PeriodMode.Year, at).range(calendar)
        BudgetPeriod.Once -> {
            val start = (budget.start ?: at).startOfDay
            val endDay = (budget.end ?: at).startOfDay
            DateRange(start, calendar.plus(endDay, 1, ChronoUnit.DAYS))
        }
    }
}

/** `categories` — категории бюджета с подкатегориями; при проверке многих записей их передают готовыми. */
fun Book.matches(
    budget: Budget, type: RecordType, account: Id, category: Id?, labels: List<Id>,
    categories: Set<Id> = expandCategories(budget.categoryIDs),
): Boolean {
    if (type != RecordType.Expense) return false
    if (budget.accountIDs.isNotEmpty() && account !in budget.accountIDs) return false
    if (budget.categoryIDs.isNotEmpty()) {
        if (category == null || category !in categories) return false
    }
    if (budget.labelIDs.isNotEmpty() && budget.labelIDs.none { it in labels }) return false
    return true
}

fun Book.records(budget: Budget, range: DateRange): List<Record> {
    val categories = expandCategories(budget.categoryIDs)
    return records.filter { it.date in range && matches(budget, it.type, it.accountID, it.categoryID, it.labelIDs, categories) }
        .sortedByDescending { it.date }
}

private fun Book.spent(records: List<Record>): Minor = records.sumOf { inBase(it) }

fun Book.status(budget: Budget, now: Instant = Instant.now()): BudgetStatus {
    val calendar = AppCalendar.current
    val range = budgetRange(budget, now)
    val inPeriod = records(budget, range)
    val spentNow = spent(inPeriod)

    // Плановые платежи, которые попадают на остаток периода и ещё не записаны.
    // С начала периода, чтобы просроченный платёж этого периода тоже считался.
    val categories = expandCategories(budget.categoryIDs)
    val plannedDue = planned
        .filter { matches(budget, it.type, it.accountID, it.categoryID, it.labelIDs, categories) }
        .sumOf { payment -> occurrences(payment, range).size.toLong() * toBase(payment.amount, currencyOf(payment.accountID)) }

    // Обычные траты: среднее трёх последних полных периодов без плановых записей,
    // на оставшуюся часть периода, минус уже потраченное так же.
    var usual = 0L
    if (budget.period != BudgetPeriod.Once && now in range) {
        val unit = when (budget.period) {
            BudgetPeriod.Week -> ChronoUnit.WEEKS
            BudgetPeriod.Month -> ChronoUnit.MONTHS
            else -> ChronoUnit.YEARS
        }
        val totals = mutableListOf<Minor>()
        for (back in 1..3) {
            val anchor = calendar.plus(now, -back.toLong(), unit)
            val previous = budgetRange(budget, anchor)
            val past = records(budget, previous).filter { it.plannedPaymentID == null }
            if (past.isNotEmpty()) totals += spent(past)
        }
        if (totals.isNotEmpty()) {
            val average = totals.sum() / totals.size.toLong()
            val left = DateRange(now.startOfDay, range.end).days(calendar).toDouble() / range.days(calendar).toDouble()
            val spentUsual = spent(inPeriod.filter { it.plannedPaymentID == null })
            usual = maxOf(0L, minOf((average.toDouble() * left).toLong(), average - spentUsual))
        }
    }
    return BudgetStatus(range, budget.amount, spentNow, plannedDue, usual)
}

// MARK: - Плановые платежи

/**
 * Дата повтора номер `index` (0 — начало). Месяцы и годы считаются от даты начала,
 * поэтому платёж 31-го в коротком месяце попадает на последний день и возвращается на 31-е после него.
 */
fun Book.occurrence(index: Int, payment: PlannedPayment): Instant? {
    val calendar = AppCalendar.current
    val step = (maxOf(1, payment.repeatEvery) * index).toLong()
    val date = when (payment.repeatUnit) {
        RepeatUnit.None -> if (index == 0) payment.startDate else null
        RepeatUnit.Day -> calendar.plus(payment.startDate, step, ChronoUnit.DAYS)
        RepeatUnit.Week -> calendar.plus(payment.startDate, step, ChronoUnit.WEEKS)
        RepeatUnit.Month -> calendar.plus(payment.startDate, step, ChronoUnit.MONTHS)
        RepeatUnit.Year -> calendar.plus(payment.startDate, step, ChronoUnit.YEARS)
    } ?: return null
    val end = payment.endDate
    if (end != null && date.startOfDay > end.startOfDay) return null
    return date
}

/** Сколько повторов платежа лежит до дня `pivot`: они считаются обработанными после смены дат. */
fun Book.occurrencesHandled(payment: PlannedPayment, before: Instant): Int {
    var index = 0
    while (index < 5000) {
        val date = occurrence(index, payment) ?: break
        if (date.startOfDay >= before.startOfDay) break
        index += 1
    }
    return index
}

/** Следующий повтор, не подтверждённый и не пропущенный. Null, если платёж закончился. */
fun Book.nextDate(payment: PlannedPayment): Instant? = occurrence(payment.handled, payment)

/** Необработанные повторы, попадающие в `range`. */
fun Book.occurrences(payment: PlannedPayment, range: DateRange): List<Instant> {
    val result = mutableListOf<Instant>()
    var index = payment.handled
    while (result.size < 400) {
        val date = occurrence(index, payment) ?: break
        if (date >= range.end) break
        if (date >= range.start) result += date
        index += 1
    }
    return result
}

/** Платежи, у которых следующий повтор сегодня или раньше. */
fun Book.duePayments(now: Instant = Instant.now()): List<PlannedPayment> {
    val endOfToday = AppCalendar.current.plus(now.startOfDay, 1, ChronoUnit.DAYS)
    return planned.filter { payment -> nextDate(payment)?.let { it < endOfToday } ?: false }
}

/** Запись, которую плановый платёж делает за следующий повтор. */
fun Book.record(payment: PlannedPayment, date: Instant): Record {
    // Перевод между валютами приходит пересчитанным по сегодняшнему курсу, а не тем же числом.
    var arrived: Minor? = null
    val to = payment.toAccountID
    if (payment.type == RecordType.Transfer && to != null) {
        val from = currencyOf(payment.accountID)
        val target = currencyOf(to)
        if (from != target) arrived = convert(payment.amount, from, target)
    }
    // Один повтор, подтверждённый на двух устройствах, — одна запись; уже занятый идентификатор заменяется новым.
    val derived = plannedRecordID(payment, date)
    val id = if (records.any { it.id == derived }) java.util.UUID.randomUUID() else derived
    val isTransfer = payment.type == RecordType.Transfer
    return Record(
        id = id, type = payment.type, amount = payment.amount, accountID = payment.accountID,
        toAccountID = if (isTransfer) payment.toAccountID else null, toAmount = arrived,
        categoryID = if (isTransfer) null else payment.categoryID,
        date = date, note = payment.note.ifEmpty { payment.name }, payee = payment.payee,
        labelIDs = payment.labelIDs, paymentType = payment.paymentType, plannedPaymentID = payment.id,
    )
}

/**
 * Записывает следующий повтор платежа и двигает его дальше. Подтверждение до наступления дня датирует запись
 * сегодняшним днём (платят сейчас), чтобы она сразу была видна, а не под будущей датой.
 */
fun Book.confirm(paymentID: Id, now: Instant = Instant.now()): Book {
    val index = planned.indexOfFirst { it.id == paymentID }
    if (index < 0) return this
    val payment = planned[index]
    val date = nextDate(payment) ?: return this
    var record = record(payment, date)
    if (record.date > now) record = record.copy(date = now)
    return copy(
        records = records + record,
        planned = planned.toMutableList().also { it[index] = payment.copy(handled = payment.handled + 1) },
    )
}

/** Последний повтор, который записали или пропустили, и запись, которую он сделал (null для пропуска). */
fun Book.lastHandled(payment: PlannedPayment): Pair<Instant, Record?>? {
    if (payment.handled <= 0) return null
    val date = occurrence(payment.handled - 1, payment) ?: return null
    // По идентификатору, чтобы найти и запись с исправленной датой; старые записи — по времени.
    val derived = plannedRecordID(payment, date)
    val record = records.firstOrNull { it.id == derived }
        ?: records.firstOrNull { it.plannedPaymentID == payment.id && AppCalendar.current.isSameMinute(it.date, date) }
    return date to record
}

/** Отменяет последнее «Записать» или «Пропустить»: запись уходит, платёж снова к оплате. */
fun Book.undoLast(paymentID: Id): Book {
    val index = planned.indexOfFirst { it.id == paymentID }
    if (index < 0) return this
    val payment = planned[index]
    val last = lastHandled(payment) ?: return this
    val removed = last.second
    return copy(
        records = if (removed != null) records.filter { it.id != removed.id } else records,
        planned = planned.toMutableList().also { it[index] = payment.copy(handled = payment.handled - 1) },
    )
}

fun Book.skip(paymentID: Id): Book {
    val index = planned.indexOfFirst { it.id == paymentID }
    if (index < 0) return this
    val payment = planned[index]
    if (nextDate(payment) == null) return this
    return copy(planned = planned.toMutableList().also { it[index] = payment.copy(handled = payment.handled + 1) })
}

/** Подтверждает все автоматические платежи, которым пора. Можно вызывать сколько угодно раз. Возвращает книгу и число записей. */
fun Book.runAutoConfirm(now: Instant = Instant.now()): Pair<Book, Int> {
    var book = this
    var made = 0
    for (payment in planned.filter { it.autoConfirm }) {
        while (made < 1000) {
            val current = book.planned.firstOrNull { it.id == payment.id } ?: break
            val next = book.nextDate(current) ?: break
            if (next > now) break
            book = book.confirm(current.id)
            made += 1
        }
    }
    val (afterLoans, loanMade) = book.runLoanAutoPay(now)
    return afterLoans to (made + loanMade)
}

// MARK: - Цели

/**
 * Запись для денег, что ушли между счётом и целью. `moved` в основной валюте: положительное ушло в цель (расход),
 * отрицательное вернулось из неё (доход). Без счёта ничего не делает.
 */
fun Book.recordGoalMoney(moved: Minor, goal: Goal, accountID: Id?, now: Instant): Book {
    if (moved == 0L || accountID == null || account(accountID) == null) return this
    val kind = if (moved > 0) CategoryKind.Expense else CategoryKind.Income
    val amount = convert(abs(moved), baseCurrency, currencyOf(accountID))
    if (amount <= 0) return this
    val (book, categoryID) = goalsCategory(kind)
    val record = Record(
        type = if (moved > 0) RecordType.Expense else RecordType.Income, amount = amount, accountID = accountID,
        categoryID = categoryID, date = now,
        note = Language.tr(if (moved > 0) "В цель: %s" else "Из цели: %s").format(goal.name), goalID = goal.id,
    )
    return book.copy(records = book.records + record)
}

fun goalProgress(goal: Goal): Double =
    if (goal.target > 0) minOf(1.0, goal.saved.toDouble() / goal.target.toDouble()) else 0.0

/** Сколько откладывать каждый месяц, чтобы достичь цели к её дате. Null без даты или когда цель достигнута. */
fun monthlyNeeded(goal: Goal, now: Instant = Instant.now()): Minor? {
    val date = goal.desiredDate ?: return null
    if (goal.saved >= goal.target) return null
    val months = AppCalendar.current.monthsBetween(now.startOfDay, date.startOfDay)
    val left = goal.target - goal.saved
    return if (months <= 0) left else ceil(left.toDouble() / months.toDouble()).toLong()
}

// MARK: - Долги

/** Тип записи, которая двигает деньги по самому долгу, и тип записи, которая его возвращает. */
fun openingType(direction: DebtDirection): RecordType =
    if (direction == DebtDirection.Lent) RecordType.Expense else RecordType.Income

fun repaymentType(direction: DebtDirection): RecordType =
    if (direction == DebtDirection.Lent) RecordType.Income else RecordType.Expense

fun Book.repayments(debt: Debt): List<Record> =
    records.filter { it.debtID == debt.id && it.type == repaymentType(debt.direction) }.sortedByDescending { it.date }

/**
 * Сколько вернулось, в валюте долга: возврат через счёт в другой валюте пересчитывается по курсу, сохранённому
 * в записи, чтобы новый курс не менял долг в основной валюте.
 */
fun Book.repaid(debt: Debt): Minor {
    val target = currencyOf(debt.accountID)
    return repayments(debt).sumOf {
        if (currencyOf(it.accountID) == target) it.amount else convert(inBase(it), baseCurrency, target)
    }
}

fun Book.remaining(debt: Debt): Minor = maxOf(0L, debt.amount - repaid(debt))

// MARK: - Обзор года

/** Один месяц таблицы обзора, в основной валюте. */
class OverviewMonth(
    val start: Instant,
    val income: Minor,
    /** Деньги, ушедшие на долги: дал или вернул, плюс то, что ещё должен и срок в этом месяце. */
    val debts: Minor,
    /** Платежи по кредитам за месяц плюс те, что ещё по графику. */
    val loans: Minor,
    /** Сколько бюджеты откладывают на месяц. */
    val budget: Minor,
) {
    /** Что остаётся от дохода после долгов, кредитов и бюджетов. Null, пока в месяце нет дохода. */
    val free: Minor? get() = if (income > 0) income - debts - loans - budget else null
}

/** Что бюджет откладывает на месяц: недельный по дням, годовой по двенадцатым, разовый по доле дат в месяце. */
fun Book.budgetAmount(budget: Budget, month: DateRange): Minor {
    val calendar = AppCalendar.current
    return when (budget.period) {
        BudgetPeriod.Month -> budget.amount
        BudgetPeriod.Year -> budget.amount / 12
        BudgetPeriod.Week -> (budget.amount.toDouble() * month.days(calendar).toDouble() / 7).roundHalfAway()
        BudgetPeriod.Once -> {
            // Целые дни, последний включён, как в `budgetRange`: бюджет на один день — один день.
            if (budget.start == null || budget.end == null) return 0
            val whole = budgetRange(budget, month.start)
            val start = whole.start
            val end = whole.end
            if (end <= start) return 0
            val from = maxOf(start, month.start)
            val to = minOf(end, month.end)
            if (to <= from) return 0
            val total = DateRange(start, end).days(calendar).toDouble()
            val inside = DateRange(from, to).days(calendar).toDouble()
            (budget.amount.toDouble() * inside / total).roundHalfAway()
        }
    }
}

/** Есть ли в году что показать в обзоре: доход, долги или платежи по кредитам. Одни бюджеты не считаются. */
fun Book.hasOverviewData(year: Int, accounts: Set<Id>? = null, now: Instant = Instant.now()): Boolean =
    overview(year, accounts, now, extend = false).any { it.income > 0 || it.debts > 0 || it.loans > 0 }

/**
 * Месяцы года с января по декабрь. С `extend` — дальше декабря, пока платится кредит;
 * экран обзора вместо этого показывает следующие годы по одному.
 */
fun Book.overview(year: Int, accounts: Set<Id>? = null, now: Instant = Instant.now(), extend: Boolean = true): List<OverviewMonth> {
    val calendar = AppCalendar.current
    val first = calendar.startOfYear(year)
    var count = 12
    val currentYear = calendar.year(now)
    val chosenLoans = allLoans.filter { accounts == null || it.accountID in accounts }
    val schedules = chosenLoans.map { it to summary(it).schedule.filter { i -> !i.isPaid } }
    if (extend && year >= currentYear) {
        val last = schedules.flatMap { it.second }.maxOfOrNull { it.date }
        if (last != null) count = maxOf(12, calendar.monthsBetween(first, last) + 1)
    }
    return (0 until count).map { offset ->
        val start = calendar.plus(first, offset.toLong(), ChronoUnit.MONTHS)
        val range = calendar.monthRange(start)
        var income = 0L
        var debtsSum = 0L
        var loanPaid = 0L
        for (record in statRecords(range, accounts)) {
            val amount = inBase(record)
            val isDebt = record.debtID != null
            val isLoan = record.loanID != null
            when {
                record.type == RecordType.Income && !isDebt && !isLoan -> income += amount
                record.type == RecordType.Expense && isDebt -> debtsSum += amount
                record.type == RecordType.Expense && !isDebt && isLoan -> loanPaid += amount
            }
        }
        // Долг, который я должен и ещё не вернул, считается в месяце срока, как и платёж по кредиту, который ещё впереди;
        // без срока — в месяце, когда взят, и только там.
        for (debt in debts) {
            if (debt.state != DebtState.Active || debt.direction != DebtDirection.Borrowed) continue
            val moment = debt.dueDate ?: debt.date
            if (moment !in range || (accounts != null && debt.accountID !in accounts)) continue
            debtsSum += toBase(remaining(debt), currencyOf(debt.accountID))
        }
        for ((loan, installments) in schedules) {
            for (installment in installments) {
                if (installment.date in range) loanPaid += toBase(installment.payment, currencyOf(loan.accountID))
            }
        }
        val budgetSum = budgets.sumOf { budgetAmount(it, range) }
        OverviewMonth(range.start, income, debtsSum, loanPaid, budgetSum)
    }
}
