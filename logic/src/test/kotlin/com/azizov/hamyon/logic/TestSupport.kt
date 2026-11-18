package com.azizov.hamyon.logic

import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Общий календарь для всех тестов: фиксированный часовой пояс, чтобы результаты не зависели от машины. */
val testZone: ZoneId = ZoneId.of("Asia/Dushanbe")

fun useTestCalendar() {
    AppCalendar.current = AppCalendar(testZone)
}

/** Полдень указанного дня, как `date("2026-11-02")` в тестах iPhone. */
fun date(text: String): Instant = LocalDate.parse(text).atTime(12, 0).atZone(testZone).toInstant()

fun dec(text: String) = BigDecimal(text)

class Sample(
    val book: Book,
    val cash: Id,
    val card: Id,
    val food: Id,
    val salary: Id,
    val market: Id,
)

/** Маленькая книга: основная TJS, наличные, карта в USD, одна категория расходов с подкатегорией и одна доходов. */
fun sample(): Sample {
    useTestCalendar()
    val cash = Account(name = "Наличные", currency = "TJS", initialBalance = 100_00)
    val card = Account(name = "Карта", kind = AccountKind.Card, currency = "USD", initialBalance = 50_00)
    val food = Category(name = "Продукты", icon = "cart", color = 0)
    val market = Category(name = "Рынок", parentID = food.id, icon = "carrot", color = 0)
    val salary = Category(name = "Зарплата", kind = CategoryKind.Income, icon = "briefcase", color = 1)
    val book = Book(
        isSetUp = true,
        baseCurrency = "TJS",
        currencies = listOf(Currency("TJS", BigDecimal.ONE), Currency("USD", BigDecimal(10))),
        accounts = listOf(cash, card),
        categories = listOf(food, market, salary),
    )
    return Sample(book, cash.id, card.id, food.id, salary.id, market.id)
}
