package com.isaev.neondodge;

import org.junit.Test;
import static org.junit.Assert.*;

public class PrismLaserTest {
    @Test public void onlyTrackingFollowsPlayerAndEmitter() {
        PrismLaser beam = new PrismLaser();
        beam.begin(540, 360);
        beam.advance(0.05f, 600, 380);
        assertTrue(beam.x > 540);
        assertEquals(380, beam.startY, 0f);
        while (beam.phase == PrismLaser.Phase.TRACK) {
            beam.advance(0.01f, 600, 380);
        }
        float x = beam.x;
        float y = beam.startY;
        while (beam.phase == PrismLaser.Phase.LOCK) {
            assertFalse(beam.contains(x, 700, 1920, 36));
            beam.advance(0.01f, 150, 500);
        }
        assertEquals(PrismLaser.Phase.FIRE, beam.phase);
        assertEquals(x, beam.x, 0f);
        assertEquals(y, beam.startY, 0f);
        assertTrue(beam.contains(beam.left(36) + 0.01f, 700, 1920, 36));
        assertTrue(beam.contains(beam.right(36) - 0.01f, 700, 1920, 36));
        assertFalse(beam.contains(beam.left(36) - 0.01f, 700, 1920, 36));
        assertFalse(beam.contains(beam.right(36) + 0.01f, 700, 1920, 36));
        assertFalse(beam.contains(x, y - 0.01f, 1920, 36));
        assertFalse(beam.contains(x, 1921, 1920, 36));
        beam.cancel();
        assertFalse(beam.contains(x, 700, 1920, 36));
    }

    @Test public void timingsAndExitRemainFairAt60_90_120Hz() {
        for (int fps : new int[]{60, 90, 120}) {
            for (float origin : new float[]{42, 540, 1038}) {
                PrismLaser beam = new PrismLaser();
                beam.begin(origin, 330);
                float dt = 1f / fps;
                int frames = 0;
                while (beam.phase == PrismLaser.Phase.TRACK) {
                    beam.advance(dt, origin, 330);
                    frames++;
                }
                assertEquals(PrismLaser.TRACK_SECONDS, frames * dt, dt + 0.0001f);
                float moved = origin;
                float exit = origin > 540 ? origin - 95f : origin + 95f;
                int lockFrames = 0;
                while (beam.phase == PrismLaser.Phase.LOCK) {
                    moved += (exit - moved) * (1f - (float) Math.exp(-16f * dt));
                    beam.advance(dt, moved, 330);
                    lockFrames++;
                }
                assertEquals(PrismLaser.LOCK_SECONDS, lockFrames * dt, dt + 0.0001f);
                assertFalse(beam.contains(moved, 900, 1920, 36));
                assertTrue(beam.contains(origin, 900, 1920, 36));
                int fireFrames = 0;
                while (beam.phase == PrismLaser.Phase.FIRE) {
                    beam.advance(dt, moved, 330);
                    fireFrames++;
                }
                assertEquals(PrismLaser.FIRE_SECONDS, fireFrames * dt, dt + 0.0001f);
                assertFalse(beam.contains(origin, 900, 1920, 36));
                int recoveryFrames = 0;
                while (beam.phase == PrismLaser.Phase.RECOVER) {
                    beam.advance(dt, moved, 330);
                    recoveryFrames++;
                }
                assertEquals(PrismLaser.RECOVER_SECONDS, recoveryFrames * dt, dt + 0.0001f);
                assertEquals(PrismLaser.Phase.IDLE, beam.phase);
            }
        }
    }
}
