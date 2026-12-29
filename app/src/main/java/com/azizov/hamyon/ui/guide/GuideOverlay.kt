package com.azizov.hamyon.ui.guide

import android.view.accessibility.AccessibilityManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateRectAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.azizov.hamyon.R
import com.azizov.hamyon.logic.AccountKind
import com.azizov.hamyon.logic.DashboardWidget
import com.azizov.hamyon.logic.GuidePlace
import com.azizov.hamyon.logic.GuideStep
import com.azizov.hamyon.logic.GuideTour
import com.azizov.hamyon.logic.HomeChart
import com.azizov.hamyon.logic.sortedAccounts
import com.azizov.hamyon.ui.Destination
import com.azizov.hamyon.ui.LocalContainer
import com.azizov.hamyon.ui.LocalNavigator
import com.azizov.hamyon.ui.QuickMenuState
import com.azizov.hamyon.ui.bookState
import com.azizov.hamyon.ui.components.PrimaryButton
import com.azizov.hamyon.ui.screens.rememberReduceMotion
import com.azizov.hamyon.ui.settingsState
import com.azizov.hamyon.ui.theme.HamyonShape
import com.azizov.hamyon.ui.theme.HamyonTheme
import com.azizov.hamyon.ui.theme.HamyonType
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

/** Известный экран на виду по маршруту; null, пока открыто что-то другое (форма, раздел, настройки). */
@Composable
private fun guidePlace(route: String?): GuidePlace? {
    val state by LocalContainer.current.guide.state.collectAsStateWithLifecycle()
    val places = when (route) {
        Destination.Home.route -> listOf(GuidePlace.Home)
        Destination.Records.route -> listOf(GuidePlace.Records)
        Destination.Statistics.route -> listOf(GuidePlace.Statistics)
        // Открытое внутри идёт первым.
        Destination.Plans.route, "plans/budgets" -> listOf(GuidePlace.Budgets, GuidePlace.Plans)
        else -> emptyList()
    }
    return places.firstOrNull { it in state.places }
}

/** Шаг, который сейчас нарисован поверх экрана. Пока пользователь в другом месте, гид спрятан. */
@Composable
fun guideShown(route: String?): GuideStep? {
    val step = guideStep() ?: return null
    return step.takeIf { guidePlace(route) == it.place }
}

/**
 * Гид первого запуска поверх главных экранов, как `GuideTourOverlay` на iPhone. Ставится последним слоем над
 * вкладками и панелью (и вне условия «открыта вкладка»): сам следит за маршрутом [route] и начинает части.
 * Пока открыто меню «+», прячется: быстрые кнопки выходят на то же место.
 */
