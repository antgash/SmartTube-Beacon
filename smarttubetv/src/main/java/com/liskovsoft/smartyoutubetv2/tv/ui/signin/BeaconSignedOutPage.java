package com.liskovsoft.smartyoutubetv2.tv.ui.signin;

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
import android.widget.ProgressBar;
import android.widget.TextView;

import com.bumptech.glide.Glide;
import com.liskovsoft.sharedutils.rx.RxHelper;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.YTSignInPresenter;
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData;
import com.liskovsoft.smartyoutubetv2.common.utils.Utils;
import com.liskovsoft.smartyoutubetv2.tv.R;

import io.reactivex.disposables.Disposable;

/**
 * beacon: the page shown on Home (and other sign-in-only sections) when no account is signed in.
 * Anthony picked mockup B (project files smarttube-signed-out/B-sign-in-here): one card with the
 * steps, the code and a QR code, so signing in happens right on the page. The code is fetched as
 * soon as the page shows; when the phone finishes, the new account is picked and Home loads.
 */
public class BeaconSignedOutPage extends FrameLayout {
    private final Context mThemed;
    private ImageView mQr;
    private TextView mCode;
    private TextView mStep1;
    private TextView mStatus;
    private ProgressBar mSpinner;
    private View mNewCode;
    private Disposable mAction;

    private final String mSectionTitle;

    public BeaconSignedOutPage(Context context, String sectionTitle) {
        super(context);
        mSectionTitle = sectionTitle;
        Context themed = context;
        try {
            MainUIData.ColorScheme scheme = MainUIData.instance(context).getColorScheme();
            if (scheme != null && scheme.browseThemeResId > 0) {
                themed = new ContextThemeWrapper(context, scheme.browseThemeResId);
            }
        } catch (Exception e) {
            // keep the activity theme
        }
        mThemed = themed;
        build();
    }

