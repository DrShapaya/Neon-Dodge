package com.isaev.neondodge;

import org.junit.Test;
import static com.isaev.neondodge.ClassicLesson.Event.*;
import static org.junit.Assert.*;

public class ClassicLessonTest {
    @Test public void onlyUnlearnedFreshClassicOrExplicitReplayIsEligible() {
        for (int mask = 0; mask < 16; mask++) {
            boolean classic = (mask & 1) != 0, done = (mask & 2) != 0;
            boolean fresh = (mask & 4) != 0, replay = (mask & 8) != 0;
            assertEquals(classic && !done && (fresh || replay),
                    ClassicLesson.shouldOffer(classic, done, fresh, replay));
        }
    }

    @Test public void remoteTapAndManyShortTapsAreNotDrag() {
        ClassicLesson t = new ClassicLesson();
        t.start();
        for (int i = 0; i < 40; i++) {
            t.down(750, 330);
            assertFalse(t.move(761));
            assertEquals(NONE, t.frame(.015f, 330f, false, false));
            t.release();
        }
        t.down(330, 330);
        assertTrue(t.move(750));
        assertEquals(NONE, t.frame(.03f, 550, false, false)); // finger far ahead of sphere
        assertEquals(DODGE_READY, t.frame(.03f, 696, false, false));
        assertFalse(t.move(330)); // the old pointer cannot complete step 2
        assertEquals(DODGE_RETRY, t.frame(.03f, 330, false, true));
    }

    @Test public void contactTakesPrecedenceOverPassAndRequiresNewDeliberateDodge() {
        ClassicLesson t = atDodge();
        t.down(750, 750);
        assertTrue(t.move(330));
        assertEquals(DODGE_RETRY, t.frame(.06f, 330, true, true));
        assertFalse(t.move(330)); // repeating a touch event after retry cannot pass
        t.down(750, 750);
        assertTrue(t.move(330));
        assertEquals(NONE, t.frame(.06f, 330, false, false));
        t.release();
        assertEquals(COMPLETE, t.frame(.06f, 330, false, true));
        t.stop();
        assertEquals(NONE, t.frame(.06f, 330, false, true));
    }

    @Test public void pauseDropsPartialGestureAndTimeoutBoundsThePrelude() {
        ClassicLesson t = new ClassicLesson();
        t.start();
        t.down(330, 330);
        t.move(720);
        t.release(); // lifecycle pause cancels the owned pointer, and does not clock frame()
        assertFalse(t.move(750));
        assertEquals(NONE, t.frame(.06f, 720, false, false));
        assertEquals(TIMEOUT, t.frame(ClassicLesson.TIME_LIMIT, 720, false, false));
        t.stop();
        t.start();
        assertEquals(ClassicLesson.Step.DRAG, t.step());
        assertEquals(NONE, t.frame(.06f, 330, false, false));
    }

    private ClassicLesson atDodge() {
        ClassicLesson t = new ClassicLesson();
        t.start();
        t.down(330, 330);
        t.move(750);
        assertEquals(DODGE_READY, t.frame(.05f, 750, false, false));
        return t;
    }
}
