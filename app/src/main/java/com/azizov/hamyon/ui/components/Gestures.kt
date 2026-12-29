package com.azizov.hamyon.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.azizov.hamyon.ui.format.Glyphs
import com.azizov.hamyon.ui.theme.HamyonTheme
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import com.azizov.hamyon.ui.theme.HamyonType

// MARK: Свайп по строке, как swipeActions на iPhone

class SwipeAction(val label: String, val icon: ImageVector, val color: Color, val onClick: () -> Unit)

/**
 * Строка со свайпами: влево открываются действия справа (`trailing`), вправо — слева (`leading`).
 * Действие выполняется нажатием; полный свайп выполняет первое действие стороны (если `fullSwipe`).
 */
@Composable
fun SwipeActionRow(
    modifier: Modifier = Modifier,
    leading: List<SwipeAction> = emptyList(),
    trailing: List<SwipeAction> = emptyList(),
    fullSwipe: Boolean = true,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val buttonWidth = with(density) { 76.dp.toPx() }
    val leadingWidth = buttonWidth * leading.size
    val trailingWidth = buttonWidth * trailing.size
    val offset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    var passed by remember { mutableStateOf(false) }
    val card = HamyonTheme.colors.card

    fun close() = scope.launch { offset.animateTo(0f, spring(stiffness = Spring.StiffnessMedium)) }

    Box(modifier) {
        // Действия лежат под строкой и открываются, когда она сдвигается.
        Row(Modifier.matchParentSize()) {
            Row(Modifier.fillMaxHeight()) {
                leading.forEach { ActionButton(it, buttonWidth) { close(); it.onClick() } }
            }
            Box(Modifier.weight(1f))
            Row(Modifier.fillMaxHeight()) {
                trailing.forEach { ActionButton(it, buttonWidth) { close(); it.onClick() } }
            }
        }
        Box(
            Modifier
                .offset { IntOffset(offset.value.roundToInt(), 0) }
                .background(card)
                .draggable(
                    orientation = Orientation.Horizontal,
                    state = rememberDraggableState { delta ->
                        val next = (offset.value + delta).coerceIn(-trailingWidth * 1.8f, leadingWidth * 1.8f)
                        val limit = if (next < 0 && trailing.isEmpty() || next > 0 && leading.isEmpty()) 0f else next
                        scope.launch { offset.snapTo(limit) }
                        val over = fullSwipe && (limit < -trailingWidth * 1.5f && trailing.isNotEmpty() || limit > leadingWidth * 1.5f && leading.isNotEmpty())
                        if (over && !passed) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        passed = over
                    },
                    onDragStopped = {
                        val v = offset.value
                        when {
                            fullSwipe && v < -trailingWidth * 1.5f && trailing.isNotEmpty() -> { close(); trailing.first().onClick() }
                            fullSwipe && v > leadingWidth * 1.5f && leading.isNotEmpty() -> { close(); leading.first().onClick() }
                            v < -trailingWidth * 0.4f && trailing.isNotEmpty() -> offset.animateTo(-trailingWidth, spring())
                            v > leadingWidth * 0.4f && leading.isNotEmpty() -> offset.animateTo(leadingWidth, spring())
                            else -> offset.animateTo(0f, spring())
                        }
                        passed = false
                    },
                ),
        ) { content() }
    }
}

