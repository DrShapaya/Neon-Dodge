package com.isaev.neondodge;

import org.junit.Test;

import static org.junit.Assert.*;

public class ResultLayoutTest {
    @Test public void scoreAndActionsStayOutsideScrollingDetails() {
        for (int[] screen : new int[][]{{320,568}, {360,640}, {412,916}, {600,800}, {640,360}}) {
            for (int banner : new int[]{0, 50, 90}) {
                int height = screen[1] - banner;
                float scale = Math.min(screen[0] / 1080f, height / 1920f);
                for (int status : new int[]{0, 24, 48}) {
                    for (int nav : new int[]{0, 24, 48}) {
                        float top = status / scale;
                        float bottom = (height - nav) / scale;
                        for (boolean pending : new boolean[]{false, true}) {
                            ResultLayout layout = new ResultLayout(top, bottom, pending);
                            float half = layout.actionHeight / 2f;
                            assertTrue(layout.detailsTop > top);
                            assertTrue(layout.detailsBottom - layout.detailsTop > 122f);
                            float first = pending ? layout.reviveY : layout.againY;
                            assertTrue(layout.detailsBottom + 6f < first - half);
                            if (pending) assertTrue(layout.reviveY + half + 12f < layout.againY - half);
                            assertTrue(layout.againY + half + 12f < layout.menuY - half);
                            assertTrue(layout.menuY + half + 6f < bottom);
                        }
                    }
                }
            }
        }
    }

    @Test public void longScoresFitWithoutTruncationOrEnlargingShortScores() {
        assertEquals(158f, ResultLayout.fit(158f, 240f, 960f), .001f);
        for (int measured = 961; measured <= 2500; measured++) {
            float size = ResultLayout.fit(158f, measured, 960f);
            assertEquals(960f, measured * size / 158f, .001f);
        }
    }
}
