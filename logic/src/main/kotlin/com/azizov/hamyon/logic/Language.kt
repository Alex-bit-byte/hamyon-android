package com.azizov.hamyon.logic

/** Языки интерфейса. Код совпадает с папкой переводов (`values`, `values-en`) и с iPhone. */
enum class AppLanguage(val code: String, /** Название на самом языке: список читает и тот, кто не знает текущего. */ val title: String) {
    Ru("ru", "Русский"),
    En("en", "English");

    companion object {
        fun of(code: String): AppLanguage? = entries.firstOrNull { it.code == code }

        /** Первый знакомый из желаемых языков; если ни одного — английский. Принимает метки вида «ru-RU». */
        fun best(wished: List<String>): AppLanguage =
            wished.firstNotNullOfOrNull { tag -> of(tag.substringBefore('-').substringBefore('_').lowercase()) } ?: En
    }
}

/**
 * Язык слов, которые приложение само пишет в книгу и в выгрузку: стартовые категории, примечания, заголовки CSV.
 * Тексты экранов лежат в ресурсах приложения. Русский текст служит ключом, как на iPhone.
 */
object Language {
    @Volatile var current: AppLanguage = AppLanguage.Ru

    fun tr(key: String, language: AppLanguage = current): String = when (language) {
        AppLanguage.Ru -> key
        AppLanguage.En -> ENGLISH_WORDS[key] ?: key
    }

    /** Как слово пишется на всех языках: записанное в книгу узнаётся и после смены языка. */
    fun spellings(key: String): Set<String> = AppLanguage.entries.mapTo(linkedSetOf(key)) { tr(key, it) }
}

/** Английские слова для [Language.tr]; переводы те же, что в `Localizable.xcstrings` на iPhone. */
internal val ENGLISH_WORDS: Map<String, String> = mapOf(
    "Продукты" to "Groceries",
    "Кафе и рестораны" to "Cafes and dining",
    "Жильё" to "Housing",
    "Транспорт" to "Transport",
    "Автомобиль" to "Car",
    "Покупки" to "Shopping",
    "Связь и интернет" to "Phone and internet",
    "Здоровье" to "Health",
    "Отдых" to "Leisure",
    "Семья и дети" to "Family and kids",
    "Финансовые расходы" to "Financial costs",
    "Долги и займы" to "Debts and loans",
    "Прочее" to "Miscellaneous",
    "Зарплата" to "Salary",
    "Подработка" to "Side job",
    "Подарки и помощь" to "Gifts and help",
    "Проценты и кешбэк" to "Interest and cashback",
    "Возвраты" to "Refunds",
    "Другой доход" to "Other income",
    "Изменение суммы на счёте" to "Balance change",
    "Магазин у дома" to "Corner store",
    "Рынок" to "Market",
    "Кофе" to "Coffee",
    "Доставка еды" to "Food delivery",
    "Аренда" to "Rent",
    "Коммунальные услуги" to "Utilities",
    "Ремонт" to "Renovation",
    "Такси" to "Taxi",
    "Общественный транспорт" to "Public transit",
    "Топливо" to "Fuel",
    "Обслуживание" to "Maintenance",
    "Парковка" to "Parking",
    "Одежда и обувь" to "Clothes and shoes",
    "Электроника" to "Electronics",
    "Для дома" to "Household",
    "Мобильная связь" to "Mobile",
    "Подписки" to "Subscriptions",
    "Аптека" to "Pharmacy",
    "Врачи" to "Doctors",
    "Путешествия" to "Travel",
    "Спорт" to "Sports",
    "Кино и события" to "Movies and events",
    "Образование" to "Education",
    "Подарки" to "Gifts",
    "Комиссии" to "Fees",
    "Налоги" to "Taxes",
    "Платежи по кредиту" to "Loan payments",
    "Цели и накопления" to "Goals and savings",
    "Наличные" to "Cash",
    "счёт" to "account",
    "Перевод со счёта «%s»" to "Transfer from “%s”",
    "Перевод на счёт «%s»" to "Transfer to “%s”",
    "Остальное" to "Other",
    "В цель: %s" to "To goal: %s",
    "Из цели: %s" to "From goal: %s",
    "Возврат долга: %s" to "Debt repayment: %s",
    "Кредит: %s" to "Loan: %s",
    "Досрочный платёж" to "Extra payment",
    "Платёж по кредиту: %s" to "Loan payment: %s",
    "Дал в долг" to "Lent",
    "Взял в долг" to "Borrowed",
    "Дата" to "Date",
    "Тип" to "Type",
    "Сумма" to "Amount",
    "Валюта" to "Currency",
    "Счёт" to "Account",
    "На счёт" to "To account",
    "Категория" to "Category",
    "Подкатегория" to "Subcategory",
    "Получатель" to "Payee",
    "Заметка" to "Note",
    "Метки" to "Tags",
    "Способ оплаты" to "Payment method",
    "Зачислено" to "Amount received",
    "Валюта зачисления" to "Currency received",
    "Расход" to "Expense",
    "Доход" to "Income",
    "Перевод" to "Transfer",
    "Наличными" to "Cash",
    "Дебетовой картой" to "Debit card",
    "Кредитной картой" to "Credit card",
    "Банковским переводом" to "Bank transfer",
    "С телефона" to "Mobile",
    "Онлайн" to "Online",
    "Сертификатом" to "Gift card",
)
