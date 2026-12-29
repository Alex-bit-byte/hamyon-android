package com.azizov.hamyon.logic

import java.math.BigDecimal
import java.time.Instant
import java.time.temporal.ChronoUnit

/** Три месяца выдуманных записей, чтобы смотреть экраны. Загружается только в сборках для проверки. */
object DemoData {
    fun book(now: Instant = Instant.now()): Book {
        val calendar = AppCalendar.current
        val start = DefaultData.book("TJS")
        val cash = start.accounts[0].id
        val card = Account(name = "Карта", kind = AccountKind.Card, currency = "TJS", initialBalance = 4200_00, color = 2, order = 1)
        val dollars = Account(name = "Доллары", kind = AccountKind.Savings, currency = "USD", initialBalance = 600_00, color = 4, order = 2)

        fun category(name: String, kind: CategoryKind? = null): Id? = Language.spellings(name).let { names ->
            start.categories.firstOrNull { it.name in names && (kind == null || it.kind == kind) }?.id
        }
        fun day(back: Int, hour: Int = 13): Instant =
            calendar.plus(calendar.plus(now.startOfDay, -back.toLong(), ChronoUnit.DAYS), hour.toLong(), ChronoUnit.HOURS)

        val trip = RecordLabel(name = "Поездка в Худжанд", color = 6)
        val records = mutableListOf<Record>()
        fun add(
            type: RecordType, amount: Minor, account: Id, category: Id?, date: Instant,
            payee: String = "", note: String = "", to: Id? = null, labels: List<Id> = emptyList(), debt: Id? = null,
        ) {
            records += Record(
                type = type, amount = amount, accountID = account, toAccountID = to, categoryID = category, date = date,
                payee = payee, note = note, labelIDs = labels, debtID = debt,
            )
        }
        val expense = RecordType.Expense
        val income = RecordType.Income
        for (back in 0 until 90) {
            if (back % 2 == 0) {
                add(expense, 45_00L + (back * 7 % 60) * 100L, if (back % 4 == 0) cash else card.id,
                    category(if (back % 6 == 0) "Рынок" else "Магазин у дома"), day(back, 18))
            }
            if (back % 3 == 0) add(expense, 18_00, card.id, category("Кофе"), day(back, 9), payee = "Кофейня")
            if (back % 5 == 1) add(expense, 25_00L + back * 10L, cash, category("Такси"), day(back, 20))
            if (back % 11 == 4) add(expense, 320_00, card.id, category("Одежда и обувь"), day(back, 16))
            if (back % 30 == 2) {
                add(income, 7500_00, card.id, category("Зарплата"), day(back, 10), payee = "ООО Сомон")
                add(expense, 2500_00, card.id, category("Аренда"), day(back - 1, 11))
                add(RecordType.Transfer, 1000_00, card.id, null, day(back - 1, 12), note = "Снятие в банкомате", to = cash)
            }
            if (back % 15 == 7) add(expense, 210_00, card.id, category("Коммунальные услуги"), day(back, 15))
        }
        add(expense, 480_00, cash, category("Путешествия"), day(12), labels = listOf(trip.id))
        add(income, 1200_00, card.id, category("Подработка"), day(20), note = "Перевод текста")

        val debt = Debt(direction = DebtDirection.Lent, person = "Фаррух", accountID = cash, amount = 500_00, date = day(25), dueDate = day(-10))
        add(expense, 500_00, cash, category("Долги и займы", CategoryKind.Expense), day(25), note = "Дал в долг: Фаррух", payee = "Фаррух", debt = debt.id)
        add(income, 200_00, cash, category("Долги и займы", CategoryKind.Income), day(8), note = "Возврат долга: Фаррух", payee = "Фаррух", debt = debt.id)

        val loanStart = calendar.plus(now, -3, ChronoUnit.MONTHS)
        return start.copy(
            currencies = start.currencies + Currency("USD", BigDecimal("10.95")),
            accounts = listOf(start.accounts[0].copy(initialBalance = 850_00), card, dollars),
            labels = listOf(trip, RecordLabel(name = "Работа", color = 2)),
            records = records,
            budgets = listOf(
                Budget(name = "Еда", amount = 2500_00, categoryIDs = listOfNotNull(category("Продукты"), category("Кафе и рестораны")), color = 0),
                Budget(name = "Транспорт", amount = 600_00, categoryIDs = listOfNotNull(category("Транспорт")), color = 2),
            ),
            planned = listOf(
                PlannedPayment(name = "Аренда квартиры", amount = 2500_00, accountID = card.id, categoryID = category("Аренда"),
                    startDate = calendar.plus(now, 5, ChronoUnit.DAYS)),
                PlannedPayment(name = "Мобильная связь", amount = 75_00, accountID = card.id, categoryID = category("Мобильная связь"),
                    startDate = day(1)),
            ),
            goals = listOf(
                Goal(name = "Отпуск на Искандеркуль", target = 6000_00, saved = 2300_00,
                    desiredDate = calendar.plus(now, 7, ChronoUnit.MONTHS), icon = "sun.max.fill", color = 6),
                Goal(name = "Новый ноутбук", target = 9000_00, saved = 1200_00, icon = "desktopcomputer", color = 3),
            ),
            debts = listOf(debt),
            loans = listOf(
                Loan(name = "Автокредит", lender = "Банк", principal = 30_000_00, annualRate = BigDecimal(18), termMonths = 24,
                    start = loanStart, firstPayment = calendar.plus(loanStart, 1, ChronoUnit.MONTHS), accountID = card.id, handled = 2, color = 2),
            ),
            templates = listOf(RecordTemplate(name = "Кофе", amount = 18_00, accountID = card.id, categoryID = category("Кофе"), payee = "Кофейня")),
        )
    }
}
