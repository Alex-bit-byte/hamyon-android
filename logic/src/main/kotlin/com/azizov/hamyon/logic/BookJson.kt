package com.azizov.hamyon.logic

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive

/** Файл записан более новой версией приложения: его нельзя читать и нельзя трогать. */
class NewerVersionException(val version: Int) : Exception("Формат файла $version новее поддерживаемого ${Book.CURRENT_VERSION}")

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

    /** Читает файл как хранилище: отказывает более новой версии формата и приводит старую к текущей. */
    fun decodeForStore(text: String): Book {
        val version = (json.parseToJsonElement(text) as? JsonObject)?.get("version")?.jsonPrimitive?.intOrNull
        if (version != null && version > Book.CURRENT_VERSION) throw NewerVersionException(version)
        return decode(text).migrate()
    }

    fun encode(book: Book): String = json.encodeToString(Book.serializer(), book)
}
