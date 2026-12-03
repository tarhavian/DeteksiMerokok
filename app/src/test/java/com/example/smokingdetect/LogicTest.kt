package com.example.smokingdetect

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LogicTest {
    private var clock = 0L
    private fun engine() = VotingEngine { clock }

    @Test fun triggersOnlyWhenKReached() {
        clock = 0; val e = engine()
        repeat(3) { assertFalse(e.add(true, 6, 4, 5).triggered) }
        assertTrue(e.add(true, 6, 4, 5).triggered)
    }

    @Test fun cooldownBlocksThenReleases() {
        clock = 0; val e = engine()
        repeat(4) { e.add(true, 6, 4, 5) }
        clock = 2000
        val r = e.add(true, 6, 4, 5)
        assertFalse(r.triggered)
        assertEquals(3, r.cooldownLeftSec)
        clock = 6000
        val r2 = e.add(true, 6, 4, 5)
        assertTrue(r2.triggered)
    }

    @Test fun windowSlides() {
        clock = 0; val e = engine()
        repeat(3) { e.add(true, 6, 4, 5) }
        repeat(6) { e.add(false, 6, 4, 5) }
        assertEquals(0, e.add(false, 6, 4, 5).positives)
    }

    @Test fun displayLabelAndConfidence() {
        val pos = displayOf(0.89f, 0.70f)
        assertTrue(pos.smoking); assertEquals(0.89f, pos.confidence, 1e-6f)
        val neg = displayOf(0.30f, 0.70f)
        assertFalse(neg.smoking); assertEquals(0.70f, neg.confidence, 1e-6f)
        assertTrue(displayOf(0.70f, 0.70f).smoking)
    }

    @Test fun settingsNormalization() {
        val s = AppSettings(n = 3, k = 6, threshold = 0.73f).normalized()
        assertEquals(3, s.k)
        assertEquals(0.75f, s.threshold, 1e-6f)
    }
}
