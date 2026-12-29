package com.azizov.hamyon.ui.screens

import com.azizov.hamyon.logic.GuideStep
import com.azizov.hamyon.ui.guide.guideMark
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.azizov.hamyon.R
import com.azizov.hamyon.logic.Account
import com.azizov.hamyon.logic.Book
import com.azizov.hamyon.logic.Id
import com.azizov.hamyon.logic.Minor
import com.azizov.hamyon.logic.PlusFeature
import com.azizov.hamyon.logic.balance
import com.azizov.hamyon.logic.balancesByCurrency
import com.azizov.hamyon.logic.sortedAccounts
import com.azizov.hamyon.ui.LocalContainer
import com.azizov.hamyon.ui.LocalNavigator
import com.azizov.hamyon.ui.components.ReorderState
import com.azizov.hamyon.ui.components.rememberReorderState
import com.azizov.hamyon.ui.components.reorderable
import com.azizov.hamyon.ui.format.Glyphs
import com.azizov.hamyon.ui.format.IconCatalog
import com.azizov.hamyon.ui.format.LocalMoneyFormat
import com.azizov.hamyon.ui.settingsState
import com.azizov.hamyon.ui.theme.HamyonTheme
import com.azizov.hamyon.ui.theme.tagColor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Открыть форму нового счёта, а без места на бесплатном — предложить подписку. */
@Composable
internal fun rememberAddAccount(book: Book, onAdd: () -> Unit): () -> Unit {
    val container = LocalContainer.current
    val nav = LocalNavigator.current
    return { if (container.entitlements.canAdd(PlusFeature.Accounts, book)) onAdd() else nav.paywall("Accounts") }
}

/**
 * «Мои счета» на главной: плашка с деньгами по валютам раскрывает и закрывает ряд плиток, листаемый страницами,
 * и кнопку нового счёта; «Все счета» открывает полный список. Высота не зависит от того, сколько счетов.
 */
@Composable
fun HomeAccounts(book: Book, onOpen: (String) -> Unit, onAdd: () -> Unit) {
    val container = LocalContainer.current
    val nav = LocalNavigator.current
    val settings by settingsState()
    val haptic = LocalHapticFeedback.current
    val c = HamyonTheme.colors
    val accounts = book.sortedAccounts()
    // С одним счётом складывать и сворачивать нечего.
    val several = accounts.size > 1
    val open = !settings.accountsFolded || !several
    val add = rememberAddAccount(book, onAdd)
    val height = animateFloatAsState(if (open) 1f else 0f, spring(dampingRatio = 0.88f, stiffness = 224f), label = "folded")

    Column {
        Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.home_my_accounts), Modifier.weight(1f).semantics { heading() }, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            if (several) {
                Row(Modifier.clickable(role = Role.Button) { nav.openRoute("accounts") }, verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.home_all_accounts), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = c.accent)
                    Icon(Glyphs.Right, contentDescription = null, tint = c.accent, modifier = Modifier.padding(start = 2.dp).size(16.dp))
                }
            }
        }
        if (several) {
            AccountsBar(accounts.size, currencyNote(book), open) {
                haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                container.settings.update { it.copy(accountsFolded = !it.accountsFolded) }
            }
        }
        // Всегда на месте, только закрыты в ноль: плитки складываются по одной, и открытая страница сохраняется.
        Box(
            Modifier.fillMaxWidth()
                // Обрезается то, что ниже открывающегося края; по бокам плиткам есть путь до краёв экрана.
                .drawWithContent { clipRect(-16.dp.toPx(), -32.dp.toPx(), size.width + 16.dp.toPx(), size.height) { this@drawWithContent.drawContent() } }
                .layout { measurable, constraints ->
                    val placeable = measurable.measure(constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity))
                    val shown = (placeable.height * height.value.coerceAtLeast(0f)).toInt()
                    layout(placeable.width, shown) { if (shown > 0) placeable.place(0, 0) }
                }
                .then(if (open) Modifier else Modifier.clearAndSetSemantics {}),
        ) {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                // Три на телефоне, больше там, где есть место.
                val perPage = if (maxWidth > 600.dp) minOf(6, (maxWidth / 170.dp).toInt()) else 3
                Column(Modifier.padding(top = if (several) 10.dp else 0.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (accounts.isNotEmpty()) AccountPages(book, accounts, perPage, open, onOpen)
                    val label = stringResource(R.string.add_account)
                    Row(
                        Modifier.fillMaxWidth()
                            .guideMark(GuideStep.Account)
                            .unfolding(open, perPage)
                            .clip(RoundedCornerShape(14.dp))
                            .background(c.accent.copy(alpha = 0.12f))
                            .clickable(enabled = open, role = Role.Button, onClick = add)
                            .heightIn(min = 44.dp)
                            .semantics(mergeDescendants = true) { contentDescription = label },
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Glyphs.Plus, contentDescription = null, tint = c.accent, modifier = Modifier.size(20.dp))
                        Text(stringResource(R.string.account), Modifier.padding(start = 6.dp), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = c.accent)
                    }
                }
            }
        }
    }
}

