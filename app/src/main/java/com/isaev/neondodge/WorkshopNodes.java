package com.isaev.neondodge;

import android.graphics.Rect;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityNodeProvider;
import java.util.ArrayList;

/** Virtual controls for the Canvas workshop; non-purchasable cards remain readable. */
final class WorkshopNodes extends AccessibilityNodeProvider {
    private final MenuScreen view;
    private final ArrayList<Row> rows = new ArrayList<>();
    private int keyboard = View.NO_ID, accessibility = View.NO_ID;

    private static final class Row {
        int id;
        String label;
        boolean click, selected;
        float l, t, r, b;
    }

    WorkshopNodes(MenuScreen view) { this.view = view; }

    void begin() { rows.clear(); }

    void row(int id, String label, boolean click, boolean selected, float l, float t, float r, float b) {
        Row row = new Row();
        row.id = id;
        row.label = label;
        row.click = click;
        row.selected = selected;
        row.l = l;
        row.t = t;
        row.r = r;
        row.b = b;
        rows.add(row);
    }

    boolean focused(int id) { return keyboard == id && view.hasFocus() || accessibility == id; }

    void reset() { keyboard = accessibility = hovered = View.NO_ID; rows.clear(); }

    private Row find(int id) {
        for (Row row : rows) if (row.id == id) return row;
        return null;
    }

    private boolean card(Row r) {
        return r.id != GameCore.B_BACK && r.id != GameCore.B_WORKSHOP_TAB_MULT
                && r.id != GameCore.B_WORKSHOP_TAB_VESSEL && r.id != GameCore.B_WORKSHOP_TAB_BONUS;
    }

    private Rect bounds(Row r) {
        float top = card(r) ? Math.max(r.t, view.scrollTop) : r.t;
        float bottom = card(r) ? Math.min(r.b, view.scrollBottom) : r.b;
        return new Rect(Math.round(view.viewOffsetX + r.l * view.scale),
                Math.round(top * view.scale),
                Math.round(view.viewOffsetX + r.r * view.scale),
                Math.round(bottom * view.scale));
    }

    private void reveal(Row row) {
        if (!card(row)) return;
        float next = view.scrollY;
        if (row.t < view.scrollTop) next += row.t - view.scrollTop;
        else if (row.b > view.scrollBottom) next += Math.min(row.t - view.scrollTop,
                row.b - view.scrollBottom);
        view.scrollY = GameCore.clamp(next, 0f, view.scrollMax);
        view.scrollVel = 0f;
    }

