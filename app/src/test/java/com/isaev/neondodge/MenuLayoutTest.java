package com.isaev.neondodge;

import org.junit.Test;

import static org.junit.Assert.*;

public class MenuLayoutTest {
    @Test
    public void modeCardsDoNotDispatchTheRewardedReviveAction() {
        for (int mode = 0; mode < Progress.MODE_COUNT; mode++) {
            assertNotEquals(GameCore.B_REVIVE, GameCore.B_MODE + mode);
        }
    }

    @Test
    public void controlsStayInsideSafeAreaAndHaveSeparateTouchTargets() {
        MenuLayout m = new MenuLayout();
        // hitAt expands both sides by six world units.
        assertTrue(MenuLayout.NAV_GAP > 12f);
        assertTrue(MenuLayout.MODE_GAP > 12f);
        for (int height = 1080; height <= 3000; height++) {
            float top = 87f;
            float bottom = top + height;
            m.update(top, bottom);
            float playTop = m.playCy - m.playHeight / 2f;
            float playBottom = m.playCy + m.playHeight / 2f;
            float modeBottom = m.modeTop + m.modeHeight;
            assertTrue(m.topBarY - 77f >= top);
            assertTrue(m.logoY + m.logoSize * 0.98f + 12f < Math.min(m.modeTop, playTop));
            assertTrue(m.compact ? playBottom + 12f < m.modeTop : modeBottom + 12f < playTop);
            assertTrue(Math.max(modeBottom, playBottom) + 12f < m.navTop);
            assertTrue(m.navTop + m.navHeight + 12f < m.footY);
            assertTrue(m.footY < bottom);
            assertTrue(m.playHeight >= 162f && m.modeHeight >= 162f && m.navHeight >= 162f);
        }
    }

    @Test
    public void changingInsetsReflowsContentWithoutStaleCompactPositions() {
        MenuLayout m = new MenuLayout();
        m.update(0f, 1920f);
        float normalPlay = m.playCy;
        assertFalse(m.compact);
        assertTrue(m.modeTop + m.modeHeight < m.playCy);
        m.update(160f, 1750f);
        assertTrue(m.compact);
        assertTrue(m.playCy < m.modeTop);
        m.update(0f, 1920f);
        assertEquals(normalPlay, m.playCy, 0f);
        assertFalse(m.compact);
    }

    @Test
    public void tiltedOrbitStaysBetweenTitleAndControls() {
        MenuLayout m = new MenuLayout();
        for (int height = 1200; height <= 3000; height++) {
            m.update(0f, height);
            double tilt = Math.toRadians(-8);
            double radius = Math.hypot(m.orbitRx * Math.sin(tilt), m.orbitRy * Math.cos(tilt));
            float logoEnd = m.logoY + m.logoSize * 0.98f + (m.compact ? 14f : 64f);
            assertTrue(radius > 0);
            assertTrue(m.heroY - radius - 7f > logoEnd);
            assertTrue(m.heroY + radius + 7f < Math.min(m.modeTop, m.playCy - m.playHeight / 2f));
        }
    }
}
