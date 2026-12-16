package com.isaev.neondodge;

import org.junit.Test;
import java.util.Random;
import static org.junit.Assert.*;

public class NexusWindowTest {
    @Test public void seededWindowStaysFixedAndAlwaysReachable() {
        for (int fps : new int[]{60, 90, 120}) {
            Random r = new Random(9137);
            for (int x = 42; x <= 1038; x += 3) {
                NexusWindow window = new NexusWindow();
                window.begin(x, r.nextFloat());
                assertTrue(Math.abs(window.center - x) <= NexusWindow.MAX_TRAVEL);
                assertTrue(window.left(36f) > 42f);
                assertTrue(window.right(36f) < 1038f);
                float left = window.left(36f);
                float right = window.right(36f);
                float dt = 1f / fps;
                float moved = x;
                int frames = 0;
                while (window.phase == NexusWindow.Phase.WARN || window.phase == NexusWindow.Phase.BRACE) {
                    assertFalse(window.hits(0f, 36f));
                    assertEquals(left, window.left(36f), 0f);
                    assertEquals(right, window.right(36f), 0f);
                    moved += (window.center - moved) * (1f - (float) Math.exp(-16f * dt));
                    window.advance(dt);
                    frames++;
                }
                assertEquals(NexusWindow.Phase.STRIKE, window.phase);
                assertEquals(NexusWindow.WARN_SECONDS + NexusWindow.BRACE_SECONDS, frames * dt, dt);
                assertFalse(window.hits(moved, 36f));
                assertFalse(window.hits(left, 36f));
                assertFalse(window.hits(right, 36f));
                assertTrue(window.hits(left - 0.01f, 36f));
                assertTrue(window.hits(right + 0.01f, 36f));
            }
        }
    }

    @Test public void cancelAndRecoveryRemoveDamageAndWarning() {
        for (int fps : new int[]{60, 90, 120}) {
            NexusWindow window = new NexusWindow();
            window.begin(540f, .5f);
            float dt = 1f / fps;
            int frames = 0;
            while (window.phase != NexusWindow.Phase.RECOVER) {
                window.advance(dt);
                frames++;
            }
            assertEquals(1.6f, frames * dt, dt);
            assertFalse(window.hits(0, 36));
            assertFalse(window.visible());
            for (int i = 0; i < fps; i++) {
                window.advance(dt);
            }
            assertEquals(NexusWindow.Phase.IDLE, window.phase);
            window.begin(540f, .5f);
            window.cancel();
            assertEquals(NexusWindow.Phase.IDLE, window.phase);
            assertFalse(window.visible());
        }
    }
}
