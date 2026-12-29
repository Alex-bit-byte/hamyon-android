package com.azizov.hamyon

import android.app.Application
import com.azizov.hamyon.data.AppContainer
import com.azizov.hamyon.logic.Language
import com.azizov.hamyon.system.AppLocale
import kotlinx.coroutines.launch

class HamyonApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        // Пока настройки не прочитаны — язык из системы.
        Language.current = AppLocale.resolve(this, "")
        container = AppContainer(this)
    }

    /** Смена темы телефона: виджет перерисовывается, пока процесс жив (иначе — при очередном обновлении). */
    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        // Язык могли сменить на системной странице приложения или в телефоне.
        container.syncLanguage()
        container.scope.launch { com.azizov.hamyon.system.refreshWidgets(this@HamyonApp) }
    }
}
