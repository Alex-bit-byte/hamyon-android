package com.azizov.hamyon.ui

import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.layout.layout
import androidx.compose.ui.graphics.CompositingStrategy
import com.azizov.hamyon.ui.components.fabSurface
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.SouthEast
import androidx.compose.material.icons.rounded.SouthWest
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.azizov.hamyon.R
import com.azizov.hamyon.data.AppContainer
import com.azizov.hamyon.logic.PlusFeature
import com.azizov.hamyon.logic.QuickAction
import com.azizov.hamyon.ui.theme.HamyonTheme
import com.azizov.hamyon.ui.theme.quickColor
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/** Значок действия быстрого доступа. */
val QuickAction.icon: ImageVector
    get() = when (this) {
        QuickAction.Expense -> Icons.Rounded.SouthEast
        QuickAction.Income -> Icons.Rounded.SouthWest
        QuickAction.Transfer -> Icons.Rounded.SwapHoriz
        QuickAction.Debt -> Icons.Rounded.Handshake
        QuickAction.Budget -> Icons.Rounded.Speed
        QuickAction.Planned -> Icons.Rounded.EventRepeat
        QuickAction.Goal -> Icons.Rounded.Flag
        QuickAction.Loan -> Icons.Rounded.Percent
        QuickAction.Account -> Icons.Rounded.AccountBalanceWallet
        QuickAction.Template -> Icons.Rounded.ContentCopy
    }

/** Короткая подпись под кнопкой. */
val QuickAction.shortTitle: Int
    get() = when (this) {
        QuickAction.Expense -> R.string.type_expense
        QuickAction.Income -> R.string.type_income
        QuickAction.Transfer -> R.string.type_transfer
        QuickAction.Debt -> R.string.quick_debt
        QuickAction.Budget -> R.string.quick_budget
        QuickAction.Planned -> R.string.quick_planned
        QuickAction.Goal -> R.string.quick_goal
        QuickAction.Loan -> R.string.quick_loan
        QuickAction.Account -> R.string.account
        QuickAction.Template -> R.string.quick_template
    }

/** Полное название для настроек. */
val QuickAction.longTitle: Int
    get() = when (this) {
        QuickAction.Expense -> R.string.type_expense
        QuickAction.Income -> R.string.type_income
        QuickAction.Transfer -> R.string.type_transfer
        QuickAction.Debt -> R.string.quick_new_debt
        QuickAction.Budget -> R.string.quick_new_budget
        QuickAction.Planned -> R.string.quick_new_planned
        QuickAction.Goal -> R.string.quick_new_goal
        QuickAction.Loan -> R.string.quick_new_loan
        QuickAction.Account -> R.string.quick_new_account
        QuickAction.Template -> R.string.quick_from_template
    }

/** Выполняет действие; новое сверх бесплатного лимита ведёт на подписку, как кнопки «+» в самих разделах. */
fun runQuickAction(action: QuickAction, container: AppContainer, nav: Navigator) {
    fun form(feature: PlusFeature, route: String) {
        if (container.entitlements.canAdd(feature, container.store.current)) nav.openRoute(route) else nav.paywall(feature.name)
    }
    when (action) {
        QuickAction.Expense -> nav.openRecord(null, "expense", null)
        QuickAction.Income -> nav.openRecord(null, "income", null)
        QuickAction.Transfer -> nav.openRecord(null, "transfer", null)
        QuickAction.Debt -> form(PlusFeature.Debts, "debtForm?id=")
        QuickAction.Budget -> form(PlusFeature.Budgets, "budgetForm?id=")
        QuickAction.Planned -> form(PlusFeature.Payments, "plannedForm?id=")
        QuickAction.Goal -> form(PlusFeature.Goals, "goalForm?id=")
        QuickAction.Loan -> form(PlusFeature.Loans, "loanForm?id=")
        QuickAction.Account -> form(PlusFeature.Accounts, "accountForm?id=")
        QuickAction.Template -> nav.openRoute("record?template=1")
    }
}

/** Что происходит с меню: открыто ли, где центр «+» и над какой кнопкой сейчас палец. */
class QuickMenuState {
    var open by mutableStateOf(false)
    var hovered by mutableStateOf<Int?>(null)
    var anchor by mutableStateOf(Offset.Zero)
    /** Сторона кнопки «+» в пикселях: крестик поверх затемнения такой же. */
    var buttonSize by mutableStateOf(0)

    fun close() {
        open = false
        hovered = null
    }
}

/** Углы кнопок от вертикали (влево) и расстояние от «+»: дуга под большим пальцем. */
private val QuickAngles = listOf(6.0, 41.0, 76.0)
private const val QUICK_RADIUS = 156f

/** Центр кнопки номер `index` в пикселях. */
fun Density.quickCenter(anchor: Offset, index: Int): Offset {
    val angle = Math.toRadians(QuickAngles[index])
    val radius = QUICK_RADIUS.dp.toPx()
    return anchor + Offset((-sin(angle) * radius).toFloat(), (-cos(angle) * radius).toFloat())
}

/** Кнопка под пальцем: ближайшая, если палец не дальше её края с запасом. */
fun Density.quickHit(anchor: Offset, finger: Offset): Int? =
    QuickAngles.indices.minByOrNull { (quickCenter(anchor, it) - finger).getDistance() }
        ?.takeIf { (quickCenter(anchor, it) - finger).getDistance() < 52.dp.toPx() }

