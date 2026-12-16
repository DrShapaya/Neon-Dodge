package com.isaev.neondodge;

/** Final Nexus pattern. Renderer and contact test share the same fixed safe lane. */
final class NexusWindow {
    enum Phase { IDLE, WARN, BRACE, STRIKE, RECOVER }

    static final float WARN_SECONDS = 0.9f;
    static final float BRACE_SECONDS = 0.28f;
    static final float STRIKE_SECONDS = 0.42f;
    static final float RECOVER_SECONDS = 0.72f;
    static final float HALF_WINDOW = 130f;
    static final float MAX_TRAVEL = 340f;
    private static final float[] CENTERS = {185f, 540f, 895f};

    Phase phase = Phase.IDLE;
    float remaining;
    float center;

    void begin(float playerX, float sample) {
        // Seeded selection among reachable candidates. No random retries.
        int eligible = 0;
        for (float lane : CENTERS) {
            if (Math.abs(lane - playerX) <= MAX_TRAVEL) {
                eligible++;
            }
        }
        int pick = Math.min(eligible - 1, (int) (sample * eligible));
        for (float lane : CENTERS) {
            if (Math.abs(lane - playerX) <= MAX_TRAVEL && pick-- == 0) {
                center = lane;
                break;
            }
        }
        enter(Phase.WARN, WARN_SECONDS);
    }

    void advance(float dt) {
        if (phase == Phase.IDLE || dt <= 0f) {
            return;
        }
        remaining -= dt;
        if (remaining > 0.00001f) {
            return;
        }
        float carry = Math.min(0f, remaining);
        switch (phase) {
            case WARN: enter(Phase.BRACE, BRACE_SECONDS + carry); break;
            case BRACE: enter(Phase.STRIKE, STRIKE_SECONDS + carry); break;
            case STRIKE: enter(Phase.RECOVER, RECOVER_SECONDS + carry); break;
            case RECOVER: cancel(); break;
            default: break;
        }
    }

    void cancel() {
        enter(Phase.IDLE, 0f);
    }

    private void enter(Phase next, float duration) {
        phase = next;
        remaining = duration;
    }

    float left(float playerRadius) { return center - HALF_WINDOW + playerRadius; }
    float right(float playerRadius) { return center + HALF_WINDOW - playerRadius; }

    boolean visible() {
        return phase == Phase.WARN || phase == Phase.BRACE || phase == Phase.STRIKE;
    }

    boolean hits(float playerX, float playerRadius) {
        return phase == Phase.STRIKE && (playerX < left(playerRadius) || playerX > right(playerRadius));
    }
}
