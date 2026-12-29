package com.azizov.hamyon.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.azizov.hamyon.R
import com.azizov.hamyon.logic.AppCalendar
import com.azizov.hamyon.logic.Book
import com.azizov.hamyon.logic.Id
import com.azizov.hamyon.logic.Minor
import com.azizov.hamyon.logic.OverviewMonth
import com.azizov.hamyon.logic.hasOverviewData
import com.azizov.hamyon.logic.overview
import com.azizov.hamyon.ui.components.Card
import com.azizov.hamyon.ui.components.CircleButton
import com.azizov.hamyon.ui.format.Glyphs
import com.azizov.hamyon.ui.format.LocalMoneyFormat
import com.azizov.hamyon.ui.format.formatDate
import com.azizov.hamyon.ui.theme.HamyonTheme
import com.azizov.hamyon.ui.theme.HamyonType
import java.time.Instant

/** Какой год показывает обзор и сколько следующих добавила кнопка «Показать ещё». */
@Stable
class OverviewState {
    var year by mutableIntStateOf(AppCalendar.current.year(Instant.now()))
    var more by mutableIntStateOf(0)
}

@Composable
fun rememberOverviewState() = remember { OverviewState() }

private fun OverviewState.months(book: Book, ids: Set<Id>?): List<OverviewMonth> =
    (0..more).flatMap { book.overview(year + it, ids, extend = false) }

/** Карточки идут с января: при открытии и смене года виден нынешний месяц. */
@Composable
fun OverviewScroll(list: LazyListState, state: OverviewState, book: Book, ids: Set<Id>?, table: Boolean) {
    LaunchedEffect(state.year, table) {
        val now = Instant.now()
        // Таблица после поворота начинается сверху: место в списке карточек ей не подходит.
        if (table) { list.scrollToItem(0); return@LaunchedEffect }
        if (state.year != AppCalendar.current.year(now)) return@LaunchedEffect
        val month = state.months(book, ids).indexOfLast { it.start <= now }
        // Нулевой элемент списка — выбор года.
        if (month >= 0) list.scrollToItem(month + 1)
    }
}

/** Год одним взглядом: карточка на месяц на узком экране, таблица на широком. */
fun LazyListScope.overviewItems(state: OverviewState, book: Book, ids: Set<Id>?, table: Boolean) {
    val months = state.months(book, ids)
    // Кнопка есть, пока следующему году есть что показать.
    val hasMore = book.hasOverviewData(state.year + state.more + 1, ids)
    if (table) {
        // Год и названия колонок остаются сверху, пока месяцы уезжают под них.
        stickyHeader { TableHeader(state) }
        item { TableRows(months) }
    } else {
        item(key = "year") { YearBar(state) }
        months.forEach { month -> item(key = month.start.epochSecond) { MonthCard(month) } }
        item(key = "totals") { TotalsCard(months) }
    }
    if (hasMore || state.more > 0) item(key = "more") { MoreButtons(state, hasMore, Modifier.padding(top = if (table) 16.dp else 0.dp)) }
    item(key = "footnote") {
        Text(
            stringResource(R.string.overview_footnote), Modifier.padding(top = if (table) 16.dp else 0.dp),
            fontSize = HamyonType.Label, lineHeight = 18.sp, color = HamyonTheme.colors.note,
        )
    }
}

/** Тот же обзор одной колонкой: под замком он только виден размытым. */
@Composable
fun LockedOverview(state: OverviewState, book: Book, ids: Set<Id>?, table: Boolean) {
    val months = state.months(book, ids)
    Column {
        if (table) {
            TableHeader(state)
            TableRows(months)
        } else {
            YearBar(state)
            months.take(2).forEach { Column(Modifier.padding(top = 16.dp)) { MonthCard(it) } }
        }
    }
}

@Composable
private fun YearBar(state: OverviewState, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        CircleButton(Glyphs.Left, stringResource(R.string.stats_year_previous)) { state.year -= 1; state.more = 0 }
        Text(state.year.toString(), fontWeight = FontWeight.SemiBold, fontSize = HamyonType.Body)
        CircleButton(Glyphs.Right, stringResource(R.string.stats_year_next)) { state.year += 1; state.more = 0 }
    }
}

/** «Скрыть» убирает последний добавленный год, «Показать ещё» добавляет следующий. */
@Composable
private fun MoreButtons(state: OverviewState, hasMore: Boolean, modifier: Modifier) {
    val accent = HamyonTheme.colors.accent
    @Composable
    fun RowScope.button(title: Int, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
        FilledTonalButton(
            onClick, Modifier.weight(1f), shape = CircleShape,
            colors = ButtonDefaults.filledTonalButtonColors(containerColor = accent.copy(alpha = 0.2f), contentColor = accent),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 14.dp),
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(title), fontSize = HamyonType.Body, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        if (state.more > 0) button(R.string.hide_word, Glyphs.Up) { state.more -= 1 }
        if (hasMore) button(R.string.show_more, Glyphs.Down) { state.more += 1 }
    }
}

/** «Декабрь 26 г.». */
@Composable
private fun monthName(date: Instant): String {
    val at = AppCalendar.current.at(date)
    val month = at.format(formatDate("LLLL")).replaceFirstChar { it.uppercase(com.azizov.hamyon.system.AppLocale.locale) }
    return month + " " + stringResource(R.string.stats_short_year, String.format("%02d", at.year % 100))
}

