package com.azizov.hamyon.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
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

/** То же для формы нового. */
@Composable
fun guardBack(dirty: Boolean, onBack: () -> Unit): () -> Unit = guardBack(dirty, true, onBack)

/**
 * Защита от случайного выхода: пока есть несохранённое, «назад» и «Отмена» сначала спрашивают.
 * Возвращает действие для кнопки выхода; системное «назад» перехватывает само.
 * После сохранения и удаления форму закрывают напрямую, без этой проверки.
 * [isNew] — заводится новое (пропадёт введённое), иначе правится существующее (не сохранятся изменения).
 */
@Composable
fun guardBack(dirty: Boolean, isNew: Boolean, onBack: () -> Unit): () -> Unit {
    var asking by remember { mutableStateOf(false) }
    // Читается в момент нажатия: действие запоминают те, кто его получил, и старое значение пропустило бы предупреждение.
    val unsaved by rememberUpdatedState(dirty)
    val close by rememberUpdatedState(onBack)
    val leave: () -> Unit = remember { { if (unsaved) asking = true else close() } }
    BackHandler(dirty) { leave() }
    if (asking) AppDialogSheet(
        stringResource(R.string.leave_title),
        stringResource(if (isNew) R.string.leave_new_message else R.string.leave_edit_message),
        listOf(DialogChoice(stringResource(R.string.leave_confirm), Icons.Rounded.Close) { close() }),
        onDismiss = { asking = false },
    )
    return leave
}
