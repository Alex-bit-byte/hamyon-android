package com.azizov.hamyon.ui.theme

import androidx.compose.ui.graphics.Color
import com.azizov.hamyon.logic.ThemeColor

private fun c(hex: Long) = Color(0xFF000000 or hex)

/** Акцент темы: в тёмной яркий, в светлой насыщенный (`AppTheme.swift`, `accent`). */
fun accentOf(color: ThemeColor, dark: Boolean): Color = c(
    when (color) {
        ThemeColor.Green -> if (dark) 0x5DD39E else 0x2E9E6B
        ThemeColor.Blue -> if (dark) 0x6EA8FF else 0x3B7DD8
        ThemeColor.Purple -> if (dark) 0xA78BFA else 0x7C5CD6
        ThemeColor.Pink -> if (dark) 0xF472B6 else 0xD4588A
        ThemeColor.Orange -> if (dark) 0xFDA45C else 0xD9701F
        ThemeColor.Teal -> if (dark) 0x2DD4BF else 0x0F9D96
        ThemeColor.Red -> if (dark) 0xF87171 else 0xD64A3A
        ThemeColor.Yellow -> if (dark) 0xF2BC4B else 0x956300
        ThemeColor.White -> if (dark) 0xAEB8C6 else 0x3A4452
    },
)

/** Насыщенный цвет для заливки кнопок с белым текстом (`strong`). */
fun strongOf(color: ThemeColor): Color = c(
    when (color) {
        ThemeColor.Green -> 0x278255
        ThemeColor.Blue -> 0x2F6BC4
        ThemeColor.Purple -> 0x6A4BC4
        ThemeColor.Pink -> 0xB83F72
        ThemeColor.Orange -> 0xB85F14
        ThemeColor.Teal -> 0x0C857F
        ThemeColor.Red -> 0xB83B2C
        ThemeColor.Yellow -> 0x956300
        ThemeColor.White -> 0x4A5563
    },
)

/**
 * Крупная плашка с суммой: от глубокого к яркому, по горизонтали. Оттенки подобраны вручную: смешанный с чёрным
 * цвет выходит грязным. У белой темы плашка — одна из карточек, поэтому цвет карточки передаётся сюда.
 */
fun heroOf(color: ThemeColor, card: Color): List<Color> = when (color) {
    ThemeColor.Teal -> listOf(c(0x06544F), c(0x0C857F), c(0x1FA399))
    ThemeColor.Green -> listOf(c(0x0F5A39), c(0x1F8556), c(0x35A56F))
    ThemeColor.Blue -> listOf(c(0x1B3C82), c(0x2F6BC4), c(0x4A8BDD))
    ThemeColor.Purple -> listOf(c(0x3D2788), c(0x6A4BC4), c(0x8766DC))
    ThemeColor.Pink -> listOf(c(0x82204D), c(0xB83F72), c(0xD6608F))
    ThemeColor.Orange -> listOf(c(0x9A3D08), c(0xC65F14), c(0xE07F2C))
    ThemeColor.Red -> listOf(c(0x7D1D16), c(0xB83B2C), c(0xD65645))
    ThemeColor.Yellow -> listOf(c(0x8C5200), c(0xB87500), c(0xD69A14))
    ThemeColor.White -> listOf(card, card, card)
}

/** Залитый вариант переключателя под белый текст (`segment`). */
fun segmentFillOf(color: ThemeColor): List<Color> =
    if (color == ThemeColor.White) listOf(strongOf(color), c(0x667282)) else heroOf(color, Color.White).drop(1)

/** Цвета, которые экраны берут из темы по смыслу, а не пишут сами. */
class HamyonColors(
    val accent: Color,
    /** Насыщенный акцент для главных кнопок (белый текст на нём читается). */
    val accentStrong: Color,
    val top: Color,
    val bottom: Color,
    val card: Color,
    val stroke: Color,
    /** Заливка выбранного варианта в переключателе (белый текст на ней читается). */
    val segmentFill: List<Color>,
    /** Пустые суммы, обводки, неактивные вкладки. */
    val mute: Color,
    /** Пояснения, подписи и прочий второстепенный текст: темнее `mute`, читается легко (`Palette.note`). */
    val note: Color,
    /** Бледная подложка акцента: выбранная вкладка, «+ Счёт». */
    val soft: Color,
    /** Панель вкладок. */
    val bar: Color,
    /** Заливка кнопок «Записать», «Внести». */
    val button: Color,
    /** Градиент крупной плашки с суммой. */
    val hero: List<Color>,
    /** Текст и значки на плашке: белые на цветной, обычные чернила на белой. */
    val heroInk: Color,
    /** Плашка цветная, и над ней значки строки состояния белые; у белой темы — как у всего экрана. */
    val heroColored: Boolean,
    /** Линия месяца на главной: цвет темы, у белой темы синий. */
    val trend: Color,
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
