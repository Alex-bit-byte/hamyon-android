package com.azizov.hamyon.ui.screens

import com.azizov.hamyon.ui.components.SegmentedChoice
import com.azizov.hamyon.ui.components.AppSwitch
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.azizov.hamyon.R
import com.azizov.hamyon.logic.BudgetAdvice
import com.azizov.hamyon.logic.BudgetMode
import com.azizov.hamyon.logic.BudgetPlan
import com.azizov.hamyon.logic.BudgetSuggestion
import com.azizov.hamyon.logic.Id
import com.azizov.hamyon.logic.Minor
import com.azizov.hamyon.logic.Money
import com.azizov.hamyon.logic.OverlappingBudget
import com.azizov.hamyon.logic.budgetAdvice
import com.azizov.hamyon.logic.budgetsOverlapping
import com.azizov.hamyon.logic.category
import com.azizov.hamyon.ui.LocalContainer
import com.azizov.hamyon.ui.bookState
import com.azizov.hamyon.ui.components.AmountCell
import com.azizov.hamyon.ui.components.AmountLine
import com.azizov.hamyon.ui.components.AppDialogSheet
import com.azizov.hamyon.ui.components.DialogChoice
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import com.azizov.hamyon.ui.components.EmptyHint
import com.azizov.hamyon.ui.components.FooterText
import com.azizov.hamyon.ui.components.FormScreen
import com.azizov.hamyon.ui.components.FormSection
import com.azizov.hamyon.ui.components.IconBadge
import com.azizov.hamyon.ui.format.Glyphs
import com.azizov.hamyon.ui.format.LocalMoneyFormat
import com.azizov.hamyon.ui.theme.HamyonTheme
import com.azizov.hamyon.ui.theme.tagColor
import com.azizov.hamyon.ui.theme.HamyonType

/**
 * Окно предложенных бюджетов (reference/ios-views/SmartBudgetView.swift): посмотреть, выбрать, поправить —
 * потом это обычные месячные бюджеты.
 */
