package com.azizov.hamyon.ui.theme

import androidx.compose.ui.graphics.Color
import com.azizov.hamyon.logic.ThemeColor

/** Одна цветовая схема интерфейса (reference/ios-design/AppTheme.swift): акцент, фон сверху и снизу, карточка, линия. */
class SchemeColors(
    val accentLight: Color, val accentDark: Color,
    val topLight: Color, val topDark: Color,
    val bottomLight: Color, val bottomDark: Color,
    val cardLight: Color, val cardDark: Color,
    val strokeLight: Color, val strokeDark: Color,
)

private fun c(hex: Long) = Color(0xFF000000 or hex)

fun schemeOf(color: ThemeColor): SchemeColors = when (color) {
    ThemeColor.Green -> SchemeColors(c(0x609B71), c(0x8DBB9B), c(0xE1F3E5), c(0x141916), c(0xD0E8D7), c(0x1B221E), c(0xF6F9F6), c(0x232B27), c(0xCADACF), c(0x34413A))
    ThemeColor.Blue -> SchemeColors(c(0x447BC0), c(0x8DB1E0), c(0xE3EBF6), c(0x131820), c(0xD0DEEF), c(0x1A212B), c(0xF6F8FB), c(0x222A36), c(0xC7D4E7), c(0x34404F))
    ThemeColor.Purple -> SchemeColors(c(0x7454B4), c(0xB09CDC), c(0xE8E3F6), c(0x161420), c(0xDAD1F0), c(0x1D1A29), c(0xF8F6FB), c(0x2A2536), c(0xD3C9E7), c(0x3F3852))
    ThemeColor.Pink -> SchemeColors(c(0xC75481), c(0xE49DBB), c(0xF6E3EA), c(0x1E1418), c(0xF0D1DD), c(0x281A20), c(0xFBF6F8), c(0x36232B), c(0xE7C7D3), c(0x4F343E))
    ThemeColor.Orange -> SchemeColors(c(0xCC8334), c(0xE6B073), c(0xF5ECE1), c(0x1C1713), c(0xEEE0CD), c(0x261F19), c(0xFAF8F5), c(0x332B22), c(0xE5D6C3), c(0x4D4132))
    ThemeColor.Teal -> SchemeColors(c(0x3C9999), c(0x7CCBC9), c(0xDFF4F4), c(0x111A1B), c(0xC9EDED), c(0x172526), c(0xF5FAFA), c(0x1F2D2E), c(0xC2E0E0), c(0x304546))
    ThemeColor.Red -> SchemeColors(c(0xC0443E), c(0xE8908A), c(0xF6E3E3), c(0x1E1414), c(0xEFD2CF), c(0x281A19), c(0xFBF6F6), c(0x362524), c(0xE7C8C6), c(0x4F3736))
    ThemeColor.Yellow -> SchemeColors(c(0x9C7C1C), c(0xE8C85A), c(0xF4F0DE), c(0x1C1A11), c(0xEDE5C8), c(0x262216), c(0xFAF9F4), c(0x332E1F), c(0xE3DBBE), c(0x4D4630))
    ThemeColor.White -> SchemeColors(c(0x3A4452), c(0xAEB8C6), c(0xF4F6F3), c(0x0C1117), c(0xF4F6F3), c(0x0C1117), c(0xFFFFFF), c(0x171F29), c(0xEBEEF2), c(0x232D3A))
}

/** Акцент темы: в тёмной яркий, в светлой насыщенный. */
fun accentOf(color: ThemeColor, dark: Boolean): Color = c(
    when (color) {
        ThemeColor.Green -> if (dark) 0x5DD39E else 0x2E9E6B
        ThemeColor.Blue -> if (dark) 0x6EA8FF else 0x3B7DD8
        ThemeColor.Purple -> if (dark) 0xA78BFA else 0x7C5CD6
        ThemeColor.Pink -> if (dark) 0xF472B6 else 0xD4588A
        ThemeColor.Orange -> if (dark) 0xFDA45C else 0xD9701F
        ThemeColor.Teal -> if (dark) 0x2DD4BF else 0x0F9D96
        ThemeColor.Red -> if (dark) 0xF87171 else 0xD64A3A
        ThemeColor.Yellow -> if (dark) 0xFACC15 else 0x9C7C1C
        ThemeColor.White -> if (dark) 0xAEB8C6 else 0x3A4452
    },
)

