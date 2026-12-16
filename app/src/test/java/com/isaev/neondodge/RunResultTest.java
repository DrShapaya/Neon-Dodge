package com.isaev.neondodge;

import org.junit.Test;

import static org.junit.Assert.*;

public class RunResultTest {
    @Test
    public void roundTripsFinalSnapshot() {
        RunResult result = RunResult.decode(new RunResult("run-123", Progress.MODE_HARDCORE,
                Integer.MAX_VALUE, 16, 21, 1234L).encode());
        assertNotNull(result);
        assertEquals("run-123", result.id);
        assertEquals(Progress.MODE_HARDCORE, result.mode);
        assertEquals(Integer.MAX_VALUE, result.score);
        assertEquals(16, result.neon);
        assertEquals(21, result.seconds);
        assertEquals(1234L, result.endedAt);
    }

    @Test
    public void ignoresUnusableRecoveryData() {
        for (String corrupt : new String[] { null, "", "x|1|2", "|1|2|3|4|5",
                "x|3|2|3|4|5", "x|1|-2|3|4|5", "x|1|2|-3|4|5",
                "x|1|2|3|0|5", "x|1|2|3|4|bad" }) {
            assertNull(RunResult.decode(corrupt));
        }
    }
}
