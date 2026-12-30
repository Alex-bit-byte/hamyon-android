package com.azizov.hamyon.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.offset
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
import com.azizov.hamyon.ui.components.IconBadge
import com.azizov.hamyon.ui.components.KeyboardHost
import com.azizov.hamyon.ui.components.LocalAmountPad
import com.azizov.hamyon.ui.components.MessageDialog
import com.azizov.hamyon.ui.components.SubScreen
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
    /** Подпись кнопки на последнем шаге, если это не «Сохранить». */
    saveTitle: String? = null,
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
                    if (pad.active == null) BigButton(if (index == count - 1) saveTitle ?: stringResource(R.string.save) else stringResource(R.string.keypad_next), ::next)
                },
            ) { padding ->
                Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
                    Progress(index, count)
                    AnimatedContent(
                        targetState = index,
                        transitionSpec = {
                            val forward = targetState > initialState
                            val move = tween<IntOffset>(250, easing = LinearOutSlowInEasing)
                            slideInHorizontally(move) { if (forward) it else -it } togetherWith slideOutHorizontally(move) { if (forward) -it else it }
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
        Text(text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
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
            icons.take(4).forEach { (icon, color) -> IconBadge(icon, tagColor(color), 26.dp) }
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
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
    ) {
        val shown = text.ifEmpty { "0" }
        val size = if (shown.length > 9) 40.sp else 58.sp
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            BasicText(
                shown, Modifier.weight(1f, fill = false).alignByBaseline(),
                style = LocalTextStyle.current.merge(fontSize = size, fontWeight = FontWeight.Bold, color = if (text.isEmpty()) HamyonTheme.colors.mute else color),
                maxLines = 1, autoSize = TextAutoSize.StepBased(minFontSize = 24.sp, maxFontSize = size),
            )
            Text(CurrencyCatalog.symbol(currency), Modifier.alignByBaseline(), fontSize = 22.sp, color = HamyonTheme.colors.mute)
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
                        else Text(key, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

/** Варианты в один ряд с переносом: срок, ставка, частота. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Chips(titles: List<String>, selected: Int, trailing: @Composable () -> Unit = {}, onSelect: (Int) -> Unit) {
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
        trailing()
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
        Text(name, fontSize = HamyonType.Caption, lineHeight = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, textAlign = TextAlign.Center, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 5.dp))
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
private fun PlusCircle(label: String?) {
    val c = HamyonTheme.colors
    Box(Modifier.size(46.dp).clip(CircleShape).background(c.accent.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
        Icon(Glyphs.Plus, contentDescription = label, tint = c.accent, modifier = Modifier.size(22.dp))
    }
}

/**
 * Подкатегории выбранной плитки, не шире, чем нужно, со стрелкой на плитку в столбце [column]. Когда в ряду выбрано
 * несколько плиток (бюджеты), стрелка неоднозначна: чьи это подкатегории, говорит название ([named]).
 */
@Composable
private fun Subcategories(
    parent: Category, children: List<Category>, column: Int, named: Boolean, selected: List<Id>,
    locked: (Category) -> Boolean, onPick: (Category) -> Unit, onAdd: () -> Unit,
) {
    val c = HamyonTheme.colors
    val columns = minOf(4, children.size + 1)
    Box(Modifier.fillMaxWidth(), contentAlignment = when (column) { 0 -> Alignment.TopStart; 1 -> Alignment.TopCenter; else -> Alignment.TopEnd }) {
        Column(
            Modifier.widthIn(max = if (columns < 4) 92.dp * columns else Dp.Unspecified).fillMaxWidth()
                .clip(HamyonShape.M).background(c.card).padding(horizontal = 6.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (named) Text(
                parent.name, Modifier.padding(horizontal = 8.dp), fontSize = HamyonType.Caption, fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            // Последняя ячейка (null) — плюс: новая подкатегория.
            (children + null).chunked(columns).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    row.forEach { item ->
                        if (item == null) AddSubcategory(parent, Modifier.weight(1f), onAdd)
                        else SubcategoryCell(item, item.id in selected, locked(item), Modifier.weight(1f)) { onPick(item) }
                    }
                    repeat(columns - row.size) { Box(Modifier.weight(1f)) }
                }
            }
        }
        if (!named) Row(Modifier.fillMaxWidth().offset(y = (-7).dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(3) { index ->
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    if (index == column) Box(Modifier.size(18.dp, 8.dp).clip(TilePointer).background(c.card))
                }
            }
        }
    }
}

/** Стрелка вверх, на плитку. */
private val TilePointer = GenericShape { size, _ ->
    moveTo(size.width / 2, 0f)
    lineTo(size.width, size.height)
    lineTo(0f, size.height)
    close()
}

@Composable
private fun SubcategoryCell(item: Category, on: Boolean, locked: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = HamyonTheme.colors
    val tint = tagColor(item.color)
    Column(modifier.clip(HamyonShape.M).selectable(on, onClick = onClick).padding(vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box {
            Box(
                Modifier.size(46.dp).clip(CircleShape).background(if (on) tint else tint.copy(alpha = 0.18f))
                    .then(if (on) Modifier.border(2.dp, c.accent, CircleShape) else Modifier),
                contentAlignment = Alignment.Center,
            ) { Icon(IconCatalog.vector(item.icon), contentDescription = null, tint = if (on) Color.White else tint, modifier = Modifier.size(22.dp)) }
            if (locked) Icon(Glyphs.Lock, contentDescription = null, modifier = Modifier.align(Alignment.BottomEnd).size(16.dp))
        }
        SubcategoryName(item.name, if (on) c.accent else MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun AddSubcategory(parent: Category, modifier: Modifier, onClick: () -> Unit) {
    val label = stringResource(R.string.subcategory_new_in, parent.name)
    Column(
        modifier.clip(HamyonShape.M).clickable(role = Role.Button, onClick = onClick).clearAndSetSemantics { contentDescription = label }.padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        PlusCircle(null)
        SubcategoryName(stringResource(R.string.add), HamyonTheme.colors.accent)
    }
}

@Composable
private fun SubcategoryName(text: String, color: Color) {
    Text(
        text, fontSize = HamyonType.Caption, lineHeight = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, textAlign = TextAlign.Center,
        overflow = TextOverflow.Ellipsis, color = color, modifier = Modifier.padding(top = 4.dp, start = 2.dp, end = 2.dp),
    )
}

/** Подкатегорий ещё нет: только маленькая кнопка прямо под плиткой, к которой она относится. */
@Composable
private fun FirstSubcategory(parent: Category, modifier: Modifier, onClick: () -> Unit) {
    val c = HamyonTheme.colors
    val label = stringResource(R.string.subcategory_new_in, parent.name)
    Row(
        modifier.clip(CircleShape).background(c.accent.copy(alpha = 0.16f)).clickable(role = Role.Button, onClick = onClick)
            .clearAndSetSemantics { contentDescription = label }.heightIn(min = 40.dp).padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally),
    ) {
        Icon(Glyphs.Plus, contentDescription = null, tint = c.accent, modifier = Modifier.size(15.dp))
        BasicText(
            stringResource(R.string.subcategory), Modifier.weight(1f, fill = false),
            style = LocalTextStyle.current.merge(fontSize = HamyonType.Caption, fontWeight = FontWeight.SemiBold, color = c.accent),
            maxLines = 1, autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = HamyonType.Caption),
        )
    }
}

/**
 * Категории сеткой по три, в конце плюс. Под рядом выбранной — её подкатегории и плюс для новой, а пока их нет —
 * маленькая кнопка под самой плиткой.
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
            val chosen = row.filterNotNull().filter { it.id in chosenParents }.map { it to book.children(it.id).filter { child -> !child.hidden } }
            val childless = chosen.filter { it.second.isEmpty() }.map { it.first }
            if (childless.isNotEmpty()) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(3) { column ->
                    val category = row.getOrNull(column)
                    if (category != null && category in childless) FirstSubcategory(category, Modifier.weight(1f)) { creatingUnder = category }
                    else Box(Modifier.weight(1f))
                }
            }
            chosen.filter { it.second.isNotEmpty() }.forEach { (parent, children) ->
                Subcategories(
                    parent, children, row.indexOf(parent), named = chosen.size > 1, selected, ::locked,
                    onPick = { item -> if (locked(item)) nav.paywall("Subcategories") else onPick(item.id) },
                    onAdd = { creatingUnder = parent },
                )
            }
        }
    }
    if (creating) CategoryFormCover(kind, null, { creating = false }, onCreated)
    creatingUnder?.let { parent ->
        // Создавать подкатегории можно всегда, а выбирать в записях — только по подписке.
        CategoryFormCover(kind, parent, { creatingUnder = null }) { if (!lockSubcategories || container.entitlements.isPlus) onCreated(it) }
    }
}

/**
 * Счета плитками, как на главной, только меньше. `blocked` — счёт, который выбрать нельзя (откуда переводим).
 * С [onNew] в конце стоит плитка «+ Счёт»: создать счёт, не уходя из записи.
 */
@Composable
internal fun AccountTiles(book: Book, selection: Id?, blocked: Id? = null, onNew: (() -> Unit)? = null, onPick: (Id) -> Unit) {
    val accounts: List<Account?> = book.sortedAccounts() + if (onNew != null) listOf(null) else emptyList()
    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        accounts.chunked(2).forEach { row ->
            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                row.forEach { account ->
                    if (account == null) NewAccountTile(Modifier.weight(1f).fillMaxHeight()) { onNew?.invoke() }
                    else SmallAccountTile(account, book.balance(account.id), account.id == selection, account.id != blocked, Modifier.weight(1f).fillMaxHeight()) { onPick(account.id) }
                }
                repeat(2 - row.size) { Box(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun NewAccountTile(modifier: Modifier, onClick: () -> Unit) {
    val c = HamyonTheme.colors
    val label = stringResource(R.string.account_new)
    Column(
        modifier.clip(HamyonShape.M).background(c.accent.copy(alpha = 0.12f)).clickable(onClick = onClick)
            .semantics { contentDescription = label }.heightIn(min = 74.dp).padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
    ) {
        Icon(Glyphs.Plus, contentDescription = null, tint = c.accent, modifier = Modifier.size(22.dp))
        Text(stringResource(R.string.record_new_account), fontSize = HamyonType.Label, fontWeight = FontWeight.SemiBold, color = c.accent)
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
        Text(fmt.money(balance, account.currency), fontSize = HamyonType.Body, fontWeight = FontWeight.Bold, maxLines = 1, color = if (balance < 0) c.expense else MaterialTheme.colorScheme.onSurface)
    }
}

/** Крупный результат расчёта: платёж по кредиту, сколько откладывать на цель. */
@Composable
fun ResultCard(label: String, value: String, note: String) {
    val c = HamyonTheme.colors
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        Modifier.fillMaxWidth().clip(HamyonShape.M).background(c.accent.copy(alpha = 0.10f)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(label, fontSize = HamyonType.Label, fontWeight = FontWeight.SemiBold, color = muted)
        BasicText(
            value, style = LocalTextStyle.current.merge(fontSize = 24.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface),
            maxLines = 1, autoSize = TextAutoSize.StepBased(minFontSize = 14.sp, maxFontSize = 24.sp),
        )
        Text(note, fontSize = HamyonType.Label, color = muted)
    }
}
