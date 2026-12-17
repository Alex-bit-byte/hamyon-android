package com.azizov.hamyon.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.azizov.hamyon.R

/** Изменилось ли введённое с момента открытия формы. */
@Composable
fun changed(vararg values: Any?): Boolean {
    val start = remember { values.toList() }
    return start != values.toList()
}

/**
 * Защита от случайного выхода: пока есть несохранённое, «назад» и «Отмена» сначала спрашивают.
 * Возвращает действие для кнопки выхода; системное «назад» перехватывает само.
 * После сохранения и удаления форму закрывают напрямую, без этой проверки.
 */
@Composable
fun guardBack(dirty: Boolean, onBack: () -> Unit): () -> Unit {
    var asking by remember { mutableStateOf(false) }
    // Читается в момент нажатия: действие запоминают те, кто его получил, и старое значение пропустило бы предупреждение.
    val unsaved by rememberUpdatedState(dirty)
    val close by rememberUpdatedState(onBack)
    val leave: () -> Unit = remember { { if (unsaved) asking = true else close() } }
    BackHandler(dirty) { leave() }
    if (asking) ConfirmDialog(
        stringResource(R.string.discard_title), stringResource(R.string.discard_message), stringResource(R.string.discard_confirm),
        onConfirm = close, onDismiss = { asking = false }, showMessage = false,
    )
    return leave
}