@Composable
fun GuideOverlay(route: String?, quick: QuickMenuState, onSelectTab: (Destination) -> Unit) {
    val container = LocalContainer.current
    val guide = container.guide
    val navigator = LocalNavigator.current
    val state by guide.state.collectAsStateWithLifecycle()
    val book by bookState()
    val settings by settingsState()
    val locked by container.locked.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val reduceMotion = rememberReduceMotion()
    val menuOpen = quick.open

    val step = state.step
    val screen = guidePlace(route)
    val accounts = remember(book) { book.sortedAccounts() }
    val single = accounts.size == 1
    val charts = HomeChart.parse(settings.homeCharts).count { container.entitlements.allows(it) }

    // Что-то открыто поверх главного экрана: замок, меню, нижняя шторка или диалог (у них своё окно).
    val covered by rememberUpdatedState((locked && settings.requireUnlock) || menuOpen || !LocalWindowInfo.current.isWindowFocused)
    val skipped by rememberUpdatedState {
        guideSkipped(
            cashUntouched = book.records.isEmpty() && book.accounts.firstOrNull()?.initialBalance == 0L,
            singleAccount = single,
            pending = guide.state.value.pending,
            turnsCharts = DashboardWidget.BalanceTrend in book.widgets && charts >= 2,
            screenReader = context.getSystemService(AccessibilityManager::class.java)?.isTouchExplorationEnabled == true,
        )
    }

    // Часть, что начнётся на видимом экране.
    val waiting: GuideTour? = GuideTour.entries.firstOrNull { it.place == screen && it in state.pending && step?.tour != it }
    LaunchedEffect(waiting) {
        val tour = waiting ?: return@LaunchedEffect
        delay(if (guide.hurried) 600L else tour.delaySeconds * 1000L)
        // Не поверх открытой формы или замка.
        while (covered) delay(500)
        GuideMarks.clear()
        guide.start(tour, skipped())
    }
    // Ещё раз, когда свёрнутая панель вкладок доедет на место.
    LaunchedEffect(step) {
        if (step == null) return@LaunchedEffect
        delay(600)
        GuideMarks.refresh()
    }

    // Форма, открытая жестом «вниз», закрыта — дальше.
    var pulled by rememberSaveable { mutableStateOf(false) }
    // Счёт, заведённый из гида: сколько их было до формы, -1 — форма не открывалась.
    var accountsBefore by rememberSaveable { mutableIntStateOf(-1) }
    LaunchedEffect(route) {
        val onTab = Destination.entries.any { it.route == route }
        if (route?.startsWith("record?") == true && guide.step == GuideStep.Pull) pulled = true
        if (!onTab) return@LaunchedEffect
        if (pulled) {
            pulled = false
            if (guide.step == GuideStep.Pull) guide.next()
        }
        if (accountsBefore >= 0) {
            if (container.store.current.sortedAccounts().size > accountsBefore && guide.step == GuideStep.Account) guide.next()
            accountsBefore = -1
        }
    }

    // Проба удержания «+»: меню открылось и закрылось, ничего не открывая.
    var held by remember { mutableStateOf(false) }
    var menuWasOpen by remember { mutableStateOf(false) }
    val visible = step != null && screen == step.place
    DisposableEffect(visible && step == GuideStep.Hold) {
        quick.practice = visible && step == GuideStep.Hold
        onDispose { quick.practice = false }
    }
    LaunchedEffect(step) { held = false }
    LaunchedEffect(menuOpen) {
        if (menuWasOpen && !menuOpen && guide.step == GuideStep.Hold) held = true
        menuWasOpen = menuOpen
    }

    var enteringBalance by rememberSaveable { mutableStateOf(false) }
    var balanceSaved by remember { mutableStateOf(false) }

    fun act(on: GuideStep) {
        when (on) {
            GuideStep.Account -> {
                accountsBefore = accounts.size
                navigator.openRoute("accountForm?id=")
            }
            GuideStep.Balance -> enteringBalance = true
            GuideStep.ToRecords -> { guide.next(); onSelectTab(Destination.Records) }
            GuideStep.ToStatistics -> { guide.next(); onSelectTab(Destination.Statistics) }
            GuideStep.ToPlans -> { guide.next(); onSelectTab(Destination.Plans) }
            GuideStep.OpenBudgets -> { guide.next(); navigator.openRoute("plans/budgets") }
            else -> guide.next()
        }
    }

    // Пока слой гаснет, на нём остаётся последний шаг.
    var last by remember { mutableStateOf<GuideStep?>(null) }
    if (visible) last = step
    val fade: FiniteAnimationSpec<Float> = if (reduceMotion) tween(150) else spring(dampingRatio = 0.9f, stiffness = 195f)
    AnimatedVisibility(
        visible && !menuOpen,
        enter = fadeIn(fade),
        // Гаснет быстро: пока виден, он перехватывал бы нажатия.
        exit = fadeOut(tween(150)),
    ) {
        val shown = last ?: return@AnimatedVisibility
        GuideLayer(
            step = shown,
            singleAccount = single,
            // Гаснущий слой нажатий не берёт.
            blocking = visible && !menuOpen,
            fade = fade,
            reduceMotion = reduceMotion,
            onHole = { act(shown) },
        ) { at ->
            val steps = guide.state.value.steps
            GuideCard(
                title = guideTitle(at, single, held),
                counter = stringResource(R.string.guide_step_of, steps.indexOf(at) + 1, steps.size),
                account = if (at == GuideStep.Cash && single) accounts.firstOrNull()?.name else null,
                text = guideText(at, single, accounts.firstOrNull()?.kind == AccountKind.Cash, held),
                button = guideButton(at, isLast = at == steps.lastOrNull()),
                later = at == GuideStep.Account || at == GuideStep.Balance,
                onAct = { act(at) },
                onLater = { guide.next() },
                onSkip = { guide.skipAll() },
            )
        }
    }

    if (enteringBalance) {
        GuideBalance(
            onSaved = { balanceSaved = true },
            onDismiss = {
                enteringBalance = false
                if (balanceSaved) {
                    balanceSaved = false
                    if (guide.step == GuideStep.Balance) guide.next()
                }
            },
        )
    }
}

