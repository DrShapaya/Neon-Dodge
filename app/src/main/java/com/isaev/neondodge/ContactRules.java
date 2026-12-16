package com.isaev.neondodge;

/** Protection precedence and contact bookkeeping shared by all hazards. */
final class ContactRules {
    enum Source { BODY, MINE, DASH, LASER, PROJECTILE }
    enum Outcome { NO_EFFECT, PHASE, INVULNERABLE, SHIELD, ZEN_CONTACT, DAMAGE }
    enum Pass { NO_EFFECT, CLEAN, NEAR, PHASE_NEAR }

    static Outcome resolve(boolean eligible, boolean phase, boolean invulnerable,
                           boolean shield, boolean zen) {
        if (!eligible) return Outcome.NO_EFFECT;
        if (phase) return Outcome.PHASE;
        if (invulnerable) return Outcome.INVULNERABLE;
        if (shield) return Outcome.SHIELD;
        return zen ? Outcome.ZEN_CONTACT : Outcome.DAMAGE;
    }

    static boolean impact(Outcome outcome) {
        return outcome == Outcome.SHIELD || outcome == Outcome.ZEN_CONTACT || outcome == Outcome.DAMAGE;
    }

    static Pass pass(boolean hadPhase, boolean hadOtherContact, boolean blockedAtExit,
                     boolean near) {
        if (hadOtherContact || blockedAtExit) return Pass.NO_EFFECT;
        if (hadPhase) return near ? Pass.PHASE_NEAR : Pass.NO_EFFECT;
        return near ? Pass.NEAR : Pass.CLEAN;
    }
}
