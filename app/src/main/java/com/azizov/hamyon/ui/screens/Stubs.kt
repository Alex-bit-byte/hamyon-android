package com.azizov.hamyon.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import com.azizov.hamyon.ui.components.SubScreen
import com.azizov.hamyon.ui.components.TabScreen

@Composable private fun Stub(name: String) = Box(Modifier.fillMaxSize(), Alignment.Center) { Text(name) }

@Composable fun StatisticsScreen() = TabScreen("Статистика") { Stub("Статистика") }
@Composable fun PlanningScreen() = TabScreen("Планы") { Stub("Планы") }
@Composable fun AccountDetailScreen(id: String, onBack: () -> Unit) = SubScreen("Счёт", onBack) { Stub("Счёт $id") }
@Composable fun WidgetSettingsScreen(onBack: () -> Unit) = SubScreen("Главная", onBack) { Stub("Виджеты") }
@Composable fun NotificationsScreen(onBack: () -> Unit) = SubScreen("Уведомления", onBack) { Stub("Уведомления") }
@Composable fun PaywallScreen(feature: String, onBack: () -> Unit) = SubScreen("Подписка", onBack) { Stub("Подписка $feature") }
fun NavGraphBuilder.SettingsRoutes(nav: NavHostController) {
    composable("settings") { SubScreen("Настройки", { nav.popBackStack() }) { Stub("Настройки") } }
    composable("accountForm?id={id}") { SubScreen("Счёт", { nav.popBackStack() }) { Stub("Форма счёта") } }
}
fun NavGraphBuilder.PlanRoutes(nav: NavHostController) {
    composable("plans/{section}") { SubScreen("План", { nav.popBackStack() }) { Stub("План") } }
}
