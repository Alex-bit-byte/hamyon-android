package com.azizov.hamyon.logic

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Разбор банковских сообщений по образцам (выдуманным: настоящие образцы банков добавляются сюда же). */
class BankParserTest {
    private fun parse(text: String): ParsedPayment? { useTestCalendar(); return BankParser.parse(text) }

    @Test fun expenseWithCardMerchantAndBalance() {
        val p = assertNotNull(parse("Списано 120,50 смн. Карта *1234. Магазин: Корзина. Баланс: 1 530,00 смн"))
        assertEquals(PaymentKind.Expense, p.kind)
        assertEquals(120_50L, p.amount)
        assertEquals("TJS", p.currency)
        assertEquals(listOf("1234"), p.cards)
        assertEquals("Корзина", p.payee)
    }

    @Test fun balanceIsNotTakenAsTheAmount() {
        val p = assertNotNull(parse("Оплата 350 сом в SUPERMARKET NARODNY. Карта *5521. Остаток 12 400 сом"))
        assertEquals(350_00L, p.amount)
        assertEquals("KGS", p.currency)
        assertEquals("SUPERMARKET NARODNY", p.payee)
        assertEquals(listOf("5521"), p.cards)
    }

    @Test fun englishPurchaseWithThousandsCommas() {
        val p = assertNotNull(parse("Purchase: USD 25.99 at AMAZON. Card *9876. Balance: USD 1,230.40"))
        assertEquals(PaymentKind.Expense, p.kind)
        assertEquals(25_99L, p.amount)
        assertEquals("USD", p.currency)
        assertEquals("AMAZON", p.payee)
        assertEquals(listOf("9876"), p.cards)
    }

    @Test fun incomeSalary() {
        val p = assertNotNull(parse("Зачислено 5 000 TJS на карту *1234. Зарплата. Баланс 6 530"))
        assertEquals(PaymentKind.Income, p.kind)
        assertEquals(5000_00L, p.amount)
        assertEquals("TJS", p.currency)
    }

    @Test fun topUpWithoutCard() {
        val p = assertNotNull(parse("Пополнение счёта на 200 смн"))
        assertEquals(PaymentKind.Income, p.kind)
        assertEquals(200_00L, p.amount)
        assertTrue(p.cards.isEmpty())
    }

    @Test fun cashWithdrawal() {
        val p = assertNotNull(parse("Снятие наличных 1 000 смн в банкомате ATM-23. Баланс 3 000 смн"))
        assertEquals(PaymentKind.Expense, p.kind)
        assertEquals(1000_00L, p.amount)
    }

    @Test fun incomingTransferFromAPerson() {
        val p = assertNotNull(parse("Перевод 150 смн от Иванов Иван"))
        assertEquals(PaymentKind.Income, p.kind)
        assertEquals(150_00L, p.amount)
        assertEquals("Иванов Иван", p.payee)
    }

    @Test fun transferBetweenOwnCards() {
        val p = assertNotNull(parse("Перевод с карты *1234 на карту *5678: 500 смн"))
        assertEquals(PaymentKind.Transfer, p.kind)
        assertEquals(500_00L, p.amount)
        assertEquals(listOf("1234", "5678"), p.cards)
    }

    @Test fun outgoingTransferIsAnExpense() {
        val p = assertNotNull(parse("Перевод 80 смн на Рустам К."))
        assertEquals(PaymentKind.Expense, p.kind)
        assertEquals(80_00L, p.amount)
    }

    @Test fun refundIsIncome() {
        val p = assertNotNull(parse("Возврат 80 смн от Магазин Корзина"))
        assertEquals(PaymentKind.Income, p.kind)
        assertEquals(80_00L, p.amount)
    }

    @Test fun roublesAndNonBreakingSpaces() {
        val p = assertNotNull(parse("Списано 1 234,56 ₽ MAGNIT"))
        assertEquals(1234_56L, p.amount)
        assertEquals("RUB", p.currency)
        val q = assertNotNull(parse("Списано 12 000,00 смн"))
        assertEquals(12_000_00L, q.amount)
    }

    @Test fun dateInTheMessage() {
        val p = assertNotNull(parse("21.11.2026 14:35 Оплата 45 смн в Кафе Лето"))
        assertEquals(date("2026-11-21").atZone(testZone).withHour(14).withMinute(35).withSecond(0).withNano(0).toInstant(), p.date)
        assertEquals(45_00L, p.amount)
        assertEquals("Кафе Лето", p.payee)
    }

