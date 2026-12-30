package com.azizov.hamyon.ui.screens

import androidx.compose.ui.zIndex
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.foundation.layout.width
import androidx.compose.animation.core.animateFloatAsState
import com.azizov.hamyon.logic.GuidePlace
import com.azizov.hamyon.logic.GuideStep
import com.azizov.hamyon.logic.GuideTip
import com.azizov.hamyon.ui.guide.GuideScreen
import com.azizov.hamyon.ui.guide.GuideTipSlot
import com.azizov.hamyon.ui.guide.guideMark
import com.azizov.hamyon.ui.guide.guideStep
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.azizov.hamyon.R
import com.azizov.hamyon.logic.result
import com.azizov.hamyon.logic.PeriodResult
import com.azizov.hamyon.logic.AppCalendar
import com.azizov.hamyon.logic.Book
import com.azizov.hamyon.logic.CategoryKind
import com.azizov.hamyon.logic.Money
import com.azizov.hamyon.logic.Period
import com.azizov.hamyon.logic.PeriodMode
import com.azizov.hamyon.logic.Record
import com.azizov.hamyon.logic.RecordFilter
import com.azizov.hamyon.logic.RecordType
import com.azizov.hamyon.logic.groupedByDay
import com.azizov.hamyon.logic.inBase
import com.azizov.hamyon.logic.loan
import com.azizov.hamyon.logic.net
import com.azizov.hamyon.logic.records
import com.azizov.hamyon.logic.sortedAccounts
import com.azizov.hamyon.logic.startOfDay
import com.azizov.hamyon.logic.topCategories
import com.azizov.hamyon.ui.LocalContainer
import com.azizov.hamyon.ui.LocalNavigator
import com.azizov.hamyon.ui.Navigator
import com.azizov.hamyon.ui.bookState
import com.azizov.hamyon.ui.components.AccountBadge
import com.azizov.hamyon.ui.components.ActionButton
import com.azizov.hamyon.ui.components.AppDialogSheet
import com.azizov.hamyon.ui.components.Card
import com.azizov.hamyon.ui.components.DialogChoice
import com.azizov.hamyon.ui.components.DividedColumn
import com.azizov.hamyon.ui.components.EmptyHint
import com.azizov.hamyon.ui.components.HeaderCapsule
import com.azizov.hamyon.ui.components.IconBadge
import com.azizov.hamyon.ui.components.LocalBarInset
import com.azizov.hamyon.ui.components.PeriodBar
import com.azizov.hamyon.ui.components.RecordRow
import com.azizov.hamyon.ui.components.SwipeAction
import com.azizov.hamyon.ui.components.SwipeActionRow
import com.azizov.hamyon.ui.components.TabScreen
import com.azizov.hamyon.ui.components.dismissInputOnTap
import com.azizov.hamyon.ui.components.recordTint
import com.azizov.hamyon.ui.components.recordTypeTitle
import com.azizov.hamyon.ui.format.Glyphs
import com.azizov.hamyon.ui.format.LocalMoneyFormat
import com.azizov.hamyon.ui.format.dayTitle
import com.azizov.hamyon.ui.format.recordDeletionMessage
import com.azizov.hamyon.ui.theme.HamyonShape
import com.azizov.hamyon.ui.theme.HamyonTheme
import com.azizov.hamyon.ui.theme.HamyonType
import com.azizov.hamyon.ui.theme.tagColor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.temporal.ChronoUnit

class RecordsViewModel(initialMode: PeriodMode) : ViewModel() {
    var period by mutableStateOf(Period(initialMode, Instant.now()))
    var filter by mutableStateOf(RecordFilter())
    var search by mutableStateOf("")
    var calendarShown by mutableStateOf(false)
    var selectedDay by mutableStateOf<Instant?>(null)
}

/**
 * Нажатие на запись, как `Router.open(_:in:)` на iPhone: запись долга, кредита, цели или планового платежа открывает их,
 * остальные — свою форму. Саму связанную запись можно изменить долгим нажатием «Изменить».
 */
fun openRecord(nav: Navigator, record: Record, book: Book) {
    val debt = record.debtID?.takeIf { id -> book.debts.any { it.id == id } }
    val loan = record.loanID?.takeIf { book.loan(it) != null }
    when {
        debt != null -> nav.openRoute("debt/$debt")
        loan != null -> nav.openRoute("loan/$loan")
        record.goalID != null && book.goals.any { it.id == record.goalID } -> nav.openRoute("plans/goals")
        record.plannedPaymentID != null && book.planned.any { it.id == record.plannedPaymentID } -> nav.openRoute("plans/planned")
        else -> nav.openRecord(record.id.toString(), null, null)
    }
}

