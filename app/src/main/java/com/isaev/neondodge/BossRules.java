package com.isaev.neondodge;

/** Чистые формулы боя с титанами: HP, скорость, телеграфы, перегрузка и награда. */
final class BossRules {
    static final float OVERLOAD_MAX = 100f;
    static final float OVERLOAD_IDLE_BEFORE_DECAY = 6f;
    static final float OVERLOAD_DECAY_PER_SECOND = 6f;
    static final float ENTER_SECONDS = 1.45f;
    static final float DEATH_FREEZE_SECONDS = 0.30f;
    static final float DEATH_SCATTER_SECONDS = 2.0f;
    static final float REWARD_ROLLUP_SECONDS = 1.1f;
    static final int ESSENCE_COUNT = 12;
    static final int CONDUIT_COUNT = 3;
    static final int BOSS_BULLET_CAP = 64;
    static final int BOSS_CONDUIT_CAP = 4;
    static final float CONDUIT_LIFETIME_MIN = 12f;
    static final float CONDUIT_LIFETIME_MAX = 14f;
    static final float BOSS_MULTIPLIER_CAP = 6f;

    static final float REFLECT_MARGIN = 82f;
    static final float LENS_OFFSET = 105f;
    static final float PRISM_LOCK = 0.34f;
    static final float TURRET_LOCK = 0.36f;
    static final float RING_GAP_DEG = 18f;

    // Keep the passage aimed into the arena as the titan changes sides.
    static float ringAxis(float x, float width, boolean alternate) {
        float inward = (x / width - 0.5f) * 55f;
        return 90f + inward + (alternate ? 10f : -10f);
    }

    static boolean inRingGap(float angle, float axis) {
        float delta = Math.abs(angle - axis) % 180f;
        return Math.min(delta, 180f - delta) < RING_GAP_DEG;
    }

    static float lensCenter(float target, float margin, float width) {
        return Math.max(margin + LENS_OFFSET, Math.min(width - margin - LENS_OFFSET, target));
    }

    private BossRules() {
    }

    /** 3 сегмента на первых стадиях, 4 с пятой, 5 с девятой. */
    static int maxHpForStage(int stage) {
        return 3 + Math.min(2, Math.max(0, (Math.max(1, stage) - 1) / 4));
    }

    static float bulletSpeedForStage(int stage) {
        return Math.min(520f, 280f + 20f * Math.max(1, stage));
    }

    static float telegraphForStage(int stage) {
        return Math.max(0.40f, 1.10f - 0.05f * Math.max(1, stage));
    }

    static float conduitOverload(float damageScale) {
        return 34f * Math.max(0.1f, damageScale);
    }

    /** Бонус перегрузки за сбор кондуитов строго по порядку (1 → 2 → 3). */
    static float conduitChainBonus(int chainStep) {
        return chainStep >= 2 ? 12f : (chainStep == 1 ? 6f : 0f);
    }

    static float reflectOverload() {
        return 25f;
    }

    static float bombOverload() {
        return 20f;
    }

    static float breakStun(float workshopBonus) {
        return 1.2f + Math.max(0f, workshopBonus);
    }

    /** 0…1: сколько эссенции поглощено. */
    static float essenceRatio(int absorbed, int total) {
        if (total <= 0) {
            return 0f;
        }
        return Math.max(0f, Math.min(1f, absorbed / (float) total));
    }

    static float rewardBase(int stage) {
        return 900f + 300f * Math.max(1, stage);
    }

    static float reward(int stage, int absorbed, int total) {
        return rewardBase(stage) * (0.6f + 0.4f * essenceRatio(absorbed, total));
    }

    static float decayOverload(float overload, float idleSeconds, float dt) {
        if (idleSeconds < OVERLOAD_IDLE_BEFORE_DECAY) {
            return Math.max(0f, overload);
        }
        return Math.max(0f, overload - OVERLOAD_DECAY_PER_SECOND * dt);
    }

    static int phaseForHp(int hp, int maxHp) {
        return BossSpec.phaseForHp(hp, maxHp);
    }

    static float nextBossMultiplier(float current, float workshopMultiplier) {
        float base = Math.max(1f, workshopMultiplier);
        float next = current <= 1.01f ? base : current + 0.5f;
        return Math.min(BOSS_MULTIPLIER_CAP, Math.max(1f, next));
    }

    static float modeBulletScale(int mode) {
        if (mode == Progress.MODE_HARDCORE) return 1.10f;
        if (mode == Progress.MODE_ZEN) return 0.78f;
        return 1f;
    }

    /** Final projectile speed after mode and elite modifiers, with the hard cap applied last. */
    static float effectiveBulletSpeedForStage(int stage, int mode, int eliteTier) {
        float eliteScale = 1f + Math.max(0, eliteTier) * 0.12f;
        return Math.min(520f, bulletSpeedForStage(stage)
                * modeBulletScale(mode) * eliteScale);
    }

    static int eliteTierForStage(int stage) {
        int safeStage = Math.max(1, stage);
        return safeStage >= 8 ? 2 : (safeStage >= 4 ? 1 : 0);
    }

    static float eliteBulletScale(int stage) {
        return 1f + eliteTierForStage(stage) * 0.12f;
    }
}
