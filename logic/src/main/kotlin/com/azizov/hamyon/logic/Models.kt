package com.azizov.hamyon.logic

import java.math.BigDecimal
import java.time.Instant
import java.util.UUID
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

/** Деньги в минимальных единицах (дирамы, центы). У всех валют здесь два знака после запятой. */
typealias Minor = Long

typealias Id = @Serializable(with = UuidSerializer::class) UUID
typealias Time = @Serializable(with = InstantSerializer::class) Instant
typealias Rate = @Serializable(with = BigDecimalSerializer::class) BigDecimal

// Имена в @SerialName — те же, что пишет iPhone в файл. Менять их нельзя: формат общий.

@Serializable
enum class RecordType {
    @SerialName("expense") Expense,
    @SerialName("income") Income,
    @SerialName("transfer") Transfer,
}

@Serializable
enum class AccountKind {
    @SerialName("cash") Cash,
    @SerialName("current") Current,
    @SerialName("card") Card,
    @SerialName("savings") Savings,
    @SerialName("credit") Credit,
    @SerialName("loan") Loan,
    @SerialName("investment") Investment,
    @SerialName("other") Other,
}

@Serializable
enum class PaymentType {
    @SerialName("cash") Cash,
    @SerialName("debitCard") DebitCard,
    @SerialName("creditCard") CreditCard,
    @SerialName("bankTransfer") BankTransfer,
    @SerialName("mobile") Mobile,
    @SerialName("web") Web,
    @SerialName("voucher") Voucher,
}

@Serializable
enum class RecordStatus {
    @SerialName("cleared") Cleared,
    @SerialName("pending") Pending,
    @SerialName("reconciled") Reconciled,
}

@Serializable
data class Currency(
    val code: String,
    /** Сколько основной валюты стоит одна единица этой. У основной валюты 1. */
    val rate: Rate,
    /** Когда изменено на любом устройстве (ставит хранилище); null в файлах до синхронизации. */
    val modified: Time? = null,
)

@Serializable
data class Account(
    val id: Id = UUID.randomUUID(),
    val name: String,
    val kind: AccountKind = AccountKind.Cash,
    val currency: String,
    val initialBalance: Minor = 0,
    /** Номер цвета в палитре приложения. */
    val color: Int = 0,
    val excludedFromStats: Boolean = false,
    val archived: Boolean = false,
    val order: Int = 0,
    val modified: Time? = null,
)

@Serializable
enum class CategoryKind {
    @SerialName("expense") Expense,
    @SerialName("income") Income,
}

@Serializable
data class Category(
    val id: Id = UUID.randomUUID(),
    val name: String,
    val parentID: Id? = null,
    val kind: CategoryKind = CategoryKind.Expense,
    val icon: String,
    val color: Int,
    val hidden: Boolean = false,
    val modified: Time? = null,
)

@Serializable
data class Record(
    val id: Id = UUID.randomUUID(),
    val type: RecordType,
    /** Всегда положительная; направление задаёт тип. */
    val amount: Minor,
    val accountID: Id,
    /** Только переводы: куда ушли деньги. */
    val toAccountID: Id? = null,
    /** Переводы между валютами: сколько пришло. Null — столько же, сколько `amount`. */
    val toAmount: Minor? = null,
    val categoryID: Id? = null,
    val date: Time,
    val note: String = "",
    val payee: String = "",
    val labelIDs: List<Id> = emptyList(),
    val paymentType: PaymentType = PaymentType.Cash,
    val status: RecordStatus = RecordStatus.Cleared,
    val plannedPaymentID: Id? = null,
    val debtID: Id? = null,
    /** Оплата в другой валюте, чем у счёта: сколько заплачено в той валюте. `amount` — то же в валюте счёта. */
    val originalAmount: Minor? = null,
    val originalCurrency: String? = null,
    val loanID: Id? = null,
    val goalID: Id? = null,
    /** Имена файлов фото. Null у записей без фото. */
    val photos: List<String>? = null,
    /** Курс валюты счёта к основной на момент записи. Null для основной валюты и старых записей. */
    val rate: Rate? = null,
    val modified: Time? = null,
) {
    val photoNames: List<String> get() = photos ?: emptyList()

    companion object {
        const val MAX_LABELS = 5
        const val MAX_PHOTOS = 3
    }
}

@Serializable
data class RecordLabel(
    val id: Id = UUID.randomUUID(),
    val name: String,
    val color: Int = 0,
    val archived: Boolean = false,
    val modified: Time? = null,
)

@Serializable
data class RecordTemplate(
    val id: Id = UUID.randomUUID(),
    val name: String,
    val type: RecordType = RecordType.Expense,
    val amount: Minor = 0,
    val accountID: Id? = null,
    val toAccountID: Id? = null,
    val categoryID: Id? = null,
    val payee: String = "",
    val note: String = "",
    val labelIDs: List<Id> = emptyList(),
    val paymentType: PaymentType = PaymentType.Cash,
    val modified: Time? = null,
)

