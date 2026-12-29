package com.azizov.hamyon

import com.azizov.hamyon.system.WidgetRequest
import com.azizov.hamyon.system.LauncherIcon
import com.azizov.hamyon.logic.AppearanceMode
import android.content.Intent
import android.content.res.Configuration
import android.content.res.Resources
import com.azizov.hamyon.logic.AppLanguage
import com.azizov.hamyon.logic.Language
import com.azizov.hamyon.system.AppLocale
import android.content.IntentSender
import android.graphics.Color
import android.os.Build
import android.view.ViewGroup
import android.window.SplashScreenView
import android.os.Bundle
import android.view.View
import android.view.ViewTreeObserver
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.azizov.hamyon.logic.AppLock
import com.azizov.hamyon.logic.DemoData
import com.azizov.hamyon.logic.ThemeColor
import com.azizov.hamyon.system.Notifier
import com.azizov.hamyon.ui.AppRoot
import com.azizov.hamyon.ui.LocalContainer
import java.time.Instant
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

open class MainActivity : FragmentActivity() {
    /** Когда приложение ушло из переднего плана; короткий возврат не просит вход снова. */
    private var leftAt: Instant? = null
    /** Открыт чужой экран (выбор файла, вход, настройки телефона) и приложение ждёт возврата. */
    private var away = false

    private var translated: Pair<Triple<AppLanguage, Configuration, Resources>, Resources>? = null

    /**
     * Ресурсы на языке приложения. Здесь, а не подменой `LocalContext`: отсюда их берут и диалоги, шторки и меню
     * (у них свой контекст поверх активити), а сама активити остаётся собой для отпечатка и системных окон.
     */
    override fun getResources(): Resources {
        val base = super.getResources()
        val override = AppLocale.override(base.configuration) ?: return base
        val cached = translated
        if (cached != null && cached.first.first == Language.current && cached.first.third === base && cached.first.second == base.configuration) return cached.second
        val result = createConfigurationContext(override).resources
        translated = Triple(Language.current, Configuration(base.configuration), base) to result
        return result
    }

    override fun startActivityForResult(intent: Intent, requestCode: Int, options: Bundle?) {
        away = true
        @Suppress("DEPRECATION")
        super.startActivityForResult(intent, requestCode, options)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        (application as HamyonApp).container.syncLanguage()
    }

    // Страница согласия Google открывается этим путём.
    override fun startIntentSenderForResult(
        intent: IntentSender, requestCode: Int, fillInIntent: Intent?, flagsMask: Int, flagsValues: Int, extraFlags: Int, options: Bundle?,
    ) {
        away = true
        @Suppress("DEPRECATION")
        super.startIntentSenderForResult(intent, requestCode, fillInIntent, flagsMask, flagsValues, extraFlags, options)
    }

