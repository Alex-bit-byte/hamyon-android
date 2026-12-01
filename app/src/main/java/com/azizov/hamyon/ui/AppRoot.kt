package com.azizov.hamyon.ui

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.unit.sp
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
import androidx.compose.runtime.setValue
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

/** Заставка показывается один раз за запуск процесса. */
private var splashShown = false

/** Корень интерфейса: тема из настроек, проверка файла данных, первый запуск, вкладки и переходы. */
@Composable
fun AppRoot() {
    val container = LocalContainer.current
    val settings by settingsState()
    val loaded by container.settings.settings.collectAsStateWithLifecycle()
    container.entitlements.isPlus = com.azizov.hamyon.BuildConfig.TEST_PLUS || (com.azizov.hamyon.BuildConfig.DEBUG && settings.debugPlus) || settings.plusPurchased
    val color = if (container.entitlements.allows(settings.themeColor)) settings.themeColor else com.azizov.hamyon.logic.Entitlements.FREE_COLOR
    val appearance = if (container.entitlements.allows(settings.appearance)) settings.appearance else AppearanceMode.Dark
    // Значок на рабочем экране следует режиму оформления в приложении: тёмный и чёрный дают тёмный значок.
    val appContext = androidx.compose.ui.platform.LocalContext.current.applicationContext
    androidx.compose.runtime.LaunchedEffect(appearance, loaded != null) {
        if (loaded != null) com.azizov.hamyon.system.LauncherIcon.apply(appContext, appearance == AppearanceMode.Dark || appearance == AppearanceMode.Black)
    }

    HamyonTheme(color, appearance) {
        var splash by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(!splashShown) }
        val format = remember(settings.showDecimals, settings.hideAmounts) { MoneyFormat(settings.showDecimals, settings.hideAmounts) }
        androidx.compose.runtime.CompositionLocalProvider(LocalMoneyFormat provides format) {
            Box(Modifier.fillMaxSize()) {
            if (loaded == null) {
                AppBackground { Box(Modifier.fillMaxSize()) }
            } else {
                val book by bookState()
                val blocked = container.store.blocked
                when {
                    blocked != null -> DataBlockedScreen(blocked)
                    !book.isSetUp && !settings.introSeen -> com.azizov.hamyon.ui.screens.IntroScreen { container.settings.update { it.copy(introSeen = true) } }
                    !book.isSetUp -> OnboardingScreen()
                    else -> Box(Modifier.fillMaxSize()) {
                        MainNavigation()
                        val locked by container.locked.collectAsStateWithLifecycle()
                        if (locked && settings.requireUnlock) LockScreen { container.locked.value = false }
                    }
                }
            }
            if (splash) com.azizov.hamyon.ui.components.SplashOverlay { splash = false; splashShown = true }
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
                nav.navigate("record?id=${id ?: ""}&type=${type ?: ""}&account=${account ?: ""}") { launchSingleTop = true }
            },
            openRoute = { nav.navigate(it) { launchSingleTop = true } },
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
                bottomBar = { if (isTab) FloatingTabBar(nav, route) { navigator.openRecord(null, "expense", null) } },
            ) { padding ->
                Graph(nav, navigator, padding, isTab)
            }
        }
    }
}

/**
 * Плавающая панель вкладок, как на iPhone: таблетка с четырьмя вкладками и отдельная круглая кнопка «+»,
 * на полупрозрачной подложке с тонкой линией.
 */
