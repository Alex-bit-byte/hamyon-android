package com.azizov.hamyon.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.RemoveCircle
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.azizov.hamyon.R
import com.azizov.hamyon.logic.DashboardWidget
import com.azizov.hamyon.logic.HomeChart
import com.azizov.hamyon.logic.home
import com.azizov.hamyon.ui.LocalContainer
import com.azizov.hamyon.ui.LocalNavigator
import com.azizov.hamyon.ui.bookState
import com.azizov.hamyon.ui.components.FooterText
import com.azizov.hamyon.ui.components.FormScreen
import com.azizov.hamyon.ui.components.FormSection
import com.azizov.hamyon.ui.components.ListRow
import com.azizov.hamyon.ui.components.ToggleRow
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
        FormSection(title = stringResource(R.string.widget_balance_trend)) {
            ToggleRow(stringResource(R.string.home_carousel_show), carousel, {
                carousel = it
                if (it && charts.isEmpty()) setCharts(listOf(HomeChart.Balance))
            })
            if (carousel) {
                val order = rememberReorderState(charts) { setCharts(it) }
                order.items.forEach { chart ->
                    key(chart) {
                        ListRow(
                            chartTitle(chart), subtitle = chartPurpose(chart),
                            modifier = Modifier.reorderable(order, chart).raised(order.dragged == chart),
                            leading = { Icon(chartIcon(chart), contentDescription = null, tint = HamyonTheme.colors.accent, modifier = Modifier.size(22.dp)) },
                            trailing = {
                                val remove = stringResource(R.string.home_chart_remove)
                                IconButton(onClick = {
                                    // Без единого графика карусели нет.
                                    if (charts.size == 1) carousel = false
                                    setCharts(charts - chart)
                                }) { Icon(Icons.Rounded.RemoveCircle, contentDescription = remove, tint = HamyonTheme.colors.expense) }
                            },
                        )
                    }
                }
                HomeChart.entries.filter { it !in charts }.forEach { chart ->
                    val allowed = container.entitlements.allows(chart)
                    ListRow(
                        chartTitle(chart), subtitle = chartPurpose(chart),
                        leading = { Icon(chartIcon(chart), contentDescription = null, tint = HamyonTheme.colors.accent, modifier = Modifier.size(22.dp)) },
                        trailing = {
                            Icon(
                                if (allowed) Icons.Rounded.AddCircle else Glyphs.Lock,
                                contentDescription = stringResource(if (allowed) R.string.home_chart_add else R.string.home_chart_locked),
                                tint = if (allowed) HamyonTheme.colors.income else HamyonTheme.colors.note,
                                modifier = Modifier.size(24.dp),
                            )
                        },
                    ) { if (allowed) setCharts(charts + chart) else nav.paywall(null) }
                }
            }
        }
        if (carousel) FooterText(stringResource(R.string.home_carousel_footer))
        val order = rememberReorderState(widgets) { setWidgets(it) }
        FormSection(title = stringResource(R.string.widgets_on_home)) {
            order.items.forEach { widget ->
                key(widget) {
                    ListRow(
                        widgetTitle(widget),
                        modifier = Modifier.reorderable(order, widget).raised(order.dragged == widget),
                        leading = { Icon(IconCatalog.vector(widgetIcon(widget)), contentDescription = null, tint = HamyonTheme.colors.accent) },
                        trailing = {
                            IconButton(onClick = { setWidgets(widgets - widget) }) {
                                Icon(Icons.Rounded.RemoveCircle, contentDescription = stringResource(R.string.remove), tint = HamyonTheme.colors.expense)
                            }
                        },
                    )
                }
            }
        }
        // Вместо «Динамики баланса» теперь карусель выше.
        val hidden = DashboardWidget.entries.filter { it !in widgets && it != DashboardWidget.BalanceTrend }
        if (hidden.isNotEmpty()) {
            FormSection(title = stringResource(R.string.widgets_can_add)) {
                hidden.forEach { widget ->
                    ListRow(
                        widgetTitle(widget),
                        leading = { Icon(IconCatalog.vector(widgetIcon(widget)), contentDescription = null, tint = HamyonTheme.colors.accent) },
                        trailing = { Icon(Icons.Rounded.AddCircle, contentDescription = null, tint = HamyonTheme.colors.income) },
                    ) { setWidgets(widgets + widget) }
                }
            }
        }
    }
}
