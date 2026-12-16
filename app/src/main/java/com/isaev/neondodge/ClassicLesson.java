package com.isaev.neondodge;

/** Local, unscored Classic prelude. Device touch and the simulated sphere are separate inputs. */
final class ClassicLesson {
    static final float START_X = 330f;
    static final float FINISH_X = 750f;
    static final float TIME_LIMIT = 20f;
    enum Step { OFF, DRAG, DODGE }
    enum Event { NONE, DODGE_READY, DODGE_RETRY, COMPLETE, TIMEOUT }

    private Step step = Step.OFF;
    private float total;
    private float downX;
    private boolean dragging;
    private boolean deliberateMove;
    private boolean movedOffLane;

    static boolean shouldOffer(boolean classic, boolean done, boolean fresh, boolean replay) {
        return classic && !done && (fresh || replay);
    }

    Step step() { return step; }
    boolean active() { return step != Step.OFF; }

    void start() {
        step = Step.DRAG;
        total = 0f;
        movedOffLane = false;
        release();
    }

    void stop() {
        step = Step.OFF;
        release();
    }

    void down(float x, float sphereX) {
        downX = x;
        dragging = active() && (step == Step.DODGE || Math.abs(x - sphereX) <= 135f);
        deliberateMove = false;
    }

    boolean move(float x) {
        if (!dragging) return false;
        if (Math.abs(x - downX) > (step == Step.DRAG ? 160f : 36f)) deliberateMove = true;
        return deliberateMove;
    }

    void release() {
        dragging = false;
        deliberateMove = false;
    }

    Event frame(float dt, float sphereX, boolean struck, boolean passed) {
        if (!active()) return Event.NONE;
        total += dt;
        if (total >= TIME_LIMIT) return Event.TIMEOUT;
        if (step == Step.DRAG) {
            if (dragging && deliberateMove && Math.abs(sphereX - FINISH_X) <= 65f) {
                step = Step.DODGE;
                release();
                return Event.DODGE_READY;
            }
            return Event.NONE;
        }
        if (deliberateMove && Math.abs(sphereX - FINISH_X) >= 140f) movedOffLane = true;
        if (struck || (passed && !movedOffLane)) {
            movedOffLane = false;
            release();
            return Event.DODGE_RETRY;
        }
        return passed ? Event.COMPLETE : Event.NONE;
    }
}