/** Размер лупы и высота поля поиска. */
private val GlassSize = 42.dp

/** Все записи периода по дням, с поиском, фильтром и календарём месяца. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RecordsScreen() {
    val container = LocalContainer.current
    val vm: RecordsViewModel = viewModel(factory = viewModelFactory { initializer { RecordsViewModel(container.settings.current.recordsPeriod) } })
    val book by bookState()
    val nav = LocalNavigator.current
    val context = LocalContext.current
    val plus = container.entitlements.isPlus
    var editingFilter by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<Record?>(null) }
    val calendar = AppCalendar.current
    val scope = rememberCoroutineScope()

    val records = remember(book, vm.period, vm.filter, vm.search, plus) {
        book.records(vm.filter.copy(range = vm.period.range(calendar), text = vm.search, searchAmounts = plus))
    }
    val allDays = remember(records) { book.groupedByDay(records) }
    val days = if (vm.calendarShown && vm.selectedDay != null) allDays.filter { it.day == vm.selectedDay } else allDays
    val showsAmountHint = !plus && Money.parse(vm.search.trim())?.let { it > 0 } == true
    val latest = remember(book) { book.records.maxOfOrNull { it.date } }

    val listState = rememberLazyListState()
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    // Клавиатура поиска уходит от прокрутки списка.
    val dismissInput = com.azizov.hamyon.ui.components.rememberDismissInput()
    LaunchedEffect(listState) { snapshotFlow { listState.isScrollInProgress }.collect { if (it) dismissInput() } }

    // Где лупа: в строке поиска (прокручивается) и куда летит — в середину шапки.
    var rootAt by remember { mutableStateOf(Offset.Zero) }
    var rootWidth by remember { mutableStateOf(0) }
    var rowAt by remember { mutableStateOf(Offset.Zero) }
    val density = LocalDensity.current
    // Строка поиска высотой около 52: когда она ушла под шапку, лупа уже там.
    val travel = with(density) { 52.dp.toPx() }
    fun gone(): Float = if (listState.firstVisibleItemIndex > 0) 1f else (listState.firstVisibleItemScrollOffset / travel).coerceIn(0f, 1f)
    val statusBar = WindowInsets.statusBars.getTop(density)

    GuideScreen(GuidePlace.Records)
    // Гид показывает сам календарь, а не только его кнопку.
    val step = guideStep()
    LaunchedEffect(step) {
        if (step != GuideStep.Days) return@LaunchedEffect
        if (!vm.calendarShown) {
            vm.calendarShown = true
            vm.selectedDay = null
            if (vm.period.mode != PeriodMode.Month) vm.period = Period(PeriodMode.Month, Instant.now())
        }
        delay(50)
        listState.animateScrollToItem(1)
    }

    Box(Modifier.fillMaxSize().onGloballyPositioned { rootAt = it.positionInRoot(); rootWidth = it.size.width }) {
        TabScreen(
            title = stringResource(R.string.tab_records),
            actions = {
                ActionButton(modifier = Modifier.guideMark(GuideStep.Calendar), onClick = {
                    vm.calendarShown = !vm.calendarShown
                    vm.selectedDay = null
                    // Календарь показывает один месяц.
                    if (vm.calendarShown && vm.period.mode != PeriodMode.Month) vm.period = Period(PeriodMode.Month, Instant.now())
                    // Открывается сразу с итогами под шапкой, чтобы месяц был виден целиком.
                    if (vm.calendarShown) scope.launch { delay(50); listState.animateScrollToItem(1) }
                }) { Icon(if (vm.calendarShown) Glyphs.List else Glyphs.Calendar, contentDescription = stringResource(if (vm.calendarShown) R.string.as_list else R.string.calendar), tint = HamyonTheme.colors.accent) }
                ActionButton(onClick = { editingFilter = true }) {
                    Icon(if (vm.filter.isNarrowed) Glyphs.FilterOn else Glyphs.Filter, contentDescription = stringResource(R.string.filter), tint = HamyonTheme.colors.accent)
                }
            },
        ) { padding ->
            LazyColumn(
                Modifier.fillMaxSize().dismissInputOnTap(),
                state = listState,
                contentPadding = PaddingValues(
                    start = 16.dp, end = 16.dp, top = padding.calculateTopPadding() + 6.dp,
                    bottom = padding.calculateBottomPadding() + 96.dp + LocalBarInset.current,
                ),
            ) {
                item(key = "top") {
                    Column {
                        if (showsAmountHint) {
                            Card(Modifier.fillMaxWidth().padding(bottom = 10.dp), onClick = { nav.paywall("AmountSearch") }, radius = 28.dp) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Glyphs.Lock, contentDescription = null, tint = HamyonTheme.colors.accent, modifier = Modifier.size(18.dp))
                                    Text(stringResource(R.string.search_amount_locked), color = HamyonTheme.colors.accent)
                                }
                            }
                        }
                        SearchRow(vm.search, { vm.search = it }, focusRequester, ::gone) { rowAt = it }
                        PeriodBar(vm.period, { vm.period = it; vm.selectedDay = null }, latest = latest)
                    }
                }
                item(key = "summary") {
                    // Поиск и фильтр показывают часть записей: с остатком на счетах она не сходится.
                    if (vm.filter.isNarrowed || vm.search.isNotBlank()) SummaryCard(records, book, Modifier.padding(top = 16.dp))
                    else PeriodResultCard(remember(book, vm.period) { book.result(vm.period.range(calendar)) }, book.baseCurrency, Modifier.padding(top = 16.dp))
                }
                if (vm.calendarShown) {
                    item(key = "calendar") {
                        Card(Modifier.fillMaxWidth().padding(top = 18.dp).guideMark(GuideStep.Days), radius = 28.dp, padding = PaddingValues(horizontal = 14.dp, vertical = 14.dp)) {
                            MonthCalendar(vm.period.anchor, records, book, vm.selectedDay) { vm.selectedDay = it }
                        }
                    }
                }
                // Под календарём, чтобы месяц оставался на месте с записями и без них.
                if (days.isEmpty()) {
                    item(key = "empty") {
                        Card(Modifier.fillMaxWidth().padding(top = 18.dp), radius = 28.dp) {
                            val none = book.records.isEmpty()
                            EmptyHint(
                                title = stringResource(if (none) R.string.empty_records_title else R.string.nothing_found_title),
                                message = stringResource(if (none) R.string.records_empty_message else R.string.nothing_found_message),
                                icon = if (none) "square.and.pencil" else "magnifyingglass",
                                actionTitle = if (none) stringResource(R.string.record_new) else null,
                                action = if (none) ({ nav.openRecord(null, "expense", null) }) else null,
                            )
                        }
                    }
                }
                item(key = "tip") {
                    GuideTipSlot(GuideTip.Records, show = days.isNotEmpty()) { tip -> Card(Modifier.fillMaxWidth().padding(top = 18.dp), radius = 28.dp) { tip() } }
                }
                days.forEach { group ->
                    item(key = "h" + group.day.epochSecond) {
                        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 8.dp)) {
                            val muted = MaterialTheme.colorScheme.onSurfaceVariant
                            Text(dayTitle(context, group.day).replaceFirstChar { it.uppercase() }, Modifier.weight(1f), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = muted)
                            val net = book.net(group.records)
                            if (net != 0L) Text(LocalMoneyFormat.current.money(net, book.baseCurrency, sign = true), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = muted)
                        }
                    }
                    item(key = "d" + group.day.epochSecond) {
                        Card(Modifier.fillMaxWidth(), radius = 28.dp, padding = PaddingValues(0.dp)) {
                            group.records.forEachIndexed { index, record ->
                                androidx.compose.runtime.key(record.id) {
                                    // Разделитель начинается под названием, а не под значком.
                                    if (index > 0) HorizontalDivider(Modifier.padding(start = 68.dp, end = 16.dp), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f))
                                    var menu by remember { mutableStateOf(false) }
                                    val delete = SwipeAction(stringResource(R.string.delete), Glyphs.Trash, HamyonTheme.colors.expense) { deleting = record }
                                    val copy = SwipeAction(stringResource(R.string.copy), Glyphs.Copy, HamyonTheme.colors.balance) { container.store.duplicate(record.id) }
                                    // Пока открыто меню, запись приподнята, а меню стоит под ней по центру.
                                    var rowWidth by remember { mutableIntStateOf(0) }
                                    val lift by animateFloatAsState(if (menu) 1f else 0f, label = "lift")
                                    val menuWidth = 250.dp
                                    Box(
                                        Modifier
                                            .zIndex(if (menu) 1f else 0f)
                                            .onSizeChanged { rowWidth = it.width }
                                            .graphicsLayer {
                                                scaleX = 1f + 0.02f * lift
                                                scaleY = 1f + 0.02f * lift
                                                shadowElevation = 12.dp.toPx() * lift
                                                shape = HamyonShape.M
                                                clip = lift > 0f
                                            },
                                    ) {
                                        // Полный свайп, как на iPhone, только задаёт вопрос: строка остаётся до ответа.
                                        SwipeActionRow(trailing = listOf(delete, copy)) {
                                            Box(Modifier.combinedClickable(onClick = { openRecord(nav, record, book) }, onLongClick = { menu = true }).padding(horizontal = 16.dp, vertical = 6.dp)) {
                                                RecordRow(record, book)
                                            }
                                        }
                                        val menuShift = with(LocalDensity.current) { ((rowWidth.toDp() - menuWidth) / 2).coerceAtLeast(0.dp) }
                                        DropdownMenu(menu, { menu = false }, Modifier.width(menuWidth), offset = DpOffset(menuShift, 6.dp), shape = HamyonShape.M) {
                                            val accent = HamyonTheme.colors.accent
                                            val red = HamyonTheme.colors.expense
                                            DropdownMenuItem(text = { Text(stringResource(R.string.edit)) }, leadingIcon = { Icon(Glyphs.Pencil, null, tint = accent) }, onClick = { menu = false; nav.openRecord(record.id.toString(), null, null) })
                                            DropdownMenuItem(text = { Text(stringResource(R.string.make_copy)) }, leadingIcon = { Icon(Glyphs.Copy, null, tint = accent) }, onClick = { menu = false; container.store.duplicate(record.id) })
                                            DropdownMenuItem(text = { Text(stringResource(R.string.delete), color = red) }, leadingIcon = { Icon(Glyphs.Trash, null, tint = red) }, onClick = { menu = false; deleting = record })
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        SearchGlass(
            Modifier.offset {
                val half = GlassSize.toPx() / 2
                val bar = Offset(rootWidth / 2f, statusBar + 26.dp.toPx())
                val row = if (rowAt == Offset.Zero) bar else rowAt - rootAt
                val g = if (rowAt == Offset.Zero) 1f else gone()
                // Дугой: сначала в сторону, потом вверх, чтобы не пройти по заголовку.
                val across = (1 - g) * (1 - g)
                val up = 1 - g * g
                IntOffset((bar.x + (row.x - bar.x) * across - half).toInt(), (bar.y + (row.y - bar.y) * up - half).toInt())
            },
        ) {
            scope.launch {
                if (gone() > 0f) {
                    listState.animateScrollToItem(0)
                    delay(100)
                }
                runCatching { focusRequester.requestFocus() }
                keyboard?.show()
            }
        }
    }

    if (editingFilter) FilterSheet(vm.filter, { vm.filter = it }, { editingFilter = false })
    deleting?.let { record ->
        AppDialogSheet(
            stringResource(R.string.delete_record_title),
            recordDeletionMessage(context, container.store.current, record.id),
            listOf(DialogChoice(stringResource(R.string.delete), Glyphs.Trash) { container.store.deleteRecord(record.id) }),
            onDismiss = { deleting = null },
        )
    }
}

/** Круглая лупа. Стоит рядом с полем поиска, а при прокрутке уходит в шапку. */
@Composable
private fun SearchGlass(modifier: Modifier, onClick: () -> Unit) {
    val c = HamyonTheme.colors
    val label = stringResource(R.string.search_hint_plus)
    Box(
        modifier.size(GlassSize)
            .then(if (c.dark) Modifier else Modifier.shadow(6.dp, CircleShape, ambientColor = Color(0x33203A5A), spotColor = Color(0x33203A5A)))
            .clip(CircleShape)
            .background(c.card)
            .border(BorderStroke(1.dp, c.stroke), CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { Icon(Glyphs.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(22.dp)) }
}

/** Поле поиска, слева — место под лупу, которую рисует экран поверх списка. */
@Composable
private fun SearchRow(search: String, onChange: (String) -> Unit, focusRequester: FocusRequester, gone: () -> Float, onPlace: (Offset) -> Unit) {
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    var focused by remember { mutableStateOf(false) }
    val ink = MaterialTheme.colorScheme.onSurface
    Row(Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(GlassSize).onGloballyPositioned { onPlace(it.positionInRoot() + Offset(it.size.width / 2f, it.size.height / 2f)) })
        Row(
            Modifier
                .weight(1f)
                // Поле тает, пока над ним проходит лупа.
                .graphicsLayer { alpha = (1 - gone() * 1.8f).coerceAtLeast(0f) }
                .heightIn(min = GlassSize)
                .clip(CircleShape)
                .background(ink.copy(alpha = 0.07f))
                .clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) { runCatching { focusRequester.requestFocus() }; keyboard?.show() }
                .padding(start = 16.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicTextField(
                search, onChange,
                Modifier.weight(1f).focusRequester(focusRequester).onFocusChanged { focused = it.isFocused },
                singleLine = true,
                textStyle = LocalTextStyle.current.merge(color = ink),
                cursorBrush = SolidColor(HamyonTheme.colors.accent),
                keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focus.clearFocus(); keyboard?.hide() }),
                decorationBox = { field ->
                    Box {
                        if (search.isEmpty()) Text(stringResource(R.string.search_hint_plus), color = HamyonTheme.colors.note.copy(alpha = 0.55f), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        field()
                    }
                },
            )
            if (focused || search.isNotEmpty()) {
                val close = stringResource(R.string.search_close)
                Box(
                    Modifier.size(36.dp).clip(CircleShape).clickable { onChange(""); focus.clearFocus(); keyboard?.hide() }.semantics { contentDescription = close },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(Modifier.size(20.dp).clip(CircleShape).background(HamyonTheme.colors.note), contentAlignment = Alignment.Center) {
                        Icon(Glyphs.Close, contentDescription = null, tint = HamyonTheme.colors.card, modifier = Modifier.size(14.dp))
                    }
                }
            }
        }
    }
}

