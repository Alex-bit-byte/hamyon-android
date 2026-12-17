package com.azizov.hamyon.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.azizov.hamyon.R
import com.azizov.hamyon.logic.Account
import com.azizov.hamyon.logic.Book
import com.azizov.hamyon.logic.Category
import com.azizov.hamyon.logic.CategoryKind
import com.azizov.hamyon.logic.Id
import com.azizov.hamyon.logic.balance
import com.azizov.hamyon.logic.category
import com.azizov.hamyon.logic.children
import com.azizov.hamyon.logic.sortedAccounts
import com.azizov.hamyon.logic.topCategories
import com.azizov.hamyon.ui.LocalContainer
import com.azizov.hamyon.ui.LocalNavigator
import com.azizov.hamyon.ui.components.AccountBadge
import com.azizov.hamyon.ui.components.AmountPadState
import com.azizov.hamyon.ui.components.ColorChoice
import com.azizov.hamyon.ui.components.IconBadge
import com.azizov.hamyon.ui.components.IconChoice
import com.azizov.hamyon.ui.components.KeyboardHost
import com.azizov.hamyon.ui.components.LocalAmountPad
import com.azizov.hamyon.ui.components.MessageDialog
import com.azizov.hamyon.ui.components.SubScreen
import com.azizov.hamyon.ui.components.TextFieldRow
import com.azizov.hamyon.ui.components.dismissInputOnTap
import com.azizov.hamyon.ui.components.guardBack
import com.azizov.hamyon.ui.components.pressKey
import com.azizov.hamyon.ui.format.CurrencyCatalog
import com.azizov.hamyon.ui.format.Glyphs
import com.azizov.hamyon.ui.format.IconCatalog
import com.azizov.hamyon.ui.format.LocalMoneyFormat
import com.azizov.hamyon.ui.theme.HamyonTheme
import com.azizov.hamyon.ui.theme.tagColor
import com.azizov.hamyon.ui.theme.HamyonType
import com.azizov.hamyon.ui.theme.HamyonShape

/**
 * Каркас пошагового экрана: шапка, полоса шагов, страница шага и большая кнопка внизу.
 * `problem` называет, что мешает уйти с текущего шага; на последнем шаге кнопка вызывает `onSave`.
 */
@Composable
fun WizardScreen(
    /** Заголовок на первом шаге и на остальных. */
    firstTitle: String,
    title: String,
    count: Int,
    dirty: Boolean,
    onClose: () -> Unit,
    problem: (Int) -> Int?,
    problemTitle: String,
    onSave: () -> Unit,
    content: @Composable ColumnScope.(Int) -> Unit,
) {
    var index by remember { mutableIntStateOf(0) }
    var message by remember { mutableStateOf<Int?>(null) }
    val pad = remember { AmountPadState() }
    val leave = guardBack(dirty, onClose)
    val close by rememberUpdatedState(leave)
    val back: () -> Unit = {
        pad.active = null
        if (index > 0) index-- else close()
    }
    fun next() {
        pad.active = null
        val found = problem(index)
        if (found != null) message = found else if (index < count - 1) index++ else onSave()
    }
    // Стоит после guardBack и поэтому первым получает «назад»: сначала возврат на шаг.
    BackHandler { back() }

    CompositionLocalProvider(LocalAmountPad provides pad) {
        KeyboardHost(pad) {
            SubScreen(
                if (index == 0) firstTitle else title,
                onBack = back,
                sheet = index == 0,
                bottomBar = {
                    if (pad.active == null) BigButton(stringResource(if (index == count - 1) R.string.save else R.string.keypad_next), ::next)
                },
            ) { padding ->
                Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
                    Progress(index, count)
                    AnimatedContent(
                        targetState = index,
                        transitionSpec = {
                            val forward = targetState > initialState
                            slideInHorizontally { if (forward) it else -it } togetherWith slideOutHorizontally { if (forward) -it else it }
                        },
                        modifier = Modifier.weight(1f),
                        label = "step",
                    ) { page ->
                        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) { content(page) }
                    }
                }
            }
        }
    }
    message?.let { MessageDialog(stringResource(it), { message = null }, title = problemTitle) }
}

/** Прокручиваемая часть шага: всё, что ниже плашки выбранного. */
@Composable
fun ColumnScope.StepScroll(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.weight(1f).fillMaxWidth().dismissInputOnTap().verticalScroll(rememberScrollState()).padding(bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content,
    )
}

