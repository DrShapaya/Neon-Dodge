package com.isaev.neondodge;

import java.util.ArrayList;
import java.util.List;

/** Spawn admission model; no live game state or random stream is mutated by prediction. */
final class SpawnCorridor {
    static final float STEP = .05f;
    static final int STEPS = 24;
    static final float TARGET_FOLLOW = (float) (1 - Math.exp(-16 * STEP));

    enum Motion { LINEAR, BOUNCE, HOMING, BURST, MINE, SPLIT }

    static float legalX(float min, float max, float player, float gap, float unit) {
        if (min > max) return Float.NaN;
        float leftEnd = Math.min(max, player - gap);
        float rightStart = Math.max(min, player + gap);
        boolean hasLeft = leftEnd >= min;
        boolean hasRight = rightStart <= max;
        if (!hasLeft && !hasRight) return Float.NaN;
        float left = hasLeft ? leftEnd - min : 0f;
        float right = hasRight ? max - rightStart : 0f;
        if (left + right == 0f) return hasLeft ? min : max;
        float offset = unit * (left + right);
        return hasLeft && (!hasRight || offset < left)
                ? Math.min(leftEnd, min + offset)
                : Math.min(max, rightStart + Math.max(0f, offset - left));
    }

    static final class Hazard {
        final Motion motion;
        final float r, speed, splitY;
        float x, y, vx, vy, rhythm, fuse;
        boolean armed;

        Hazard(Motion motion, float x, float y, float vx, float vy, float speed, float r,
               float rhythm, boolean armed, float fuse, float splitY) {
            this.motion = motion;
            this.x = x;
            this.y = y;
            this.vx = vx;
            this.vy = vy;
            this.speed = speed;
            this.r = r;
            this.rhythm = rhythm;
            this.armed = armed;
            this.fuse = fuse;
            this.splitY = splitY;
        }

        Hazard copy() {
            return new Hazard(motion, x, y, vx, vy, speed, r, rhythm, armed, fuse, splitY);
        }
    }

    static boolean hasRoute(List<Hazard> existing, Hazard incoming, float px, float py,
                            float width, float playerR, float slow, float difficulty,
                            float mineTrigger, float mineBlast, float mineFuse) {
        // Staying put is useful at an edge. Try it before more costly movement paths.
        float edge = playerR + 6f;
        for (float destination : new float[]{px, Math.max(edge, px - 290f),
                Math.min(width - edge, px + 290f), edge, width - edge}) {
            if (route(existing, incoming, px, py, width, playerR, slow, difficulty,
                    mineTrigger, mineBlast, mineFuse, destination)) return true;
        }
        return false;
    }

    private static boolean route(List<Hazard> existing, Hazard incoming, float px, float py,
                                 float width, float playerR, float slow, float difficulty,
                                 float mineTrigger, float mineBlast, float mineFuse, float target) {
        ArrayList<Hazard> hazards = new ArrayList<>(existing.size() + 3);
        for (Hazard hazard : existing) hazards.add(hazard.copy());
        hazards.add(incoming.copy());
        float dt = STEP * slow;
        for (int step = 0; step < STEPS; step++) {
            float from = px;
            if (step >= 4) px += (target - px) * TARGET_FOLLOW; // 200 ms to notice/respond.
            int atStart = hazards.size();
            for (int j = atStart - 1; j >= 0; j--) {
                Hazard o = hazards.get(j);
                float ox = o.x, oy = o.y;
                o.vy = o.speed;
                switch (o.motion) {
                    case HOMING:
                        o.vx += (clamp((px - o.x) * .9f, -70f, 70f) - o.vx) * dt * 1.1f;
                        break;
                    case BURST:
                        o.rhythm = (o.rhythm + dt) % 1.05f;
                        o.vy *= o.rhythm < .30f ? 2.15f : .28f;
                        break;
                    case MINE:
                        if (!o.armed && distance2(from, py, ox, oy) <= mineTrigger * mineTrigger) {
                            o.armed = true;
                            o.fuse = 0;
                            o.vy *= .72f;
                        } else if (o.armed) {
                            o.fuse += dt;
                            // The game heavily damps an armed mine; use a fixed center
                            // after arming; test the blast once the fuse expires.
                            o.vy = 0;
                            o.vx = 0;
                            float blast = mineBlast + playerR + 12f;
                            if (o.fuse >= mineFuse) {
                                if (segmentDistance2(from - ox, py - oy, px - ox, py - oy)
                                        <= blast * blast) return false;
                                hazards.remove(j);
                                continue;
                            }
                        } else {
                            o.vy *= .72f;
                        }
                        break;
                    default:
                        break;
                }
                float low = o.r + 8f, high = width - low;
                float next = o.x + o.vx * dt;
                o.x = clamp(next, low, high);
                if (next != o.x) o.vx = o.motion == Motion.BOUNCE ? -o.vx : 0;
                o.y += o.vy * dt;
                // Actual body contact uses 80%; model full radii plus a buffer
                // for deviations between device frames and forecast time steps.
                float body = o.r + playerR + 12f;
                if (segmentDistance2(from - ox, py - oy, px - o.x, py - o.y)
                        <= body * body) return false;
                if (o.motion == Motion.SPLIT && o.y >= o.splitY) {
                    hazards.remove(j);
                    float r = Math.max(16f, o.r * .58f);
                    for (int side : new int[]{-1, 1}) {
                        float x = clamp(o.x + side * o.r * .38f, r + 8f, width - r - 8f);
                        float y = o.y + o.r * .18f;
                        float outer = r + playerR + 12f;
                        if (distance2(px, py, x, y) <= outer * outer) return false;
                        hazards.add(new Hazard(Motion.LINEAR, x, y,
                                side * (105f + 55f * difficulty), o.speed * 1.10f,
                                o.speed * 1.10f, r, 0f, false, 0f, Float.MAX_VALUE));
                    }
                }
            }
        }
        return true;
    }

    private static float clamp(float n, float min, float max) {
        return Math.max(min, Math.min(max, n));
    }

    private static float distance2(float ax, float ay, float bx, float by) {
        float dx = ax - bx, dy = ay - by;
        return dx * dx + dy * dy;
    }

    private static float segmentDistance2(float ax, float ay, float bx, float by) {
        float dx = bx - ax, dy = by - ay;
        float span = dx * dx + dy * dy;
        float t = span == 0f ? 0f : clamp(-(ax * dx + ay * dy) / span, 0f, 1f);
        return distance2(0f, 0f, ax + t * dx, ay + t * dy);
    }
}
