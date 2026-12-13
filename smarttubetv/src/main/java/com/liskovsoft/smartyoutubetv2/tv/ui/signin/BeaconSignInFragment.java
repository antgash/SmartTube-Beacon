package com.liskovsoft.smartyoutubetv2.tv.ui.signin;

import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.ContextThemeWrapper;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.SignInPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.views.SignInView;
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData;
import com.liskovsoft.smartyoutubetv2.common.utils.Utils;
import com.liskovsoft.smartyoutubetv2.tv.R;

/**
 * beacon: sign-in screen from the account mockups (project files smarttube-accounts/D-add-account):
 * one panel with the QR code on the left and three numbered steps on the right, the code in big
 * letters, a "waiting" line, and Get a new code / Cancel. Same presenter and flow as SmartTube's
 * GuidedStep sign-in ({@link SignInFragment}); only the screen is new. Colours follow the theme.
 */
public class BeaconSignInFragment extends Fragment implements SignInView {
    private SignInPresenter mSignInPresenter;
    private ImageView mQr;
    private TextView mCode;
    private TextView mStep1;
    private TextView mStatus;
    private ProgressBar mSpinner;
    private View mCancel;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mSignInPresenter = SignInPresenter.instance(getContext());
        mSignInPresenter.setView(this);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        Context base = inflater.getContext();
        Context ctx = base;
        try {
            MainUIData.ColorScheme scheme = MainUIData.instance(base).getColorScheme();
            if (scheme != null && scheme.browseThemeResId > 0) {
                ctx = new ContextThemeWrapper(base, scheme.browseThemeResId);
            }
        } catch (Exception e) {
            // keep the activity theme
        }

        TypedArray a = ctx.obtainStyledAttributes(new int[] {android.R.attr.windowBackground, R.attr.beaconMenuPanel, R.attr.beaconRailPill});
        Drawable page = a.getDrawable(0);
        int panelColor = a.getColor(1, 0xFF282C33);
        int pillColor = a.getColor(2, 0xFF4B505B);
        a.recycle();

        FrameLayout root = new FrameLayout(base);
        if (page != null) {
            root.setBackground(page);
        } else {
            root.setBackgroundColor(0xFF141518);
        }

        LinearLayout panel = new LinearLayout(base);
        panel.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable panelBg = new GradientDrawable();
        panelBg.setColor(panelColor);
        panelBg.setCornerRadius(dp(16));
        panel.setBackground(panelBg);
        panel.setPadding(dp(28), dp(24), dp(28), dp(22));
        root.addView(panel, new FrameLayout.LayoutParams(dp(640), ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));

        panel.addView(text(base, getString(R.string.beacon_signin_title), 20, true, Color.WHITE));
        TextView sub = text(base, getString(R.string.beacon_signin_subtitle), 12, false, 0xFFB4BCCB);
        sub.setPadding(0, dp(3), 0, dp(20));
        panel.addView(sub);

        LinearLayout body = new LinearLayout(base);
        body.setOrientation(LinearLayout.HORIZONTAL);
        panel.addView(body);

        LinearLayout left = new LinearLayout(base);
        left.setOrientation(LinearLayout.VERTICAL);
        left.setGravity(Gravity.CENTER_HORIZONTAL);
        FrameLayout qrBox = new FrameLayout(base);
        GradientDrawable qrBg = new GradientDrawable();
        qrBg.setColor(Color.WHITE);
        qrBg.setCornerRadius(dp(11));
        qrBox.setBackground(qrBg);
        qrBox.setPadding(dp(12), dp(12), dp(12), dp(12));
        mQr = new ImageView(base);
        mQr.setScaleType(ImageView.ScaleType.FIT_CENTER);
        qrBox.addView(mQr, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        left.addView(qrBox, new LinearLayout.LayoutParams(dp(165), dp(165)));
        TextView scan = text(base, getString(R.string.beacon_signin_scan), 10, false, 0xFFB4BCCB);
        scan.setPadding(0, dp(7), 0, 0);
        left.addView(scan);
        body.addView(left);

        LinearLayout steps = new LinearLayout(base);
        steps.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams stepsLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        stepsLp.setMarginStart(dp(28));
        body.addView(steps, stepsLp);

        mStep1 = step(base, steps, "1", getString(R.string.beacon_signin_step1, "yt.be/activate"), getString(R.string.beacon_signin_step1_sub), pillColor);
        step(base, steps, "2", getString(R.string.beacon_signin_step2), null, pillColor);
        mCode = text(base, "", 28, true, Color.WHITE);
        mCode.setTypeface(Typeface.create("monospace", Typeface.BOLD));
        if (android.os.Build.VERSION.SDK_INT >= 21) {
            mCode.setLetterSpacing(0.12f);
        }
        mCode.setPadding(dp(32), 0, 0, dp(12));
        steps.addView(mCode);
        step(base, steps, "3", getString(R.string.beacon_signin_step3), getString(R.string.beacon_signin_step3_sub), pillColor);

        LinearLayout status = new LinearLayout(base);
        status.setOrientation(LinearLayout.HORIZONTAL);
        status.setGravity(Gravity.CENTER_VERTICAL);
        status.setPadding(dp(32), dp(2), 0, 0);
        mSpinner = new ProgressBar(base);
        status.addView(mSpinner, new LinearLayout.LayoutParams(dp(14), dp(14)));
        mStatus = text(base, getString(R.string.beacon_signin_loading), 11, false, 0xFFC9D1E0);
        mStatus.setPadding(dp(8), 0, 0, 0);
        status.addView(mStatus);
        steps.addView(status);

        LinearLayout buttons = new LinearLayout(base);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        buttons.setGravity(Gravity.END);
        buttons.setPadding(0, dp(20), 0, 0);
        View newCode = button(base, getString(R.string.beacon_signin_new_code), false, pillColor);
        newCode.setOnClickListener(v -> {
            mCode.setText("");
            mQr.setImageDrawable(null);
            setStatus(getString(R.string.beacon_signin_loading), true);
            mSignInPresenter.onViewInitialized();
        });
        buttons.addView(newCode);
        mCancel = button(base, getString(R.string.beacon_signin_cancel), true, pillColor);
        mCancel.setOnClickListener(v -> close());
        LinearLayout.LayoutParams cancelLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(32));
        cancelLp.setMarginStart(dp(8));
        buttons.addView(mCancel, cancelLp);
        panel.addView(buttons);

