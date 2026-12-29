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

    @Test fun unknownNamesAreFilledWithRecommended() = assertEquals(
        listOf(QuickAction.Goal, QuickAction.Transfer, QuickAction.Income),
        QuickActions.parse("Goal,nothing,Goal"),
    )

    @Test fun savedChoiceRoundTrips() {
        val actions = listOf(QuickAction.Loan, QuickAction.Template, QuickAction.Expense)
        assertEquals(actions, QuickActions.parse(QuickActions.format(actions)))
    }

    @Test fun assigningMovesOrReplaces() {
        val slots = listOf(QuickAction.Transfer, QuickAction.Income, QuickAction.Debt)
        assertEquals(listOf(QuickAction.Transfer, QuickAction.Goal, QuickAction.Debt), QuickActions.assign(slots, 1, QuickAction.Goal))
    }
}
