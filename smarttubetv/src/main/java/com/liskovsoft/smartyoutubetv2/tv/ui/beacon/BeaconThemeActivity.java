package com.liskovsoft.smartyoutubetv2.tv.ui.beacon;

import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.liskovsoft.smartyoutubetv2.common.misc.MotherActivity;
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData;
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData.ColorScheme;
import com.liskovsoft.smartyoutubetv2.common.utils.Utils;
import com.liskovsoft.smartyoutubetv2.tv.R;

import java.util.List;

/**
 * beacon: Color scheme picker (Anthony picked mockup D, project files smarttube-theme-picker/).
 * A right-side panel the size of SmartTube's settings dialog: a live preview of the focused theme,
 * its name, a row of colour circles and a footer note that the app restarts. OK applies the theme and relaunches the app so every
 * screen picks it up (no manual restart). Back closes with nothing changed.
 */
public class BeaconThemeActivity extends MotherActivity {
    private static final int MUTED = 0xFFB4BCCB;

    private List<ColorScheme> mSchemes;
    private ColorScheme mCurrent;
    private Preview mPreview;
    private TextView mName;
    private boolean mApplying;

    @Override
    protected void initTheme() {
        int settingsThemeResId = MainUIData.instance(this).getColorScheme().settingsThemeResId;
        if (settingsThemeResId > 0) {
            setTheme(settingsThemeResId);
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        MainUIData data = MainUIData.instance(this);
        mSchemes = data.getColorSchemes();
        mCurrent = data.getColorScheme();

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.TRANSPARENT);
        root.setOnClickListener(v -> finish());

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        // same floating panel as the settings dialogs (BeaconDialogStyle): theme colour fading to black
        int[] colors = BeaconDialogStyle.colors(this);
        GradientDrawable panelBg = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[] {colors[0], BeaconDialogStyle.blend(colors[0], 0xFF000000, 0.55f)});
        panelBg.setCornerRadius(dp(16));
        panel.setBackground(panelBg);
        if (android.os.Build.VERSION.SDK_INT >= 21) {
            panel.setClipToOutline(true);
            panel.setOutlineProvider(android.view.ViewOutlineProvider.BACKGROUND);
        }
        panel.setClickable(true);
        FrameLayout.LayoutParams panelLp = new FrameLayout.LayoutParams(dp(336), ViewGroup.LayoutParams.MATCH_PARENT, Gravity.END);
        panelLp.setMargins(dp(12), dp(12), dp(12), dp(12));
        root.addView(panel, panelLp);

