package com.isaev.neondodge;

import org.junit.Test;
import static org.junit.Assert.*;
import static com.isaev.neondodge.TitanEncounter.Phase.*;

public class TitanEncounterTest {
    @Test public void busyFightQueuesTheNextTitanInOrderWithBreathingRoom() {
        TitanEncounter track = new TitanEncounter();
        assertEquals(0, track.dueMinute(119.99f, .02f, 0, false));
        assertEquals(2, track.dueMinute(120f, .02f, 0, false));
        assertEquals(0, track.dueMinute(480f, 360f, 2, true));
        track.finished();
        assertEquals(0, track.dueMinute(480f, 1f, 2, false));
        assertEquals(0, track.dueMinute(480f, 0f, 2, false));
        assertEquals(4, track.dueMinute(481f, .25f, 2, false));
        track.finished();
        assertEquals(0, track.dueMinute(482f, 1.3f, 8, false));
        assertEquals(10, track.dueMinute(600f, .02f, 8, false));
    }

    @Test public void rewardAndWeaknessTakePrecedenceOverAttackTimers() {
        assertEquals(REWARD, TitanEncounter.phase(true,true,true,true,true,1f));
        assertEquals(INCOMING, TitanEncounter.phase(true,false,true,true,true,1f));
        assertEquals(WEAKNESS, TitanEncounter.phase(false,false,true,true,true,1f));
        assertEquals(ATTACK, TitanEncounter.phase(false,false,false,true,true,1f));
        assertEquals(TELEGRAPH, TitanEncounter.phase(false,false,false,true,false,1f));
        assertEquals(RECOVERY, TitanEncounter.phase(false,false,false,false,false,1f));
    }
}