/** Сумма в итогах: при крупных числах и шрифте ужимается, а не обрезается. */
@Composable
private fun Total(text: String, color: Color, size: TextUnit = HamyonType.Body) {
    BasicText(
        text, style = LocalTextStyle.current.merge(color = color, fontSize = size, fontWeight = FontWeight.SemiBold),
        maxLines = 1, autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = size),
    )
}

@Composable
private fun TotalColumn(title: String, text: String, color: Color, modifier: Modifier = Modifier, alignment: Alignment.Horizontal = Alignment.Start) {
    Column(modifier, horizontalAlignment = alignment, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, fontSize = HamyonType.Caption, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        Total(text, color)
    }
}

@Composable
private fun SummaryCard(records: List<Record>, book: Book, modifier: Modifier) {
    val income = records.filter { it.type == RecordType.Income }.sumOf { book.inBase(it) }
    val expense = records.filter { it.type == RecordType.Expense }.sumOf { book.inBase(it) }
    val c = HamyonTheme.colors
    val fmt = LocalMoneyFormat.current
    val net = income - expense
    Card(modifier.fillMaxWidth(), radius = 28.dp, padding = PaddingValues(horizontal = 20.dp, vertical = 16.dp)) {
        val got = "+" + fmt.money(income, book.baseCurrency)
        val spent = "−" + fmt.money(expense, book.baseCurrency)
        val left = fmt.money(net, book.baseCurrency)
        // Место делится по длине сумм: при крупном шрифте все три сжимаются поровну, а не пропадает последняя.
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Row(Modifier.weight((got.length + spent.length).toFloat(), fill = false), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                TotalColumn(stringResource(R.string.incomes), got, c.income, Modifier.weight(got.length.toFloat(), fill = false))
                TotalColumn(stringResource(R.string.expenses), spent, c.expense, Modifier.weight(spent.length.toFloat(), fill = false))
            }
            TotalColumn(
                stringResource(R.string.total_net), left, if (net < 0) c.expense else MaterialTheme.colorScheme.onSurface,
                Modifier.weight(left.length.toFloat(), fill = false).padding(start = 16.dp), Alignment.End,
            )
        }
    }
}