        TextView header = new TextView(this);
        header.setText(com.liskovsoft.smartyoutubetv2.common.R.string.color_scheme);
        header.setTextColor(Color.WHITE);
        header.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        header.setTypeface(Typeface.DEFAULT_BOLD);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(20), dp(18), dp(20), dp(6));
        panel.addView(header, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        mPreview = new Preview(this);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(dp(296), dp(166));
        plp.setMargins(dp(20), dp(12), dp(20), dp(12));
        panel.addView(mPreview, plp);

        mName = new TextView(this);
        mName.setTextColor(Color.WHITE);
        mName.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        mName.setTypeface(Typeface.DEFAULT_BOLD);
        mName.setPadding(dp(20), 0, dp(20), 0);
        panel.addView(mName);

        TextView sub = new TextView(this);
        sub.setText(R.string.beacon_theme_applies_to);
        sub.setTextColor(MUTED);
        sub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        sub.setPadding(dp(20), dp(3), dp(20), dp(18));
        panel.addView(sub);

        LinearLayout dots = new LinearLayout(this);
        dots.setOrientation(LinearLayout.HORIZONTAL);
        dots.setPadding(dp(14), 0, dp(14), 0);
        panel.addView(dots, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        View focus = null;
        for (int i = 0; i < mSchemes.size(); i++) {
            ColorScheme scheme = mSchemes.get(i);
            View item = createDot(scheme, i);
            dots.addView(item, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            if (scheme.equals(mCurrent)) {
                focus = item;
            }
        }

        // footer note (Anthony picked mockup N2): picking a colour relaunches the app
        panel.addView(new View(this), new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        View divider = new View(this);
        divider.setBackgroundColor(0x14FFFFFF);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1));
        dlp.setMargins(dp(20), 0, dp(20), 0);
        panel.addView(divider, dlp);
        LinearLayout footer = new LinearLayout(this);
        footer.setOrientation(LinearLayout.HORIZONTAL);
        footer.setGravity(Gravity.CENTER_VERTICAL);
        footer.setPadding(dp(20), dp(13), dp(20), dp(15));
        android.widget.ImageView restartIcon = new android.widget.ImageView(this);
        restartIcon.setImageResource(R.drawable.beacon_ic_restart);
        restartIcon.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
        footer.addView(restartIcon, new LinearLayout.LayoutParams(dp(13), dp(13)));
        TextView note = new TextView(this);
        note.setText(R.string.beacon_theme_restart_note);
        note.setTextColor(0xFFC9CBD1);
        note.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        nlp.leftMargin = dp(7);
        footer.addView(note, nlp);
        panel.addView(footer, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // keep D-pad inside the row
        if (dots.getChildCount() > 0) {
            dots.getChildAt(0).setNextFocusLeftId(dots.getChildAt(0).getId());
            View last = dots.getChildAt(dots.getChildCount() - 1);
            last.setNextFocusRightId(last.getId());
        }

        setContentView(root);

        showScheme(mCurrent != null ? mCurrent : mSchemes.get(0));
        View first = focus != null ? focus : dots.getChildAt(0);
        if (first != null) {
            first.post(first::requestFocus);
        }
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        int code = event.getKeyCode();
        if (code == KeyEvent.KEYCODE_DPAD_UP || code == KeyEvent.KEYCODE_DPAD_DOWN) {
            return true; // only one row to move along
        }
        return super.dispatchKeyEvent(event);
    }

    private View createDot(ColorScheme scheme, int index) {
        Colors c = Colors.of(this, scheme);

        LinearLayout item = new LinearLayout(this);
        item.setId(View.generateViewId());
        item.setOrientation(LinearLayout.VERTICAL);
        item.setGravity(Gravity.CENTER_HORIZONTAL);
        item.setFocusable(true);
        item.setClickable(true);

        FrameLayout ringBox = new FrameLayout(this);
        int ring = dp(46);
        View circle = new View(this);
        GradientDrawable disc = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[] {c.pill, c.glow, 0xFF000000});
        disc.setShape(GradientDrawable.OVAL);
        disc.setStroke(dp(1), 0x38FFFFFF);
        circle.setBackground(disc);
        ringBox.addView(circle, new FrameLayout.LayoutParams(dp(36), dp(36), Gravity.CENTER));

        GradientDrawable focusRing = new GradientDrawable();
        focusRing.setShape(GradientDrawable.OVAL);
        focusRing.setColor(Color.TRANSPARENT);
        focusRing.setStroke(dp(2.5f), Color.WHITE);
        View ringView = new View(this);
        ringView.setBackground(focusRing);
        ringView.setVisibility(View.INVISIBLE);
        ringBox.addView(ringView, new FrameLayout.LayoutParams(ring, ring, Gravity.CENTER));
        item.addView(ringBox, new LinearLayout.LayoutParams(ring, ring));

        // small dot under the scheme that's in use now
        View current = new View(this);
        GradientDrawable mark = new GradientDrawable();
        mark.setShape(GradientDrawable.OVAL);
        mark.setColor(Color.WHITE);
        current.setBackground(mark);
        current.setVisibility(scheme.equals(mCurrent) ? View.VISIBLE : View.INVISIBLE);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(dp(5), dp(5));
        clp.topMargin = dp(4);
        item.addView(current, clp);

        TextView label = new TextView(this);
        label.setText(scheme.nameResId);
        label.setTextColor(MUTED);
        label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
        label.setGravity(Gravity.CENTER_HORIZONTAL);
        label.setMaxLines(2);
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        llp.topMargin = dp(3);
        item.addView(label, llp);

        item.setOnFocusChangeListener((v, hasFocus) -> {
            ringView.setVisibility(hasFocus ? View.VISIBLE : View.INVISIBLE);
            label.setTextColor(hasFocus ? Color.WHITE : MUTED);
            label.setTypeface(hasFocus ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
            if (hasFocus) {
                showScheme(scheme);
            }
        });
        item.setOnClickListener(v -> apply(scheme));
        return item;
    }

    private void showScheme(ColorScheme scheme) {
        mPreview.setColors(Colors.of(this, scheme));
        mName.setText(scheme.nameResId);
    }

    private void apply(ColorScheme scheme) {
        if (mApplying) {
            return;
        }
        if (scheme.equals(mCurrent)) {
            finish();
            return;
        }
        mApplying = true;
        MainUIData.instance(this).setColorScheme(scheme);
        // themes are read when screens are created: relaunch so everything uses the new one
        Utils.restartTheApp(getApplicationContext());
    }

    private int dp(float value) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, getResources().getDisplayMetrics()));
    }

    /** Colours of one scheme, read from its browse theme. */
    private static final class Colors {
        Drawable background;
        int pill;
        int glow;
        int card;

        static Colors of(Context context, ColorScheme scheme) {
            Context themed = new android.view.ContextThemeWrapper(context, scheme.browseThemeResId);
            TypedArray a = themed.obtainStyledAttributes(new int[] {
                    android.R.attr.windowBackground, R.attr.beaconRailPill, R.attr.beaconMenuPanel, R.attr.cardDefaultBackground});
            Colors c = new Colors();
            Drawable bg = null;
            try {
                bg = a.getDrawable(0);
            } catch (RuntimeException e) {
                // fall through to a plain colour
            }
            c.pill = a.getColor(1, 0xFF4B505B);
            c.glow = a.getColor(2, 0xFF282C33);
            c.card = a.getColor(3, 0xFF23262B);
            a.recycle();
            c.background = bg != null ? bg.mutate() : new ColorDrawable(c.glow);
            return c;
        }
    }

    /** Mini home screen in a scheme's colours: page background, top bar, side menu, cards. */
    private static final class Preview extends View {
        private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF mRect = new RectF();
        private Colors mColors;

        Preview(Context context) {
            super(context);
        }

        void setColors(Colors colors) {
            mColors = colors;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            if (mColors == null) {
                return;
            }
            float w = getWidth();
            float h = getHeight();
            float u = h / 100f;
            float radius = 7 * getResources().getDisplayMetrics().density;

            int save = canvas.save();
            android.graphics.Path clip = new android.graphics.Path();
            mRect.set(0, 0, w, h);
            clip.addRoundRect(mRect, radius, radius, android.graphics.Path.Direction.CW);
            canvas.clipPath(clip);

            mColors.background.setBounds(0, 0, (int) w, (int) h);
            mColors.background.draw(canvas);

            // top bar: avatar, mic, search
            float x = w * 0.03f;
            mPaint.setColor(0xFF6FD3F5);
            canvas.drawCircle(x + u * 5.5f, u * 13.5f, u * 5.5f, mPaint);
            mPaint.setColor(0x24FFFFFF);
            canvas.drawCircle(x + u * 19.5f, u * 13.5f, u * 4.5f, mPaint);
            mRect.set(x + u * 27, u * 9, x + u * 27 + w * 0.38f, u * 18);
            canvas.drawRoundRect(mRect, u * 4.5f, u * 4.5f, mPaint);

            // side menu: current section in the pill colour
            for (int k = 0; k < 5; k++) {
                mPaint.setColor(k == 0 ? mColors.pill : 0x47FFFFFF);
                canvas.drawCircle(w * 0.035f + u * 3.5f, u * (37.5f + k * 12), u * 3.5f, mPaint);
            }

            // cards: 3 x 2, thumbnail area a little lighter
            for (int j = 0; j < 2; j++) {
                for (int i = 0; i < 3; i++) {
                    float left = w * 0.17f + i * w * 0.27f;
                    float top = u * (36 + j * 34);
                    mRect.set(left, top, left + w * 0.24f, top + u * 26);
                    mPaint.setColor(mColors.card);
                    canvas.drawRoundRect(mRect, u * 2.5f, u * 2.5f, mPaint);
                    mRect.bottom = top + u * 26 * 0.62f;
                    mPaint.setColor(0x1AFFFFFF);
                    canvas.drawRoundRect(mRect, u * 2.5f, u * 2.5f, mPaint);
                }
            }

            canvas.restoreToCount(save);
        }
    }
}