@Composable
private fun ActionButton(action: SwipeAction, width: Float, onClick: () -> Unit) {
    val w = with(LocalDensity.current) { width.toDp() }
    Column(
        Modifier.width(w).fillMaxHeight().background(action.color).clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        Icon(action.icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
        Text(action.label, color = Color.White, fontSize = HamyonType.Caption, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

// MARK: «Потянуть вниз, чтобы добавить»

/**
 * Потянуть экран вниз за порог и отпустить — выполняется `onAdd` (новая запись, бюджет, цель…), как кнопка «+».
 * Рисует круглый значок со стрелкой, который становится плюсом, когда порог пройден.
 */
@Composable
fun PullToAdd(
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onAdd: () -> Unit,
    /** Насколько экран оттянут, в пикселях: для тех, кто растягивает шапку и сдвигает содержимое вслед за пальцем. */
    pullState: androidx.compose.runtime.MutableFloatState? = null,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    // Порог выше прежнего: случайная прокрутка к началу списка форму не открывает.
    val threshold = with(density) { 120.dp.toPx() }
    val haptic = LocalHapticFeedback.current
    val own = remember { mutableFloatStateOf(0f) }
    var pull by (pullState ?: own)
    val scope = rememberCoroutineScope()
    var settling by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    var armed by remember { mutableStateOf(false) }
    val currentAdd by androidx.compose.runtime.rememberUpdatedState(onAdd)
    // Жест засчитывается, только если он начался у самого верха: пока палец двигал список, жест не считается.
    var listMoved by remember { mutableStateOf(false) }
    var lastFired by remember { mutableStateOf(0L) }

    fun endGesture() {
        val fire = armed && !listMoved
        // Отпущенный экран возвращается пружиной, а не прыжком.
        if (pull > 0f) settling = scope.launch {
            androidx.compose.animation.core.animate(pull, 0f, animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) { value, _ -> pull = value }
        }
        armed = false
        listMoved = false
        val now = System.currentTimeMillis()
        // Не чаще раза в 1,5 секунды: форма не должна открываться несколько раз подряд.
        if (fire && now - lastFired > 1500) {
            lastFired = now
            currentAdd()
        }
    }

    val connection = remember(enabled) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                // Пока тянем вниз, обратное движение сначала возвращает «пружину».
                if (enabled && pull > 0f && available.y < 0f) {
                    val used = maxOf(available.y, -pull)
                    pull += used
                    armed = pull >= threshold
                    return Offset(0f, used)
                }
                return Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                // Считаем только движение пальцем; инерция прокрутки жест не портит.
                if (consumed.y != 0f && source == NestedScrollSource.UserInput) listMoved = true
                if (enabled && !listMoved && source == NestedScrollSource.UserInput && available.y > 0f) {
                    settling?.cancel()
                    pull += available.y * 0.5f
                    val now = pull >= threshold
                    if (now && !armed) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    armed = now
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                endGesture()
                return Velocity.Zero
            }

            // Инерция закончилась: следующий жест начинается с чистого листа.
            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                listMoved = false
                return Velocity.Zero
            }
        }
    }
    Box(modifier.nestedScroll(connection)) {
        // Без своего эффекта края (растяжения) движение вниз у верха списка доходит до жеста.
        androidx.compose.runtime.CompositionLocalProvider(androidx.compose.foundation.LocalOverscrollFactory provides null) { content() }
        if (pull > 0f) {
            val progress = (pull / threshold).coerceIn(0f, 1f)
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 8.dp)
                    .scale(if (armed) 1.12f else 0.6f + 0.4f * progress)
                    .graphicsLayer { alpha = minOf(1f, pull / (threshold * 0.6f)) }
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(HamyonTheme.colors.card),
                contentAlignment = Alignment.Center,
            ) {
                Icon(if (armed) Glyphs.Plus else Glyphs.ArrowDown, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

// MARK: Перестановка долгим нажатием и перетаскиванием

/**
 * Перестановка элементов: удержать и перетащить, как значок на рабочем столе. Элемент под пальцем
 * встаёт на место того, над которым он проходит (как `DropDelegate` на iPhone); порядок сообщается в `onMoved`.
 */
class ReorderState<T : Any>(initial: List<T>, private val onMoved: (List<T>) -> Unit) {
    var items by mutableStateOf(initial)
    private val bounds = HashMap<T, Rect>()
    var dragged by mutableStateOf<T?>(null)
        private set
    private var grab = Offset.Zero
    private var pointer by mutableStateOf(Offset.Zero)

    fun sync(list: List<T>) {
        if (dragged == null && list != items) items = list
    }

    fun position(key: T, rect: Rect) { bounds[key] = rect }

    fun start(key: T, grabbed: Offset) {
        dragged = key
        grab = grabbed
        pointer = (bounds[key]?.topLeft ?: Offset.Zero) + grabbed
    }

    /** Палец сдвинулся на `delta`: позиция внутри сдвигаемого слоя не меняется, поэтому копим сдвиги. */
    fun drag(key: T, delta: Offset) {
        pointer += delta
        val target = items.firstOrNull { it != key && bounds[it]?.contains(pointer) == true } ?: return
        val from = items.indexOf(key)
        val to = items.indexOf(target)
        if (from < 0 || to < 0) return
        items = items.toMutableList().also { it.add(to, it.removeAt(from)) }
    }

    fun end() {
        if (dragged != null) onMoved(items)
        dragged = null
    }

    /** На сколько сдвинуть перетаскиваемый элемент, чтобы он шёл за пальцем. */
    fun offsetOf(key: T): Offset {
        if (dragged != key) return Offset.Zero
        val origin = bounds[key]?.topLeft ?: return Offset.Zero
        return pointer - grab - origin
    }
}

@Composable
fun <T : Any> rememberReorderState(list: List<T>, onMoved: (List<T>) -> Unit): ReorderState<T> {
    val state = remember { ReorderState(list, onMoved) }
    state.sync(list)
    return state
}

fun <T : Any> Modifier.reorderable(state: ReorderState<T>, key: T): Modifier = this
    .onGloballyPositioned { state.position(key, it.boundsInRoot()) }
    .zIndex(if (state.dragged == key) 1f else 0f)
    .graphicsLayer {
        val o = state.offsetOf(key)
        translationX = o.x
        translationY = o.y
        if (state.dragged == key) { scaleX = 1.04f; scaleY = 1.04f; alpha = 0.92f }
    }
    .pointerInput(key) {
        detectDragGesturesAfterLongPress(
            onDragStart = { state.start(key, it) },
            onDrag = { change, amount -> change.consume(); state.drag(key, amount) },
            onDragEnd = { state.end() },
            onDragCancel = { state.end() },
        )
    }
