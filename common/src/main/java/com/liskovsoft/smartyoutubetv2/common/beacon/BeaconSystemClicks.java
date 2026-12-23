package com.liskovsoft.smartyoutubetv2.common.beacon;

import android.graphics.Rect;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;

/**
 * beacon: keeps Android's own navigation clicks quiet while our sounds are on, so the two never play together.
 * Same as beacon's SystemClicks.java.
 *
 * Android clicks in two places. Pressing a view clicks unless that view has its sound effects off. Moving the
 * selection clicks whenever Android does the moving itself, which is what happens to an arrow key that no view
 * or screen used, and no view setting turns that off. So we make that same move first, without the click.
 * Nothing on the TV is changed: other apps keep their clicks, and so does this one while our sounds are off.
 */
public final class BeaconSystemClicks {
    /** Whatever handles a key press in a window. */
    public interface KeyHandler {
        boolean dispatchKeyEvent(KeyEvent event);
    }

    private BeaconSystemClicks() {
    }

    /** Stands in front of the window's screen or dialog, to see each key before and after it. */
    static void quiet(Window window) {
        Window.Callback inner = window.getCallback();
        if (inner == null) {
            return;
        }
        window.setCallback((Window.Callback) Proxy.newProxyInstance(BeaconSystemClicks.class.getClassLoader(),
                new Class<?>[]{Window.Callback.class}, (proxy, method, args) -> {
                    try {
                        if (!"dispatchKeyEvent".equals(method.getName())) {
                            return method.invoke(inner, args);
                        }
                        return dispatch(window.getDecorView(), (KeyEvent) args[0], inner::dispatchKeyEvent);
                    } catch (InvocationTargetException e) {
                        throw e.getCause();
                    }
                }));
    }

    /** For a pop-up, which has no window callback: its root view passes each key through here. */
    public static boolean dispatch(View root, KeyEvent event, KeyHandler inner) {
        if (event == null || !BeaconSounds.isOn()) {
            return inner.dispatchKeyEvent(event);
        }
        View focused = root.findFocus();
        boolean clicks = focused != null && focused.isSoundEffectsEnabled();
        if (clicks) {
            focused.setSoundEffectsEnabled(false);
        }
        try {
            if (inner.dispatchKeyEvent(event)) {
                return true;
            }
        } finally {
            if (clicks) {
                focused.setSoundEffectsEnabled(true);
            }
        }
        return move(root, event);
    }

    /** The move Android makes for an arrow or Tab key nobody used (ViewRootImpl.performFocusNavigation). */
    private static boolean move(View root, KeyEvent event) {
        int direction = direction(event);
        View from = direction == 0 ? null : root.findFocus();
        if (from == null) {
            return false; // nothing selected yet: Android picks the first view, without a click
        }
        View to = from.focusSearch(direction);
        if (to != null && to != from) {
            Rect rect = new Rect();
            from.getFocusedRect(rect);
            if (root instanceof ViewGroup) {
                ((ViewGroup) root).offsetDescendantRectToMyCoords(from, rect);
                ((ViewGroup) root).offsetRectIntoDescendantCoords(to, rect);
            }
            if (to.requestFocus(direction, rect)) {
                return true;
            }
        }
        root.dispatchUnhandledMove(from, direction);
        return true; // or Android would search, and move, a second time
    }

    private static int direction(KeyEvent event) {
        if (event.getAction() != KeyEvent.ACTION_DOWN) {
            return 0;
        }
        if (event.getKeyCode() == KeyEvent.KEYCODE_TAB && event.hasModifiers(KeyEvent.META_SHIFT_ON)) {
            return View.FOCUS_BACKWARD;
        }
        if (!event.hasNoModifiers()) {
            return 0;
        }
        switch (event.getKeyCode()) {
            case KeyEvent.KEYCODE_DPAD_LEFT:
                return View.FOCUS_LEFT;
            case KeyEvent.KEYCODE_DPAD_RIGHT:
                return View.FOCUS_RIGHT;
            case KeyEvent.KEYCODE_DPAD_UP:
                return View.FOCUS_UP;
            case KeyEvent.KEYCODE_DPAD_DOWN:
                return View.FOCUS_DOWN;
            case KeyEvent.KEYCODE_TAB:
                return View.FOCUS_FORWARD;
            default:
                return 0;
        }
    }
}
