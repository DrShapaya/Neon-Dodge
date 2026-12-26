package com.isaev.neondodge;

/** A run keeps its starting margin even while an ad is replaced or hidden. */
final class BannerLayout {
    private boolean running, loaded, reserved;

    void setRunning(boolean active, boolean available) {
        running = active;
        loaded = reserved = available;
    }

    void setLoaded(boolean available) {
        loaded = available;
        if (!running) reserved = available;
    }

    boolean visible(boolean fullscreen) {
        return reserved && loaded && !fullscreen;
    }

    int topMargin(int safeTop, int height) {
        return reserved ? Math.max(height, safeTop) : safeTop;
    }
}
