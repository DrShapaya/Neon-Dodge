package com.isaev.neondodge;

/** Safe-area coordinates in the game's 1080-wide Canvas. Reused across frames. */
final class MenuLayout {
    static final float NAV_GAP = 16f;
    static final float MODE_GAP = 22f;
    boolean compact;
    float topBarY, logoY, logoSize, heroY, orbitRx, orbitRy, planetTop;
    float modeTop, modeHeight, playCy, playHeight, navTop, navHeight, footY;

    void update(float top, float bottom) {
        float height = bottom - top;
        compact = height < 1650f;
        topBarY = top + 86f;
        logoSize = height < 1250f ? 76f : compact ? 102f : height < 1900f ? 120f : 138f;
        logoY = topBarY + 96f + logoSize * 0.80f;
        float logoBottom = logoY + logoSize * 0.98f + (compact ? 14f : 64f);

        // Reserve the controls first. The orbit, never the hit targets, takes spare room.
        footY = bottom - 30f;
        navHeight = compact ? 166f : 188f;
        navTop = footY - 52f - navHeight;
        modeHeight = compact ? 182f : 230f;
        playHeight = compact ? 174f : 200f;
        float gap = compact ? 24f : 32f;
        float first = navTop - 2f * gap - modeHeight - playHeight;
        modeTop = compact ? first + playHeight + gap : first;
        playCy = (compact ? first : first + modeHeight + gap) + playHeight / 2f;

        float room = Math.max(0f, first - logoBottom);
        heroY = logoBottom + room * 0.5f;
        orbitRy = room < 180f ? 0f : Math.min(165f, room * 0.27f);
        orbitRx = Math.min(400f, room * 1.15f);
        planetTop = Math.min(first - 32f, heroY + orbitRy * 1.45f);
    }
}
