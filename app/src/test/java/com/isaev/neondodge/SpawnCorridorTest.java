package com.isaev.neondodge;

import org.junit.Test;
import java.util.List;
import java.util.Random;
import static org.junit.Assert.*;

public class SpawnCorridorTest {
    @Test public void allNineObstacleTypesAndFivePlayerLanesHaveLegalSpawns() {
        Random rnd = new Random(7271L);
        for (float px : new float[]{42, 270, 540, 810, 1038}) {
            for (int type = 0; type < 9; type++) {
                // Live roster: green, blue, violet, orange, red, split, mine, gravity, armor.
                float scale = switch (type) {
                    case 4 -> 1.55f;
                    case 5 -> 1.22f;
                    case 6 -> .86f;
                    case 8 -> 1.10f;
                    default -> 1f;
                };
                float gap = type == 6 ? 250f : 150f;
                for (int i = 0; i < 100_000; i++) {
                    float edge = 30f + (26f + 20f * rnd.nextFloat()) * scale;
                    float x = SpawnCorridor.legalX(edge, 1080f - edge, px, gap, rnd.nextFloat());
                    if (!(x >= edge && x <= 1080f - edge && Math.abs(x - px) >= gap))
                        fail("illegal placement: x=" + x + ", player=" + px + ", type=" + type);
                }
            }
        }
    }

    @Test public void distributionUsesAvailableWidthNotEquallyWeightedSides() {
        // Two legal segments [0, 200] and [600, 1000], so offset .33 is near the left edge.
        assertEquals(198f, SpawnCorridor.legalX(0, 1000, 400, 200, .33f), .001f);
        assertEquals(700f, SpawnCorridor.legalX(0, 1000, 400, 200, .50f), .001f);
        assertTrue(Float.isNaN(SpawnCorridor.legalX(420, 580, 500, 150, .5f)));
    }

    private static SpawnCorridor.Hazard obstacle(float x, float y, float speed, float r) {
        return new SpawnCorridor.Hazard(SpawnCorridor.Motion.LINEAR, x, y, 0, speed, speed, r,
                0, false, 0, Float.MAX_VALUE);
    }

    private static boolean route(List<SpawnCorridor.Hazard> live, SpawnCorridor.Hazard add) {
        return SpawnCorridor.hasRoute(live, add, 540, 1000, 1080, 36, 1, 1, 250, 220, .65f);
    }

    @Test public void twoThreatsPermitLeftExitButRejectTwoImminentOverlaps() {
        assertTrue(route(List.of(obstacle(540, 500, 630, 60)), obstacle(830, 540, 650, 65)));
        assertFalse(route(List.of(obstacle(485, 835, 500, 64)), obstacle(595, 830, 500, 64)));
    }

    @Test public void fuseAndSplitDangerAreNotJustTheirParentBody() {
        SpawnCorridor.Hazard mine = new SpawnCorridor.Hazard(SpawnCorridor.Motion.MINE,
                640f, 850f, 0, 0, 0, 25, 0, true, .64f, Float.MAX_VALUE);
        assertFalse(route(List.of(mine), obstacle(850, -70, 450, 35)));
        SpawnCorridor.Hazard split = new SpawnCorridor.Hazard(SpawnCorridor.Motion.SPLIT,
                443f, 965f, 0, 200, 200, 47, 0, false, 0, 968);
        assertFalse(route(List.of(split), obstacle(850, -70, 450, 35)));
    }
}
