package com.azizov.hamyon.logic

import java.io.File
import java.math.BigDecimal
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Файлы фото: хранилище не знает, как они устроены, только просит удалить или скопировать. */
interface PhotoFiles {
    fun delete(names: List<String>)
    fun copy(name: String): String?

    object None : PhotoFiles {
        override fun delete(names: List<String>) = Unit
        override fun copy(name: String): String? = null
    }
}

/** Что пошло не так при открытии или сохранении; экран сам подбирает текст из ресурсов. */
class StoreIssue(val kind: Kind, val detail: String = "") {
    enum class Kind {
        /** Файл повреждён; отложен рядом под именем `detail`. */
        CorruptSetAside,
        /** Файл повреждён, и отложить его не вышло. Ничего не сохраняется. */
        CorruptBlocked,
        /** Файл записан более новой версией. Ничего не сохраняется. */
        NewerVersion,
        /** Файл есть, но сейчас не читается. Ничего не сохраняется. */
        Unreadable,
        /** Не удалось записать. */
        SaveFailed,
    }
}

class Snapshot(val file: File, val date: Instant, val bytes: Long)

/** Держит книгу, сохраняет её в JSON-файл после каждого изменения и даёт правки, нужные экранам. */
class Store(
    private val file: File?,
    book: Book? = null,
    private val photos: PhotoFiles = PhotoFiles.None,
    private val clock: () -> Instant = { Instant.now() },
    private val zone: ZoneId = ZoneId.systemDefault(),
    /**
     * Писать файл в фоновом потоке (приложение): правка не ждёт диск, подряд идущие правки сливаются в одну запись
     * последнего состояния. Перед копией и при уходе приложения в фон вызывается `flush()`. В тестах запись сразу.
     */
    background: Boolean = false,
) {
    private val state = MutableStateFlow(book ?: Book())
    private val writer: java.util.concurrent.ExecutorService? =
        if (background) java.util.concurrent.Executors.newSingleThreadExecutor { r -> Thread(r, "hamyon-store").apply { isDaemon = true } } else null
    private val dirty = java.util.concurrent.atomic.AtomicBoolean(false)
    /** Последняя запись не удалась: файл старее книги. */
    @Volatile private var behind = false
    val book: StateFlow<Book> get() = state.asStateFlow()
    val current: Book get() = state.value

    /** Показывается один раз, если сохранённый файл не прочёлся; повреждённый лежит рядом с новым. */
    @Volatile
    var loadProblem: StoreIssue? = null
        private set

    /** Файл есть, но трогать его нельзя (не открылся или записан более новой версией). Пока так, ничего не сохраняется. */
    var blocked: StoreIssue? = null
        private set

    /** Сообщают о каждом сохранённом изменении, сначала старая книга (напоминания слушают здесь). */
    var onChange: ((Book, Book) -> Unit)? = null

    /** Сообщает, что книга уже не та (здесь слушает синхронизация). */
    var onEdit: (() -> Unit)? = null

    init {
        if (book == null && file != null && file.exists()) {
            val text = try {
                file.readText()
            } catch (e: Exception) {
                blocked = StoreIssue(StoreIssue.Kind.Unreadable, e.message ?: "")
                null
            }
            if (text != null) {
                try {
                    state.value = BookJson.decodeForStore(text)
                    if (state.value.isSetUp) makeSnapshot(daily = true)
                } catch (e: NewerVersionException) {
                    blocked = StoreIssue(StoreIssue.Kind.NewerVersion, e.version.toString())
                } catch (e: Exception) {
                    val stamp = DateTimeFormatter.ISO_INSTANT.format(clock().let { Instant.ofEpochSecond(it.epochSecond) }).replace(":", "-")
                    val aside = File(file.parentFile, "hamyon.corrupt-$stamp.json")
                    try {
                        Files.move(file.toPath(), aside.toPath())
                        loadProblem = StoreIssue(StoreIssue.Kind.CorruptSetAside, aside.name)
                    } catch (e2: Exception) {
                        blocked = StoreIssue(StoreIssue.Kind.CorruptBlocked)
                    }
                }
            }
        }
    }

    /** Каждое изменение идёт здесь, чтобы сохраниться один раз. `tracked = false` — без времени и следа удалений. */
    @Synchronized
    fun update(tracked: Boolean = true, change: (Book) -> Book) {
        val old = state.value
        var next = change(old)
        if (next == old) return
        if (tracked) next = next.track(old, clock())
        state.value = next
        save()
        onChange?.invoke(old, next)
        onEdit?.invoke()
    }

    /**
     * Принимает книгу, слитую с чужой: её время и отметки удалений уже верны. False, когда книгу успели изменить
     * после того, как слияние её прочитало (`replacing`), — тогда сливать надо заново.
     */
    @Synchronized
    fun adopt(merged: Book, replacing: Book): Boolean {
        if (state.value !== replacing) return false
        // День показа (`Book.day`) к данным не относится и остаётся здешним.
        update(tracked = false) { merged.copy(day = it.day) }
        return true
    }

    private fun save() {
        val executor = writer
        if (executor == null) { writeNow(); return }
        // Пишется последнее состояние на момент записи; несколько правок подряд дают одну запись.
        dirty.set(true)
        executor.execute { if (dirty.getAndSet(false)) writeNow() }
    }

    private fun writeNow() {
        val target = file ?: return
        if (blocked != null) return
        try {
            writeAtomically(target, BookJson.encode(state.value))
            behind = false
        } catch (e: Exception) {
            behind = true
            loadProblem = StoreIssue(StoreIssue.Kind.SaveFailed, e.message ?: "")
        }
    }

    /**
     * Ждёт, пока все поставленные в очередь записи лягут на диск (при уходе приложения в фон и перед копией файла).
     * False — записать не вышло и со второй попытки (диск полон).
     */
    fun flush(): Boolean {
        writer?.submit {}?.get()
        if (!behind) return true
        save()
        writer?.submit {}?.get()
        return !behind
    }

    /**
     * Остаток считается по конец сегодняшнего дня, поэтому новый день меняет суммы без всяких правок: книга
     * становится «другой» и экраны пересчитываются. Ничего не записывается. True, если день сменился.
     */
    @Synchronized
    fun dayChanged(now: Instant = clock()): Boolean {
        val day = now.startOfDay.epochSecond
        if (state.value.day == day) return false
        state.value = state.value.copy(day = day)
        return true
    }

    // MARK: Настройка и копии

    fun setUp(base: String) = update { DefaultData.book(base) }

    fun backupText(): String = BookJson.encode(current)

    fun restore(text: String) {
        val restored = BookJson.decodeForStore(text)
        makeSnapshot(daily = false)
        update { restored }
    }

    /** Стирает всё; приложение возвращается к первой настройке. */
    fun eraseAll() {
        val names = current.records.flatMap { it.photoNames }
        makeSnapshot(daily = false)
        update(tracked = false) { Book(deleted = listOf(everythingTombstone(clock()))) }
        photos.delete(names)
    }

    /** Удаляет записи месяца, в котором лежит `month`. Счета и всё остальное остаётся. Возвращает число удалённых. */
    fun eraseRecords(inMonthOf: Instant): Int {
        val range = AppCalendar(zone).monthRange(inMonthOf)
        val before = current.records.size
        makeSnapshot(daily = false)
        val names = current.records.filter { it.date in range }.flatMap { it.photoNames }
        update { it.copy(records = it.records.filter { r -> r.date !in range }).settle(it, clock()) }
        photos.delete(names)
        return before - current.records.size
    }

    // MARK: Страховочные копии

    private val snapshotsFolder: File? get() = file?.parentFile?.let { File(it, "Snapshots") }

    /**
     * Страховочные копии, новые первыми. Время изменения может совпасть до миллисекунды: тогда копия перед действием
     * (имя с часами) новее дневной, снятой при запуске.
     */
    fun snapshots(): List<Snapshot> {
        val folder = snapshotsFolder ?: return emptyList()
        val files = folder.listFiles { f -> f.extension == "json" } ?: return emptyList()
        return files.map { Snapshot(it, Instant.ofEpochMilli(it.lastModified()), it.length()) }
            .sortedWith(compareByDescending<Snapshot> { it.date }.thenByDescending { it.file.nameWithoutExtension })
    }

    /**
     * Откладывает сохранённый файл в сторону. `daily` делает не больше одной копии в день (при запуске);
     * иначе копия делается сразу, перед тем, что нельзя отменить.
     */
    fun makeSnapshot(daily: Boolean): File? {
        flush()
        val source = file ?: return null
        val folder = snapshotsFolder ?: return null
        if (blocked != null || !source.exists()) return null
        val pattern = if (daily) "yyyy-MM-dd" else "yyyy-MM-dd-HHmmss"
        val name = DateTimeFormatter.ofPattern(pattern).withZone(zone).format(clock())
        val target = File(folder, "hamyon-$name.json")
        if (target.exists()) return if (daily) null else target
        try {
            folder.mkdirs()
            Files.copy(source.toPath(), target.toPath())
        } catch (e: Exception) {
            return null
        }
        // Дневные копии и копии перед действиями хранятся раздельно: частые синхронизации не вытесняют вчерашний день.
        val (days, events) = snapshots().map { it.file }.partition { it.name.length == DAILY_NAME_LENGTH }
        for (old in days.sortedByDescending { it.name }.drop(DAILY_SNAPSHOT_LIMIT)) old.delete()
        for (old in events.sortedByDescending { it.name }.drop(SNAPSHOT_LIMIT)) old.delete()
        return target
    }

    /** Убирает фото, которые не использует ни одна запись. */
    fun deleteAllPhotos(): List<String> {
        val names = current.records.flatMap { it.photoNames }
        update { book -> book.copy(records = book.records.map { it.copy(photos = null) }) }
        photos.delete(names)
        return names
    }

    fun runDuePayments(now: Instant = clock()) = update { it.runAutoConfirm(now).first }

    // MARK: Правки

    fun save(account: Account) = update { book ->
        val index = book.accounts.indexOfFirst { it.id == account.id }
        if (index >= 0) {
            book.copy(accounts = book.accounts.toMutableList().also { it[index] = account })
        } else {
            val order = (book.accounts.maxOfOrNull { it.order } ?: -1) + 1
            book.copy(accounts = book.accounts + account.copy(order = order))
        }
    }

    /** Сохраняет счёт вместе с остатком, который пользователь на нём насчитал, см. [setBalance]. */
    fun save(account: Account, balance: Minor, recorded: Boolean) = update { book ->
        if (book.account(account.id) == null) return@update book
        book.copy(accounts = book.accounts.map { if (it.id == account.id) account else it })
            .setBalance(account.id, balance, recorded, clock())
    }

    /** Новый счёт, на котором сейчас `amount`, см. [Book.open]. */
    fun open(account: Account, amount: Minor, money: OpeningMoney) = update { it.open(account, amount, money, clock()) }

    /** Убирает счёт и всё, что имеет смысл только с ним. Последний счёт остаётся. */
    fun deleteAccount(id: Id) {
        if (current.accounts.size <= 1) return
        makeSnapshot(daily = false)
        update { book ->
            val name = book.account(id)?.name ?: Language.tr("счёт")
            // Перевод на другой счёт или с него реально двигал деньги того счёта:
            // он остаётся там простым доходом или расходом, и остаток того счёта не меняется.
            val records = book.records.map { original ->
                if (original.type != RecordType.Transfer) return@map original
                val other = original.toAccountID
                when {
                    original.accountID == id && other != null && other != id -> original.copy(
                        type = RecordType.Income, amount = original.toAmount ?: original.amount, accountID = other, rate = null,
                        note = original.note.ifEmpty { Language.tr("Перевод со счёта «%s»").format(name) }, toAccountID = null, toAmount = null,
                    )
                    original.toAccountID == id && original.accountID != id -> original.copy(
                        type = RecordType.Expense,
                        note = original.note.ifEmpty { Language.tr("Перевод на счёт «%s»").format(name) }, toAccountID = null, toAmount = null,
                    )
                    else -> original
                }
            }.filter { it.accountID != id && it.toAccountID != id }
            val loans = book.loans?.filter { it.accountID != id }
            book.copy(
                accounts = book.accounts.filter { it.id != id },
                records = records,
                planned = book.planned.filter { it.accountID != id && it.toAccountID != id },
                debts = book.debts.filter { it.accountID != id },
                loans = if (loans.isNullOrEmpty()) null else loans,
                templates = book.templates.map {
                    it.copy(
                        accountID = it.accountID.takeIf { account -> account != id },
                        toAccountID = it.toAccountID.takeIf { account -> account != id },
                    )
                },
            ).removingFromBudgets(setOf(id))
        }
    }

    fun moveAccounts(ordered: List<Id>) = update { book ->
        book.copy(accounts = book.accounts.map { account ->
            val position = ordered.indexOf(account.id)
            if (position >= 0) account.copy(order = position) else account
        })
    }

    fun save(record: Record) = update { book ->
        var r = record.copy(labelIDs = record.labelIDs.take(Record.MAX_LABELS))
        if (r.type != RecordType.Transfer) r = r.copy(toAccountID = null, toAmount = null)
        if (r.type == RecordType.Transfer) r = r.copy(categoryID = null)
        if (r.type == RecordType.Transfer || r.originalCurrency == book.currencyOf(r.accountID)) {
            r = r.copy(originalAmount = null, originalCurrency = null)
        }
        val index = book.records.indexOfFirst { it.id == r.id }
        val next = if (index >= 0) book.copy(records = book.records.toMutableList().also { it[index] = r })
        else book.copy(records = book.records + r)
        next.settle(book, clock())
    }

    fun deleteRecord(id: Id) {
        val names = current.records.firstOrNull { it.id == id }?.photoNames ?: emptyList()
        update { book -> book.copy(records = book.records.filter { it.id != id }).settle(book, clock()) }
        photos.delete(names)
    }

    /** Копия с сегодняшней датой как отдельная запись: по сегодняшнему курсу и не второй платёж по долгу, кредиту или цели. */
    fun duplicate(id: Id): Record? {
        val source = current.records.firstOrNull { it.id == id } ?: return null
        // У копии свои файлы, чтобы удаление одной записи не уносило фото другой.
        val copies = source.photoNames.mapNotNull { photos.copy(it) }
        val copy = source.copy(
            id = UUID.randomUUID(), date = clock(), rate = null, plannedPaymentID = null,
            debtID = null, loanID = null, goalID = null, photos = copies.ifEmpty { null },
        )
        save(copy)
        return copy
    }

    fun save(category: Category) = update { book ->
        val index = book.categories.indexOfFirst { it.id == category.id }
        if (index >= 0) {
            val list = book.categories.toMutableList()
            list[index] = category
            // Подкатегории следуют за видом родителя.
            for (i in list.indices) if (list[i].parentID == category.id) list[i] = list[i].copy(kind = category.kind)
            book.copy(categories = list)
        } else book.copy(categories = book.categories + category)
    }

    /** Записи удалённой подкатегории переходят к родителю; записи удалённой верхней теряют категорию. */
    fun deleteCategory(id: Id) {
        if (current.budgetsOnly(current.withChildren(id)).isNotEmpty()) makeSnapshot(daily = false)
        update { book ->
            val category = book.category(id) ?: return@update book
            val removed = book.withChildren(id)
            fun move(c: Id?): Id? = if (c != null && c in removed) category.parentID else c
            book.copy(
                records = book.records.map { it.copy(categoryID = move(it.categoryID)) },
                planned = book.planned.map { it.copy(categoryID = move(it.categoryID)) },
                templates = book.templates.map { it.copy(categoryID = move(it.categoryID)) },
            ).removingFromBudgets(removed).let { next -> next.copy(categories = next.categories.filter { it.id !in removed }) }
        }
    }

    fun save(label: RecordLabel) = update { book ->
        val index = book.labels.indexOfFirst { it.id == label.id }
        if (index >= 0) book.copy(labels = book.labels.toMutableList().also { it[index] = label })
        else book.copy(labels = book.labels + label)
    }

    fun deleteLabel(id: Id) {
        if (current.budgetsOnly(setOf(id)).isNotEmpty()) makeSnapshot(daily = false)
        update { book ->
            fun strip(list: List<Id>) = list.filter { it != id }
            book.copy(
                labels = book.labels.filter { it.id != id },
                records = book.records.map { it.copy(labelIDs = strip(it.labelIDs)) },
                planned = book.planned.map { it.copy(labelIDs = strip(it.labelIDs)) },
                templates = book.templates.map { it.copy(labelIDs = strip(it.labelIDs)) },
            ).removingFromBudgets(setOf(id))
        }
    }

    fun save(template: RecordTemplate) = update { book ->
        val index = book.templates.indexOfFirst { it.id == template.id }
        if (index >= 0) book.copy(templates = book.templates.toMutableList().also { it[index] = template })
        else book.copy(templates = book.templates + template)
    }

    fun deleteTemplate(id: Id) = update { it.copy(templates = it.templates.filter { t -> t.id != id }) }

    fun save(budget: Budget) = update { book ->
        val index = book.budgets.indexOfFirst { it.id == budget.id }
        if (index >= 0) book.copy(budgets = book.budgets.toMutableList().also { it[index] = budget })
        else book.copy(budgets = book.budgets + budget)
    }

    /**
     * Предложенные бюджеты становятся обычными месячными: у существующего новый лимит, остальные добавляются.
     * `removing` — старые бюджеты тех же трат; удаление нельзя отменить с экрана, поэтому сначала страховочная копия.
     */
    fun applyBudgets(plans: List<BudgetPlan>, removing: Set<Id> = emptySet()) {
        if (removing.isNotEmpty()) makeSnapshot(daily = false)
        update { book ->
            val budgets = book.budgets.filter { it.id !in removing }.toMutableList()
            for (plan in plans) {
                if (plan.amount <= 0) continue
                val index = budgets.indexOfFirst { it.id == plan.existingID }
                if (index >= 0) {
                    val old = budgets[index]
                    budgets[index] = old.copy(amount = plan.amount, categoryIDs = if (BudgetAdvice.isRest(old.name)) plan.categoryIDs else old.categoryIDs)
                } else {
                    budgets += Budget(name = plan.name, amount = plan.amount, categoryIDs = plan.categoryIDs, color = budgets.size)
                }
            }
            book.copy(budgets = budgets)
        }
    }

    fun deleteBudget(id: Id) = update { it.copy(budgets = it.budgets.filter { b -> b.id != id }) }

    fun save(payment: PlannedPayment) = update { book ->
        val index = book.planned.indexOfFirst { it.id == payment.id }
        if (index < 0) return@update book.copy(planned = book.planned + payment)
        // Форма держит копию: платёж, записанный сам, пока она была открыта, остаётся записанным.
        var changed = payment.copy(handled = book.planned[index].handled)
        // Новая дата начала или ритм: то, что уже записано или пропущено, остаётся обработанным,
        // чтобы прошлые повторы не наступали (и не записывались) второй раз.
        val old = book.planned[index]
        if (old.startDate != payment.startDate || old.repeatUnit != payment.repeatUnit || old.repeatEvery != payment.repeatEvery) {
            changed = changed.copy(handled = 0)
            if (old.handled > 0) {
                val pivot = book.nextDate(old) ?: clock()
                changed = changed.copy(handled = book.occurrencesHandled(changed, pivot))
            }
        }
        book.copy(planned = book.planned.toMutableList().also { it[index] = changed })
    }

    fun deletePlanned(id: Id) = update { book ->
        book.copy(
            planned = book.planned.filter { it.id != id },
            records = book.records.map { if (it.plannedPaymentID == id) it.copy(plannedPaymentID = null) else it },
        )
    }

    fun confirmPlanned(id: Id) = update { it.confirm(id, clock()) }

    fun undoLastPlanned(id: Id) = update { it.undoLast(id) }

    fun skipPlanned(id: Id) = update { it.skip(id) }

    fun save(goal: Goal) = update { book ->
        var g = goal.recordDeposit(clock())
        // «Достигнута» — это сделано и деньги сняты; цель с деньгами ещё копится.
        if (g.state == GoalState.Reached && g.saved > 0) g = g.copy(state = GoalState.Active)
        val index = book.goals.indexOfFirst { it.id == g.id }
        if (index >= 0) book.copy(goals = book.goals.toMutableList().also { it[index] = g })
        else book.copy(goals = book.goals + g)
    }

    /**
     * Кладёт деньги в цель (положительное) или снимает (отрицательное). Со счётом деньги реально двигаются:
     * расход на нём за то, что ушло, доход за то, что вернулось.
     */
    fun addToGoal(id: Id, amount: Minor, accountID: Id? = null, now: Instant = clock()) = update { book ->
        val index = book.goals.indexOfFirst { it.id == id }
        if (index < 0) return@update book
        val before = book.goals[index].saved
        var goal = book.goals[index].copy(saved = maxOf(0L, before + amount))
        val moved = goal.saved - before
        goal = goal.recordDeposit(now)
        // Деньги в завершённую цель запускают её снова.
        if (goal.state == GoalState.Reached && goal.saved > 0) goal = goal.copy(state = GoalState.Active)
        book.copy(goals = book.goals.toMutableList().also { it[index] = goal })
            .recordGoalMoney(moved, goal, accountID, now)
    }

    /** Снимает всё с цели и отмечает её достигнутой; со счётом деньги возвращаются на него. */
    fun completeGoal(id: Id, accountID: Id? = null, now: Instant = clock()) = update { book ->
        val index = book.goals.indexOfFirst { it.id == id }
        if (index < 0) return@update book
        val before = book.goals[index].saved
        val goal = book.goals[index].copy(saved = 0).recordDeposit(now).copy(state = GoalState.Reached)
        book.copy(goals = book.goals.toMutableList().also { it[index] = goal })
            .recordGoalMoney(-before, goal, accountID, now)
    }

    /** Начинает достигнутую цель заново: та же сумма, ничего не отложено. */
    fun repeatGoal(id: Id, now: Instant = clock()) = update { book ->
        val index = book.goals.indexOfFirst { it.id == id }
        if (index < 0) return@update book
        var goal = book.goals[index].copy(saved = 0).recordDeposit(now).copy(state = GoalState.Active)
        val date = goal.desiredDate
        if (date != null && date < now) goal = goal.copy(desiredDate = null)
        book.copy(goals = book.goals.toMutableList().also { it[index] = goal })
    }

    fun deleteGoal(id: Id) = update { book ->
        // Деньги, что двигались, остаются обычными записями.
        book.copy(
            goals = book.goals.filter { it.id != id },
            records = book.records.map { if (it.goalID == id) it.copy(goalID = null) else it },
        )
    }

    /** Сохраняет долг и держит его открывающую запись (деньги, что ушли или пришли) в согласии с ним. */
    fun save(debt: Debt) = update { book ->
        val category = book.debtsCategoryID(if (debt.direction == DebtDirection.Lent) CategoryKind.Expense else CategoryKind.Income)
        val verb = Language.tr(if (debt.direction == DebtDirection.Lent) "Дал в долг" else "Взял в долг")
        val opening = Record(
            type = openingType(debt.direction), amount = debt.amount, accountID = debt.accountID,
            categoryID = category, date = debt.date, note = "$verb: ${debt.person}", payee = debt.person, debtID = debt.id,
        )
        val index = book.debts.indexOfFirst { it.id == debt.id }
        if (index < 0) return@update book.copy(debts = book.debts + debt, records = book.records + opening).settle(book, clock())
        val oldType = openingType(book.debts[index].direction)
        val debts = book.debts.toMutableList().also { it[index] = debt }
        val recordIndex = book.records.indexOfFirst { it.debtID == debt.id && it.type == oldType }
        val next = if (recordIndex >= 0) {
            val record = book.records[recordIndex]
            val updated = record.copy(
                type = opening.type, amount = debt.amount, accountID = debt.accountID, date = debt.date,
                payee = debt.person, categoryID = record.categoryID ?: category,
            )
            book.copy(debts = debts, records = book.records.toMutableList().also { it[recordIndex] = updated })
        } else book.copy(debts = debts, records = book.records + opening)
        next.settle(book, clock())
    }

    /** Платёж по долгу. Закрывает его, когда ничего не осталось. */
    fun addRepayment(debtID: Id, amount: Minor, accountID: Id, date: Instant) = update { book ->
        val index = book.debts.indexOfFirst { it.id == debtID }
        if (index < 0 || amount <= 0) return@update book
        val debt = book.debts[index]
        val category = book.debtsCategoryID(if (debt.direction == DebtDirection.Lent) CategoryKind.Income else CategoryKind.Expense)
        val record = Record(
            type = repaymentType(debt.direction), amount = amount, accountID = accountID, categoryID = category,
            date = date, note = Language.tr("Возврат долга: %s").format(debt.person), payee = debt.person, debtID = debtID,
        )
        var next = book.copy(records = book.records + record)
        if (next.remaining(debt) == 0L) {
            next = next.copy(debts = next.debts.toMutableList().also { it[index] = debt.copy(state = DebtState.Closed) })
        }
        next
    }

    fun setDebtState(state: DebtState, id: Id) = update { book ->
        book.copy(debts = book.debts.map { if (it.id == id) it.copy(state = state) else it })
    }

    /** Убирает долг. Его записи остаются обычными, ведь деньги правда двигались. */
    fun deleteDebt(id: Id) = update { book ->
        book.copy(
            debts = book.debts.filter { it.id != id },
            records = book.records.map { if (it.debtID == id) it.copy(debtID = null) else it },
        )
    }

    // MARK: Кредиты

    /** Сохраняет кредит. Новый может ещё и зачислить сумму на счёт доходом. */
    fun save(loan: Loan, creditToAccount: Boolean = false) = update { book ->
        @Suppress("NAME_SHADOWING") val loan = loan.settingHandled(loan.handled)
        val all = book.allLoans.toMutableList()
        var next = book
        val index = all.indexOfFirst { it.id == loan.id }
        if (index >= 0) {
            all[index] = loan
        } else {
            all += loan
            if (creditToAccount) {
                val category = book.debtsCategoryID(CategoryKind.Income)
                next = next.copy(records = next.records + Record(
                    type = RecordType.Income, amount = loan.principal, accountID = loan.accountID, categoryID = category,
                    date = loan.start, note = Language.tr("Кредит: %s").format(loan.name), payee = loan.lender, loanID = loan.id,
                ))
            }
        }
        next.copy(loans = all).runLoanAutoPay(clock()).first
    }

    /** Убирает кредит; его записи остаются обычными. */
    fun deleteLoan(id: Id) = update { book ->
        val loans = book.loans?.filter { it.id != id }
        book.copy(
            loans = if (loans.isNullOrEmpty()) null else loans,
            records = book.records.map { if (it.loanID == id) it.copy(loanID = null) else it },
        )
    }

    /** Записывает следующий платёж по кредиту и двигает график. */
    fun payNextInstallment(loanID: Id) = update { book ->
        val loans = book.loans ?: return@update book
        val index = loans.indexOfFirst { it.id == loanID }
        if (index < 0) return@update book
        val next = book.summary(loans[index]).nextInstallment ?: return@update book
        book.copy(
            records = book.records + book.paymentRecord(loans[index], next, clock()),
            loans = loans.toMutableList().also { it[index] = loans[index].copy(handled = loans[index].handled + 1) },
        )
    }

    /** Деньги раньше графика: уходят со счёта сейчас, а следующие платежи уменьшаются. */
    fun addExtraPayment(loanID: Id, amount: Minor, date: Instant) = update { book ->
        val loans = book.loans ?: return@update book
        val index = loans.indexOfFirst { it.id == loanID }
        if (amount <= 0 || index < 0) return@update book
        val extra = LoanExtraPayment(date = date, amount = amount, afterPayments = loans[index].handled)
        val loan = loans[index].copy(extras = loans[index].extras + extra)
        val category = book.debtsCategoryID(CategoryKind.Expense)
        book.copy(
            records = book.records + Record(
                type = RecordType.Expense, amount = amount, accountID = loan.accountID, categoryID = category, date = date,
                note = "$extraPaymentNote: ${loan.name}", payee = loan.lender, loanID = loanID,
            ),
            loans = loans.toMutableList().also { it[index] = loan },
        )
    }

    fun setRate(code: String, rate: BigDecimal) = update { book ->
        if (code == book.baseCurrency || rate.signum() <= 0) return@update book
        val index = book.currencies.indexOfFirst { it.code == code }
        if (index >= 0) book.copy(currencies = book.currencies.toMutableList().also { it[index] = it[index].copy(rate = rate) })
        else book.copy(currencies = book.currencies + Currency(code, rate))
    }

    fun changeBaseCurrency(code: String) = update { it.changeBaseCurrency(code) ?: it }

    /** Валюту можно убрать, только если ей не пользуется ни один счёт. */
    fun deleteCurrency(code: String) = update { book ->
        if (code == book.baseCurrency || book.accounts.any { it.currency == code }) book
        else book.copy(currencies = book.currencies.filter { it.code != code })
    }

    /**
     * Блоки главной. «Частые траты» в книгу не пишутся (старые сборки такого блока не знают): возвращается их место,
     * чтобы экран сохранил его в настройках (`frequentPlace`, -1 — блок убран).
     */
    fun setWidgets(widgets: List<DashboardWidget>): Int {
        update { it.copy(widgets = widgets.filter { w -> w != DashboardWidget.Frequent }) }
        return widgets.indexOf(DashboardWidget.Frequent)
    }

    companion object {
        /** Сколько копий перед действиями (сброс, загрузка, синхронизация) хранится; старые уходят первыми. */
        const val SNAPSHOT_LIMIT = 10
        /** Сколько дневных копий хранится, отдельно от остальных. */
        const val DAILY_SNAPSHOT_LIMIT = 10
        /** Длина имени дневной копии: `hamyon-2026-01-01.json`. */
        private const val DAILY_NAME_LENGTH = 22
    }
}