    @Override public AccessibilityNodeInfo createAccessibilityNodeInfo(int id) {
        if (view.state != GameCore.ST_WORKSHOP) return null;
        if (id == View.NO_ID) {
            AccessibilityNodeInfo node = AccessibilityNodeInfo.obtain(view);
            view.onInitializeAccessibilityNodeInfo(node);
            node.setScrollable(view.scrollMax > 0);
            if (view.scrollY < view.scrollMax) node.addAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD);
            if (view.scrollY > 0) node.addAction(AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD);
            for (Row row : rows) if (!bounds(row).isEmpty()) node.addChild(view, row.id);
            return node;
        }
        Row row = find(id);
        if (row == null) return null;
        AccessibilityNodeInfo node = AccessibilityNodeInfo.obtain();
        node.setSource(view, id);
        node.setParent(view);
        node.setPackageName(view.getContext().getPackageName());
        node.setClassName(row.click ? "android.widget.Button" : "android.widget.TextView");
        node.setContentDescription(row.label);
        node.setEnabled(true);
        node.setFocusable(true);
        node.setFocused(keyboard == id);
        node.setSelected(row.selected);
        node.setClickable(row.click);
        if (row.click) node.addAction(AccessibilityNodeInfo.ACTION_CLICK);
        node.setAccessibilityFocused(accessibility == id);
        node.addAction(accessibility == id ? AccessibilityNodeInfo.ACTION_CLEAR_ACCESSIBILITY_FOCUS
                : AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS);
        Rect bounds = bounds(row);
        node.setVisibleToUser(!bounds.isEmpty() && view.isShown());
        node.setBoundsInParent(bounds);
        int[] screen = new int[2];
        view.getLocationOnScreen(screen);
        bounds.offset(screen[0], screen[1]);
        node.setBoundsInScreen(bounds);
        return node;
    }

    @Override public AccessibilityNodeInfo findFocus(int focus) {
        int id = focus == AccessibilityNodeInfo.FOCUS_ACCESSIBILITY ? accessibility : keyboard;
        return id == View.NO_ID ? null : createAccessibilityNodeInfo(id);
    }

    private void event(Row row, int change) {
        if (view.getParent() == null) return;
        AccessibilityEvent event = AccessibilityEvent.obtain(change);
        event.setSource(view, row.id);
        event.setPackageName(view.getContext().getPackageName());
        event.setContentDescription(row.label);
        view.getParent().requestSendAccessibilityEvent(view, event);
    }

    @Override public boolean performAction(int id, int action, Bundle args) {
        if (view.state != GameCore.ST_WORKSHOP) return false;
        if (id == View.NO_ID && (action == AccessibilityNodeInfo.ACTION_SCROLL_FORWARD
                || action == AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD)) {
            float jump = Math.max(120f, view.scrollBottom - view.scrollTop - 64f);
            view.scrollY = GameCore.clamp(view.scrollY
                    + (action == AccessibilityNodeInfo.ACTION_SCROLL_FORWARD ? jump : -jump), 0f, view.scrollMax);
            view.scrollVel = 0f;
            view.invalidate();
            view.sendAccessibilityEvent(AccessibilityEvent.TYPE_VIEW_SCROLLED);
            return true;
        }
        Row row = find(id);
        if (row == null) return false;
        switch (action) {
            case AccessibilityNodeInfo.ACTION_CLICK:
                if (!row.click || bounds(row).isEmpty()) return false;
                ((GameView) view).onButton(id);
                view.invalidate();
                view.sendAccessibilityEvent(AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED);
                return true;
            case AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS:
                Row old = find(accessibility);
                if (old != null && old.id != id)
                    event(old, AccessibilityEvent.TYPE_VIEW_ACCESSIBILITY_FOCUS_CLEARED);
                accessibility = id;
                reveal(row);
                event(row, AccessibilityEvent.TYPE_VIEW_ACCESSIBILITY_FOCUSED);
                break;
            case AccessibilityNodeInfo.ACTION_CLEAR_ACCESSIBILITY_FOCUS:
                if (id != accessibility) return false;
                accessibility = View.NO_ID;
                event(row, AccessibilityEvent.TYPE_VIEW_ACCESSIBILITY_FOCUS_CLEARED);
                break;
            default:
                return false;
        }
        view.invalidate();
        return true;
    }

    boolean hover(MotionEvent e) {
        if (e.getActionMasked() == MotionEvent.ACTION_HOVER_EXIT) {
            if (hovered != View.NO_ID) sendHover(hovered, AccessibilityEvent.TYPE_VIEW_HOVER_EXIT);
            hovered = View.NO_ID;
            return true;
        }
        int next = View.NO_ID;
        for (Row row : rows) {
            if (bounds(row).contains((int) e.getX(), (int) e.getY())) { next = row.id; break; }
        }
        if (hovered != next) {
            if (next != View.NO_ID) sendHover(next, AccessibilityEvent.TYPE_VIEW_HOVER_ENTER);
            if (hovered != View.NO_ID) sendHover(hovered, AccessibilityEvent.TYPE_VIEW_HOVER_EXIT);
            hovered = next;
        }
        return true;
    }

    private int hovered = View.NO_ID;

    private void sendHover(int id, int type) {
        Row row = find(id);
        if (row != null) event(row, type);
    }

    boolean key(int code, KeyEvent event) {
        if (rows.isEmpty()) return false;
        int step;
        switch (code) {
            case KeyEvent.KEYCODE_TAB: step = event.isShiftPressed() ? -1 : 1; break;
            case KeyEvent.KEYCODE_DPAD_RIGHT:
            case KeyEvent.KEYCODE_DPAD_DOWN: step = 1; break;
            case KeyEvent.KEYCODE_DPAD_LEFT:
            case KeyEvent.KEYCODE_DPAD_UP: step = -1; break;
            case KeyEvent.KEYCODE_ENTER:
            case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_SPACE:
                if (event.getRepeatCount() == 0 && keyboard != View.NO_ID)
                    performAction(keyboard, AccessibilityNodeInfo.ACTION_CLICK, null);
                return true;
            default: return false;
        }
        int index = rows.indexOf(find(keyboard));
        Row row = rows.get(index < 0 ? (step > 0 ? 0 : rows.size() - 1)
                : Math.floorMod(index + step, rows.size()));
        keyboard = row.id;
        reveal(row);
        event(row, AccessibilityEvent.TYPE_VIEW_FOCUSED);
        view.invalidate();
        return true;
    }
}
