package com.liskovsoft.smartyoutubetv2.tv.ui.widgets.browse;

import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.TextView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.request.RequestOptions;
import com.liskovsoft.mediaserviceinterfaces.oauth.Account;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.YTSignInPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.dialogs.AccountSelectionPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.settings.AccountSettingsPresenter;
import com.liskovsoft.smartyoutubetv2.common.beacon.BeaconSounds;
import com.liskovsoft.smartyoutubetv2.common.beacon.BeaconSystemClicks;
import com.liskovsoft.smartyoutubetv2.common.misc.MediaServiceManager;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.playerglue.tooltips.TooltipCompatHandler;

import java.util.List;

/**
 * beacon: account menu that drops down from the profile picture (Anthony picked mockup A/B, project
 * files smarttube-accounts/). Replaces SmartTube's "press = switch to the next account" cycle,
 * which signed people out by surprise (the cycle ends on "no account").
 * <ul>
 * <li>Signed in: accounts (current ticked and focused), Guest, Add an account, Account settings.</li>
 * <li>Guest: "watching as a guest" header, Sign in with your phone, saved accounts, Account settings.</li>
 * </ul>
 * OK on the current account or Back closes it with nothing changed.
 */
public final class BeaconAccountMenu {
    private BeaconAccountMenu() {
    }

    public static void show(View anchor) {
        MediaServiceManager.instance().loadAccounts(accounts -> showInternal(anchor, accounts));
    }