@Composable
private fun MonthCard(month: OverviewMonth) {
    val c = HamyonTheme.colors
    val free = month.free ?: 0
    val shortage = if (free < 0) Modifier.border(BorderStroke(1.5.dp, c.expense.copy(alpha = 0.5f)), RoundedCornerShape(20.dp)) else Modifier
    Card(Modifier.fillMaxWidth().then(shortage), radius = 20.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(monthName(month.start), fontWeight = FontWeight.SemiBold, fontSize = 20.sp)
            HorizontalDivider()
            NumberLine(stringResource(R.string.incomes), month.income, c.income)
            NumberLine(stringResource(R.string.overview_debts), month.debts, c.loan)
            NumberLine(stringResource(R.string.overview_loans), month.loans, c.loan)
            NumberLine(stringResource(R.string.overview_budget), month.budget, c.expense)
            NumberLine(stringResource(R.string.overview_free), free, if (free < 0) c.expense else c.balance)
        }
    }
}

@Composable
private fun TotalsCard(months: List<OverviewMonth>) {
    val c = HamyonTheme.colors
    Card(Modifier.fillMaxWidth(), radius = 20.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.overview_total), fontWeight = FontWeight.SemiBold, fontSize = 20.sp)
            HorizontalDivider()
            NumberLine(stringResource(R.string.incomes), months.sumOf { it.income }, c.income)
            NumberLine(stringResource(R.string.overview_debts), months.sumOf { it.debts }, c.loan)
            NumberLine(stringResource(R.string.overview_loans), months.sumOf { it.loans }, c.loan)
            NumberLine(stringResource(R.string.overview_budget), months.sumOf { it.budget }, c.expense)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.overview_free), Modifier.weight(1f), fontWeight = FontWeight.Bold, fontSize = HamyonType.Body)
                BalancePill(months.sumOf { it.free ?: 0 })
            }
        }
    }
}

/** Итог в цветной капсуле; скрытая сумма не выдаёт цветом свой знак. */
@Composable
private fun BalancePill(amount: Minor) {
    val c = HamyonTheme.colors
    val fmt = LocalMoneyFormat.current
    val tint = if (fmt.hidden) c.note else if (amount < 0) c.expense else c.income
    Text(
        fmt.plain(amount), Modifier.clip(CircleShape).background(tint.copy(alpha = 0.15f)).padding(horizontal = 10.dp, vertical = 4.dp),
        color = tint, fontWeight = FontWeight.Bold, fontSize = HamyonType.Body,
    )
}

private val monthWidth = 120.dp

@Composable
private fun TableHeader(state: OverviewState) {
    val c = HamyonTheme.colors
    Column(
        Modifier.fillMaxWidth().padding(top = 4.dp)
            .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
            // Непрозрачная: под ней прокручиваются строки.
            .background(c.top).background(c.card),
    ) {
        YearBar(state, Modifier.padding(12.dp))
        Row(Modifier.fillMaxWidth().background(c.accent.copy(alpha = 0.12f)).padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            val titles = listOf(R.string.overview_month, R.string.incomes, R.string.overview_debts, R.string.overview_loans, R.string.overview_budget, R.string.overview_free)
            titles.forEachIndexed { i, title ->
                Text(
                    stringResource(title), if (i == 0) Modifier.width(monthWidth) else Modifier.weight(1f),
                    fontSize = HamyonType.Label, fontWeight = FontWeight.Bold, color = c.note, maxLines = 2,
                    textAlign = if (i == 0) TextAlign.Start else TextAlign.End,
                )
            }
        }
    }
}

@Composable
private fun TableRows(months: List<OverviewMonth>) {
    val c = HamyonTheme.colors

    @Composable
    fun line(title: String, values: List<Pair<Minor, Color>>, background: Color, bold: FontWeight) {
        Row(Modifier.fillMaxWidth().background(background).padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            BasicText(
                title, Modifier.width(monthWidth),
                style = LocalTextStyle.current.merge(color = MaterialTheme.colorScheme.onSurface, fontWeight = bold),
                maxLines = 1, autoSize = TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = HamyonType.Body),
            )
            values.forEach { (amount, tint) -> NumberText(amount, tint, Modifier.weight(1f).padding(start = 4.dp)) }
        }
    }

    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp)).background(c.card)) {
        months.forEach { m ->
            val free = m.free ?: 0
            line(
                monthName(m.start),
                listOf(m.income to c.income, m.debts to c.loan, m.loans to c.loan, m.budget to c.expense, free to if (free < 0) c.expense else c.balance),
                if (free < 0) c.expense.copy(alpha = 0.07f) else Color.Transparent, FontWeight.Medium,
            )
        }
        HorizontalDivider()
        line(
            stringResource(R.string.overview_total),
            listOf(
                months.sumOf { it.income } to c.income, months.sumOf { it.debts } to c.loan, months.sumOf { it.loans } to c.loan,
                months.sumOf { it.budget } to c.expense, months.sumOf { it.free ?: 0 } to Color.Unspecified,
            ),
            c.accent.copy(alpha = 0.14f), FontWeight.SemiBold,
        )
    }
}
