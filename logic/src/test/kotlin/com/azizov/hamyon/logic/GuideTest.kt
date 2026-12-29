package com.azizov.hamyon.logic

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GuideTest {
    private class Memory : GuideStorage {
        private var tours = emptyList<String>()
        private var tips = emptyList<String>()
        override fun tours() = tours
        override fun tips() = tips
        override fun save(tours: List<String>, tips: List<String>) {
            this.tours = tours
            this.tips = tips
        }
    }

    private fun guide(kept: Memory = Memory(), allowed: Boolean = true) = Guide(kept, allowed)

    private val Guide.pending get() = state.value.pending
    private val Guide.tips get() = state.value.tips

    @Test
    fun thoseWhoHadTheAppBeforeSeeNothing() {
        val guide = guide()
        guide.start(GuideTour.Home)
        assertNull(guide.step)
        assertTrue(guide.pending.isEmpty())
        assertTrue(guide.tips.isEmpty())
    }

    @Test
    fun aPartGoesInOrderAndEndsOnlyItself() {
        val guide = guide()
        guide.begin()
        assertNull(guide.step)
        guide.start(GuideTour.Home, setOf(GuideStep.Balance, GuideStep.Hold))
        assertEquals(GuideStep.Cash, guide.step)
        for (step in listOf(GuideStep.Account, GuideStep.Carousel, GuideStep.Pull, GuideStep.Setup, GuideStep.ToRecords)) {
            guide.next()
            assertEquals(step, guide.step)
        }
        guide.next()
        assertNull(guide.step)
        assertEquals(setOf(GuideTour.Records, GuideTour.Statistics, GuideTour.Plans), guide.pending)
        guide.start(GuideTour.Home)
        assertNull(guide.step)
    }

    @Test
    fun closedInTheMiddleThePartBeginsAgain() {
        val kept = Memory()
        val first = guide(kept)
        first.begin()
        first.start(GuideTour.Records)
        first.next()
        val later = guide(kept)
        assertTrue(GuideTour.Records in later.pending)
        later.start(GuideTour.Records)
        assertEquals(GuideStep.Calendar, later.step)
        assertTrue(guide(kept, allowed = false).pending.isEmpty())
    }

    @Test
    fun tipsWaitForTheirScreenAndLeaveOnce() {
        val kept = Memory()
        val first = guide(kept)
        first.begin()
        assertFalse(first.due(GuideTip.Records))
        first.skipAll()
        assertTrue(first.due(GuideTip.Records))
        first.dismiss(GuideTip.Records)
        val later = guide(kept)
        assertTrue(later.pending.isEmpty())
        assertEquals(setOf(GuideTip.Frequent, GuideTip.Planned, GuideTip.Backup), later.tips)
    }

    @Test
    fun erasingEverythingClearsIt() {
        val kept = Memory()
        val first = guide(kept)
        first.begin()
        first.reset()
        assertTrue(guide(kept).pending.isEmpty())
        assertTrue(guide(kept).tips.isEmpty())
    }

    @Test
    fun aScreenBuiltAnewIsNotTakenForGone() {
        val guide = guide()
        val old = Any()
        val new = Any()
        guide.appeared(GuidePlace.Home, old)
        guide.appeared(GuidePlace.Home, new)
        guide.disappeared(GuidePlace.Home, old)
        assertTrue(guide.isShown(GuidePlace.Home))
        guide.disappeared(GuidePlace.Home, new)
        assertFalse(guide.isShown(GuidePlace.Home))
    }

    @Test
    fun leavingTheSectionEndsThePlans() {
        val guide = guide()
        val token = Any()
        guide.begin()
        guide.start(GuideTour.Plans)
        assertEquals(GuidePlace.Plans, guide.step?.place)
        repeat(2) { guide.next() }
        assertEquals(GuidePlace.Budgets, guide.step?.place)
        guide.appeared(GuidePlace.Budgets, token)
        guide.disappeared(GuidePlace.Budgets, token)
        assertNull(guide.step)
        assertFalse(GuideTour.Plans in guide.pending)
    }
}
