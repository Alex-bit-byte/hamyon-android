package com.azizov.hamyon.logic

/** Языки интерфейса. Код совпадает с папкой переводов (`values`, `values-en`) и с iPhone. */
enum class AppLanguage(val code: String, /** Название на самом языке: список читает и тот, кто не знает текущего. */ val title: String) {
    Ru("ru", "Русский"),
    En("en", "English");

    companion object {
        fun of(code: String): AppLanguage? = entries.firstOrNull { it.code == code }

        /** Первый знакомый из желаемых языков; если ни одного — английский. Принимает метки вида «ru-RU». */
        fun best(wished: List<String>): AppLanguage =
            wished.firstNotNullOfOrNull { tag -> of(tag.substringBefore('-').substringBefore('_').lowercase()) } ?: En
    }
}

/**
 * Язык слов, которые приложение само пишет в книгу и в выгрузку: стартовые категории, примечания, заголовки CSV.
 * Тексты экранов лежат в ресурсах приложения. Русский текст служит ключом, как на iPhone.
 */
object Language {
    @Volatile var current: AppLanguage = AppLanguage.Ru

    fun tr(key: String, language: AppLanguage = current): String = when (language) {
        AppLanguage.Ru -> key
        AppLanguage.En -> ENGLISH_WORDS[key] ?: key
    }

    /** Как слово пишется на всех языках: записанное в книгу узнаётся и после смены языка. */
    fun spellings(key: String): Set<String> = AppLanguage.entries.mapTo(linkedSetOf(key)) { tr(key, it) }
}

/** Английские слова для [Language.tr]; переводы те же, что в `Localizable.xcstrings` на iPhone. */
internal val ENGLISH_WORDS: Map<String, String> = mapOf(
)
