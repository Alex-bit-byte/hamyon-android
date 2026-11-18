package com.azizov.hamyon

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.azizov.hamyon.ui.AppRoot
import com.azizov.hamyon.ui.theme.HamyonTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            HamyonTheme {
                AppRoot()
            }
        }
    }
}