@Composable
fun SmartBudgetScreen(onBack: () -> Unit) {
    val container = LocalContainer.current
    val book by bookState()
    val c = HamyonTheme.colors
    val fmt = LocalMoneyFormat.current
    val advice = remember(book) { book.budgetAdvice() }
    var mode by remember { mutableStateOf(BudgetMode.Usual) }
    /** Строки, которые пользователь выключил. */
    var switched by remember { mutableStateOf(setOf<Id>()) }
    /** Старые бюджеты, у которых переключатель «заменить» изменён по сравнению с обычным. */
    var kept by remember { mutableStateOf(setOf<Id>()) }
    /** Лимиты, набранные вручную; остальные строки следуют режиму. */
    var typed by remember { mutableStateOf(mapOf<Id, String>()) }
    /** Строки, у которых отметка «обязательная» изменена по сравнению с обычной. */
    var flipped by remember { mutableStateOf(setOf<Id>()) }
    var confirming by remember { mutableStateOf(false) }

    fun essential(item: BudgetSuggestion) = item.essentialByDefault != (item.id in flipped)
    fun suggested(item: BudgetSuggestion) = Money.editable(item.amount(mode, essential(item)))
    fun limit(item: BudgetSuggestion): Minor = typed[item.id]?.let { Money.parse(it) ?: 0L } ?: item.amount(mode, essential(item))
    fun chosen(): List<BudgetSuggestion> = advice.items.filter { it.id !in switched && limit(it) > 0 }
    fun replaced(old: OverlappingBudget) = old.whollyReplaced != (old.id in kept)
    fun removals() = book.budgetsOverlapping(chosen()).filter { replaced(it) }.map { it.budget }
    fun apply() {
        container.store.applyBudgets(
            chosen().map { BudgetPlan(it.existingID, it.name, it.categoryIDs, limit(it)) },
            removing = removals().map { it.id }.toSet(),
        )
        onBack()
    }

    FormScreen(
        stringResource(R.string.smart_screen_title), onBack,
        onSave = if (advice.items.isEmpty()) null else ({
            if (removals().isEmpty()) apply() else confirming = true
        }),
        saveLabel = stringResource(R.string.smart_create),
        canSave = chosen().isNotEmpty(),
        dirty = false,
    ) {
        if (advice.items.isEmpty()) {
            FormSection { EmptyHint(stringResource(R.string.smart_empty_title), stringResource(R.string.smart_empty_message), "calendar.badge.clock") }
            return@FormScreen
        }
        val modes = listOf(BudgetMode.Usual to R.string.smart_mode_usual, BudgetMode.Thrifty to R.string.smart_mode_thrifty, BudgetMode.Strict to R.string.smart_mode_strict)
        SegmentedChoice(
            modes.map { it.first to stringResource(it.second) }, mode, { mode = it; typed = emptyMap() },
            label = stringResource(R.string.smart_mode_label),
        )
        val hint = stringResource(when (mode) { BudgetMode.Usual -> R.string.smart_hint_usual; BudgetMode.Thrifty -> R.string.smart_hint_thrifty; BudgetMode.Strict -> R.string.smart_hint_strict })
        val basis = stringResource(when (advice.months) { 3 -> R.string.smart_basis_three; 2 -> R.string.smart_basis_two; else -> R.string.smart_basis_one })
        FooterText("$hint $basis")

        FormSection {
            advice.items.forEach { item ->
                val on = item.id !in switched
                val category = book.category(item.id)
                val tint = category?.let { tagColor(it.color) } ?: MaterialTheme.colorScheme.onSurfaceVariant
                val selectedLabel = stringResource(if (on) R.string.smart_selected else R.string.smart_unselected, item.name)
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp).alpha(if (on) 1f else 0.5f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        if (on) Glyphs.CheckedCircle else Glyphs.Circle, contentDescription = null, tint = if (on) c.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(24.dp).clickable { switched = if (on) switched + item.id else switched - item.id }.semantics { contentDescription = selectedLabel },
                    )
                    IconBadge(category?.icon ?: "square.grid.2x2.fill", tint, 28.dp)
                    Column(Modifier.weight(1f)) {
                        Text(item.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        val parts = mutableListOf(stringResource(R.string.smart_typical, fmt.money(maxOf(item.typical, item.planned), book.baseCurrency)))
                        item.existingAmount?.let { parts += stringResource(R.string.smart_now, fmt.money(it, book.baseCurrency)) }
                        if (item.planned > 0) parts += if (item.canBeCut) stringResource(R.string.smart_planned, fmt.money(item.planned, book.baseCurrency)) else stringResource(R.string.smart_all_planned)
                        item.coveredBy?.let { parts += stringResource(R.string.smart_wider, it) }
                        Text(parts.joinToString(" · "), fontSize = HamyonType.Label, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (mode != BudgetMode.Usual) {
                        // Замок у каждой строки. Где уменьшать нечего (всё плановое), он всегда закрыт, серый и не нажимается.
                        val locked = !item.canBeCut || essential(item)
                        IconButton(
                            // Касание замка просит посчитать лимит заново.
                            onClick = { flipped = if (item.id in flipped) flipped - item.id else flipped + item.id; typed = typed - item.id },
                            Modifier.size(32.dp), enabled = item.canBeCut,
                        ) {
                            Icon(
                                if (locked) Glyphs.Lock else Glyphs.LockOpen,
                                contentDescription = stringResource(
                                    if (!item.canBeCut) R.string.smart_all_planned else if (locked) R.string.smart_essential else R.string.smart_reducible,
                                ),
                                tint = if (locked && item.canBeCut) c.accent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (item.canBeCut) 1f else 0.5f),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    val limitLabel = stringResource(R.string.smart_limit_label, item.name)
                    AmountCell(
                        typed[item.id] ?: suggested(item),
                        { value -> if (value != (typed[item.id] ?: suggested(item))) typed = typed + (item.id to value) },
                        c.accent, Modifier.width(112.dp).semantics { contentDescription = limitLabel },
                    )
                }
            }
        }
        FooterText(stringResource(if (mode == BudgetMode.Usual) R.string.smart_rows_footer_usual else R.string.smart_rows_footer_cut))

        val overlapping = book.budgetsOverlapping(chosen())
        if (overlapping.isNotEmpty()) {
            FormSection(title = stringResource(R.string.smart_replace_title)) {
                overlapping.forEach { old ->
                    val amount = fmt.money(old.budget.amount, book.baseCurrency)
                    val detail = if (old.whollyReplaced) amount else stringResource(R.string.smart_replace_partial, amount)
                    Row(
                        Modifier.fillMaxWidth().toggleable(replaced(old), role = Role.Switch) { kept = if (old.id in kept) kept - old.id else kept + old.id }.padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(old.budget.name)
                            Text(detail, fontSize = HamyonType.Caption, color = c.note)
                        }
                        AppSwitch(replaced(old), null)
                    }
                }
            }
            FooterText(stringResource(R.string.smart_replace_footer))
        }

        val sum = chosen().sumOf { limit(it) }
        FormSection {
            Column(Modifier.padding(vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AmountLine(stringResource(R.string.smart_total), sum, book.baseCurrency)
                if (advice.income > 0) {
                    AmountLine(stringResource(R.string.smart_income), advice.income, book.baseCurrency, MaterialTheme.colorScheme.onSurfaceVariant)
                    AmountLine(stringResource(R.string.smart_left), advice.income - sum, book.baseCurrency, if (advice.income >= sum) c.income else c.expense)
                    if (sum > advice.income) Text(stringResource(R.string.smart_over_income), fontSize = HamyonType.Label, color = c.expense, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    if (confirming) {
        AppDialogSheet(
            stringResource(R.string.smart_confirm_title),
            stringResource(R.string.smart_confirm_message, removals().joinToString(", ") { it.name }),
            listOf(DialogChoice(stringResource(R.string.smart_confirm), Icons.Rounded.Autorenew) { apply() }),
            onDismiss = { confirming = false },
        )
    }
}
