package com.azizov.hamyon.ui.format

import androidx.compose.runtime.compositionLocalOf
import com.azizov.hamyon.logic.AppLanguage
import com.azizov.hamyon.logic.Language
import com.azizov.hamyon.logic.Minor
import java.math.BigDecimal
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs

/** Валюты, которые предлагаются при добавлении: код, название и знак рядом с суммой — на языке приложения. */
object CurrencyCatalog {
    class Entry(val code: String, private val russian: String, private val english: String, private val sign: String, private val englishSign: String = sign) {
        val name: String get() = if (Language.current == AppLanguage.En) english else russian
        val symbol: String get() = if (Language.current == AppLanguage.En) englishSign else sign
    }

    val all = listOf(
        Entry("TJS", "Таджикский сомони", "Tajik somoni", "смн", "SM"),
        Entry("USD", "Доллар США", "US dollar", "$"),
        Entry("EUR", "Евро", "Euro", "€"),
        Entry("RUB", "Российский рубль", "Russian ruble", "₽"),
        Entry("UZS", "Узбекский сум", "Uzbek sum", "сум", "UZS"),
        Entry("KZT", "Казахстанский тенге", "Kazakhstani tenge", "₸"),
        Entry("KGS", "Киргизский сом", "Kyrgyz som", "сом", "KGS"),
        Entry("CNY", "Китайский юань", "Chinese yuan", "¥"),
        Entry("TRY", "Турецкая лира", "Turkish lira", "₺"),
        Entry("AED", "Дирхам ОАЭ", "UAE dirham", "AED"),
        Entry("GBP", "Фунт стерлингов", "Pound sterling", "£"),
        Entry("JPY", "Японская иена", "Japanese yen", "¥"),
        Entry("CHF", "Швейцарский франк", "Swiss franc", "CHF"),
        Entry("UAH", "Украинская гривна", "Ukrainian hryvnia", "₴"),
        Entry("BYN", "Белорусский рубль", "Belarusian ruble", "Br"),
        Entry("AZN", "Азербайджанский манат", "Azerbaijani manat", "₼"),
        Entry("GEL", "Грузинский лари", "Georgian lari", "₾"),
        Entry("AMD", "Армянский драм", "Armenian dram", "֏"),
        Entry("INR", "Индийская рупия", "Indian rupee", "₹"),
        Entry("KRW", "Южнокорейская вона", "South Korean won", "₩"),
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

    /** Коротко для осей и плиток: «12,5 тыс.», «1,2 млн»; по-английски «12,5K», «1,2M». */
    fun compact(amount: Minor): String {
        if (hidden) return "•••"
        val value = amount / 100.0
        val english = Language.current == AppLanguage.En
        val steps = if (english) listOf("", "K", "M", "B") else listOf("", "\u00A0тыс.", "\u00A0млн", "\u00A0млрд")
        var step = 0
        var short = value
        // 999 999 — это уже «1 млн», а не «1000 тыс.»: сравнивается округлённое до десятой.
        while (step < steps.lastIndex && Math.round(abs(short) * 10) >= 10_000) {
            short /= 1000
            step += 1
        }
        return DecimalFormat("0.#", symbols).format(short) + steps[step]
    }
}

val LocalMoneyFormat = compositionLocalOf { MoneyFormat() }