    override fun onResume() {
        super.onResume()
        away = false
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Системная заставка убирается сразу: под ней уже такой же кадр, а её затухание давало мигание значка.
        // MIUI отдаёт приложению копию заставки с серым фоном, поэтому цвет темы возвращается ей
        // в момент добавления в окно, до первого показа.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val theme = obtainStyledAttributes(intArrayOf(android.R.attr.windowSplashScreenBackground))
            val background = theme.getColor(0, Color.TRANSPARENT)
            theme.recycle()
            (window.decorView as ViewGroup).setOnHierarchyChangeListener(object : ViewGroup.OnHierarchyChangeListener {
                override fun onChildViewAdded(parent: View, child: View) {
                    if (child is SplashScreenView) child.setBackgroundColor(background)
                }

                override fun onChildViewRemoved(parent: View, child: View) = Unit
            })
            splashScreen.setOnExitAnimationListener { it.remove() }
        }
        val container = (application as HamyonApp).container
        handleIntent(intent, container)
        // Только при первом открытии: пересозданный экран и возврат из недавних не открывают форму ещё раз.
        if (savedInstanceState == null) handleWidgetIntent(intent, container)
        // Первый кадр рисуется только после чтения настроек: иначе он светлый даже при тёмной теме приложения.
        // Пока настроек нет, на экране остаётся системная заставка; главный поток не блокируется.
        var ready = false
        val content = findViewById<View>(android.R.id.content)
        content.viewTreeObserver.addOnPreDrawListener(object : ViewTreeObserver.OnPreDrawListener {
            override fun onPreDraw(): Boolean {
                if (ready) content.viewTreeObserver.removeOnPreDrawListener(this)
                return ready
            }
        })
        lifecycleScope.launch {
            container.settings.settings.first { it != null }
            if (BuildConfig.DEBUG && savedInstanceState == null) applyDebugExtras(intent, container)
            setContent {
                CompositionLocalProvider(LocalContainer provides container) {
                    AppRoot()
                }
            }
            ready = true
            content.invalidate()
        }
        // Пока приложение на экране, чужие изменения ищутся раз в минуту (и сразу при открытии).
        lifecycleScope.launch { repeatOnLifecycle(Lifecycle.State.STARTED) { container.sync.watch() } }
        // Записи с будущей датой входят в остаток в свой день, даже если приложение открыто с вечера.
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (true) {
                    container.store.dayChanged()
                    delay(60_000)
                }
            }
        }
        lifecycleScope.launch {
            // Настройки читаются с диска не сразу: после этого решаем, закрывать ли приложение сразу.
            val settings = container.settings.settings.first { it != null }!!
            // Новый запуск или экран, восстановленный после того, как система выгрузила приложение, просят вход.
            // Пересоздание экрана в том же процессе (поворот, смена темы) — нет.
            if (settings.requireUnlock && (savedInstanceState == null || container.freshProcess)) container.locked.value = true
            container.freshProcess = false
            container.settings.settings.collect { s ->
                // Содержимое не попадает в список недавних приложений, пока включена блокировка.
                if (s?.requireUnlock == true) window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
                else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
        }
    }

    /**
     * Только сборка для проверки: `demo=1` (выдуманная книга), `plus=1`, `theme`, `appearance`, `lang`, `guide=1`,
     * `offer=1` (предложение напоминаний). Например: `adb shell am start -n …/.MainActivity --es demo 1`.
     */
    private fun applyDebugExtras(intent: Intent, container: com.azizov.hamyon.data.AppContainer) {
        val extras = intent.extras ?: return
        @Suppress("DEPRECATION")
        fun value(name: String): String? = extras.get(name)?.toString()
        fun on(name: String) = value(name) in setOf("1", "true")
        value("lang")?.let { code ->
            AppLanguage.entries.firstOrNull { it.code == code }?.let { language ->
                Language.current = language
                container.settings.update { it.copy(language = code) }
            }
        }
        if (on("demo")) {
            container.store.makeSnapshot(daily = false)
            container.store.update { DemoData.book() }
            container.settings.update { it.copy(introSeen = true, remindersOffered = true) }
        }
        value("plus")?.let { _ -> container.settings.update { it.copy(debugPlus = on("plus")) } }
        value("theme")?.let { name ->
            ThemeColor.entries.firstOrNull { it.name.equals(name, ignoreCase = true) }?.let { color -> container.settings.update { it.copy(themeColor = color) } }
        }
        value("appearance")?.let { name ->
            AppearanceMode.entries.firstOrNull { it.name.equals(name, ignoreCase = true) }?.let { mode -> container.settings.update { it.copy(appearance = mode) } }
        }
        if (on("offer")) container.settings.update { it.withoutReminders() }
        if (on("guide")) container.guide.begin(hurried = true)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent, (application as HamyonApp).container)
        handleWidgetIntent(intent, (application as HamyonApp).container)
    }

    private fun handleIntent(intent: Intent?, container: com.azizov.hamyon.data.AppContainer) {
        intent?.getStringExtra(Notifier.EXTRA_TARGET)?.let { container.pendingTarget.value = it }
    }

    /** Нажатия на виджетах. Значения из намерения проверяются: активити открыта для других приложений. */
    private fun handleWidgetIntent(intent: Intent?, container: com.azizov.hamyon.data.AppContainer) {
        if (intent == null || intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return
        container.pendingWidget.value = WidgetRequest.from(this, intent) ?: return
    }

    override fun onStop() {
        super.onStop()
        leftAt = Instant.now()
        // Приложение уходит в фон и может быть закрыто: всё, что ждёт записи, ложится на диск сейчас.
        (application as HamyonApp).container.store.flush()
        // Несданные правки уходят на Диск сразу.
        (application as HamyonApp).container.let { app -> app.scope.launch { app.sync.hurry() } }
        applyLauncherIcon()
    }

    /**
     * Значок на рабочем экране следует режиму оформления: тёмный и чёрный дают тёмный значок. Смена значка
     * закрывает окно приложения, поэтому делается только когда пользователь из него уже вышел.
     */
    private fun applyLauncherIcon() {
        val container = (application as HamyonApp).container
        val settings = container.settings.settings.value ?: return
        if (away || isChangingConfigurations) return
        val appearance = if (container.entitlements.allows(settings.appearance)) settings.appearance else AppearanceMode.Dark
        LauncherIcon.apply(applicationContext, appearance == AppearanceMode.Dark || appearance == AppearanceMode.Black)
        // Виджеты должны открывать тот же экран, что и новый значок.
        val app = (application as HamyonApp).container
        app.scope.launch { com.azizov.hamyon.system.refreshWidgets(applicationContext) }
    }

    override fun onStart() {
        super.onStart()
        val container = (application as HamyonApp).container
        container.billing.connect()
        com.azizov.hamyon.system.BankNotificationService.ensureConnected(applicationContext)
        val settings = container.settings.current
        if (settings.requireUnlock && !AppLock.stillTrusted(leftAt, Instant.now()) && leftAt != null) container.locked.value = true
    }
}
