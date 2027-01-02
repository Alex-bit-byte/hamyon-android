package com.azizov.hamyon.ui

import com.azizov.hamyon.ui.guide.GuideOverlay
import com.azizov.hamyon.ui.guide.guideStep
import com.azizov.hamyon.ui.guide.underGuide
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.input.nestedscroll.nestedScroll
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
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.azizov.hamyon.ui.components.glass
import com.kyant.backdrop.backdrops.layerBackdrop
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import com.azizov.hamyon.ui.format.MoneyFormat
import com.azizov.hamyon.ui.format.LocalMoneyFormat
import com.azizov.hamyon.ui.screens.AccountDetailScreen
import com.azizov.hamyon.ui.screens.AllAccountsScreen
import com.azizov.hamyon.ui.screens.FrequentWizard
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
import com.azizov.hamyon.ui.screens.ProfileScreen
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
    // Значок на рабочем экране меняется не здесь, а при выходе из приложения (`MainActivity.onStop`).
    val appContext = androidx.compose.ui.platform.LocalContext.current.applicationContext
    androidx.compose.runtime.LaunchedEffect(appearance, loaded != null) {
        if (loaded != null) {
            com.azizov.hamyon.system.applyAppNightMode(appContext, appearance)
        }
    }

    // Смена языка без пересоздания экрана: новые настройки под корнем перерисовывают всё дерево, а ресурсы
    // на новом языке отдаёт сама активити.
    val systemConfiguration = androidx.compose.ui.platform.LocalConfiguration.current
    val spoken = com.azizov.hamyon.logic.Language.current
    val configuration = remember(systemConfiguration, spoken) {
        android.content.res.Configuration(systemConfiguration).apply { setLocales(android.os.LocaleList(com.azizov.hamyon.system.AppLocale.of(spoken))) }
    }
    val rootContext = androidx.compose.ui.platform.LocalContext.current
    androidx.compose.runtime.CompositionLocalProvider(
        androidx.compose.ui.platform.LocalConfiguration provides configuration,
        androidx.compose.ui.platform.LocalResources provides remember(configuration) { rootContext.resources },
    ) {
    HamyonTheme(color, appearance) {
        // Значки в системных панелях следуют теме приложения; экран при смене темы не пересоздаётся.
        val dark = com.azizov.hamyon.ui.theme.HamyonTheme.colors.dark
        val activity = androidx.activity.compose.LocalActivity.current as? androidx.activity.ComponentActivity
        val heroShown = remember { androidx.compose.runtime.mutableStateOf(false) }
        val heroColored = com.azizov.hamyon.ui.theme.HamyonTheme.colors.heroColored
        var splash by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(!splashShown) }
        androidx.compose.runtime.LaunchedEffect(dark, activity, heroShown.value, heroColored, splash) {
            val clear = android.graphics.Color.TRANSPARENT
            val bars = if (dark) androidx.activity.SystemBarStyle.dark(clear) else androidx.activity.SystemBarStyle.light(clear, clear)
            // Над цветным верхом главной часы и значки всегда белые; у белой темы верх светлый, и они как везде.
            val top = if (heroShown.value && heroColored && !splash) androidx.activity.SystemBarStyle.dark(clear) else bars
            activity?.enableEdgeToEdge(statusBarStyle = top, navigationBarStyle = bars)
        }
        val format = remember(settings.showDecimals, settings.hideAmounts, spoken) { MoneyFormat(settings.showDecimals, settings.hideAmounts) }
        val splashTarget = remember { com.azizov.hamyon.ui.components.SplashTarget(splashShown) }
        androidx.compose.runtime.CompositionLocalProvider(
            LocalMoneyFormat provides format, com.azizov.hamyon.ui.screens.LocalHeroStatusBar provides heroShown, com.azizov.hamyon.ui.components.LocalSplashTarget provides splashTarget,
        ) {
            Box(Modifier.fillMaxSize()) {
            SignInHost()
            if (loaded == null) {
                AppBackground { Box(Modifier.fillMaxSize()) }
            } else {
                val book by bookState()
                val blocked = container.store.blocked
                // Стрелка «Назад» с выбора валюты возвращает на ту страницу вступления, с которой ушли.
                var replayingIntro by rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
                var introPage by rememberSaveable { androidx.compose.runtime.mutableIntStateOf(0) }
                LaunchedEffect(book.isSetUp) { if (book.isSetUp) replayingIntro = false }
                if (blocked == null && !book.isSetUp) com.azizov.hamyon.ui.screens.StartNewsFromHere()
                when {
                    blocked != null -> DataBlockedScreen(blocked)
                    // Первый запуск: вступление, выбор валюты, предложение напоминаний (и после копии или входа).
                    !book.isSetUp && (!settings.introSeen || replayingIntro) -> com.azizov.hamyon.ui.screens.IntroScreen(
                        start = introPage.takeIf { replayingIntro },
                    ) { page ->
                        introPage = page
                        replayingIntro = false
                        container.settings.update { it.copy(introSeen = true) }
                    }
                    !book.isSetUp -> OnboardingScreen(onBack = { replayingIntro = true })
                    settings.remindersOffered == false -> com.azizov.hamyon.ui.screens.ReminderOfferScreen()
                    else -> Box(Modifier.fillMaxSize()) {
                        val locked by container.locked.collectAsStateWithLifecycle()
                        MainNavigation(covered = splash || (locked && settings.requireUnlock))
                        if (locked && settings.requireUnlock) LockScreen(
                            onNothingToCheck = {
                                container.locked.value = false
                                if (container.openedWithoutCheck.value == null) container.openedWithoutCheck.value = true
                            },
                        ) { container.locked.value = false }
                        val opened by container.openedWithoutCheck.collectAsStateWithLifecycle()
                        if (opened == true) com.azizov.hamyon.ui.components.MessageDialog(
                            stringResource(R.string.unlock_no_passcode), { container.openedWithoutCheck.value = false }, title = stringResource(R.string.unlock_no_passcode_title),
                        )
                    }
                }
            }
            if (splash) com.azizov.hamyon.ui.components.SplashOverlay(ready = loaded != null) { splash = false; splashShown = true; splashTarget.landed = true }
            }
        }
    }
    }
}

