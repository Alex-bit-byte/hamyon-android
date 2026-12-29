package com.azizov.hamyon.logic

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/**
 * Калькулятор виджета. Всё состояние — одна строка набранного: «1250+340×2».
 * Считает точно (`BigDecimal`), итог округляется до копеек тем же правилом, что и остальные суммы.
 */
object Calculator {
    private const val OPERATORS = "+−×÷"
    private const val MAX_LENGTH = 40
    private val limit = BigDecimal("1000000000000")
    private val context = MathContext(34, RoundingMode.HALF_UP)

    /** Строка после нажатия клавиши: цифры, «00», «,», «+ − × ÷», «%», «C», «⌫», «=». Недопустимое нажатие ничего не меняет. */
    fun press(text: String, key: String): String {
        val number = text.takeLastWhile { it.isDigit() || it == ',' }
        val last = text.lastOrNull()
        val next = when {
            key == "C" -> ""
            key == "⌫" -> text.dropLast(1)
            key == "=" -> value(text)?.let(::plain) ?: text
            key == "%" -> if (last?.isDigit() == true) text + key else text
            key == "," -> when {
                last == '%' || ',' in number -> text
                number.isEmpty() -> text + "0,"
                else -> "$text,"
            }
            key.length == 1 && key in OPERATORS -> when {
                last == null -> text
                last in OPERATORS -> text.dropLast(1) + key
                last == ',' -> text.dropLast(1) + key
                else -> text + key
            }
            key.isNotEmpty() && key.all { it.isDigit() } -> when {
                last == '%' -> text
                ',' in number -> text + key.take((2 - number.substringAfter(',').length).coerceAtLeast(0))
                number.isEmpty() -> text + if (key == "00") "0" else key
                number == "0" -> if (key.toInt() == 0) text else text.dropLast(1) + key
                else -> text + key.take((Money.MAX_WHOLE_DIGITS - number.length).coerceAtLeast(0))
            }
            else -> text
        }
        return if (next.length > MAX_LENGTH && next.length > text.length) text else next
    }

    /** Итог в минимальных единицах; незаконченное действие в конце не учитывается. Null: пусто, деление на ноль, мусор, слишком много. */
    fun value(text: String): Minor? {
        val body = text.trimEnd { it in OPERATORS || it == ',' }
        if (body.isEmpty()) return null
        var i = if (body.first() == '−') 1 else 0
        val negative = i == 1

        /** Число и был ли за ним знак процента. */
        fun number(): Pair<BigDecimal, Boolean>? {
            val start = i
            while (i < body.length && (body[i] in '0'..'9' || body[i] == ',')) i++
            var value = body.substring(start, i).replace(',', '.').toBigDecimalOrNull() ?: return null
            var percent = false
            while (i < body.length && body[i] == '%') {
                if (percent) value = value.movePointLeft(2)
                percent = true
                i++
            }
            return value to percent
        }

        var sum = BigDecimal.ZERO
        var sign = if (negative) -1 else 1
        var first = true
        while (true) {
            val head = number() ?: return null
            var term = if (head.second) head.first.movePointLeft(2) else head.first
            var alone = true
            while (i < body.length && (body[i] == '×' || body[i] == '÷')) {
                val op = body[i++]
                val (raw, percent) = number() ?: return null
                val factor = if (percent) raw.movePointLeft(2) else raw
                if (op == '÷' && factor.signum() == 0) return null
                term = if (op == '×') term.multiply(factor, context) else term.divide(factor, context)
                if (term.abs() >= limit) return null
                alone = false
            }
            // «1000 − 10 %» — это десять процентов от тысячи.
            if (!first && alone && head.second) term = sum.multiply(term, context)
            sum = if (sign > 0) sum.add(term, context) else sum.subtract(term, context)
            first = false
            if (sum.abs() >= limit) return null
            if (i == body.length) break
            sign = when (body[i++]) {
                '+' -> 1
                '−' -> -1
                else -> return null
            }
        }
        if (sum.setScale(2, RoundingMode.HALF_UP).abs() >= limit) return null
        return Money.minor(sum)
    }

    /** Что получает форма записи: положительный итог, как «1250,5», или ничего. */
    fun amountForRecord(text: String): String? = value(text)?.takeIf { it > 0 }?.let(::plain)

    /** Итог как набранный текст, чтобы считать дальше. */
    fun plain(amount: Minor): String =
        if (amount == 0L) "0" else Money.editable(amount).replace("-", "−")

    /** Для показа: тысячи разделены пробелами, действия отбиты. */
    fun pretty(text: String): String {
        val result = StringBuilder()
        var i = 0
        while (i < text.length) {
            val c = text[i]
            if (c.isDigit()) {
                val end = (i until text.length).firstOrNull { !text[it].isDigit() } ?: text.length
                val digits = text.substring(i, end)
                if (i > 0 && text[i - 1] == ',') result.append(digits)
                else result.append(digits.reversed().chunked(3).joinToString(" ").reversed())
                i = end
                continue
            }
            if (c in OPERATORS && i > 0) result.append(' ').append(c).append(' ') else result.append(c)
            i++
        }
        return result.toString()
    }
}
