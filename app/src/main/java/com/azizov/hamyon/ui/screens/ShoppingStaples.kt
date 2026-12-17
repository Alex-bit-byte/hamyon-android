package com.azizov.hamyon.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.azizov.hamyon.R
import com.azizov.hamyon.logic.ShoppingItem
import com.azizov.hamyon.logic.ShoppingList
import com.azizov.hamyon.logic.addingStaples
import com.azizov.hamyon.logic.changingStaple
import com.azizov.hamyon.logic.frequent
import com.azizov.hamyon.logic.keeping
import com.azizov.hamyon.logic.priceOf
import com.azizov.hamyon.ui.bookState
import com.azizov.hamyon.ui.components.Card
import com.azizov.hamyon.ui.components.PrimaryButton
import com.azizov.hamyon.ui.format.Glyphs
import com.azizov.hamyon.ui.format.LocalMoneyFormat
import com.azizov.hamyon.ui.theme.HamyonShape
import com.azizov.hamyon.ui.theme.HamyonTheme
import com.azizov.hamyon.ui.theme.HamyonType
import com.azizov.hamyon.ui.theme.listTint

/** Вход в постоянные покупки: строка над списком. */
@Composable
internal fun StaplesButton(count: Int, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth(), onClick = onClick, padding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.staples_title), Modifier.weight(1f), fontSize = HamyonType.Body, fontWeight = FontWeight.SemiBold, color = HamyonTheme.colors.accent)
            if (count > 0) Text("$count", fontSize = HamyonType.Label, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Icon(Glyphs.Right, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Набор «беру всегда»: сняли лишнее и добавили в список одним нажатием. Нажатие по названию правит. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StaplesSheet(list: ShoppingList, onDismiss: () -> Unit, change: ((ShoppingList) -> ShoppingList) -> Unit) {
    val book by bookState()
    val tint = listTint(list.icon)
    val inList = list.items.filterNot { it.done }.map { it.name.lowercase() }.toSet()
    // Отмечено всё из набора, чего ещё нет в списке; здесь запоминается только то, что человек переключил сам.
    var flipped by rememberSaveable { mutableStateOf(listOf<String>()) }
    var typed by rememberSaveable { mutableStateOf("") }
    var editing by remember { mutableStateOf<ShoppingItem?>(null) }
    fun flip(name: String) { flipped = if (name.lowercase() in flipped) flipped - name.lowercase() else flipped + name.lowercase() }
    fun picked(item: ShoppingItem) = (item.name.lowercase() !in inList) != (item.name.lowercase() in flipped)
    val frequent = list.frequent.map { ShoppingItem(name = it, price = list.prices[it.lowercase()]) }
    val chosen = list.staples.filter(::picked) + frequent.filter { it.name.lowercase() in flipped }
    fun keep(name: String) {
        if (name.isBlank()) return
        change { it.keeping(listOf(ShoppingItem(name = name.trim(), price = book.priceOf(name)))) }
        typed = ""
    }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = HamyonTheme.colors.top, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.imePadding().padding(horizontal = 16.dp).padding(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.staples_title), fontSize = HamyonType.Heading, fontWeight = FontWeight.SemiBold)
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (list.staples.isEmpty()) Text(stringResource(R.string.staples_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
                else Card(Modifier.fillMaxWidth(), padding = PaddingValues(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)) {
                    list.staples.forEach { item ->
                        StapleRow(item, picked(item), item.name.lowercase() in inList, tint, onPick = { flip(item.name) }, onEdit = { editing = item })
                    }
                }
                if (frequent.isNotEmpty()) {
                    Text(stringResource(R.string.staples_frequent), fontSize = HamyonType.Label, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Card(Modifier.fillMaxWidth(), padding = PaddingValues(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)) {
                        frequent.forEach { item ->
                            StapleRow(item, item.name.lowercase() in flipped, false, tint, onPick = { flip(item.name) }, onEdit = { flip(item.name) })
                        }
                    }
                }
                // Сколько товаров списка ещё не запомнено; нечего запоминать — кнопки нет.
                val fresh = list.items.count { item -> list.staples.none { it.name.equals(item.name, ignoreCase = true) } }
                if (fresh > 0) {
                    TextButton(onClick = { change { it.keeping(it.items) } }) { Text(stringResource(R.string.staples_take, fresh)) }
                }
            }
            OutlinedTextField(
                typed, { typed = it.take(60) }, Modifier.fillMaxWidth(), singleLine = true, shape = HamyonShape.S,
                placeholder = { Text(stringResource(R.string.staples_add_field)) },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { if (typed.isNotBlank()) keep(typed) else defaultKeyboardAction(ImeAction.Done) }),
            )
            if (chosen.isNotEmpty()) {
                PrimaryButton(stringResource(R.string.staples_add, chosen.size)) {
                    // Выбранное из «часто берёте» заодно остаётся в наборе.
                    change { it.keeping(chosen).addingStaples(chosen) }
                    onDismiss()
                }
            }
        }
    }

    editing?.let { item ->
        ItemSheet(
            item, onDismiss = { editing = null },
            onSave = { saved -> editing = null; change { it.changingStaple(saved) } },
            onDelete = { editing = null; change { l -> l.copy(staples = l.staples.filterNot { it.id == item.id }) } },
        )
    }
}

@Composable
private fun StapleRow(item: ShoppingItem, picked: Boolean, inList: Boolean, tint: androidx.compose.ui.graphics.Color, onPick: () -> Unit, onEdit: () -> Unit) {
    val book by bookState()
    val fmt = LocalMoneyFormat.current
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Row(verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f).clickable(onClick = onEdit).heightIn(min = 56.dp).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(item.name, fontSize = HamyonType.Body, fontWeight = FontWeight.SemiBold)
                val note = listOfNotNull(item.quantity.ifEmpty { null }, if (inList) stringResource(R.string.staples_in_list) else null).joinToString(" · ")
                if (note.isNotEmpty()) Text(note, fontSize = HamyonType.Label, color = muted)
            }
            item.price?.let { Text(fmt.money(it, book.baseCurrency), fontSize = HamyonType.Body, color = muted) }
        }
        CheckCircle(item.copy(done = picked), tint, { onPick() }, stringResource(R.string.staples_pick, item.name))
    }
}