/** Насыщенный цвет для заливки кнопок с белым текстом: следует цвету темы (reference/ios-design/AppTheme.swift, `strong`). */
fun strongOf(color: ThemeColor): Color = when (color) {
    ThemeColor.Green -> c(0x278255)
    ThemeColor.Blue -> c(0x2F6BC4)
    ThemeColor.Purple -> c(0x6A4BC4)
    ThemeColor.Pink -> c(0xB83F72)
    ThemeColor.Orange -> c(0xB85F14)
    ThemeColor.Teal -> c(0x0C857F)
    ThemeColor.Red -> c(0xB83B2C)
    ThemeColor.Yellow -> c(0x7F6410)
    ThemeColor.White -> c(0x4A5563)
}

/** Цвета, которые экраны берут из темы по смыслу, а не пишут сами. */
class HamyonColors(
    val accent: Color,
    /** Насыщенный акцент для главных кнопок (белый текст на нём читается). */
    val accentStrong: Color,
    val top: Color,
    val bottom: Color,
    val card: Color,
    val stroke: Color,
    /** Плашка выбранного варианта в переключателе. */
    val segment: Color,
    /** Приглушённый текст: подписи, неактивные вкладки. */
    val mute: Color,
    /** Бледная подложка акцента: выбранная вкладка, «+ Счёт». */
    val soft: Color,
    /** Панель вкладок. */
    val bar: Color,
    /** Заливка кнопок «Записать», «Внести». */
    val button: Color,
    /** Градиент крупной плашки с суммой. */
    val hero: List<Color>,
    /** Градиент круглой «+». */
    val fab: List<Color>,
    val black: Boolean,
    val dark: Boolean,
    val income: Color,
    val expense: Color,
    val loan: Color,
    val saving: Color,
    val savingsButton: Color,
    val balance: Color,
    /** График баланса всегда синий, какой бы ни был цвет темы. */
    val chart: Color,
)

/** Цвета ярлыков счетов и категорий (индекс хранится в данных): reference/ios-design/Components.swift, AppColors. */
object AppColors {
    private val light = listOf(0x3E9A6BL, 0xCD7B35, 0x3B7DD8, 0x8A66C9, 0xC48A1E, 0xD9604E, 0x2FA3A0, 0xCE5C86, 0x6E9B2F, 0x5F7F9C, 0x9A6544, 0x8A8A99)
    private val dark = light
    val count: Int get() = light.size
    fun color(index: Int, dark: Boolean): Color {
        val i = ((index % count) + count) % count
        return c(if (dark) this.dark[i] else light[i])
    }
}

/** Яркие заливки кнопок быстрого доступа: на всех темах на них читается белый значок. */
fun quickColor(action: com.azizov.hamyon.logic.QuickAction): Color = c(
    when (action) {
        com.azizov.hamyon.logic.QuickAction.Expense -> 0xDC5845
        com.azizov.hamyon.logic.QuickAction.Income -> 0x2E9E6B
        com.azizov.hamyon.logic.QuickAction.Transfer -> 0x7C5CD6
        com.azizov.hamyon.logic.QuickAction.Debt -> 0xC98A1B
        com.azizov.hamyon.logic.QuickAction.Budget -> 0x0F9D96
        com.azizov.hamyon.logic.QuickAction.Planned -> 0x5B7488
        com.azizov.hamyon.logic.QuickAction.Goal -> 0x3B7DD8
        com.azizov.hamyon.logic.QuickAction.Loan -> 0xC0443E
        com.azizov.hamyon.logic.QuickAction.Account -> 0x4E9A66
        com.azizov.hamyon.logic.QuickAction.Template -> 0x8C5A3C
    },
)
