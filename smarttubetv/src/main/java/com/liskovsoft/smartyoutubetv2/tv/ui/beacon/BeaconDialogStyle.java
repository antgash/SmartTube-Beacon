package com.liskovsoft.smartyoutubetv2.tv.ui.beacon;

import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Build;
import android.util.TypedValue;
import android.view.ContextThemeWrapper;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.widget.TextView;

import androidx.leanback.widget.VerticalGridView;

import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData;
import com.liskovsoft.smartyoutubetv2.tv.R;

/**
 * beacon: gives SmartTube's right-side settings panels (Settings, and every list/radio/checkbox
 * dialog that slides in from the right) the look of the long-press sheet ({@link BeaconMenuActivity}):
 * a floating rounded panel in the theme's colour fading to black, a smaller bold heading, and rows
 * that light up as a rounded pill in the theme's side-menu colour instead of a grey bar.
 * Transparent dialogs over the player keep their own look (callers skip them).
 */
public final class BeaconDialogStyle {
    private BeaconDialogStyle() {
    }

    public static void apply(View root) {
        if (root == null || Build.VERSION.SDK_INT < 21) {
            return;
        }
        Context context = root.getContext();
        int[] colors = colors(context);
        int panelColor = colors[0];
        int pill = colors[1];

        View frame = root.findViewById(R.id.main_frame);
        if (frame == null) {
            frame = root;
        }
        GradientDrawable panel = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[] {panelColor, blend(panelColor, 0xFF000000, 0.55f)});
        panel.setCornerRadius(dp(context, 16));
        frame.setBackground(panel);
        frame.setClipToOutline(true);
        frame.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
        ViewGroup.LayoutParams lp = frame.getLayoutParams();
        int margin = dp(context, 12);
        if (lp instanceof ViewGroup.MarginLayoutParams) {
            ((ViewGroup.MarginLayoutParams) lp).setMargins(margin, margin, margin, margin);
            frame.setLayoutParams(lp);
        }

        View titleBox = root.findViewById(R.id.decor_title_container);
        if (titleBox != null) {
            titleBox.setBackground(new ColorDrawable(Color.TRANSPARENT));
            titleBox.setElevation(0);
        }
        View title = root.findViewById(R.id.decor_title);
        if (title instanceof TextView) {
            TextView t = (TextView) title;
            t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
            t.setTextColor(Color.WHITE);
            ViewGroup.LayoutParams tlp = t.getLayoutParams();
            if (tlp instanceof ViewGroup.MarginLayoutParams) {
                ((ViewGroup.MarginLayoutParams) tlp).setMarginStart(dp(context, 20));
                ((ViewGroup.MarginLayoutParams) tlp).leftMargin = dp(context, 20);
                tlp.height = ViewGroup.LayoutParams.WRAP_CONTENT;
                t.setLayoutParams(tlp);
            }
            t.setPadding(0, dp(context, 6), 0, dp(context, 6));
        }

        View list = root.findViewById(R.id.list);
        if (!(list instanceof VerticalGridView)) {
            list = root.findViewById(android.R.id.list);
        }
        if (list instanceof VerticalGridView) {
            VerticalGridView grid = (VerticalGridView) list;
            grid.setPadding(grid.getPaddingLeft(), dp(context, 2), grid.getPaddingRight(), dp(context, 12));
            grid.setClipToPadding(false);
            grid.setOnChildLaidOutListener((parent, view, position, id) -> styleRow(view, pill));
            for (int i = 0; i < grid.getChildCount(); i++) {
                styleRow(grid.getChildAt(i), pill);
            }
        }
    }

    private static void styleRow(View row, int pill) {
        if (row == null || Boolean.TRUE.equals(row.getTag(R.id.decor_title))) {
            return;
        }
        row.setTag(R.id.decor_title, Boolean.TRUE);
        Context context = row.getContext();
        int inset = dp(context, 8);
        GradientDrawable on = new GradientDrawable();
        on.setColor(pill);
        on.setCornerRadius(dp(context, 10));
        StateListDrawable bg = new StateListDrawable();
        bg.addState(new int[] {android.R.attr.state_focused}, new InsetDrawable(on, inset, dp(context, 1), inset, dp(context, 1)));
        bg.addState(new int[] {}, new ColorDrawable(Color.TRANSPARENT));
        row.setBackground(bg);

        TextView title = row.findViewById(android.R.id.title);
        if (title != null) {
            title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            title.setTextColor(Color.WHITE);
        }
        TextView summary = row.findViewById(android.R.id.summary);
        if (summary != null) {
            summary.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
            summary.setTextColor(0xFFB4BCCB);
        }
    }

    /** [panel, pill] from the current colour scheme's browse theme. */
    private static int[] colors(Context base) {
        Context themed = base;
        try {
            MainUIData.ColorScheme scheme = MainUIData.instance(base).getColorScheme();
            if (scheme != null && scheme.browseThemeResId > 0) {
                themed = new ContextThemeWrapper(base, scheme.browseThemeResId);
            }
        } catch (Exception e) {
            // keep the base theme
        }
        TypedArray a = themed.obtainStyledAttributes(new int[] {R.attr.beaconMenuPanel, R.attr.beaconRailPill});
        int panel = a.getColor(0, 0xFF282C33);
        int pill = a.getColor(1, 0xFF4B505B);
        a.recycle();
        return new int[] {panel, pill};
    }

    private static int blend(int from, int to, float k) {
        return Color.rgb(Math.round(Color.red(from) + (Color.red(to) - Color.red(from)) * k),
                Math.round(Color.green(from) + (Color.green(to) - Color.green(from)) * k),
                Math.round(Color.blue(from) + (Color.blue(to) - Color.blue(from)) * k));
    }

    private static int dp(Context context, float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, context.getResources().getDisplayMetrics()));
    }

    /**
     * The stock settings container (AppDialogFragment's own view) draws a slab with a shadow behind
     * the panel: clear it so the page shows around the floating panel.
     */
    public static void applyContainer(View settingsRoot) {
        if (settingsRoot == null || Build.VERSION.SDK_INT < 21) {
            return;
        }
        View container = settingsRoot.findViewById(R.id.settings_preference_fragment_container);
        if (container != null) {
            container.setBackground(null);
            container.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
            container.setElevation(0);
        }
    }
}
