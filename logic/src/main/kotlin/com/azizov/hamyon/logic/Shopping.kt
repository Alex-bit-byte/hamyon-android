package com.azizov.hamyon.logic

private const val HISTORY_LIMIT = 30

/** С такого числа покупок товар предлагается в постоянные. */
private const val FREQUENT = 3

private val String.key get() = trim().lowercase()

private fun List<ShoppingItem>.has(name: String) = any { it.name.key == name.key }

/** То же название, и количества не противоречат друг другу. */
fun ShoppingItem.isSameThing(other: ShoppingItem): Boolean =
    name.key == other.name.key && (quantity == other.quantity || quantity.isEmpty() || other.quantity.isEmpty())

/** Каждое название один раз, свежие впереди, не длиннее предела. */
fun ShoppingList.trimmingHistory(): ShoppingList = copy(history = history.distinctBy { it.key }.take(HISTORY_LIMIT))

/**
 * Добавляет товар. Тот же самый второй раз не появляется: купленный возвращается в список.
 * Без цены берётся та, что была в прошлый раз.
 */
fun ShoppingList.adding(name: String, quantity: String = "", price: Minor? = null): ShoppingList {
    val clean = name.trim()
    if (clean.isEmpty()) return this
    val same = items.firstOrNull { it.name.key == clean.key }
    val next = when {
        same == null -> items + ShoppingItem(name = clean, quantity = quantity, price = price ?: prices[clean.key])
        same.done -> items.map { if (it.id == same.id) it.copy(done = false) else it }
        else -> items
    }
    val past = (listOf(clean) + history.filterNot { it.key == clean.key }).take(HISTORY_LIMIT)
    return copy(items = next, history = past)
}

/** Правка товара в списке: цена запоминается, стёртая забывается. */
fun ShoppingList.changing(item: ShoppingItem): ShoppingList = copy(
    items = items.map { if (it.id == item.id) item else it },
    prices = item.price?.let { prices + (item.name.key to it) } ?: (prices - item.name.key),
)

/** Купленное уходит из списка и считается: так приложение узнаёт, что берут часто. */
fun ShoppingList.recorded(): ShoppingList {
    val counts = bought.toMutableMap()
    val memory = prices.toMutableMap()
    for (item in items.filter { it.done }) {
        counts[item.name.key] = (counts[item.name.key] ?: 0) + 1
        item.price?.let { memory[item.name.key] = it }
    }
    return copy(items = items.filterNot { it.done }, bought = counts, prices = memory)
}

/** Часто покупаемое, чего ещё нет в постоянных. */
val ShoppingList.frequent: List<String>
    get() = history.filter { (bought[it.key] ?: 0) >= FREQUENT && !staples.has(it) }.sortedByDescending { bought[it.key] }

/** Кладёт в постоянные то, чего там ещё нет. */
fun ShoppingList.keeping(add: List<ShoppingItem>): ShoppingList = copy(
    staples = staples + add.filterNot { staples.has(it.name) }.map { ShoppingItem(name = it.name, quantity = it.quantity, price = it.price) },
)

/** Правка постоянной покупки: цена запоминается и здесь. */
fun ShoppingList.changingStaple(item: ShoppingItem): ShoppingList = copy(
    staples = staples.map { if (it.id == item.id) item else it },
    prices = item.price?.let { prices + (item.name.key to it) } ?: (prices - item.name.key),
)

/** Переносит выбранные постоянные в список; свежая цена важнее записанной в наборе. */
fun ShoppingList.addingStaples(chosen: List<ShoppingItem>): ShoppingList =
    chosen.fold(this) { list, item -> list.adding(item.name, item.quantity, list.prices[item.name.key] ?: item.price) }

fun ShoppingList.toggled(id: Id): ShoppingList = copy(items = items.map { if (it.id == id) it.copy(done = !it.done) else it })

/** Сумма цен того, что уже в корзине. */
val ShoppingList.doneTotal: Minor get() = items.filter { it.done }.sumOf { it.price ?: 0 }

/** Последняя цена этого товара в любом из списков. */
fun Book.priceOf(name: String): Minor? = shopping?.firstNotNullOfOrNull { it.prices[name.trim().lowercase()] }

fun Book.shoppingList(id: Id?): ShoppingList? = shopping?.firstOrNull { it.id == id }

fun Book.updatingShopping(id: Id, change: (ShoppingList) -> ShoppingList): Book =
    copy(shopping = shopping?.map { if (it.id == id) change(it) else it })
