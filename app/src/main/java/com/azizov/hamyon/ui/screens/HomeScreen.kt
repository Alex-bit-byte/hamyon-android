package com.azizov.hamyon.ui.screens

import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.delay
import com.azizov.hamyon.logic.GuidePlace
import com.azizov.hamyon.logic.GuideStep
import com.azizov.hamyon.logic.GuideTip
import com.azizov.hamyon.logic.frequentExpenses
import com.azizov.hamyon.ui.guide.GuideScreen
import com.azizov.hamyon.ui.guide.GuideTipSlot
import com.azizov.hamyon.ui.guide.guideMark
import com.azizov.hamyon.ui.guide.guideStep
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.azizov.hamyon.R
import com.azizov.hamyon.logic.Book
import com.azizov.hamyon.logic.DashboardWidget
import com.azizov.hamyon.logic.GoalState
import com.azizov.hamyon.logic.Period
import com.azizov.hamyon.logic.PeriodMode
import com.azizov.hamyon.logic.RecordType
import com.azizov.hamyon.logic.home
import com.azizov.hamyon.logic.nextDate
import com.azizov.hamyon.logic.status
import com.azizov.hamyon.logic.structure
import com.azizov.hamyon.logic.total
import com.azizov.hamyon.logic.totalBalance
import com.azizov.hamyon.logic.AppCalendar
import com.azizov.hamyon.ui.LocalContainer
import com.azizov.hamyon.ui.LocalNavigator
import com.azizov.hamyon.ui.bookState
import com.azizov.hamyon.ui.components.ActionButton
import com.azizov.hamyon.ui.components.BudgetSummary
import com.azizov.hamyon.ui.components.Card
import com.azizov.hamyon.ui.components.EmptyHint
import com.azizov.hamyon.ui.components.GoalSummary
import com.azizov.hamyon.ui.components.IconBadge
import com.azizov.hamyon.ui.components.LocalBarInset
import com.azizov.hamyon.ui.components.MoneyText
import com.azizov.hamyon.ui.components.PlannedRow
import com.azizov.hamyon.ui.components.ProgressBar
import com.azizov.hamyon.ui.components.PullToAdd
import com.azizov.hamyon.ui.components.RecordRow
import com.azizov.hamyon.ui.components.SpendingRing
import com.azizov.hamyon.ui.components.SplitAmount
import com.azizov.hamyon.ui.components.percentText
import com.azizov.hamyon.ui.format.Glyphs
import com.azizov.hamyon.ui.format.IconCatalog
import com.azizov.hamyon.ui.format.LocalMoneyFormat
import com.azizov.hamyon.ui.format.todayCaption
import com.azizov.hamyon.ui.settingsState
import com.azizov.hamyon.ui.theme.HamyonTheme
import com.azizov.hamyon.ui.theme.HamyonType
import com.azizov.hamyon.ui.theme.tagColor

@Composable
fun widgetTitle(widget: DashboardWidget): String = stringResource(
    when (widget) {
        DashboardWidget.BalanceTrend -> R.string.widget_balance_trend
        DashboardWidget.LastRecords -> R.string.widget_last_records
        DashboardWidget.Spending -> R.string.widget_spending
        DashboardWidget.CashFlow -> R.string.widget_cash_flow
        DashboardWidget.Planned -> R.string.widget_planned
        DashboardWidget.Budgets -> R.string.widget_budgets
        DashboardWidget.Goals -> R.string.widget_goals
        DashboardWidget.Frequent -> R.string.widget_frequent
    },
)

fun widgetIcon(widget: DashboardWidget): String = when (widget) {
    DashboardWidget.BalanceTrend -> "chart.line.uptrend.xyaxis"
    DashboardWidget.LastRecords -> "list.bullet"
    DashboardWidget.Spending -> "chart.pie"
    DashboardWidget.CashFlow -> "chart.bar"
    DashboardWidget.Planned -> "calendar.badge.clock"
    DashboardWidget.Budgets -> "gauge"
    DashboardWidget.Goals -> "flag"
    DashboardWidget.Frequent -> "bolt.fill"
}