        return root;
    }

    @Override
    public void onActivityCreated(@Nullable Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);
        mSignInPresenter.onViewInitialized();
        if (mCancel != null) {
            mCancel.requestFocus();
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        mSignInPresenter.onViewDestroyed();
    }

    @Override
    public void showCode(String userCode, String signInUrl) {
        showCode(userCode, signInUrl, null);
    }

    @Override
    public void showCode(String userCode, String signInUrl, String fullSignInUrl) {
        if (getContext() == null || mCode == null) {
            return;
        }
        if (TextUtils.isEmpty(signInUrl)) {
            // error: the presenter passes the message as the "code"
            setStatus(userCode, false);
            return;
        }
        mCode.setText(userCode);
        String shortUrl = signInUrl.replaceFirst("^https?://", "");
        mStep1.setText(getString(R.string.beacon_signin_step1, shortUrl));
        String qrData = fullSignInUrl != null ? fullSignInUrl : signInUrl;
        Glide.with(getContext())
                .load(Utils.toQrCodeLink(qrData))
                .placeholder(R.drawable.activate_account_qrcode)
                .error(R.drawable.activate_account_qrcode)
                .into(mQr);
        setStatus(getString(R.string.beacon_signin_waiting), true);
    }

    @Override
    public void close() {
        if (getActivity() != null) {
            getActivity().finish();
        }
    }

    private void setStatus(String text, boolean spinning) {
        if (mStatus != null) {
            mStatus.setText(text);
        }
        if (mSpinner != null) {
            mSpinner.setVisibility(spinning ? View.VISIBLE : View.GONE);
        }
    }

    private TextView step(Context c, LinearLayout parent, String number, String title, String sub, int pillColor) {
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, 0, 0, dp(12));
        TextView num = text(c, number, 11, true, Color.WHITE);
        num.setGravity(Gravity.CENTER);
        GradientDrawable disc = new GradientDrawable();
        disc.setShape(GradientDrawable.OVAL);
        disc.setColor(pillColor);
        num.setBackground(disc);
        row.addView(num, new LinearLayout.LayoutParams(dp(22), dp(22)));
        LinearLayout texts = new LinearLayout(c);
        texts.setOrientation(LinearLayout.VERTICAL);
        TextView main = text(c, title, 14, false, Color.WHITE);
        texts.addView(main);
        if (sub != null) {
            texts.addView(text(c, sub, 11, false, 0xFFB4BCCB));
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMarginStart(dp(10));
        row.addView(texts, lp);
        parent.addView(row);
        return main;
    }

    private TextView button(Context c, String label, boolean primary, int pillColor) {
        TextView b = text(c, label, 12, true, Color.WHITE);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(18), 0, dp(18), 0);
        b.setFocusable(true);
        b.setClickable(true);
        GradientDrawable on = new GradientDrawable();
        on.setColor(0xFFF1F1F1);
        on.setCornerRadius(dp(16));
        GradientDrawable off = new GradientDrawable();
        off.setColor(primary ? pillColor : 0x1AFFFFFF);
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

    private int dp(float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()));
    }
}
