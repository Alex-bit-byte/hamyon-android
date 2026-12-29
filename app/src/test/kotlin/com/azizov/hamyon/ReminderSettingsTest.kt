package com.azizov.hamyon

import com.azizov.hamyon.data.Settings
import org.junit.Test
import kotlin.test.assertEquals

/** Кому напоминания включены с самого начала, а кого сначала спросят. */
class ReminderSettingsTest {
    private fun Settings.flags() = listOf(remindPayments, remindDebts, remindBudgets, remindLoans, remindersOffered)

    @Test fun aNewUserHasRemindersOffAndIsAsked() {
        val fresh = Settings().settleReminders(isSetUp = false)
        assertEquals(listOf<Boolean?>(false, false, false, false, false), fresh.flags())
        // Закрыли на предложении, валюта уже выбрана: спросим снова, всё ещё выключено.
        assertEquals(fresh.flags(), fresh.settleReminders(isSetUp = true).flags())
    }

    @Test fun anOldUserKeepsTheRemindersAndIsNotAsked() {
        val old = Settings(remindPayments = true, remindLoans = true)
        assertEquals(listOf<Boolean?>(true, false, false, true, true), old.settleReminders(isSetUp = true).flags())
        val chosen = Settings(remindPayments = false, remindBudgets = true, remindLoans = true)
        assertEquals(listOf<Boolean?>(false, false, true, true, true), chosen.settleReminders(isSetUp = true).flags())
    }

    @Test fun anAnsweredOfferIsNotTouched() {
        val answered = Settings(remindBudgets = true, remindersOffered = true)
        assertEquals(answered, answered.settleReminders(isSetUp = false))
    }
}
