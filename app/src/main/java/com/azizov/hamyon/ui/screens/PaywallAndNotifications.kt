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

@Composable
fun featureTitle(feature: PlusFeature): String = stringResource(
    when (feature) {
        PlusFeature.Accounts -> R.string.feature_accounts
        PlusFeature.Budgets -> R.string.feature_budgets
        PlusFeature.Payments -> R.string.feature_payments
        PlusFeature.Goals -> R.string.feature_goals
        PlusFeature.Debts -> R.string.feature_debts
        PlusFeature.Loans -> R.string.feature_loans
        PlusFeature.Subcategories -> R.string.feature_subcategories
        PlusFeature.Theme -> R.string.feature_theme
        PlusFeature.Charts -> R.string.feature_charts
        PlusFeature.Overview -> R.string.feature_overview
        PlusFeature.AmountSearch -> R.string.feature_amount_search
        PlusFeature.Photos -> R.string.feature_photos
        PlusFeature.Csv -> R.string.feature_csv
        PlusFeature.SmartBudget -> R.string.feature_smart_budget
    },
)

@Composable
fun featureMessage(feature: PlusFeature): String {
    feature.freeLimit?.let { return stringResource(R.string.feature_limit_message, it) }
    return stringResource(
        when (feature) {
            PlusFeature.Subcategories -> R.string.feature_subcategories_message
            PlusFeature.Theme -> R.string.feature_theme_message
            PlusFeature.Charts -> R.string.feature_charts_message
            PlusFeature.Overview -> R.string.feature_overview_message
            PlusFeature.AmountSearch -> R.string.feature_amount_search_message
            PlusFeature.Photos -> R.string.feature_photos_message
            PlusFeature.SmartBudget -> R.string.feature_smart_budget_message
            else -> R.string.feature_csv_message
        },
    )
}

/** Что открывает подписка, и причина, по которой экран показан. Оформление идёт через Google Play. */
@Composable
fun PaywallScreen(featureName: String, onBack: () -> Unit) {
    val container = LocalContainer.current
    val settings by settingsState()
    val context = LocalContext.current
    val feature = runCatching { PlusFeature.valueOf(featureName) }.getOrNull()
    val offers by container.billing.offers.collectAsStateWithLifecycle()
    val message by container.billing.message.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { container.billing.connect() }
    val c = HamyonTheme.colors
    val benefits = listOf(
        Glyphs.Wallet to R.string.plus_benefit_accounts, Glyphs.Grid to R.string.plus_benefit_subcategories,
        Glyphs.Palette to R.string.plus_benefit_theme,
        Glyphs.Stats to R.string.plus_benefit_charts, Glyphs.Plans to R.string.plus_benefit_plans, Glyphs.Search to R.string.plus_benefit_search,
        Glyphs.Wand to R.string.plus_benefit_smart_budget,
        Glyphs.Photo to R.string.plus_benefit_photos, Glyphs.Table to R.string.plus_benefit_csv,
    )
    SubScreen(stringResource(R.string.settings_subscription), onBack) { padding ->
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = padding.calculateTopPadding() + 8.dp, bottom = padding.calculateBottomPadding() + 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Text(stringResource(R.string.plus_title), fontSize = 30.sp, fontWeight = FontWeight.Bold)
                if (feature != null) {
                    Text(featureTitle(feature), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 6.dp))
                    Text(featureMessage(feature), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            item {
                Card(Modifier.fillMaxWidth()) {
                    benefits.forEach { (icon, text) ->
                        Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(icon, contentDescription = null, tint = HamyonTheme.colors.accent)
                            Text(stringResource(text))
                        }
                    }
                }
            }
            item { Text(stringResource(R.string.plus_free_note), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            if (settings.plusPurchased) {
                item { Text(stringResource(R.string.plus_active), fontWeight = FontWeight.SemiBold, color = c.income) }
                item {
                    TextButton(onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/account/subscriptions"))) }) {
                        Text(stringResource(R.string.plus_manage))
                    }
                }
            } else if (offers.isEmpty()) {
                item { Text(stringResource(R.string.plus_unavailable), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            } else {
                items(offers) { offer ->
                    Button(
                        onClick = { (context as? Activity)?.let { container.billing.launch(it, offer) } },
                        Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = c.accentStrong, contentColor = androidx.compose.ui.graphics.Color.White),
                    ) { Text(stringResource(R.string.plus_subscribe, planLabel(offer.title) + " · " + offer.price), fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }
                }
            }
            message?.let { item { Text(it, color = c.expense, fontSize = 13.sp) } }
            if (BuildConfig.DEBUG && !settings.debugPlus) {
                item {
                    Button(onClick = { container.settings.update { it.copy(debugPlus = true) }; onBack() }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.plus_debug_enable)) }
                }
            }
            item { TextButton(onClick = onBack, Modifier.fillMaxWidth()) { Text(stringResource(R.string.plus_not_now)) } }
        }
    }
}

@Composable
private fun planLabel(id: String): String = when {
    id.contains("year", true) || id.contains("god", true) -> stringResource(R.string.plus_plan_year)
    else -> stringResource(R.string.plus_plan_month)
}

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
                                fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            if (list.isEmpty() && suggestions.isEmpty()) item { Card(Modifier.fillMaxWidth()) { EmptyHint(stringResource(R.string.notifications_empty_title), stringResource(R.string.notifications_empty_message), "bell") } }
            groups.forEach { (day, notices) ->
                item {
                    Text(
                        DateTimeFormatter.ofPattern("d MMMM, EEEE", Locale("ru")).format(calendar.at(day)).replaceFirstChar { it.uppercase() },
                        fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                items(notices.sortedBy { it.date }) { notice ->
                    val (title, body) = noticeText(context, notice, fmt)
                    val remove = SwipeAction(stringResource(R.string.delete), Glyphs.Trash, HamyonTheme.colors.expense) { container.inbox.dismiss(notice.id); list = container.inbox.list }
                    Card(Modifier.fillMaxWidth(), padding = PaddingValues(0.dp)) {
                        SwipeActionRow(trailing = listOf(remove), fullSwipe = true) {
                            Row(
                                Modifier.fillMaxWidth().clickable { openTarget(nav, notice.target) }.padding(16.dp),
                                verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(title, fontWeight = FontWeight.SemiBold)
                                    Text(body, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(timeOfDay(notice.date), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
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
