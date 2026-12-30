package com.azizov.hamyon.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.azizov.hamyon.BuildConfig
import com.azizov.hamyon.R
import com.azizov.hamyon.logic.AppNews
import com.azizov.hamyon.ui.LocalContainer
import com.azizov.hamyon.ui.components.IconBadge
import com.azizov.hamyon.ui.settingsState
import com.azizov.hamyon.ui.theme.HamyonShape
import com.azizov.hamyon.ui.theme.HamyonTheme
import com.azizov.hamyon.ui.theme.HamyonType
import com.azizov.hamyon.ui.theme.tagColor
import kotlinx.coroutines.launch

private class NewsItem(val icon: String, val color: Int, val title: Int, val text: Int)

/** Новая версия сверху. Версия без текстов сюда не попадает, и окна после неё нет. */
private val releases = listOf(
    "1.10.1" to listOf(
        NewsItem("globe", 4, R.string.news_english_title, R.string.news_english_text),
        NewsItem("bolt.fill", 8, R.string.news_frequent_title, R.string.news_frequent_text),
        NewsItem("chart.line.uptrend.xyaxis", 2, R.string.news_charts_title, R.string.news_charts_text),
        NewsItem("lock.shield.fill", 0, R.string.news_guard_title, R.string.news_guard_text),
    ),
)

/** Новому пользователю сравнивать не с чем: запоминается версия, с которой он начал. */
@Composable
fun StartNewsFromHere() {
    val container = LocalContainer.current
    LaunchedEffect(Unit) { container.settings.update { it.copy(lastVersion = BuildConfig.VERSION_NAME) } }
}

/** Один раз после обновления: что изменилось с версии, которая стояла до него. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WhatsNew() {
    val container = LocalContainer.current
    val settings by settingsState()
    val current = BuildConfig.VERSION_NAME
    if (settings.lastVersion == current) return
    fun shown() = container.settings.update { it.copy(lastVersion = current) }
    val items = remember(settings.lastVersion) {
        val versions = AppNews.since(settings.lastVersion, current, releases.map { it.first })
        releases.filter { it.first in versions }.flatMap { it.second }
    }
    if (items.isEmpty()) {
        LaunchedEffect(Unit) { shown() }
        return
    }
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    ModalBottomSheet(onDismissRequest = { shown() }, sheetState = state, containerColor = HamyonTheme.colors.top, shape = HamyonShape.L, dragHandle = null) {
        Column(
            Modifier.weight(1f, fill = false).fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 24.dp, end = 24.dp, top = 32.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            Text(
                stringResource(R.string.news_title), Modifier.fillMaxWidth().semantics { heading() }, fontSize = HamyonType.Screen,
                fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
            )
            items.forEach { item ->
                Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    IconBadge(item.icon, tagColor(item.color), 42.dp, filled = true)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(stringResource(item.title), fontSize = HamyonType.Body, fontWeight = FontWeight.SemiBold)
                        Text(stringResource(item.text), fontSize = HamyonType.Subhead, color = HamyonTheme.colors.note)
                    }
                }
            }
        }
        BigButton(stringResource(R.string.ok)) { scope.launch { state.hide() }.invokeOnCompletion { if (it == null) shown() } }
    }
}
