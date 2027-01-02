package com.azizov.hamyon.logic

import java.time.Duration
import java.time.Instant
import org.junit.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Те же случаи, что в `ReviewMomentTests` на iPhone. */
class ReviewMomentTest {
    private val start = Instant.ofEpochSecond(1_800_000_000)

    @Test fun asksAfterTheThirdRecordOnTheFirstDay() {
        assertFalse(ReviewMoment().isDue(start, "1.0"))
        assertFalse(ReviewMoment(records = 2).isDue(start, "1.0"))
        assertTrue(ReviewMoment(records = 3).isDue(start, "1.0"))
        assertFalse(ReviewMoment(records = 3, askedAt = start, askedVersion = "1.0").isDue(start, "1.0"))
    }

    @Test fun asksAgainOnlyInANewVersionAfterThePause() {
        val asked = ReviewMoment(records = 9, askedAt = start, askedVersion = "1.0")
        val later = start + ReviewMoment.PAUSE
        assertFalse(asked.isDue(later - Duration.ofDays(1), "1.1"))
        assertTrue(asked.isDue(later, "1.1"))
        assertFalse(asked.isDue(later, "1.0"))
    }
}
