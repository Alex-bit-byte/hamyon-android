package com.azizov.hamyon.system

import com.azizov.hamyon.logic.ExchangeRates
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Загрузка курсов валют по нажатию кнопки. Единственное обращение приложения в сеть, кроме Google Диска.
 * В запросе нет ничего о пользователе и его деньгах: адрес всегда один и тот же (курсы к доллару), без кода основной валюты.
 * Источник: открытый `currency-api` (CC0, без ключа и лимитов), два зеркала на случай недоступности одного.
 */
object RatesClient {
    private val urls = listOf(
        "https://cdn.jsdelivr.net/npm/@fawazahmed0/currency-api@latest/v1/currencies/usd.json",
        "https://latest.currency-api.pages.dev/v1/currencies/usd.json",
    )

    /** Курсы или null, если оба зеркала недоступны или ответили не тем. */
    suspend fun fetch(): ExchangeRates? = withContext(Dispatchers.IO) {
        for (address in urls) {
            val rates = try {
                val connection = URL(address).openConnection() as HttpURLConnection
                connection.connectTimeout = 8_000
                connection.readTimeout = 8_000
                connection.setRequestProperty("Accept", "application/json")
                try {
                    if (connection.responseCode != 200) null
                    else ExchangeRates.parse(connection.inputStream.bufferedReader().use { it.readText() })
                } finally {
                    connection.disconnect()
                }
            } catch (e: Exception) {
                null
            }
            if (rates != null) return@withContext rates
        }
        null
    }
}
