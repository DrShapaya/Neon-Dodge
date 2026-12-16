package android.view;

/** One pointer with ID 0. Multi-touch and an Android event queue are not simulated. */
public class MotionEvent {
    public static final int ACTION_DOWN = 0;
    public static final int ACTION_UP = 1;
    public static final int ACTION_MOVE = 2;
    private final float x;
    private final float y;
    private final int action;

    public MotionEvent(float x, float y, int action) {
        this.x = x;
        this.y = y;
        this.action = action;
    }

    public int findPointerIndex(int id) { return id == 0 ? 0 : -1; }
    public int getActionIndex() { return 0; }
    public int getActionMasked() { return action; }
    public long getEventTime() { return 0L; }
    public int getPointerCount() { return 1; }
    public int getPointerId(int index) { return 0; }
    public float getX() { return x; }
    public float getX(int index) { return x; }
    public float getY() { return y; }
    public float getY(int index) { return y; }
}
