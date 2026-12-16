package com.isaev.neondodge;

/** The same capsule drives the warning and swept charge contact. */
final class ApexCharge {
    static final float WINDUP = .90f;
    static final float DASH = .65f;
    static final float IDLE = 3.2f;
    static final float RECOVERY = .80f;

    static float radius(float boss, float player) { return boss + player; }
    static float target(float start, float ground) { return Math.max(start, ground - 40f); }

    static float fraction(float remaining) {
        return Math.max(0f, Math.min(1f, 1f - remaining / DASH));
    }

    static float centerY(float start, float target, float progress) {
        return start + (target - start) * (1f - Math.abs(2f * progress - 1f));
    }

    static boolean sweptHit(float playerX, float playerY, float x, float start, float target,
                            float radius, float before, float after) {
        float y1 = centerY(start, target, before);
        float y2 = centerY(start, target, after);
        float high = before <= .5f && after >= .5f ? target : Math.max(y1, y2);
        float low = Math.min(y1, y2);
        float dy = playerY - Math.max(low, Math.min(high, playerY));
        float dx = playerX - x;
        return dx * dx + dy * dy < radius * radius;
    }
}
