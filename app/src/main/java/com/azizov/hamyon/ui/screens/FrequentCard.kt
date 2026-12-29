package com.azizov.hamyon.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.azizov.hamyon.R
import com.azizov.hamyon.logic.Book
import com.azizov.hamyon.logic.FrequentEntry
import com.azizov.hamyon.logic.FrequentExpense
import com.azizov.hamyon.logic.Minor
import com.azizov.hamyon.logic.Money
import com.azizov.hamyon.logic.account
import com.azizov.hamyon.logic.currencyOf
import com.azizov.hamyon.logic.frequentExpenses
import com.azizov.hamyon.ui.LocalContainer
import com.azizov.hamyon.ui.LocalNavigator
import com.azizov.hamyon.ui.components.AppDialogSheet
import com.azizov.hamyon.ui.components.DialogChoice
import com.azizov.hamyon.ui.components.EmptyHint
import com.azizov.hamyon.ui.components.FittedSheet
import com.azizov.hamyon.ui.components.IconBadge
import com.azizov.hamyon.ui.components.PrimaryButton
import com.azizov.hamyon.ui.format.CurrencyCatalog
import com.azizov.hamyon.ui.format.Glyphs
import com.azizov.hamyon.ui.format.LocalMoneyFormat
import com.azizov.hamyon.ui.theme.HamyonTheme
import com.azizov.hamyon.ui.theme.tagColor
import kotlinx.coroutines.delay

/** Что только что записано с плитки: одна строка «Отменить» на всё приложение. */
private val frequentEntry = FrequentEntry()