@Composable
internal fun Progress(index: Int, count: Int) {
    val c = HamyonTheme.colors
    Row(Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(count) { i ->
            Box(Modifier.weight(1f).height(4.dp).clip(CircleShape).background(if (i <= index) c.accent else c.stroke))
        }
    }
}

@Composable
internal fun BigButton(title: String, onClick: () -> Unit) {
    val c = HamyonTheme.colors
    Box(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .clip(HamyonShape.M)
            .background(Brush.linearGradient(listOf(c.accentStrong, androidx.compose.ui.graphics.lerp(c.accentStrong, c.accent, 0.55f))))
            .clickable(onClick = onClick)
            .heightIn(min = 54.dp),
        contentAlignment = Alignment.Center,
    ) { Text(title, color = Color.White, fontSize = HamyonType.Heading, fontWeight = FontWeight.Bold) }
}

@Composable
internal fun Question(text: String, hint: String? = null) {
    Column(Modifier.padding(horizontal = 4.dp)) {
        Text(text, fontSize = HamyonType.Title, fontWeight = FontWeight.Bold)
        if (hint != null) Text(hint, fontSize = HamyonType.Label, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Что уже выбрано: сумма или название, значки выбранного и подпись. */
@Composable
fun SummaryBar(text: String, icons: List<Pair<String, Int>> = emptyList(), note: String = "") {
    val c = HamyonTheme.colors
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        Modifier.fillMaxWidth().clip(HamyonShape.M).background(c.card).heightIn(min = 48.dp).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(text, Modifier.weight(1f), fontSize = HamyonType.Heading, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (icons.isNotEmpty()) Row(horizontalArrangement = Arrangement.spacedBy((-6).dp)) {
            icons.take(4).forEach { (icon, color) -> IconBadge(icon, tagColor(color), 28.dp) }
        }
        if (note.isNotEmpty()) Text(note, fontSize = HamyonType.Label, color = muted, maxLines = 1)
    }
}

/** Крупная сумма посередине шага и клавиатура под ней, как на первом шаге новой записи. */
@Composable
fun ColumnScope.BigAmount(
    text: String,
    currency: String,
    onChange: (String) -> Unit,
    color: Color = MaterialTheme.colorScheme.onSurface,
    below: @Composable ColumnScope.() -> Unit = {},
) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        val shown = text.ifEmpty { "0" }
        Row(verticalAlignment = Alignment.Bottom) {
            Text(shown, fontSize = if (shown.length > 9) 38.sp else 56.sp, fontWeight = FontWeight.Bold, maxLines = 1, color = if (text.isEmpty()) muted else color)
            Text(" " + CurrencyCatalog.symbol(currency), fontSize = HamyonType.Title, color = muted, modifier = Modifier.padding(bottom = 8.dp))
        }
        below()
    }
    BigKeypad(text, onChange)
}

@Composable
internal fun BigKeypad(text: String, onChange: (String) -> Unit) {
    val c = HamyonTheme.colors
    val haptic = LocalHapticFeedback.current
    val current by rememberUpdatedState(text)
    Column {
        listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf(",", "0", "⌫")).forEach { row ->
            Row(Modifier.padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { key ->
                    Box(
                        Modifier.weight(1f).heightIn(min = 56.dp).clip(HamyonShape.M).background(c.card)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onChange(pressKey(current, key, 2))
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (key == "⌫") Icon(Icons.AutoMirrored.Rounded.Backspace, contentDescription = stringResource(R.string.keypad_erase))
                        else Text(key, fontSize = HamyonType.Screen, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

/** Варианты в один ряд с переносом: срок, ставка, частота. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Chips(titles: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    val c = HamyonTheme.colors
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        titles.forEachIndexed { index, title ->
            val on = index == selected
            Box(
                Modifier.clip(HamyonShape.S)
                    .background(if (on) c.accent.copy(alpha = 0.16f) else Color.Transparent)
                    .border(1.dp, if (on) c.accent else c.stroke, HamyonShape.S)
                    .selectable(on) { onSelect(index) }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) { Text(title, fontSize = HamyonType.Label, fontWeight = FontWeight.SemiBold, color = if (on) c.accent else MaterialTheme.colorScheme.onSurface) }
        }
    }
}

/** Крупная плитка со значком: категория, заготовка цели или кредита. */
@Composable
fun Tile(icon: String, tint: Color, name: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = HamyonTheme.colors
    val shape = HamyonShape.M
    Column(
        modifier.clip(shape)
            .background(if (selected) c.accent.copy(alpha = 0.16f) else c.card)
            .border(2.dp, if (selected) c.accent else Color.Transparent, shape)
            .selectable(selected, onClick = onClick)
            .heightIn(min = 96.dp)
            .padding(horizontal = 4.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        IconBadge(icon, tint, 44.dp)
        Text(name, fontSize = HamyonType.Label, lineHeight = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, textAlign = TextAlign.Center, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 5.dp))
    }
}

/** Плитка с плюсом в конце сетки: создать категорию, не уходя в настройки. */
@Composable
private fun NewCategoryTile(modifier: Modifier, onClick: () -> Unit) {
    val c = HamyonTheme.colors
    val shape = HamyonShape.M
    Box(modifier.clip(shape).border(1.dp, c.stroke, shape).clickable(onClick = onClick).heightIn(min = 96.dp), contentAlignment = Alignment.Center) {
        PlusCircle(stringResource(R.string.category_new))
    }
}

@Composable
private fun PlusCircle(label: String) {
    val c = HamyonTheme.colors
    Box(Modifier.size(46.dp).clip(CircleShape).background(c.accent.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
        Icon(Glyphs.Plus, contentDescription = label, tint = c.accent, modifier = Modifier.size(22.dp))
    }
}

/** Подкатегории выбранной категории: значки с названиями, ни одна не отмечена заранее. */
@Composable
private fun Subcategories(children: List<Category>, selected: List<Id>, locked: (Category) -> Boolean, onPick: (Category) -> Unit, onAdd: () -> Unit) {
    val c = HamyonTheme.colors
    Column(
        Modifier.fillMaxWidth().clip(HamyonShape.M).background(c.card).padding(horizontal = 6.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Последняя ячейка (null) — плюс: новая подкатегория.
        (children + null).chunked(4).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                row.forEach { item ->
                    if (item == null) {
                        Box(Modifier.weight(1f).clip(HamyonShape.M).clickable(onClick = onAdd).padding(vertical = 4.dp), contentAlignment = Alignment.Center) {
                            PlusCircle(stringResource(R.string.subcategory_new))
                        }
                        return@forEach
                    }
                    val on = item.id in selected
                    val tint = tagColor(item.color)
                    Column(
                        Modifier.weight(1f).clip(HamyonShape.M).selectable(on) { onPick(item) }.padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box {
                            Box(
                                Modifier.size(46.dp).clip(CircleShape).background(if (on) tint else tint.copy(alpha = 0.18f))
                                    .then(if (on) Modifier.border(2.dp, c.accent, CircleShape) else Modifier),
                                contentAlignment = Alignment.Center,
                            ) { Icon(IconCatalog.vector(item.icon), contentDescription = null, tint = if (on) Color.White else tint, modifier = Modifier.size(22.dp)) }
                            if (locked(item)) Icon(Glyphs.Lock, contentDescription = null, modifier = Modifier.align(Alignment.BottomEnd).size(16.dp))
                        }
                        Text(
                            item.name, fontSize = HamyonType.Caption, lineHeight = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, textAlign = TextAlign.Center,
                            overflow = TextOverflow.Ellipsis, color = if (on) c.accent else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(top = 4.dp, start = 2.dp, end = 2.dp),
                        )
                    }
                }
                repeat(4 - row.size) { Box(Modifier.weight(1f)) }
            }
        }
    }
}

/**
 * Категории сеткой по три, в конце плюс. Под рядом выбранной — её подкатегории и плюс для новой.
 * `locked` отмечает подкатегории, доступные только с подпиской.
 */
@Composable
fun CategoryTiles(
    book: Book,
    kind: CategoryKind,
    selected: List<Id>,
    onPick: (Id) -> Unit,
    onCreated: (Id) -> Unit,
    lockSubcategories: Boolean = true,
) {
    val container = LocalContainer.current
    val nav = LocalNavigator.current
    var creating by remember { mutableStateOf(false) }
    var creatingUnder by remember { mutableStateOf<Category?>(null) }
    val chosenParents = selected.mapNotNull { book.category(it) }.map { it.parentID ?: it.id }.toSet()
    fun locked(item: Category) = lockSubcategories && !container.entitlements.isPlus && item.id !in selected

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Последняя ячейка (null) — плюс: новая категория.
        (book.topCategories(kind).filter { !it.hidden } + null).chunked(3).forEach { row ->
            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { category ->
                    if (category == null) NewCategoryTile(Modifier.weight(1f).fillMaxHeight()) { creating = true }
                    else Tile(category.icon, tagColor(category.color), category.name, category.id in chosenParents, Modifier.weight(1f).fillMaxHeight()) { onPick(category.id) }
                }
                repeat(3 - row.size) { Box(Modifier.weight(1f)) }
            }
            row.filterNotNull().filter { it.id in chosenParents }.forEach { parent ->
                Subcategories(
                    book.children(parent.id).filter { !it.hidden }, selected, ::locked,
                    onPick = { item -> if (locked(item)) nav.paywall("Subcategories") else onPick(item.id) },
                    onAdd = { creatingUnder = parent },
                )
            }
        }
    }
    if (creating) QuickCategorySheet(kind, null, book.categories.size, { creating = false }) { creating = false; onCreated(it) }
    creatingUnder?.let { parent ->
        // Создавать подкатегории можно всегда, а выбирать в записях — только по подписке.
        QuickCategorySheet(kind, parent, parent.color, { creatingUnder = null }) { creatingUnder = null; if (!lockSubcategories || container.entitlements.isPlus) onCreated(it) }
    }
}

/** Новая категория в листе снизу: название, значок, цвет. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuickCategorySheet(kind: CategoryKind, parent: Category?, color: Int, onDismiss: () -> Unit, onCreated: (Id) -> Unit) {
    val container = LocalContainer.current
    var draft by remember { mutableStateOf(Category(name = "", kind = kind, parentID = parent?.id, icon = parent?.icon ?: "star.fill", color = color)) }
    var problem by remember { mutableStateOf(false) }
    val named by rememberUpdatedState(draft.name.isNotBlank())
    // С введённым названием лист не закрывается случайным смахиванием — только «Отмена».
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true, confirmValueChange = { it != SheetValue.Hidden || !named })
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = state, containerColor = HamyonTheme.colors.top) {
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
                Spacer8()
                Text(stringResource(if (parent == null) R.string.category_new else R.string.subcategory_new), fontSize = HamyonType.Heading, fontWeight = FontWeight.Bold)
            }
            TextFieldRow(draft.name, { draft = draft.copy(name = it) }, stringResource(R.string.account_name), autoFocus = true)
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                IconChoice(draft.icon, tagColor(draft.color)) { draft = draft.copy(icon = it) }
                ColorChoice(draft.color) { draft = draft.copy(color = it) }
            }
            BigButton(stringResource(R.string.create)) {
                if (draft.name.isBlank()) problem = true else {
                    container.store.save(draft.copy(name = draft.name.trim()))
                    onCreated(draft.id)
                }
            }
        }
    }
    if (problem) MessageDialog(stringResource(R.string.err_category_name), { problem = false })
}

@Composable
private fun Spacer8() = androidx.compose.foundation.layout.Spacer(Modifier.width(8.dp))

/** Счета плитками, как на главной, только меньше. `blocked` — счёт, который выбрать нельзя (откуда переводим). */
@Composable
internal fun AccountTiles(book: Book, selection: Id?, blocked: Id? = null, onPick: (Id) -> Unit) {
    val accounts: List<Account> = book.sortedAccounts()
    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        accounts.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                row.forEach { account -> SmallAccountTile(account, book.balance(account.id), account.id == selection, account.id != blocked, Modifier.weight(1f)) { onPick(account.id) } }
                repeat(2 - row.size) { Box(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun SmallAccountTile(account: Account, balance: Long, selected: Boolean, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = HamyonTheme.colors
    val fmt = LocalMoneyFormat.current
    val shape = HamyonShape.M
    Column(
        modifier.alpha(if (enabled) 1f else 0.35f).clip(shape)
            .background(if (selected) c.accent.copy(alpha = 0.16f) else c.card)
            .border(2.dp, if (selected) c.accent else Color.Transparent, shape)
            .selectable(selected, enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AccountBadge(account, 30.dp)
            Text(account.name, fontSize = HamyonType.Label, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(fmt.money(balance, account.currency), fontSize = HamyonType.Heading, fontWeight = FontWeight.Bold, maxLines = 1, color = if (balance < 0) c.expense else MaterialTheme.colorScheme.onSurface)
    }
}

/** Крупный результат расчёта: платёж по кредиту, сколько откладывать на цель. */
@Composable
fun ResultCard(label: String, value: String, note: String) {
    val c = HamyonTheme.colors
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        Modifier.fillMaxWidth().clip(HamyonShape.M).background(c.accent.copy(alpha = 0.12f)).padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(label, fontSize = HamyonType.Label, fontWeight = FontWeight.Bold, color = muted)
        Text(value, fontSize = HamyonType.Screen, fontWeight = FontWeight.ExtraBold, color = c.accent)
        Text(note, fontSize = HamyonType.Label, fontWeight = FontWeight.SemiBold, color = muted, textAlign = TextAlign.Center)
    }
}
