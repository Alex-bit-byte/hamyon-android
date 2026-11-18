package com.azizov.hamyon.ui

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.vector.ImageVector
import com.azizov.hamyon.R
import com.azizov.hamyon.ui.format.Glyphs

/** Четыре вкладки, как на iPhone: Главная, Записи, Статистика, Планы. */
enum class Destination(val route: String, @StringRes val title: Int, val icon: ImageVector) {
    Home("home", R.string.tab_home, Glyphs.Home),
    Records("records", R.string.tab_records, Glyphs.Records),
    Statistics("statistics", R.string.tab_statistics, Glyphs.Stats),
    Plans("plans", R.string.tab_plans, Glyphs.Plans),
}
