package com.azizov.hamyon.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.RemoveCircle
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import com.azizov.hamyon.ui.components.AppSwitch
import com.azizov.hamyon.ui.components.Card
import com.azizov.hamyon.ui.theme.HamyonType
import com.azizov.hamyon.R
import com.azizov.hamyon.logic.DashboardWidget
import com.azizov.hamyon.logic.HomeChart
import com.azizov.hamyon.logic.PlusFeature
import com.azizov.hamyon.logic.home
import com.azizov.hamyon.ui.LocalContainer
import com.azizov.hamyon.ui.LocalNavigator
import com.azizov.hamyon.ui.bookState
import com.azizov.hamyon.ui.components.FormScreen
import com.azizov.hamyon.ui.components.ListRow
import com.azizov.hamyon.ui.components.rememberReorderState
import com.azizov.hamyon.ui.components.reorderable
import com.azizov.hamyon.ui.format.Glyphs
import com.azizov.hamyon.ui.format.IconCatalog
import com.azizov.hamyon.ui.settingsState
import com.azizov.hamyon.ui.theme.HamyonTheme

private fun chartIcon(chart: HomeChart): ImageVector = when (chart) {
    HomeChart.Balance -> IconCatalog.vector("chart.line.uptrend.xyaxis")
    HomeChart.Forecast -> IconCatalog.vector("calendar")
    HomeChart.Days -> IconCatalog.vector("chart.bar")
    HomeChart.Pace -> Icons.Rounded.Speed
    HomeChart.Months -> Icons.Rounded.SwapVert
    HomeChart.Categories -> IconCatalog.vector("chart.pie")
}

/** Подложка только у перетаскиваемой строки: у остальных она закрыла бы разделители. */
@Composable
private fun Modifier.raised(dragged: Boolean): Modifier = if (dragged) background(HamyonTheme.colors.card) else this

/** Раздел редактора: заголовок крупнее общего и строки в одной карточке, как на iPhone. */
@Composable
private fun Section(title: String, rows: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, Modifier.padding(horizontal = 16.dp).semantics { heading() }, fontSize = HamyonType.Body, fontWeight = FontWeight.SemiBold, color = HamyonTheme.colors.note)
        Card(Modifier.fillMaxWidth(), padding = PaddingValues(horizontal = 16.dp, vertical = 2.dp)) { Column(content = rows) }
    }
}

/** Черта над строкой, начинается под названием. */
@Composable
private fun Modifier.separated(shown: Boolean = true): Modifier {
    if (!shown) return this
    val color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)
    return drawBehind { drawLine(color, Offset(34.dp.toPx(), 0f), Offset(size.width, 0f), 1.dp.toPx()) }
}

@Composable
private fun RowIcon(icon: ImageVector) = Icon(icon, contentDescription = null, tint = HamyonTheme.colors.accent, modifier = Modifier.size(22.dp))

/** Кружок «−»: сам 32dp, чтобы строки стояли плотно; поле нажатия Compose расширяет сам. */
@Composable
private fun Mark(icon: ImageVector, label: String, tint: Color, onClick: () -> Unit) {
    Box(Modifier.size(32.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(24.dp))
    }
}

/** Закрытый подпиской график: вместо «+» и «−» замок. */
@Composable
private fun LockMark(chart: HomeChart) {
    val nav = LocalNavigator.current
    Mark(Glyphs.Lock, stringResource(R.string.home_chart_locked, chartTitle(chart)), HamyonTheme.colors.note) { nav.paywall(PlusFeature.Overview.name) }
}

