package com.azizov.hamyon.logic

import java.math.BigDecimal
import java.math.RoundingMode

/** Работа с суммами. Хранить и считать только `Long` в минимальных единицах. */
object Money {
    /** Сколько цифр до запятой принимает поле суммы: до 999 999 999 999. */
    const val MAX_WHOLE_DIGITS = 12

    private val extraSpaces = setOf(' ', ' ', ' ', '\t', '\n', '\r')

    /** «1500», «1 500», «1500,5», «1500.50» в минимальные единицы. Null для пустого, отрицательного, лишних знаков и мусора. */
    fun parse(text: String): Minor? {
        val cleaned = text.filter { it !in extraSpaces && !it.isWhitespace() }.replace(',', '.')
        if (cleaned.isEmpty()) return null
        val parts = cleaned.split('.')
        if (parts.size > 2 || !parts.all { part -> part.all { it in '0'..'9' } }) return null
        if (parts[0].isEmpty() && parts.size == 1) return null
        if (parts.size == 2 && parts[1].length > 2) return null
        val value = cleaned.toBigDecimalOrNull() ?: return null
        if (value.signum() < 0 || value >= BigDecimal("1000000000000")) return null
        return minor(value)
    }

    /** Что может содержать поле суммы: цифры и одну запятую (точка становится запятой), не больше `decimals` знаков после неё. */
    fun sanitize(text: String, decimals: Int = 2): String {
        val result = StringBuilder()
        var fraction: Int? = null
        var whole = 0
        for (c in text) {
            if (c in '0'..'9') {
                val count = fraction
                if (count != null) {
                    if (count >= decimals) continue
                    fraction = count + 1
                } else {
                    // Суммы должны оставаться далеко внутри Long.
                    if (whole >= MAX_WHOLE_DIGITS) continue
                    whole += 1
                }
                result.append(c)
            } else if ((c == ',' || c == '.') && fraction == null && decimals > 0) {
                result.append(if (result.isEmpty()) "0," else ",")
                fraction = 0
            }
        }
        return result.toString().take(15)
    }

    /** Текст для поля суммы без разделителей тысяч, чтобы он читался обратно: 150050 → «1500,5». */
    fun editable(amount: Minor): String {
        if (amount == 0L) return ""
        if (amount < 0) return "-" + editable(-amount)
        val whole = amount / 100
        val cents = (amount % 100).toInt()
        return when {
            cents == 0 -> "$whole"
            cents % 10 == 0 -> "$whole,${cents / 10}"
            else -> "$whole,${cents.toString().padStart(2, '0')}"
        }
    }

    fun decimal(amount: Minor): BigDecimal = BigDecimal(amount).movePointLeft(2)

    /** Только для графиков и оценок, не для хранения и итогов. */
    fun double(amount: Minor): Double = amount / 100.0

    /** Одна общая функция округления: до целых минимальных единиц, половина — от нуля (как на iPhone). */
    fun minor(value: BigDecimal): Minor =
        value.movePointRight(2).setScale(0, RoundingMode.HALF_UP).toLong()
}
