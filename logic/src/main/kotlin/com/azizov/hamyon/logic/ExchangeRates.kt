package com.azizov.hamyon.logic

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject

/**
 * Курсы валют из открытого источника (`currency-api`, лицензия CC0, без ключа): один файл «сколько единиц каждой
 * валюты стоит один доллар». Курс для приложения («сколько основной валюты стоит единица этой») считается из него
 * для любой пары, поэтому от страны пользователя ничего не зависит. Это рыночные курсы, не курсы конкретного банка:
 * пользователь может поправить курс вручную.
 */
class ExchangeRates(
    /** Дата курсов по данным источника (`2026-11-20`). */
    val date: String,
    /** Код валюты (верхний регистр) к количеству единиц этой валюты на один доллар. */
    private val perUsd: Map<String, BigDecimal>,
) {
    val codes: Set<String> get() = perUsd.keys

    /** Сколько единиц `base` стоит одна единица `code`; null, если источник не знает одну из валют. */
    fun rate(code: String, base: String): BigDecimal? {
        val from = perUsd[code.uppercase()] ?: return null
        val to = perUsd[base.uppercase()] ?: return null
        if (from.signum() <= 0 || to.signum() <= 0) return null
        return to.divide(from, MathContext(RATE_DIGITS, RoundingMode.HALF_UP)).takeIf { it.signum() > 0 }
    }

    companion object {
        /**
         * Значащих цифр в курсе. Не знаков после запятой: у дешёвых валют (донг, рупия) единица стоит 0,00004 основной,
         * и шесть знаков после запятой дали бы ошибку больше процента.
         */
        const val RATE_DIGITS = 8

        /** Разбор ответа источника; null, если это не тот файл. */
        fun parse(text: String): ExchangeRates? = try {
            val root = Json.parseToJsonElement(text).jsonObject
            val date = (root["date"] as? JsonPrimitive)?.content ?: ""
            val table = root["usd"] as? JsonObject ?: return null
            val map = mutableMapOf<String, BigDecimal>()
            for ((code, value) in table) {
                val number = (value as? JsonPrimitive)?.content?.toBigDecimalOrNull() ?: continue
                if (number.signum() > 0) map[code.uppercase()] = number
            }
            if (map.isEmpty()) null else ExchangeRates(date, map)
        } catch (e: Exception) {
            null
        }
    }
}

/** Результат обновления курсов в книге. */
class RatesUpdate(val updated: List<String>, val missing: List<String>, val date: String)

/** Новые курсы для валют книги, кроме основной. Валюты, которых нет в источнике, не меняются. */
fun Store.applyRates(rates: ExchangeRates, codes: List<String>? = null): RatesUpdate {
    val book = current
    val targets = (codes ?: book.currencies.map { it.code }).filter { it != book.baseCurrency }.distinct()
    val updated = mutableListOf<String>()
    val missing = mutableListOf<String>()
    for (code in targets) {
        val rate = rates.rate(code, book.baseCurrency)
        if (rate == null) { missing += code; continue }
        setRate(code, rate)
        updated += code
    }
    return RatesUpdate(updated, missing, rates.date)
}
