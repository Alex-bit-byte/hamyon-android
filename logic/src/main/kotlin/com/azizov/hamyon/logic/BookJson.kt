package com.azizov.hamyon.logic

import kotlinx.serialization.json.Json

/** Чтение и запись файла `Book` в том же виде, что у iPhone. */
object BookJson {
    private val json = Json {
        // Пишем и значения по умолчанию, как iPhone; пустые необязательные поля не пишем.
        encodeDefaults = true
        explicitNulls = false
        prettyPrint = true
        // Неизвестные поля пропускаем; более новую версию файла отсекает проверка `version` при открытии.
        ignoreUnknownKeys = true
    }

    fun decode(text: String): Book = json.decodeFromString(Book.serializer(), text)

    fun encode(book: Book): String = json.encodeToString(Book.serializer(), book)
}
