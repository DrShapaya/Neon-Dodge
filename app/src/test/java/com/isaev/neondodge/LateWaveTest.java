package com.isaev.neondodge;

import org.junit.Test;
import java.util.Random;
import static org.junit.Assert.*;

public class LateWaveTest {
    @Test public void alternatesOnActiveTimeWithBossAndPause() {
        LateWave wave = new LateWave();
        int last = LateWave.NONE, starts = 0, lastStart = -1;
        int activeFrames = 0;
        for (int frame = 0; frame < 36000; frame++) {
            int before = wave.kind();
            if ((frame < 1800 || frame >= 3600) && (frame < 5000 || frame >= 7000)) {
                wave.advance(1f / 60f);
                activeFrames++;
            } else assertEquals(before, wave.kind());
            if (before == LateWave.NONE && wave.kind() != LateWave.NONE) {
                assertNotEquals(last, wave.kind());
                if (starts > 0) assertEquals(3600, activeFrames - lastStart, 1);
                lastStart = activeFrames;
                last = wave.kind();
                starts++;
            }
        }
        assertTrue(starts >= 8);
        wave.reset();
        wave.advance(1f / 60f);
        assertEquals(LateWave.MINES, wave.kind());
    }

    @Test public void seededSlotsNeverStackIntrosOrSpendRejectedCandidate() {
        Random rng = new Random(374838L);
        int introCount = 0;
        for (int seed = 0; seed < 40; seed++) {
            LateWave wave = new LateWave();
            float time = 0f, slot = 0f, lastIntro = -1f;
            int seen = 0;
            for (int frame = 0; frame < 2500; frame++) {
                if (rng.nextInt(5) == 0) continue;
                float dt = (1f + rng.nextInt(34)) / 1000f;
                time += dt;
                int before = wave.kind();
                wave.advance(dt);
                if (wave.kind() != before) seen = 0;
                slot -= dt;
                if (slot > 0f) continue;
                int candidate = wave.introCandidate();
                if (rng.nextInt(4) == 0) {
                    assertEquals(candidate, wave.introCandidate());
                    slot = .16f;
                    continue;
                }
                if (candidate != LateWave.NONE) {
                    assertTrue(time - lastIntro >= .4499f);
                    assertTrue(++seen <= 4);
                    wave.consumeIntro();
                    assertEquals(LateWave.NONE, wave.introCandidate());
                    lastIntro = time;
                    introCount++;
                }
                slot = .17f + rng.nextFloat() * .5f;
            }
        }
        assertTrue(introCount >= 150);
    }
}
