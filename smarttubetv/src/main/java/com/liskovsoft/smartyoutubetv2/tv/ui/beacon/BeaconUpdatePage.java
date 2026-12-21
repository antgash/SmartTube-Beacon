package com.liskovsoft.smartyoutubetv2.tv.ui.beacon;

import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.ContextThemeWrapper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.core.graphics.drawable.DrawableCompat;

import com.liskovsoft.sharedutils.helpers.AppInfoHelpers;
import com.liskovsoft.smartyoutubetv2.common.app.models.errors.AppUpdateError;
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData;
import com.liskovsoft.smartyoutubetv2.tv.R;

import java.util.List;

/**
 * beacon: page behind the side-menu Update item (Anthony picked mockup A, project files
 * smarttube-update/A-update-card): a themed card with the download icon in rings, "Update ready",
 * the new and current versions, the changelog as a short list, and Install update / Later.
 */
public class BeaconUpdatePage extends FrameLayout {
    private static final int MAX_CHANGES = 6;
    private final AppUpdateError mData;
    private TextView mInstall;

    public BeaconUpdatePage(Context context, AppUpdateError data) {
        super(context);
        mData = data;
        build();
    }

    /** The button that takes focus when the page is focused from the side menu. */
    public View getFocusTarget() {
        return mInstall;
    }

    private void build() {
        Context c = getContext();
        Context themed = c;
        try {
            MainUIData.ColorScheme scheme = MainUIData.instance(c).getColorScheme();
            if (scheme != null && scheme.browseThemeResId > 0) {
                themed = new ContextThemeWrapper(c, scheme.browseThemeResId);
            }
        } catch (Exception e) {
            // keep the activity theme
        }
        TypedArray a = themed.obtainStyledAttributes(new int[] {R.attr.beaconMenuPanel, R.attr.beaconRailPill});
        int panelColor = a.getColor(0, 0xFF282C33);
        int pillColor = a.getColor(1, 0xFF4B505B);
        a.recycle();

        LinearLayout card = new LinearLayout(c);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        GradientDrawable cardBg = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[] {panelColor, blend(panelColor, 0xFF000000, 0.45f)});
        cardBg.setCornerRadius(dp(18));
        card.setBackground(cardBg);
        card.setPadding(dp(32), dp(26), dp(32), dp(26));
        addView(card, new LayoutParams(dp(620), ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));

        // left: download icon in fading rings
        FrameLayout rings = new FrameLayout(c);
        int[] sizes = {150, 120, 94};
        int[] alphas = {0x12, 0x1F, 0x33};
        for (int i = 0; i < sizes.length; i++) {
            View ring = new View(c);
            GradientDrawable r = new GradientDrawable();
            r.setShape(GradientDrawable.OVAL);
            r.setStroke(dp(1.5f), Color.argb(alphas[i], 255, 255, 255));
            ring.setBackground(r);
            rings.addView(ring, new LayoutParams(dp(sizes[i]), dp(sizes[i]), Gravity.CENTER));
        }
        FrameLayout disc = new FrameLayout(c);
        GradientDrawable discBg = new GradientDrawable();
        discBg.setShape(GradientDrawable.OVAL);
        discBg.setColor(pillColor);
        disc.setBackground(discBg);
        ImageView arrow = new ImageView(c);
        arrow.setImageDrawable(tinted(c, R.drawable.beacon_mi_download, Color.WHITE));
        disc.addView(arrow, new LayoutParams(dp(40), dp(40), Gravity.CENTER));
        rings.addView(disc, new LayoutParams(dp(75), dp(75), Gravity.CENTER));
        card.addView(rings, new LinearLayout.LayoutParams(dp(150), dp(150)));

        // right: text, changes, buttons
        LinearLayout right = new LinearLayout(c);
        right.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams rightLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        rightLp.setMarginStart(dp(32));
        card.addView(right, rightLp);

        TextView ready = text(c, c.getString(R.string.beacon_update_ready), 10, true, 0xFFA3A8B3);
        if (android.os.Build.VERSION.SDK_INT >= 21) {
            ready.setLetterSpacing(0.1f);
        }
        right.addView(ready);
        String version = mData.getVersionName() != null ? mData.getVersionName() : "";
        TextView title = text(c, c.getString(R.string.beacon_update_title, version), 21, true, Color.WHITE);
        title.setPadding(0, dp(4), 0, 0);
        right.addView(title);
        String current = null;
        try {
            current = AppInfoHelpers.getAppVersionName(c);
        } catch (RuntimeException e) {
            // no current version line
        }
        if (!TextUtils.isEmpty(current)) {
            TextView have = text(c, c.getString(R.string.beacon_update_current, current), 11, false, 0xFFA3A8B3);
            have.setPadding(0, dp(4), 0, dp(4));
            right.addView(have);
        }