/** «Настроить главную»: какие графики в карусели и какие блоки на экране. Ничего не меняется до «Готово». */
@Composable
fun WidgetSettingsScreen(onBack: () -> Unit) {
    val container = LocalContainer.current
    val nav = LocalNavigator.current
    val book by bookState()
    val settings by settingsState()
    // Списки строками: переживают поход на экран подписки и обратно.
    val shownHome = DashboardWidget.home(book.widgets, settings.frequentPlace)
    val before = rememberSaveable {
        listOf(
            (DashboardWidget.BalanceTrend in shownHome).toString(),
            HomeChart.parse(settings.homeCharts).joinToString(",") { it.name },
            shownHome.filter { it != DashboardWidget.BalanceTrend }.joinToString(",") { it.name },
        )
    }
    var carousel by rememberSaveable { mutableStateOf(before[0].toBoolean()) }
    var chartNames by rememberSaveable { mutableStateOf(before[1]) }
    var widgetNames by rememberSaveable { mutableStateOf(before[2]) }
    val charts = chartNames.split(",").mapNotNull { name -> HomeChart.entries.firstOrNull { it.name == name } }
    val widgets = widgetNames.split(",").mapNotNull { name -> DashboardWidget.entries.firstOrNull { it.name == name } }
    fun setCharts(list: List<HomeChart>) { chartNames = list.joinToString(",") { it.name } }
    fun setWidgets(list: List<DashboardWidget>) { widgetNames = list.joinToString(",") { it.name } }

    fun save() {
        container.settings.update { it.copy(homeCharts = charts.map { chart -> chart.name }) }
        val place = container.store.setWidgets((if (carousel) listOf(DashboardWidget.BalanceTrend) else emptyList()) + widgets)
        container.settings.update { it.copy(frequentPlace = place) }
        onBack()
    }

    FormScreen(
        stringResource(R.string.widgets_title), onBack, onSave = ::save, saveLabel = stringResource(R.string.done), isNew = false,
        dirty = listOf(carousel.toString(), chartNames, widgetNames) != before,
    ) {
        Section(stringResource(R.string.widget_balance_trend)) {
            val show = stringResource(R.string.home_carousel_show)
            val toggle: (Boolean) -> Unit = {
                carousel = it
                if (it && charts.isEmpty()) setCharts(listOf(HomeChart.Balance))
            }
            ListRow(
                show, modifier = Modifier.toggleable(carousel, role = Role.Switch, onValueChange = toggle),
                leading = { RowIcon(chartIcon(HomeChart.Balance)) },
                trailing = { AppSwitch(carousel, null) },
            )
            if (carousel) {
                val order = rememberReorderState(charts) { setCharts(it) }
                order.items.forEach { chart ->
                    key(chart) {
                        ListRow(
                            chartTitle(chart), subtitle = chartPurpose(chart),
                            modifier = Modifier.reorderable(order, chart).raised(order.dragged == chart).separated(),
                            leading = { RowIcon(chartIcon(chart)) },
                            trailing = {
                                if (!container.entitlements.allows(chart)) LockMark(chart)
                                else Mark(Icons.Rounded.RemoveCircle, stringResource(R.string.home_chart_remove), HamyonTheme.colors.expense) {
                                    // Без единого графика карусели нет.
                                    if (charts.size == 1) carousel = false
                                    setCharts(charts - chart)
                                }
                            },
                        )
                    }
                }
                HomeChart.entries.filter { it !in charts }.forEach { chart ->
                    val allowed = container.entitlements.allows(chart)
                    ListRow(
                        chartTitle(chart), subtitle = chartPurpose(chart), modifier = Modifier.separated(),
                        leading = { RowIcon(chartIcon(chart)) },
                        trailing = {
                            if (!allowed) LockMark(chart)
                            else Mark(Icons.Rounded.AddCircle, stringResource(R.string.home_chart_add), HamyonTheme.colors.income) { setCharts(charts + chart) }
                        },
                    ) { if (allowed) setCharts(charts + chart) else nav.paywall(PlusFeature.Overview.name) }
                }
            }
        }
        if (carousel) {
            Text(stringResource(R.string.home_carousel_footer), Modifier.padding(horizontal = 16.dp), fontSize = HamyonType.Body, color = HamyonTheme.colors.note)
        }
        val order = rememberReorderState(widgets) { setWidgets(it) }
        Section(stringResource(R.string.widgets_on_home)) {
            order.items.forEachIndexed { index, widget ->
                key(widget) {
                    ListRow(
                        widgetTitle(widget),
                        modifier = Modifier.reorderable(order, widget).raised(order.dragged == widget).separated(index > 0),
                        leading = { RowIcon(IconCatalog.vector(widgetIcon(widget))) },
                        trailing = { Mark(Icons.Rounded.RemoveCircle, stringResource(R.string.remove), HamyonTheme.colors.expense) { setWidgets(widgets - widget) } },
                    )
                }
            }
        }
        // Вместо «Динамики баланса» теперь карусель выше.
        val hidden = DashboardWidget.entries.filter { it !in widgets && it != DashboardWidget.BalanceTrend }
        if (hidden.isNotEmpty()) {
            Section(stringResource(R.string.widgets_can_add)) {
                hidden.forEachIndexed { index, widget ->
                    ListRow(
                        widgetTitle(widget), modifier = Modifier.separated(index > 0),
                        leading = { RowIcon(IconCatalog.vector(widgetIcon(widget))) },
                        trailing = { Icon(Icons.Rounded.AddCircle, contentDescription = null, tint = HamyonTheme.colors.income, modifier = Modifier.padding(horizontal = 4.dp).size(24.dp)) },
                    ) { setWidgets(widgets + widget) }
                }
            }
        }
    }
}