@Composable
private fun FloatingTabBar(nav: NavHostController, route: String?, onAdd: () -> Unit) {
    val c = com.azizov.hamyon.ui.theme.HamyonTheme.colors
    val glass = c.card.copy(alpha = 0.92f)
    val pill = androidx.compose.foundation.shape.RoundedCornerShape(32.dp)
    androidx.compose.foundation.layout.Row(
        Modifier
            .fillMaxWidth()
            .androidx_navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp),
    ) {
        androidx.compose.foundation.layout.Row(
            Modifier
                .weight(1f)
                .shadow(8.dp, pill, ambientColor = Color.Black.copy(alpha = 0.2f), spotColor = Color.Black.copy(alpha = 0.2f))
                .clip(pill)
                .background(glass)
                .border(androidx.compose.foundation.BorderStroke(1.dp, c.stroke), pill)
                .padding(4.dp),
        ) {
            Destination.entries.forEach { destination ->
                val selected = route == destination.route
                androidx.compose.foundation.layout.Column(
                    Modifier
                        .weight(1f)
                        .clip(androidx.compose.foundation.shape.RoundedCornerShape(28.dp))
                        .background(if (selected) c.accent.copy(alpha = 0.18f) else Color.Transparent)
                        .clickable {
                            nav.navigate(destination.route) {
                                popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                        .padding(vertical = 8.dp),
                    horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
                ) {
                    Icon(destination.icon, contentDescription = null, tint = if (selected) c.accent else MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        stringResource(destination.title), fontSize = 11.sp, maxLines = 1,
                        color = if (selected) c.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (selected) androidx.compose.ui.text.font.FontWeight.SemiBold else androidx.compose.ui.text.font.FontWeight.Normal,
                    )
                }
            }
        }
        androidx.compose.foundation.layout.Box(
            Modifier
                .shadow(8.dp, androidx.compose.foundation.shape.CircleShape, ambientColor = Color.Black.copy(alpha = 0.2f), spotColor = Color.Black.copy(alpha = 0.2f))
                .size(60.dp)
                .clip(androidx.compose.foundation.shape.CircleShape)
                .background(glass)
                .border(androidx.compose.foundation.BorderStroke(1.dp, c.stroke), androidx.compose.foundation.shape.CircleShape)
                .clickable(onClick = onAdd),
            contentAlignment = androidx.compose.ui.Alignment.Center,
        ) {
            Icon(com.azizov.hamyon.ui.format.Glyphs.Plus, contentDescription = stringResource(R.string.new_record), tint = c.accent, modifier = Modifier.size(28.dp))
        }
    }
}

private fun Modifier.androidx_navigationBarsPadding(): Modifier = this.navigationBarsPadding()

private val sheetRoutes = listOf(
    "record", "accountForm", "budgetForm", "plannedForm", "goalForm", "goalMoney", "debtForm", "repayment",
    "loanForm", "loanExtra", "smartBudget", "currencyForm", "categoryForm", "labelForm", "templateForm", "widgets", "paywall",
)

private fun isSheet(route: String?): Boolean = route != null && sheetRoutes.any { route == it || route.startsWith("$it?") || route.startsWith("$it/") }

private fun isTab(route: String?): Boolean = Destination.entries.any { it.route == route }

private val SheetIn = androidx.compose.animation.core.CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
private val SheetOut = androidx.compose.animation.core.CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)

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
        // Переходы как на iPhone: формы выезжают снизу листом, экраны — сдвигом вбок, вкладки — без анимации.
        enterTransition = {
            val to = targetState.destination.route
            val from = initialState.destination.route
            when {
                isSheet(to) -> slideInVertically(tween(300, easing = SheetIn)) { it }
                isTab(to) && isTab(from) -> EnterTransition.None
                else -> slideInHorizontally(tween(280, easing = SheetIn)) { it }
            }
        },
        exitTransition = {
            val to = targetState.destination.route
            val from = initialState.destination.route
            when {
                isSheet(to) -> ExitTransition.None
                isTab(to) && isTab(from) -> ExitTransition.None
                else -> slideOutHorizontally(tween(280, easing = SheetIn)) { -it / 3 }
            }
        },
        popEnterTransition = {
            val to = targetState.destination.route
            val from = initialState.destination.route
            when {
                isSheet(from) -> EnterTransition.None
                isTab(to) && isTab(from) -> EnterTransition.None
                else -> slideInHorizontally(tween(280, easing = SheetIn)) { -it / 3 }
            }
        },
        popExitTransition = {
            val to = targetState.destination.route
            val from = initialState.destination.route
            when {
                isSheet(from) -> slideOutVertically(tween(240, easing = SheetOut)) { it }
                isTab(to) && isTab(from) -> ExitTransition.None
                else -> slideOutHorizontally(tween(240, easing = SheetOut)) { it }
            }
        },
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
            "record?id={id}&type={type}&account={account}&suggestion={suggestion}",
            listOf(
                navArgument("id") { type = NavType.StringType; defaultValue = "" },
                navArgument("type") { type = NavType.StringType; defaultValue = "" },
                navArgument("account") { type = NavType.StringType; defaultValue = "" },
                navArgument("suggestion") { type = NavType.StringType; defaultValue = "" },
            ),
        ) {
            RecordFormScreen(
                recordId = it.arguments?.getString("id").orEmpty(),
                type = it.arguments?.getString("type").orEmpty(),
                accountId = it.arguments?.getString("account").orEmpty(),
                suggestionId = it.arguments?.getString("suggestion").orEmpty(),
                onClose = { nav.popBackStack() },
            )
        }
        composable("notifications") { NotificationsScreen(onBack = { nav.popBackStack() }) }
        composable("paywall/{feature}", listOf(navArgument("feature") { type = NavType.StringType })) {
            PaywallScreen(it.arguments?.getString("feature").orEmpty(), onBack = { nav.popBackStack() })
        }
        composable("settings/sync") { SyncScreen(onBack = { nav.popBackStack() }) }
        composable("settings/bank") { com.azizov.hamyon.ui.screens.BankScreen(onBack = { nav.popBackStack() }) }
        SettingsRoutes(nav)
        PlanRoutes(nav)
    }
}
