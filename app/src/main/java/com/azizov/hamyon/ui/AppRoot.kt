package com.azizov.hamyon.ui

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.azizov.hamyon.R
import com.azizov.hamyon.logic.AppearanceMode
import com.azizov.hamyon.ui.components.AppBackground
import com.azizov.hamyon.ui.format.MoneyFormat
import com.azizov.hamyon.ui.format.LocalMoneyFormat
import com.azizov.hamyon.ui.screens.AccountDetailScreen
import com.azizov.hamyon.ui.screens.DataBlockedScreen
import com.azizov.hamyon.ui.screens.HomeScreen
import com.azizov.hamyon.ui.screens.OnboardingScreen
import com.azizov.hamyon.ui.screens.RecordFormScreen
import com.azizov.hamyon.ui.screens.RecordsScreen
import com.azizov.hamyon.ui.screens.StatisticsScreen
import com.azizov.hamyon.ui.screens.PlanningScreen
import com.azizov.hamyon.ui.screens.WidgetSettingsScreen
import com.azizov.hamyon.ui.screens.SettingsRoutes
import com.azizov.hamyon.ui.screens.PlanRoutes
import com.azizov.hamyon.ui.screens.NotificationsScreen
import com.azizov.hamyon.ui.screens.LockScreen
import com.azizov.hamyon.ui.screens.openTarget
import com.azizov.hamyon.ui.screens.SyncScreen
import com.azizov.hamyon.ui.screens.PaywallScreen
import com.azizov.hamyon.ui.theme.HamyonTheme

/** Корень интерфейса: тема из настроек, проверка файла данных, первый запуск, вкладки и переходы. */
@Composable
fun AppRoot() {
    val container = LocalContainer.current
    val settings by settingsState()
    val loaded by container.settings.settings.collectAsStateWithLifecycle()
    container.entitlements.isPlus = (com.azizov.hamyon.BuildConfig.DEBUG && settings.debugPlus) || settings.plusPurchased
    val color = if (container.entitlements.allows(settings.themeColor)) settings.themeColor else com.azizov.hamyon.logic.Entitlements.FREE_COLOR
    val appearance = if (container.entitlements.allows(settings.appearance)) settings.appearance else AppearanceMode.Dark

    HamyonTheme(color, appearance) {
        val format = remember(settings.showDecimals, settings.hideAmounts) { MoneyFormat(settings.showDecimals, settings.hideAmounts) }
        androidx.compose.runtime.CompositionLocalProvider(LocalMoneyFormat provides format) {
            if (loaded == null) {
                AppBackground { Box(Modifier.fillMaxSize()) }
            } else {
                val book by bookState()
                val blocked = container.store.blocked
                when {
                    blocked != null -> DataBlockedScreen(blocked)
                    !book.isSetUp -> OnboardingScreen()
                    else -> Box(Modifier.fillMaxSize()) {
                        MainNavigation()
                        val locked by container.locked.collectAsStateWithLifecycle()
                        if (locked && settings.requireUnlock) LockScreen { container.locked.value = false }
                    }
                }
            }
        }
    }
}

@Composable
private fun MainNavigation() {
    val container = LocalContainer.current
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    val isTab = Destination.entries.any { it.route == route }

    // Плановые платежи с автоматикой записываются при открытии и при возврате в приложение.
    LaunchedEffect(Unit) { container.store.runDuePayments() }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { container.store.runDuePayments() }
    val pending by container.pendingTarget.collectAsStateWithLifecycle()

    val navigator = remember(nav) {
        Navigator(
            openRecord = { id, type, account ->
                nav.navigate("record?id=${id ?: ""}&type=${type ?: ""}&account=${account ?: ""}")
            },
            openRoute = { nav.navigate(it) },
            back = { nav.popBackStack() },
            paywall = { feature -> nav.navigate("paywall/${feature ?: "none"}") },
        )
    }
    LaunchedEffect(pending) {
        pending?.let { key ->
            com.azizov.hamyon.logic.NoticeTarget.parse(key)?.let { openTarget(navigator, it) }
            container.pendingTarget.value = null
        }
    }
    androidx.compose.runtime.CompositionLocalProvider(LocalNavigator provides navigator) {
        AppBackground {
            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = { if (isTab) TabBar(nav, route) },
                floatingActionButton = {
                    if (isTab) {
                        FloatingActionButton(onClick = { navigator.openRecord(null, "expense", null) }) {
                            Icon(Icons.Default.Add, contentDescription = stringResource(R.string.new_record))
                        }
                    }
                },
            ) { padding ->
                Graph(nav, navigator, padding, isTab)
            }
        }
    }
}

@Composable
private fun TabBar(nav: NavHostController, route: String?) {
    NavigationBar(containerColor = com.azizov.hamyon.ui.theme.HamyonTheme.colors.card) {
        Destination.entries.forEach { destination ->
            NavigationBarItem(
                selected = route == destination.route,
                onClick = {
                    nav.navigate(destination.route) {
                        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                icon = { Icon(destination.icon, contentDescription = null) },
                label = { Text(stringResource(destination.title)) },
            )
        }
    }
}

@Composable
private fun Graph(nav: NavHostController, navigator: Navigator, padding: PaddingValues, isTab: Boolean) {
    val goTab: (String) -> Unit = { target ->
        nav.navigate(target) {
            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
    NavHost(
        navController = nav,
        startDestination = Destination.Home.route,
        modifier = Modifier.padding(if (isTab) padding else PaddingValues(0.dp)),
        enterTransition = { EnterTransition.None },
        exitTransition = { ExitTransition.None },
    ) {
        composable(Destination.Home.route) {
            HomeScreen(
                onOpenAccount = { nav.navigate("account/$it") },
                onAddAccount = { nav.navigate("accountForm?id=") },
                onCustomize = { nav.navigate("widgets") },
                onTab = goTab,
            )
        }
        composable(Destination.Records.route) { RecordsScreen() }
        composable(Destination.Statistics.route) { StatisticsScreen() }
        composable(Destination.Plans.route) { PlanningScreen() }
        composable("account/{id}", listOf(navArgument("id") { type = NavType.StringType })) {
            AccountDetailScreen(it.arguments?.getString("id").orEmpty(), onBack = { nav.popBackStack() })
        }
        composable("widgets") { WidgetSettingsScreen(onBack = { nav.popBackStack() }) }
        composable(
            "record?id={id}&type={type}&account={account}",
            listOf(
                navArgument("id") { type = NavType.StringType; defaultValue = "" },
                navArgument("type") { type = NavType.StringType; defaultValue = "" },
                navArgument("account") { type = NavType.StringType; defaultValue = "" },
            ),
        ) {
            RecordFormScreen(
                recordId = it.arguments?.getString("id").orEmpty(),
                type = it.arguments?.getString("type").orEmpty(),
                accountId = it.arguments?.getString("account").orEmpty(),
                onClose = { nav.popBackStack() },
            )
        }
        composable("notifications") { NotificationsScreen(onBack = { nav.popBackStack() }) }
        composable("paywall/{feature}", listOf(navArgument("feature") { type = NavType.StringType })) {
            PaywallScreen(it.arguments?.getString("feature").orEmpty(), onBack = { nav.popBackStack() })
        }
        composable("settings/sync") { SyncScreen(onBack = { nav.popBackStack() }) }
        SettingsRoutes(nav)
        PlanRoutes(nav)
    }
}