/** Высота строки с датой и кнопками. */
private val HeaderHeight = 64.dp
/** Сколько прокрутить, чтобы цветная плашка растаяла. */
private val PanelFade = 90.dp

/** Где что стоит в покое: по этому «летящая» сумма находит дорогу в верхнюю строку. */
private class HeroGeometry {
    var amount by mutableStateOf(Rect.Zero)
    var date by mutableStateOf(Rect.Zero)
    var buttons by mutableIntStateOf(0)
    var height by mutableIntStateOf(0)
    var width by mutableIntStateOf(0)

    /** Между датой и кнопками сумме не уместиться (узкий экран, крупный шрифт): тогда она занимает место даты. */
    fun crowded(density: Density): Boolean = with(density) { width - date.width - buttons - 48.dp.toPx() < 96.dp.toPx() }

    companion object {
        /** Переживает уход на другой экран: при возврате в прокрученный список плашка не измеряется заново. */
        val Saver = listSaver<HeroGeometry, Float>(
            save = { listOf(it.amount.left, it.amount.top, it.amount.right, it.amount.bottom, it.height.toFloat()) },
            restore = { saved ->
                HeroGeometry().apply {
                    amount = Rect(saved[0], saved[1], saved[2], saved[3])
                    height = saved[4].toInt()
                }
            },
        )
    }
}

/** Прокручено в пикселях. Читать только при отрисовке: иначе главная пересчитывается на каждом кадре. */
private fun LazyListState.heroScroll(): Float {
    val items = layoutInfo.visibleItemsInfo
    val hero = items.firstOrNull { it.key == "hero" }
    return when {
        hero != null -> (-hero.offset).toFloat().coerceAtLeast(0f)
        items.isEmpty() -> 0f
        else -> 10_000f
    }
}

