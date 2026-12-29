package com.azizov.hamyon.ui.components

import com.azizov.hamyon.ui.theme.HamyonTheme
import com.azizov.hamyon.ui.theme.HamyonShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.LocalTextStyle
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/*
 * Правила клавиатуры в формах (как на iPhone): одновременно виден только один вид ввода.
 *  - Поле суммы открывает цифровую панель под формой, системная клавиатура при этом убирается.
 *  - Текстовое поле открывает системную клавиатуру, цифровая панель при этом убирается.
 *  - Нажатие мимо полей убирает любую клавиатуру.
 *  - В новой форме курсор сразу стоит в первом поле: в сумме (цифровая панель) или в названии (буквенная).
 */

/** Убирает фокус, системную клавиатуру и цифровую панель. */
@Composable
fun rememberDismissInput(): () -> Unit {
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val pad = LocalAmountPad.current
    return {
        focus.clearFocus()
        keyboard?.hide()
        pad?.active = null
    }
}

/** Нажатие по пустому месту экрана убирает клавиатуру. Нажатия по кнопкам и полям до него не доходят. */
fun Modifier.dismissInputOnTap(): Modifier = composed {
    val dismiss = rememberDismissInput()
    pointerInput(Unit) { detectTapGestures { dismiss() } }
}

/** Текстовое поле формы: берёт на себя клавиатуру (см. правила выше). */
@Composable
fun FormTextField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    singleLine: Boolean = true,
    autoFocus: Boolean = false,
    numeric: Boolean = false,
) {
    val pad = LocalAmountPad.current
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val requester = remember { FocusRequester() }
    // Ждём, пока форма выедет, иначе клавиатура дёргает анимацию.
    LaunchedEffect(autoFocus) {
        if (autoFocus) {
            delay(380)
            runCatching { requester.requestFocus() }
            keyboard?.show()
        }
    }
    // Без рамки и плавающей подписи: серая подсказка прямо в строке, как `TextField` в форме на iPhone.
    val c = HamyonTheme.colors
    val inCard = LocalInCard.current
    val ink = MaterialTheme.colorScheme.onSurface
    BasicTextField(
        value, onChange,
        modifier.fillMaxWidth()
            .focusRequester(requester)
            .onFocusChanged {
                if (it.isFocused && pad?.active != null) { pad.toText = true; pad.active = null }
            },
        singleLine = singleLine,
        textStyle = LocalTextStyle.current.merge(color = ink),
        cursorBrush = SolidColor(c.accent),
        keyboardOptions = KeyboardOptions(
            keyboardType = if (numeric) KeyboardType.Number else KeyboardType.Text,
            imeAction = if (singleLine) ImeAction.Done else ImeAction.Default,
        ),
        keyboardActions = KeyboardActions(onDone = { focus.clearFocus(); keyboard?.hide() }),
        decorationBox = { field ->
            Box(
                // Вне карточки поле рисует свою.
                Modifier
                    .then(if (inCard) Modifier else Modifier.clip(HamyonShape.M).background(c.card).padding(horizontal = 16.dp))
                    .heightIn(min = 48.dp)
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (value.isEmpty()) Text(placeholder ?: label, color = c.note.copy(alpha = 0.55f), maxLines = if (singleLine) 1 else 3)
                field()
            }
        },
    )
}
