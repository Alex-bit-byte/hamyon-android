package com.azizov.hamyon.ui.screens

import com.azizov.hamyon.ui.format.CurrencyCatalog
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.runtime.key
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import kotlinx.coroutines.delay
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.runtime.LaunchedEffect
import android.view.WindowManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.azizov.hamyon.R
import com.azizov.hamyon.logic.Money
import com.azizov.hamyon.logic.ShoppingItem
import com.azizov.hamyon.logic.ShoppingList
import com.azizov.hamyon.logic.Store
import com.azizov.hamyon.logic.adding
import com.azizov.hamyon.logic.doneTotal
import com.azizov.hamyon.logic.shoppingList
import com.azizov.hamyon.logic.toggled
import com.azizov.hamyon.logic.updatingShopping
import com.azizov.hamyon.logic.recorded
import com.azizov.hamyon.logic.changing
import com.azizov.hamyon.logic.priceOf
import com.azizov.hamyon.ui.LocalContainer
import com.azizov.hamyon.ui.LocalNavigator
import com.azizov.hamyon.ui.bookState
import com.azizov.hamyon.ui.components.ActionButton
import com.azizov.hamyon.ui.components.Card
import com.azizov.hamyon.ui.components.ConfirmDialog
import com.azizov.hamyon.ui.components.IconBadge
import com.azizov.hamyon.ui.components.PrimaryButton
import com.azizov.hamyon.ui.components.SubScreen
import com.azizov.hamyon.ui.settingsState
import com.azizov.hamyon.ui.format.Glyphs
import com.azizov.hamyon.ui.format.LocalMoneyFormat
import com.azizov.hamyon.ui.theme.HamyonShape
import com.azizov.hamyon.ui.theme.HamyonTheme
import com.azizov.hamyon.ui.theme.HamyonType
import com.azizov.hamyon.ui.theme.listTint
import java.util.UUID

private const val OWN_ICON = "bag.fill"
private const val NAMES_LIMIT = 10

/** Сразу ставит курсор в поле и открывает клавиатуру, когда экран или лист уже выехал. */
@Composable
private fun rememberAutoFocus(enabled: Boolean): FocusRequester {
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(Unit) {
        if (enabled) {
            delay(350)
            focus.requestFocus()
            keyboard?.show()
        }
    }
    return focus
}

private fun Store.changeList(id: UUID, change: (ShoppingList) -> ShoppingList) = update { it.updatingShopping(id, change) }

@Composable
private fun listLine(list: ShoppingList): String {
    val left = list.items.count { !it.done }
    return when {
        list.items.isEmpty() -> stringResource(R.string.shopping_line_empty)
        left == 0 -> stringResource(R.string.shopping_line_done)
        else -> stringResource(R.string.shopping_line_left, left, list.items.size)
    }
}