/** «46 332,86 смн · 2 600 $». Ничего, если все деньги в основной валюте: эта сумма уже вверху экрана. */
@Composable
private fun currencyNote(book: Book): String? {
    val fmt = LocalMoneyFormat.current
    val sums = remember(book) { book.balancesByCurrency() }
    if (sums.none { it.currency != book.baseCurrency }) return null
    val shown = sums.take(3).joinToString(" · ") { fmt.money(it.amount, it.currency) }
    return if (sums.size > 3) stringResource(R.string.home_accounts_more, shown, sums.size - 3) else shown
}

/** Сколько счетов и деньги по валютам: цветная над открытыми плитками, обычная карточка, когда они сложены. */
@Composable
private fun AccountsBar(count: Int, note: String?, open: Boolean, onClick: () -> Unit) {
    val c = HamyonTheme.colors
    val colored = animateFloatAsState(if (open) 1f else 0f, spring(dampingRatio = 0.9f, stiffness = 224f), label = "bar")
    val turn = animateFloatAsState(if (open) 180f else 0f, spring(dampingRatio = 0.88f, stiffness = 224f), label = "chevron")
    val ink = if (open) c.heroInk else MaterialTheme.colorScheme.onSurface
    val hint = stringResource(if (open) R.string.home_accounts_hide else R.string.home_accounts_show)
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
            .drawBehind {
                val radius = CornerRadius(18.dp.toPx())
                val v = colored.value.coerceIn(0f, 1f)
                // Обе плашки всегда на месте, одна перетекает в другую.
                drawRoundRect(c.card, cornerRadius = radius)
                drawRoundRect(Brush.horizontalGradient(listOf(c.hero[0], c.hero[1])), cornerRadius = radius, alpha = v)
                drawRoundRect(c.stroke, cornerRadius = radius, style = Stroke(2.dp.toPx()), alpha = if (!c.heroColored) 1f else 1f - v)
            }
            .clickable(onClickLabel = hint, role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier.size(40.dp).clip(CircleShape).background(if (open) ink.copy(alpha = 0.16f) else c.accent.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Rounded.Layers, contentDescription = null, tint = if (open) ink else c.accent, modifier = Modifier.size(22.dp)) }
        Column(Modifier.weight(1f)) {
            Text(pluralStringResource(R.plurals.home_accounts_count, count, count), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = ink, maxLines = 1)
            if (note != null) Box(Modifier.shrinkToFit()) {
                Text(note, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = if (open) ink.copy(alpha = 0.88f) else c.note, maxLines = 1, softWrap = false)
            }
        }
        Icon(Glyphs.Down, contentDescription = null, tint = if (open) ink else c.note, modifier = Modifier.size(22.dp).graphicsLayer { rotationZ = turn.value })
    }
}