/** Затемнение с окном, рамка, рука, нажатия и место карточки. */
@Composable
private fun GuideLayer(
    step: GuideStep,
    singleAccount: Boolean,
    blocking: Boolean,
    fade: FiniteAnimationSpec<Float>,
    reduceMotion: Boolean,
    onHole: () -> Unit,
    card: @Composable (GuideStep) -> Unit,
) {
    val dp = LocalDensity.current.density
    var origin by remember { mutableStateOf(Offset.Zero) }
    var size by remember { mutableStateOf(Offset.Zero) }
    Box(
        Modifier.fillMaxSize()
            .onSizeChanged { size = Offset(it.width.toFloat(), it.height.toFloat()) }
            .onGloballyPositioned { origin = it.positionInRoot() },
    ) {
        if (size == Offset.Zero) return@Box
        val height = size.y / dp
        fun holeOf(at: GuideStep): Rect? {
            val frames = GuideMarks.frames.mapValues { (_, r) ->
                Rect((r.left - origin.x) / dp, (r.top - origin.y) / dp, (r.right - origin.x) / dp, (r.bottom - origin.y) / dp)
            }
            return guideHole(at, frames, singleAccount, height)
        }
        val hole = holeOf(step)
        val radius = guideRadius(step)

        GuideShade(hole, radius, dim = if (step.pulling) 0.5f else 0.62f)
        if (hole != null) GuideRing(hole, radius, reduceMotion)
        if (blocking && !step.pulling) GuideBlockers(hole, step, onHole)
        if (step.pulling) GuideHand(Modifier.align(Alignment.TopCenter).offset { IntOffset(0, (size.y * 0.3f).roundToInt()) }, reduceMotion)

        val navigation = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding().value
        val status = WindowInsets.statusBars.asPaddingValues().calculateTopPadding().value
        AnimatedContent(
            step,
            Modifier.fillMaxSize(),
            transitionSpec = { fadeIn(fade) togetherWith fadeOut(fade) },
            label = "guideCard",
        ) { at ->
            val window = holeOf(at)
            var measured by remember { mutableFloatStateOf(0f) }
            val side = guideCardSide(at, window, height, maxOf(GUIDE_MIN_ROOM, measured + 26f))
            val top = if (side == GuideCardSide.Below && window != null) window.bottom + 18 else status + 8
            val bottom = when {
                side == GuideCardSide.Low -> maxOf(40f, navigation + 8)
                side == GuideCardSide.Above && window != null -> maxOf(0f, height - window.top) + 18
                else -> navigation + 8
            }
            Box(
                Modifier.fillMaxSize().padding(start = 20.dp, end = 20.dp, top = maxOf(0f, top).dp, bottom = bottom.dp),
                contentAlignment = when (side) {
                    GuideCardSide.Center -> Alignment.Center
                    GuideCardSide.Below -> Alignment.TopCenter
                    else -> Alignment.BottomCenter
                },
            ) {
                Box(Modifier.onSizeChanged { measured = it.height / dp }) { card(at) }
            }
        }
    }
}

/**
 * Под затемнением ничего не нажимается, а нажатие в окно выполняет шаг. Четыре полосы вокруг окна, а не один
 * слой: в окне удержания «+» и карусели жесты должны дойти до самого экрана.
 */
@Composable
private fun GuideBlockers(hole: Rect?, step: GuideStep, onHole: () -> Unit) {
    // Заведомо больше любого экрана: лишнее обрезается краем.
    val far = 4000f
    if (hole == null) {
        GuideBlock(Rect(0f, 0f, far, far))
        return
    }
    val top = maxOf(0f, hole.top)
    val left = maxOf(0f, hole.left)
    GuideBlock(Rect(0f, 0f, far, top))
    GuideBlock(Rect(0f, hole.bottom, far, far))
    GuideBlock(Rect(0f, top, left, hole.bottom))
    GuideBlock(Rect(hole.right, top, far, hole.bottom))
    if (!step.passesThrough) GuideBlock(Rect(left, top, hole.right, hole.bottom), onHole)
}

@Composable
private fun GuideBlock(area: Rect, onTap: (() -> Unit)? = null) {
    if (area.width <= 0f || area.height <= 0f) return
    val tap by rememberUpdatedState(onTap)
    Box(
        Modifier.offset(area.left.dp, area.top.dp).size(area.width.dp, area.height.dp)
            .pointerInput(Unit) { detectTapGestures { tap?.invoke() } }
            .clearAndSetSemantics { },
    )
}