/** Главная: общий итог, карусель графиков, счета, затем выбранные блоки. */
@Composable
fun HomeScreen(onOpenAccount: (String) -> Unit, onAddAccount: () -> Unit, onCustomize: () -> Unit, onTab: (String) -> Unit) {
    val book by bookState()
    val settings by settingsState()
    val nav = LocalNavigator.current
    val container = LocalContainer.current
    val density = LocalDensity.current
    val list = rememberLazyListState()
    val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val header = statusBar + HeaderHeight
    val headerPx = with(density) { header.toPx() }
    val fade = with(density) { PanelFade.toPx() }
    val geometry = rememberSaveable(saver = HeroGeometry.Saver) { HeroGeometry() }
    /** Насколько экран оттянут вниз. */
    val pull = remember { mutableFloatStateOf(0f) }
    val visibility = remember(list, fade) { { (1f - list.heroScroll() / fade).coerceIn(0f, 1f) } }
    val underPanel by remember(list, fade) { derivedStateOf { visibility() > 0.5f } }
    LightStatusBarIcons(underPanel)

    // Окна «Частых трат» живут здесь, как на iPhone.
    var choosing by rememberSaveable { mutableStateOf<String?>(null) }

    val total = book.totalBalance()
    val amountText = LocalMoneyFormat.current.money(total, book.baseCurrency)
    val bottomInset = LocalBarInset.current
    val widgets = remember(book.widgets, settings.frequentPlace) {
        DashboardWidget.home(book.widgets, settings.frequentPlace).filter { it != DashboardWidget.BalanceTrend }
    }

    GuideScreen(GuidePlace.Home)
    // Гид прокручивает к тому, на что показывает: на низком экране счета начинаются под панелью вкладок.
    val step = guideStep()
    val accountsView = remember { BringIntoViewRequester() }
    var accountsSize by remember { mutableStateOf(IntSize.Zero) }
    LaunchedEffect(step) {
        when (step) {
            GuideStep.Cash, GuideStep.Account, GuideStep.Balance -> {
                delay(200)
                val below = with(density) { bottomInset.toPx() }
                accountsView.bringIntoView(Rect(0f, 0f, accountsSize.width.toFloat(), accountsSize.height + below))
            }
            // Тянуть вниз можно только экран, стоящий в самом верху.
            GuideStep.Carousel, GuideStep.Pull -> list.animateScrollToItem(0)
            GuideStep.Setup -> list.animateScrollToItem((list.layoutInfo.totalItemsCount - 1).coerceAtLeast(0))
            else -> Unit
        }
    }

    // Высота строки по самому шрифту, как на iPhone: от основного стиля мелкие подписи стоят слишком просторно.
    ProvideTextStyle(LocalTextStyle.current.copy(lineHeight = 1.3.em)) {
    Box(Modifier.fillMaxSize()) {
        HeroPanel(headerPx, geometry, { list.heroScroll() }, { pull.floatValue }, visibility)
        // Список начинается под строкой с датой и обрезается по её нижнему краю.
        PullToAdd(Modifier.fillMaxSize().padding(top = header), pullState = pull, onAdd = { nav.openRecord(null, "expense", null) }) {
            LazyColumn(
                Modifier.fillMaxSize().graphicsLayer { translationY = pull.floatValue },
                state = list,
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 70.dp + bottomInset),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item(key = "hero", contentType = "hero") {
                    Hero(amountText, geometry, headerPx, visibility)
                }
                item(key = "top", contentType = "top") {
                    // Одним пунктом: пустой баннер и убранная карусель не добавляют отступов.
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        BankProblemBanner(onFix = { nav.openRoute("settings/bank") })
                        if (DashboardWidget.BalanceTrend in book.widgets) Box(Modifier.guideMark(GuideStep.Carousel)) { HomeCarousel(book, onTab) }
                        Box(Modifier.bringIntoViewRequester(accountsView).onSizeChanged { accountsSize = it }.guideMark(GuideStep.Balance, GuideStep.Cash)) {
                            HomeAccounts(book, onOpenAccount, onAddAccount)
                        }
                        // Когда записей столько, что потерять их жалко.
                        GuideTipSlot(GuideTip.Backup, show = book.records.size >= GuideTip.RECORDS_FOR_BACKUP) { tip -> Card(Modifier.fillMaxWidth()) { tip() } }
                    }
                }
                items(widgets, key = { it.name }, contentType = { it.name }) { widget ->
                    WidgetCard(widget, book, onTab, onChoose = { choosing = it })
                }
                item(key = "customize", contentType = "customize") { Box(Modifier.guideMark(GuideStep.Setup)) { CustomizeButton(onCustomize) } }
            }
        }
        // Край под строкой даты: список уходит под него мягко, когда плашка уже растаяла.
        Box(
            Modifier.padding(top = header).fillMaxWidth().height(10.dp)
                .graphicsLayer { alpha = (1f - visibility() * 4f).coerceAtLeast(0f) }
                .background(Brush.verticalGradient(listOf(HamyonTheme.colors.top, HamyonTheme.colors.top.copy(alpha = 0f)))),
        )
        HomeHeader(geometry, underPanel, visibility)
        FlyingAmount(amountText, geometry, { list.heroScroll() }, { pull.floatValue }, visibility)
        FrequentUndoBar(Modifier.align(Alignment.BottomCenter).padding(bottom = bottomInset + 10.dp))
    }
    }
    FrequentAmountSheet(book, choosing, onDismiss = { choosing = null })
}

/** Цветная плашка за строкой даты и суммой: растягивается, когда экран тянут вниз, и тает при прокрутке. */
@Composable
private fun HeroPanel(headerPx: Float, geometry: HeroGeometry, scrolled: () -> Float, pull: () -> Float, visibility: () -> Float) {
    val c = HamyonTheme.colors
    Box(
        Modifier.fillMaxSize().graphicsLayer { alpha = visibility() }.drawBehind {
            val height = headerPx + geometry.height + pull()
            val top = -scrolled().coerceAtMost(height)
            val radius = CornerRadius(30.dp.toPx())
            fun plate(grow: Float, down: Float) = Path().apply {
                addRoundRect(
                    RoundRect(
                        Rect(-grow, top - grow, size.width + grow, top + height + grow + down),
                        bottomLeft = radius, bottomRight = radius,
                    ),
                )
            }
            // Белая плашка почти цвета экрана: край ей даёт мягкая тень.
            if (!c.heroColored && !c.dark) for (step in 1..4) drawPath(plate(step.dp.toPx(), 3.dp.toPx()), Color.Black.copy(alpha = 0.012f))
            drawPath(plate(0f, 0f), Brush.horizontalGradient(0f to c.hero[0], 0.55f to c.hero[1], 1f to c.hero[2]))
        },
    )
}

