package com.isaev.neondodge;

import android.content.Context;
import android.view.MotionEvent;
import java.util.Locale;
import java.util.Random;

import static com.isaev.neondodge.GameCore.*;

/** Fixed-step benchmark for the actual GameView simulation, not a model of players. */
final class BalanceReplay {
    private static final int[] MODES = {Progress.MODE_CLASSIC, Progress.MODE_HARDCORE, Progress.MODE_ZEN};
    private static final String[] MODE_LABELS = {"classic", "hardcore", "zen"};
    private static final String[] PROFILES = {"clean", "start1", "close1_combo1"};
    private static final int[] RATES = {60, 90, 120};
    private static final int[] HORIZONS = {30, 60, 120};
    private static final long SEED_BASE = 2_026_121_700L;
    private static final long STREAM_MIX = 0x9E3779B97F4A7C15L;

    private static final class Run extends GameView {
        int nearAwards;
        int observedCombo;
        int firstContactMs = -1;
        int firstLossMs = -1;
        int livesLost;

        Run(int mode, int profile, long seed) {
            super(new Context());
            onSizeChanged(1080, 1920, 0, 0);
            setSafeInsets(24, 48);
            tutorialDone = true;
            musicOn = soundOn = vibOn = false;
            controlMode = CONTROL_AT;
            progress.mode = mode;
            if (profile == 1) {
                progress.levelMultiplierUpgradeLevel = 1;
            } else if (profile == 2) {
                progress.closeMultiplierUpgradeLevel = 1;
                progress.comboTimeUpgradeLevel = 1;
            }
            startGame();
            inputLock = 0f; // The menu Play tap could only be accepted after its lock.
            // Seed after production start initializes both streams; nothing in the
            // constructor consumes either stream. Recreate startGame's only
            // playfield RNG draw, the first special-pickup delay.
            gameRnd = new Random(seed);
            pickupRnd = new Random(seed ^ STREAM_MIX);
            specialTimer = 12f + pickupRnd.nextFloat() * 6f;
            rnd.setSeed(seed ^ Long.reverse(STREAM_MIX));
        }

        @Override void updateObstacles(float dt) {
            observedCombo = combo;
            super.updateObstacles(dt);
        }

        @Override float award(float base) {
            // The near-pass code increments combo immediately before award().
            if (combo > observedCombo) {
                nearAwards += combo - observedCombo;
            }
            observedCombo = combo;
            return super.award(base);
        }

        @Override void hit(Obs obstacle) {
            int before = lives;
            float beforeInvuln = invuln;
            super.hit(obstacle);
            recordImpact(before, beforeInvuln);
        }

        @Override void hitLaser() {
            int before = lives;
            float beforeInvuln = invuln;
            super.hitLaser();
            recordImpact(before, beforeInvuln);
        }

        @Override void hitBossBullet(BossBullet bullet) {
            int before = lives;
            float beforeInvuln = invuln;
            super.hitBossBullet(bullet);
            recordImpact(before, beforeInvuln);
        }

        private void recordImpact(int before, float beforeInvuln) {
            if ((lives < before || invuln > beforeInvuln) && firstContactMs < 0) {
                firstContactMs = Math.round(elapsed * 1000f);
            }
            if (lives < before) {
                livesLost += before - lives;
                if (firstLossMs < 0) firstLossMs = Math.round(elapsed * 1000f);
            }
            observedCombo = combo;
        }
    }

    private static void motion(Run game, int action, float x, float y) {
        // Mock MotionEvent goes through the real GameView steering entry point.
        game.onTouchEvent(new MotionEvent(x, y, action));
    }

