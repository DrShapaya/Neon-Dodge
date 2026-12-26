package com.isaev.neondodge;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class BossRulesTest {
    @Test
    public void pairedLensesKeepTheirSpacingAtBothWalls() {
        assertEquals(261f, BossRules.lensCenter(0f, 156f, 1080f), 0.001f);
        assertEquals(540f, BossRules.lensCenter(540f, 156f, 1080f), 0.001f);
        assertEquals(819f, BossRules.lensCenter(1080f, 156f, 1080f), 0.001f);
    }

    @Test
    public void vortexLeavesTwoOppositeGapsOnEveryVolley() {
        for (boolean alternate : new boolean[]{true, false}) {
            float axis = BossRules.ringAxis(540f, 1080f, alternate);
            assertEquals(alternate ? 100f : 80f, axis, 0.001f);
            int skipped = 0;
            for (int i = 0; i < 32; i++) {
                float angle = axis + i * 360f / 32;
                if (BossRules.inRingGap(angle, axis)) skipped++;
            }
            assertEquals(6, skipped);
            assertTrue(BossRules.inRingGap(axis - 180f, axis));
            assertTrue(BossRules.inRingGap(axis + 360f, axis));
            assertFalse(BossRules.inRingGap(axis + 90f, axis));
        }
    }

    @Test
    public void hpGrowsEveryFourthStage() {
        assertEquals(3, BossRules.maxHpForStage(1));
        assertEquals(3, BossRules.maxHpForStage(4));
        assertEquals(4, BossRules.maxHpForStage(5));
        assertEquals(4, BossRules.maxHpForStage(8));
        assertEquals(5, BossRules.maxHpForStage(9));
        assertEquals(5, BossRules.maxHpForStage(30));
    }

    @Test
    public void bulletSpeedIsCapped() {
        assertEquals(300f, BossRules.bulletSpeedForStage(1), 1e-4f);
        assertTrue(BossRules.bulletSpeedForStage(11) < 520f);
        assertEquals(520f, BossRules.bulletSpeedForStage(50), 1e-4f);
    }

    @Test
    public void telegraphNeverShorterThanFloor() {
        assertEquals(1.05f, BossRules.telegraphForStage(1), 1e-4f);
        assertEquals(0.40f, BossRules.telegraphForStage(30), 1e-4f);
        for (int stage = 1; stage <= 60; stage++) {
            assertTrue(BossRules.telegraphForStage(stage) >= 0.40f);
        }
    }

    @Test
    public void overloadSourcesMatchDesign() {
        assertEquals(34f, BossRules.conduitOverload(1f), 1e-4f);
        assertEquals(40.8f, BossRules.conduitOverload(1.2f), 1e-4f);
        assertEquals(25f, BossRules.reflectOverload(), 1e-4f);
        assertEquals(20f, BossRules.bombOverload(), 1e-4f);
        assertEquals(1.6f, BossRules.breakStun(0.4f), 1e-4f);
        assertEquals(0f, BossRules.conduitChainBonus(0), 1e-4f);
        assertEquals(6f, BossRules.conduitChainBonus(1), 1e-4f);
        assertEquals(12f, BossRules.conduitChainBonus(2), 1e-4f);
        assertTrue(BossRules.conduitOverload(Progress.conduitDamageScale(2)) * 2f >= BossRules.OVERLOAD_MAX);
    }

    @Test
    public void overloadDecaysOnlyAfterIdleWindow() {
        assertEquals(50f, BossRules.decayOverload(50f, 5.9f, 0.016f), 1e-4f);
        assertEquals(44f, BossRules.decayOverload(50f, 6.0f, 1f), 1e-4f);
        assertEquals(0f, BossRules.decayOverload(3f, 9f, 1f), 1e-4f);
    }

    @Test
    public void rewardScalesWithEssenceRatio() {
        assertEquals(1200f * 0.6f, BossRules.reward(1, 0, 12), 1e-3f);
        assertEquals(1200f, BossRules.reward(1, 12, 12), 1e-3f);
        assertEquals(2100f, BossRules.reward(4, 12, 12), 1e-3f);
        assertEquals(0.5f, BossRules.essenceRatio(6, 12), 1e-4f);
        assertEquals(0f, BossRules.essenceRatio(0, 0), 1e-4f);
    }

    @Test
    public void stateMachineGoesThroughEnterFightBreak() {
        BossSystem boss = new BossSystem();
        assertEquals(BossSystem.IDLE, boss.state);
        assertFalse(boss.active());

        boss.start(5, 0);
        assertEquals(BossSystem.ENTER, boss.state);
        assertEquals(4, boss.maxHp);
        assertEquals(4, boss.hp);

        boss.enterFight();
        assertEquals(BossSystem.FIGHT, boss.state);
        assertTrue(boss.fighting());

        assertFalse(boss.addOverload(34f));
        assertFalse(boss.addOverload(34f));
        assertTrue(boss.addOverload(34f));
        assertTrue(boss.isOverloaded());

        boss.hp--;
        boss.beginBreak(BossRules.breakStun(0.4f));
        assertEquals(BossSystem.BREAK, boss.state);
        assertEquals(0f, boss.overload, 1e-4f);
        assertEquals(1.6f, boss.stun, 1e-4f);
        assertEquals(1.6f, boss.stateTimer, 1e-4f);
    }

    @Test
    public void overloadOnlyChargesDuringFight() {
        BossSystem boss = new BossSystem();
        boss.start(1, 0);
        assertFalse(boss.addOverload(50f));
        assertEquals(0f, boss.overload, 1e-4f);
    }

    @Test
    public void deathAndRewardFinishInIdle() {
        BossSystem boss = new BossSystem();
        boss.start(1, 0);
        boss.enterFight();
        boss.beginDeath();
        assertEquals(BossSystem.DEATH, boss.state);
        assertEquals(1, boss.deathSubPhase);

        boss.beginReward(1.1f);
        assertEquals(BossSystem.REWARD, boss.state);
        assertEquals(1.1f, boss.stateTimer, 1e-4f);

        boss.reset();
        assertEquals(BossSystem.IDLE, boss.state);
        assertEquals(0, boss.stage);
        assertEquals(0f, boss.overload, 1e-4f);
    }

    @Test
    public void phaseAndPatternScaleWithHp() {
        assertEquals(BossSpec.PHASE_ONE, BossRules.phaseForHp(5, 5));
        assertEquals(BossSpec.PHASE_TWO, BossRules.phaseForHp(3, 5));
        assertEquals(BossSpec.PHASE_THREE, BossRules.phaseForHp(1, 5));
        assertEquals(5, BossSpec.shardCount(BossSpec.PHASE_ONE));
        assertEquals(7, BossSpec.shardCount(BossSpec.PHASE_THREE));
    }

    @Test
    public void bossMultiplierGrowsAndCaps() {
        assertEquals(2f, BossRules.nextBossMultiplier(1f, 2f), 1e-4f);
        assertEquals(2.5f, BossRules.nextBossMultiplier(2f, 2f), 1e-4f);
        assertEquals(6f, BossRules.nextBossMultiplier(5.9f, 2f), 1e-4f);
    }

    @Test
    public void modeBulletScaleHasClearMatrix() {
        assertEquals(1f, BossRules.modeBulletScale(Progress.MODE_CLASSIC), 1e-4f);
        assertTrue(BossRules.modeBulletScale(Progress.MODE_HARDCORE) > 1f);
        assertTrue(BossRules.modeBulletScale(Progress.MODE_ZEN) < 1f);
    }

    @Test
    public void eliteModifiersWakeAtStagesFourAndEight() {
        assertEquals(0, BossRules.eliteTierForStage(3));
        assertEquals(1, BossRules.eliteTierForStage(4));
        assertEquals(2, BossRules.eliteTierForStage(8));
        assertTrue(BossRules.eliteBulletScale(8) > BossRules.eliteBulletScale(4));
    }

    @Test
    public void finalBulletSpeedKeepsHardCapAfterModifiers() {
        assertEquals(520f, BossRules.effectiveBulletSpeedForStage(
                50, Progress.MODE_HARDCORE, 2), 1e-4f);
        assertTrue(BossRules.effectiveBulletSpeedForStage(
                1, Progress.MODE_HARDCORE, 0) > BossRules.bulletSpeedForStage(1));
    }

    @Test
    public void overloadCarryCarriesIntoNextPhaseUpToCap() {
        BossSystem boss = new BossSystem();
        boss.start(1, 0);
        boss.enterFight();
        assertTrue(boss.addOverload(125f));
        assertEquals(25f, boss.carryOverload, 1e-4f);
        boss.beginBreak(1.4f);
        boss.enterFight();
        assertEquals(25f, boss.overload, 1e-4f);
        assertEquals(0f, boss.carryOverload, 1e-4f);

        assertTrue(boss.addOverload(200f));
        assertEquals(35f, boss.carryOverload, 1e-4f);
    }

    @Test
    public void deathAndRewardDurationStaysBrisk() {
        float total = BossRules.DEATH_FREEZE_SECONDS
                + BossRules.DEATH_SCATTER_SECONDS
                + BossRules.REWARD_ROLLUP_SECONDS;
        assertTrue(total <= 3.5f);
    }

    @Test
    public void modeHitIdsDoNotCollideWithRevive() {
        assertTrue(GameCore.B_REVIVE != GameCore.B_MODE + 1);
        assertTrue(GameCore.B_REVIVE >= GameCore.B_MODE + Progress.MODE_COUNT);
    }
}
