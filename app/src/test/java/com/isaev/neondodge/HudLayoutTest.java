package com.isaev.neondodge;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class HudLayoutTest {
    private static HudLayout viewport(float width, float height, float top, float bottom) {
        float scale = Math.min(width / GameCore.W, height / 1920f);
        return HudLayout.forHeight((height - top - bottom) / scale);
    }

    @Test
    public void safeHeightSelectsCompactStripIncludingLetterboxedAndBannerCases() {
        assertEquals(HudLayout.COMPACT, viewport(320, 568, 24, 24));
        assertEquals(HudLayout.REGULAR, viewport(360, 800, 30, 24));
        assertEquals(HudLayout.COMPACT, viewport(360, 740, 52, 96));
        assertEquals(HudLayout.COMPACT, viewport(800, 360, 24, 24));
    }

    @Test
    public void fiveEffectsBossAndComboStayAboveShipAndOutsidePauseTarget() {
        float shipTop = 210f - GameCore.PLAYER_R;
        float pauseLeft = GameCore.W - GameCore.UI_PAD - 42f - 70f - 6f;
        for (HudLayout layout : HudLayout.values()) {
            float radius = layout.ringRadius + 2.5f;
            assertTrue(layout.stripY + radius < shipTop);
            assertTrue(layout.stripY + 14f + 10f + 3f < shipTop);
            assertTrue(layout.stripY - radius > 53f + layout.scoreSize * 0.55f);
            float shieldRight = HudLayout.effectX(0) + 46f + 16f;
            assertTrue(shieldRight < HudLayout.effectX(1) - radius);
            for (int slot = 1; slot < 4; slot++) {
                assertTrue(HudLayout.effectX(slot) + 2f * radius < HudLayout.effectX(slot + 1));
            }
            assertTrue(HudLayout.effectX(4) + radius < HudLayout.NOTICE_X - HudLayout.NOTICE_W / 2f - 5f);
        }
        assertTrue(HudLayout.NOTICE_X + HudLayout.NOTICE_W / 2f + 5f
                < HudLayout.COMBO_X - HudLayout.COMBO_W / 2f);
        assertTrue(HudLayout.COMBO_X + HudLayout.COMBO_W / 2f < pauseLeft);
        assertTrue(HudLayout.TOTAL_X + HudLayout.TOTAL_W / 2f < pauseLeft);
    }

    @Test
    public void scoreAndMultiplierFitTheirOwnColumnsEvenAtMaximumScore() {
        float heartsRight = GameCore.UI_PAD + 28f + (GameCore.MAX_LIVES - 1) * 69f + 27f;
        assertTrue(heartsRight < HudLayout.SCORE_X - HudLayout.SCORE_W / 2f);
        assertTrue(HudLayout.SCORE_X + HudLayout.SCORE_W / 2f
                < HudLayout.TOTAL_X - HudLayout.TOTAL_W / 2f);
        for (float width : new float[] {HudLayout.SCORE_W, HudLayout.TOTAL_W}) {
            for (float measured : new float[] {0f, 80f, width, 580f, 990f}) {
                float size = HudLayout.fit(82f, measured, width);
                assertTrue(size > 0 && size <= 82f);
                assertTrue(measured * size / 82f <= width + 0.001f);
            }
        }
    }
}
