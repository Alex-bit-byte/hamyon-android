package com.azizov.hamyon.logic

import java.time.format.DateTimeFormatter

object CsvExport {
    /** Названия типов записей и способов оплаты в таблице (как на iPhone). */
    private fun typeTitle(type: RecordType) = when (type) {
        RecordType.Expense -> Language.tr("Расход")
        RecordType.Income -> Language.tr("Доход")
        RecordType.Transfer -> Language.tr("Перевод")
    }

    private fun paymentTitle(type: PaymentType) = Language.tr(
        when (type) {
            PaymentType.Cash -> "Наличными"
            PaymentType.DebitCard -> "Дебетовой картой"
            PaymentType.CreditCard -> "Кредитной картой"
            PaymentType.BankTransfer -> "Банковским переводом"
            PaymentType.Mobile -> "С телефона"
            PaymentType.Web -> "Онлайн"
            PaymentType.Voucher -> "Сертификатом"
        },
    )

    /** Одна строка на запись, старые первыми, через точку с запятой (так ждёт Excel с русскими настройками). */
    fun records(book: Book): String {
        val header = listOf(
            "Дата", "Тип", "Сумма", "Валюта", "Счёт", "На счёт", "Категория", "Подкатегория", "Получатель", "Заметка", "Метки",
            "Способ оплаты", "Зачислено", "Валюта зачисления",
        ).map { Language.tr(it) }
        val lines = mutableListOf(header.joinToString(";"))
        val format = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssxxx").withZone(AppCalendar.current.zone)
        for (record in book.records.sortedBy { it.date }) {
            val category = book.category(record.categoryID)
            val parent = category?.parentID?.let { book.category(it) }
            val signed = if (record.type == RecordType.Expense) -record.amount else record.amount
            val fields = listOf(
                format.format(record.date),
                typeTitle(record.type),
                Money.editable(signed).ifEmpty { "0" },
                book.currencyOf(record.accountID),
                text(book.account(record.accountID)?.name ?: ""),
                text(book.account(record.toAccountID)?.name ?: ""),
                text(parent?.name ?: category?.name ?: ""),
                text(if (parent == null) "" else (category?.name ?: "")),
                text(record.payee),
                text(record.note),
                text(record.labelIDs.mapNotNull { book.label(it)?.name }.joinToString(", ")),
                paymentTitle(record.paymentType),
                // Сколько пришло переводом между валютами.
                record.toAmount?.let { Money.editable(it) } ?: "",
                if (record.toAmount == null) "" else book.currencyOf(record.toAccountID),
            )
            lines += fields.joinToString(";") { escape(it) }
        }
        return lines.joinToString("\n") + "\n"
    }

    /** Таблица читает текст, начинающийся с «=», «+», «-» или «@», как формулу; апостроф оставляет его текстом. */
    fun text(field: String): String {
        val first = field.firstOrNull() ?: return field
        return if (first in "=+-@") "'$field" else field
    }

    fun escape(field: String): String {
        if (field.none { it == ';' || it == '"' || it == '\n' || it == ',' }) return field
        return "\"" + field.replace("\"", "\"\"") + "\""
    }
}
