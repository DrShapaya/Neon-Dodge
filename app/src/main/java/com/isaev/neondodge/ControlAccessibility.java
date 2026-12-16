package com.isaev.neondodge;

import android.graphics.Rect;
import android.graphics.RectF;
import android.os.Bundle;
import android.content.Context;
import android.view.MotionEvent;
import android.view.accessibility.AccessibilityManager;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityNodeProvider;

import static com.isaev.neondodge.GameCore.*;

/** TalkBack actions for the virtual controls painted by GameView. */
final class ControlAccessibility extends AccessibilityNodeProvider {
    private final GameView g;
    private int focused = -1;
    private int focusState = -1;
    private int hovered = -1;
    private int hoverState = -1;

    ControlAccessibility(GameView game) {
        g = game;
    }

    boolean hover(MotionEvent event) {
        AccessibilityManager manager = (AccessibilityManager) g.getContext()
                .getSystemService(Context.ACCESSIBILITY_SERVICE);
        if (manager == null || !manager.isTouchExplorationEnabled() || g.scale <= 0f) return false;
        int action = event.getActionMasked();
        if (action != MotionEvent.ACTION_HOVER_ENTER && action != MotionEvent.ACTION_HOVER_MOVE
                && action != MotionEvent.ACTION_HOVER_EXIT) return false;
        int id = action == MotionEvent.ACTION_HOVER_EXIT ? -1
                : g.hitAt((event.getX() - g.viewOffsetX) / g.scale, event.getY() / g.scale);
        if (label(id) == null) id = -1;
        if (id != hovered || hoverState != g.state) {
            int before = hoverState == g.state ? hovered : -1;
            hovered = id;
            hoverState = g.state;
            if (id != -1) event(id, AccessibilityEvent.TYPE_VIEW_HOVER_ENTER);
            if (before != -1) event(before, AccessibilityEvent.TYPE_VIEW_HOVER_EXIT);
        }
        return id != -1 || action == MotionEvent.ACTION_HOVER_EXIT;
    }

    private String label(int id) {
        switch (id) {
            case B_SLIDER: return g.sOffset;
            case B_MUSIC_VOLUME: return g.sMusicVolume;
            case B_SOUND_VOLUME: return g.sSoundVolume;
            case B_CONTROL + CONTROL_ABOVE: return g.sControlAbove;
            case B_CONTROL + CONTROL_AT: return g.sControlAt;
            case B_OFFSET_RESET: return g.sControlReset;
            case B_TUTORIAL: return g.sControlPractice;
            case B_LANGUAGE_RU: return g.sRussian;
            case B_LANGUAGE_EN: return g.sEnglish;
            case B_HZ_60: return g.sHz60;
            case B_HZ_120: return g.sHz120;
            case B_MUSIC: return g.sMusic;
            case B_SOUND: return g.sSound;
            case B_VIBRATION: return g.sVibration;
            case B_BACK: return g.sBack;
            case B_CONTINUE: return g.sTapContinue;
            case B_PAUSE: return g.sPause;
            case B_PAUSE_RULES: return g.sRules;
            case B_EXIT: return g.exitArmed > 0f ? g.sExitConfirm : g.sToMenu;
            case B_AGAIN: return g.sPlayAgain;
            case B_MENU: return g.sToMenu;
            case B_REVIVE: return g.sReviveWithAd;
            case B_SETTINGS: return g.sSettings;
            case B_PLAY: return g.sTapStart;
            default: return null;
        }
    }

    private int hitIndex(int id) {
        if (g.hitState == g.state) {
            for (int i = 0; i < g.hitCount; i++) {
                if (g.hitId[i] == id) return i;
            }
        }
        return -1;
    }

