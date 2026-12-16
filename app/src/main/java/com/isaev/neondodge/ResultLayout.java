package com.isaev.neondodge;

/** Screen-space geometry shared by drawing and touch targets (1080-unit world). */
final class ResultLayout {
    enum Ad { LOADING, READY, UNAVAILABLE, SHOWING }

    final float headerHeight, detailsTop, detailsBottom;
    final float actionHeight, reviveY, againY, menuY;

    ResultLayout(float top, float bottom, boolean pending) {
        float safe = Math.max(0f, bottom - top);
        float gap = Math.min(20f, safe * .02f);
        int rows = pending ? 3 : 2;
        // Preserve at least 62% of the safe area for score and scrollable details.
        actionHeight = Math.min(184f, (safe * .38f - (rows + 1) * gap) / rows);
        menuY = bottom - gap - actionHeight / 2f;
        againY = menuY - actionHeight - gap;
        reviveY = againY - actionHeight - gap;
        detailsBottom = (pending ? reviveY : againY) - actionHeight / 2f - gap;
        headerHeight = Math.min(460f, safe * .27f);
        detailsTop = top + headerHeight;
    }

    static float fit(float size, float measured, float width) {
        return measured > width ? size * width / measured : size;
    }
}
