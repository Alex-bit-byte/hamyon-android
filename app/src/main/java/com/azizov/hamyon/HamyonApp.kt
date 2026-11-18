package com.azizov.hamyon

import android.app.Application
import com.azizov.hamyon.data.AppContainer

class HamyonApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
