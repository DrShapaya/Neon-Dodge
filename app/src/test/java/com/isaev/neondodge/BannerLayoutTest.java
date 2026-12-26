package com.isaev.neondodge;

import org.junit.Test;
import static org.junit.Assert.*;

public class BannerLayoutTest {
    private final BannerLayout layout = new BannerLayout();

    @Test public void menuReservesSpaceOnlyAfterLoad() {
        assertEquals(0, layout.topMargin(0, 147));
        assertEquals(90, layout.topMargin(90, 147));
        layout.setLoaded(true);
        assertTrue(layout.visible(false));
        assertEquals(147, layout.topMargin(90, 147));
        assertEquals(160, layout.topMargin(160, 147));
        layout.setLoaded(false);
        assertEquals(90, layout.topMargin(90, 147));
    }

    @Test public void lateLoadWaitsUntilRunEnds() {
        layout.setRunning(true, false);
        layout.setLoaded(true);
        assertFalse(layout.visible(false));
        assertEquals(0, layout.topMargin(0, 147));
        layout.setRunning(false, true);
        assertTrue(layout.visible(false));
        assertEquals(147, layout.topMargin(0, 147));
    }

    @Test public void fullscreenAndRotationPreserveRunSpace() {
        layout.setRunning(true, true);
        assertFalse(layout.visible(true));
        assertEquals(147, layout.topMargin(0, 147));
        layout.setLoaded(false);
        assertFalse(layout.visible(false));
        assertEquals(147, layout.topMargin(0, 147));
        layout.setLoaded(true);
        assertTrue(layout.visible(false));
        layout.setRunning(false, false);
        assertEquals(0, layout.topMargin(0, 147));
    }
}
