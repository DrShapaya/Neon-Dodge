package com.isaev.neondodge;

import org.junit.Test;
import static org.junit.Assert.*;

public class RecoveryTimingTest {
    @Test public void heartClockCountsOnlyLivingPlayersBelowMaximum() {
        assertEquals(18f, RecoveryTiming.advanceHeart(18, 4, 3, 3, 1.75f), 0);
        assertEquals(18f, RecoveryTiming.advanceHeart(18, 4, 1, 1, 1.75f), 0);
        assertEquals(18f, RecoveryTiming.advanceHeart(18, 4, 0, 1, 1.75f), 0);
        assertEquals(11f, RecoveryTiming.advanceHeart(18, 4, 2, 3, 1.75f), 0);
        assertEquals(11f, RecoveryTiming.advanceHeart(18, 4, 1, 3, 1.75f), 0);
        assertEquals(0f, RecoveryTiming.advanceHeart(18, 18, 2, 3, 1f), 0);
        assertEquals(0f, RecoveryTiming.advanceHeart(24, 24, 2, 3, 1f), 0);
    }

    @Test public void initialShieldUsesOriginalSpecialSlotAndHasOrdinaryFall() {
        float ground = 1920f - 250f;
        float fallTime = (ground + 29f + 40f) / RecoveryTiming.SHIELD_FALL_SPEED;
        assertEquals(12f, RecoveryTiming.initialSpecial(0), 0);
        assertEquals(18f, RecoveryTiming.initialSpecial(1), 0);
        assertTrue(RecoveryTiming.initialSpecial(1) + fallTime < 25f);
        assertEquals(15f, RecoveryTiming.nextSpecial(0), 0);
        assertEquals(24f, RecoveryTiming.nextSpecial(1), 0);
        assertEquals(6.948f, (ground + 27f + 40f) / RecoveryTiming.HEART_FALL_SPEED, .001f);
    }

    @Test public void seededLaneHasReachableSeparationEvenAtTheEdges() {
        for (float px = 42; px <= 1038; px += 1) {
            for (float rolledX : new float[]{69, 1011}) {
                float x = RecoveryTiming.earlyShieldX(px, 69, 1011, rolledX);
                assertTrue(x >= 69 && x <= 1011);
                assertEquals(260f, Math.abs(x - px), 0);
            }
        }
    }
}
