package com.azizov.hamyon.ui.components

import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Brush
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.Icons
import androidx.compose.material3.LocalContentColor
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import com.azizov.hamyon.ui.format.Glyphs
import androidx.compose.material3.Icon
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.azizov.hamyon.R
import com.azizov.hamyon.logic.Account
import com.azizov.hamyon.logic.Book
import com.azizov.hamyon.logic.Budget
import com.azizov.hamyon.logic.BudgetStatus
import com.azizov.hamyon.logic.Goal
import com.azizov.hamyon.logic.Id
import com.azizov.hamyon.logic.Minor
import com.azizov.hamyon.logic.PlannedPayment
import com.azizov.hamyon.logic.Record
import com.azizov.hamyon.logic.RecordType
import com.azizov.hamyon.logic.account
import com.azizov.hamyon.logic.budgetCategories
import com.azizov.hamyon.logic.category
import com.azizov.hamyon.logic.currencyOf
import com.azizov.hamyon.logic.goalProgress
import com.azizov.hamyon.logic.label
import com.azizov.hamyon.ui.format.IconCatalog
import com.azizov.hamyon.ui.format.LocalMoneyFormat
import com.azizov.hamyon.ui.format.dayTitle
import com.azizov.hamyon.ui.format.shortDate
import com.azizov.hamyon.ui.format.timeOfDay
import com.azizov.hamyon.ui.theme.HamyonTheme
import com.azizov.hamyon.ui.theme.tagColor
import kotlin.math.roundToInt
import com.azizov.hamyon.ui.theme.HamyonType

@Composable
fun recordTypeTitle(type: RecordType): String = stringResource(
    when (type) {
        RecordType.Expense -> R.string.type_expense
        RecordType.Income -> R.string.type_income
        RecordType.Transfer -> R.string.type_transfer
    },
)

@Composable
fun recordTint(type: RecordType): Color {
    val c = HamyonTheme.colors
    return when (type) {
        RecordType.Expense -> c.expense
        RecordType.Income -> c.income
        RecordType.Transfer -> c.balance
    }
}