    @Test fun euroAfterTheNumberAndMerchantLabel() {
        val p = assertNotNull(parse("Debit 50.00 EUR Merchant: NETFLIX.COM"))
        assertEquals(PaymentKind.Expense, p.kind)
        assertEquals(50_00L, p.amount)
        assertEquals("EUR", p.currency)
        assertEquals("NETFLIX.COM", p.payee)
    }

    @Test fun notPayments() {
        assertNull(parse("Ваш код подтверждения 123456"))
        assertNull(parse("Скидка 20% на покупку в нашем магазине"))
        assertNull(parse("Баланс карты *1234: 1 000 смн"))
        assertNull(parse("Спишем платёж завтра"))
        assertNull(parse(""))
    }

    @Test fun numbersParse() {
        assertEquals(1234_56L, BankParser.parseNumber("1 234,56"))
        assertEquals(1234_56L, BankParser.parseNumber("1,234.56"))
        assertEquals(1234_00L, BankParser.parseNumber("1,234"))
        assertEquals(50L, BankParser.parseNumber("0,5"))
        assertEquals(1200_00L, BankParser.parseNumber("1200"))
        assertNull(BankParser.parseNumber("0"))
    }

    @Test fun fingerprintIgnoresSpacingAndCase() {
        assertEquals(BankParser.fingerprint("Списано 100 смн"), BankParser.fingerprint("  списано   100 СМН "))
    }

    @Test fun sameCategoryAsLastTimeForThePayee() {
        val s = sample()
        val book = s.book.copy(records = listOf(
            Record(type = RecordType.Expense, amount = 10_00, accountID = s.cash, categoryID = s.food, date = date("2026-11-01"), payee = "Корзина"),
        ))
        assertEquals(s.food, book.lastCategoryFor("корзина ", RecordType.Expense))
        assertNull(book.lastCategoryFor("Другой", RecordType.Expense))
        assertNull(book.lastCategoryFor("Корзина", RecordType.Income))
    }

    @Test fun similarRecordAlreadyEntered() {
        val s = sample()
        val book = s.book.copy(records = listOf(
            Record(type = RecordType.Expense, amount = 120_50, accountID = s.cash, categoryID = s.food, date = date("2026-11-20")),
        ))
        assertTrue(book.hasSimilarRecord(PaymentKind.Expense, 120_50, date("2026-11-20")))
        assertTrue(!book.hasSimilarRecord(PaymentKind.Expense, 120_50, date("2026-11-22")))
        // Дальше 20 минут от сообщения это уже другая покупка.
        assertTrue(!book.hasSimilarRecord(PaymentKind.Expense, 120_50, date("2026-11-20").plusSeconds(25 * 60)))
        assertTrue(!book.hasSimilarRecord(PaymentKind.Income, 120_50, date("2026-11-20")))
    }
}

class SuggestionInboxTest {
    private class Memory : NoticeStorage {
        var text: String? = null
        override fun load() = text
        override fun save(text: String) { this.text = text }
    }

    private val parsed = ParsedPayment(PaymentKind.Expense, 120_50, "TJS", listOf("1234"), "Корзина")
    private val now = java.time.Instant.parse("2026-11-21T10:00:00Z")
    private val clock = { now.plusSeconds(3600) }

    @Test fun theSameMessageIsOfferedOnce() {
        val s = sample()
        val inbox = SuggestionInbox(clock = clock)
        assertNotNull(inbox.add(parsed, "abc", "bank.app", s.book, now))
        assertNull(inbox.add(parsed, "abc", "bank.app", s.book, now.plusSeconds(60)))
        assertEquals(1, inbox.list.size)
    }

    @Test fun nothingIsOfferedWhenTheRecordIsAlreadyThere() {
        val s = sample()
        val book = s.book.copy(records = listOf(Record(type = RecordType.Expense, amount = 120_50, accountID = s.cash, categoryID = s.food, date = now)))
        val inbox = SuggestionInbox(clock = clock)
        assertNull(inbox.add(parsed, "abc", "bank.app", book, now))
        assertTrue(inbox.list.isEmpty())
    }

    @Test fun savedAndRestored() {
        val s = sample()
        val storage = Memory()
        val first = SuggestionInbox(storage, clock)
        val added = assertNotNull(first.add(parsed, "abc", "bank.app", s.book, now))
        val second = SuggestionInbox(storage, clock)
        assertEquals(1, second.list.size)
        assertEquals("Корзина", second.get(added.id)?.payee)
        // Отпечаток помнится и после перезапуска.
        assertNull(second.add(parsed, "abc", "bank.app", s.book, now.plusSeconds(10)))
        second.remove(added.id)
        assertTrue(second.list.isEmpty())
    }

