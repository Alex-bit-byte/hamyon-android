package com.azizov.hamyon.system

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.azizov.hamyon.DarkMainActivity
import com.azizov.hamyon.MainActivity

/**
 * Значок приложения на рабочем экране следует режиму оформления внутри приложения: тёмный или чёрный дают тёмный значок,
 * системный и светлый всегда светлый. Android не умеет менять значок по теме сам, поэтому в манифесте два
 * псевдонима главного экрана (`.LauncherLight`, `.LauncherDark`), и включён всегда один из них.
 */
object LauncherIcon {
    /** Какой экран открывать из виджетов и уведомлений: тот же, что открывает включённый сейчас значок. */
    fun activity(context: Context): Class<out MainActivity> {
        val alias = ComponentName(context, "com.azizov.hamyon.LauncherDark")
        val dark = context.packageManager.getComponentEnabledSetting(alias) == PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        return if (dark) DarkMainActivity::class.java else MainActivity::class.java
    }

    fun apply(context: Context, dark: Boolean) {
        val pm = context.packageManager
        val light = ComponentName(context, "com.azizov.hamyon.LauncherLight")
        val darkAlias = ComponentName(context, "com.azizov.hamyon.LauncherDark")
        val enableDark = dark
        // Сначала включаем нужный, потом выключаем другой: значок не пропадает с рабочего экрана.
        set(pm, if (enableDark) darkAlias else light, true)
        set(pm, if (enableDark) light else darkAlias, false)
    }

    private fun set(pm: PackageManager, name: ComponentName, enabled: Boolean) {
        val state = if (enabled) PackageManager.COMPONENT_ENABLED_STATE_ENABLED else PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        if (pm.getComponentEnabledSetting(name) != state) pm.setComponentEnabledSetting(name, state, PackageManager.DONT_KILL_APP)
    }
}
