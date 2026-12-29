package com.azizov.hamyon.ui.screens

import com.azizov.hamyon.logic.GuidePlace
import com.azizov.hamyon.logic.GuideStep
import com.azizov.hamyon.ui.guide.GuideScreen
import com.azizov.hamyon.ui.guide.guideMark
import com.azizov.hamyon.ui.guide.guideStep
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.lazy.rememberLazyListState
import com.azizov.hamyon.ui.components.ActionButton
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.Icons
import androidx.compose.material3.LocalContentColor
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import com.azizov.hamyon.ui.format.Glyphs
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import com.azizov.hamyon.ui.components.rememberReorderState
import com.azizov.hamyon.ui.components.reorderable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.azizov.hamyon.R
import com.azizov.hamyon.logic.Book
import com.azizov.hamyon.logic.GoalState
import com.azizov.hamyon.logic.DebtState
import com.azizov.hamyon.logic.allLoans
import com.azizov.hamyon.logic.budgetCategories
import com.azizov.hamyon.logic.nextDate
import com.azizov.hamyon.logic.status
import com.azizov.hamyon.logic.summary
import com.azizov.hamyon.logic.toBase
import com.azizov.hamyon.logic.currencyOf
import com.azizov.hamyon.ui.LocalContainer
import com.azizov.hamyon.ui.LocalNavigator
import com.azizov.hamyon.ui.bookState
import com.azizov.hamyon.ui.components.BudgetSummary
import com.azizov.hamyon.ui.components.Card
import com.azizov.hamyon.ui.components.IconBadge
import com.azizov.hamyon.ui.components.TabScreen
import com.azizov.hamyon.ui.format.LocalMoneyFormat
import com.azizov.hamyon.ui.format.dayTitle
import com.azizov.hamyon.ui.settingsState
import com.azizov.hamyon.ui.theme.HamyonTheme
import com.azizov.hamyon.ui.theme.listTint
import java.util.UUID
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import com.azizov.hamyon.ui.theme.HamyonType
import com.azizov.hamyon.logic.startOfDay

enum class PlanSection(val key: String) { Budgets("budgets"), Planned("planned"), Goals("goals"), Debts("debts"), Loans("loans"), Shopping("shopping") }

fun NavGraphBuilder.PlanRoutes(nav: NavHostController) {
    val back = { nav.popBackStack(); Unit }
    composable("plans/budgets") { BudgetsScreen(back) }
    composable("smartBudget") { SmartBudgetScreen(back) }
    composable("plans/planned") { PlannedPaymentsScreen(back) }
    composable("plans/goals") { GoalsScreen(back) }
    composable("plans/debts") { DebtsScreen(back) }
    composable("plans/loans") { LoansScreen(back) }
    composable("plans/shopping") { ShoppingScreen(back) }
    composable("shopping/{id}", listOf(navArgument("id") { type = NavType.StringType })) { ShoppingListScreen(it.arguments?.getString("id").orEmpty(), back) }
    composable("budget/{id}", listOf(navArgument("id") { type = NavType.StringType })) { BudgetDetailScreen(it.arguments?.getString("id").orEmpty(), back) }
    composable("budgetForm?id={id}", listOf(navArgument("id") { type = NavType.StringType; defaultValue = "" })) { BudgetForm(it.arguments?.getString("id").orEmpty(), back) }
    composable("plannedForm?id={id}", listOf(navArgument("id") { type = NavType.StringType; defaultValue = "" })) { PlannedForm(it.arguments?.getString("id").orEmpty(), back) }
    composable("payment/{id}", listOf(navArgument("id") { type = NavType.StringType })) { PaymentConfirmScreen(it.arguments?.getString("id").orEmpty(), back) }
    composable("goalForm?id={id}", listOf(navArgument("id") { type = NavType.StringType; defaultValue = "" })) { GoalForm(it.arguments?.getString("id").orEmpty(), back) }
    composable("goalMoney/{id}?withdraw={w}", listOf(navArgument("id") { type = NavType.StringType }, navArgument("w") { type = NavType.BoolType; defaultValue = false })) {
        GoalMoneyScreen(it.arguments?.getString("id").orEmpty(), it.arguments?.getBoolean("w") ?: false, back)
    }
    composable("debt/{id}", listOf(navArgument("id") { type = NavType.StringType })) { DebtDetailScreen(it.arguments?.getString("id").orEmpty(), back) }
    composable("debtForm?id={id}", listOf(navArgument("id") { type = NavType.StringType; defaultValue = "" })) { DebtForm(it.arguments?.getString("id").orEmpty(), back) }
    composable("repayment/{id}", listOf(navArgument("id") { type = NavType.StringType })) { RepaymentScreen(it.arguments?.getString("id").orEmpty(), back) }
    composable("loan/{id}", listOf(navArgument("id") { type = NavType.StringType })) { LoanDetailScreen(it.arguments?.getString("id").orEmpty(), back) }
    composable("loanForm?id={id}", listOf(navArgument("id") { type = NavType.StringType; defaultValue = "" })) { LoanForm(it.arguments?.getString("id").orEmpty(), back) }
    composable("loanExtra/{id}", listOf(navArgument("id") { type = NavType.StringType })) { LoanExtraScreen(it.arguments?.getString("id").orEmpty(), back) }
}