/**
 * Период как сумма: было, пришло, ушло, осталось. Без первой строки траты больше дохода выглядят ошибкой,
 * хотя деньги уже лежали на счетах.
 */
@Composable
private fun PeriodResultCard(result: PeriodResult, currency: String, modifier: Modifier) {
    val c = HamyonTheme.colors
    val fmt = LocalMoneyFormat.current
    val plain = MaterialTheme.colorScheme.onSurface
    Card(modifier.fillMaxWidth(), radius = 28.dp, padding = PaddingValues(horizontal = 20.dp, vertical = 16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ResultLine(stringResource(R.string.result_start), fmt.money(result.start, currency), plain)
            ResultLine(stringResource(R.string.result_in), "+" + fmt.money(result.income, currency), c.income)
            ResultLine(stringResource(R.string.result_out), "−" + fmt.money(result.expense, currency), c.expense)
            if (result.other != 0L) ResultLine(stringResource(R.string.result_other), (if (result.other > 0) "+" else "−") + fmt.money(kotlin.math.abs(result.other), currency), plain)
            HorizontalDivider(color = c.stroke)
            ResultLine(stringResource(if (result.isAhead) R.string.result_end_ahead else R.string.result_end), fmt.money(result.end, currency), if (result.end < 0) c.expense else plain)
        }
    }
}

