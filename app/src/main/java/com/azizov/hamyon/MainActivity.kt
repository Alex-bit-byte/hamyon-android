package com.azizov.hamyon

import com.azizov.hamyon.system.WidgetRequest
import com.azizov.hamyon.system.LauncherIcon
import com.azizov.hamyon.logic.AppearanceMode
import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import com.azizov.hamyon.logic.AppLock
import com.azizov.hamyon.system.Notifier
import com.azizov.hamyon.ui.AppRoot
import com.azizov.hamyon.ui.LocalContainer
import java.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {
    /** Когда приложение ушло из переднего плана; короткий возврат не просит вход снова. */
    private var leftAt: Instant? = null
    /** Открыт чужой экран (выбор файла, вход, настройки телефона) и приложение ждёт возврата. */
    private var away = false

    override fun startActivityForResult(intent: Intent, requestCode: Int, options: Bundle?) {
        away = true
        @Suppress("DEPRECATION")
        super.startActivityForResult(intent, requestCode, options)
    }

    override fun onResume() {
        super.onResume()
        away = false
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as HamyonApp).container
        handleIntent(intent, container)
        // Только при первом открытии: пересозданный экран и возврат из недавних не открывают форму ещё раз.
        if (savedInstanceState == null) handleWidgetIntent(intent, container)
        setContent {
            CompositionLocalProvider(LocalContainer provides container) {
                AppRoot()
            }
        }
        lifecycleScope.launch {
            // Настройки читаются с диска не сразу: после этого решаем, закрывать ли приложение сразу.
            val settings = container.settings.settings.first { it != null }!!
            if (settings.requireUnlock && savedInstanceState == null) container.locked.value = true
            container.settings.settings.collect { s ->
                // Содержимое не попадает в список недавних приложений, пока включена блокировка.
                if (s?.requireUnlock == true) window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
                else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
        }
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