internal fun uuid(text: String): UUID? = text.takeIf { it.isNotEmpty() }?.let { runCatching { UUID.fromString(it) }.getOrNull() }

/** Планы: плитки бюджетов, платежей, целей, долгов и кредитов, каждая с главной цифрой. */
@Composable
fun PlanningScreen() {
    val container = LocalContainer.current
    val book by bookState()
    // Состояние бюджетов считается один раз на изменение книги, а не при каждой перерисовке.
    val statuses = remember(book) { book.budgets.map { it to book.status(it) } }
    val settings by settingsState()
    val nav = LocalNavigator.current
    val fmt = LocalMoneyFormat.current
    val context = LocalContext.current
    val c = HamyonTheme.colors
    val saved = settings.planningOrder.mapNotNull { key -> PlanSection.entries.firstOrNull { it.key == key } }
    val sections = (saved + PlanSection.entries).distinct()
    val today = java.time.Instant.now().startOfDay

    @Composable
    fun info(section: PlanSection): Triple<String, String, Pair<String, Color>> = when (section) {
        PlanSection.Budgets -> {
            val over = statuses.count { it.second.remaining < 0 }
            Triple(
                stringResource(R.string.plans_budgets),
                if (book.budgets.isEmpty()) stringResource(R.string.budgets_line_empty)
                else if (over > 0) stringResource(R.string.budgets_line_over, over, book.budgets.size) else stringResource(R.string.budgets_line_ok, book.budgets.size),
                "gauge" to c.accent,
            )
        }
        PlanSection.Planned -> {
            val next = book.planned.mapNotNull { book.nextDate(it) }.minOrNull()
            Triple(
                stringResource(R.string.plans_payments),
                if (next == null) stringResource(R.string.planned_line_empty)
                else stringResource(if (next < today) R.string.planned_line_overdue else R.string.planned_line_next, dayTitle(context, next).lowercase()),
                "calendar" to c.balance,
            )
        }
        PlanSection.Goals -> {
            val active = book.goals.filter { it.state == GoalState.Active }
            Triple(
                stringResource(R.string.plans_goals),
                if (active.isEmpty()) stringResource(R.string.goals_line_empty) else stringResource(R.string.goals_line_saved, fmt.money(active.sumOf { it.saved }, book.baseCurrency)),
                "flag.fill" to c.savingsButton,
            )
        }
        PlanSection.Debts -> {
            val active = book.debts.filter { it.state == DebtState.Active }
            Triple(
                stringResource(R.string.plans_debts),
                if (active.isEmpty()) stringResource(R.string.debts_line_empty) else stringResource(R.string.debts_line_open, active.size),
                "person.2.fill" to c.loan,
            )
        }
        PlanSection.Loans -> {
            val active = book.allLoans.filter { book.summary(it).remaining > 0 }
            Triple(
                stringResource(R.string.plans_loans),
                if (active.isEmpty()) stringResource(R.string.loans_line_empty)
                else stringResource(R.string.loans_line_left, fmt.money(active.sumOf { book.toBase(book.summary(it).remaining, book.currencyOf(it.accountID)) }, book.baseCurrency)),
                "percent" to c.expense,
            )
        }
        PlanSection.Shopping -> {
            val items = book.shopping.orEmpty().flatMap { it.items }
            val left = items.count { !it.done }
            Triple(
                stringResource(R.string.shopping_tile),
                when {
                    items.isEmpty() -> stringResource(R.string.shopping_line_empty)
                    left == 0 -> stringResource(R.string.shopping_line_done)
                    else -> stringResource(R.string.shopping_line_left, left, items.size)
                },
                "cart.fill" to listTint("cart.fill"),
            )
        }
    }

    GuideScreen(GuidePlace.Plans)
    // Плитки могли уехать прокруткой.
    val step = guideStep()
    val list = rememberLazyListState()
    LaunchedEffect(step) { if (step == GuideStep.Sections || step == GuideStep.OpenBudgets) list.animateScrollToItem(0) }

    TabScreen(
        stringResource(R.string.tab_plans),
        actions = {
            ActionButton(onClick = { container.settings.update { it.copy(planningAsList = !it.planningAsList) } }) {
                Icon(
                    if (settings.planningAsList) Glyphs.Grid else Glyphs.List,
                    contentDescription = stringResource(if (settings.planningAsList) R.string.plans_show_tiles else R.string.plans_show_list),
                )
            }
            ActionButton(onClick = { nav.openRoute("settings") }) { Icon(Glyphs.Gear, contentDescription = stringResource(R.string.settings)) }
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxWidth(),
            state = list,
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = padding.calculateTopPadding() + 4.dp, bottom = padding.calculateBottomPadding() + 96.dp + com.azizov.hamyon.ui.components.LocalBarInset.current),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                val reorder = rememberReorderState(sections) { order -> container.settings.update { it.copy(planningOrder = order.map { s -> s.key }) } }
                @OptIn(ExperimentalLayoutApi::class)
                BoxWithConstraints(Modifier.fillMaxWidth().guideMark(GuideStep.Sections)) {
                // As on the iPhone: as many columns as fit with tiles at least 160 wide.
                val perRow = if (settings.planningAsList) 1 else maxOf(1, ((maxWidth.value + 12f) / (160f + 12f)).toInt())
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                  reorder.items.chunked(perRow).forEach { rowItems ->
                    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    rowItems.forEach { section ->
                        androidx.compose.runtime.key(section) {
                            val (title, subtitle, iconTint) = info(section)
                            val hint = stringResource(R.string.plans_drag_hint)
                            Card(
                                Modifier.weight(1f).fillMaxHeight()
                                    .then(if (section == PlanSection.Budgets) Modifier.guideMark(GuideStep.OpenBudgets) else Modifier)
                                    .reorderable(reorder, section).semantics { stateDescription = hint },
                                onClick = { nav.openRoute("plans/${section.key}") },
                            ) {
                                if (settings.planningAsList) {
                                    Row(Modifier.padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                        IconBadge(iconTint.first, iconTint.second, 40.dp)
                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(title, fontWeight = FontWeight.SemiBold)
                                            Text(subtitle, fontSize = HamyonType.Label, color = c.note, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        Icon(Glyphs.Right, contentDescription = null, tint = c.mute)
                                    }
                                } else {
                                    // Все плитки одной высоты, какой бы длинной ни была подпись.
                                    Column(Modifier.heightIn(min = 124.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        IconBadge(iconTint.first, iconTint.second, 40.dp)
                                        Text(title, fontSize = HamyonType.Heading, fontWeight = FontWeight.SemiBold)
                                        Text(subtitle, fontSize = HamyonType.Label, color = c.note, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                    repeat(perRow - rowItems.size) { Spacer(Modifier.weight(1f)) }
                    }
                  }
                }
                }
            }
            if (book.budgets.isNotEmpty()) {
                item {
                    Card(Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.plans_budgets_now), fontWeight = FontWeight.SemiBold, fontSize = HamyonType.Body)
                        Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            statuses.forEach { (budget, status) ->
                                BudgetSummary(budget, status, book.baseCurrency, book) { nav.openRoute("budget/${budget.id}") }
                            }
                        }
                    }
                }
                item { BudgetTotals(book, statuses.map { it.second }) }
            }
        }
    }
}

@Composable
private fun BudgetTotals(book: Book, statuses: List<com.azizov.hamyon.logic.BudgetStatus>) {
    val c = HamyonTheme.colors
    val fmt = LocalMoneyFormat.current
    val limit = statuses.sumOf { it.limit }
    val spent = statuses.sumOf { it.spent }
    val left = limit - spent
    Card(Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.plans_budgets_total), fontWeight = FontWeight.SemiBold, fontSize = HamyonType.Body)
        Column(Modifier.padding(top = 10.dp).semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            TotalRow(stringResource(R.string.plans_allocated), fmt.money(limit, book.baseCurrency), MaterialTheme.colorScheme.onSurface)
            TotalRow(stringResource(R.string.plans_spent), fmt.money(spent, book.baseCurrency), c.expense)
            HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f))
            TotalRow(stringResource(R.string.plans_left), fmt.money(left, book.baseCurrency), if (left < 0) c.expense else c.income, FontWeight.Bold)
        }
    }
}

@Composable
private fun TotalRow(title: String, value: String, tint: Color, weight: FontWeight = FontWeight.SemiBold) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, Modifier.weight(1f), color = HamyonTheme.colors.note)
        Text(value, fontWeight = weight, color = tint, maxLines = 1)
    }
}
