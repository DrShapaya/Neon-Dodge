package com.isaev.neondodge;

/** Simulation-owned laser geometry. The published lock is immutable until recovery. */
final class PrismLaser {
    enum Phase { IDLE, TRACK, LOCK, FIRE, RECOVER }

    static final float TRACK_SECONDS = 0.72f;
    static final float LOCK_SECONDS = 0.55f;
    static final float FIRE_SECONDS = 0.48f;
    static final float RECOVER_SECONDS = 0.70f;
    static final float BEAM_HALF_WIDTH = 26f;
    static final float CONTACT_MARGIN_FACTOR = 0.72f;

    Phase phase = Phase.IDLE;
    float remaining;
    float x;
    float startY;

    void begin(float playerX, float emitterY) {
        x = playerX;
        startY = emitterY;
        enter(Phase.TRACK, TRACK_SECONDS);
    }

    void cancel() {
        enter(Phase.IDLE, 0f);
    }

    void advance(float dt, float playerX, float emitterY) {
        if (phase == Phase.IDLE || dt <= 0f) {
            return;
        }
        if (phase == Phase.TRACK) {
            float step = Math.min(remaining, dt);
            x += (playerX - x) * (1f - (float) Math.exp(-5.5f * step));
            startY = emitterY;
        }
        remaining -= dt;
        if (remaining > 0.00001f) {
            return;
        }
        float carry = Math.min(0f, remaining);
        // Production dt is capped at 50 ms; at most one transition may occur
        // per update. Carry the fraction so the cycle doesn't drift by frames.
        switch (phase) {
            case TRACK: enter(Phase.LOCK, LOCK_SECONDS + carry); break;
            case LOCK: enter(Phase.FIRE, FIRE_SECONDS + carry); break;
            case FIRE: enter(Phase.RECOVER, RECOVER_SECONDS + carry); break;
            case RECOVER: cancel(); break;
            default: break;
        }
    }

    private void enter(Phase next, float duration) {
        phase = next;
        remaining = duration;
    }

    float contactHalfWidth(float playerRadius) {
        return BEAM_HALF_WIDTH + playerRadius * CONTACT_MARGIN_FACTOR;
    }

    float left(float playerRadius) {
        return x - contactHalfWidth(playerRadius);
    }

    float right(float playerRadius) {
        return x + contactHalfWidth(playerRadius);
    }

    boolean contains(float px, float py, float floor, float playerRadius) {
        return phase == Phase.FIRE && py > startY && py <= floor
                && px > left(playerRadius) && px < right(playerRadius);
    }
}
