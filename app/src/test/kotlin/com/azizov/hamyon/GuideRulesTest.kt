package com.azizov.hamyon

import androidx.compose.ui.geometry.Rect
import com.azizov.hamyon.logic.GuideStep
import com.azizov.hamyon.logic.GuideTour
import com.azizov.hamyon.ui.guide.GuideCardSide
import com.azizov.hamyon.ui.guide.guideCardSide
import com.azizov.hamyon.ui.guide.guideHole
import com.azizov.hamyon.ui.guide.guideSkipped
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class GuideRulesTest {
    private val all = GuideTour.entries.toSet()

    @Test
    fun aNewBookWithOneAccountSkipsNothing() {
        assertEquals(emptySet(), guideSkipped(true, true, all, turnsCharts = true, screenReader = false))
    }

    @Test
    fun whatMakesNoSenseIsSkipped() {
        assertEquals(
            setOf(GuideStep.Balance, GuideStep.Account, GuideStep.Carousel, GuideStep.ToRecords, GuideStep.ToPlans),
            guideSkipped(false, false, setOf(GuideTour.Home, GuideTour.Statistics), turnsCharts = false, screenReader = false),
        )
        assertEquals(
            setOf(GuideStep.Pull, GuideStep.Hold, GuideStep.OpenBudgets, GuideStep.SectionPull),
            guideSkipped(true, true, all, turnsCharts = true, screenReader = true),
        )
    }

    @Test
    fun theWindowFollowsTheMark() {
        val frames = mapOf(
            GuideStep.Cash to Rect(10f, 10f, 110f, 60f),
            GuideStep.Balance to Rect(0f, 100f, 400f, 300f),
            GuideStep.Calendar to Rect(300f, 40f, 340f, 72f),
            GuideStep.BalancePage to Rect(0f, 120f, 400f, 170f),
        )
        assertEquals(Rect(6f, 6f, 114f, 64f), guideHole(GuideStep.Cash, frames, true, 900f))
        assertEquals(Rect(-8f, 92f, 408f, 308f), guideHole(GuideStep.Cash, frames, false, 900f))
        assertEquals(Rect(294f, 30f, 346f, 82f), guideHole(GuideStep.Calendar, frames, true, 900f))
        assertEquals(Rect(6f, 120f, 394f, 625f), guideHole(GuideStep.ReportPage, frames, true, 900f))
        assertNull(guideHole(GuideStep.Pull, frames, true, 900f))
        assertNull(guideHole(GuideStep.Setup, frames, true, 900f))
    }

    @Test
    fun theCardTakesTheRoomierSide() {
        assertEquals(GuideCardSide.Below, guideCardSide(GuideStep.Calendar, Rect(0f, 40f, 50f, 90f), 900f))
        assertEquals(GuideCardSide.Above, guideCardSide(GuideStep.Hold, Rect(0f, 800f, 50f, 860f), 900f))
        assertEquals(GuideCardSide.Low, guideCardSide(GuideStep.Days, Rect(0f, 200f, 50f, 700f), 900f))
        assertEquals(GuideCardSide.Low, guideCardSide(GuideStep.Hold, Rect(0f, 300f, 50f, 660f), 900f, need = 320f))
        assertEquals(GuideCardSide.Low, guideCardSide(GuideStep.Pull, null, 900f))
        assertEquals(GuideCardSide.Center, guideCardSide(GuideStep.Calendar, null, 900f))
    }
}
