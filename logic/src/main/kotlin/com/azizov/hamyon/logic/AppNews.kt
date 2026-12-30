package com.azizov.hamyon.logic

/** Номер версии по частям: 1.10 новее 1.9 и равна 1.10.0. Null — это не номер. */
private fun parts(version: String): List<Int>? =
    version.split(".").map { it.toIntOrNull()?.takeIf { n -> n >= 0 } ?: return null }.dropLastWhile { it == 0 }

private fun compare(one: List<Int>, two: List<Int>): Int {
    for (i in 0 until maxOf(one.size, two.size)) {
        val step = (one.getOrElse(i) { 0 }).compareTo(two.getOrElse(i) { 0 })
        if (step != 0) return step
    }
    return 0
}

object AppNews {
    /**
     * Версии из [releases], о которых пора рассказать: вышедшие после [last] и не новее [current].
     * Пустая [last] — версия, где окна «Что нового» ещё не было.
     */
    fun since(last: String, current: String, releases: List<String>): List<String> {
        val now = parts(current) ?: return emptyList()
        val seen = parts(last)
        return releases.filter { release ->
            val version = parts(release) ?: return@filter false
            compare(version, now) <= 0 && (seen == null || compare(version, seen) > 0)
        }
    }
}
