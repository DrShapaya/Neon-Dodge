package com.isaev.neondodge;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class WorldFxTest {
    @Test public void quietFrameKeepsExistingInk() {
        WorldFx fx = WorldFx.forFrame(true, false, 1, 96, 4);
        assertEquals(WorldFx.NORMAL, fx);
        assertEquals(0, fx.firstParticle(96));
        assertEquals(0, fx.firstScore(4));
        assertEquals(190, fx.glowAlpha(190));
        assertEquals(255, fx.glowAlpha(280));
    }

    @Test public void warningOrStackedEffectsReduceGlowWithoutBrighteningDimSprites() {
        assertEquals(WorldFx.BUSY, WorldFx.forFrame(true, true, 0, 1, 0));
        WorldFx fx = WorldFx.forFrame(true, false, 2, 1, 0);
        assertEquals(WorldFx.BUSY, fx);
        assertEquals(112, fx.glowAlpha(190));
        assertEquals(40, fx.glowAlpha(40));
        assertEquals(0, fx.firstParticle(1));
        assertEquals(0, fx.firstScore(0));
    }

    @Test public void burstsKeepNewestParticlesAndScores() {
        assertEquals(WorldFx.BUSY, WorldFx.forFrame(true, false, 0, 97, 0));
        assertEquals(WorldFx.BUSY, WorldFx.forFrame(true, false, 0, 0, 5));
        WorldFx fx = WorldFx.forFrame(true, false, 0, 421, 28);
        assertEquals(421 - 96, fx.firstParticle(421));
        assertEquals(28 - 4, fx.firstScore(28));
    }

    @Test public void disabledAnimationsSuppressSparksAndGlowButKeepLatestScore() {
        WorldFx fx = WorldFx.forFrame(false, true, 4, 421, 28);
        assertEquals(WorldFx.REDUCED, fx);
        assertEquals(421, fx.firstParticle(421));
        assertEquals(27, fx.firstScore(28));
        assertEquals(0, fx.firstScore(0));
        assertEquals(0, fx.glowAlpha(255));
    }
}
