package com.azizov.hamyon.logic

import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Перенесено из ReminderTests, ReminderOptionTests, NoticeInboxTests и части LoanTests. */
class ReminderTest {
    @Test fun paymentAndDebtReminders() {
        val s = sample()
        val now = date("2026-11-08")
        val rent = PlannedPayment(name = "Аренда", amount = 2500_00, accountID = s.cash, categoryID = s.food, startDate = date("2026-11-10"), remind = true)
        val quiet = PlannedPayment(name = "Тихий", amount = 1, accountID = s.cash, startDate = date("2026-11-10"), remind = false)
        val book = s.book.copy(
            planned = listOf(rent, quiet),
            debts = listOf(Debt(direction = DebtDirection.Lent, person = "Фаррух", accountID = s.cash, amount = 500_00,
                date = date("2026-11-01"), dueDate = date("2026-11-20"))),
        )
        val notices = Reminders.notices(book, now = now)
        // Аренда 10 ноября и 10 декабря (10 января дальше 60 дней): 2 повтора × 2 напоминания; долг: 2.
        assertEquals(4, notices.count { it.id.startsWith("payment.${rent.id.track()}") })
        assertFalse(notices.any { it.id.startsWith("payment.${quiet.id.track()}") })
        assertEquals(2, notices.count { it.id.startsWith("debt.") })
        val first = notices[0]
        assertEquals(NoticeKind.PaymentBefore, first.kind)
        assertEquals("Аренда", first.name)
        assertEquals(9, AppCalendar.current.at(first.date).dayOfMonth)
        assertEquals(9, AppCalendar.current.at(first.date).hour)
        assertEquals(notices.sortedBy { it.date }, notices)
        assertTrue(Reminders.notices(book, payments = false, debts = false, loans = false, now = now).isEmpty())
    }

    @Test fun budgetAlertsFireOnceWhenCrossing() {
        val s = sample()
        val now = date("2026-11-08")
        val book = s.book.copy(budgets = listOf(Budget(name = "Еда", amount = 100_00, categoryIDs = listOf(s.food), alertPercent = 80)))
        val after = book.copy(records = book.records + Record(type = RecordType.Expense, amount = 85_00, accountID = s.cash, categoryID = s.food, date = date("2026-11-05")))
        val warn = Reminders.budgetAlerts(book, after, now)
        assertTrue(warn.size == 1 && warn[0].id.endsWith(".warn"))
        val over = after.copy(records = after.records + Record(type = RecordType.Expense, amount = 20_00, accountID = s.cash, categoryID = s.food, date = date("2026-11-06")))
        val alerts = Reminders.budgetAlerts(after, over, now)
        assertTrue(alerts.size == 1 && alerts[0].id.endsWith(".over"))
        assertTrue(Reminders.budgetAlerts(over, over, now).isEmpty(), "без нового пересечения повтора нет")
    }

    @Test fun loanRemindersFollowTheSwitch() {
        val s = sample()
        var item = Loan(name = "Автокредит", principal = 30_000_00, annualRate = dec("18"), termMonths = 24,
            start = date("2026-11-10"), firstPayment = date("2026-12-10"), accountID = s.cash, remind = false)
        var withLoan = s.book.copy(loans = listOf(item))
        assertTrue(Reminders.notices(withLoan, now = date("2026-11-11")).isEmpty())
        item = item.copy(remind = true)
        withLoan = s.book.copy(loans = listOf(item))
        val notices = Reminders.notices(withLoan, now = date("2026-11-11"))
        // В горизонт 60 дней входят 10 декабря и 10 января, у каждого напоминание за день и в день.
        assertEquals(4, notices.size)
        assertTrue(notices.all { it.target == NoticeTarget.Loan(item.id) })
    }

    @Test fun onlyTheChosenRemindersAtTheChosenTime() {
        val s = sample()
        val payment = PlannedPayment(name = "Связь", amount = 75_00, accountID = s.cash, startDate = date("2026-11-20"),
            remind = true, remindDayBefore = false, remindMinutes = 8 * 60 + 30, repeatUnit = RepeatUnit.None)
        val book = s.book.copy(planned = listOf(payment))
        val notices = Reminders.notices(book, now = date("2026-11-11"))
        assertEquals(1, notices.size)
        assertTrue(notices[0].id.endsWith(".day"))
        val moment = AppCalendar.current.at(notices[0].date)
        assertEquals(8, moment.hour)
        assertEquals(30, moment.minute)
        assertEquals(NoticeTarget.Payment(payment.id), notices[0].target)
    }

