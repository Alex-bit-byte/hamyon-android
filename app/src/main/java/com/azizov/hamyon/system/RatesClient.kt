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
                    else readLimited(connection.inputStream)?.let { ExchangeRates.parse(it) }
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

    /** Файл курсов около 10 КБ; сломанное зеркало не должно забить память, поэтому больше мегабайта не читаем. */
    private const val MAX_BYTES = 1_000_000

    private fun readLimited(stream: java.io.InputStream): String? = stream.use { input ->
        val out = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            if (out.size() + count > MAX_BYTES) return null
            out.write(buffer, 0, count)
        }
        out.toString(Charsets.UTF_8.name())
    }
}
