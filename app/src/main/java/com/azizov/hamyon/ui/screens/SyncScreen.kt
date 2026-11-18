package com.azizov.hamyon.ui.screens

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.azizov.hamyon.ui.components.FormScreen

@Composable
fun SyncScreen(onBack: () -> Unit) {
    FormScreen("Синхронизация Google", onBack) { Text("Скоро") }
}
