package com.isaev.neondodge;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class TitanRewardTest {
    @Test public void neonCapsTheFactorNotTheAlreadyMultipliedScore() {
        assertEquals(2000f, GameRules.titanNeonBase(2000f, 1f, 1f), 0f);
        assertEquals(4000f, GameRules.titanNeonBase(2000f, 2f, 1f), 0f);
        assertEquals(6000f, GameRules.titanNeonBase(2000f, 10f, 1f), 0f);
    }

    @Test public void essenceBonusIsAppliedOnceAfterTheCap() {
        assertEquals(7200f, GameRules.titanNeonBase(2000f, 10f, 1.2f), 0.001f);
    }
}