@Serializable
enum class BudgetPeriod {
    @SerialName("week") Week,
    @SerialName("month") Month,
    @SerialName("year") Year,
    @SerialName("once") Once,
}

@Serializable
data class Budget(
    val id: Id = UUID.randomUUID(),
    val name: String,
    /** В основной валюте. */
    val amount: Minor,
    val period: BudgetPeriod = BudgetPeriod.Month,
    /** Только для `Once`. */
    val start: Time? = null,
    val end: Time? = null,
    /** Пусто — все категории расходов. */
    val categoryIDs: List<Id> = emptyList(),
    /** Пусто — все счета. */
    val accountIDs: List<Id> = emptyList(),
    /** Пусто — без фильтра по меткам. */
    val labelIDs: List<Id> = emptyList(),
    /** Предупреждать с этой доли бюджета, в процентах. */
    val alertPercent: Int = 80,
    val color: Int = 0,
    val modified: Time? = null,
)

@Serializable
enum class RepeatUnit {
    @SerialName("none") None,
    @SerialName("day") Day,
    @SerialName("week") Week,
    @SerialName("month") Month,
    @SerialName("year") Year,
}

@Serializable
data class PlannedPayment(
    val id: Id = UUID.randomUUID(),
    val name: String,
    val type: RecordType = RecordType.Expense,
    val amount: Minor,
    val accountID: Id,
    val toAccountID: Id? = null,
    val categoryID: Id? = null,
    val startDate: Time,
    val repeatUnit: RepeatUnit = RepeatUnit.Month,
    val repeatEvery: Int = 1,
    /** Остановить после этой даты. Null — без конца. */
    val endDate: Time? = null,
    /** Создаёт запись сама в день платежа, не ждёт подтверждения. */
    val autoConfirm: Boolean = false,
    val payee: String = "",
    val note: String = "",
    val labelIDs: List<Id> = emptyList(),
    val paymentType: PaymentType = PaymentType.Cash,
    /** Сколько повторов подтверждено или пропущено. Следующий — номер `handled`. */
    val handled: Int = 0,
    val remind: Boolean = false,
    /** Какие напоминания слать; null — да (старые файлы). */
    val remindDayBefore: Boolean? = null,
    val remindOnDay: Boolean? = null,
    /** Время напоминаний в минутах после полуночи; null — 09:00. */
    val remindMinutes: Int? = null,
    val modified: Time? = null,
) {
    val remindsDayBefore: Boolean get() = remindDayBefore ?: true
    val remindsOnDay: Boolean get() = remindOnDay ?: true
    val reminderMinutes: Int get() = remindMinutes ?: (9 * 60)
}

@Serializable
enum class GoalState {
    @SerialName("active") Active,
    @SerialName("paused") Paused,
    @SerialName("reached") Reached,
}

@Serializable
data class GoalEntry(
    val id: Id = UUID.randomUUID(),
    val date: Time,
    /** Отрицательная, если деньги забрали обратно. */
    val amount: Minor,
)

@Serializable
data class Goal(
    val id: Id = UUID.randomUUID(),
    val name: String,
    /** В основной валюте. */
    val target: Minor,
    val saved: Minor = 0,
    val desiredDate: Time? = null,
    val icon: String = "star.fill",
    val color: Int = 0,
    val note: String = "",
    val state: GoalState = GoalState.Active,
    /** Все вклады и возвраты; `saved` — их сумма. Null, если ничего не добавляли. */
    val deposits: List<GoalEntry>? = null,
    val modified: Time? = null,
)

@Serializable
enum class DebtDirection {
    /** Я дал и жду возврата. */
    @SerialName("lent") Lent,
    /** Я взял и должен вернуть. */
    @SerialName("borrowed") Borrowed,
}

@Serializable
enum class DebtState {
    @SerialName("active") Active,
    @SerialName("closed") Closed,
    @SerialName("forgiven") Forgiven,
}

@Serializable
data class Debt(
    val id: Id = UUID.randomUUID(),
    val direction: DebtDirection,
    val person: String,
    val note: String = "",
    val accountID: Id,
    /** В валюте счёта. */
    val amount: Minor,
    val date: Time,
    val dueDate: Time? = null,
    val state: DebtState = DebtState.Active,
    val modified: Time? = null,
)

@Serializable
enum class DashboardWidget {
    @SerialName("balanceTrend") BalanceTrend,
    @SerialName("lastRecords") LastRecords,
    @SerialName("spending") Spending,
    @SerialName("cashFlow") CashFlow,
    @SerialName("planned") Planned,
    @SerialName("budgets") Budgets,
    @SerialName("goals") Goals,
    /** В книгу не записывается: место блока хранится на устройстве, см. [DashboardWidget.Companion.home]. */
    @SerialName("frequent") Frequent;

    companion object
}

