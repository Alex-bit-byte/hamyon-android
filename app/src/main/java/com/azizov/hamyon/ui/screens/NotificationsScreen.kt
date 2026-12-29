package com.azizov.hamyon.ui.screens

import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.Icons
import androidx.compose.material3.LocalContentColor
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import com.azizov.hamyon.ui.format.Glyphs
import androidx.compose.material3.Icon
import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.clickable
import com.azizov.hamyon.ui.components.SwipeAction
import com.azizov.hamyon.ui.components.SwipeActionRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.azizov.hamyon.BuildConfig
import com.azizov.hamyon.R
import com.azizov.hamyon.logic.Notice
import com.azizov.hamyon.logic.NoticeKind
import com.azizov.hamyon.logic.NoticeTarget
import com.azizov.hamyon.logic.PlusFeature
import com.azizov.hamyon.logic.AppCalendar
import com.azizov.hamyon.system.noticeText
import com.azizov.hamyon.ui.LocalContainer
import com.azizov.hamyon.ui.LocalNavigator
import com.azizov.hamyon.ui.bookState
import com.azizov.hamyon.ui.components.Card
import com.azizov.hamyon.ui.components.EmptyHint
import com.azizov.hamyon.ui.components.FormSection
import com.azizov.hamyon.ui.components.SubScreen
import com.azizov.hamyon.ui.format.LocalMoneyFormat
import com.azizov.hamyon.ui.format.timeOfDay
import com.azizov.hamyon.ui.settingsState
import com.azizov.hamyon.ui.theme.HamyonTheme
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.util.Locale
import com.azizov.hamyon.ui.theme.HamyonType
import com.azizov.hamyon.ui.format.IconCatalog
import java.time.temporal.ChronoUnit


