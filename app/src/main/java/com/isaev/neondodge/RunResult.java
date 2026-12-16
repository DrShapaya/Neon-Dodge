package com.isaev.neondodge;

/** Frozen end-of-frame values; the live simulation cannot change a pending result. */
final class RunResult {
    final String id;
    final int mode;
    final int score;
    final int neon;
    final int seconds;
    final long endedAt;

    RunResult(String id, int mode, int score, int neon, int seconds, long endedAt) {
        this.id = id;
        this.mode = mode;
        this.score = score;
        this.neon = neon;
        this.seconds = seconds;
        this.endedAt = endedAt;
    }

    String encode() {
        return id + "|" + mode + "|" + score + "|" + neon + "|" + seconds + "|" + endedAt;
    }

    static RunResult decode(String value) {
        if (value == null) {
            return null;
        }
        String[] fields = value.split("\\|", -1);
        if (fields.length != 6 || fields[0].isEmpty()) {
            return null;
        }
        try {
            int mode = Integer.parseInt(fields[1]);
            int score = Integer.parseInt(fields[2]);
            int neon = Integer.parseInt(fields[3]);
            int seconds = Integer.parseInt(fields[4]);
            long endedAt = Long.parseLong(fields[5]);
            if (mode < 0 || mode >= Progress.MODE_COUNT || score < 0 || neon < 0
                    || seconds < 1 || endedAt < 0L) {
                return null;
            }
            return new RunResult(fields[0], mode, score, neon, seconds, endedAt);
        } catch (NumberFormatException ignored) {
            return null;
        }
    }
}
