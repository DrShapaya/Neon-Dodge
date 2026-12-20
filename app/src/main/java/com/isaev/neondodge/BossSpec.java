package com.isaev.neondodge;

/** Static identity table for the four titans and their phase tempo. */
final class BossSpec {
    static final int PHASE_ONE = 1;
    static final int PHASE_TWO = 2;
    static final int PHASE_THREE = 3;

    final int kind;
    final int color;
    final float moveAmplitude;
    final float moveSpeed;
    final float attackInterval;
    final String pattern;
    final String counterplay;

    private BossSpec(int kind, int color, float moveAmplitude, float moveSpeed,
                     float attackInterval, String pattern, String counterplay) {
        this.kind = kind;
        this.color = color;
        this.moveAmplitude = moveAmplitude;
        this.moveSpeed = moveSpeed;
        this.attackInterval = attackInterval;
        this.pattern = pattern;
        this.counterplay = counterplay;
    }

    static final BossSpec[] ALL = {
            new BossSpec(GameCore.BOSS_KIND_PRISM, GameCore.C_MAGENTA, 150f, 0.82f, 2.3f,
                    "Aimed beam · dual lenses · sweeping beam", "Leave the beam line, reflect gold shard"),
            new BossSpec(GameCore.BOSS_KIND_VORTEX, GameCore.C_ORANGE, 110f, 0.64f, 0.22f,
                    "Spirals · gravity pulse · ring with gaps", "Steer against pull, parry gold core"),
            new BossSpec(GameCore.BOSS_KIND_STRIKER, GameCore.C_GOLD, 210f, 1.05f, 3.0f,
                    "Double dash · shifting barriers · shockwave", "Bait dashes aside, switch lanes"),
            new BossSpec(GameCore.BOSS_KIND_NEXUS, GameCore.C_VIOLET, 135f, 0.52f, 1.8f,
                    "Dual turrets · shifting grid · mines", "Weave between grid gaps, reflect core")
    };

    static BossSpec forKind(int kind) {
        return ALL[(kind < 0 ? 0 : kind) % ALL.length];
    }

    static int phaseForHp(int hp, int maxHp) {
        if (maxHp <= 1 || hp <= 1) return PHASE_THREE;
        if (hp * 3 <= maxHp * 2) return PHASE_TWO;
        return PHASE_ONE;
    }

    static int shardCount(int phase) {
        return phase == PHASE_ONE ? 5 : 7;
    }

    static int spiralArms(int phase) {
        return phase == PHASE_ONE ? 2 : 3;
    }

    static float movement(float amplitude, float speed, int phase) {
        return amplitude * (1f + 0.14f * Math.max(0, phase - 1));
    }

    static float attackInterval(float base, int phase) {
        float factor = phase == PHASE_THREE ? 0.68f : (phase == PHASE_TWO ? 0.82f : 1f);
        return Math.max(0.12f, base * factor);
    }
}