@Composable
private fun ResultLine(title: String, text: String, color: Color) {
    Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(title, Modifier.weight(1f), fontSize = HamyonType.Subhead, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Total(text, color)
    }
}

private fun recordTypeIcon(type: RecordType): String = when (type) {
    RecordType.Expense -> "arrow.up.right"
    RecordType.Income -> "arrow.down.left"
    RecordType.Transfer -> "arrow.left.arrow.right"
}

/** Какие типы, счета, категории и метки показывает список. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilterSheet(filter: RecordFilter, onApply: (RecordFilter) -> Unit, onDismiss: () -> Unit) {
    val book by bookState()
    var draft by remember { mutableStateOf(filter) }
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    fun close(then: () -> Unit) {
        scope.launch { state.hide() }.invokeOnCompletion { cause -> if (cause == null) { then(); onDismiss() } }
    }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = state, containerColor = HamyonTheme.colors.top, shape = HamyonShape.L, dragHandle = null) {
        Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), contentAlignment = Alignment.Center) {
            HeaderCapsule(stringResource(R.string.reset), { close { onApply(RecordFilter()) } }, Modifier.align(Alignment.CenterStart))
            Text(stringResource(R.string.filter), fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
            HeaderCapsule(stringResource(R.string.show), { close { onApply(draft) } }, Modifier.align(Alignment.CenterEnd))
        }
        LazyColumn(Modifier.fillMaxWidth().fillMaxHeight(0.92f).padding(horizontal = 16.dp), contentPadding = PaddingValues(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                FilterSection(stringResource(R.string.filter_types)) {
                    RecordType.entries.forEach { type ->
                        FilterRow(recordTypeTitle(type), recordTypeIcon(type), recordTint(type), type in draft.types) {
                            draft = draft.copy(types = draft.types.symmetric(type))
                        }
                    }
                }
            }
            item {
                FilterSection(stringResource(R.string.filter_accounts)) {
                    book.sortedAccounts(true).forEach { account ->
                        FilterRow(account.name, null, tagColor(account.color), account.id in draft.accountIDs, badge = { AccountBadge(account, 28.dp) }) {
                            draft = draft.copy(accountIDs = draft.accountIDs.symmetric(account.id))
                        }
                    }
                }
            }
            item {
                FilterSection(stringResource(R.string.filter_categories)) {
                    (book.topCategories(CategoryKind.Expense) + book.topCategories(CategoryKind.Income)).forEach { category ->
                        FilterRow(category.name, category.icon, tagColor(category.color), category.id in draft.categoryIDs) {
                            draft = draft.copy(categoryIDs = draft.categoryIDs.symmetric(category.id))
                        }
                    }
                }
            }
            if (book.labels.isNotEmpty()) {
                item {
                    FilterSection(stringResource(R.string.filter_labels)) {
                        book.labels.forEach { label ->
                            FilterRow(label.name, "tag.fill", tagColor(label.color), label.id in draft.labelIDs) {
                                draft = draft.copy(labelIDs = draft.labelIDs.symmetric(label.id))
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun <T> Set<T>.symmetric(item: T): Set<T> = if (item in this) this - item else this + item

@Composable
private fun FilterSection(title: String, rows: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, Modifier.padding(horizontal = 16.dp, vertical = 6.dp), fontSize = HamyonType.Label, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Card(Modifier.fillMaxWidth(), radius = 28.dp, padding = PaddingValues(horizontal = 16.dp)) { DividedColumn(rows) }
    }
}

@Composable
private fun FilterRow(title: String, icon: String?, tint: Color, on: Boolean, badge: (@Composable () -> Unit)? = null, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).semantics { selected = on }.heightIn(min = 48.dp).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (badge != null) badge() else if (icon != null) IconBadge(icon, tint, 28.dp)
        Text(title, Modifier.weight(1f))
        Icon(if (on) Glyphs.RadioOn else Glyphs.Radio, contentDescription = null, tint = if (on) HamyonTheme.colors.accent else MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Месяц сеткой дней, с понедельника: что пришло и ушло в каждый день. Нажатие показывает записи дня. */