private fun DrawScope.rounded(hole: Rect, radius: Float, by: Float = 0f): RoundRect {
    val rect = Rect(hole.left * density, hole.top * density, hole.right * density, hole.bottom * density).inflate(by * density)
    val corner = (minOf(radius, hole.height / 2) + by) * density
    return RoundRect(rect, CornerRadius(maxOf(0f, corner)))
}

/** Затемнение с вырезанным окном. */
@Composable
private fun GuideShade(hole: Rect?, radius: Float, dim: Float) {
    Canvas(Modifier.fillMaxSize()) {
        val path = Path().apply {
            fillType = PathFillType.EvenOdd
            addRect(Rect(Offset.Zero, size))
            if (hole != null) addRoundRect(rounded(hole, radius))
        }
        drawPath(path, Color.Black.copy(alpha = dim))
    }
}

/** Обводка окна, мягко «дышащая». */
@Composable
private fun GuideRing(hole: Rect, radius: Float, reduceMotion: Boolean) {
    val at by animateRectAsState(hole, if (reduceMotion) tween(0) else spring(0.9f, 195f, Rect(0.5f, 0.5f, 0.5f, 0.5f)), label = "ring")
    val wave = if (reduceMotion) {
        remember { mutableFloatStateOf(1f) }
    } else {
        rememberInfiniteTransition(label = "breath").animateFloat(
            0f, 1f, infiniteRepeatable(tween(1300, easing = CubicBezierEasing(0f, 0f, 0.58f, 1f)), RepeatMode.Restart), label = "wave",
        )
    }
    Canvas(Modifier.fillMaxSize()) {
        fun outline(by: Float, width: Float, alpha: Float) = drawPath(
            Path().apply { addRoundRect(rounded(at, radius, by)) },
            Color.White.copy(alpha = alpha), style = Stroke(width * density),
        )
        // Волна расходится наружу на 10 и гаснет; сама рамка лежит внутри окна.
        outline(10f * wave.value, 3f, 0.6f * (1 - wave.value))
        outline(-1.25f, 2.5f, 1f)
    }
}

/** Палец тянет экран вниз, раз за разом. */
@Composable
private fun GuideHand(modifier: Modifier, reduceMotion: Boolean) {
    val progress = if (reduceMotion) {
        null
    } else {
        rememberInfiniteTransition(label = "hand").animateFloat(
            0f, 1f, infiniteRepeatable(tween(1200, easing = FastOutSlowInEasing), RepeatMode.Restart), label = "pull",
        )
    }
    Box(
        // `offset` ставит верх на 30 % высоты, а нужен там центр.
        modifier.graphicsLayer {
            translationY = -size.height / 2
            val t = progress?.value
            if (t != null) {
                translationY += (-50f + 110f * t) * density
                alpha = 1f - 0.75f * t
            }
        }.clearAndSetSemantics { },
    ) {
        GuideHandShape(Color.Black.copy(alpha = 0.35f), Modifier.offset(y = 2.dp).blur(8.dp, BlurredEdgeTreatment.Unbounded))
        GuideHandShape(Color.White, Modifier)
    }
}

@Composable
private fun GuideHandShape(tint: Color, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(Icons.Rounded.TouchApp, contentDescription = null, tint = tint, modifier = Modifier.size(56.dp))
        Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = tint, modifier = Modifier.size(48.dp))
    }
}

@Composable
private fun GuideCard(
    title: String,
    counter: String,
    account: String?,
    text: String,
    button: String,
    later: Boolean,
    onAct: () -> Unit,
    onLater: () -> Unit,
    onSkip: () -> Unit,
) {
    val c = HamyonTheme.colors
    Column(
        Modifier.widthIn(max = 440.dp).fillMaxWidth()
            .clip(HamyonShape.L)
            .background(c.card)
            // Нажатие по самой карточке не проваливается в окно под ней.
            .pointerInput(Unit) { detectTapGestures { } }
            .semantics {
                isTraversalGroup = true
                traversalIndex = -1f
                paneTitle = title
            }
            // При крупном шрифте на низком экране карточка прокручивается, а не обрезается.
            .verticalScroll(rememberScrollState())
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(counter, Modifier.weight(1f), color = c.accent, fontSize = HamyonType.Label, fontWeight = FontWeight.SemiBold)
            GuideLink(stringResource(R.string.guide_skip), Modifier.heightIn(min = 32.dp), c.note, HamyonType.Label, onSkip)
        }
        Text(title, Modifier.semantics { heading() }, fontSize = HamyonType.Title, fontWeight = FontWeight.Bold)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (account != null) Text(account, color = c.accent, fontSize = HamyonType.Screen, fontWeight = FontWeight.Bold)
            Text(text, color = c.note, fontSize = HamyonType.Body)
        }
        PrimaryButton(button, Modifier.padding(top = 4.dp), onClick = onAct)
        if (later) {
            GuideLink(stringResource(R.string.guide_later), Modifier.fillMaxWidth().heightIn(min = 36.dp), c.accent, HamyonType.Body, onLater)
        }
    }
}

