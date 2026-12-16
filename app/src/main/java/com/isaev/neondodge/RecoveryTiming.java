package com.isaev.neondodge;

/** Recovery counters and the initial Classic special slot. */
final class RecoveryTiming {
    static final float FIRST_HEART = 18f;
    static final float NEXT_HEART = 24f;
    static final float HEART_FALL_SPEED = 250f;
    static final float SHIELD_FALL_SPEED = 260f;
    static final float EARLY_SHIELD_OFFSET = 260f;

    static float advanceHeart(float remaining, float dt, int lives, int capacity, float rate) {
        return capacity > 1 && lives > 0 && lives < capacity ? remaining - dt * rate : remaining;
    }

    static float initialSpecial(float roll) { return 12f + roll * 6f; }
    static float nextSpecial(float roll) { return 15f + roll * 9f; }

    static float earlyShieldX(float player, float min, float max, float original) {
        // Keep the normal placement draw; use it to select the side when both are open.
        float left = player - EARLY_SHIELD_OFFSET;
        float right = player + EARLY_SHIELD_OFFSET;
        if (left < min) return Math.min(max, right);
        if (right > max) return Math.max(min, left);
        return original < (min + max) * .5f ? left : right;
    }
}
