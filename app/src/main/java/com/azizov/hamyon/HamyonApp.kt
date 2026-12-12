package com.azizov.hamyon

import android.app.Application
import com.azizov.hamyon.data.AppContainer
import kotlinx.coroutines.launch

class HamyonApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }

    /** Смена темы телефона: виджет перерисовывается, пока процесс жив (иначе — при очередном обновлении). */
    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        container.scope.launch { com.azizov.hamyon.system.refreshWidgets(this@HamyonApp) }
    }
}
