package com.isaev.neondodge;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ThreatGeometryTest {
    private static final float PLAYER_RADIUS = 36f;

    @Test
    public void apexWarningIncludesPlayerRadiusAtEachStage() {
        for (int stage = 1; stage <= 9; stage++) {
            float bossRadius = 90f + Math.min(6, stage) * 6f;
            float edge = ThreatGeometry.radialContactRadius(bossRadius, PLAYER_RADIUS);
            assertEquals(new float[]{132f, 138f, 144f, 150f, 156f, 162f, 162f, 162f, 162f}[stage - 1],
                    edge, 0f);
            assertTrue("just inside", (edge - 0.25f) * (edge - 0.25f) < edge * edge);
            assertFalse("just outside", (edge + 0.25f) * (edge + 0.25f) < edge * edge);
        }
    }

    @Test
    public void apexWarningUsesTheActualDashEndpoint() {
        assertEquals(1630f, ThreatGeometry.apexDashTargetY(1670f), 0f);
        assertEquals(2065f, ThreatGeometry.apexDashTargetY(2105f), 0f);
    }

    @Test
    public void prismRailsUseTheEffectiveHalfWidthNotTheBeamCore() {
        float edge = ThreatGeometry.laserContactHalfWidth(26f, PLAYER_RADIUS);
        assertEquals(51.92f, edge, 0.00001f);
        assertTrue(Math.abs(-51.9f) < edge);
        assertFalse(Math.abs(52f) < edge);
        assertFalse(Math.abs(-52f) < edge);
    }

    @Test
    public void mineRingIncludesContactAtThePlayerCenter() {
        float edge = ThreatGeometry.radialContactRadius(220f, PLAYER_RADIUS);
        assertEquals(256f, edge, 0f);
        assertTrue(255f * 255f <= edge * edge);
        assertTrue(256f * 256f <= edge * edge);
        assertFalse(257f * 257f <= edge * edge);
    }
}
