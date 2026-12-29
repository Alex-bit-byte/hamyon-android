package com.azizov.hamyon.ui.screens

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.azizov.hamyon.R
import com.azizov.hamyon.logic.CategoryKind
import com.azizov.hamyon.logic.Money
import com.azizov.hamyon.logic.RecordTemplate
import com.azizov.hamyon.logic.RecordType
import com.azizov.hamyon.logic.account
import com.azizov.hamyon.logic.category
import com.azizov.hamyon.logic.sortedAccounts
import com.azizov.hamyon.ui.LocalContainer
import com.azizov.hamyon.ui.bookState
import com.azizov.hamyon.ui.components.Card
import com.azizov.hamyon.ui.components.TextFieldRow
import com.azizov.hamyon.ui.format.LocalMoneyFormat
import com.azizov.hamyon.ui.theme.HamyonTheme
import java.util.UUID

/** Своя плитка «Частых трат» по шагам: сколько, на что, откуда и под каким названием. */
@Composable
fun FrequentWizard(onClose: () -> Unit) {
    val container = LocalContainer.current
    val book by bookState()
    val c = HamyonTheme.colors
    val money = LocalMoneyFormat.current
    var amountText by rememberSaveable { mutableStateOf("") }
    var categoryText by rememberSaveable { mutableStateOf("") }
    var accountText by rememberSaveable { mutableStateOf(book.sortedAccounts().firstOrNull()?.id?.toString().orEmpty()) }
    var typedName by rememberSaveable { mutableStateOf<String?>(null) }

    val category = book.category(categoryText.takeIf { it.isNotEmpty() }?.let(UUID::fromString))
    val account = book.account(accountText.takeIf { it.isNotEmpty() }?.let(UUID::fromString))
    val amount = Money.parse(amountText)?.takeIf { it > 0 }
    val name = typedName ?: category?.name.orEmpty()

    fun save() {
        container.store.save(RecordTemplate(name = name.trim(), type = RecordType.Expense, amount = amount ?: 0, accountID = account?.id, categoryID = category?.id))
        onClose()
    }

    WizardScreen(
        firstTitle = stringResource(R.string.home_frequent_title),
        title = stringResource(R.string.home_frequent_title),
        count = 3,
        dirty = amountText.isNotEmpty() || categoryText.isNotEmpty() || typedName != null,
        onClose = onClose,
        problem = { step ->
            when {
                step == 1 && category == null -> R.string.home_err_category
                step == 2 && account == null -> R.string.home_err_account
                step == 2 && name.isBlank() -> R.string.home_err_name
                else -> null
            }
        },
        problemTitle = stringResource(R.string.home_frequent_check),
        onSave = ::save,
        saveTitle = stringResource(R.string.home_frequent_add),
    ) { step ->
        val icons = listOfNotNull(category?.let { it.icon to it.color })
        val summary = amount?.let { money.money(it, account?.currency ?: book.baseCurrency) } ?: stringResource(R.string.home_frequent_amount_varies)
        when (step) {
            0 -> {
                Question(stringResource(R.string.home_frequent_question), hint = stringResource(R.string.home_frequent_hint))
                BigAmount(amountText, account?.currency ?: book.baseCurrency, { amountText = it }, color = c.expense)
            }
            1 -> {
                SummaryBar(summary, icons, note = category?.name.orEmpty())
                StepScroll {
                    Question(stringResource(R.string.home_frequent_category))
                    CategoryTiles(
                        book, CategoryKind.Expense, listOfNotNull(category?.id),
                        onPick = { categoryText = it.toString() }, onCreated = { categoryText = it.toString() },
                    )
                }
            }
            else -> {
                SummaryBar(summary, icons, note = category?.name.orEmpty())
                StepScroll {
                    Question(stringResource(R.string.home_frequent_from))
                    AccountTiles(book, account?.id) { accountText = it.toString() }
                    Text(
                        stringResource(R.string.home_frequent_tile_name), Modifier.padding(start = 4.dp, top = 4.dp),
                        fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = c.note,
                    )
                    Card(Modifier, padding = androidx.compose.foundation.layout.PaddingValues(14.dp)) {
                        TextFieldRow(name, { typedName = it }, stringResource(R.string.home_frequent_name), placeholder = stringResource(R.string.home_frequent_name))
                    }
                }
            }
        }
    }
}
