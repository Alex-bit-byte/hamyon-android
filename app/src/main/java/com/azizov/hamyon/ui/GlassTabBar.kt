package com.azizov.hamyon.ui

import com.azizov.hamyon.ui.guide.guideMark
import com.azizov.hamyon.logic.GuideStep
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.graphics.Color
import com.azizov.hamyon.ui.components.fabSurface
import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onLongClick
import com.azizov.hamyon.R
import com.azizov.hamyon.ui.components.LocalBackdrop
import com.azizov.hamyon.ui.components.glass
import com.azizov.hamyon.ui.format.Glyphs
import com.azizov.hamyon.ui.theme.HamyonTheme
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import com.azizov.hamyon.ui.screens.shrinkToFit
import com.azizov.hamyon.ui.theme.HamyonType

/**
 * Прокрутка вниз убирает панель вкладок вместе с «+» за нижний край, прокрутка вверх возвращает.
 */
class BarCollapse(private val thresholdPx: Float) : NestedScrollConnection {
    var minimized by mutableStateOf(false)
    /** Под гидом панель стоит на месте. */
    var pinned = false
        set(value) {
            field = value
            if (value) minimized = false
        }
    private var travel = 0f

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (pinned) return Offset.Zero
        // Тянут вниз у самого верха списка — панель тоже возвращается.
        val dy = if (consumed.y != 0f) consumed.y else available.y.coerceAtLeast(0f)
        if (dy != 0f) {
            if ((dy > 0f) != (travel > 0f)) travel = 0f
            travel += dy
            if (travel < -thresholdPx) minimized = true
            if (travel > thresholdPx) minimized = false
        }
        return Offset.Zero
    }
}

/**
 * Плавающая панель вкладок в стиле Liquid Glass, как на iPhone: стеклянная таблетка и отдельная кнопка «+».
 * Выбранную вкладку отмечает стеклянная «капля»: при нажатии она приподнимается и увеличивается, её можно
 * тянуть пальцем по панели, а при отпускании она встаёт на ближайшую вкладку.
 */