    private static void showInternal(View anchor, List<Account> accounts) {
        Context context = anchor.getContext();
        TypedArray a = context.obtainStyledAttributes(new int[] {R.attr.beaconMenuPanel, R.attr.beaconRailPill});
        int panelColor = a.getColor(0, 0xFF282C33);
        int pillColor = a.getColor(1, 0xFF4B505B);
        a.recycle();

        Account current = null;
        if (accounts != null) {
            for (Account account : accounts) {
                if (account.isSelected()) {
                    current = account;
                    break;
                }
            }
        }

        MenuList list = new MenuList(context);
        list.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(context, 10);
        list.setPadding(pad, dp(context, 12), pad, dp(context, 10));
        GradientDrawable panel = new GradientDrawable();
        panel.setColor(panelColor);
        panel.setCornerRadius(dp(context, 16));
        list.setBackground(panel);

        PopupWindow popup = new PopupWindow(list, dp(context, 330), ViewGroup.LayoutParams.WRAP_CONTENT, true);
        popup.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        popup.setOutsideTouchable(true);
        if (android.os.Build.VERSION.SDK_INT >= 21) {
            popup.setElevation(dp(context, 16));
        }

        View focus = null;

        if (current == null) {
            // Guest: header + big sign-in button first
            LinearLayout header = new LinearLayout(context);
            header.setOrientation(LinearLayout.HORIZONTAL);
            header.setGravity(Gravity.CENTER_VERTICAL);
            header.setPadding(dp(context, 8), dp(context, 4), dp(context, 8), dp(context, 12));
            header.addView(iconCircle(context, R.drawable.beacon_ic_guest, 40));
            header.addView(texts(context, context.getString(R.string.beacon_acct_guest_title),
                    context.getString(R.string.beacon_acct_guest_hint), 16, true), textParams(context));
            list.addView(header);

            TextView signIn = new TextView(context);
            signIn.setText(R.string.beacon_acct_sign_in_phone);
            signIn.setGravity(Gravity.CENTER);
            signIn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
            signIn.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            signIn.setTextColor(0xFF111111);
            signIn.setFocusable(true);
            signIn.setBackground(pill(context, 0xFFF1F1F1, 0xFFD6D8DC, 20));
            signIn.setOnClickListener(v -> {
                popup.dismiss();
                YTSignInPresenter.instance(context).start();
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(context, 40));
            lp.setMargins(dp(context, 4), 0, dp(context, 4), dp(context, 6));
            list.addView(signIn, lp);
            focus = signIn;

            if (accounts != null && !accounts.isEmpty()) {
                list.addView(separator(context));
                for (Account account : accounts) {
                    list.addView(accountRow(context, popup, account, context.getString(R.string.beacon_acct_switch_back), false, pillColor));
                }
            }
        } else {
            TextView title = new TextView(context);
            title.setText(R.string.beacon_acct_title);
            title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
            if (android.os.Build.VERSION.SDK_INT >= 21) {
            title.setLetterSpacing(0.05f);
        }
            title.setTextColor(0xFF9AA3B5);
            title.setPadding(dp(context, 12), 0, dp(context, 12), dp(context, 6));
            list.addView(title);

            for (Account account : accounts) {
                boolean selected = account == current;
                View row = accountRow(context, popup, account, context.getString(R.string.beacon_acct_signed_in), selected, pillColor);
                list.addView(row);
                if (selected) {
                    focus = row;
                }
            }

            View guest = row(context, iconCircle(context, R.drawable.beacon_ic_guest, 30),
                    context.getString(R.string.beacon_acct_guest), context.getString(R.string.beacon_acct_guest_sub), false, pillColor);
            guest.setOnClickListener(v -> {
                popup.dismiss();
                AccountSelectionPresenter.instance(context).selectAccount(null);
            });
            list.addView(guest);

            list.addView(separator(context));

            View add = row(context, icon(context, R.drawable.beacon_ic_plus), context.getString(R.string.beacon_acct_add), null, false, pillColor);
            add.setOnClickListener(v -> {
                popup.dismiss();
                YTSignInPresenter.instance(context).start();
            });
            list.addView(add);
        }

        View settings = row(context, icon(context, R.drawable.beacon_ic_settings), context.getString(R.string.beacon_acct_settings), null, false, pillColor);
        settings.setOnClickListener(v -> {
            popup.dismiss();
            AccountSettingsPresenter.instance(context).show();
        });
        list.addView(settings);

        // keep D-pad inside the menu
        for (int i = 0; i < list.getChildCount(); i++) {
            View child = list.getChildAt(i);
            if (child.isFocusable()) {
                child.setNextFocusLeftId(View.NO_ID);
                child.setNextFocusRightId(View.NO_ID);
            }
        }

        // the profile name tooltip would sit on top of the menu: hide it while the menu is open
        TooltipCompatHandler.setSuppressed(true);
        popup.setOnDismissListener(() -> {
            TooltipCompatHandler.setSuppressed(false);
            if (!list.mPicked) {
                BeaconSounds.back(); // the pop-up handles Back itself, so the key never gets to the list
            }
        });
        popup.showAsDropDown(anchor, 0, dp(context, 8));
        BeaconSounds.watch(list);
        BeaconSounds.open();
        View first = focus != null ? focus : firstFocusable(list);
        if (first != null) {
            first.post(first::requestFocus);
        }
    }

    /** Passes key presses to the navigation sounds: a pop-up has its own window, which the activity doesn't see. */
    private static final class MenuList extends LinearLayout {
        private boolean mPicked;

        MenuList(Context context) {
            super(context);
        }

        @Override
        public boolean dispatchKeyEvent(KeyEvent event) {
            BeaconSounds.key(event);
            int code = event.getKeyCode();
            if (event.getAction() == KeyEvent.ACTION_DOWN && (code == KeyEvent.KEYCODE_DPAD_CENTER
                    || code == KeyEvent.KEYCODE_ENTER || code == KeyEvent.KEYCODE_NUMPAD_ENTER)) {
                mPicked = true;
            }
            return BeaconSystemClicks.dispatch(this, event, super::dispatchKeyEvent);
        }
    }

    private static View firstFocusable(LinearLayout list) {
        for (int i = 0; i < list.getChildCount(); i++) {
            if (list.getChildAt(i).isFocusable()) {
                return list.getChildAt(i);
            }
        }
        return null;
    }

    private static View accountRow(Context context, PopupWindow popup, Account account, String sub, boolean selected, int pillColor) {
        String name = !TextUtils.isEmpty(account.getName()) ? account.getName()
                : !TextUtils.isEmpty(account.getEmail()) ? account.getEmail() : "?";
        View avatar = avatar(context, account, name);
        View row = row(context, avatar, name, sub, selected, pillColor);
        row.setOnClickListener(v -> {
            popup.dismiss();
            if (!account.isSelected()) {
                AccountSelectionPresenter.instance(context).selectAccount(account);
            }
        });
        return row;
    }

    private static LinearLayout row(Context context, View lead, String text, String sub, boolean checked, int pillColor) {
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setFocusable(true);
        row.setClickable(true);
        row.setPadding(dp(context, 12), 0, dp(context, 14), 0);
        row.setBackground(pill(context, Color.TRANSPARENT, pillColor, 22));
        row.addView(lead);
        row.addView(texts(context, text, sub, 15, false), textParams(context));
        if (checked) {
            ImageView check = icon(context, R.drawable.beacon_ic_check);
            row.addView(check);
        }
        row.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(context, sub != null ? 52 : 44)));
        return row;
    }

    private static LinearLayout.LayoutParams textParams(Context context) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMarginStart(dp(context, 14));
        lp.setMarginEnd(dp(context, 10));
        return lp;
    }

    private static LinearLayout texts(Context context, String text, String sub, int sizeSp, boolean wrap) {
        LinearLayout box = new LinearLayout(context);
        box.setOrientation(LinearLayout.VERTICAL);
        TextView main = new TextView(context);
        main.setText(text);
        main.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp);
        main.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        main.setTextColor(Color.WHITE);
        if (!wrap) {
            main.setSingleLine(true);
            main.setEllipsize(TextUtils.TruncateAt.END);
        }
        box.addView(main);
        if (sub != null) {
            TextView s = new TextView(context);
            s.setText(sub);
            s.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
            s.setTextColor(0xFFB4BCCB);
            if (!wrap) {
                s.setSingleLine(true);
                s.setEllipsize(TextUtils.TruncateAt.END);
            }
            box.addView(s);
        }
        return box;
    }

    private static View separator(Context context) {
        View v = new View(context);
        v.setBackgroundColor(0x1AFFFFFF);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(context, 1)));
        lp.setMargins(dp(context, 10), dp(context, 6), dp(context, 10), dp(context, 6));
        v.setLayoutParams(lp);
        return v;
    }

    private static ImageView icon(Context context, int resId) {
        ImageView icon = new ImageView(context);
        icon.setImageResource(resId);
        icon.setLayoutParams(new LinearLayout.LayoutParams(dp(context, 30), dp(context, 22)));
        icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        return icon;
    }

    private static View iconCircle(Context context, int resId, int sizeDp) {
        FrameLayout box = new FrameLayout(context);
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.OVAL);
        bg.setColor(0xFF3A4560);
        box.setBackground(bg);
        ImageView icon = new ImageView(context);
        icon.setImageResource(resId);
        int inner = Math.round(sizeDp * 0.55f);
        box.addView(icon, new FrameLayout.LayoutParams(dp(context, inner), dp(context, inner), Gravity.CENTER));
        box.setLayoutParams(new LinearLayout.LayoutParams(dp(context, sizeDp), dp(context, sizeDp)));
        return box;
    }

    private static View avatar(Context context, Account account, String name) {
        int size = dp(context, 30);
        FrameLayout box = new FrameLayout(context);
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[] {0xFF8FD3FE, 0xFF5B6CFF});
        bg.setShape(GradientDrawable.OVAL);
        box.setBackground(bg);
        TextView letter = new TextView(context);
        letter.setText(name.substring(0, 1).toUpperCase());
        letter.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        letter.setTypeface(Typeface.DEFAULT_BOLD);
        letter.setTextColor(0xFF0F1B2D);
        letter.setGravity(Gravity.CENTER);
        box.addView(letter, new FrameLayout.LayoutParams(size, size));
        if (!TextUtils.isEmpty(account.getAvatarImageUrl())) {
            ImageView image = new ImageView(context);
            box.addView(image, new FrameLayout.LayoutParams(size, size));
            try {
                Glide.with(context)
                        .load(account.getAvatarImageUrl())
                        .apply(RequestOptions.circleCropTransform())
                        .into(image);
            } catch (Exception e) {
                // keep the letter
            }
        }
        box.setLayoutParams(new LinearLayout.LayoutParams(size, size));
        return box;
    }

    private static StateListDrawable pill(Context context, int normal, int focused, int radiusDp) {
        GradientDrawable on = new GradientDrawable();
        on.setColor(focused);
        on.setCornerRadius(dp(context, radiusDp));
        GradientDrawable off = new GradientDrawable();
        off.setColor(normal);
        off.setCornerRadius(dp(context, radiusDp));
        StateListDrawable s = new StateListDrawable();
        s.addState(new int[] {android.R.attr.state_focused}, on);
        s.addState(new int[] {}, off);
        return s;
    }

    private static int dp(Context context, float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, context.getResources().getDisplayMetrics()));
    }
}
