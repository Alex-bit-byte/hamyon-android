package com.azizov.hamyon.logic

import java.util.UUID

/**
 * Стартовые категории, написанные для этого приложения: верхний уровень и несколько подкатегорий.
 * Русские названия — ключи: из них на всех языках получаются идентификаторы, а показанные названия — из перевода.
 */
object DefaultData {
    private class Seed(
        val name: String,
        val icon: String,
        val color: Int,
        val kind: CategoryKind = CategoryKind.Expense,
        val children: List<Pair<String, String>> = emptyList(),
    )

    // Названия значков — как на iPhone (имена SF Symbols); на Android экран сопоставляет их своим значкам.
    private val seeds = listOf(
        Seed("Продукты", "cart.fill", 0, children = listOf("Магазин у дома" to "basket.fill", "Рынок" to "carrot.fill")),
        Seed("Кафе и рестораны", "fork.knife", 1, children = listOf("Кофе" to "cup.and.saucer.fill", "Доставка еды" to "takeoutbag.and.cup.and.straw.fill")),
        Seed("Жильё", "house.fill", 2, children = listOf("Аренда" to "key.fill", "Коммунальные услуги" to "bolt.fill", "Ремонт" to "hammer.fill")),
        Seed("Транспорт", "bus.fill", 3, children = listOf("Такси" to "car.fill", "Общественный транспорт" to "tram.fill")),
        Seed("Автомобиль", "car.side.fill", 4, children = listOf("Топливо" to "fuelpump.fill", "Обслуживание" to "wrench.and.screwdriver.fill", "Парковка" to "parkingsign")),
        Seed("Покупки", "bag.fill", 5, children = listOf("Одежда и обувь" to "tshirt.fill", "Электроника" to "desktopcomputer", "Для дома" to "sofa.fill")),
        Seed("Связь и интернет", "wifi", 6, children = listOf("Мобильная связь" to "iphone", "Подписки" to "play.rectangle.fill")),
        Seed("Здоровье", "cross.case.fill", 7, children = listOf("Аптека" to "pills.fill", "Врачи" to "stethoscope")),
        Seed("Отдых", "gamecontroller.fill", 8, children = listOf("Путешествия" to "airplane", "Спорт" to "figure.run", "Кино и события" to "ticket.fill")),
        Seed("Семья и дети", "figure.2.and.child.holdinghands", 9, children = listOf("Образование" to "graduationcap.fill", "Подарки" to "gift.fill")),
        Seed("Финансовые расходы", "building.columns.fill", 10, children = listOf("Комиссии" to "percent", "Налоги" to "doc.text.fill", "Платежи по кредиту" to "creditcard.fill")),
        Seed("Долги и займы", "arrow.left.arrow.right", 11),
        Seed("Прочее", "square.grid.2x2.fill", 6),
        Seed("Зарплата", "briefcase.fill", 0, CategoryKind.Income),
        Seed("Подработка", "hammer.circle.fill", 3, CategoryKind.Income),
        Seed("Подарки и помощь", "gift.fill", 5, CategoryKind.Income),
        Seed("Проценты и кешбэк", "percent", 10, CategoryKind.Income),
        Seed("Возвраты", "arrow.uturn.backward.circle.fill", 6, CategoryKind.Income),
        Seed("Долги и займы", "arrow.left.arrow.right", 11, CategoryKind.Income),
        Seed("Другой доход", "plus.circle.fill", 2, CategoryKind.Income),
    )

    const val DEBTS_CATEGORY_NAME = "Долги и займы"
    const val GOALS_CATEGORY_NAME = "Цели и накопления"
    const val OTHER_EXPENSE_NAME = "Прочее"
    const val OTHER_INCOME_NAME = "Другой доход"

    class StableCategory(val name: String, val kind: CategoryKind, val parent: String?)

    /** Стартовые категории по названиям, родители раньше детей. */
    val stableCategories: List<StableCategory> =
        seeds.map { StableCategory(it.name, it.kind, null) } +
            seeds.flatMap { seed -> seed.children.map { StableCategory(it.first, seed.kind, seed.name) } }

    /** Одинаковый на всех устройствах идентификатор категории. */
    fun categoryID(name: String, kind: CategoryKind, parent: String? = null): UUID =
        derivedId("category/${kind.raw}/${parent ?: ""}/$name")

    fun categories(): List<Category> {
        val result = mutableListOf<Category>()
        for (seed in seeds) {
            // Одинаковые идентификаторы на всех устройствах: два устройства, настроенные порознь, не удвоят список.
            val parent = Category(id = categoryID(seed.name, seed.kind), name = Language.tr(seed.name), kind = seed.kind, icon = seed.icon, color = seed.color)
            result += parent
            for ((name, icon) in seed.children) {
                result += Category(
                    id = categoryID(name, seed.kind, seed.name), name = Language.tr(name), parentID = parent.id,
                    kind = seed.kind, icon = icon, color = seed.color,
                )
            }
        }
        return result
    }

    /** Русские названия стартовых категорий по их идентификаторам, вместе с категорией целей. */
    val nameKeys: Map<UUID, String>
        get() {
            val keys = LinkedHashMap<UUID, String>()
            for (seed in stableCategories) keys.putIfAbsent(categoryID(seed.name, seed.kind, seed.parent), seed.name)
            for (kind in CategoryKind.entries) keys[categoryID(GOALS_CATEGORY_NAME, kind)] = GOALS_CATEGORY_NAME
            return keys
        }

    fun cashAccount(currency: String): Account =
        Account(name = Language.tr("Наличные"), kind = AccountKind.Cash, currency = currency, color = 0)

    /** Новая книга: основная валюта, один счёт «Наличные» и стартовые категории. */
    fun book(base: String): Book = Book(
        baseCurrency = base,
        currencies = listOf(Currency(base, java.math.BigDecimal.ONE)),
        accounts = listOf(cashAccount(base)),
        categories = categories(),
        isSetUp = true,
    )
}

/** Переводит стартовые названия на язык приложения. Переименованное пользователем остаётся как есть. */
fun Book.translateStartingNames(): Book {
    val keys = DefaultData.nameKeys
    val cash = Language.spellings("Наличные")
    return copy(
        categories = categories.map { category ->
            val key = keys[category.id]
            if (key == null || category.name !in Language.spellings(key)) category else category.copy(name = Language.tr(key))
        },
        accounts = accounts.map { if (it.name in cash) it.copy(name = Language.tr("Наличные")) else it },
    )
}

/** Слово, которым значение записано в файле (для идентификаторов, как `rawValue` на iPhone). */
val CategoryKind.raw: String get() = if (this == CategoryKind.Expense) "expense" else "income"