/** Все списки покупок. */
@Composable
fun ShoppingScreen(onBack: () -> Unit) {
    val container = LocalContainer.current
    val nav = LocalNavigator.current
    val book by bookState()
    val fmt = LocalMoneyFormat.current
    val lists = book.shopping.orEmpty()
    var creating by rememberSaveable { mutableStateOf(false) }

    SubScreen(
        stringResource(R.string.shopping_title), onBack,
        bottomBar = {
            Box(Modifier.windowInsetsPadding(WindowInsets.navigationBars).padding(16.dp)) {
                PrimaryButton("＋ " + stringResource(R.string.shopping_new)) { creating = true }
            }
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = padding.calculateTopPadding() + 8.dp, bottom = padding.calculateBottomPadding() + 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (lists.isEmpty()) item {
                Text(stringResource(R.string.shopping_empty), Modifier.padding(8.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            items(lists, key = { it.id }) { list ->
                val tint = listTint(list.icon)
                Card(Modifier.fillMaxWidth(), onClick = { nav.openRoute("shopping/${list.id}") }) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            IconBadge(list.icon, tint, 40.dp)
                            Column(Modifier.weight(1f)) {
                                Text(list.name, fontSize = HamyonType.Body, fontWeight = FontWeight.SemiBold)
                                val total = list.items.sumOf { it.price ?: 0 }
                                val line = listLine(list)
                                Text(
                                    if (total > 0 && list.items.any { !it.done }) stringResource(R.string.shopping_line_about, line, fmt.money(total, book.baseCurrency)) else line,
                                    fontSize = HamyonType.Label, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Icon(Glyphs.Right, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        LinearProgressIndicator(
                            progress = { if (list.items.isEmpty()) 0f else list.items.count { it.done }.toFloat() / list.items.size },
                            modifier = Modifier.fillMaxWidth(), color = tint, trackColor = HamyonTheme.colors.stroke,
                            gapSize = 0.dp, drawStopIndicator = {},
                        )
                    }
                }
            }
        }
    }

    if (creating) {
        NewListSheet(onDismiss = { creating = false }) { name, icon ->
            creating = false
            val list = ShoppingList(name = name, icon = icon)
            container.store.update { it.copy(shopping = it.shopping.orEmpty() + list) }
            if (icon == OWN_ICON) {
                container.settings.update { s -> s.copy(shoppingNames = (listOf(name) + s.shoppingNames.filterNot { it.equals(name, ignoreCase = true) }).take(NAMES_LIMIT)) }
            }
            nav.openRoute("shopping/${list.id}")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NewListSheet(onDismiss: () -> Unit, onCreate: (name: String, icon: String) -> Unit) {
    var own by rememberSaveable { mutableStateOf("") }
    val focus = rememberAutoFocus(true)
    // Что вводили раньше, даже если тот список уже удалён; и свои списки, которые есть сейчас.
    val settings by settingsState()
    val book by bookState()
    val recent = (settings.shoppingNames + book.shopping.orEmpty().filter { it.icon == OWN_ICON }.map { it.name })
        .distinctBy { it.lowercase() }.take(NAMES_LIMIT)
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = HamyonTheme.colors.top) {
        Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.shopping_new), fontSize = HamyonType.Heading, fontWeight = FontWeight.SemiBold)
            if (recent.isNotEmpty()) {
                Text(stringResource(R.string.shopping_recent), fontSize = HamyonType.Label, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    recent.forEach { name -> Chip(name) { onCreate(name, OWN_ICON) } }
                }
            }
            OutlinedTextField(
                own, { own = it.take(40) }, Modifier.fillMaxWidth().focusRequester(focus), singleLine = true, shape = HamyonShape.S,
                label = { Text(stringResource(R.string.shopping_own_name)) },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { if (own.isNotBlank()) onCreate(own.trim(), OWN_ICON) }),
            )
            if (own.isNotBlank()) PrimaryButton(stringResource(R.string.shopping_create)) { onCreate(own.trim(), OWN_ICON) }
        }
    }
}

@Composable
private fun Chip(title: String, onClick: () -> Unit) {
    val c = HamyonTheme.colors
    val pill = androidx.compose.foundation.shape.RoundedCornerShape(percent = 50)
    Box(
        Modifier.clip(pill).background(c.card).border(BorderStroke(1.dp, c.stroke), pill)
            .clickable(role = Role.Button, onClick = onClick).heightIn(min = 40.dp).padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) { Text(title, fontSize = HamyonType.Label) }
}

/** Один список: что купить, что уже в корзине, добавление и запись расхода. */
@Composable
fun ShoppingListScreen(id: String, onBack: () -> Unit) {
    val container = LocalContainer.current
    val nav = LocalNavigator.current
    val book by bookState()
    val fmt = LocalMoneyFormat.current
    val listId = remember(id) { runCatching { UUID.fromString(id) }.getOrNull() }
    val list = book.shoppingList(listId) ?: return
    var typed by rememberSaveable { mutableStateOf("") }
    var menu by remember { mutableStateOf(false) }
    var renaming by rememberSaveable { mutableStateOf(false) }
    var deleting by rememberSaveable { mutableStateOf(false) }
    var editing by remember { mutableStateOf<ShoppingItem?>(null) }
    // Пустой список открывают, чтобы набирать: клавиатура сразу.
    val addFocus = rememberAutoFocus(list.items.isEmpty())
    val (done, open) = list.items.partition { it.done }
    fun change(action: (ShoppingList) -> ShoppingList) = container.store.changeList(list.id, action)
    // Цена из любого списка: хлеб стоит столько же, где бы его ни записали.
    fun add(name: String) = change { it.adding(name, price = book.priceOf(name)) }
    var staples by rememberSaveable { mutableStateOf(false) }
    fun setPrice(item: ShoppingItem, price: Long?) = change { l ->
        l.items.firstOrNull { it.id == item.id }?.let { l.changing(it.copy(price = price)) } ?: l
    }

    // Пока открыт список, окно под клавиатурой сжимается, а не уезжает вверх: шапка и товары остаются на месте.
    val window = (LocalContext.current as? android.app.Activity)?.window
    DisposableEffect(window) {
        val before = window?.attributes?.softInputMode
        @Suppress("DEPRECATION")
        window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        onDispose { before?.let { window.setSoftInputMode(it) } }
    }

    SubScreen(
        list.name, onBack,
        actions = {
            Box {
                ActionButton(onClick = { menu = true }) { Icon(Glyphs.Dots, contentDescription = stringResource(R.string.shopping_more)) }
                DropdownMenu(menu, { menu = false }) {
                    @Composable
                    fun entry(title: Int, action: () -> Unit) = DropdownMenuItem({ Text(stringResource(title)) }, { menu = false; action() })
                    entry(R.string.shopping_rename) { renaming = true }
                    if (done.isNotEmpty()) {
                        entry(R.string.shopping_uncheck) { change { l -> l.copy(items = l.items.map { it.copy(done = false) }) } }
                        entry(R.string.shopping_clear) { change { it.recorded() } }
                    }
                    entry(R.string.shopping_delete_list) { deleting = true }
                }
            }
        },
        bottomBar = {
            Column(
                Modifier.windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars)).padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    typed, { typed = it.take(60) }, Modifier.fillMaxWidth().focusRequester(addFocus), singleLine = true, shape = HamyonShape.S,
                    placeholder = { Text(stringResource(R.string.shopping_add_item)) },
                    trailingIcon = {
                        ActionButton(onClick = { add(typed); typed = "" }, enabled = typed.isNotBlank()) {
                            Icon(Glyphs.Plus, contentDescription = stringResource(R.string.shopping_add_item))
                        }
                    },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                    // «Готово» добавляет и оставляет клавиатуру: товары вводят подряд.
                    keyboardActions = KeyboardActions(onDone = { if (typed.isNotBlank()) { add(typed); typed = "" } else defaultKeyboardAction(ImeAction.Done) }),
                )
                if (done.isNotEmpty()) {
                    val total = list.doneTotal
                    val title = if (total > 0) stringResource(R.string.shopping_record_sum, fmt.money(total, book.baseCurrency))
                    else stringResource(R.string.shopping_record)
                    PrimaryButton(title) {
                        nav.openRoute("record?type=expense&amount=${Money.editable(total)}&shopping=${list.id}")
                    }
                }
            }
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = padding.calculateTopPadding() + 8.dp, bottom = padding.calculateBottomPadding() + 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "staples") { StaplesButton(list.staples.size) { staples = true } }
            if (open.isNotEmpty()) item(key = "open") {
                Items(open, listTint(list.icon), onToggle = { item -> change { it.toggled(item.id) } }, onEdit = { editing = it }, onPrice = ::setPrice)
            }
            if (done.isNotEmpty()) {
                item(key = "cart") {
                    Text(stringResource(R.string.shopping_in_cart, done.size), Modifier.padding(start = 4.dp, top = 6.dp), fontSize = HamyonType.Label, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                item(key = "done") {
                    Items(done, listTint(list.icon), onToggle = { item -> change { it.toggled(item.id) } }, onEdit = { editing = it }, onPrice = ::setPrice)
                }
            }
        }
    }

    if (staples) StaplesSheet(list, onDismiss = { staples = false }, change = ::change)
    editing?.let { item ->
        ItemSheet(
            item, onDismiss = { editing = null },
            onSave = { saved -> editing = null; change { it.changing(saved) } },
            onDelete = { editing = null; change { l -> l.copy(items = l.items.filterNot { it.id == item.id }) } },
        )
    }
    if (renaming) {
        RenameDialog(list.name, onDismiss = { renaming = false }) { name -> renaming = false; change { it.copy(name = name) } }
    }
    if (deleting) {
        ConfirmDialog(
            stringResource(R.string.shopping_delete_list_title, list.name), "", stringResource(R.string.delete),
            onConfirm = {
                onBack()
                container.store.update { it.copy(shopping = it.shopping?.filterNot { l -> l.id == list.id }) }
            },
            onDismiss = { deleting = false }, showMessage = false,
        )
    }
}

