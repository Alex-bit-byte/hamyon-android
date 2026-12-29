package com.azizov.hamyon.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.azizov.hamyon.R
import com.azizov.hamyon.logic.CategoryIcons
import com.azizov.hamyon.ui.format.Glyphs
import com.azizov.hamyon.ui.format.iconGroupTitle
import com.azizov.hamyon.ui.format.iconTitle
import com.azizov.hamyon.ui.theme.AppColors
import com.azizov.hamyon.ui.theme.HamyonShape
import com.azizov.hamyon.ui.theme.HamyonTheme
import com.azizov.hamyon.ui.theme.HamyonType
import com.azizov.hamyon.ui.theme.tagColor

/** Экран формы: заголовок, прокручиваемое содержимое и кнопка сохранения сверху. */
@Composable
fun FormScreen(
    title: String,
    onBack: () -> Unit,
    onSave: (() -> Unit)? = null,
    saveLabel: String = stringResource(R.string.save),
    /** Есть несохранённое: выход сначала спросит. */
    dirty: Boolean = false,
    /** Пока нечего сохранять, кнопка погашена. */
    canSave: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val pad = androidx.compose.runtime.remember { AmountPadState() }
    androidx.compose.runtime.CompositionLocalProvider(LocalAmountPad provides pad) {
        val back = guardBack(dirty, onBack)
        KeyboardHost(pad) {
            SubScreen(
                title, back,
                actions = { if (onSave != null) TextButton(onClick = onSave, enabled = canSave) { Text(saveLabel, fontWeight = FontWeight.Bold) } },
                sheet = onSave != null,
            ) { padding ->
                Column(
                    Modifier.fillMaxSize().dismissInputOnTap().verticalScroll(rememberScrollState()).padding(padding).padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    content = content,
                )
            }
        }
    }
}

@Composable
fun ToggleRow(title: String, checked: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Row(
        modifier.fillMaxWidth().clickable(enabled = enabled) { onChange(!checked) }.padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(title, Modifier.weight(1f))
        Switch(checked, onChange, enabled = enabled)
    }
}

@Composable
fun FooterText(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier.padding(horizontal = 4.dp), fontSize = HamyonType.Label, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
fun TextFieldRow(
    value: String, onChange: (String) -> Unit, label: String, modifier: Modifier = Modifier,
    placeholder: String? = null, singleLine: Boolean = true, autoFocus: Boolean = false, numeric: Boolean = false,
) = FormTextField(value, onChange, label, modifier, placeholder, singleLine, autoFocus, numeric)

/** Выбор цвета ярлыка: двенадцать кружков. */
@Composable
fun ColorChoice(selected: Int, onSelect: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(vertical = 8.dp)) {
        (0 until AppColors.count).chunked(6).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                row.forEach { i ->
                    val tint = tagColor(i)
                    Box(
                        Modifier.size(40.dp).clip(CircleShape).background(tint)
                            .then(if (selected % AppColors.count == i) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape) else Modifier)
                            .clickable { onSelect(i) },
                        contentAlignment = Alignment.Center,
                    ) { if (selected % AppColors.count == i) Icon(Glyphs.Check, contentDescription = null, tint = Color.White) }
                }
            }
        }
    }
}

/**
 * Выбор значка, как на iPhone: сверху темы капсулами, под ними значки открытой темы.
 * Пока тему не выбрали руками, открыта та, где лежит выбранный значок.
 */
