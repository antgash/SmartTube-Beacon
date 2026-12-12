package com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.playerglue.tweaks;

import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.util.TypedValue;

import com.liskovsoft.smartyoutubetv2.tv.R;

/**
 * beacon: player overlay colours that follow the chosen theme (attrs beaconPlayer* in each
 * App.Theme.Beacon.*.Player style). Read in code so a theme without them falls back to the
 * old neutral look instead of crashing.
 */
public final class BeaconPlayerTheme {
    public static final int DEF_PANEL = 0x6B12141A;
    public static final int DEF_CAPSULE = 0x1AFFFFFF;
    public static final int DEF_SOFT = 0x29FFFFFF;
    public static final int DEF_FOCUS = 0xFFFFFFFF;
    public static final int DEF_SCRIM = 0xFF080A0E;

    private BeaconPlayerTheme() {
    }

    public static int color(Context context, int attr, int def) {
        if (context == null) {
            return def;
        }
        TypedArray a = null;
        try {
            a = context.obtainStyledAttributes(new int[] {attr});
            return a.getColor(0, def);
        } catch (Exception e) {
            return def;
        } finally {
            if (a != null) {
                a.recycle();
            }
        }
    }

    public static int panel(Context c) {
        return color(c, R.attr.beaconPlayerPanel, DEF_PANEL);
    }

    public static int capsule(Context c) {
        return color(c, R.attr.beaconPlayerCapsule, DEF_CAPSULE);
    }

    public static int soft(Context c) {
        return color(c, R.attr.beaconPlayerSoft, DEF_SOFT);
    }

    public static int focus(Context c) {
        return color(c, R.attr.beaconPlayerFocus, DEF_FOCUS);
    }

    public static int scrim(Context c) {
        return color(c, R.attr.beaconPlayerScrim, DEF_SCRIM);
    }

    /** Light focus colour (the old white disc): icons and tooltip text go dark on it. */
    public static boolean isLight(int color) {
        double l = 0.2126 * Color.red(color) + 0.7152 * Color.green(color) + 0.0722 * Color.blue(color);
        return l > 186;
    }

    private static int dp(Context c, float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, c.getResources().getDisplayMetrics()));
    }

    private static int withAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | (alpha << 24);
    }

    public static Drawable panelDrawable(Context c) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setColor(panel(c));
        d.setCornerRadius(c.getResources().getDimension(R.dimen.beacon_player_panel_radius));
        d.setStroke(dp(c, 1), 0x14FFFFFF);
        return d;
    }

    public static Drawable topScrim(Context c) {
        int s = scrim(c);
        return new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[] {withAlpha(s, 0xD9), withAlpha(s, 0x80), withAlpha(s, 0x00)});
    }

    /** Focused button disc: theme focus colour (plus a faint light ring when themed). */
    public static Drawable focusSelector(Context c) {
        int focus = focus(c);
        GradientDrawable disc = new GradientDrawable();
        disc.setShape(GradientDrawable.OVAL);
        disc.setColor(focus);
        if (!isLight(focus)) {
            disc.setStroke(dp(c, 1.5f), 0x59FFFFFF);
        }
        StateListDrawable s = new StateListDrawable();
        s.addState(new int[] {android.R.attr.state_focused}, disc);
        s.addState(new int[] {}, new ColorDrawable(Color.TRANSPARENT));
        return s;
    }

    public static Drawable softDisc(Context c) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.OVAL);
        d.setColor(soft(c));
        return d;
    }

    public static Drawable tooltipBg(Context c) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setColor(focus(c));
        d.setCornerRadius(dp(c, 8));
        return d;
    }
}