/** «Общий баланс» и место крупной суммы; саму сумму рисует [FlyingAmount], чтобы она могла уехать в верхнюю строку. */
@Composable
private fun Hero(amount: String, geometry: HeroGeometry, headerPx: Float, visibility: () -> Float) {
    val c = HamyonTheme.colors
    val side = with(LocalDensity.current) { 22.dp.toPx() }
    var whole by remember { mutableStateOf<LayoutCoordinates?>(null) }
    Column(
        Modifier.fillMaxWidth()
            .onSizeChanged { geometry.height = it.height }
            .onGloballyPositioned { whole = it }
            .graphicsLayer { alpha = visibility() }
            .padding(start = 6.dp, end = 6.dp, top = 8.dp, bottom = 24.dp),
    ) {
        Text(stringResource(R.string.total_balance), fontSize = HamyonType.Label, color = c.heroInk.copy(alpha = 0.82f))
        Box(
            Modifier
                .onGloballyPositioned { coordinates ->
                    val base = whole?.takeIf { it.isAttached } ?: return@onGloballyPositioned
                    // Положение внутри плашки от прокрутки не зависит.
                    val local = coordinates.positionInRoot() - base.positionInRoot()
                    geometry.amount = Rect(
                        Offset(side + local.x, headerPx + local.y),
                        Size(coordinates.size.width.toFloat(), coordinates.size.height.toFloat()),
                    )
                }
                .shrinkToFit()
                .alpha(0f),
        ) { SplitAmount(amount, 52.sp, c.heroInk, c.heroInk) }
    }
}

/** Сумма по дороге наверх: едет со списком, уменьшаясь, и остаётся между датой и кнопками. */
@Composable
private fun FlyingAmount(amount: String, geometry: HeroGeometry, scrolled: () -> Float, pull: () -> Float, visibility: () -> Float) {
    val c = HamyonTheme.colors
    val ink = MaterialTheme.colorScheme.onSurface
    val density = LocalDensity.current
    var width by remember { mutableIntStateOf(0) }
    Box(Modifier.fillMaxSize().onSizeChanged { width = it.width }.clearAndSetSemantics {}) {
        val rest = geometry.amount
        if (rest.width <= 0f || geometry.date.width <= 0f) return@Box
        Box(
            Modifier
                .layout { measurable, _ ->
                    val placeable = measurable.measure(Constraints())
                    layout(placeable.width, placeable.height) { placeable.place(0, 0) }
                }
                .graphicsLayer {
                    val date = geometry.date
                    // Свободное место между датой и кнопками.
                    val gap = with(density) { 8.dp.toPx() }
                    val left = if (geometry.crowded(density)) gap else date.right + gap
                    val right = width - geometry.buttons - with(density) { 16.dp.toPx() } - gap
                    val scroll = scrolled()
                    val way = (rest.center.y - date.center.y).coerceAtLeast(1f)
                    val part = (scroll / way).coerceIn(0f, 1f)
                    val scale = 1f + (minOf(0.4f, (right - left).coerceAtLeast(0f) / rest.width) - 1f) * part
                    val x = rest.center.x + ((left + right) / 2 - rest.center.x) * part
                    val y = maxOf(date.center.y, rest.center.y - scroll + pull())
                    scaleX = scale
                    scaleY = scale
                    translationX = x - size.width / 2
                    translationY = y - size.height / 2
                },
        ) {
            // Цвет плашки, а когда она растаяла — обычный: две копии перетекают друг в друга без перерисовки.
            val box = with(density) { Modifier.width(rest.width.toDp()) }
            Box(box.graphicsLayer { alpha = 1f - visibility() }) {
                Box(Modifier.shrinkToFit()) { SplitAmount(amount, 52.sp, ink, ink.copy(alpha = 0.75f)) }
            }
            Box(box.graphicsLayer { alpha = visibility() }) {
                Box(Modifier.shrinkToFit()) { SplitAmount(amount, 52.sp, c.heroInk, c.heroInk.copy(alpha = 0.75f)) }
            }
        }
    }
}