/** Плитки внутри блока «Частые траты». Нажатие записывает или спрашивает сумму, удержание всегда ведёт к суммам. */
@Composable
fun FrequentTiles(book: Book, onChoose: (String) -> Unit) {
    val container = LocalContainer.current
    val nav = LocalNavigator.current
    val haptic = LocalHapticFeedback.current
    val c = HamyonTheme.colors
    val expenses = remember(book) { book.frequentExpenses() }
    val done by frequentEntry.done.collectAsStateWithLifecycle()
    val add = { nav.openRoute("frequentWizard") }
    if (expenses.isEmpty()) {
        EmptyHint(
            stringResource(R.string.home_frequent_empty_title), stringResource(R.string.home_frequent_empty_message), "bolt.fill",
            actionTitle = stringResource(R.string.home_frequent_add_own), action = add,
        )
        return
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val columns = maxOf(1, ((maxWidth + 8.dp) / 100.dp).toInt())
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // Последняя ячейка (null) — «Добавить свою».
            (expenses + null).chunked(columns).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { expense ->
                        Box(Modifier.weight(1f)) {
                            if (expense == null) {
                                val label = stringResource(R.string.home_frequent_add_own_label)
                                Face(
                                    stringResource(R.string.home_frequent_add), stringResource(R.string.home_frequent_own), false,
                                    Modifier.clickable(onClickLabel = label, role = Role.Button, onClick = add),
                                ) {
                                    Box(Modifier.size(38.dp).clip(CircleShape).background(c.accent.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
                                        Icon(Glyphs.Plus, contentDescription = null, tint = c.accent, modifier = Modifier.size(20.dp))
                                    }
                                }
                            } else {
                                Tile(expense, book, done?.tileID == expense.id, onTap = {
                                    val amount = expense.amount
                                    if (amount != null) {
                                        frequentEntry.add(expense, amount, container.store)
                                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                    } else {
                                        onChoose(expense.id)
                                    }
                                }) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onChoose(expense.id)
                                }
                            }
                        }
                    }
                    repeat(columns - row.size) { Box(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Tile(expense: FrequentExpense, book: Book, done: Boolean, onTap: () -> Unit, onHold: () -> Unit) {
    val c = HamyonTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale = animateFloatAsState(if (pressed) 0.96f else 1f, tween(150), label = "press")
    val detail = expense.amount?.let { LocalMoneyFormat.current.money(it, book.currencyOf(expense.accountID)) } ?: stringResource(R.string.home_frequent_varies)
    Face(
        expense.name, detail, done,
        Modifier
            .graphicsLayer { scaleX = scale.value; scaleY = scale.value }
            .combinedClickable(
                interactionSource = interaction, indication = null, role = Role.Button,
                onClickLabel = stringResource(if (expense.amount == null) R.string.home_frequent_choose else R.string.home_frequent_record),
                onLongClickLabel = stringResource(R.string.home_frequent_other),
                onLongClick = onHold, onClick = onTap,
            ),
    ) { IconBadge(if (done) "checkmark" else expense.icon, if (done) c.accent else tagColor(expense.color), 38.dp) }
}

@Composable
private fun Face(name: String, detail: String, on: Boolean, modifier: Modifier, badge: @Composable () -> Unit) {
    val c = HamyonTheme.colors
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier.fillMaxWidth().clip(shape)
            .background(if (on) c.accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.045f))
            .border(1.5.dp, if (on) c.accent else Color.Transparent, shape)
            .heightIn(min = 102.dp)
            .padding(horizontal = 6.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
    ) {
        Box(Modifier.padding(bottom = 2.dp)) { badge() }
        Box(Modifier.shrinkToFitName()) { Text(name, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        Text(detail, fontSize = 12.sp, color = c.note, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Название уменьшается самое большее на четверть, дальше — многоточие. */
private fun Modifier.shrinkToFitName(): Modifier = layout { measurable, constraints ->
    val wanted = measurable.maxIntrinsicWidth(constraints.maxHeight)
    val scale = if (wanted > constraints.maxWidth) (constraints.maxWidth.toFloat() / wanted).coerceAtLeast(0.75f) else 1f
    val placeable = measurable.measure(constraints.copy(minWidth = 0, maxWidth = (constraints.maxWidth / scale).toInt()))
    val width = (placeable.width * scale).toInt()
    layout(width, placeable.height) {
        placeable.placeWithLayer((width - placeable.width) / 2, 0) { scaleX = scale; scaleY = scale }
    }
}

/** Второе окно плитки: обычные суммы или другая, набранная здесь же. */
@Composable
fun FrequentAmountSheet(book: Book, tileID: String?, onDismiss: () -> Unit) {
    val container = LocalContainer.current
    val nav = LocalNavigator.current
    var deleting by rememberSaveable { mutableStateOf<String?>(null) }
    val expenses = remember(book) { book.frequentExpenses() }

    expenses.firstOrNull { it.id == deleting }?.let { expense ->
        AppDialogSheet(
            stringResource(R.string.home_frequent_remove_title, expense.name), stringResource(R.string.home_frequent_remove_message),
            listOf(DialogChoice(stringResource(R.string.home_frequent_remove), Glyphs.Trash) { expense.templateID?.let { container.store.deleteTemplate(it) } }),
            onDismiss = { deleting = null },
        )
    }

    val expense = expenses.firstOrNull { it.id == tileID } ?: return
    val currency = book.currencyOf(expense.accountID)
    // Выбирать ещё не из чего: клавиши сразу.
    var typing by rememberSaveable(expense.id) { mutableStateOf(expense.usual.isEmpty()) }
    var text by rememberSaveable(expense.id) { mutableStateOf("") }
    val back = typing && expense.usual.isNotEmpty()
    val template = book.templates.firstOrNull { it.id == expense.templateID }
    var menu by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current

    FittedSheet(
        expense.name, onDismiss,
        back = if (back) ({ text = ""; typing = false }) else null,
        // Свою плитку можно изменить или убрать; остальные берутся из записей.
        actions = {
            if (template != null) Box {
                val edit = stringResource(R.string.home_frequent_edit)
                Box(
                    Modifier.size(40.dp).clip(CircleShape).background(HamyonTheme.colors.card).clickable(role = Role.Button) { menu = true },
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Rounded.MoreHoriz, contentDescription = edit, tint = HamyonTheme.colors.accent) }
                DropdownMenu(menu, { menu = false }) {
                    DropdownMenuItem({ Text(edit) }, {
                        menu = false
                        onDismiss()
                        nav.openRoute("templateForm?id=${template.id}&expense=1")
                    })
                    DropdownMenuItem({ Text(stringResource(R.string.home_frequent_remove), color = HamyonTheme.colors.expense) }, {
                        menu = false
                        deleting = expense.id
                        onDismiss()
                    })
                }
            }
        },
    ) { close ->
        fun record(amount: Minor) {
            if (amount <= 0) return
            frequentEntry.add(expense, amount, container.store)
            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
            close {}
        }
        Column(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                IconBadge(expense.icon, tagColor(expense.color), 44.dp)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(stringResource(R.string.home_frequent_how_much), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text(
                        stringResource(R.string.home_frequent_account_today, book.account(expense.accountID)?.name.orEmpty()),
                        fontSize = 13.sp, color = HamyonTheme.colors.note,
                    )
                }
            }
            // Уходящее пропадает сразу, новое проявляется: вместе они просвечивали бы друг сквозь друга.
            AnimatedContent(typing, transitionSpec = { fadeIn(tween(250)) togetherWith ExitTransition.None }, label = "amount") { keys ->
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    if (keys) {
                        val shown = text.ifEmpty { "0" }
                        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.Bottom) {
                            Text(
                                shown, fontSize = if (shown.length > 9) 40.sp else 58.sp, fontWeight = FontWeight.Bold, maxLines = 1,
                                color = if (text.isEmpty()) HamyonTheme.colors.mute else HamyonTheme.colors.expense,
                            )
                            Text(" " + CurrencyCatalog.symbol(currency), fontSize = 22.sp, color = HamyonTheme.colors.mute, modifier = Modifier.padding(bottom = 6.dp))
                        }
                        BigKeypad(text) { text = it }
                        val typed = Money.parse(text) ?: 0
                        PrimaryButton(stringResource(R.string.save), enabled = typed > 0) { record(typed) }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            expense.usual.chunked(3).forEach { row ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    row.forEach { amount ->
                                        Box(
                                            Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).background(HamyonTheme.colors.card)
                                                .clickable(role = Role.Button) { record(amount) }.heightIn(min = 54.dp).padding(horizontal = 6.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Box(Modifier.shrinkToFit()) {
                                                Text(LocalMoneyFormat.current.money(amount, currency), fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                                            }
                                        }
                                    }
                                    repeat(3 - row.size) { Box(Modifier.weight(1f)) }
                                }
                            }
                        }
                        PrimaryButton(stringResource(R.string.home_frequent_other)) { text = ""; typing = true }
                    }
                }
            }
        }
    }
}

/** «Кофе, 18 смн · Отменить» пару секунд после нажатия на плитку. */
@Composable
fun FrequentUndoBar(modifier: Modifier = Modifier) {
    val container = LocalContainer.current
    val done by frequentEntry.done.collectAsStateWithLifecycle()
    val money = LocalMoneyFormat.current
    // Последнее записанное остаётся в строке, пока она уезжает.
    val last = remember { mutableStateOf<FrequentEntry.Done?>(null) }
    done?.let { last.value = it }
    LaunchedEffect(done) {
        if (done != null) {
            delay(2000)
            frequentEntry.clear()
        }
    }
    AnimatedVisibility(
        done != null, modifier,
        enter = slideInVertically(spring(dampingRatio = 0.85f, stiffness = 580f)) { it } + fadeIn(),
        exit = slideOutVertically(spring(dampingRatio = 0.85f, stiffness = 580f)) { it } + fadeOut(),
    ) {
        val entry = last.value ?: return@AnimatedVisibility
        val text = "${entry.name}, ${money.money(entry.amount, entry.currency)}"
        val spoken = stringResource(R.string.home_frequent_recorded, text)
        Row(
            Modifier.padding(horizontal = 16.dp).widthIn(max = 480.dp).fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(if (HamyonTheme.colors.dark) Color(0xFF33413D) else Color(0xFF1D2926))
                .semantics { liveRegion = LiveRegionMode.Polite; stateDescription = spoken }
                .padding(horizontal = 16.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(Glyphs.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            Text(text, Modifier.weight(1f), color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                stringResource(R.string.home_frequent_undo),
                Modifier.clickable(role = Role.Button) { frequentEntry.undo(container.store) }.padding(vertical = 14.dp, horizontal = 4.dp),
                color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold,
            )
        }
    }
}
