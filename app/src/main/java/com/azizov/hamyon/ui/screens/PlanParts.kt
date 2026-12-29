package com.azizov.hamyon.ui.screens

// Общее для экранов «Планов»: списки карточками, строки сумм и действий, кнопки под строками.

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.azizov.hamyon.R
import com.azizov.hamyon.logic.Minor
import com.azizov.hamyon.ui.components.ActionButton
import com.azizov.hamyon.ui.components.AppDialogSheet
import com.azizov.hamyon.ui.components.Card
import com.azizov.hamyon.ui.components.DialogChoice
import com.azizov.hamyon.ui.components.InsetDividedColumn
import com.azizov.hamyon.ui.components.PullToAdd
import com.azizov.hamyon.ui.components.SubScreen
import com.azizov.hamyon.ui.format.Glyphs
import com.azizov.hamyon.ui.format.LocalMoneyFormat
import com.azizov.hamyon.ui.theme.HamyonTheme
import com.azizov.hamyon.ui.theme.HamyonType

/** Список раздела: «+» в шапке и то же потягиванием вниз; карточки идут с отступом 16. */
@Composable
internal fun PlanList(
    title: String,
    onBack: () -> Unit,
    onAdd: (() -> Unit)? = null,
    addLabel: String = "",
    spacing: Int = 10,
    actions: @Composable () -> Unit = {},
    content: LazyListScope.() -> Unit,
) {
    SubScreen(
        title, onBack,
        actions = {
            actions()
            if (onAdd != null) ActionButton(onClick = onAdd) { Icon(Glyphs.Plus, contentDescription = addLabel) }
        },
    ) { padding ->
        val list: @Composable () -> Unit = {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp, padding.calculateTopPadding() + 8.dp, 16.dp, padding.calculateBottomPadding() + 24.dp),
                verticalArrangement = Arrangement.spacedBy(spacing.dp),
                content = content,
            )
        }
        if (onAdd != null) PullToAdd(Modifier.fillMaxSize(), onAdd = onAdd) { list() } else list()
    }
}

/** Заголовок раздела над карточкой; справа может стоять общая сумма. */
@Composable
internal fun PlanHeader(title: String, trailing: String? = null) {
    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, Modifier.weight(1f), color = HamyonTheme.colors.note)
        if (trailing != null) Text(trailing, color = HamyonTheme.colors.note, maxLines = 1)
    }
}

/** Пояснение под карточкой. */
@Composable
internal fun PlanFooter(text: String) = com.azizov.hamyon.ui.components.FooterText(text)

/** Карточка со строками друг под другом и разделителями, как секция списка на iPhone. */
@Composable
internal fun PlanCard(inset: Dp = 16.dp, content: @Composable () -> Unit) {
    Card(Modifier.fillMaxWidth(), padding = PaddingValues(0.dp)) { InsetDividedColumn(inset, content) }
}

/** «Название ... 2 500»: сумма без валюты, ноль прочерком, как `AmountLine` на iPhone. */
@Composable
internal fun PlanAmountLine(title: String, amount: Minor, tint: Color = Color.Unspecified, modifier: Modifier = Modifier) {
    val fmt = LocalMoneyFormat.current
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, Modifier.weight(1f), color = HamyonTheme.colors.note)
        if (amount == 0L && !fmt.hidden) Text("–", color = HamyonTheme.colors.mute)
        else Text(fmt.plain(amount), color = tint, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

/** «Название ... значение» текстом. */
@Composable
internal fun PlanValueLine(title: String, value: String, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, color = HamyonTheme.colors.note)
        Text(value, Modifier.weight(1f), textAlign = TextAlign.End)
    }
}

/** Строка-действие со значком цветом темы, справа может стоять значение. */
@Composable
internal fun PlanActionRow(
    title: String, icon: ImageVector, value: String? = null, tint: Color = HamyonTheme.colors.accent,
    /** Значок в кольце, как `….circle` у SF Symbols. */
    ringed: Boolean = false, onClick: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).heightIn(min = 52.dp).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(Modifier.size(24.dp).then(if (ringed) Modifier.border(1.8.dp, tint, CircleShape) else Modifier), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(if (ringed) 15.dp else 24.dp))
        }
        Text(title, Modifier.weight(1f), color = tint)
        if (value != null) Text(value, color = HamyonTheme.colors.note, maxLines = 1)
    }
}

/** Кнопка под строкой: залитая (главная) или бледная, капсулой. */
@Composable
internal fun PlanButton(title: String, icon: ImageVector?, prominent: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val c = HamyonTheme.colors
    val ink = if (prominent) Color.White else c.accent
    Row(
        modifier.clip(CircleShape)
            .background(if (prominent) c.accentStrong else c.accent.copy(alpha = 0.16f))
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 42.dp).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    ) {
        if (icon != null) Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(18.dp))
        Text(title, color = ink, textAlign = TextAlign.Center, maxLines = 2)
    }
}