@Composable
private fun MainNavigation(covered: Boolean) {
    val container = LocalContainer.current
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    val isTab = Destination.entries.any { it.route == route }

    FormGateEffect(nav)
    // Плановые платежи с автоматикой записываются при открытии и при возврате в приложение.
    LaunchedEffect(Unit) { container.store.runDuePayments() }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { container.store.runDuePayments() }
    val pending by container.pendingTarget.collectAsStateWithLifecycle()

    val navigator = remember(nav) {
        Navigator(
            openRecord = { id, type, account ->
                nav.navigate("record?id=${id ?: ""}&type=${type ?: ""}&account=${account ?: ""}") { launchSingleTop = true }
            },
            // Вкладка уже в стопке (гид из настроек зовёт на главную) — возвращаемся к ней, а не кладём копию сверху.
            openRoute = { if (!(isTab(it) && nav.popBackStack(it, false))) nav.navigate(it) { launchSingleTop = true } },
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
    val widget by container.pendingWidget.collectAsStateWithLifecycle()
    LaunchedEffect(widget) {
        when (val request = widget ?: return@LaunchedEffect) {
            is com.azizov.hamyon.system.WidgetRequest.Record -> nav.navigate("record?type=${request.type}&amount=${request.amount}") { launchSingleTop = true }
            is com.azizov.hamyon.system.WidgetRequest.Quick -> runQuickAction(request.action, container, navigator)
            is com.azizov.hamyon.system.WidgetRequest.Screen -> navigator.openRoute(request.route)
        }
        container.pendingWidget.value = null
    }
    androidx.compose.runtime.CompositionLocalProvider(LocalNavigator provides navigator) {
        val backdrop = com.kyant.backdrop.backdrops.rememberLayerBackdrop()
        val barInset = 76.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val quick = remember { QuickMenuState() }
        val settings by settingsState()
        val quickActions = remember(settings.quickActions) { com.azizov.hamyon.logic.QuickActions.parse(settings.quickActions) }
        LaunchedEffect(isTab) { if (!isTab) quick.close() }
        val foldAfter = with(androidx.compose.ui.platform.LocalDensity.current) { 24.dp.toPx() }
        val collapse = remember { BarCollapse(foldAfter) }
        LaunchedEffect(route) { collapse.minimized = false }
        // Под гидом панель не прячется: он показывает на её кнопки.
        collapse.pinned = guideStep() != null
        // Содержимое и фон записываются в слой, а панель вкладок лежит поверх и рисует стекло из этого слоя.
        androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) {
            androidx.compose.foundation.layout.Box(Modifier.fillMaxSize().nestedScroll(collapse).layerBackdrop(backdrop).underGuide(route)) {
                AppBackground {
                    androidx.compose.runtime.CompositionLocalProvider(
                        com.azizov.hamyon.ui.components.LocalBarInset provides if (isTab) barInset else 0.dp,
                    ) {
                        Graph(nav, navigator, PaddingValues(0.dp), isTab)
                    }
                }
            }
            if (isTab) {
                androidx.compose.runtime.CompositionLocalProvider(com.azizov.hamyon.ui.components.LocalBackdrop provides backdrop) {
                    androidx.compose.foundation.layout.Box(Modifier.align(androidx.compose.ui.Alignment.BottomCenter).underGuide(route)) {
                        GlassTabBar(
                            selectedIndex = Destination.entries.indexOfFirst { it.route == route }.coerceAtLeast(0),
                            onSelect = { index ->
                                nav.navigate(Destination.entries[index].route) {
                                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            onAdd = { navigator.openRecord(null, "expense", null) },
                            quick = quick,
                            onQuick = { if (!quick.practice) runQuickAction(quickActions[it], container, navigator) },
                            collapse = collapse,
                        )
                    }
                }
                QuickMenuOverlay(quick, quickActions) { runQuickAction(it, container, navigator) }
            }
            // Поверх вкладки и только когда её ничто не закрывает: ни заставка, ни вход, ни гид.
            if (isTab && !covered && guideStep() == null) {
                com.azizov.hamyon.ui.screens.WhatsNew()
                if (settings.lastVersion == com.azizov.hamyon.BuildConfig.VERSION_NAME) com.azizov.hamyon.ui.screens.ReviewPrompt()
            }
            // Вне условия: гид следит и за уходом с вкладки (форма после жеста, новый счёт).
            GuideOverlay(route, quick) { tab ->
                nav.navigate(tab.route) {
                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            }
        }
    }
}

/** Пока где-то в стопке экранов лежит лист-форма, чужие правки в книгу не вливаются (и после выбора категории из неё). */
@android.annotation.SuppressLint("RestrictedApi")
@Composable
private fun FormGateEffect(nav: NavHostController) {
    val gate = LocalContainer.current.formGate
    val stack by nav.currentBackStack.collectAsStateWithLifecycle()
    val open = stack.any { entry -> entry.destination.route?.let { isSheet(it) && !it.startsWith("paywall") } == true }
    val id = remember { java.util.UUID.randomUUID() }
    androidx.compose.runtime.DisposableEffect(open) {
        if (open) gate.opened(id)
        onDispose { gate.closed(id) }
    }
}

private val sheetRoutes = listOf(
    "record", "accountForm", "budgetForm", "plannedForm", "goalForm", "goalMoney", "debtForm", "repayment",
    "loanForm", "loanExtra", "smartBudget", "currencyForm", "categoryForm", "labelForm", "templateForm", "widgets", "frequentWizard", "paywall",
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
        // У каждой вкладки своя непрозрачная подложка: уходящий экран живёт ещё пару кадров и без неё просвечивает.
        composable(Destination.Home.route) {
            AppBackground {
                HomeScreen(
                    onOpenAccount = { nav.navigate("account/$it") },
                    onAddAccount = { nav.navigate("accountForm?id=") },
                    onCustomize = { nav.navigate("widgets") },
                    onTab = goTab,
                )
            }
        }
        composable(Destination.Records.route) { AppBackground { RecordsScreen() } }
        composable(Destination.Statistics.route) { AppBackground { StatisticsScreen() } }
        composable(Destination.Plans.route) { AppBackground { PlanningScreen() } }
        composable("account/{id}", listOf(navArgument("id") { type = NavType.StringType })) {
            AccountDetailScreen(it.arguments?.getString("id").orEmpty(), onBack = { nav.popBackStack() })
        }
        composable("widgets") { WidgetSettingsScreen(onBack = { nav.popBackStack() }) }
        composable("accounts") { AllAccountsScreen(onBack = { nav.popBackStack() }) }
        composable("frequentWizard") { FrequentWizard(onClose = { nav.popBackStack() }) }
        composable(
            "record?id={id}&type={type}&account={account}&suggestion={suggestion}&template={template}&amount={amount}&shopping={shopping}",
            listOf(
                navArgument("id") { type = NavType.StringType; defaultValue = "" },
                navArgument("type") { type = NavType.StringType; defaultValue = "" },
                navArgument("account") { type = NavType.StringType; defaultValue = "" },
                navArgument("suggestion") { type = NavType.StringType; defaultValue = "" },
                navArgument("template") { type = NavType.StringType; defaultValue = "" },
                navArgument("amount") { type = NavType.StringType; defaultValue = "" },
                navArgument("shopping") { type = NavType.StringType; defaultValue = "" },
            ),
        ) {
            RecordFormScreen(
                recordId = it.arguments?.getString("id").orEmpty(),
                type = it.arguments?.getString("type").orEmpty(),
                accountId = it.arguments?.getString("account").orEmpty(),
                suggestionId = it.arguments?.getString("suggestion").orEmpty(),
                pickTemplate = it.arguments?.getString("template") == "1",
                startAmount = it.arguments?.getString("amount").orEmpty(),
                shoppingId = it.arguments?.getString("shopping").orEmpty(),
                onClose = { nav.popBackStack() },
                // Расход из списка покупок записан: возвращаемся ко всем спискам, а не внутрь того же.
                onSaved = {
                    if (it.arguments?.getString("shopping").isNullOrEmpty() || !nav.popBackStack("plans/shopping", false)) nav.popBackStack()
                },
            )
        }
        composable("notifications") { NotificationsScreen(onBack = { nav.popBackStack() }) }
        composable("paywall/{feature}", listOf(navArgument("feature") { type = NavType.StringType })) {
            PaywallScreen(it.arguments?.getString("feature").orEmpty(), onBack = { nav.popBackStack() })
        }
        composable("settings/sync") { ProfileScreen(onBack = { nav.popBackStack() }) }
        composable("settings/bank") { com.azizov.hamyon.ui.screens.BankScreen(onBack = { nav.popBackStack() }) }
        SettingsRoutes(nav)
        PlanRoutes(nav)
    }
}
