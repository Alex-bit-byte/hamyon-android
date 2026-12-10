package com.azizov.hamyon.logic

import kotlin.test.Test
import kotlin.test.assertEquals

class QuickActionTest {
    @Test fun emptyGivesRecommended() = assertEquals(QuickActions.recommended, QuickActions.parse(""))

    @Test fun unknownAndRepeatedAreDropped() = assertEquals(
        listOf(QuickAction.Loan, QuickAction.Transfer, QuickAction.Income),
        QuickActions.parse("Loan,Loan,Nonsense"),
    )

    @Test fun assigningUsedActionSwaps() {
        val slots = listOf(QuickAction.Transfer, QuickAction.Income, QuickAction.Debt)
        assertEquals(listOf(QuickAction.Debt, QuickAction.Income, QuickAction.Transfer), QuickActions.assign(slots, 0, QuickAction.Debt))
        assertEquals(listOf(QuickAction.Transfer, QuickAction.Budget, QuickAction.Debt), QuickActions.assign(slots, 1, QuickAction.Budget))
    }
}
