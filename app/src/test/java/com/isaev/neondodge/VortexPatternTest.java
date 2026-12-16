package com.isaev.neondodge;

import org.junit.Test;
import java.util.Random;
import static org.junit.Assert.*;

public class VortexPatternTest {
    @Test public void forceDecaysAndEndsExactlyAtRingBoundary() {
        assertEquals(0f, VortexPattern.pullScale(0f), 0f);
        assertTrue(VortexPattern.pullScale(149f) * 149f > VortexPattern.pullScale(200f) * 200f);
        assertEquals(0f, VortexPattern.pullScale(300f), 0f);
        assertEquals(0f, VortexPattern.pullScale(301f), 0f);
    }

    @Test public void burstRecoveryInterruptAndResetAtDifferentRates() {
        for (float dt : new float[]{1f/30f, 1f/60f, 1f/120f}) {
            for (boolean hard : new boolean[]{false, true}) {
                VortexPattern p = new VortexPattern();
                int shots = 0;
                while (!p.recovering()) { if (p.advance(dt, hard)) shots++; }
                assertEquals(7, shots);
                for (float t = dt; t < 1.12f; t += dt) assertFalse(p.advance(dt, hard));
                assertTrue(p.recovering());
                p.interrupt();
                assertFalse(p.advance(1f, hard));
                p.reset();
                assertTrue(p.advance(dt, hard));
            }
        }
    }

    @Test public void seededAlternatingFlankNodesHaveExteriorContactZones() {
        Random r = new Random(67013);
        for (int seed = 0; seed < 10000; seed++) {
            int hp = 1 + r.nextInt(3);
            int count = hp == 1 ? 3 : 2;
            boolean side = VortexPattern.conduitX(0, hp, 1080f, r.nextFloat()) > 540f;
            for (int i = 0; i < count; i++) {
                float x = VortexPattern.conduitX(i, hp, 1080f, r.nextFloat());
                assertEquals(i % 2 == 0 ? side : !side, x > 540f);
                assertTrue(Math.abs(x - 540f) > VortexPattern.RADIUS + 44f + 36f);
                assertTrue(x >= 36f + 44f && x <= 1080f - 36f - 44f);
            }
        }
    }
}
