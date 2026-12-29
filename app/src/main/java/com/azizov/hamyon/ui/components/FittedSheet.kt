package com.azizov.hamyon.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.azizov.hamyon.R
import com.azizov.hamyon.ui.theme.HamyonShape
import com.azizov.hamyon.ui.theme.HamyonTheme
import com.azizov.hamyon.ui.theme.HamyonType
import kotlinx.coroutines.launch

/** Закрыть окно с анимацией и после этого выполнить действие. */
typealias SheetClose = (then: () -> Unit) -> Unit

/**
 * Окно снизу ровно по высоте содержимого, как `FittedSheet` на iPhone: в шапке «Отмена» (или стрелка назад, если
 * задан [back]) и название. Действие, которое закрывает окно, вызывают через `close`: сначала уезжает окно, потом
 * выполняется действие, иначе оно могло бы убрать экран из-под окна и оставить его висеть.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FittedSheet(
    title: String,
    onDismiss: () -> Unit,
    back: (() -> Unit)? = null,
    /** Подпись кнопки слева, когда это не «Отмена». */
    cancelTitle: String? = null,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.(close: SheetClose) -> Unit,
) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val dismiss by rememberUpdatedState(onDismiss)
    var closing by remember { mutableStateOf(false) }
    val close: SheetClose = { then ->
        if (!closing) {
            closing = true
            scope.launch { state.hide() }.invokeOnCompletion { cause ->
                if (cause == null) {
                    dismiss()
                    then()
                } else {
                    closing = false
                }
            }
        }
    }
    ModalBottomSheet(
        onDismissRequest = { dismiss() },
        sheetState = state,
        containerColor = HamyonTheme.colors.top,
        shape = HamyonShape.L,
        dragHandle = null,
    ) {
        Box(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp).heightIn(min = 48.dp)) {
            if (back != null) {
                IconButton(onClick = back, modifier = Modifier.align(Alignment.CenterStart)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                }
            } else {
                HeaderCapsule(cancelTitle ?: stringResource(R.string.cancel), { close {} }, Modifier.align(Alignment.CenterStart))
            }
            Text(
                title, Modifier.align(Alignment.Center).padding(horizontal = 92.dp), fontSize = HamyonType.Body, fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
            Row(Modifier.align(Alignment.CenterEnd), content = actions)
        }
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).animateContentSize(tween(SegmentedMotion.DURATION))) {
            content(close)
        }
    }
}