/** Дата и капсула с тремя кнопками. Над плашкой — её цвета, дальше обычные. */
@Composable
private fun HomeHeader(geometry: HeroGeometry, underPanel: Boolean, visibility: () -> Float) {
    val book by bookState()
    val settings by settingsState()
    val nav = LocalNavigator.current
    val container = LocalContainer.current
    val c = HamyonTheme.colors
    val ink = MaterialTheme.colorScheme.onSurface
    val buttonInk = if (underPanel) c.heroInk else ink
    val today = remember { todayCaption() }
    val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    // Что пришло и ещё не убрано — точка на колокольчике.
    var soon by remember { mutableStateOf(false) }
    LaunchedEffect(book, settings.remindPayments, settings.remindDebts, settings.remindLoans) {
        container.inbox.sync(book, java.time.Instant.now(), settings.remindPayments, settings.remindDebts, settings.remindLoans)
        soon = container.inbox.list.isNotEmpty() || container.suggestions.list.isNotEmpty()
    }
    val density = LocalDensity.current
    Row(
        Modifier.fillMaxWidth().onSizeChanged { geometry.width = it.width }.padding(top = statusBar).height(HeaderHeight).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.onGloballyPositioned {
                geometry.date = Rect(it.positionInRoot(), Size(it.size.width.toFloat(), it.size.height.toFloat()))
            },
        ) {
            Text(today, Modifier.graphicsLayer { alpha = if (geometry.crowded(density)) 0f else 1f - visibility() }, fontSize = HamyonType.Body, fontWeight = FontWeight.SemiBold, color = ink, maxLines = 1)
            Text(
                today, Modifier.graphicsLayer { alpha = visibility() }.clearAndSetSemantics {},
                fontSize = HamyonType.Body, fontWeight = FontWeight.SemiBold, color = c.heroInk, maxLines = 1,
            )
        }
        Spacer(Modifier.weight(1f))
        Row(
            Modifier
                .onSizeChanged { geometry.buttons = it.width }
                .drawBehind {
                    val v = visibility()
                    val radius = CornerRadius(size.height / 2)
                    drawRoundRect(lerp(c.card, c.heroInk.copy(alpha = 0.16f), v), cornerRadius = radius)
                    drawRoundRect(lerp(c.stroke, c.heroInk.copy(alpha = 0.22f), v), cornerRadius = radius, style = Stroke(1.dp.toPx()))
                }
                .padding(horizontal = 4.dp),
        ) {
            CompositionLocalProvider(LocalContentColor provides buttonInk) {
                ActionButton(onClick = { container.settings.update { it.copy(hideAmounts = !it.hideAmounts) } }) {
                    Icon(
                        if (settings.hideAmounts) Glyphs.EyeSlash else Glyphs.Eye,
                        contentDescription = stringResource(if (settings.hideAmounts) R.string.show_amounts else R.string.hide_amounts),
                    )
                }
                ActionButton(onClick = { nav.openRoute("notifications") }) {
                    Box {
                        Icon(Glyphs.Bell, contentDescription = stringResource(R.string.notifications))
                        if (soon) Box(Modifier.align(Alignment.TopEnd).size(8.dp).background(Color.Red, androidx.compose.foundation.shape.CircleShape))
                    }
                }
                ActionButton(onClick = { nav.openRoute("settings") }) { Icon(Glyphs.Gear, contentDescription = stringResource(R.string.settings)) }
            }
        }
    }
}