/** Плитка выезжает из-под плашки, каждая чуть позже соседней, и складывается быстрее. */
@Composable
private fun Modifier.unfolding(open: Boolean, order: Int): Modifier {
    val progress = remember { Animatable(if (open) 1f else 0f) }
    LaunchedEffect(open) {
        if (open) {
            delay(30L + 60L * order)
            progress.animateTo(1f, spring(dampingRatio = 0.68f, stiffness = 130f))
        } else {
            delay(30L * maxOf(0, 3 - order))
            progress.animateTo(0f, tween(200, easing = FastOutLinearInEasing))
        }
    }
    return graphicsLayer {
        val p = progress.value
        transformOrigin = TransformOrigin(0.5f, 0f)
        rotationX = -70f * (1 - p)
        cameraDistance = 16f
        scaleX = 0.86f + 0.14f * p
        scaleY = 0.86f + 0.14f * p
        translationY = -24.dp.toPx() * (1 - p)
        alpha = p.coerceIn(0f, 1f)
    }
}

/** Плитки по страницам, и точки под ними. */
@Composable
private fun AccountPages(book: Book, accounts: List<Account>, size: Int, open: Boolean, onOpen: (String) -> Unit) {
    val container = LocalContainer.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val balances = remember(book) { book.accounts.associate { it.id to book.balance(it.id) } }
    val byId = accounts.associateBy { it.id }
    val reorder = rememberReorderState(accounts.map { it.id }) { container.store.moveAccounts(it) }
    LaunchedEffect(reorder.dragged) { if (reorder.dragged != null) haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
    val pages = reorder.items.chunked(size)
    val pager = rememberPagerState { pages.size }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        HorizontalPager(pager, Modifier.fullBleed(), userScrollEnabled = pages.size > 1, verticalAlignment = Alignment.Top) { page ->
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val ids = pages.getOrNull(page).orEmpty()
                ids.forEachIndexed { column, id ->
                    val account = byId[id] ?: return@forEachIndexed
                    key(id) {
                        // Первая плитка — то, на что гид показывает, пока счёт один.
                        Box(Modifier.weight(1f).then(if (page == 0 && column == 0) Modifier.guideMark(GuideStep.Cash) else Modifier).unfolding(open, column)) {
                            AccountTile(account, balances[id] ?: 0, reorder, open) { onOpen(id.toString()) }
                        }
                    }
                }
                // Неполная последняя страница держит плитки той же ширины.
                if (pages.size > 1) repeat(size - ids.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        if (pages.size > 1) {
            Box(Modifier.unfolding(open, size)) {
                PagerDots(pages.size, pager.currentPage, label = { stringResource(R.string.home_accounts_page, it + 1) }) {
                    scope.launch { pager.animateScrollToPage(it) }
                }
            }
        }
    }
}

/** Плитка цвета самого счёта: на телефоне в ряд входят три. Число и валюта на своих строках. */
@Composable
private fun AccountTile(account: Account, balance: Minor, reorder: ReorderState<Id>, open: Boolean, onClick: () -> Unit) {
    val c = HamyonTheme.colors
    val tint = tagColor(account.color)
    val text = LocalMoneyFormat.current.money(balance, account.currency)
    val cut = text.indexOfLast { it.isDigit() || it == '•' }.let { if (it < 0) text.length else it + 1 }
    val ink = if (balance < 0) c.expense else MaterialTheme.colorScheme.onSurface
    val hidden = stringResource(R.string.home_not_in_stats)
    Column(
        Modifier.fillMaxWidth()
            .reorderable(reorder, account.id)
            .clip(RoundedCornerShape(18.dp))
            .background(c.card)
            .background(tint.copy(alpha = 0.14f))
            // Отпускание после перетаскивания не должно открывать счёт.
            .clickable(enabled = open) { if (reorder.dragged == null) onClick() }
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(Modifier.fillMaxWidth().height(22.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(IconCatalog.accountKind(account.kind), contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            Spacer(Modifier.weight(1f))
            if (account.excludedFromStats) Icon(Glyphs.EyeSlash, contentDescription = hidden, tint = c.note, modifier = Modifier.size(14.dp))
        }
        Text(account.name, fontSize = 12.sp, color = c.note, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Column {
            Box(Modifier.shrinkToFit()) { Text(text.substring(0, cut), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = ink, maxLines = 1, softWrap = false) }
            Text(text.substring(cut).trim(), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = ink, maxLines = 1)
        }
    }
}
