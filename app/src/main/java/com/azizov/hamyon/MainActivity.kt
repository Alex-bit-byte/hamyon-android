package com.azizov.hamyon

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.fragment.app.FragmentActivity
import com.azizov.hamyon.ui.AppRoot
import com.azizov.hamyon.ui.LocalContainer

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as HamyonApp).container
        setContent {
            CompositionLocalProvider(LocalContainer provides container) {
                AppRoot()
            }
        }
    }
}