@Composable
private fun CustomizeButton(onClick: () -> Unit) {
    val c = HamyonTheme.colors
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp)
    Row(
        Modifier.fillMaxWidth()
            .drawBehind {
                drawRoundRect(c.card, cornerRadius = CornerRadius(16.dp.toPx()))
                drawRoundRect(c.stroke, cornerRadius = CornerRadius(16.dp.toPx()), style = Stroke(1.dp.toPx()))
            }
            .clip(shape)
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Tune, contentDescription = null, tint = c.accent, modifier = Modifier.size(20.dp))
        Text(stringResource(R.string.customize_home), Modifier.padding(start = 6.dp), color = c.accent)
    }
}

/** Открыта ли главная с цветным верхом: по этому корень красит значки строки состояния. */
val LocalHeroStatusBar = androidx.compose.runtime.staticCompositionLocalOf { androidx.compose.runtime.mutableStateOf(false) }

@Composable
private fun LightStatusBarIcons(light: Boolean) {
    val shown = LocalHeroStatusBar.current
    androidx.compose.runtime.DisposableEffect(shown, light) {
        shown.value = light
        onDispose { shown.value = false }
    }
}

// MARK: Блоки главной

/** Один блок главной. */
@Composable
private fun WidgetCard(widget: DashboardWidget, book: Book, onTab: (String) -> Unit, onChoose: (String) -> Unit) {
    val nav = LocalNavigator.current
    val c = HamyonTheme.colors
    val month = remember { Period(PeriodMode.Month, java.time.Instant.now()) }
    val open: (() -> Unit)? = when (widget) {
        DashboardWidget.LastRecords -> ({ onTab("records") })
        DashboardWidget.BalanceTrend -> ({ StatsNav.requested = StatsPage.Balance; onTab("statistics") })
        DashboardWidget.Spending -> ({ StatsNav.requested = StatsPage.Spending; onTab("statistics") })
        DashboardWidget.CashFlow -> ({ onTab("statistics") })
        DashboardWidget.Planned -> ({ nav.openRoute("plans/planned") })
        DashboardWidget.Budgets -> ({ nav.openRoute("plans/budgets") })
        DashboardWidget.Goals -> ({ nav.openRoute("plans/goals") })
        DashboardWidget.Frequent -> null
    }
    Card(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(IconCatalog.vector(widgetIcon(widget)), contentDescription = null, modifier = Modifier.size(20.dp))
                Text(widgetTitle(widget), Modifier.weight(1f), fontSize = HamyonType.Body, fontWeight = FontWeight.SemiBold)
                if (open != null) {
                    Text(
                        stringResource(R.string.all), Modifier.clickable(onClick = open),
                        style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = c.accent,
                    )
                }
            }
            when (widget) {
                // Динамика баланса — карусель вверху, отдельного блока у неё нет.
                DashboardWidget.BalanceTrend -> Unit
                DashboardWidget.LastRecords -> LastRecordsWidget(book)
                DashboardWidget.Spending -> SpendingWidget(book, month)
                DashboardWidget.CashFlow -> CashFlowWidget(book, month)
                DashboardWidget.Planned -> PlannedWidget(book)
                DashboardWidget.Budgets -> BudgetsWidget(book)
                DashboardWidget.Goals -> GoalsWidget(book)
                DashboardWidget.Frequent -> {
                    GuideTipSlot(GuideTip.Frequent, show = book.frequentExpenses().isNotEmpty()) { it() }
                    FrequentTiles(book, onChoose)
                }
            }
        }
    }
}

@Composable
private fun LastRecordsWidget(book: Book) {
    val nav = LocalNavigator.current
    val records = remember(book) { book.records.sortedByDescending { it.date }.take(5) }
    if (records.isEmpty()) {
        EmptyHint(stringResource(R.string.empty_records_title), stringResource(R.string.empty_records_message), "square.and.pencil")
    } else {
        Column { records.forEach { record -> RecordRow(record, book) { nav.openRecord(record.id.toString(), null, null) } } }
    }
}

