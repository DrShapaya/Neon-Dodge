package com.isaev.neondodge;

/**
 * Единственный источник истины о фазе боя с титаном.
 * IDLE → ENTER → FIGHT ⇄ BREAK → DEATH → REWARD → IDLE
 */
final class BossSystem {
    static final int IDLE = 0;
    static final int ENTER = 1;
    static final int FIGHT = 2;
    static final int BREAK = 3;
    static final int DEATH = 4;
    static final int REWARD = 5;

    int state = IDLE;
    int kind;
    int stage;
    int hp = 3;
    int maxHp = 3;
    int phase = 1;
    int eliteTier;

    float overload;
    float carryOverload;
    float overloadIdle;
    float stun;
    float recoil;
    float stateTimer;
    int deathSubPhase;

    boolean active() {
        return state != IDLE;
    }

    // Compatibility getters for UI/debug code during the migration.
    int getState() { return state; }
    int getKind() { return kind; }
    int getStage() { return stage; }
    int getHp() { return hp; }
    int getMaxHp() { return maxHp; }
    int getPhase() { return phase; }
    float getStun() { return stun; }
    int getDeathPhase() { return deathSubPhase; }

    boolean fighting() {
        return state == FIGHT;
    }

    /** HP-бар рисуется только в этих состояниях; в DEATH/REWARD его уже нет. */
    boolean hudBarVisible() {
        return state == ENTER || state == FIGHT || state == BREAK;
    }

    boolean isOverloaded() {
        return overload >= BossRules.OVERLOAD_MAX;
    }

    float overloadRatio() {
        return Math.min(1f, Math.max(0f, overload / BossRules.OVERLOAD_MAX));
    }

    void reset() {
        state = IDLE;
        kind = 0;
        stage = 0;
        hp = 3;
        maxHp = 3;
        phase = 1;
        eliteTier = 0;
        overload = 0f;
        carryOverload = 0f;
        overloadIdle = 0f;
        stun = 0f;
        recoil = 0f;
        stateTimer = 0f;
        deathSubPhase = 0;
    }

    void start(int stage, int kind) {
        this.stage = Math.max(1, stage);
        this.kind = kind;
        this.maxHp = BossRules.maxHpForStage(this.stage);
        this.hp = this.maxHp;
        this.phase = BossRules.phaseForHp(this.hp, this.maxHp);
        this.eliteTier = BossRules.eliteTierForStage(this.stage);
        overload = 0f;
        carryOverload = 0f;
        overloadIdle = 0f;
        stun = 0f;
        recoil = 0f;
        stateTimer = BossRules.ENTER_SECONDS;
        deathSubPhase = 0;
        state = ENTER;
    }

    void enterFight() {
        state = FIGHT;
        stateTimer = 0f;
        if (carryOverload > 0f) {
            overload = Math.min(BossRules.OVERLOAD_MAX - 1f, carryOverload);
            carryOverload = 0f;
            overloadIdle = 0f;
        }
    }

    /** @return true, если шкала заполнилась и нужен BREAK. */
    boolean addOverload(float amount) {
        if (state != FIGHT || amount <= 0f) {
            return false;
        }
        float raw = overload + amount;
        if (raw > BossRules.OVERLOAD_MAX) {
            carryOverload = Math.min(35f, carryOverload + (raw - BossRules.OVERLOAD_MAX));
        }
        overload = Math.min(BossRules.OVERLOAD_MAX, raw);
        overloadIdle = 0f;
        return overload >= BossRules.OVERLOAD_MAX;
    }

    void decayOverload(float dt) {
        if (state != FIGHT) {
            return;
        }
        overloadIdle += dt;
        overload = BossRules.decayOverload(overload, overloadIdle, dt);
    }

    void beginBreak(float stunSeconds) {
        state = BREAK;
        stateTimer = Math.max(0.4f, stunSeconds);
        stun = stateTimer;
        overload = 0f;
        overloadIdle = 0f;
        recoil = 0f;
    }

    void beginDeath() {
        state = DEATH;
        stateTimer = 0f;
        deathSubPhase = 1;
        stun = 0f;
        recoil = 0f;
        overload = 0f;
        carryOverload = 0f;
        overloadIdle = 0f;
    }

    void beginReward(float seconds) {
        state = REWARD;
        stateTimer = Math.max(0.1f, seconds);
        stun = 0f;
        recoil = 0f;
        overload = 0f;
        carryOverload = 0f;
        overloadIdle = 0f;
        deathSubPhase = 0;
    }
}
