package com.isaev.neondodge;

/** Shared scheduling and phase precedence, with attack-specific timing left to each Titan. */
final class TitanEncounter {
    enum Phase { INCOMING, TELEGRAPH, ATTACK, RECOVERY, WEAKNESS, REWARD }
    private static final float BREATH_SECONDS = 1.2f;
    private float rest;

    void reset() { rest = 0f; }
    void finished() { rest = BREATH_SECONDS; }

    int dueMinute(float elapsed, float activeDt, int previousMinute, boolean busy) {
        if (busy) return 0;
        rest = Math.max(0f, rest - activeDt);
        int next = previousMinute + 2;
        return rest <= 0f && elapsed >= next * 60f ? next : 0;
    }

    static Phase phase(boolean incoming, boolean reward, boolean weakened, boolean warning,
                       boolean damaging, float shotCooldown) {
        if (reward) return Phase.REWARD;
        if (incoming) return Phase.INCOMING;
        if (weakened) return Phase.WEAKNESS;
        if (damaging) return Phase.ATTACK;
        if (warning) return Phase.TELEGRAPH;
        return shotCooldown > 0f ? Phase.RECOVERY : Phase.ATTACK;
    }
}