/** Кольцо с крупнейшими категориями: рядом, когда широко, иначе под кольцом (`SpendingDonut`). */
@Composable
private fun SpendingWidget(book: Book, period: Period, limit: Int = 5) {
    val shares = remember(book, period) { book.structure(RecordType.Expense, period.range(AppCalendar.current)) }
    if (shares.isEmpty()) {
        EmptyHint(stringResource(R.string.empty_spending_title), stringResource(R.string.empty_spending_message), "chart.pie")
        return
    }
    val fmt = LocalMoneyFormat.current
    val total = shares.sumOf { it.amount }
    val rest = shares.drop(limit).sumOf { it.amount }
    val legend: @Composable (Modifier) -> Unit = { modifier ->
        Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            shares.take(limit).forEach { share ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconBadge(share.category?.icon ?: "questionmark", share.category?.let { tagColor(it.color) } ?: Color.Gray, 26.dp)
                    Text(
                        share.category?.name ?: stringResource(R.string.no_category), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    )
                    Text(percentText(share.share), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = HamyonTheme.colors.note)
                    Text(fmt.money(share.amount, book.baseCurrency), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
            }
            if (rest > 0) {
                Row {
                    Text(stringResource(R.string.rest_word), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = HamyonTheme.colors.note)
                    Text(fmt.money(rest, book.baseCurrency), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
    val ring: @Composable (androidx.compose.ui.unit.Dp) -> Unit = { size ->
        SpendingRing(shares, total, book.baseCurrency, stringResource(R.string.total_word), stringResource(R.string.spending_structure), size = size)
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (maxWidth >= 420.dp) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                ring(170.dp)
                legend(Modifier.weight(1f))
            }
        } else {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                ring(190.dp)
                legend(Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun CashFlowWidget(book: Book, month: Period) {
    val c = HamyonTheme.colors
    val range = month.range(AppCalendar.current)
    val income = remember(book) { book.total(RecordType.Income, range) }
    val expense = remember(book) { book.total(RecordType.Expense, range) }
    val top = maxOf(income, expense)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        FlowLine(stringResource(R.string.income_in), income, top, c.income, book.baseCurrency)
        FlowLine(stringResource(R.string.expense_out), expense, top, c.expense, book.baseCurrency)
        Row {
            Text(stringResource(R.string.difference), Modifier.weight(1f), color = c.note)
            MoneyText(income - expense, book.baseCurrency, color = if (income - expense < 0) c.expense else MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun FlowLine(title: String, amount: Long, total: Long, tint: Color, currency: String) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row {
            Text(title, Modifier.weight(1f), color = HamyonTheme.colors.note)
            MoneyText(amount, currency)
        }
        ProgressBar(if (total > 0) amount.toDouble() / total else 0.0, tint)
    }
}

@Composable
private fun PlannedWidget(book: Book) {
    val upcoming = remember(book) { book.planned.mapNotNull { p -> book.nextDate(p)?.let { p to it } }.sortedBy { it.second }.take(4) }
    if (upcoming.isEmpty()) {
        EmptyHint(stringResource(R.string.empty_planned_title), stringResource(R.string.empty_planned_message), "calendar")
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) { upcoming.forEach { (payment, date) -> PlannedRow(payment, date, book) } }
    }
}

@Composable
private fun BudgetsWidget(book: Book) {
    if (book.budgets.isEmpty()) {
        EmptyHint(stringResource(R.string.empty_budgets_title), stringResource(R.string.empty_budgets_message), "gauge")
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            book.budgets.take(4).forEach { budget -> BudgetSummary(budget, book.status(budget), book.baseCurrency, book) }
        }
    }
}

@Composable
private fun GoalsWidget(book: Book) {
    val goals = book.goals.filter { it.state == GoalState.Active }
    if (goals.isEmpty()) {
        EmptyHint(stringResource(R.string.empty_goals_title), stringResource(R.string.empty_goals_message), "flag")
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) { goals.take(3).forEach { GoalSummary(it, book.baseCurrency) } }
    }
}
