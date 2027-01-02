package com.azizov.hamyon.logic

import java.time.Duration
import java.time.Instant

/**
 * Когда просить оценку в магазине (как `ReviewMoment` на iPhone): после сохранённой записи, самое раннее после третьей,
 * хоть в первый день. Ещё раз — только в новой версии и не раньше чем через 120 дней. Само окно показывает Google Play.
 */
data class ReviewMoment(val records: Int = 0, val askedAt: Instant? = null, val askedVersion: String = "") {
    fun isDue(now: Instant, version: String): Boolean {
        if (records < RECORDS) return false
        val asked = askedAt ?: return true
        return now >= asked + PAUSE && askedVersion != version
    }

    companion object {
        const val RECORDS = 3
        val PAUSE: Duration = Duration.ofDays(120)
    }
}