        List<String> changes = mData.getChangelog();
        if (changes != null) {
            int shown = 0;
            for (String change : changes) {
                if (TextUtils.isEmpty(change)) {
                    continue;
                }
                if (shown == MAX_CHANGES) {
                    break;
                }
                right.addView(changeRow(c, change.trim()));
                shown++;
            }
            int rest = countNonEmpty(changes) - shown;
            if (rest > 0) {
                TextView more = text(c, c.getString(R.string.beacon_update_more, rest), 11, false, 0xFFA3A8B3);
                more.setPadding(dp(30), dp(6), 0, 0);
                right.addView(more);
            }
        }

        LinearLayout buttons = new LinearLayout(c);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        buttons.setPadding(0, dp(18), 0, 0);
        mInstall = button(c, c.getString(R.string.beacon_update_install), R.drawable.beacon_mi_download);
        mInstall.setOnClickListener(v -> mData.onAction());
        buttons.addView(mInstall);
        TextView later = button(c, c.getString(R.string.beacon_update_later), R.drawable.beacon_ic_history);
        later.setOnClickListener(v -> mData.onLater());
        LinearLayout.LayoutParams laterLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(30));
        laterLp.setMarginStart(dp(8));
        buttons.addView(later, laterLp);
        right.addView(buttons);
    }

    private View changeRow(Context c, String change) {
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(7), 0, 0);
        FrameLayout dot = new FrameLayout(c);
        GradientDrawable dotBg = new GradientDrawable();
        dotBg.setShape(GradientDrawable.OVAL);
        dotBg.setColor(0x1AFFFFFF);
        dot.setBackground(dotBg);
        ImageView icon = new ImageView(c);
        icon.setImageDrawable(tinted(c, R.drawable.beacon_mi_check_circle, Color.WHITE));
        dot.addView(icon, new LayoutParams(dp(12), dp(12), Gravity.CENTER));
        row.addView(dot, new LinearLayout.LayoutParams(dp(20), dp(20)));
        String clean = change.replaceFirst("^[-•*]\\s*", "");
        TextView t = text(c, clean, 12, false, 0xFFE4E6EA);
        t.setMaxLines(2);
        t.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMarginStart(dp(10));
        row.addView(t, lp);
        return row;
    }

    /** Focused: white pill with dark text and icon; rest: faint pill with white text. */
    private TextView button(Context c, String label, int iconRes) {
        TextView b = text(c, label, 12, true, Color.WHITE);
        b.setGravity(Gravity.CENTER_VERTICAL);
        b.setPadding(dp(13), 0, dp(17), 0);
        b.setFocusable(true);
        b.setClickable(true);
        GradientDrawable on = new GradientDrawable();
        on.setColor(0xFFF1F1F1);
        on.setCornerRadius(dp(15));
        on.setStroke(dp(2), 0x40FFFFFF);
        GradientDrawable off = new GradientDrawable();
        off.setColor(0x1AFFFFFF);
        off.setCornerRadius(dp(15));
        StateListDrawable bg = new StateListDrawable();
        bg.addState(new int[] {android.R.attr.state_focused}, on);
        bg.addState(new int[] {}, off);
        b.setBackground(bg);
        b.setTextColor(new android.content.res.ColorStateList(
                new int[][] {new int[] {android.R.attr.state_focused}, new int[] {}},
                new int[] {0xFF111111, Color.WHITE}));
        Drawable icon = ContextCompat.getDrawable(c, iconRes);
        if (icon != null) {
            icon = DrawableCompat.wrap(icon.mutate());
            DrawableCompat.setTintList(icon, b.getTextColors());
            icon.setBounds(0, 0, dp(14), dp(14));
            b.setCompoundDrawablesRelative(icon, null, null, null);
            b.setCompoundDrawablePadding(dp(8));
        }
        b.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(30)));
        return b;
    }

    private static int countNonEmpty(List<String> list) {
        int n = 0;
        for (String s : list) {
            if (!TextUtils.isEmpty(s)) {
                n++;
            }
        }
        return n;
    }

    private Drawable tinted(Context c, int res, int color) {
        Drawable d = ContextCompat.getDrawable(c, res);
        if (d == null) {
            return null;
        }
        d = DrawableCompat.wrap(d.mutate());
        DrawableCompat.setTint(d, color);
        return d;
    }

    private TextView text(Context c, String s, int sp, boolean bold, int color) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        t.setTypeface(Typeface.create(bold ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL));
        return t;
    }

    private static int blend(int from, int to, float k) {
        return Color.rgb(Math.round(Color.red(from) + (Color.red(to) - Color.red(from)) * k),
                Math.round(Color.green(from) + (Color.green(to) - Color.green(from)) * k),
                Math.round(Color.blue(from) + (Color.blue(to) - Color.blue(from)) * k));
    }

    private int dp(float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()));
    }
}
