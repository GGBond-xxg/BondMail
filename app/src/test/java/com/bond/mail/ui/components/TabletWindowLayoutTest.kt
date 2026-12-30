package com.bond.mail.ui.components

import org.junit.Assert.*
import org.junit.Test

class TabletWindowLayoutTest {
    @Test fun phonesAndShortLandscapeWindowsKeepCompactChrome() {
        assertEquals(TabletWindowLayout(false, false), TabletWindowLayout.calculate(412f, 915f))
        assertEquals(TabletWindowLayout(false, false), TabletWindowLayout.calculate(915f, 412f))
        assertFalse(TabletWindowLayout.calculate(599f, 900f).useRail)
    }

    @Test fun portraitTabletAndSplitScreenKeepEnoughRoomForContent() {
        assertEquals(TabletWindowLayout(true, false), TabletWindowLayout.calculate(825.6f, 1238.4f))
        assertEquals(TabletWindowLayout(true, false), TabletWindowLayout.calculate(600f, 800f))
        assertFalse(TabletWindowLayout.calculate(999f, 800f).twoPane)
    }

    @Test fun wideTabletHasRoomForBothListAndReader() {
        assertEquals(TabletWindowLayout(true, true), TabletWindowLayout.calculate(1238.4f, 825.6f))
        assertTrue(TabletWindowLayout.calculate(1000f, 480f).twoPane)
        assertFalse(TabletWindowLayout.calculate(1200f, 479f).useRail)
    }
}
