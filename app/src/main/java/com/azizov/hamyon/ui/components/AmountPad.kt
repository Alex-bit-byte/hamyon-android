package com.azizov.hamyon.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.azizov.hamyon.R
import com.azizov.hamyon.logic.Money
import com.azizov.hamyon.ui.theme.HamyonTheme

/** Какая ячейка суммы сейчас набирается на клавиатуре под формой. */
class AmountTarget(val id: Any, val get: () -> String, val set: (String) -> Unit, val decimals: Int)

/**
 * Клавиатура суммы, как `AmountKeypad` на iPhone: цифры, запятая, стирание и кнопка «Далее»
 * под формой, пока набирается сумма. Системная клавиатура для сумм не нужна.
 */
class AmountPadState {
    var active by mutableStateOf<AmountTarget?>(null)
}

val LocalAmountPad = compositionLocalOf<AmountPadState?> { null }

/** Одна цифра, запятая или стирание. Не больше `decimals` знаков после запятой и 12 цифр. */
fun pressKey(text: String, key: String, decimals: Int): String {
    if (key == "⌫") return text.dropLast(1)
    if (key == ",") {
        if (decimals == 0 || ',' in text || '.' in text) return text
        return text + if (text.isEmpty()) "0," else ","
    }
    val separator = text.indexOfFirst { it == ',' || it == '.' }
    if (separator >= 0 && text.length - separator - 1 >= decimals) return text
    if (separator < 0 && text.length >= Money.MAX_WHOLE_DIGITS) return text
    return if (text == "0") key else text + key
}

/** Большая ячейка суммы: нажатие открывает клавиатуру под формой. */
@Composable
fun AmountCell(
    text: String,
    onChange: (String) -> Unit,
    tint: Color,
    modifier: Modifier = Modifier,
    placeholder: String = "0",
    label: String? = null,
    suffix: String? = null,
    decimals: Int = 2,
    autoActivate: Boolean = false,
) {
    val pad = LocalAmountPad.current
    val focus = androidx.compose.ui.platform.LocalFocusManager.current
    val keyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    val id = remember { Any() }
    val current by rememberUpdatedState(text)
    val change by rememberUpdatedState(onChange)
    val target = remember { AmountTarget(id, { current }, { change(it) }, decimals) }
    val highlighted = pad?.active?.id == id
    // Цифровая панель и системная клавиатура не показываются вместе.
    fun activate() { focus.clearFocus(); keyboard?.hide(); pad?.active = target }
    LaunchedEffect(Unit) { if (autoActivate && pad?.active == null) activate() }
    Column(modifier) {
        if (label != null) Text(label, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 4.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(tint.copy(alpha = 0.16f))
                .border(BorderStroke(if (highlighted) 2.dp else 1.dp, tint.copy(alpha = if (highlighted) 0.9f else 0.4f)), RoundedCornerShape(12.dp))
                .clickable { activate() }
                .padding(horizontal = 14.dp, vertical = 8.dp)
                .heightIn(min = 36.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text.ifEmpty { placeholder }, Modifier.weight(1f), fontSize = 22.sp, fontWeight = FontWeight.Bold,
                color = if (text.isEmpty()) tint.copy(alpha = 0.5f) else tint, maxLines = 1,
            )
            if (suffix != null) Text(suffix, fontSize = 18.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Сама клавиатура. Рисуется внизу экрана, пока есть набираемая ячейка. */
@Composable
fun AmountKeypad(state: AmountPadState, nextTitle: String = stringResource(R.string.keypad_next)) {
    val target = state.active ?: return
    val c = HamyonTheme.colors
    val haptic = LocalHapticFeedback.current
    fun tap(key: String) {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        target.set(pressKey(target.get(), key, target.decimals))
    }
    Column(
        Modifier
            .fillMaxWidth()
            .background(c.card)
            .border(BorderStroke(1.dp, c.stroke))
            .navigationBarsPadding()
            .padding(horizontal = 12.dp)
            .padding(top = 10.dp, bottom = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf(",", "0", "⌫")).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { key ->
                    Box(
                        Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f))
                            .border(BorderStroke(0.5.dp, c.stroke), RoundedCornerShape(10.dp))
                            .clickable { tap(key) },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (key == "⌫") Icon(Icons.AutoMirrored.Rounded.Backspace, contentDescription = stringResource(R.string.keypad_erase))
                        else Text(key, fontSize = 22.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
        Box(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(c.accentStrong)
                .clickable { state.active = null },
            contentAlignment = Alignment.Center,
        ) { Text(nextTitle, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold) }
    }
}
