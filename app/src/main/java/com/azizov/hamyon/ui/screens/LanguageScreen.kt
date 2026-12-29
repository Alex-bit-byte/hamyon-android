package com.azizov.hamyon.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.azizov.hamyon.R
import com.azizov.hamyon.logic.AppLanguage
import com.azizov.hamyon.logic.Language as Spoken
import com.azizov.hamyon.ui.LocalContainer
import com.azizov.hamyon.ui.components.FooterText
import com.azizov.hamyon.ui.components.FormScreen
import com.azizov.hamyon.ui.components.FormSection
import com.azizov.hamyon.ui.format.Glyphs
import com.azizov.hamyon.ui.settingsState
import com.azizov.hamyon.ui.theme.HamyonTheme
import com.azizov.hamyon.ui.theme.HamyonType

/** Языки друг под другом; нажатие меняет приложение сразу. */
@Composable
fun LanguageSettings(onBack: () -> Unit) {
    val container = LocalContainer.current
    val settings by settingsState()
    val current = settings.let { Spoken.current }
    FormScreen(stringResource(R.string.language_title), onBack) {
        FormSection {
            AppLanguage.entries.forEach { language ->
                val on = language == current
                Row(
                    Modifier.fillMaxWidth().selectable(on, role = Role.RadioButton) { container.speak(language) }.heightIn(min = 48.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(language.title, Modifier.weight(1f))
                    if (on) Icon(Glyphs.Check, contentDescription = null, tint = HamyonTheme.colors.accent, modifier = Modifier.size(20.dp))
                }
            }
        }
        FooterText(stringResource(R.string.language_footer))
    }
}

/** Язык на первой странице вступления — для тех, кто не читает на нынешнем. */
@Composable
fun LanguageMenu(modifier: Modifier = Modifier) {
    val container = LocalContainer.current
    val settings by settingsState()
    val current = settings.let { Spoken.current }
    var open by remember { mutableStateOf(false) }
    val label = stringResource(R.string.language_title)
    Box(modifier) {
        Row(
            Modifier
                .clickable(role = Role.Button) { open = true }
                .semantics(mergeDescendants = true) { contentDescription = label; stateDescription = current.title }
                .heightIn(min = 44.dp)
                .padding(horizontal = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(Icons.Rounded.Language, contentDescription = null, tint = HamyonTheme.colors.note, modifier = Modifier.size(18.dp))
            Text(current.title, color = HamyonTheme.colors.note, fontSize = HamyonType.Body, fontWeight = FontWeight.SemiBold)
        }
        DropdownMenu(open, onDismissRequest = { open = false }) {
            AppLanguage.entries.forEach { language ->
                DropdownMenuItem(
                    text = { Text(language.title) },
                    leadingIcon = if (language == current) ({ Icon(Glyphs.Check, contentDescription = null) }) else null,
                    onClick = { open = false; container.speak(language) },
                )
            }
        }
    }
}
