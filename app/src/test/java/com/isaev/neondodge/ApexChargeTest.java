package com.isaev.neondodge;

import org.junit.Test;
import static org.junit.Assert.*;

public class ApexChargeTest {
    @Test public void chargeReturnsExactlyToTheLockedOriginWithFrameOvershoot() {
        assertEquals(460f, ApexCharge.centerY(460, 1480, ApexCharge.fraction(ApexCharge.DASH)), 0);
        assertEquals(1480f, ApexCharge.centerY(460, 1480, .5f), 0);
        assertEquals(460f, ApexCharge.centerY(460, 1480, ApexCharge.fraction(-.03f)), 0);
        assertEquals(460f, ApexCharge.target(460, 430), 0);
    }

    @Test public void warningCapsuleAndSweptHitShareRadiusAndLane() {
        float r = ApexCharge.radius(68, 36);
        assertTrue(ApexCharge.sweptHit(603, 1000, 500, 460, 1480, r, 0, 1));
        assertFalse(ApexCharge.sweptHit(604, 1000, 500, 460, 1480, r, 0, 1));
        assertTrue(ApexCharge.sweptHit(500, 1583, 500, 460, 1480, r, .4f, .6f));
        assertFalse(ApexCharge.sweptHit(500, 1584, 500, 460, 1480, r, .4f, .6f));
        assertTrue(ApexCharge.sweptHit(500, 357, 500, 460, 1480, r, .9f, 1));
        assertFalse(ApexCharge.sweptHit(500, 356, 500, 460, 1480, r, .9f, 1));
    }

    @Test public void oldIdleBudgetCanContainRecoveryWindow() {
        assertTrue(ApexCharge.RECOVERY > 0 && ApexCharge.RECOVERY < ApexCharge.IDLE);
    }
}