    @Test fun twoIdenticalPurchasesInARowAreBothOffered() {
        val s = sample()
        val inbox = SuggestionInbox(clock = clock)
        val first = assertNotNull(inbox.add(parsed, "m1", "bank.app", s.book, now))
        // Человек записал первую покупку из предложения.
        val record = Record(type = RecordType.Expense, amount = 120_50, accountID = s.cash, categoryID = s.food, date = now)
        inbox.markAccepted(record.id.toString())
        inbox.remove(first.id)
        val book = s.book.copy(records = listOf(record))
        // Пришла вторая такая же покупка (другое сообщение): она не считается дублем первой.
        assertNotNull(inbox.add(parsed, "m2", "bank.app", book, now.plusSeconds(300)))
        // А запись, внесённая вручную, всё ещё гасит предложение.
        val manual = Record(type = RecordType.Expense, amount = 120_50, accountID = s.cash, categoryID = s.food, date = now.plusSeconds(600))
        assertNull(inbox.add(parsed, "m3", "bank.app", s.book.copy(records = listOf(manual)), now.plusSeconds(610)))
    }

    @Test fun oneManualRecordCancelsOnlyOneOfTwoIdenticalMessages() {
        val s = sample()
        // Человек внёс вручную одну из двух одинаковых покупок; пришли два сообщения.
        val manual = Record(type = RecordType.Expense, amount = 120_50, accountID = s.cash, categoryID = s.food, date = now)
        val book = s.book.copy(records = listOf(manual))
        val inbox = SuggestionInbox(clock = clock)
        assertNull(inbox.add(parsed, "a1", "bank.app", book, now.plusSeconds(30)))
        assertNotNull(inbox.add(parsed, "a2", "bank.app", book, now.plusSeconds(90)))
        // Третье такое же сообщение: вручную внесена всего одна запись, но предложение на вторую уже есть, и это третья покупка.
        assertNotNull(inbox.add(parsed, "a3", "bank.app", book, now.plusSeconds(150)))
    }

    @Test fun targetKeyRoundTrips() {
        val id = java.util.UUID.randomUUID()
        val target = assertNotNull(NoticeTarget.parse(NoticeTarget.Suggestion(id).key))
        assertTrue(target is NoticeTarget.Suggestion)
        assertEquals(id, target.id)
    }
}

class CardAccountsTest {
    @Test fun roundTrip() {
        val a = java.util.UUID.randomUUID()
        val b = java.util.UUID.randomUUID()
        val text = CardAccounts.with(CardAccounts.with("", "1234", a), "5678", b)
        assertEquals(mapOf("1234" to a, "5678" to b), CardAccounts.parse(text))
        // Новая привязка карты заменяет старую.
        assertEquals(b, CardAccounts.parse(CardAccounts.with(text, "1234", b))["1234"])
        assertTrue(CardAccounts.parse("мусор;12=").isEmpty())
    }
}

/** Сообщения банка Эсхата (Eskhata), по образцам пользователя; номера карт и телефона изменены. */
class EskhataMessagesTest {
    private fun parse(text: String): ParsedPayment? { useTestCalendar(); return BankParser.parse(text) }

    @Test fun walletTopUpFromAPhone() {
        val p = assertNotNull(parse("Пополнение кошелька\nСумма: 50.00 TJS\nОтправитель: 992*****3333"))
        assertEquals(PaymentKind.Income, p.kind)
        assertEquals(50_00L, p.amount)
        assertEquals("TJS", p.currency)
        // Телефон не карта; без карты речь о кошельке.
        assertEquals(listOf(BankParser.WALLET), p.cards)
        assertEquals("992*****3333", p.payee)
    }

    @Test fun walletTopUpThroughAService() {
        val p = assertNotNull(parse("Пополнение кошелька\nСервис: Душанбе Сити\nСумма: 594.00 TJS"))
        assertEquals(PaymentKind.Income, p.kind)
        assertEquals(594_00L, p.amount)
        assertEquals("Душанбе Сити", p.payee)
        val q = assertNotNull(parse("Пополнение кошелька\nСервис: Арванд\nСумма: 100.00 TJS"))
        assertEquals(100_00L, q.amount)
        assertEquals("Арванд", q.payee)
    }

