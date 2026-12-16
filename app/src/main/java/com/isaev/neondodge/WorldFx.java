package com.isaev.neondodge;

/**
 * Бюджет декора на один кадр. Не влияет на списки симуляции, хитбоксы,
 * цвет и прозрачность предупреждений. Сначала убираем старые хвосты.
 */
enum WorldFx {
    NORMAL(Integer.MAX_VALUE, Integer.MAX_VALUE, 255),
    BUSY(96, 4, 112),
    REDUCED(0, 1, 0);

    private final int particleLimit;
    private final int scoreLimit;
    private final int glowLimit;

    WorldFx(int particleLimit, int scoreLimit, int glowLimit) {
        this.particleLimit = particleLimit;
        this.scoreLimit = scoreLimit;
        this.glowLimit = glowLimit;
    }

    static WorldFx forFrame(boolean animationsEnabled, boolean warning,
                            int activeEffects, int particles, int scores) {
        if (!animationsEnabled) return REDUCED;
        return warning || activeEffects >= 2 || particles > BUSY.particleLimit || scores > BUSY.scoreLimit
                ? BUSY : NORMAL;
    }

    int firstParticle(int count) {
        return Math.max(0, count - particleLimit);
    }

    int firstScore(int count) {
        return Math.max(0, count - scoreLimit);
    }

    int glowAlpha(int alpha) {
        return Math.min(alpha, glowLimit);
    }
}