/**
 * Слой меню поверх всего экрана: затемнение, три цветные кнопки, вылетающие из «+», и перемычка
 * от «+» к кнопке под пальцем.
 */
@Composable
fun QuickMenuOverlay(state: QuickMenuState, actions: List<QuickAction>, onRun: (QuickAction) -> Unit) {
    val shown = remember { Animatable(0f) }
    LaunchedEffect(state.open) { shown.animateTo(if (state.open) 1f else 0f, tween(if (state.open) 180 else 140)) }
    if (!state.open && shown.value == 0f) return
    BackHandler(state.open) { state.close() }
    val density = LocalDensity.current
    val anchor = state.anchor
    val accent = HamyonTheme.colors.accentStrong
    val closeLabel = stringResource(R.string.quick_menu_close)

    Box(
        Modifier.fillMaxSize()
            .background(Color.Black.copy(alpha = 0.62f * shown.value))
            .clickable(remember { MutableInteractionSource() }, indication = null) { state.close() }
            .semantics { contentDescription = closeLabel },
    ) {
        // Перемычка: вырастает из «+» и переезжает за пальцем с кнопки на кнопку.
        val end = remember { Animatable(anchor, Offset.VectorConverter) }
        val grow = remember { Animatable(0f) }
        val hovered = state.hovered
        val target = hovered?.let { density.quickCenter(anchor, it) }
        LaunchedEffect(target) {
            if (target != null) {
                if (grow.value == 0f) end.snapTo(target) else end.animateTo(target, spring(0.72f, 520f))
            }
        }
        LaunchedEffect(target != null) { grow.animateTo(if (target != null) 1f else 0f, spring(0.7f, 420f)) }
        val lineColor by animateColorAsState(hovered?.let { quickColor(actions[it]) } ?: accent, tween(160), label = "link")
        Canvas(Modifier.fillMaxSize()) {
            val g = grow.value.coerceIn(0f, 1.1f)
            if (g > 0.01f) {
                val to = anchor + (end.value - anchor) * g
                val brush = Brush.linearGradient(listOf(accent, lineColor), start = anchor, end = to)
                drawLine(brush, anchor, to, strokeWidth = 26.dp.toPx(), cap = StrokeCap.Round, alpha = 0.28f)
                drawLine(brush, anchor, to, strokeWidth = 12.dp.toPx(), cap = StrokeCap.Round)
            }
        }

        actions.forEachIndexed { index, action ->
            key(index) {
                // Плашка надписи под тему: в светлой белая с тёмным текстом, в тёмной наоборот.
                val dark = HamyonTheme.colors.dark
                // Кнопки вылетают из «+» по очереди.
                val fly = remember { Animatable(0f) }
                LaunchedEffect(state.open) {
                    if (state.open) {
                        kotlinx.coroutines.delay(index * 45L)
                        fly.animateTo(1f, spring(0.62f, 380f))
                    } else {
                        fly.animateTo(0f, tween(130))
                    }
                }
                val selected = hovered == index
                val grown by animateFloatAsState(if (selected) 1.22f else 1f, spring(0.5f, 500f), label = "hover")
                val center = density.quickCenter(anchor, index)
                val at = anchor + (center - anchor) * fly.value
                val color = quickColor(action)
                val half = with(density) { 31.dp.toPx() }
                val title = stringResource(action.shortTitle)
                Box(
                    Modifier
                        .offset { IntOffset((at.x - half).roundToInt(), (at.y - half).roundToInt()) }
                        .size(62.dp)
                        .graphicsLayer {
                            alpha = fly.value.coerceIn(0f, 1f)
                            compositingStrategy = CompositingStrategy.ModulateAlpha
                        },
                ) {
                    Box(
                        Modifier
                            .size(62.dp)
                            .graphicsLayer { val s = (0.35f + 0.65f * fly.value) * grown; scaleX = s; scaleY = s }
                            .shadow(if (selected) 18.dp else 8.dp, CircleShape, ambientColor = color, spotColor = color)
                            .clip(CircleShape)
                            .background(color)
                            .border(if (selected) 3.dp else 1.dp, Color.White.copy(alpha = if (selected) 0.95f else 0.22f), CircleShape)
                            .clickable { state.close(); onRun(action) },
                        contentAlignment = Alignment.Center,
                    ) { Icon(action.icon, contentDescription = title, tint = Color.White, modifier = Modifier.size(28.dp)) }
                    // Надпись над кнопкой: под ней её закрывал бы палец.
                    Text(
                        title, color = if (selected || dark) Color.White else Color(0xFF0E1726), fontSize = 12.sp, maxLines = 1, softWrap = false,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                        modifier = Modifier.align(Alignment.TopCenter)
                            .layout { measurable, _ ->
                                val label = measurable.measure(Constraints())
                                val gap = (if (selected) 11.dp else 4.dp).roundToPx()
                                layout(0, 0) { label.place(-label.width / 2, -label.height - gap) }
                            }
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) color else if (dark) Color.Black.copy(alpha = 0.7f) else Color.White)
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
        }

        // «+» поверх затемнения, повёрнутый в крестик.
        val half = state.buttonSize / 2f
        Box(
            Modifier
                .offset { IntOffset((anchor.x - half).roundToInt(), (anchor.y - half).roundToInt()) }
                .size(with(density) { state.buttonSize.toDp() })
                .fabSurface()
                .clickable { state.close() },
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Rounded.Add, contentDescription = closeLabel, tint = Color.White, modifier = Modifier.size(30.dp).rotate(45f * shown.value)) }
    }
}
