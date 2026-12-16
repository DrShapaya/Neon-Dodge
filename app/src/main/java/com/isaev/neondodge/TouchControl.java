package com.isaev.neondodge;

/** Projection shared by live steering and its countdown. All values are world units. */
final class TouchControl {
    private TouchControl() {}

    static float y(float finger, float offset, float min, float max, float safeBottom) {
        // Keep the normal offset in the playfield. Near the safe lower edge,
        // blend it out so even the maximum offset can reach the whole field.
        float end = Math.max(max, safeBottom - 18f);
        float start = Math.max(min, end - Math.max(120f, offset * 2f));
        float t = clamp((finger - start) / Math.max(1f, end - start), 0f, 1f);
        float smooth = t * t * (3f - 2f * t);
        return clamp(finger - offset * (1f - smooth), min, max);
    }

    static float handoffTarget(float value, float anchor, float target, float min, float max,
                               float targetMin, float targetMax) {
        // The new finger starts at the old target, but its remaining travel
        // still spans the remaining distance to either edge.
        if (value == anchor) {
            return target;
        }
        if (value <= min) {
            return targetMin;
        }
        if (value >= max) {
            return targetMax;
        }
        float edge = value < anchor ? min : max;
        float travel = edge - anchor;
        return travel == 0f ? target
                : target + ((value < anchor ? targetMin : targetMax) - target) * clamp((value - anchor) / travel, 0f, 1f);
    }

    static float clamp(float x, float min, float max) {
        return Math.max(min, Math.min(max, x));
    }
}
