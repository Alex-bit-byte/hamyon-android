package com.azizov.hamyon.ui.guide

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.azizov.hamyon.R
import com.azizov.hamyon.ui.format.CurrencyCatalog
import com.azizov.hamyon.logic.Money
import com.azizov.hamyon.logic.balance
import com.azizov.hamyon.ui.bookState
import com.azizov.hamyon.ui.components.FittedSheet
import com.azizov.hamyon.ui.components.PrimaryButton
import com.azizov.hamyon.ui.screens.BigKeypad
import com.azizov.hamyon.ui.screens.Question
import com.azizov.hamyon.ui.store
import com.azizov.hamyon.ui.theme.HamyonType

/** Сколько на самом деле на первом счёте — спрашивает гид. */
@Composable
internal fun GuideBalance(onSaved: () -> Unit, onDismiss: () -> Unit) {
    val book by bookState()
    val store = store()
    var text by rememberSaveable { mutableStateOf("") }
    val account = book.accounts.firstOrNull()
    val amount = Money.parse(text)
    val muted = MaterialTheme.colorScheme.onSurfaceVariant

    FittedSheet(stringResource(R.string.guide_balance_header), onDismiss) { close ->
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Question(stringResource(R.string.guide_title_balance), stringResource(R.string.guide_balance_hint))
            Row(
                Modifier.align(Alignment.CenterHorizontally).semantics(mergeDescendants = true) {},
                verticalAlignment = Alignment.Bottom,
            ) {
                Text(
                    text.ifEmpty { "0" }, fontSize = if (text.length > 9) HamyonType.Number else HamyonType.Display, fontWeight = FontWeight.Bold,
                    maxLines = 1, color = if (text.isEmpty()) muted else MaterialTheme.colorScheme.onSurface,
                )
                Text(" " + CurrencyCatalog.symbol(account?.currency ?: book.baseCurrency), fontSize = HamyonType.Title, color = muted, modifier = Modifier.padding(bottom = 8.dp))
            }
            BigKeypad(text) { text = it }
            PrimaryButton(stringResource(R.string.save), enabled = amount != null) {
                if (amount == null || account == null) return@PrimaryButton
                store.save(account.copy(initialBalance = account.initialBalance + amount - store.current.balance(account.id)))
                onSaved()
                close {}
            }
        }
    }
}
