package com.azizov.hamyon.ui.format

import androidx.compose.runtime.compositionLocalOf
import com.azizov.hamyon.logic.Minor
import java.math.BigDecimal
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs

/** Валюты, которые предлагаются при добавлении: код, название по-русски и знак рядом с суммой. */
object CurrencyCatalog {
    class Entry(val code: String, val name: String, val symbol: String)

    val all = listOf(
        Entry("TJS", "Таджикский сомони", "смн"),
        Entry("USD", "Доллар США", "$"),
        Entry("EUR", "Евро", "€"),
        Entry("RUB", "Российский рубль", "₽"),
        Entry("UZS", "Узбекский сум", "сум"),
        Entry("KZT", "Казахстанский тенге", "₸"),
        Entry("KGS", "Киргизский сом", "сом"),
        Entry("CNY", "Китайский юань", "¥"),
        Entry("TRY", "Турецкая лира", "₺"),
        Entry("AED", "Дирхам ОАЭ", "AED"),
        Entry("GBP", "Фунт стерлингов", "£"),
        Entry("JPY", "Японская иена", "¥"),
        Entry("CHF", "Швейцарский франк", "CHF"),
        Entry("UAH", "Украинская гривна", "₴"),
        Entry("BYN", "Белорусский рубль", "Br"),
        Entry("AZN", "Азербайджанский манат", "₼"),
        Entry("GEL", "Грузинский лари", "₾"),
        Entry("AMD", "Армянский драм", "֏"),
        Entry("INR", "Индийская рупия", "₹"),
        Entry("KRW", "Южнокорейская вона", "₩"),
    )

    fun symbol(code: String): String = all.firstOrNull { it.code == code }?.symbol ?: code
    fun name(code: String): String = all.firstOrNull { it.code == code }?.name ?: code
}

/** Как показывать суммы: с копейками или без, и скрыты ли они точками. */
class MoneyFormat(val showDecimals: Boolean = true, val hidden: Boolean = false) {
    private val symbols = DecimalFormatSymbols(Locale("ru")).apply {
        groupingSeparator = ' '
        decimalSeparator = ','
    }

    private fun number(value: BigDecimal, fraction: Int): String =
        DecimalFormat(if (fraction == 0) "#,##0" else "#,##0.00", symbols).format(value)

    /** «1 500,50 смн». Целые суммы без копеек. */
    fun money(amount: Minor, currency: String, sign: Boolean = false, masked: Boolean = hidden): String {
        if (masked) return "••• ${CurrencyCatalog.symbol(currency)}"
        val value = BigDecimal(amount).movePointLeft(2)
        val cents = showDecimals && amount % 100 != 0L
        val prefix = if (sign && amount > 0) "+" else ""
        return "$prefix${number(value, if (cents) 2 else 0)} ${CurrencyCatalog.symbol(currency)}"
    }

    /** Только число, без валюты. */
    fun plain(amount: Minor): String {
        if (hidden) return "•••"
        val cents = showDecimals && amount % 100 != 0L
        return number(BigDecimal(amount).movePointLeft(2), if (cents) 2 else 0)
    }

    /** Коротко для осей и плиток: «12,5 тыс.», «1,2 млн». */
    fun compact(amount: Minor): String {
        if (hidden) return "•••"
        val value = amount / 100.0
        val a = abs(value)
        fun short(v: Double, suffix: String): String {
            val text = DecimalFormat("0.#", symbols).format(v)
            return "$text $suffix"
        }
        return when {
            a >= 1_000_000_000 -> short(value / 1_000_000_000, "млрд")
            a >= 1_000_000 -> short(value / 1_000_000, "млн")
            a >= 1_000 -> short(value / 1_000, "тыс.")
            else -> DecimalFormat("0.#", symbols).format(value)
        }
    }
}

val LocalMoneyFormat = compositionLocalOf { MoneyFormat() }