@Composable
fun GlassTabBar(selectedIndex: Int, onSelect: (Int) -> Unit, onAdd: () -> Unit, quick: QuickMenuState, onQuick: (Int) -> Unit, collapse: BarCollapse) {
    val c = HamyonTheme.colors
    val tabs = Destination.entries
    val count = tabs.size
    val pill = RoundedCornerShape(32.dp)
    // «+» той же высоты, что панель: она зависит от размера шрифта, поэтому берётся с экрана.
    var barHeight by remember { mutableStateOf(0) }
    val folded by animateFloatAsState(if (collapse.minimized) 1f else 0f, spring(0.85f, 380f), label = "fold")
    Row(
        // Сдвиг на всю высоту с запасом под тень; касания уезжают вместе со слоем.
        Modifier.fillMaxWidth().graphicsLayer { translationY = size.height * 1.15f * folded }
            .navigationBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(Modifier.weight(1f).onSizeChanged { barHeight = it.height }.glass(pill, tint = c.bar).padding(4.dp)) {
            BoxWithConstraints {
                val density = LocalDensity.current
                val tabWidthPx = with(density) { maxWidth.toPx() } / count
                val scope = rememberCoroutineScope()
                val position = remember { Animatable(selectedIndex.toFloat()) }
                val press = remember { Animatable(0f) }
                var dragging by remember { mutableStateOf(false) }
                val currentSelected by rememberUpdatedState(selectedIndex)
                val currentOnSelect by rememberUpdatedState(onSelect)
                LaunchedEffect(selectedIndex) {
                    if (!dragging) position.animateTo(selectedIndex.toFloat(), spring(0.8f, 380f))
                }
                val shown = position.value.roundToInt().coerceIn(0, count - 1)
                val backdrop = LocalBackdrop.current
                val canGlass = backdrop != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

                Box(
                    Modifier.pointerInput(count, tabWidthPx) {
                        awaitEachGesture {
                            val down = awaitFirstDown()
                            dragging = true
                            val start = (down.position.x / tabWidthPx).toInt().coerceIn(0, count - 1)
                            scope.launch { press.animateTo(1f, spring(0.6f, 500f)) }
                            scope.launch { position.animateTo(start.toFloat(), spring(0.8f, 380f)) }
                            var moved = false
                            horizontalDrag(down.id) { change ->
                                moved = true
                                val x = change.position.x
                                scope.launch { position.snapTo((x / tabWidthPx - 0.5f).coerceIn(0f, count - 1f)) }
                                change.consume()
                            }
                            val target = if (moved) position.value.roundToInt().coerceIn(0, count - 1) else start
                            dragging = false
                            scope.launch { press.animateTo(0f, spring(0.7f, 400f)) }
                            // Экран меняем, когда капля почти доехала: тяжёлая смена экрана посреди движения даёт рывок.
                            scope.launch {
                                var fired = target == currentSelected
                                position.animateTo(target.toFloat(), spring(0.9f, 700f)) {
                                    if (!fired && kotlin.math.abs(value - target) < 0.2f) {
                                        fired = true
                                        currentOnSelect(target)
                                    }
                                }
                                if (!fired) currentOnSelect(target)
                            }
                        }
                    },
                ) {
                    // Капля под значками.
                    Box(Modifier.matchParentSize()) {
                        val dropWidth = with(density) { tabWidthPx.toDp() }
                        val dropShape = RoundedCornerShape(28.dp)
                        val place: androidx.compose.ui.graphics.GraphicsLayerScope.() -> Unit = {
                            translationX = position.value * tabWidthPx
                            val p = press.value
                            scaleX = 1f + 0.16f * p
                            scaleY = 1f + 0.12f * p
                        }
                        if (canGlass) {
                            Box(
                                Modifier.fillMaxHeight().width(dropWidth).drawBackdrop(
                                    backdrop = backdrop!!,
                                    shape = { dropShape },
                                    effects = {
                                        val p = press.value
                                        blur(6f.dp.toPx())
                                        lens(10f.dp.toPx() * p, 14f.dp.toPx() * p)
                                    },
                                    highlight = { Highlight.Default.copy(alpha = press.value) },
                                    shadow = { Shadow(alpha = press.value) },
                                    layerBlock = place,
                                    // В покое капля рисует только свой цвет: иначе сквозь неё виден нерасфокусированный экран.
                                    onDrawBackdrop = { drawBackdrop -> if (press.value > 0.05f) drawBackdrop() },
                                    onDrawSurface = { drawRect(c.soft.copy(alpha = 1f - 0.7f * press.value)) },
                                ),
                            )
                        } else {
                            Box(
                                Modifier.fillMaxHeight().width(dropWidth).graphicsLayer(place)
                                    .clip(dropShape).background(c.soft),
                            )
                        }
                    }
                    Row {
                        tabs.forEachIndexed { index, destination ->
                            val selected = index == shown
                            val tint = if (selected) c.accent else MaterialTheme.colorScheme.onSurface
                            Column(
                                Modifier
                                    .weight(1f)
                                    .then(destination.guideStep?.let { Modifier.guideMark(it) } ?: Modifier)
                                    .semantics(mergeDescendants = true) {
                                        role = Role.Tab
                                        this.selected = index == selectedIndex
                                        onClick { onSelect(index); true }
                                    }
                                    .padding(vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Icon(destination.icon, contentDescription = null, tint = tint)
                                Text(
                                    stringResource(destination.title), fontSize = HamyonType.Caption, lineHeight = 14.sp, maxLines = 1, color = tint,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    // Крупный шрифт на узком экране: подпись сжимается, а не обрезается.
                                    modifier = Modifier.shrinkToFit(),
                                )
                            }
                        }
                    }
                }
            }
        }
        AddButton(onAdd, quick, onQuick, with(LocalDensity.current) { if (barHeight > 0) barHeight.toDp() else 58.dp })
    }
}

/** Насколько увести палец от точки касания, чтобы меню открылось без ожидания: больше случайного дрожания. */
private val SwipeToMenu = 12.dp

/**
 * «+»: нажатие открывает новую запись, удержание или свайп от кнопки — быстрый доступ. Не отпуская палец, его ведут
 * на нужную кнопку; меню живёт, пока палец на экране. С TalkBack оно остаётся открытым и кнопки нажимаются касанием.
 */
@Composable
private fun AddButton(onAdd: () -> Unit, quick: QuickMenuState, onQuick: (Int) -> Unit, size: Dp) {
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (pressed) 1.18f else 1f, spring(0.55f, 500f), label = "plus")
    val add by rememberUpdatedState(onAdd)
    val run by rememberUpdatedState(onQuick)
    val haptic = LocalHapticFeedback.current
    var topLeft by remember { mutableStateOf(Offset.Zero) }
    val label = stringResource(R.string.new_record)
    val menuLabel = stringResource(R.string.quick_access)

    fun open() {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        quick.open = true
    }

    Box(
        Modifier
            .size(size)
            .guideMark(GuideStep.Hold)
            .onGloballyPositioned {
                topLeft = it.positionInRoot()
                quick.anchor = topLeft + Offset(it.size.width / 2f, it.size.height / 2f)
                quick.buttonSize = it.size.height
            }
            .semantics(mergeDescendants = true) {
                role = Role.Button
                contentDescription = label
                onClick { add(); true }
                onLongClick(menuLabel) { open(); true }
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    pressed = true
                    // true — отпустили сразу, false — жест забрали или повели пальцем, null — держат на месте.
                    var swiped: PointerInputChange? = null
                    val tapped = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                        while (true) {
                            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                            if (change.isConsumed) break
                            if (!change.pressed) {
                                change.consume()
                                return@withTimeoutOrNull true
                            }
                            if ((change.position - down.position).getDistance() > SwipeToMenu.toPx()) {
                                swiped = change
                                break
                            }
                        }
                        false
                    }
                    // Пока гид даёт попробовать удержание, нажатие записи не открывает.
                    if (tapped == true && !quick.practice) add()
                    // Меню открывается и после удержания, и сразу, как только палец повели от «+».
                    if (tapped == null || swiped != null) {
                        open()
                        var first = swiped
                        while (true) {
                            val change = first ?: awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                            first = null
                            change.consume()
                            val hit = quickHit(quick.anchor, topLeft + change.position)
                            if (hit != quick.hovered) {
                                if (hit != null) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                quick.hovered = hit
                            }
                            if (!change.pressed) break
                        }
                        val hit = quick.hovered
                        quick.close()
                        hit?.let(run)
                    }
                    pressed = false
                }
            }
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .fabSurface(),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Glyphs.Plus, contentDescription = null, tint = Color.White, modifier = Modifier.size(30.dp))
    }
}

/** Шаг гида, который ведёт на эту вкладку. */
private val Destination.guideStep: GuideStep?
    get() = when (this) {
        Destination.Home -> null
        Destination.Records -> GuideStep.ToRecords
        Destination.Statistics -> GuideStep.ToStatistics
        Destination.Plans -> GuideStep.ToPlans
    }