/** Широкая кнопка под целью: цвет на бледной подложке. */
@Composable
internal fun PlanTintButton(title: String, icon: ImageVector?, tint: Color, label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Row(
        modifier.fillMaxWidth().clip(com.azizov.hamyon.ui.theme.HamyonShape.S).background(tint.copy(alpha = 0.16f))
            .clickable(role = Role.Button, onClickLabel = label, onClick = onClick).heightIn(min = 40.dp).padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    ) {
        if (icon != null) Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        Text(title, color = tint, fontWeight = FontWeight.SemiBold)
    }
}

/** Круглая кнопка со стрелкой: листать периоды. */
@Composable
internal fun PlanArrow(icon: ImageVector, label: String, enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        Modifier.size(44.dp).alpha(if (enabled) 1f else 0.3f).clip(CircleShape)
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, contentDescription = label) }
}

class MenuEntry(val title: String, val icon: ImageVector, val destructive: Boolean = false, val action: () -> Unit)

/** Нажатие открывает, долгое нажатие показывает меню действий, как contextMenu на iPhone. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun WithMenu(entries: List<MenuEntry>, onClick: () -> Unit, content: @Composable () -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        Box(Modifier.fillMaxWidth().combinedClickable(onClick = onClick, onLongClick = { if (entries.isNotEmpty()) open = true })) { content() }
        DropdownMenu(open, { open = false }) {
            entries.forEach { entry ->
                val tint = if (entry.destructive) HamyonTheme.colors.expense else MaterialTheme.colorScheme.onSurface
                DropdownMenuItem(
                    { Text(entry.title, color = tint) }, { open = false; entry.action() },
                    leadingIcon = { Icon(entry.icon, contentDescription = null, tint = tint) },
                )
            }
        }
    }
}

/** Удаление всегда спрашивает и называет последствия. */
@Composable
internal fun DeleteDialog(title: String, message: String?, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AppDialogSheet(title, message, listOf(DialogChoice(stringResource(R.string.delete), Icons.Rounded.Delete) { onConfirm() }), onDismiss)
}

/** «Заголовок − +»: счётчик, как Stepper на iPhone. */
@Composable
internal fun PlanStepper(title: String, onMinus: () -> Unit, onPlus: () -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f).padding(vertical = 8.dp, horizontal = 0.dp))
        Row(Modifier.clip(CircleShape).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))) {
            StepKey(Glyphs.Minus, stringResource(R.string.remove), onMinus)
            StepKey(Glyphs.Plus, stringResource(R.string.add), onPlus)
        }
    }
}

@Composable
private fun StepKey(icon: ImageVector, label: String, onClick: () -> Unit) {
    Box(Modifier.size(width = 46.dp, height = 34.dp).clickable(role = Role.Button, onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = label, modifier = Modifier.size(20.dp))
    }
}

/** «Название ... число»: значение набирают прямо в строке. */
@Composable
internal fun PlanValueField(title: String, text: String, onChange: (String) -> Unit, suffix: String = "", decimal: Boolean = true) {
    val c = HamyonTheme.colors
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title)
        BasicTextField(
            text, onChange, Modifier.weight(1f).widthIn(min = 80.dp).semantics { contentDescription = title },
            singleLine = true,
            textStyle = TextStyle(fontSize = HamyonType.Body, color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.End),
            cursorBrush = SolidColor(c.accent),
            keyboardOptions = KeyboardOptions(keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number),
            decorationBox = { field ->
                Box(contentAlignment = Alignment.CenterEnd) {
                    if (text.isEmpty()) Text("0", color = c.mute)
                    field()
                }
            },
        )
        if (suffix.isNotEmpty()) Text(suffix, color = c.note, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Поле строкой внутри карточки, без рамки: как `TextField` в форме на iPhone. */
@Composable
internal fun PlanTextField(
    value: String,
    onChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    keyboard: KeyboardOptions = KeyboardOptions(capitalization = androidx.compose.ui.text.input.KeyboardCapitalization.Sentences, imeAction = androidx.compose.ui.text.input.ImeAction.Done),
    onDone: (() -> Unit)? = null,
) {
    val c = HamyonTheme.colors
    BasicTextField(
        value, onChange, modifier.fillMaxWidth().semantics { contentDescription = placeholder },
        singleLine = true,
        textStyle = TextStyle(fontSize = HamyonType.Body, color = MaterialTheme.colorScheme.onSurface),
        cursorBrush = SolidColor(c.accent),
        keyboardOptions = keyboard,
        keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { if (onDone != null) onDone() else defaultKeyboardAction(androidx.compose.ui.text.input.ImeAction.Done) }),
        decorationBox = { field ->
            Box(Modifier.heightIn(min = 52.dp).padding(horizontal = 16.dp), contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty()) Text(placeholder, color = c.mute)
                field()
            }
        },
    )
}
