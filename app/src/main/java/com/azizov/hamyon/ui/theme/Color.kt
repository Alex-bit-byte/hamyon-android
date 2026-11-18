package com.azizov.hamyon.ui.theme

import androidx.compose.ui.graphics.Color

/** Цвета зелёной схемы с iPhone (reference/ios-design/AppTheme.swift). Другие схемы добавим вместе с настройками. */
object GreenScheme {
    val accentLight = Color(0xFF609B71)
    val accentDark = Color(0xFF8DBB9B)
    val topLight = Color(0xFFE1F3E5)
    val topDark = Color(0xFF141916)
    val bottomLight = Color(0xFFD0E8D7)
    val bottomDark = Color(0xFF1B221E)
    val cardLight = Color(0xFFF6F9F6)
    val cardDark = Color(0xFF232B27)
    val strokeLight = Color(0xFFCADACF)
    val strokeDark = Color(0xFF34413A)

    // Чёрная тема: чёрный фон и почти чёрные карточки (экономит заряд на OLED).
    val blackCard = Color(0xFF181A19)
    val blackStroke = Color(0xFF2A2F2C)
}

/** Смысловые цвета денег (reference/ios-design/Theme.swift, Palette). Цвет не в экранах, а здесь. */
data class MoneyColors(
    val income: Color,
    val expense: Color,
    val loan: Color,
    val saving: Color,
    val balance: Color,
) {
    companion object {
        val Light = MoneyColors(
            income = Color(0xFF4C8561),
            expense = Color(0xFFBA6657),
            loan = Color(0xFFA9833F),
            saving = Color(0xFF5F8794),
            balance = Color(0xFF5B7488),
        )
        val Dark = MoneyColors(
            income = Color(0xFF8FC5A0),
            expense = Color(0xFFE0897A),
            loan = Color(0xFFD6B170),
            saving = Color(0xFF9CC0CC),
            balance = Color(0xFF9DB3C2),
        )
    }
}
