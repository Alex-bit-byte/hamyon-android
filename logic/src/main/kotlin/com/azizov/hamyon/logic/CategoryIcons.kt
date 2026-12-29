package com.azizov.hamyon.logic

/**
 * Значки, из которых выбирают, по темам, и слова, которым каждый подходит: по ним значок находится по названию
 * категории. Сами списки в `CategoryIconsData.kt` (из iPhone-версии, `tools/ios-icons.py`).
 */
object CategoryIcons {
    /**
     * [symbol] — имя SF Symbol, как в файле данных. [words] и [english] — начала слов через пробел, строчными,
     * «е» вместо «ё»; с «=» слово целиком: «=кот» — это не «котлеты».
     */
    class Icon(val symbol: String, private val words: String, private val english: String) {
        private val own by lazy { split(words) }
        private val both by lazy { own + split(english) }

        /** Название часто набирают по-русски при любом языке приложения, поэтому русские слова действуют всегда. */
        internal fun patterns(language: AppLanguage): List<String> = if (language == AppLanguage.En) both else own

        private fun split(line: String) = line.split(' ').filter { it.isNotEmpty() }
    }

    /** [title] — русское название темы, оно же ключ. */
    class Group(val title: String, val icons: List<Icon>)

    val groups: List<Group> by lazy { categoryIconGroups() }
    private val all: List<Icon> by lazy { groups.flatMap { it.icons } }

    /** Значки, подходящие названию, лучший первым. Последнее слово может быть недописанным: значки видны, пока его набирают. */
    fun suggest(name: String, limit: Int = 6, language: AppLanguage = Language.current): List<String> =
        ranked(name, unfinished = true, language).take(limit)

    /** Значок, который ставится сам: только по словам, которые там правда есть, «сало» ещё не «салон». */
    fun best(name: String, language: AppLanguage = Language.current): String? = ranked(name, unfinished = false, language).firstOrNull()

    private fun ranked(name: String, unfinished: Boolean, language: AppLanguage): List<String> {
        val words = name.lowercase().replace('ё', 'е').split { !it.isLetterOrDigit() && it != '-' }
        if (words.isEmpty()) return emptyList()
        return all.mapNotNull { icon ->
            var score = 0
            words.forEachIndexed { place, word ->
                val last = unfinished && place == words.lastIndex
                score += icon.patterns(language).maxOfOrNull { fit(word, it, last) } ?: 0
            }
            if (score > 0) icon.symbol to score else null
        }.sortedByDescending { it.second }.map { it.first } // сортировка устойчивая: при равенстве — порядок каталога
    }

    private inline fun String.split(isSeparator: (Char) -> Boolean): List<String> {
        val result = mutableListOf<String>()
        var start = 0
        for (i in 0..length) {
            if (i == length || isSeparator(this[i])) {
                if (i > start) result.add(substring(start, i))
                start = i + 1
            }
        }
        return result
    }

    /** Чем длиннее совпавшее начало, тем вернее: «садик» идёт раньше «сада». */
    private fun fit(word: String, pattern: String, unfinished: Boolean): Int {
        val whole = pattern.startsWith("=")
        val stem = if (whole) pattern.drop(1) else pattern
        if (word == stem || (!whole && word.startsWith(stem))) return 100 + stem.length
        return if (unfinished && word.length >= 3 && stem.startsWith(word)) word.length else 0
    }
}