@Composable
private fun MonthCalendar(month: Instant, records: List<Record>, book: Book, selected: Instant?, onSelect: (Instant?) -> Unit) {
    val calendar = AppCalendar.current
    val c = HamyonTheme.colors
    val fmt = LocalMoneyFormat.current
    val range = Period(PeriodMode.Month, month).range(calendar)
    val firstWeekday = calendar.at(range.start).dayOfWeek.value - 1 // понедельник — 0
    val dayCount = range.days(calendar)
    val totals = HashMap<Instant, Pair<Long, Long>>()
    for (record in records) {
        if (record.type == RecordType.Transfer) continue
        val value = book.inBase(record)
        val day = record.date.startOfDay
        val (i, e) = totals[day] ?: (0L to 0L)
        totals[day] = if (record.type == RecordType.Income) (i + value) to e else i to (e + value)
    }
    val weekdays = stringResource(R.string.weekdays_short).split(",")
    val today = Instant.now().startOfDay
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(Modifier.padding(bottom = 1.dp)) { weekdays.forEach { Text(it, Modifier.weight(1f), fontSize = HamyonType.Caption, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center) } }
        val cells = List(firstWeekday) { -1 } + (0 until dayCount).toList()
        cells.chunked(7).forEach { week ->
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                week.forEach { offset ->
                    if (offset < 0) {
                        Spacer(Modifier.weight(1f).height(66.dp))
                    } else {
                        val day = calendar.plus(range.start, offset.toLong(), ChronoUnit.DAYS)
                        val (income, expense) = totals[day] ?: (0L to 0L)
                        val isSelected = selected == day
                        val isToday = day == today
                        val spoken = buildList {
                            add(dayTitle(context, day))
                            if (income > 0) add(stringResource(R.string.day_income, fmt.money(income, book.baseCurrency)))
                            if (expense > 0) add(stringResource(R.string.day_expense, fmt.money(expense, book.baseCurrency)))
                        }.joinToString(", ")
                        Column(
                            Modifier
                                .weight(1f).heightIn(min = 66.dp)
                                .clip(HamyonShape.S)
                                .background(if (isSelected) c.accent.copy(alpha = 0.2f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f))
                                .then(if (isToday) Modifier.border(BorderStroke(1.dp, c.accent.copy(alpha = 0.6f)), HamyonShape.S) else Modifier)
                                .clickable { onSelect(if (isSelected) null else day) }
                                .clearAndSetSemantics { contentDescription = spoken; this.selected = isSelected; role = Role.Button; onClick { onSelect(if (isSelected) null else day); true } }
                                .padding(horizontal = 1.dp),
                            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                        ) {
                            Text("${offset + 1}", fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium, color = if (isToday) c.accent else MaterialTheme.colorScheme.onSurface)
                            DaySum(if (income > 0) "+" + fmt.compact(income) else " ", c.income)
                            DaySum(if (expense > 0) "−" + fmt.compact(expense) else " ", c.expense)
                        }
                    }
                }
                repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        if (selected != null) {
            TextButton(onClick = { onSelect(null) }, Modifier.align(Alignment.CenterHorizontally)) {
                Text(stringResource(R.string.show_whole_month), fontSize = HamyonType.Label, fontWeight = FontWeight.SemiBold, color = c.accent)
            }
        }
    }
}

@Composable
private fun DaySum(text: String, color: Color) {
    BasicText(
        text, style = LocalTextStyle.current.merge(color = color, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center),
        maxLines = 1, autoSize = TextAutoSize.StepBased(minFontSize = 6.sp, maxFontSize = 11.sp),
    )
}