/** Карточка с товарами: нажатие по названию правит, кружок справа отмечает купленным. */
@Composable
private fun Items(items: List<ShoppingItem>, tint: Color, onToggle: (ShoppingItem) -> Unit, onEdit: (ShoppingItem) -> Unit, onPrice: (ShoppingItem, Long?) -> Unit) {
    val book by bookState()
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Card(Modifier.fillMaxWidth(), padding = PaddingValues(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)) {
        items.forEach { item ->
            key(item.id) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier.weight(1f).clickable { onEdit(item) }.heightIn(min = 56.dp).padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            item.name, fontSize = HamyonType.Body, fontWeight = FontWeight.SemiBold,
                            color = if (item.done) muted else MaterialTheme.colorScheme.onSurface,
                            textDecoration = if (item.done) TextDecoration.LineThrough else null,
                        )
                        if (item.quantity.isNotEmpty()) Text(item.quantity, fontSize = HamyonType.Label, color = muted)
                    }
                }
                PriceField(item, CurrencyCatalog.symbol(book.baseCurrency)) { onPrice(item, it) }
                CheckCircle(item, tint, onToggle)
            }
            }
        }
    }
}

/** Цена прямо в строке: нажали и набрали. Сохраняется по мере набора, поэтому ничего не теряется. */
@Composable
private fun PriceField(item: ShoppingItem, currency: String, onPrice: (Long?) -> Unit) {
    val c = HamyonTheme.colors
    val focus = LocalFocusManager.current
    val saved = item.price?.let { Money.editable(it) }.orEmpty()
    var focused by remember { mutableStateOf(false) }
    var text by remember { mutableStateOf(saved) }
    // Цену могли поменять в листе товара: берём её, пока человек сам не набирает.
    LaunchedEffect(saved) { if (!focused) text = saved }
    val label = stringResource(R.string.shopping_price_of, item.name)
    BasicTextField(
        text,
        { typed ->
            text = Money.sanitize(typed)
            onPrice(Money.parse(text)?.takeIf { it > 0 })
        },
        Modifier.width(92.dp).onFocusChanged { focused = it.isFocused }.semantics { contentDescription = label },
        singleLine = true,
        textStyle = TextStyle(fontSize = HamyonType.Body, color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.End),
        cursorBrush = SolidColor(c.accent),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
        decorationBox = { field ->
            Row(
                Modifier.clip(HamyonShape.S).background(c.stroke.copy(alpha = 0.45f)).heightIn(min = 40.dp).padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                    if (text.isEmpty()) Text(stringResource(R.string.shopping_price_hint), fontSize = HamyonType.Label, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    field()
                }
                if (text.isNotEmpty()) Text(currency, fontSize = HamyonType.Label, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
    )
}

@Composable
internal fun CheckCircle(item: ShoppingItem, tint: Color, onToggle: (ShoppingItem) -> Unit, label: String = stringResource(R.string.shopping_check, item.name)) {
    val c = HamyonTheme.colors
    Box(
        Modifier.size(52.dp).clip(CircleShape).toggleable(item.done, role = Role.Checkbox) { onToggle(item) }.semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(26.dp).clip(CircleShape)
                .then(if (item.done) Modifier.background(tint) else Modifier.border(2.dp, c.mute, CircleShape)),
            contentAlignment = Alignment.Center,
        ) { if (item.done) Icon(Glyphs.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp)) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ItemSheet(item: ShoppingItem, onDismiss: () -> Unit, onSave: (ShoppingItem) -> Unit, onDelete: () -> Unit) {
    var name by remember(item.id) { mutableStateOf(item.name) }
    var quantity by remember(item.id) { mutableStateOf(item.quantity) }
    var price by remember(item.id) { mutableStateOf(item.price?.let { Money.editable(it) }.orEmpty()) }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = HamyonTheme.colors.top) {
        Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(name, { name = it.take(60) }, Modifier.fillMaxWidth(), singleLine = true, shape = HamyonShape.S, label = { Text(stringResource(R.string.shopping_name)) })
            OutlinedTextField(quantity, { quantity = it.take(20) }, Modifier.fillMaxWidth(), singleLine = true, shape = HamyonShape.S, label = { Text(stringResource(R.string.shopping_quantity)) })
            OutlinedTextField(
                price, { price = Money.sanitize(it) }, Modifier.fillMaxWidth(), singleLine = true, shape = HamyonShape.S,
                label = { Text(stringResource(R.string.shopping_price)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            )
            PrimaryButton(stringResource(R.string.save)) {
                onSave(item.copy(name = name.trim().ifEmpty { item.name }, quantity = quantity.trim(), price = Money.parse(price)?.takeIf { it > 0 }))
            }
            TextButton(onClick = onDelete, Modifier.align(Alignment.CenterHorizontally)) {
                Text(stringResource(R.string.shopping_delete_item), color = HamyonTheme.colors.expense)
            }
        }
    }
}

@Composable
private fun RenameDialog(current: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var name by rememberSaveable { mutableStateOf(current) }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.shopping_rename)) },
        text = { OutlinedTextField(name, { name = it.take(40) }, singleLine = true, shape = HamyonShape.S) },
        confirmButton = { TextButton(onClick = { onSave(name.trim()) }, enabled = name.isNotBlank()) { Text(stringResource(R.string.save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
