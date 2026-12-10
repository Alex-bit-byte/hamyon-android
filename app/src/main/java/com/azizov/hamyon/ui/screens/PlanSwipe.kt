package com.azizov.hamyon.ui.screens

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.azizov.hamyon.R
import com.azizov.hamyon.ui.components.Card
import com.azizov.hamyon.ui.components.SwipeAction
import com.azizov.hamyon.ui.components.SwipeActionRow
import com.azizov.hamyon.ui.format.Glyphs
import com.azizov.hamyon.ui.theme.HamyonTheme

/** «Удалить» по свайпу справа налево в разделах «Планов»; само удаление всегда спрашивает подтверждение. */
@Composable
fun deleteSwipe(onClick: () -> Unit) = SwipeAction(stringResource(R.string.delete), Glyphs.Trash, HamyonTheme.colors.expense, onClick)

/** Карточка плана, которую можно смахнуть влево, чтобы удалить. */
@Composable
fun SwipeDeleteCard(onDelete: () -> Unit, content: @Composable () -> Unit) {
    Card(Modifier.fillMaxWidth(), padding = PaddingValues(0.dp)) {
        SwipeActionRow(trailing = listOf(deleteSwipe(onDelete))) { content() }
    }
}
