package com.azizov.hamyon.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Шкала шрифтов приложения: размеры берутся только отсюда, а не пишутся числом в экранах.
 * Подбирать по роли текста, а не «чуть побольше»: подпись — Caption/Label, строка списка — Body и так далее.
 */
object HamyonType {
    /** Самая мелкая подпись: «через 3 дня», время. */
    val Caption = 12.sp
    /** Подписи и подзаголовки строк. */
    val Label = 13.sp
    /** Пояснение под заголовком в плашке, как `subheadline` на iPhone. */
    val Subhead = 15.sp
    /** Основной текст и названия в строках, как `body` на iPhone. */
    val Body = 17.sp
    /** Заголовок раздела, крупное название. */
    val Heading = 18.sp
    /** Крупное значение в карточке. */
    val Title = 22.sp
    /** Заголовок экрана. */
    val Screen = 28.sp
    /** Крупное число. */
    val Number = 36.sp
    /** Баланс на главной. */
    val Display = 48.sp
}

/** Три радиуса скругления: поля и чипы, плитки и карточки, шторки и большие кнопки. */
object HamyonShape {
    val S = RoundedCornerShape(12.dp)
    val M = RoundedCornerShape(20.dp)
    val L = RoundedCornerShape(28.dp)
}

/** Цвет списка покупок по его значку. */
fun listTint(icon: String): androidx.compose.ui.graphics.Color = androidx.compose.ui.graphics.Color(
    when (icon) {
        "cart.fill" -> 0xFF2FB5B0
        "pills.fill" -> 0xFFD96B93
        "house.fill" -> 0xFF4C8DE8
        else -> 0xFFE08A45
    },
)
