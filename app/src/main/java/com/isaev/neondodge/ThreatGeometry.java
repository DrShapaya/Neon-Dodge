package com.isaev.neondodge;

/** Shared world-space bounds, measured to the center of the player's sphere. */
final class ThreatGeometry {
    private ThreatGeometry() {
    }

    static float radialContactRadius(float hazardRadius, float playerRadius) {
        return hazardRadius + playerRadius;
    }

    static float laserContactHalfWidth(float beamHalfWidth, float playerRadius) {
        return beamHalfWidth + playerRadius * 0.72f;
    }

    static float apexDashTargetY(float groundY) {
        return groundY - 40f;
    }
}
