package com.azizov.hamyon.ui

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.ui.graphics.vector.ImageVector
import com.azizov.hamyon.R
import com.azizov.hamyon.ui.theme.StatisticsIcon

/** Четыре вкладки, как на iPhone: Главная, Записи, Статистика, Планы. */
enum class Destination(val route: String, @StringRes val title: Int, val icon: ImageVector) {
    Home("home", R.string.tab_home, Icons.Default.Home),
    Records("records", R.string.tab_records, Icons.AutoMirrored.Filled.List),
    Statistics("statistics", R.string.tab_statistics, StatisticsIcon),
    Plans("plans", R.string.tab_plans, Icons.Default.DateRange),
}
