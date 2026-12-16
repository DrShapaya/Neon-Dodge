package com.isaev.neondodge;

import org.junit.Test;

import static org.junit.Assert.*;

public class ContactRulesTest {
    @Test public void protectionPriorityDoesNotConsumeShieldThroughPhaseOrGrace() {
        assertEquals(ContactRules.Outcome.PHASE, ContactRules.resolve(true, true, true, true, false));
        assertEquals(ContactRules.Outcome.INVULNERABLE, ContactRules.resolve(true, false, true, true, false));
        assertEquals(ContactRules.Outcome.NO_EFFECT, ContactRules.resolve(false, false, false, true, false));
    }

    @Test public void contactsNeverBecomeCleanDodgesAndPhaseStillScoresNearPasses() {
        for (boolean near : new boolean[]{false, true}) {
            assertEquals(ContactRules.Pass.NO_EFFECT, ContactRules.pass(false, true, false, near));
            assertEquals(ContactRules.Pass.NO_EFFECT, ContactRules.pass(true, true, false, near));
            assertEquals(ContactRules.Pass.NO_EFFECT, ContactRules.pass(false, false, true, near));
            assertEquals(near ? ContactRules.Pass.PHASE_NEAR : ContactRules.Pass.NO_EFFECT,
                    ContactRules.pass(true, false, false, near));
            assertEquals(near ? ContactRules.Pass.NEAR : ContactRules.Pass.CLEAN,
                    ContactRules.pass(false, false, false, near));
        }
    }

    @Test public void zenStillUsesShieldAndReportsTrainingContactInsteadOfDamage() {
        assertEquals(ContactRules.Outcome.SHIELD, ContactRules.resolve(true, false, false, true, true));
        assertEquals(ContactRules.Outcome.ZEN_CONTACT, ContactRules.resolve(true, false, false, false, true));
        assertTrue(ContactRules.impact(ContactRules.Outcome.ZEN_CONTACT));
    }
}
