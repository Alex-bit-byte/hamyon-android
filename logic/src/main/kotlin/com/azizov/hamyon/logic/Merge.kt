package com.azizov.hamyon.logic

import java.time.Duration
import java.time.Instant

/**
 * Слияние двух копий книги (этого устройства и из облака) по отдельным объектам.
 * Правила: у каждого объекта побеждает версия с более поздним `modified` (при равенстве — своя);
 * удаление побеждает более раннюю правку, но не более позднюю (объект мог быть создан заново);
 * «Стереть всё» уничтожает всё, что изменено раньше этой отметки. Одинаковые идентификаторы
 * (записи плановых платежей и кредитов, стартовые категории) на двух устройствах сливаются в один объект.
 */
fun mergeBooks(local: Book, remote: Book, now: Instant = Instant.now()): Book {
    val epoch = Instant.EPOCH
    val stones = HashMap<String, Instant>()
    for (stone in (local.deleted ?: emptyList()) + (remote.deleted ?: emptyList())) {
        val key = stone.kind + ":" + stone.id
        val known = stones[key]
        if (known == null || stone.date > known) stones[key] = stone.date
    }
    val wipe = stones["everything:"]

    fun <T> merge(mine: List<T>, theirs: List<T>, kind: String, key: (T) -> String, modified: (T) -> Instant?): List<T> {
        val result = LinkedHashMap<String, T>()
        for (item in mine) result[key(item)] = item
        for (item in theirs) {
            val k = key(item)
            val existing = result[k]
            if (existing == null) result[k] = item
            else if ((modified(item) ?: epoch) > (modified(existing) ?: epoch)) result[k] = item
        }
        return result.values.filter { item ->
            val stamp = modified(item) ?: epoch
            val stone = stones["$kind:${key(item)}"]
            (stone == null || stamp > stone) && (wipe == null || stamp >= wipe)
        }
    }

    val currencies = merge(local.currencies, remote.currencies, "currency", { it.code }, { it.modified })
    val accounts = merge(local.accounts, remote.accounts, "account", { it.id.track() }, { it.modified })
    val categories = merge(local.categories, remote.categories, "category", { it.id.track() }, { it.modified })
    val records = merge(local.records, remote.records, "record", { it.id.track() }, { it.modified })
    val labels = merge(local.labels, remote.labels, "label", { it.id.track() }, { it.modified })
    val templates = merge(local.templates, remote.templates, "template", { it.id.track() }, { it.modified })
    val budgets = merge(local.budgets, remote.budgets, "budget", { it.id.track() }, { it.modified })
    val planned = merge(local.planned, remote.planned, "planned", { it.id.track() }, { it.modified })
    val goals = merge(local.goals, remote.goals, "goal", { it.id.track() }, { it.modified })
    val debts = merge(local.debts, remote.debts, "debt", { it.id.track() }, { it.modified })
    val loans = merge(local.allLoans, remote.allLoans, "loan", { it.id.track() }, { it.modified })
    val shopping = merge(local.shopping.orEmpty(), remote.shopping.orEmpty(), "shopping", { it.id.track() }, { it.modified })

    // Остальное не следится по объектам: берём своё, а если здесь пусто и ещё не настроено — облачное.
    val base = if (local.isSetUp || !remote.isSetUp) local else remote
    val ownCurrencies = if (currencies.any { it.code == base.baseCurrency }) currencies
    else listOf(Currency(base.baseCurrency, java.math.BigDecimal.ONE)) + currencies

    // След удалённого: только то, что не вернулось, и не старше года.
    val alive = HashSet<String>().apply {
        currencies.forEach { add("currency:${it.code}") }
        accounts.forEach { add("account:${it.id.track()}") }
        categories.forEach { add("category:${it.id.track()}") }
        records.forEach { add("record:${it.id.track()}") }
        labels.forEach { add("label:${it.id.track()}") }
        templates.forEach { add("template:${it.id.track()}") }
        budgets.forEach { add("budget:${it.id.track()}") }
        planned.forEach { add("planned:${it.id.track()}") }
        goals.forEach { add("goal:${it.id.track()}") }
        debts.forEach { add("debt:${it.id.track()}") }
        loans.forEach { add("loan:${it.id.track()}") }
        shopping.forEach { add("shopping:${it.id.track()}") }
    }
    val trace = stones.entries
        .filter { it.key !in alive && Duration.between(it.value, now) < Duration.ofDays(365) }
        .map { (key, date) ->
            val kind = key.substringBefore(":")
            Tombstone(kind, key.substringAfter(":"), date)
        }
        .sortedWith(compareBy({ it.kind }, { it.id }))

    return base.copy(
        version = maxOf(local.version, remote.version),
        currencies = ownCurrencies, accounts = accounts, categories = categories, records = records, labels = labels,
        templates = templates, budgets = budgets, planned = planned, goals = goals, debts = debts,
        loans = loans.ifEmpty { null },
        shopping = shopping.ifEmpty { null },
        isSetUp = local.isSetUp || remote.isSetUp,
        deleted = trace.ifEmpty { null },
    )
}