/** Текстовая кнопка без подложки. */
@Composable
private fun GuideLink(title: String, modifier: Modifier, color: Color, size: TextUnit, onClick: () -> Unit) {
    Box(
        modifier.clickable(remember { MutableInteractionSource() }, indication = null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(title, color = color, fontSize = size, fontWeight = FontWeight.SemiBold) }
}

@Composable
private fun guideTitle(step: GuideStep, single: Boolean, held: Boolean): String = stringResource(
    when (step) {
        GuideStep.Cash -> if (single) R.string.guide_title_cash_single else R.string.guide_title_cash
        GuideStep.Account -> R.string.guide_title_account
        GuideStep.Balance -> R.string.guide_title_balance
        GuideStep.Carousel -> R.string.guide_title_carousel
        GuideStep.Pull -> R.string.guide_title_pull
        GuideStep.Hold -> if (held) R.string.guide_title_hold_done else R.string.guide_title_hold
        GuideStep.Setup -> R.string.guide_title_setup
        GuideStep.ToRecords -> R.string.guide_title_to_records
        GuideStep.ToStatistics -> R.string.guide_title_to_statistics
        GuideStep.ToPlans -> R.string.guide_title_to_plans
        GuideStep.Calendar -> R.string.guide_title_calendar
        GuideStep.Days -> R.string.guide_title_days
        GuideStep.BalancePage -> R.string.stats_balance
        GuideStep.SpendingPage -> R.string.stats_spending
        GuideStep.FlowPage -> R.string.stats_overview
        GuideStep.ReportPage -> R.string.stats_report
        GuideStep.Period -> R.string.guide_title_period
        GuideStep.Sections -> R.string.guide_title_sections
        GuideStep.OpenBudgets -> R.string.guide_title_open_budgets
        GuideStep.SectionPull -> R.string.guide_title_section_pull
    },
)

/** По одной строке: гид читают на ходу. */
@Composable
private fun guideText(step: GuideStep, single: Boolean, cash: Boolean, held: Boolean): String = stringResource(
    when (step) {
        GuideStep.Cash -> when {
            !single -> R.string.guide_text_cash
            cash -> R.string.guide_text_cash_in_hand
            else -> R.string.guide_text_cash_balance
        }
        GuideStep.Account -> R.string.guide_text_account
        GuideStep.Balance -> R.string.guide_text_balance
        GuideStep.Carousel -> R.string.guide_text_carousel
        GuideStep.Pull -> R.string.guide_text_pull
        GuideStep.Hold -> if (held) R.string.guide_text_hold_done else R.string.guide_text_hold
        GuideStep.Setup -> R.string.guide_text_setup
        GuideStep.ToRecords -> R.string.guide_text_to_records
        GuideStep.ToStatistics -> R.string.guide_text_to_statistics
        GuideStep.ToPlans -> R.string.guide_text_to_plans
        GuideStep.Calendar -> R.string.guide_text_calendar
        GuideStep.Days -> R.string.guide_text_days
        GuideStep.BalancePage -> R.string.guide_text_balance_page
        GuideStep.SpendingPage -> R.string.guide_text_spending_page
        GuideStep.FlowPage -> R.string.guide_text_flow_page
        GuideStep.ReportPage -> R.string.guide_text_report_page
        GuideStep.Period -> R.string.guide_text_period
        GuideStep.Sections -> R.string.guide_text_sections
        GuideStep.OpenBudgets -> R.string.guide_text_open_budgets
        GuideStep.SectionPull -> R.string.guide_text_section_pull
    },
)

@Composable
private fun guideButton(step: GuideStep, isLast: Boolean): String = stringResource(
    when (step) {
        GuideStep.Account -> R.string.guide_create_account
        GuideStep.Balance -> R.string.guide_set_balance
        GuideStep.ToRecords, GuideStep.ToStatistics, GuideStep.ToPlans, GuideStep.OpenBudgets -> R.string.guide_open
        GuideStep.Calendar -> R.string.guide_show
        else -> if (isLast) R.string.guide_got_it else R.string.guide_next
    },
)
