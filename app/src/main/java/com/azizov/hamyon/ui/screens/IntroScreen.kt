package com.azizov.hamyon.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.azizov.hamyon.R
import com.azizov.hamyon.ui.components.AppBackground
import com.azizov.hamyon.ui.components.BrandIcon
import com.azizov.hamyon.ui.components.PrimaryButton
import com.azizov.hamyon.ui.format.Glyphs
import com.azizov.hamyon.ui.theme.HamyonTheme
import com.azizov.hamyon.ui.theme.HamyonType
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Номер последней страницы — предложения подписки. */
internal const val INTRO_OFFER = 8

private class IntroPage(val scene: IntroScene?, val title: Int, val text: Int)

private val introPages = listOf(
    IntroPage(IntroScene.Hello, R.string.intro_0_title, R.string.intro_0_text),
    IntroPage(IntroScene.Accounts, R.string.intro_1_title, R.string.intro_1_text),
    IntroPage(IntroScene.Records, R.string.intro_2_title, R.string.intro_2_text),
    IntroPage(IntroScene.Budget, R.string.intro_3_title, R.string.intro_3_text),
    IntroPage(IntroScene.Plans, R.string.intro_4_title, R.string.intro_4_text),
    IntroPage(IntroScene.Goals, R.string.intro_5_title, R.string.intro_5_text),
    IntroPage(IntroScene.Statistics, R.string.intro_6_title, R.string.intro_6_text),
    IntroPage(IntroScene.Privacy, R.string.intro_7_title, R.string.intro_7_text),
    // Предложение подписки: без картинки.
    IntroPage(null, R.string.plus_title, R.string.intro_8_text),
)