@Composable
fun IconChoice(selected: String, tint: Color, onSelect: (String) -> Unit) {
    var opened by remember { mutableStateOf<String?>(null) }
    val groups = CategoryIcons.groups
    val group = groups.firstOrNull { it.title == opened }
        ?: groups.firstOrNull { g -> g.icons.any { it.symbol == selected } }
        ?: groups[0]
    // Значок, поставленный снаружи (по названию), показывает свою тему.
    LaunchedEffect(selected) { if (group.icons.none { it.symbol == selected }) opened = null }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(vertical = 8.dp)) {
        IconGroupPills(group.title) { opened = it }
        BoxWithConstraints {
            // Столько колонок, сколько влезет по 40 dp с промежутком 8 dp.
            val columns = ((maxWidth + 8.dp) / 48.dp).toInt().coerceAtLeast(1)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                group.icons.chunked(columns).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { icon ->
                            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                IconPickButton(icon.symbol, tint, icon.symbol == selected) { onSelect(icon.symbol) }
                            }
                        }
                        repeat(columns - row.size) { Box(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun IconGroupPills(current: String, onPick: (String) -> Unit) {
    val groups = CategoryIcons.groups
    val list = rememberLazyListState()
    // Выбранная тема встаёт в середину ряда; в первый раз сразу, потом плавно.
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(current) {
        val index = groups.indexOfFirst { it.title == current }
        if (list.layoutInfo.visibleItemsInfo.none { it.index == index }) list.scrollToItem(index)
        val item = list.layoutInfo.visibleItemsInfo.firstOrNull { it.index == index } ?: return@LaunchedEffect
        val middle = (list.layoutInfo.viewportStartOffset + list.layoutInfo.viewportEndOffset) / 2
        val shift = (item.offset + item.size / 2 - middle).toFloat()
        if (shown) list.animateScrollBy(shift) else list.scrollBy(shift)
        shown = true
    }
    LazyRow(state = list, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(groups, key = { it.title }) { item ->
            val on = item.title == current
            Box(
                Modifier.clip(CircleShape)
                    .background(if (on) HamyonTheme.colors.accentStrong else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
                    .selectable(on, role = Role.Tab) { onPick(item.title) }
                    .heightIn(min = 34.dp).padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    stringResource(iconGroupTitle(item.title)), fontSize = HamyonType.Label, fontWeight = FontWeight.SemiBold,
                    color = if (on) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** Значок, который можно выбрать: кружок 40 dp, выбранный залит цветом. */
@Composable
fun IconPickButton(symbol: String, tint: Color, selected: Boolean, onClick: () -> Unit) {
    val title = stringResource(iconTitle(symbol))
    IconBadge(
        symbol, tint, 40.dp,
        Modifier.clip(CircleShape).selectable(selected, role = Role.RadioButton, onClick = onClick).semantics { contentDescription = title },
        filled = selected,
    )
}

/** Один вариант диалога-листа: опасный — приглушённый красный, главный — зелёный приложения. */
class DialogChoice(val title: String, val icon: androidx.compose.ui.graphics.vector.ImageVector? = null, val destructive: Boolean = true, val action: () -> Unit)

/**
 * Подтверждение с вариантами, как `appDialog` на iPhone: лист снизу, сообщение на карточке,
 * каждый вариант — цветная строка, «Отмена» в заголовке.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun AppDialogSheet(title: String, message: String?, choices: List<DialogChoice>, onDismiss: () -> Unit) {
    val c = HamyonTheme.colors
    androidx.compose.material3.ModalBottomSheet(onDismissRequest = onDismiss, containerColor = c.top) {
        Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
                Text(title, Modifier.weight(1f), fontWeight = FontWeight.SemiBold, textAlign = androidx.compose.ui.text.style.TextAlign.Center, maxLines = 2)
                Box(Modifier.size(64.dp))
            }
            if (!message.isNullOrBlank()) Card(Modifier.fillMaxWidth()) { Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            choices.forEach { choice ->
                Row(
                    Modifier.fillMaxWidth().clip(HamyonShape.M)
                        .background(if (choice.destructive) c.expense else c.accentStrong)
                        .clickable { onDismiss(); choice.action() }.padding(vertical = 14.dp),
                    horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (choice.icon != null) { androidx.compose.material3.Icon(choice.icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp)); Box(Modifier.size(8.dp)) }
                    Text(choice.title, color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    destructive: Boolean = true,
    // Пояснение под заголовком; успокаивающие («записи останутся») не нужны, а о потере данных пишем.
    showMessage: Boolean = true,
) = AppDialogSheet(title, if (showMessage) message else "", listOf(DialogChoice(confirmLabel, null, destructive) { onConfirm() }), onDismiss)

@Composable
fun MessageDialog(message: String, onDismiss: () -> Unit, title: String? = null) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = title?.let { { Text(it) } },
        text = { Text(message) },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.ok)) } },
    )
}

/** Строка списка с значком слева, названием, подписью и значением справа. */
@Composable
fun ListRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    detail: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    Row(
        modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        leading?.invoke()
        Column(Modifier.weight(1f)) {
            Text(title)
            if (subtitle != null) Text(subtitle, fontSize = HamyonType.Label, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (detail != null) Text(detail, color = MaterialTheme.colorScheme.onSurfaceVariant)
        trailing?.invoke()
    }
}
