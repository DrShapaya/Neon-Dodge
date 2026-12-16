package com.isaev.neondodge;

/** Active-time schedule; the intro spends regular spawn slots, never an extra slot. */
final class LateWave {
    static final int NONE = 0, MINES = 1, SPLIT = 2;
    private static final float WAVE_SECONDS = 15f, REST_SECONDS = 45f;
    private static final float INTRO_GAP_SECONDS = 0.45f;
    private int kind, last, intro;
    private double remaining, introGap;

    void reset() {
        kind = last = NONE;
        intro = 0;
        remaining = introGap = 0;
    }

    int kind() { return kind; }

    void advance(float dt) {
        remaining -= dt;
        introGap = Math.max(0.0, introGap - dt);
        if (remaining > 0.000001) return;
        if (kind == NONE) {
            kind = last == MINES ? SPLIT : MINES;
            last = kind;
            intro = 4;
            introGap = 0;
            remaining += WAVE_SECONDS;
        } else {
            kind = NONE;
            intro = 0;
            remaining += REST_SECONDS;
        }
    }

    /** Peek without consuming, so a rejected layout can retry its wave candidate. */
    int introCandidate() {
        return intro <= 0 || introGap > 0.0 ? NONE : kind;
    }

    void consumeIntro() {
        if (introCandidate() != NONE) {
            intro--;
            introGap = INTRO_GAP_SECONDS;
        }
    }
}
