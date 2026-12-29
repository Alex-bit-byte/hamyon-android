package com.azizov.hamyon.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.azizov.hamyon.R
import com.azizov.hamyon.logic.Category
import com.azizov.hamyon.logic.CategoryIcons
import com.azizov.hamyon.logic.CategoryKind
import com.azizov.hamyon.logic.Id
import com.azizov.hamyon.logic.category
import com.azizov.hamyon.ui.LocalContainer
import com.azizov.hamyon.ui.bookState
import com.azizov.hamyon.ui.components.ColorChoice
import com.azizov.hamyon.ui.components.DialogChoice
import com.azizov.hamyon.ui.components.AppDialogSheet
import com.azizov.hamyon.ui.components.DropdownRow
import com.azizov.hamyon.ui.components.FormScreen
import com.azizov.hamyon.ui.components.FormSection
import com.azizov.hamyon.ui.components.IconBadge
import com.azizov.hamyon.ui.components.IconChoice
import com.azizov.hamyon.ui.components.IconPickButton
import com.azizov.hamyon.ui.components.TextFieldRow
import com.azizov.hamyon.ui.components.ToggleRow
import com.azizov.hamyon.ui.components.changed
import com.azizov.hamyon.ui.format.Glyphs
import com.azizov.hamyon.ui.format.categoryDeletionMessage
import com.azizov.hamyon.ui.theme.HamyonTheme
import com.azizov.hamyon.ui.theme.HamyonType
import com.azizov.hamyon.ui.theme.tagColor
import java.util.UUID

/** Та же форма новой категории поверх мастера: он под ней не теряет набранное, а созданную сразу выбирает. */
@Composable
internal fun CategoryFormCover(kind: CategoryKind, parent: Category?, onDismiss: () -> Unit, onSaved: (Id) -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        // У окна диалога свои значки системных панелей: по умолчанию белые, на светлой теме их не видно.
        val view = LocalView.current
        val light = !HamyonTheme.colors.dark
        SideEffect {
            val window = (view.parent as? DialogWindowProvider)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).run { isAppearanceLightStatusBars = light; isAppearanceLightNavigationBars = light }
        }
        CategoryForm("", if (kind == CategoryKind.Income) "income" else "expense", parent?.id?.toString().orEmpty(), onDismiss, onSaved)
    }
}

/** Новая или существующая категория (или подкатегория: тогда задан `parentArg`). `onSaved` — только для новой. */
@Composable
fun CategoryForm(id: String, kindArg: String, parentArg: String, onBack: () -> Unit, onSaved: (Id) -> Unit = {}) {
    val container = LocalContainer.current
    val book by bookState()
    val existing = remember(id) { id.takeIf { it.isNotEmpty() }?.let { runCatching { UUID.fromString(it) }.getOrNull() }?.let { container.store.current.category(it) } }
    val parent = remember(parentArg) { parentArg.takeIf { it.isNotEmpty() }?.let { runCatching { UUID.fromString(it) }.getOrNull() }?.let { container.store.current.category(it) } }
    // Что стоит у новой категории, пока название не подскажет другое.
    val plainIcon = parent?.icon ?: "square.grid.2x2.fill"
    var draft by remember {
        mutableStateOf(
            existing ?: Category(
                name = "", parentID = parent?.id, icon = plainIcon, color = parent?.color ?: book.categories.size,
                kind = parent?.kind ?: if (kindArg == "income") CategoryKind.Income else CategoryKind.Expense,
            ),
        )
    }
    // Выбранный руками значок название больше не меняет.
    var iconPicked by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val pick = { symbol: String -> iconPicked = true; draft = draft.copy(icon = symbol) }
    val tint = tagColor(draft.color)
    val ready = draft.name.isNotBlank()
    val title = when {
        existing != null -> R.string.category_edit
        parent != null -> R.string.subcategory_new
        else -> R.string.category_new
    }
    FormScreen(stringResource(title), onBack, dirty = changed(draft), canSave = ready, onSave = {
        if (ready) {
            container.store.save(draft.copy(name = draft.name.trim()))
            if (existing == null) onSaved(draft.id)
            onBack()
        }
    }) {
        FormSection {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                IconBadge(draft.icon, tint, 44.dp, filled = true)
                // Новая категория берёт значок по названию сама, существующая — только предлагает.
                TextFieldRow(draft.name, { name ->
                    val icon = if (existing == null && !iconPicked) CategoryIcons.best(name) ?: plainIcon else draft.icon
                    draft = draft.copy(name = name, icon = icon)
                }, stringResource(R.string.account_name), Modifier.weight(1f), autoFocus = existing == null)
            }
            IconSuggestions(draft.name, draft.icon, tint, pick)
            if (existing?.parentID == null && parent == null) {
                val kinds = listOf(CategoryKind.Expense to stringResource(R.string.categories_expense), CategoryKind.Income to stringResource(R.string.categories_income))
                DropdownRow(stringResource(R.string.category_kind), kinds.first { it.first == draft.kind }.second, kinds, { draft = draft.copy(kind = it) })
            }
            ToggleRow(stringResource(R.string.category_hide), draft.hidden, { draft = draft.copy(hidden = it) })
        }
        FormSection(title = stringResource(R.string.category_icon)) { IconChoice(draft.icon, tint, pick) }
        FormSection(title = stringResource(R.string.account_color)) { ColorChoice(draft.color) { draft = draft.copy(color = it) } }
        if (existing != null) {
            FormSection {
                TextButton(onClick = { confirmDelete = true }, Modifier.fillMaxWidth()) {
                    Icon(Glyphs.Trash, contentDescription = null, tint = HamyonTheme.colors.expense, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.category_delete), color = HamyonTheme.colors.expense)
                }
            }
        }
    }
    if (confirmDelete && existing != null) {
        AppDialogSheet(
            stringResource(R.string.category_delete_title, existing.name),
            categoryDeletionMessage(LocalContext.current, container.store.current, existing),
            listOf(DialogChoice(stringResource(R.string.delete), Glyphs.Trash) { container.store.deleteCategory(existing.id); onBack() }),
            onDismiss = { confirmDelete = false },
        )
    }
}

/** Значки, подходящие набранному названию. Если их нет — ничего. */
@Composable
private fun IconSuggestions(name: String, selected: String, tint: androidx.compose.ui.graphics.Color, onPick: (String) -> Unit) {
    val symbols = remember(name) { CategoryIcons.suggest(name) }
    if (symbols.isEmpty()) return
    Column(Modifier.padding(vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.category_suggested), fontSize = HamyonType.Label, color = MaterialTheme.colorScheme.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            symbols.forEach { IconPickButton(it, tint, it == selected) { onPick(it) } }
        }
    }
}
