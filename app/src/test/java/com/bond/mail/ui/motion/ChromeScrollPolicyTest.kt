package com.bond.mail.ui.motion

import org.junit.Assert.*
import org.junit.Test

class ChromeScrollPolicyTest {
    @Test fun readerEdgeGestureCanHideActionsOnShortMailAndReturnToTopRestoresThem() {
        val policy = ChromeScrollPolicy(52f, 52f, keepVisibleForShortPages = false)
        assertTrue(policy.scroll(25f, true, scrollRange = 0f))
        assertFalse(policy.scroll(30f, true, scrollRange = 0f))
        assertFalse(policy.scroll(0f, false, scrollRange = 0f))
        assertTrue(policy.scroll(0f, false, atStart = true, scrollRange = 0f))
    }

    @Test fun shortPagesKeepChromeVisibleAndClearPendingMovement() {
        val policy = ChromeScrollPolicy(52f, 52f)
        assertTrue(policy.scroll(40f, true))
        repeat(5) {
            assertTrue(policy.scroll(500f, true, scrollRange = 0f))
            assertTrue(policy.scroll(30f, true, scrollRange = 30f))
        }
        assertTrue(policy.scroll(20f, true, scrollRange = 500f))
        assertFalse(policy.scroll(40f, true, scrollRange = 500f))
        assertTrue(policy.scroll(0f, false, scrollRange = 30f))
    }

    @Test fun readingHidesChromeAndReturningRevealsIt() {
        val policy = ChromeScrollPolicy(52f, 52f)
        assertTrue(policy.scroll(30f, true))
        assertTrue(policy.scroll(-0f, true)) // A horizontal-only event must not reset direction.
        assertFalse(policy.scroll(30f, true))
        assertFalse(policy.scroll(-20f, false))
        assertTrue(policy.scroll(-40f, false))
    }

    @Test fun directionChangesDoNotAccumulateFingerJitter() {
        val policy = ChromeScrollPolicy(52f, 52f)
        repeat(10) {
            assertTrue(policy.scroll(30f, true))
            assertTrue(policy.scroll(-10f, true))
        }
        assertFalse(policy.scroll(60f, true))
    }

    @Test fun idleAndTopBoundaryResetPendingMovement() {
        val policy = ChromeScrollPolicy(52f, 52f)
        assertTrue(policy.scroll(40f, true))
        policy.reset()
        assertTrue(policy.scroll(20f, true))
        assertTrue(policy.scroll(0f, false, atStart = true))
        assertTrue(policy.scroll(0f, true))
    }
}