    @Test fun cardDebitInLatinLetters() {
        val p = assertNotNull(parse("5058***1111 SPISANIE S KARTY 70.00 TJS, 15.11.26 13:00, DOSTUPNO:96.55 TJS"))
        assertEquals(PaymentKind.Expense, p.kind)
        assertEquals(70_00L, p.amount)
        assertEquals("TJS", p.currency)
        assertEquals(listOf("1111"), p.cards)
        assertEquals(date("2026-11-15").atZone(testZone).withHour(13).withMinute(0).withSecond(0).withNano(0).toInstant(), p.date)
        assertEquals("", p.payee)
    }

    @Test fun cardTopUpInLatinLetters() {
        val p = assertNotNull(parse("5058***1111 POPOLNENIE KARTY 219.33 TJS, 17.11.26 23:39, DOSTUPNO:245.88 TJS"))
        assertEquals(PaymentKind.Income, p.kind)
        assertEquals(219_33L, p.amount)
        assertEquals(listOf("1111"), p.cards)
    }

    @Test fun purchaseInAnotherCurrencyWithMerchant() {
        val p = assertNotNull(parse("4439***2222 POKUPKA 41.50 CNY, WEIXIN*Panduo platform, CN, 11.11.26 20:39, DOSTUPNO:62.54 TJS"))
        assertEquals(PaymentKind.Expense, p.kind)
        assertEquals(41_50L, p.amount)
        assertEquals("CNY", p.currency)
        assertEquals(listOf("2222"), p.cards)
        assertEquals("WEIXIN*Panduo platform", p.payee)
    }

    @Test fun walletAccountIsRemembered() {
        val a = java.util.UUID.randomUUID()
        assertEquals(mapOf(BankParser.WALLET to a), CardAccounts.parse(CardAccounts.with("", BankParser.WALLET, a)))
    }
}

class SuggestionDateTest {
    @Test fun dateFromTextIsFlagged() {
        val s = sample()
        val now = java.time.Instant.parse("2026-11-21T09:00:00Z")
        val inbox = SuggestionInbox(clock = { now.plusSeconds(60) })
        val withDate = ParsedPayment(PaymentKind.Expense, 10_00, "TJS", date = java.time.Instant.parse("2026-11-21T07:00:00Z"))
        val without = ParsedPayment(PaymentKind.Expense, 20_00, "TJS")
        val a = assertNotNull(inbox.add(withDate, "d1", "bank", s.book, now))
        val b = assertNotNull(inbox.add(without, "d2", "bank", s.book, now))
        assertTrue(a.dateFromText)
        assertTrue(!b.dateFromText)
        // Покупка в 12:00 по Душанбе, SMS пришло в 14:00: дата записи — время покупки, получение хранится отдельно.
        assertEquals(java.time.Instant.parse("2026-11-21T07:00:00Z"), a.date)
        assertEquals(now, a.created)
        assertEquals(now, b.date)
    }
}

class SuggestionInboxSafetyTest {
    private val parsed = ParsedPayment(PaymentKind.Expense, 10_00, "TJS")
    private val t0 = java.time.Instant.parse("2026-11-21T10:00:00Z")

    @Test fun messageOlderThanTwoDaysIsNotOffered() {
        val s = sample()
        val inbox = SuggestionInbox(clock = { t0 })
        assertNull(inbox.add(parsed, "old", "bank", s.book, t0.minusSeconds(3 * 24 * 3600)))
        assertNotNull(inbox.add(parsed, "fresh", "bank", s.book, t0.minusSeconds(24 * 3600)))
    }

    @Test fun anOldMessageKeptInAnNotificationIsNotOfferedAgainAfterTheSeenListIsTrimmed() {
        val s = sample()
        var now = t0
        val inbox = SuggestionInbox(clock = { now })
        val messageTime = t0.minusSeconds(3600)
        assertNotNull(inbox.add(parsed, "m", "bank", s.book, messageTime))
        // Через сутки то же сообщение снова приходит в обновлённом уведомлении: не предлагается.
        now = t0.plusSeconds(24 * 3600)
        assertNull(inbox.add(parsed, "m", "bank", s.book, messageTime))
        // Через 20 дней отпечаток уже стёрт, но сообщение давно старое и тоже не предлагается.
        now = t0.plusSeconds(20L * 24 * 3600)
        assertNull(inbox.add(parsed, "m", "bank", s.book, messageTime))
    }

    @Test fun readingTheListWhileAnotherThreadAddsDoesNotFail() {
        val s = sample()
        val inbox = SuggestionInbox(clock = { t0 })
        var failure: Throwable? = null
        val writer = Thread { try { for (i in 0 until 3000) inbox.add(parsed, "f$i", "bank", s.book, t0) } catch (e: Throwable) { failure = e } }
        val reader = Thread { try { repeat(3000) { inbox.list; inbox.get("none") } } catch (e: Throwable) { failure = e } }
        writer.start(); reader.start(); writer.join(); reader.join()
        assertNull(failure)
        assertEquals(3000, inbox.list.size)
    }
}