    private void build() {
        Context c = getContext();
        TypedArray a = mThemed.obtainStyledAttributes(new int[] {R.attr.beaconMenuPanel, R.attr.beaconRailPill});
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
        card.setPadding(dp(34), dp(28), dp(30), dp(28));
        LayoutParams cardLp = new LayoutParams(dp(670), ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER);
        addView(card, cardLp);

        // left: heading, steps, code, button
        LinearLayout left = new LinearLayout(c);
        left.setOrientation(LinearLayout.VERTICAL);
        card.addView(left, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        GradientDrawable disc = new GradientDrawable();
        disc.setShape(GradientDrawable.OVAL);
        disc.setColor(pillColor);
        Drawable icon = androidx.core.content.ContextCompat.getDrawable(c, R.drawable.beacon_ic_guest);
        FrameLayout personBox = new FrameLayout(c);
        personBox.setBackground(disc);
        if (icon != null) {
            ImageView iv = new ImageView(c);
            Drawable d = androidx.core.graphics.drawable.DrawableCompat.wrap(icon.mutate());
            androidx.core.graphics.drawable.DrawableCompat.setTint(d, Color.WHITE);
            iv.setImageDrawable(d);
            personBox.addView(iv, new LayoutParams(dp(22), dp(22), Gravity.CENTER));
        }
        left.addView(personBox, new LinearLayout.LayoutParams(dp(40), dp(40)));

        TextView title = text(c, !TextUtils.isEmpty(mSectionTitle)
                ? c.getString(R.string.beacon_signed_out_title, mSectionTitle)
                : c.getString(R.string.beacon_signed_out_title_plain), 20, true, Color.WHITE);
        title.setPadding(0, dp(12), 0, 0);
        left.addView(title);
        TextView sub = text(c, c.getString(R.string.beacon_signed_out_subtitle), 12, false, 0xFFB4BCCB);
        sub.setPadding(0, dp(3), 0, dp(16));
        left.addView(sub);

        mStep1 = step(c, left, "1", c.getString(R.string.beacon_signed_out_step1, "yt.be/activate"), pillColor);
        step(c, left, "2", c.getString(R.string.beacon_signed_out_step2), pillColor);
        mCode = text(c, "", 26, true, Color.WHITE);
        mCode.setTypeface(Typeface.create("monospace", Typeface.BOLD));
        if (android.os.Build.VERSION.SDK_INT >= 21) {
            mCode.setLetterSpacing(0.12f);
        }
        mCode.setPadding(dp(32), 0, 0, dp(10));
        left.addView(mCode);
        step(c, left, "3", c.getString(R.string.beacon_signed_out_step3), pillColor);

        LinearLayout bottom = new LinearLayout(c);
        bottom.setOrientation(LinearLayout.HORIZONTAL);
        bottom.setGravity(Gravity.CENTER_VERTICAL);
        bottom.setPadding(0, dp(8), 0, 0);
        mNewCode = button(c, c.getString(R.string.beacon_signin_new_code), pillColor);
        mNewCode.setOnClickListener(v -> start());
        bottom.addView(mNewCode);
        mSpinner = new ProgressBar(c);
        LinearLayout.LayoutParams spinLp = new LinearLayout.LayoutParams(dp(14), dp(14));
        spinLp.setMarginStart(dp(14));
        bottom.addView(mSpinner, spinLp);
        mStatus = text(c, c.getString(R.string.beacon_signin_loading), 11, false, 0xFFC9D1E0);
        mStatus.setPadding(dp(8), 0, 0, 0);
        bottom.addView(mStatus, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        left.addView(bottom);

        // right: white QR card
        FrameLayout qrBox = new FrameLayout(c);
        GradientDrawable qrBg = new GradientDrawable();
        qrBg.setColor(Color.WHITE);
        qrBg.setCornerRadius(dp(14));
        qrBox.setBackground(qrBg);
        qrBox.setPadding(dp(12), dp(12), dp(12), dp(12));
        mQr = new ImageView(c);
        mQr.setScaleType(ImageView.ScaleType.FIT_CENTER);
        qrBox.addView(mQr, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        LinearLayout.LayoutParams qrLp = new LinearLayout.LayoutParams(dp(180), dp(180));
        qrLp.setMarginStart(dp(28));
        card.addView(qrBox, qrLp);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        start();
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        RxHelper.disposeActions(mAction);
        mAction = null;
    }

    /** The button that takes focus when the page is focused from the side menu. */
    public View getFocusTarget() {
        return mNewCode;
    }

    private void start() {
        RxHelper.disposeActions(mAction);
        mCode.setText("");
        mQr.setImageDrawable(null);
        setStatus(getContext().getString(R.string.beacon_signin_loading), true);
        mAction = YTSignInPresenter.instance(getContext()).beaconSignInOnPage(new YTSignInPresenter.BeaconCodeListener() {
            @Override
            public void onCode(String userCode, String signInUrl, String qrUrl) {
                post(() -> showCode(userCode, signInUrl, qrUrl));
            }

            @Override
            public void onError(String message) {
                post(() -> setStatus(message, false));
            }
        });
    }

    private void showCode(String userCode, String signInUrl, String qrUrl) {
        if (!isAttachedToWindow()) {
            return;
        }
        mCode.setText(userCode);
        if (!TextUtils.isEmpty(signInUrl)) {
            mStep1.setText(getContext().getString(R.string.beacon_signed_out_step1, signInUrl.replaceFirst("^https?://", "")));
        }
        try {
            Glide.with(getContext())
                    .load(Utils.toQrCodeLink(qrUrl != null ? qrUrl : signInUrl))
                    .placeholder(R.drawable.activate_account_qrcode)
                    .error(R.drawable.activate_account_qrcode)
                    .into(mQr);
        } catch (RuntimeException e) {
            mQr.setImageResource(R.drawable.activate_account_qrcode);
        }
        setStatus(getContext().getString(R.string.beacon_signin_waiting), true);
    }

    private void setStatus(String text, boolean spinning) {
        mStatus.setText(text);
        mSpinner.setVisibility(spinning ? View.VISIBLE : View.GONE);
    }

    private TextView step(Context c, LinearLayout parent, String number, String title, int pillColor) {
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, 0, 0, dp(10));
        TextView num = text(c, number, 11, true, Color.WHITE);
        num.setGravity(Gravity.CENTER);
        GradientDrawable disc = new GradientDrawable();
        disc.setShape(GradientDrawable.OVAL);
        disc.setColor(pillColor);
        num.setBackground(disc);
        row.addView(num, new LinearLayout.LayoutParams(dp(22), dp(22)));
        TextView main = text(c, title, 14, false, Color.WHITE);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMarginStart(dp(10));
        row.addView(main, lp);
        parent.addView(row);
        return main;
    }

    /** Focused: white pill with dark text; rest: the theme's pill. */
    private TextView button(Context c, String label, int pillColor) {
        TextView b = text(c, label, 12, true, Color.WHITE);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(18), 0, dp(18), 0);
        b.setFocusable(true);
        b.setClickable(true);
        GradientDrawable on = new GradientDrawable();
        on.setColor(0xFFF1F1F1);
        on.setCornerRadius(dp(16));
        GradientDrawable off = new GradientDrawable();
        off.setColor(pillColor);
        off.setCornerRadius(dp(16));
        StateListDrawable bg = new StateListDrawable();
        bg.addState(new int[] {android.R.attr.state_focused}, on);
        bg.addState(new int[] {}, off);
        b.setBackground(bg);
        b.setTextColor(new android.content.res.ColorStateList(
                new int[][] {new int[] {android.R.attr.state_focused}, new int[] {}},
                new int[] {0xFF111111, Color.WHITE}));
        b.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(32)));
        return b;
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