@Serializable
enum class LoanScheme {
    /** Равные платежи: проценты уменьшаются, доля долга растёт. */
    @SerialName("annuity") Annuity,
    /** Фиксированная доля долга каждый месяц плюс проценты на остаток: платежи уменьшаются. */
    @SerialName("differentiated") Differentiated,
}

/** Деньги, внесённые раньше графика. Срок остаётся, платежи уменьшаются. */
@Serializable
data class LoanExtraPayment(
    val id: Id = UUID.randomUUID(),
    val date: Time,
    val amount: Minor,
    /** Сколько платежей было записано, когда его внесли; null в старых файлах, там решает только дата. */
    val afterPayments: Int? = null,
)

@Serializable
data class Loan(
    val id: Id = UUID.randomUUID(),
    val name: String,
    /** Банк или человек. */
    val lender: String = "",
    /** В валюте счёта `accountID`. */
    val principal: Minor,
    /** Процентов в год, как вводит пользователь: 18.5. */
    val annualRate: Rate,
    val termMonths: Int,
    val scheme: LoanScheme = LoanScheme.Annuity,
    /** День получения денег. */
    val start: Time,
    /** Дата первого платежа; остальные в тот же день следующих месяцев. */
    val firstPayment: Time,
    /** Счёт, с которого идут платежи. */
    val accountID: Id,
    val note: String = "",
    /** Платёж, который банк берёт на самом деле, если он отличается от расчётного. Только аннуитет. */
    val customPayment: Minor? = null,
    /** Сколько платежей записано. */
    val handled: Int = 0,
    val extras: List<LoanExtraPayment> = emptyList(),
    val remind: Boolean = false,
    /** Записывает каждый платёж сам в его день, не ждёт подтверждения. */
    val autoPay: Boolean = false,
    val color: Int = 0,
    val modified: Time? = null,
)

/** След удаления, чтобы другое устройство не вернуло удалённое. */
@Serializable
data class Tombstone(
    val kind: String,
    val id: String,
    val date: Time,
)

@Serializable
data class ShoppingItem(
    val id: Id = UUID.randomUUID(),
    val name: String,
    /** Как написал пользователь: «2 л», «10 шт». */
    val quantity: String = "",
    /** За всё количество, в основной валюте. */
    val price: Minor? = null,
    val done: Boolean = false,
)

@Serializable
data class ShoppingList(
    val id: Id = UUID.randomUUID(),
    val name: String,
    /** Имя значка; по нему же выбирается цвет и набор подсказок. */
    val icon: String = "cart.fill",
    val items: List<ShoppingItem> = emptyList(),
    /** Что уже добавляли, свежее впереди: из этого подсказки. */
    val history: List<String> = emptyList(),
    /** Постоянные покупки: то, что берут всегда. */
    val staples: List<ShoppingItem> = emptyList(),
    /** Последняя цена и число покупок по названию строчными буквами. */
    val prices: Map<String, Minor> = emptyMap(),
    val bought: Map<String, Int> = emptyMap(),
    val modified: Time? = null,
)

/** Всё, чем владеет пользователь, одним JSON-файлом. Формат общий с iPhone. */
@Serializable
data class Book(
    /** Версия формата. Поднимать, когда новое поле или значение ломает чтение старой версией. */
    val version: Int = CURRENT_VERSION,
    val baseCurrency: String = "TJS",
    val currencies: List<Currency> = listOf(Currency("TJS", BigDecimal.ONE)),
    val accounts: List<Account> = emptyList(),
    val categories: List<Category> = emptyList(),
    val records: List<Record> = emptyList(),
    val labels: List<RecordLabel> = emptyList(),
    val templates: List<RecordTemplate> = emptyList(),
    val budgets: List<Budget> = emptyList(),
    val planned: List<PlannedPayment> = emptyList(),
    val goals: List<Goal> = emptyList(),
    val debts: List<Debt> = emptyList(),
    val widgets: List<DashboardWidget> = listOf(
        DashboardWidget.BalanceTrend,
        DashboardWidget.LastRecords,
        DashboardWidget.Spending,
        DashboardWidget.Planned,
        DashboardWidget.Budgets,
    ),
    val isSetUp: Boolean = false,
    /** Необязательное, чтобы открывались файлы, сохранённые до появления кредитов. */
    val loans: List<Loan>? = null,
    /** Списки покупок. Необязательное: старые версии открывают файл и без него, поэтому номер формата не меняется. */
    val shopping: List<ShoppingList>? = null,
    /** Что удалено и когда. */
    val deleted: List<Tombstone>? = null,
    /**
     * Не хранится: день, на который показаны остатки. Баланс считается по конец сегодняшнего дня, поэтому новый день
     * меняет суммы без правок; [Store.dayChanged] делает книгу «другой», и экраны пересчитываются.
     */
    @Transient val day: Long = 0,
) {
    companion object {
        const val CURRENT_VERSION = 2
    }
}