class BankZoneTest {
    private val text = "5058***1111 SPISANIE S KARTY 10.00 TJS, 21.11.26 12:00, DOSTUPNO:1.00 TJS"

    @Test fun bankTimeIsReadInTheBankZone() {
        useTestCalendar() // пояс телефона в тестах: Душанбе, UTC+5
        val phone = assertNotNull(BankParser.parse(text)).date
        assertEquals(java.time.Instant.parse("2026-11-21T07:00:00Z"), phone)
        // Телефон в другом поясе, но банк пишет по Душанбе: время платежа то же.
        AppCalendar.current = AppCalendar(java.time.ZoneId.of("Europe/Moscow"))
        val wrong = assertNotNull(BankParser.parse(text)).date
        assertEquals(java.time.Instant.parse("2026-11-21T09:00:00Z"), wrong)
        val right = assertNotNull(BankParser.parse(text, java.time.ZoneId.of("Asia/Dushanbe"))).date
        assertEquals(java.time.Instant.parse("2026-11-21T07:00:00Z"), right)
        useTestCalendar()
    }
}

/** Весь путь сообщения, как его проходит служба уведомлений: `offer` (разбор, отпечаток, повторы). */
class OfferPathTest {
    private val t0 = java.time.Instant.parse("2026-11-21T10:00:00Z")
    private val sms = "5058***1111 SPISANIE S KARTY 3.00 TJS, DOSTUPNO:96.55 TJS"

    @Test fun twoIdenticalMessagesAtDifferentTimesAreTwoSuggestions() {
        val s = sample()
        val inbox = SuggestionInbox(clock = { t0.plusSeconds(600) })
        assertNotNull(inbox.offer(sms, t0, "sms", s.book))
        assertNotNull(inbox.offer(sms, t0.plusSeconds(300), "sms", s.book))
        assertEquals(2, inbox.list.size)
    }

    @Test fun theSameMessageShownAgainByAnUpdatedNotificationIsOneSuggestion() {
        val s = sample()
        val inbox = SuggestionInbox(clock = { t0.plusSeconds(600) })
        assertNotNull(inbox.offer(sms, t0, "sms", s.book))
        // Уведомление обновилось, и то же сообщение пришло снова с тем же временем получения.
        assertNull(inbox.offer(sms, t0, "sms", s.book))
        assertEquals(1, inbox.list.size)
    }

    @Test fun notAPaymentAndOldMessagesGiveNothing() {
        val s = sample()
        val inbox = SuggestionInbox(clock = { t0 })
        assertNull(inbox.offer("Ваш код подтверждения 123456", t0, "sms", s.book))
        assertNull(inbox.offer(sms, t0.minusSeconds(3 * 24 * 3600), "sms", s.book))
        assertTrue(inbox.list.isEmpty())
    }

    @Test fun bankZoneReachesTheSuggestionDate() {
        val s = sample()
        val inbox = SuggestionInbox(clock = { t0 })
        val text = "5058***1111 SPISANIE S KARTY 4.00 TJS, 21.11.26 12:00, DOSTUPNO:1.00 TJS"
        val suggestion = assertNotNull(inbox.offer(text, t0, "sms", s.book, java.time.ZoneId.of("Europe/Moscow")))
        assertEquals(java.time.Instant.parse("2026-11-21T09:00:00Z"), suggestion.date)
    }

    @Test fun aManualRecordCancelsOnlyOneMessage() {
        val s = sample()
        val manual = Record(type = RecordType.Expense, amount = 3_00, accountID = s.cash, categoryID = s.food, date = t0)
        val book = s.book.copy(records = listOf(manual))
        val inbox = SuggestionInbox(clock = { t0.plusSeconds(600) })
        assertNull(inbox.offer(sms, t0.plusSeconds(30), "sms", book))
        assertNotNull(inbox.offer(sms, t0.plusSeconds(90), "sms", book))
    }

    @Test fun theCardAfterTheAmountIsNotThePayee() {
        val alone = BankParser.parse("Покупка 45 TJS, карта *1234, 29.12.26 18:00")!!
        assertEquals("", alone.payee)
        assertEquals(listOf("1234"), alone.cards)
        assertEquals("Корзина", BankParser.parse("Покупка 45 TJS, карта *1234, Корзина, 29.12.26 18:00")!!.payee)
    }
}