    @Test fun targetsSurviveTheirKey() {
        val id = UUID.randomUUID()
        for (target in listOf(NoticeTarget.Payment(id), NoticeTarget.Loan(id), NoticeTarget.Debt(id), NoticeTarget.Budget(id))) {
            assertEquals(target, NoticeTarget.parse(target.key))
        }
        assertNull(NoticeTarget.parse("nonsense"))
    }

    private fun rentBook(): Pair<Book, PlannedPayment> {
        val s = sample()
        val rent = PlannedPayment(name = "Аренда", amount = 2500_00, accountID = s.cash, categoryID = s.food,
            startDate = date("2026-11-10"), remind = true, repeatUnit = RepeatUnit.None)
        return s.book.copy(planned = listOf(rent)) to rent
    }

    @Test fun remindersArriveOnlyWhenTheirTimeComes() {
        val (book, _) = rentBook()
        val inbox = NoticeInbox()
        inbox.sync(book, date("2026-11-08"), payments = true, debts = false, loans = false)
        assertTrue(inbox.list.isEmpty(), "ничего ещё не пришло")
        inbox.sync(book, date("2026-11-09"), payments = true, debts = false, loans = false)
        assertEquals(listOf(NoticeKind.PaymentBefore), inbox.list.map { it.kind })
        inbox.sync(book, date("2026-11-10"), payments = true, debts = false, loans = false)
        assertEquals(listOf(NoticeKind.PaymentDay, NoticeKind.PaymentBefore), inbox.list.map { it.kind })
    }

    @Test fun aSwipedReminderDoesNotComeBack() {
        val (book, _) = rentBook()
        val inbox = NoticeInbox()
        inbox.sync(book, date("2026-11-08"), payments = true, debts = false, loans = false)
        inbox.sync(book, date("2026-11-09"), payments = true, debts = false, loans = false)
        inbox.dismiss(inbox.list[0].id)
        inbox.sync(book, date("2026-11-09"), payments = true, debts = false, loans = false)
        inbox.sync(book, date("2026-11-10"), payments = true, debts = false, loans = false)
        assertEquals(listOf(NoticeKind.PaymentDay), inbox.list.map { it.kind })
    }

    @Test fun dealingWithAPaymentClearsItsReminders() {
        val (book, rent) = rentBook()
        val inbox = NoticeInbox()
        inbox.sync(book, date("2026-11-08"), payments = true, debts = false, loans = false)
        inbox.sync(book, date("2026-11-10"), payments = true, debts = false, loans = false)
        assertEquals(2, inbox.list.size)
        inbox.dismiss(NoticeTarget.Payment(rent.id))
        assertTrue(inbox.list.isEmpty())
    }

    @Test fun budgetAlertsAndOldRemindersAreHandled() {
        val (book, _) = rentBook()
        val inbox = NoticeInbox()
        val alert = Notice("budget.x.warn", NoticeTarget.Budget(UUID.randomUUID()).key, date("2026-11-09"), NoticeKind.BudgetWarn, "Бюджет")
        inbox.add(listOf(alert, alert))
        assertEquals(1, inbox.list.size, "одно и то же предупреждение дважды не добавляется")
        inbox.sync(book, date("2026-12-20"), payments = true, debts = false, loans = false)
        assertTrue(inbox.list.isEmpty(), "предупреждения старше 30 дней убираются")
    }

    @Test
    fun aResetClearsTheNotificationsList() {
        val s = sample()
        val rent = PlannedPayment(name = "Аренда", amount = 100_00, accountID = s.cash, startDate = date("2026-11-10"), remind = true, repeatUnit = RepeatUnit.None)
        val budget = Budget(name = "Еда", amount = 100_00)
        var book = s.book.copy(planned = listOf(rent), budgets = listOf(budget))
        val inbox = NoticeInbox()
        inbox.sync(book, date("2026-11-08"), payments = true, debts = false, loans = false)
        inbox.add(listOf(Notice(id = "budget.x.over", targetKey = NoticeTarget.Budget(budget.id).key, date = date("2026-11-09"), kind = NoticeKind.BudgetOver, name = "Бюджет")))
        inbox.sync(book, date("2026-11-10"), payments = true, debts = false, loans = false)
        kotlin.test.assertEquals(3, inbox.list.size)
        // Удалён только платёж: предупреждение бюджета остаётся.
        book = book.copy(planned = emptyList())
        inbox.sync(book, date("2026-11-10"), payments = true, debts = false, loans = false)
        kotlin.test.assertEquals(listOf<NoticeTarget>(NoticeTarget.Budget(budget.id)), inbox.list.map { it.target })
        inbox.sync(Book(), date("2026-11-10"), payments = true, debts = false, loans = false)
        kotlin.test.assertTrue(inbox.list.isEmpty())
    }
}