/** Напоминания, что уже пришли и не смахнуты. */
@Composable
fun NotificationsScreen(onBack: () -> Unit) {
    val container = LocalContainer.current
    val nav = LocalNavigator.current
    val book by bookState()
    val settings by settingsState()
    val context = LocalContext.current
    val fmt = LocalMoneyFormat.current
    var list by remember { mutableStateOf(container.inbox.list) }
    var suggestions by remember { mutableStateOf(container.suggestions.list) }
    LaunchedEffect(book) {
        container.inbox.sync(book, Instant.now(), settings.remindPayments, settings.remindDebts, settings.remindLoans)
        list = container.inbox.list
    }
    val calendar = AppCalendar.current
    val groups = list.groupBy { calendar.startOfDay(it.date) }.entries.sortedByDescending { it.key }
    SubScreen(
        stringResource(R.string.notifications), onBack,
        actions = { if (list.isNotEmpty() || suggestions.isNotEmpty()) TextButton(onClick = { container.inbox.dismissAll(); list = container.inbox.list; container.dismissAllSuggestions(); suggestions = emptyList() }) { Text(stringResource(R.string.notifications_clear)) } },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = padding.calculateTopPadding() + 8.dp, bottom = padding.calculateBottomPadding() + 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Card(Modifier.fillMaxWidth(), onClick = { nav.openRoute("settings/reminders") }, padding = PaddingValues(14.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        Icon(Glyphs.Gear, contentDescription = null, tint = HamyonTheme.colors.accent, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.notifications_configure), color = HamyonTheme.colors.accent, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            // Предложения записей по банковским сообщениям: нажатие открывает форму, смахивание отменяет предложение.
            items(suggestions, key = { it.id }) { suggestion ->
                val cancel = SwipeAction(stringResource(R.string.bank_action_cancel), Glyphs.Trash, HamyonTheme.colors.expense) {
                    container.dismissSuggestion(suggestion.id); suggestions = container.suggestions.list
                }
                Card(Modifier.fillMaxWidth(), padding = PaddingValues(0.dp)) {
                    SwipeActionRow(trailing = listOf(cancel), fullSwipe = true) {
                        Column(Modifier.fillMaxWidth().clickable { nav.openRoute("record?suggestion=${suggestion.id}") }.padding(16.dp)) {
                            Text(
                                stringResource(
                                    when (suggestion.kind) {
                                        com.azizov.hamyon.logic.PaymentKind.Expense -> R.string.bank_notice_expense
                                        com.azizov.hamyon.logic.PaymentKind.Income -> R.string.bank_notice_income
                                        com.azizov.hamyon.logic.PaymentKind.Transfer -> R.string.bank_notice_transfer
                                    },
                                    fmt.money(suggestion.amount, suggestion.currency ?: container.store.current.baseCurrency, masked = false),
                                ),
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                listOfNotNull(
                                    com.azizov.hamyon.ui.format.suggestionWhen(context, suggestion),
                                    suggestion.payee.takeIf { it.isNotEmpty() },
                                ).joinToString(" · "),
                                fontSize = HamyonType.Label, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            if (list.isEmpty() && suggestions.isEmpty()) item { Card(Modifier.fillMaxWidth()) { EmptyHint(stringResource(R.string.notifications_empty_title), stringResource(R.string.notifications_empty_message), "bell") } }
            val today = calendar.startOfDay(Instant.now())
            groups.forEach { (day, notices) ->
                item(key = "day$day") {
                    val date = DateTimeFormatter.ofPattern("d MMMM, EEEE", com.azizov.hamyon.system.AppLocale.locale).format(calendar.at(day))
                    Text(
                        when (day) {
                            today -> stringResource(R.string.notifications_today, date)
                            calendar.plus(today, 1, ChronoUnit.DAYS) -> stringResource(R.string.notifications_tomorrow, date)
                            else -> date.replaceFirstChar { it.uppercase() }
                        },
                        Modifier.padding(start = 4.dp, top = 6.dp), fontWeight = FontWeight.SemiBold, color = HamyonTheme.colors.note,
                    )
                }
                items(notices.sortedBy { it.date }, key = { it.id }) { notice ->
                    val (title, text) = noticeText(context, notice, fmt)
                    val remove = SwipeAction(stringResource(R.string.delete), Glyphs.Trash, HamyonTheme.colors.expense) { container.inbox.dismiss(notice.id); list = container.inbox.list }
                    Card(Modifier.fillMaxWidth(), padding = PaddingValues(0.dp)) {
                        SwipeActionRow(trailing = listOf(remove), fullSwipe = true) {
                            Row(
                                Modifier.fillMaxWidth().clickable { openTarget(nav, notice.target) }.padding(16.dp),
                                verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(IconCatalog.vector(noticeIcon(notice.target)), contentDescription = null, tint = HamyonTheme.colors.accent, modifier = Modifier.size(22.dp))
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    // Процент не должен уезжать на следующую строку отдельно от числа.
                                    Text(title.replace(" %", "\u00A0%"), fontWeight = FontWeight.SemiBold)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(text, Modifier.weight(1f).alignByBaseline(), fontSize = 15.sp, color = HamyonTheme.colors.note)
                                        Text(timeOfDay(notice.date), Modifier.alignByBaseline(), fontSize = HamyonType.Caption, color = HamyonTheme.colors.note)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun noticeIcon(target: NoticeTarget): String = when (target) {
    is NoticeTarget.Payment -> "calendar.badge.clock"
    is NoticeTarget.Loan -> "percent"
    is NoticeTarget.Debt -> "person.2.fill"
    is NoticeTarget.Budget -> "gauge.with.dots.needle.33percent"
    is NoticeTarget.Suggestion -> "creditcard.fill"
}

/** Куда ведёт уведомление: к своему разделу «Планов». */
fun openTarget(nav: com.azizov.hamyon.ui.Navigator, target: NoticeTarget) {
    nav.openRoute(
        when (target) {
            is NoticeTarget.Payment -> "plans/planned"
            is NoticeTarget.Loan -> "plans/loans"
            is NoticeTarget.Debt -> "plans/debts"
            is NoticeTarget.Budget -> "plans/budgets"
            is NoticeTarget.Suggestion -> "record?suggestion=${target.id.toString().uppercase()}"
        },
    )
}