/** Сумма записи с направлением: красная с минусом для расхода, зелёная с плюсом для дохода. */
@Composable
fun DirectedMoney(amount: Minor, currency: String, type: RecordType?, modifier: Modifier = Modifier, fontSize: Float = HamyonType.Body.value) {
    val fmt = LocalMoneyFormat.current
    val c = HamyonTheme.colors
    val text = when (type) {
        RecordType.Expense -> "−" + fmt.money(amount, currency)
        RecordType.Income -> "+" + fmt.money(amount, currency)
        else -> fmt.money(amount, currency)
    }
    val tint = when (type) {
        RecordType.Expense -> c.expense
        RecordType.Income -> c.income
        RecordType.Transfer -> c.balance
        null -> if (amount < 0) c.expense else MaterialTheme.colorScheme.onSurface
    }
    Text(text, modifier.spokenAmount(fmt.hidden), color = tint, fontSize = fontSize.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

/** Одна запись в списке: значок категории, название, счёт и заметка, сумма. */
@Composable
fun RecordRow(
    record: Record,
    book: Book,
    modifier: Modifier = Modifier,
    /** Внутри счёта направление перевода показывается с его стороны. */
    accountID: Id? = null,
    /** Внутри счёта: что осталось на нём после этой записи. */
    balanceAfter: Minor? = null,
    onClick: (() -> Unit)? = null,
) {
    val c = HamyonTheme.colors
    val fmt = LocalMoneyFormat.current
    val category = book.category(record.categoryID)
    val labels = record.labelIDs.mapNotNull { book.label(it) }
    val isTransfer = record.type == RecordType.Transfer
    val unknown = stringResource(R.string.no_category)
    val title = if (isTransfer) {
        "${book.account(record.accountID)?.name ?: "?"} → ${book.account(record.toAccountID)?.name ?: "?"}"
    } else category?.name ?: unknown
    val parts = buildList {
        if (!isTransfer) book.account(record.accountID)?.let { add(it.name) }
        if (record.payee.isNotEmpty()) add(record.payee)
        if (record.note.isNotEmpty() && record.note != record.payee) add(record.note)
    }
    val subtitle = if (parts.isEmpty()) recordTypeTitle(record.type) else parts.joinToString(" · ")
    val shownType = if (isTransfer && accountID != null) {
        if (record.accountID == accountID) RecordType.Expense else RecordType.Income
    } else record.type
    val incoming = isTransfer && accountID != null && record.toAccountID == accountID
    val shownAmount = if (incoming) record.toAmount ?: record.amount else record.amount
    val shownCurrency = if (incoming) book.currencyOf(record.toAccountID) else book.currencyOf(record.accountID)
    Row(
        modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        IconBadge(
            icon = if (isTransfer) "arrow.left.arrow.right" else category?.icon ?: "questionmark",
            tint = if (isTransfer) c.balance else category?.let { tagColor(it.color) } ?: Color.Gray,
            size = 40.dp,
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (labels.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    labels.forEach { label ->
                        val tint = tagColor(label.color)
                        Text(
                            label.name, color = tint, fontSize = HamyonType.Caption, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clip(CircleShape).background(tint.copy(alpha = 0.14f)).padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
            }
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            DirectedMoney(shownAmount, shownCurrency, shownType)
            val original = record.originalAmount
            val originalCurrency = record.originalCurrency
            if (record.date >= com.azizov.hamyon.logic.AppCalendar.current.let { it.plus(it.startOfDay(java.time.Instant.now()), 1, java.time.temporal.ChronoUnit.DAYS) }) {
                // В остаток не входит, пока не настанет её день.
                Text(stringResource(R.string.row_planned), fontSize = HamyonType.Label, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else if (balanceAfter != null) {
                Text(
                    stringResource(R.string.balance_after, fmt.money(balanceAfter, shownCurrency)),
                    fontSize = HamyonType.Label, color = if (balanceAfter < 0) c.expense else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else if (original != null && originalCurrency != null) {
                Text(fmt.money(original, originalCurrency), fontSize = HamyonType.Label, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Text(timeOfDay(record.date), fontSize = HamyonType.Label, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (record.photoNames.isNotEmpty()) Icon(Glyphs.Attach, contentDescription = stringResource(R.string.row_has_photo), modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Плитка счёта: значок, название, остаток. */
@Composable
fun AccountTile(account: Account, balance: Minor, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val c = HamyonTheme.colors
    val fmt = LocalMoneyFormat.current
    Card(modifier, onClick = onClick, radius = 18.dp, padding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 9.dp)) {
        Box {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AccountBadge(account, 26.dp)
                    Text(account.name, fontSize = HamyonType.Label, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    if (account.excludedFromStats) Icon(Glyphs.EyeSlash, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(
                    fmt.money(balance, account.currency), fontSize = HamyonType.Body, fontWeight = FontWeight.Bold, maxLines = 1,
                    color = if (balance < 0) c.expense else MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

/** Значок вида счёта: у счетов эмодзи берётся из вида, а не из имени SF Symbol. */
@Composable
fun AccountBadge(account: Account, size: androidx.compose.ui.unit.Dp = 36.dp) {
    val tint = tagColor(account.color)
    Box(
        Modifier.width(size).height(size).clip(CircleShape).background(tint.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
    ) { androidx.compose.material3.Icon(IconCatalog.accountKind(account.kind), contentDescription = null, tint = tint, modifier = Modifier.size(size * 0.54f)) }
}

/** Плановый платёж в списке: значок категории, название, когда и как он запишется, сумма. */
@Composable
fun PlannedRow(payment: PlannedPayment, date: java.time.Instant, book: Book, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    val context = LocalContext.current
    val c = HamyonTheme.colors
    val category = book.category(payment.categoryID)
    Row(
        modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        IconBadge(
            if (payment.type == RecordType.Transfer) "arrow.left.arrow.right" else category?.icon ?: "calendar.badge.clock",
            category?.let { tagColor(it.color) } ?: c.balance, 40.dp,
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(payment.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val overdue = date < com.azizov.hamyon.logic.AppCalendar.current.startOfDay(java.time.Instant.now())
            Text(
                dayTitle(context, date) + " · " + stringResource(if (payment.autoConfirm) R.string.planned_auto else R.string.planned_manual),
                fontSize = HamyonType.Label, color = if (overdue) c.expense else c.note,
            )
        }
        DirectedMoney(payment.amount, book.currencyOf(payment.accountID), payment.type)
    }
}

/** Бюджет: значки категорий, название и период, полоска, потрачено и остаток. */
@Composable
fun BudgetSummary(budget: Budget, status: BudgetStatus, currency: String, book: Book, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    val c = HamyonTheme.colors
    val fmt = LocalMoneyFormat.current
    val categories = book.budgetCategories(budget)
    Column(
        modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            // Без выбранных категорий в бюджет идут все расходы.
            if (categories.isEmpty()) IconBadge("square.grid.2x2.fill", tagColor(budget.color), 28.dp)
            else {
                Row(horizontalArrangement = Arrangement.spacedBy((-6).dp)) {
                    categories.take(4).forEach {
                        IconBadge(it.icon, tagColor(it.color), 28.dp, Modifier.border(2.dp, c.card, CircleShape), filled = true)
                    }
                }
                if (categories.size > 4) Text("+${categories.size - 4}", fontSize = HamyonType.Label, fontWeight = FontWeight.SemiBold, color = c.note)
            }
            Text(budget.name, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                stringResource(
                    when (budget.period) {
                        com.azizov.hamyon.logic.BudgetPeriod.Week -> R.string.budget_period_week
                        com.azizov.hamyon.logic.BudgetPeriod.Month -> R.string.budget_period_month
                        com.azizov.hamyon.logic.BudgetPeriod.Year -> R.string.budget_period_year
                        com.azizov.hamyon.logic.BudgetPeriod.Once -> R.string.budget_period_once
                    },
                ),
                fontSize = HamyonType.Label, fontWeight = FontWeight.SemiBold, color = c.note,
            )
        }
        ProgressBar(status.progress, c.accent, warnAt = budget.alertPercent / 100.0)
        androidx.compose.foundation.layout.FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                stringResource(R.string.spent_of, fmt.money(status.spent, currency), fmt.money(status.limit, currency)),
                Modifier.padding(end = 8.dp), fontSize = HamyonType.Label, color = c.note,
            )
            val free = status.planned > 0 && status.freeAfterPlanned >= 0
            Text(
                when {
                    free -> stringResource(R.string.budget_free_amount, fmt.money(status.freeAfterPlanned, currency))
                    status.remaining >= 0 -> stringResource(R.string.left_amount, fmt.money(status.remaining, currency))
                    else -> stringResource(R.string.over_amount, fmt.money(-status.remaining, currency))
                },
                fontSize = HamyonType.Label, fontWeight = FontWeight.SemiBold,
                color = if (!free && status.remaining < 0) c.expense else MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

/** Цель: кольцо накопленного со значком, сколько собрано и сколько откладывать. */
@Composable
fun GoalSummary(goal: Goal, currency: String, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    val c = HamyonTheme.colors
    val fmt = LocalMoneyFormat.current
    val tint = tagColor(goal.color)
    // Достигнута: деньги накопили и забрали.
    val done = goal.state == com.azizov.hamyon.logic.GoalState.Reached
    val progress = goalProgress(goal)
    Row(
        modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
            androidx.compose.foundation.Canvas(Modifier.size(48.dp)) {
                val line = androidx.compose.ui.graphics.drawscope.Stroke(6.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
                val inset = androidx.compose.ui.geometry.Offset.Zero
                drawArc(tint.copy(alpha = 0.18f), 0f, 360f, false, inset, size, style = line)
                drawArc(tint, -90f, 360f * if (done) 1f else progress.toFloat(), false, inset, size, style = line)
            }
            Icon(IconCatalog.vector(goal.icon), contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(goal.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                if (done) stringResource(R.string.goal_reached_line, fmt.money(goal.target, currency))
                else stringResource(R.string.saved_of, fmt.money(goal.saved, currency), fmt.money(goal.target, currency)),
                fontSize = HamyonType.Label, color = c.note,
            )
            val monthly = if (goal.state == com.azizov.hamyon.logic.GoalState.Active) com.azizov.hamyon.logic.monthlyNeeded(goal) else null
            if (monthly != null) Text(stringResource(R.string.goal_monthly, fmt.money(monthly, currency)), fontSize = HamyonType.Label, color = c.savingsButton)
        }
        if (done) Icon(Glyphs.CheckedCircle, contentDescription = stringResource(R.string.goal_reached_word), tint = c.income, modifier = Modifier.size(26.dp))
        else Text("${(progress * 100).roundToInt()}\u00A0%", fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier, trailing: (@Composable () -> Unit)? = null) {
    Row(modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = HamyonTheme.colors.note, modifier = Modifier.weight(1f))
        trailing?.invoke()
    }
}

/** Доля в процентах; маленькую, но не нулевую, не показываем как «0 %». */
fun percentText(share: Double): String {
    val percent = (share * 100).roundToInt()
    // Неразрывный пробел: знак не должен переезжать на другую строку.
    return if (percent == 0 && share > 0) "<1\u00A0%" else "$percent\u00A0%"
}

/** Значок строки настроек: белый на ярком скруглённом квадрате, как на iPhone. Цветные кружки остались у категорий и счетов. */
@Composable
fun SettingIcon(icon: String, tint: Color) = SettingIcon(IconCatalog.vector(icon), tint)

@Composable
fun SettingIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, tint: Color) {
    val plate = Brush.verticalGradient(listOf(lerp(tint, Color.White, 0.16f), tint))
    Box(Modifier.size(32.dp).clip(RoundedCornerShape(9.dp)).background(plate), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(19.dp))
    }
}
