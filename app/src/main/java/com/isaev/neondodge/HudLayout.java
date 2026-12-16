package com.isaev.neondodge;

/**
 * Two fixed rows in the 1080-unit world. The first reachable ship centre
 * is at 210; keep the bottom edge above 210 - PLAYER_R, even under load.
 * Coordinates are relative to insetTop. No effect count affects layout.
 */
enum HudLayout {
    COMPACT(72f, 132f, 27f),
    REGULAR(82f, 138f, 30f);

    static final float SCORE_X = 468f, SCORE_W = 416f;
    static final float TOTAL_X = 801f, TOTAL_W = 198f;
    static final float NOTICE_X = 587f, NOTICE_W = 236f;
    static final float COMBO_X = 815f, COMBO_W = 166f;

    final float scoreSize, stripY, ringRadius;

    HudLayout(float scoreSize, float stripY, float ringRadius) {
        this.scoreSize = scoreSize;
        this.stripY = stripY;
        this.ringRadius = ringRadius;
    }

    static HudLayout forHeight(float safeHeight) {
        return safeHeight < 2000f ? COMPACT : REGULAR;
    }

    // Slot 0 also reserves room for the shield charge count.
    static float effectX(int slot) {
        return slot == 0 ? 75f : 179f + (slot - 1) * 82f;
    }

    static float fit(float size, float measuredWidth, float availableWidth) {
        return measuredWidth > availableWidth ? size * availableWidth / measuredWidth : size;
    }
}
