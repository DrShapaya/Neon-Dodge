package com.isaev.neondodge;

import org.junit.Test;
import static org.junit.Assert.*;

public class TouchControlTest {
    @Test public void allOffsetsReachBothEdgesWithSafeInsets() {
        for (float floor : new float[]{1600, 1920, 2460}) {
            for (float offset : new float[]{0, 110, 300}) {
                float min = 310;
                float max = floor - 60;
                assertEquals(min, TouchControl.y(80, offset, min, max, floor), 0f);
                assertEquals(max, TouchControl.y(floor - 18, offset, min, max, floor), 0f);
                float previous = min;
                for (int i = 80; i <= floor; i++) {
                    float next = TouchControl.y(i, offset, min, max, floor);
                    assertTrue(next >= previous && next <= max);
                    previous = next;
                }
                assertEquals(850 - offset, TouchControl.y(850, offset, min, max, floor), 0f);
            }
        }
    }

    @Test public void handoffIsStationaryAtAnchorAndKeepsBothEdges() {
        assertEquals(520f, TouchControl.handoffTarget(1400, 1400, 520, 80, 1830, 290, 1770), 0f);
        assertEquals(290f, TouchControl.handoffTarget(80, 1400, 520, 80, 1830, 290, 1770), 0f);
        assertEquals(1770f, TouchControl.handoffTarget(1830, 1400, 520, 80, 1830, 290, 1770), 0f);
    }
}