    @Override public AccessibilityNodeInfo createAccessibilityNodeInfo(int id) {
        if (id == HOST_VIEW_ID) {
            AccessibilityNodeInfo root = AccessibilityNodeInfo.obtain(g);
            g.onInitializeAccessibilityNodeInfo(root);
            if (g.hitState == g.state) {
                for (int i = 0; i < g.hitCount; i++) {
                    int child = g.hitId[i];
                    if (label(child) != null && hitIndex(child) == i) root.addChild(g, child);
                }
            }
            if (g.state == ST_SETTINGS && g.scrollMax > 0f) {
                root.setScrollable(true);
                if (g.scrollY < g.scrollMax) root.addAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD);
                if (g.scrollY > 0f) root.addAction(AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD);
            }
            return root;
        }
        int hit = hitIndex(id);
        String text = label(id);
        if (hit < 0 || text == null) return null;
        RectF r = g.hitRect[hit];
        float dp = g.getResources().getDisplayMetrics().density;
        int x = Math.round((r.left + r.right) * 0.5f * g.scale + g.viewOffsetX);
        int y = Math.round((r.top + r.bottom) * 0.5f * g.scale);
        int hx = Math.round(Math.max(24f * dp, r.width() * g.scale * 0.5f));
        int hy = Math.round(Math.max(24f * dp, r.height() * g.scale * 0.5f));
        Rect bounds = new Rect(Math.max(0, x - hx), Math.max(0, y - hy),
                Math.min(g.getWidth(), x + hx), Math.min(g.getHeight(), y + hy));
        AccessibilityNodeInfo node = AccessibilityNodeInfo.obtain();
        node.setSource(g, id);
        node.setParent(g);
        node.setPackageName(g.getContext().getPackageName());
        node.setText(text);
        node.setBoundsInParent(bounds);
        int[] location = new int[2];
        g.getLocationOnScreen(location);
        bounds.offset(location[0], location[1]);
        node.setBoundsInScreen(bounds);
        node.setVisibleToUser(g.isShown() && !bounds.isEmpty());
        node.setEnabled(true);
        node.setFocusable(true);
        boolean focus = focused == id && focusState == g.state;
        node.setAccessibilityFocused(focus);
        node.addAction(focus ? AccessibilityNodeInfo.ACTION_CLEAR_ACCESSIBILITY_FOCUS
                : AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS);
        float max = maximum(id);
        if (max > 0f) {
            node.setClassName("android.widget.SeekBar");
            node.setRangeInfo(AccessibilityNodeInfo.RangeInfo.obtain(
                    AccessibilityNodeInfo.RangeInfo.RANGE_TYPE_INT, 0f, max, value(id)));
            node.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_PROGRESS);
            if (value(id) < max) node.addAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD);
            if (value(id) > 0f) node.addAction(AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD);
        } else {
            boolean toggle = id == B_MUSIC || id == B_SOUND || id == B_VIBRATION;
            node.setClassName(toggle ? "android.widget.Switch" : "android.widget.Button");
            node.setCheckable(toggle);
            if (toggle) node.setChecked(id == B_MUSIC ? g.musicOn : id == B_SOUND ? g.soundOn : g.vibOn);
            node.setSelected((id == B_CONTROL + g.controlMode)
                    || (id == B_LANGUAGE_RU && g.languageTag.equals("ru"))
                    || (id == B_LANGUAGE_EN && g.languageTag.equals("en"))
                    || (id == B_HZ_60 && g.targetHz == 60) || (id == B_HZ_120 && g.targetHz == 120));
            node.setClickable(true);
            node.addAction(AccessibilityNodeInfo.ACTION_CLICK);
        }
        return node;
    }

    private float maximum(int id) {
        return id == B_SLIDER ? OFFSET_MAX : (id == B_MUSIC_VOLUME || id == B_SOUND_VOLUME) ? 100f : 0f;
    }

    private float value(int id) {
        return id == B_SLIDER ? g.fingerOffset : Math.round(100f * (id == B_MUSIC_VOLUME ? g.musicVolume : g.soundVolume));
    }

    private void event(int id, int type) {
        if (g.getParent() == null) return;
        AccessibilityEvent event = AccessibilityEvent.obtain(type);
        event.setSource(g, id);
        event.setPackageName(g.getContext().getPackageName());
        g.getParent().requestSendAccessibilityEvent(g, event);
    }

    @Override public AccessibilityNodeInfo findFocus(int type) {
        return type == AccessibilityNodeInfo.FOCUS_ACCESSIBILITY && focusState == g.state
                && focused != -1 ? createAccessibilityNodeInfo(focused) : null;
    }

    @Override public boolean performAction(int id, int action, Bundle b) {
        if (id == HOST_VIEW_ID) {
            if (g.state != ST_SETTINGS || (action != AccessibilityNodeInfo.ACTION_SCROLL_FORWARD
                    && action != AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD)) return false;
            float direction = action == AccessibilityNodeInfo.ACTION_SCROLL_FORWARD ? 1f : -1f;
            g.scrollY = clamp(g.scrollY + direction * (g.scrollBottom - g.scrollTop) * 0.76f, 0f, g.scrollMax);
            g.scrollVel = 0f;
            g.invalidate();
            event(id, AccessibilityEvent.TYPE_VIEW_SCROLLED);
            return true;
        }
        if (hitIndex(id) < 0 || label(id) == null) return false;
        if (action == AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS) {
            if (focused != -1 && focusState == g.state) event(focused, AccessibilityEvent.TYPE_VIEW_ACCESSIBILITY_FOCUS_CLEARED);
            focused = id;
            focusState = g.state;
            event(id, AccessibilityEvent.TYPE_VIEW_ACCESSIBILITY_FOCUSED);
        } else if (action == AccessibilityNodeInfo.ACTION_CLEAR_ACCESSIBILITY_FOCUS) {
            focused = -1;
            event(id, AccessibilityEvent.TYPE_VIEW_ACCESSIBILITY_FOCUS_CLEARED);
        } else if (maximum(id) > 0f) {
            float next = value(id);
            if (action == AccessibilityNodeInfo.ACTION_SCROLL_FORWARD) next += 5f;
            else if (action == AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD) next -= 5f;
            else if (action == AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_PROGRESS.getId() && b != null) {
                next = b.getFloat(AccessibilityNodeInfo.ACTION_ARGUMENT_PROGRESS_VALUE, next);
            } else return false;
            if (!Float.isFinite(next)) return false;
            next = clamp(Math.round(next / 5f) * 5f, 0f, maximum(id));
            if (id == B_SLIDER) g.changeOffset(next);
            else if (id == B_MUSIC_VOLUME) g.setMusicVolume(next / 100f);
            else g.setSoundVolume(next / 100f);
            event(id, AccessibilityEvent.TYPE_VIEW_SELECTED);
        } else if (action == AccessibilityNodeInfo.ACTION_CLICK && g.inputLock <= 0f) {
            int previous = g.state;
            if (id == B_PAUSE) g.pauseGame(); else g.onButton(id);
            event(id, AccessibilityEvent.TYPE_VIEW_CLICKED);
            if (previous != g.state) {
                focused = -1;
                event(HOST_VIEW_ID, AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED);
            }
        } else return false;
        g.invalidate();
        return true;
    }
}
