package com.isaev.neondodge;

/** Fixed, visible pull field and the Vortex-only burst/recovery rhythm. */
final class VortexPattern {
    static final float RADIUS = 300f;
    private static final float RECOVERY = 1.15f;
    private static final int PAIRS = 7;
    private int pairs;
    private float next;
    private boolean recovery;

    void reset() {
        pairs = 0;
        next = 0f;
        recovery = false;
    }

    void interrupt() {
        pairs = 0;
        next = RECOVERY;
        recovery = true;
    }

    boolean recovering() { return recovery; }

    boolean advance(float dt, boolean finalPhase) {
        next -= dt;
        if (next > 0f) return false;
        if (recovery) {
            recovery = false;
            next = finalPhase ? 0.16f : 0.22f;
            return false;
        }
        if (++pairs == PAIRS) {
            interrupt();
        } else {
            next = finalPhase ? 0.16f : 0.22f;
        }
        return true;
    }

    static float pullScale(float distance) {
        if (distance < 1f || distance >= RADIUS) return 0f;
        return 75f * (1f - distance / RADIUS) / distance;
    }

    static float conduitX(int i, int hp, float width, float placementRoll) {
        float edge = 124f + 32f * placementRoll;
        return ((i + hp) & 1) == 0 ? edge : width - edge;
    }
}