    private static float activeLane(Run game, float y, int decision) {
        // Simple visible-board policy, not a solver: prefer reachable nearby
        // supply/near-pass opportunities, reject projected collision bands.
        float best = -Float.MAX_VALUE;
        float chosen = 540f;
        for (int lane = 0; lane < 9; lane++) {
            float x = 90f + lane * 112.5f;
            float value = -Math.abs(x - game.px) * 0.005f;
            value -= Math.abs(x - (450f + (float) Math.sin(decision * 0.27) * 330f)) * 0.0011f;
            for (Obs o : game.obstacles) {
                if (o.y < 0f || o.y > y + 80f || o.vy <= 0f) continue;
                float timeToBand = (y - o.y) / o.vy;
                if (timeToBand < -0.12f || timeToBand > 0.85f) continue;
                float projected = o.x + Math.max(0f, timeToBand) * o.vx;
                float distance = Math.abs(projected - x);
                float contact = o.r + PLAYER_R + 22f;
                if (o.type == T_MINE && o.mineArmed) contact = MINE_BLAST_R + PLAYER_R;
                if (distance < contact) value -= 12f * (1f - 0.65f * Math.max(0f, timeToBand));
                else if (distance < contact + 92f) value += 1.5f;
            }
            for (Pickup p : game.pickups) {
                if (p.y >= 0f && p.y < y + 65f && p.y > y - 480f) {
                    value += (p.kind == P_STAR ? 2.4f : 1.1f) * Math.max(0f, 1f - Math.abs(p.x - x) / 125f);
                }
            }
            if (value > best) {
                best = value;
                chosen = x;
            }
        }
        return chosen;
    }

    private static String replay(int mode, int profile, boolean active, int fps, int seconds, long seed) {
        Run game = new Run(mode, profile, seed);
        long before = game.progress.neon;
        float y = game.groundY();
        motion(game, MotionEvent.ACTION_DOWN, active ? 540f : 150f, y);
        for (int frame = 0; frame < seconds * fps && game.state == ST_PLAY; frame++) {
            // Decisions on the same half-second grid across all frame rates.
            if (active && frame % (fps / 2) == 0) {
                int decision = frame / (fps / 2);
                y = game.groundY() + (float) Math.sin(decision * 0.51) * 146f;
                motion(game, MotionEvent.ACTION_MOVE, activeLane(game, y, decision), y);
            }
            game.update(1f / fps);
        }
        motion(game, MotionEvent.ACTION_UP, game.targetX, game.targetY);
        boolean alive = game.state == ST_PLAY;
        int elapsedMs = Math.round(game.elapsed * 1000f);
        int score = (int) game.score;
        int stars = game.runStars;
        int dodged = game.runDodged;
        float peak = game.runMaxOverallMult;
        // Same production payout path as declining revive or leaving to menu.
        game.resetMenu();
        long neon = game.progress.neon - before;
        if (mode == Progress.MODE_ZEN && neon != 0L) throw new AssertionError("Zen paid neon");
        return String.format(Locale.ROOT, "%s,%s,%s,%d,%d,%d,%d,%d,%d,%d,%d,%d,%d,%d,%d,%d,%.3f",
                MODE_LABELS[mode], PROFILES[profile], active ? "active" : "passive",
                fps, seconds, seed, alive ? 1 : 0, elapsedMs, game.firstContactMs, game.firstLossMs,
                alive ? -1 : elapsedMs, game.livesLost,
                game.nearAwards, dodged, stars, score, peak) + "," + neon;
    }

    public static void main(String[] args) {
        Locale.setDefault(Locale.ROOT);
        boolean quick = args.length > 0 && args[0].equals("--quick");
        int seeds = quick ? 1 : 8;
        String fixture = replay(Progress.MODE_CLASSIC, 0, true, 60, 30, SEED_BASE);
        if (!fixture.equals(replay(Progress.MODE_CLASSIC, 0, true, 60, 30, SEED_BASE))) {
            throw new AssertionError("Identical seed/input/rate did not replay identically");
        }
        System.out.println("mode,profile,policy,fps,horizon_s,seed,survived,elapsed_ms,first_contact_ms,first_loss_ms,death_ms,lives_lost,near_awards,dodged,stars,score,peak_multiplier,neon");
        for (int mode : MODES) {
            for (int profile = 0; profile < PROFILES.length; profile++) {
                for (int fps : RATES) {
                    for (int seconds : HORIZONS) {
                        for (int i = 0; i < seeds; i++) {
                            for (boolean active : new boolean[]{false, true}) {
                                System.out.println(replay(mode, profile, active, fps, seconds, SEED_BASE + i));
                            }
                        }
                    }
                }
            }
        }
    }
}