/**
 * Короткие приветственные страницы: показываются один раз, перед выбором валюты (на iPhone `IntroView`).
 * [start] — страница, с которой вернулись со следующего экрана; [onFinish] получает страницу, с которой ушли.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IntroScreen(start: Int? = null, onFinish: (Int) -> Unit) {
    var page by rememberSaveable { mutableIntStateOf(start ?: 0) }
    var forward by remember { mutableStateOf(true) }
    // Каждый финал предложения пускает волну по его названию.
    var wave by remember { mutableIntStateOf(0) }
    var bridge by remember { mutableStateOf<BridgeStage?>(null) }
    var crossing by remember { mutableStateOf<Job?>(null) }
    // Страница с кнопками уступает экран значку.
    var cleared by remember { mutableStateOf(false) }
    // Меняется, чтобы история предложения началась заново.
    var storyRun by remember { mutableIntStateOf(0) }
    var showingPrices by remember { mutableStateOf(false) }
    var offerIcon by remember { mutableStateOf<Rect?>(null) }
    var offerTitle by remember { mutableStateOf<Rect?>(null) }
    var origin by remember { mutableStateOf(Offset.Zero) }
    val reduce = rememberReduceMotion()
    val scope = rememberCoroutineScope()
    val c = HamyonTheme.colors
    val last = page == introPages.lastIndex

    fun endCrossing() {
        page = introPages.lastIndex
        bridge = null
        storyRun++
        cleared = false
    }

    // Страница уходит, выходит значок, берёт «Плюс» и садится в шапку предложения.
    fun cross() {
        crossing = scope.launch {
            bridge = BridgeStage.Empty
            cleared = true
            delay(260)
            // Раскладывается невидимо, чтобы значок знал, куда садиться.
            page = introPages.lastIndex
            if (reduce) {
                bridge = BridgeStage.Plus
                delay(1300)
                bridge = BridgeStage.Empty
                delay(250)
                endCrossing()
                return@launch
            }
            bridge = BridgeStage.Logo
            delay(850)
            bridge = BridgeStage.Plus
            delay(1250)
            storyRun++
            bridge = BridgeStage.Landing
            delay(500)
            cleared = false
            delay(600)
            // Настоящая шапка сменяет летевшую на том же месте.
            bridge = null
        }
    }

    // Нажатие во время перехода ведёт прямо к предложению.
    fun skipCrossing() {
        crossing?.cancel()
        endCrossing()
    }

    fun move(to: Int) {
        if (to < 0 || to > introPages.lastIndex || to == page || bridge != null) return
        forward = to > page
        if (to == introPages.lastIndex) cross() else page = to
    }

    BackHandler(enabled = bridge != null) { skipCrossing() }
    BackHandler(enabled = bridge == null && page > 0) { move(page - 1) }

    val shown by animateFloatAsState(
        if (cleared) 0f else 1f,
        tween(if (cleared) 250 else 450, easing = if (cleared) FastOutLinearInEasing else LinearOutSlowInEasing), label = "cleared",
    )
    val shrink by animateFloatAsState(if (cleared && !last && !reduce) 0.92f else 1f, tween(250), label = "shrink")

    AppBackground {
        Box(Modifier.fillMaxSize().onGloballyPositioned { origin = it.boundsInRoot().topLeft }) {
            Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing), contentAlignment = Alignment.TopCenter) {
                Box(Modifier.widthIn(max = 560.dp).fillMaxSize().graphicsLayer { alpha = shown }) {
                    Column(Modifier.fillMaxSize()) {
                        // На предложении пропускать нечего, и вся высота отдана истории.
                        if (!last) {
                            Box(Modifier.fillMaxWidth().heightIn(min = 44.dp), contentAlignment = Alignment.CenterEnd) {
                                // Пропускает рассказ, но не предложение.
                                Text(
                                    stringResource(R.string.intro_skip),
                                    Modifier.clickable(role = Role.Button) { move(introPages.lastIndex) }
                                        .heightIn(min = 44.dp).padding(horizontal = 24.dp, vertical = 12.dp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = HamyonType.Body, fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                        AnimatedContent(
                            page,
                            Modifier.weight(1f).fillMaxWidth()
                                .graphicsLayer { scaleX = shrink; scaleY = shrink }
                                .pointerInput(Unit) {
                                    var drag = 0f
                                    detectHorizontalDragGestures(
                                        onDragStart = { drag = 0f },
                                        onDragEnd = {
                                            if (drag < -40.dp.toPx()) move(page + 1) else if (drag > 40.dp.toPx()) move(page - 1)
                                        },
                                    ) { _, amount -> drag += amount }
                                },
                            transitionSpec = {
                                when {
                                    cleared -> EnterTransition.None togetherWith ExitTransition.None
                                    reduce -> fadeIn(tween(150)) togetherWith fadeOut(tween(150))
                                    else -> {
                                        val side = if (forward) 1 else -1
                                        val move = spring<androidx.compose.ui.unit.IntOffset>(dampingRatio = 0.86f, stiffness = 224f)
                                        (slideInHorizontally(move) { it * side } + fadeIn()) togetherWith
                                            (slideOutHorizontally(move) { -it * side } + fadeOut())
                                    }
                                }
                            },
                            label = "intro",
                        ) { index ->
                            val item = introPages[index]
                            val scene = item.scene
                            if (scene != null) ScenePage(item, scene) else OfferPage(
                                item, wave, storyRun, hidden = bridge != null, raised = cleared && !reduce,
                                onIcon = { offerIcon = it }, onTitle = { offerTitle = it }, onFinale = { wave++ },
                            )
                        }
                        // Предложение — не одна из приветственных страниц, точки у него нет.
                        if (!last) {
                            Row(
                                Modifier.fillMaxWidth().padding(bottom = 22.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            ) {
                                repeat(introPages.lastIndex) { i ->
                                    val on = i == page
                                    Box(
                                        Modifier.size(if (on) 20.dp else 7.dp, 7.dp).clip(CircleShape)
                                            .background(if (on) c.accent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)),
                                    )
                                }
                            }
                        }
                        if (last) {
                            Text(
                                stringResource(R.string.intro_prices),
                                Modifier.align(Alignment.CenterHorizontally).clickable(role = Role.Button) { showingPrices = true }
                                    .padding(horizontal = 16.dp).padding(top = 4.dp, bottom = 14.dp),
                                color = c.accent, fontSize = HamyonType.Body, fontWeight = FontWeight.SemiBold,
                            )
                        }
                        PrimaryButton(
                            stringResource(if (last) R.string.intro_continue_free else R.string.intro_next),
                            Modifier.padding(horizontal = 24.dp).padding(bottom = 12.dp),
                        ) { if (last) onFinish(page) else move(page + 1) }
                    }
                    if (page > 0) BackArrow { move(page - 1) }
                    // Здесь, на первой странице, место кнопки языка: `else LanguageMenu()`.
                }
            }
            bridge?.let { stage ->
                PlusBridge(
                    stage, offerIcon?.translate(-origin), offerTitle?.translate(-origin),
                    Modifier.clickable(remember { MutableInteractionSource() }, indication = null) { skipCrossing() },
                )
            }
        }
    }
    if (showingPrices) {
        ModalBottomSheet(
            onDismissRequest = { showingPrices = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = c.top, dragHandle = null,
        ) { PaywallContent(null, Modifier.fillMaxHeight(0.95f)) { showingPrices = false } }
    }
}

@Composable
private fun ScenePage(page: IntroPage, scene: IntroScene) {
    Column(
        Modifier.fillMaxSize().padding(bottom = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically),
    ) {
        // Текст всегда держит свою высоту: на маленьком экране уступает картинка.
        IntroSceneView(
            scene,
            Modifier.weight(1f, fill = false).heightIn(max = 440.dp).fillMaxSize().padding(start = 16.dp, end = 16.dp, top = 12.dp),
        )
        Column(
            Modifier.heightIn(min = 116.dp).padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                stringResource(page.title), Modifier.shrinkToFit(),
                fontSize = HamyonType.Screen, lineHeight = 38.sp, fontWeight = FontWeight.Bold, maxLines = 1,
            )
            Text(
                stringResource(page.text), fontSize = HamyonType.Body, lineHeight = 23.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
            )
        }
    }
}

/** Предложение подписки. История берёт оставшуюся высоту; на маленьком экране страница прокручивается. */
@Composable
private fun OfferPage(
    page: IntroPage,
    wave: Int,
    storyRun: Int,
    hidden: Boolean,
    raised: Boolean,
    onIcon: (Rect) -> Unit,
    onTitle: (Rect) -> Unit,
    onFinale: () -> Unit,
) {
    val lift by animateFloatAsState(if (raised) 70f else 0f, tween(450), label = "lift")
    BoxWithConstraints(Modifier.fillMaxSize()) {
        // Всё, кроме истории, и наименьшая история.
        val fits = maxHeight >= (170 * LocalDensity.current.fontScale).dp + PLUS_STORY_HEIGHT
        Column(
            (if (fits) Modifier.fillMaxSize() else Modifier.fillMaxWidth().verticalScroll(rememberScrollState()))
                .padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val density = LocalDensity.current
            Row(
                // Отступ слева, чтобы не задеть стрелку назад.
                Modifier.padding(start = 40.dp).graphicsLayer { alpha = if (hidden) 0f else 1f },
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                BrandIcon(48.dp, Modifier.onGloballyPositioned { onIcon(it.boundsInRoot()) })
                CompositionLocalProvider(LocalDensity provides Density(density.density, 1f)) {
                    PlusTitle(30f, wave, Modifier.onGloballyPositioned { onTitle(it.boundsInRoot()) })
                }
            }
            Text(stringResource(page.text), fontSize = HamyonType.Label, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            androidx.compose.runtime.key(storyRun) {
                PlusStory(
                    modifier = (if (fits) Modifier.weight(1f) else Modifier.height(PLUS_STORY_HEIGHT)).moved(y = { lift }),
                    onFinale = onFinale,
                )
            }
            Text(
                stringResource(R.string.intro_offer_note), Modifier.moved(y = { lift }),
                fontSize = HamyonType.Label, lineHeight = 17.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
            )
        }
    }
}

/** Шаг назад на первых экранах, где нет верхней панели. */
@Composable
internal fun BackArrow(action: () -> Unit) {
    val c = HamyonTheme.colors
    val label = stringResource(R.string.intro_back)
    Box(
        Modifier.padding(start = 16.dp, top = 4.dp).size(44.dp)
            .shadow(4.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.2f), spotColor = Color.Black.copy(alpha = 0.2f))
            .background(c.card, CircleShape)
            .border(1.dp, c.stroke, CircleShape)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = action)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { Icon(Glyphs.Left, contentDescription = null, tint = c.accent, modifier = Modifier.size(28.dp)) }
}
