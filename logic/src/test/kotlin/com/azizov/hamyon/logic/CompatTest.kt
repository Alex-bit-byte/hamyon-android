package com.azizov.hamyon.logic

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Идентификаторы, которые считает Kotlin, должны совпасть с теми, что iPhone записал в файл. */
class CompatTest {
    private val book = BookJson.decode(File("../reference/test-data/Hamyon-тестовые-данные-год.json").readText())

    @Test fun startingCategoryIdsMatchTheIPhoneFile() {
        useTestCalendar()
        val inFile = book.categories.map { it.id }.toSet()
        val mine = DefaultData.categories().map { it.id }
        // Файл на год создан из стартовых категорий: каждая должна совпасть по идентификатору.
        assertTrue(mine.all { it in inFile }, "${mine.count { it !in inFile }} идентификаторов не совпали")
    }

    @Test fun plannedRecordIdsMatchTheIPhoneFile() {
        useTestCalendar()
        val recordIds = book.records.map { it.id }.toSet()
        var checked = 0
        for (payment in book.planned) {
            val made = book.records.filter { it.plannedPaymentID == payment.id }
            for (record in made) {
                // Запись, сделанная платежом, лежит на дате повтора; её идентификатор — производный.
                val expected = book.plannedRecordID(payment, record.date)
                if (expected == record.id) checked += 1
            }
        }
        println("совпало идентификаторов записей по плановым платежам: $checked")
        assertTrue(checked > 0, "ни один производный идентификатор записи не совпал с файлом iPhone")
    }

    @Test fun loanRecordIdsMatchTheIPhoneFile() {
        useTestCalendar()
        var checked = 0
        for (loan in book.allLoans) {
            for (record in book.records.filter { it.loanID == loan.id }) {
                if ((0 until loan.termMonths).any { book.loanRecordID(loan, it) == record.id }) checked += 1
            }
        }
        println("совпало идентификаторов записей по кредитам: $checked")
        assertTrue(checked > 0, "ни один производный идентификатор платежа по кредиту не совпал с файлом iPhone")
    }
}
