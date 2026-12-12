package com.azizov.hamyon.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.sp
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.systemBars
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.azizov.hamyon.R

/** Экран вкладки: заголовок и действия сверху; снизу место уже занято панелью вкладок корня. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TabScreen(
    title: String,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        modifier,
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text(title, fontSize = 28.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold) },
                actions = { HeaderActions(com.azizov.hamyon.ui.theme.HamyonTheme.colors.card, actions) },
                windowInsets = WindowInsets.systemBars.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                colors = headerColors(),
            )
        },
        content = { inner -> ClippedBelowHeader(inner, content) },
    )
}

/** Высота шапки главной без строки состояния. */
val HeroHeaderHeight = 64.dp

/**
 * Шапка главной: стоит на месте. Пока под ней плашка баланса, она того же зелёного цвета;
 * когда баланс уезжает ([faded] от 0 до 1), обесцвечивается в обычный фон, а текст темнеет.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HeroHeader(title: String, faded: Float, actions: @Composable RowScope.() -> Unit) {
    val c = com.azizov.hamyon.ui.theme.HamyonTheme.colors
    // Цвет текста меняется разом: посередине перехода серое на бледно-зелёном не читается.
    val ink = if (faded < 0.5f) Color.White else androidx.compose.material3.MaterialTheme.colorScheme.onSurface
    Box(Modifier.background(c.top)) {
        Box(Modifier.matchParentSize().graphicsLayer { alpha = 1f - faded }.background(heroBrush()))
        TopAppBar(
            title = { Text(title, fontSize = 16.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold) },
            actions = { HeaderActions(androidx.compose.ui.graphics.lerp(Color.White.copy(alpha = 0.18f), c.card, faded), actions) },
            expandedHeight = HeroHeaderHeight,
            windowInsets = WindowInsets.systemBars.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = Color.Transparent, scrolledContainerColor = Color.Transparent,
                titleContentColor = ink, actionIconContentColor = ink,
            ),
        )
    }
}

/** Вложенный экран: стрелка назад, заголовок и действия; учитывает все системные панели. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubScreen(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    /** Лист, как формы на iPhone: слева «Отмена» вместо стрелки назад. */
    sheet: Boolean = false,
    content: @Composable (PaddingValues) -> Unit,
) {
    // Своя подложка у каждого экрана: он выезжает сразу с фоном, а не прозрачным над предыдущим экраном.
    AppBackground {
    Scaffold(
        modifier,
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text(title, maxLines = 1, fontSize = 21.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) },
                navigationIcon = {
                    if (sheet) {
                        androidx.compose.material3.TextButton(onClick = onBack) { Text(stringResource(R.string.cancel)) }
                    } else {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.padding(horizontal = 8.dp).size(42.dp).clip(androidx.compose.foundation.shape.CircleShape)
                                .background(com.azizov.hamyon.ui.theme.HamyonTheme.colors.card),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                        }
                    }
                },
                actions = { HeaderActions(com.azizov.hamyon.ui.theme.HamyonTheme.colors.card, actions) },
                windowInsets = WindowInsets.systemBars.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                colors = headerColors(),
            )
        },
        bottomBar = bottomBar,
        floatingActionButton = floatingActionButton,
        content = { inner -> ClippedBelowHeader(inner, content) },
    )
    }
}

/** Кнопка-значок в шапке экрана: узкая, чтобы значки стояли плотнее. */
@Composable
fun ActionButton(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, content: @Composable () -> Unit) {
    IconButton(onClick, modifier.size(width = 46.dp, height = 40.dp), enabled = enabled) { content() }
}

/** Подложка под значками шапки: полупрозрачная таблетка с тонкой линией, как на iPhone. Пустая группа не видна. */
@Composable
private fun HeaderActions(background: Color, actions: @Composable RowScope.() -> Unit) {
    val pill = androidx.compose.foundation.shape.RoundedCornerShape(50)
    androidx.compose.foundation.layout.Row(
        Modifier
            .padding(end = 8.dp)
            .clip(pill)
            .background(background),
        verticalAlignment = Alignment.CenterVertically,
    ) { actions() }
}

/** Прозрачная шапка; значки того же цвета, что и заголовок. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun headerColors() = TopAppBarDefaults.topAppBarColors(
    containerColor = Color.Transparent, scrolledContainerColor = Color.Transparent,
    actionIconContentColor = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
    navigationIconContentColor = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
)

/**
 * Содержимое под шапкой: при прокрутке оно скрывается по нижнему краю шапки, а не уезжает под строку состояния,
 * как на главной. Сверху отступ 0, потому что список теперь и так начинается под шапкой.
 */
@Composable
private fun ClippedBelowHeader(inner: PaddingValues, content: @Composable (PaddingValues) -> Unit) {
    val direction = androidx.compose.ui.platform.LocalLayoutDirection.current
    androidx.compose.foundation.layout.Box(
        Modifier.fillMaxSize().padding(top = inner.calculateTopPadding()).clipToBounds(),
    ) {
        content(
            PaddingValues(
                start = inner.calculateLeftPadding(direction), end = inner.calculateRightPadding(direction),
                bottom = inner.calculateBottomPadding(),
            ),
        )
    }
}
