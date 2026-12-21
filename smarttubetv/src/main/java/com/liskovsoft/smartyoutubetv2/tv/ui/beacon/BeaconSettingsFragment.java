package com.liskovsoft.smartyoutubetv2.tv.ui.beacon;

import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.TypedArray;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.drawable.DrawableCompat;
import androidx.fragment.app.Fragment;
import androidx.leanback.app.BrowseSupportFragment;

import com.liskovsoft.mediaserviceinterfaces.oauth.Account;
import com.liskovsoft.sharedutils.helpers.AppInfoHelpers;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.SettingsGroup;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.SettingsItem;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.OptionCategory;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.OptionItem;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.AppDialogPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.settings.BackupSettingsPresenter;
import com.liskovsoft.smartyoutubetv2.common.misc.MediaServiceManager;
import com.liskovsoft.smartyoutubetv2.common.prefs.GeneralData;
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData;
import com.liskovsoft.smartyoutubetv2.common.utils.SimpleEditDialog;
import com.liskovsoft.smartyoutubetv2.common.utils.Utils;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.interfaces.SettingsSection;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * beacon: the Settings section as a two-pane page (Anthony picked mockup A, project files
 * smarttube-settings/A-two-pane). Left: the sections as a list grouped into Account, Watching and App,
 * each with a line icon and its current value. Right: the focused section's icon, name, a line about it
 * and its main settings with their current values. OK (or Right) opens the section's usual dialog.
 *
 * The values come from the section's own dialog: AppDialogPresenter.beaconCapture builds it without
 * showing it, so the preview always matches what the dialog would show.
 */
public class BeaconSettingsFragment extends Fragment implements BrowseSupportFragment.MainFragmentAdapterProvider, SettingsSection {
    private static final int MAX_PREVIEW = 6;
    private static final int MUTED = 0xFFA9B2C8;
    private static final int INK = 0xFF111111;
    private static final int PILL = 0xFFF2F4F8;
    /** Where the list panel sits on screen, in dp (lines up with the old grid and the side menu). */
    private static final int SCREEN_LEFT = 80;
    private static final int SCREEN_TOP = 70;

    private static final String[] ORDER = {
            "accounts", "remote", "backup",
            "player", "subtitles", "afr", "sponsorblock", "dearrow",
            "ui", "general", "language", "search", "about"};
    private static final int[] GROUP_STARTS = {0, 3, 8};
    private static final int[] GROUP_TITLES = {
            R.string.beacon_set_group_account, R.string.beacon_set_group_watching, R.string.beacon_set_group_app};

    private final BrowseSupportFragment.MainFragmentAdapter<Fragment> mMainFragmentAdapter =
            new BrowseSupportFragment.MainFragmentAdapter<Fragment>(this) {
                @Override
                public void setEntranceTransitionState(boolean state) {
                    // no transition
                }
            };

    private final List<SettingsItem> mItems = new ArrayList<>();
    private final Map<String, List<String[]>> mPeeks = new HashMap<>();
    private final Map<String, TextView> mRowValues = new HashMap<>();
    private SettingsGroup mPending;
    private final Map<String, String[]> mFirstLine = new HashMap<>();
    private String mAccountSummary;

    private FocusRoot mRoot;
    private LinearLayout mContent;
    private LinearLayout mList;
    private View mLastFocused;
    private SettingsItem mShown;
    private ImageView mHeadIcon;
    private TextView mHeadTitle;
    private TextView mHeadDesc;
    private LinearLayout mCard;
    private TextView mHint;
    private int mPanelColor = 0xFF282C33;
    private int mPillColor = 0xFF4B505B;

    @Override
    public BrowseSupportFragment.MainFragmentAdapter<Fragment> getMainFragmentAdapter() {
        return mMainFragmentAdapter;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (mMainFragmentAdapter.getFragmentHost() != null) {
            mMainFragmentAdapter.getFragmentHost().notifyDataReady(mMainFragmentAdapter);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        Context c = inflater.getContext();
        TypedArray a = c.obtainStyledAttributes(new int[] {R.attr.beaconMenuPanel, R.attr.beaconRailPill});
        mPanelColor = a.getColor(0, mPanelColor);
        mPillColor = a.getColor(1, mPillColor);
        a.recycle();

        mRoot = new FocusRoot(c);
        mContent = new LinearLayout(c);
        mContent.setOrientation(LinearLayout.HORIZONTAL);
        mRoot.addView(mContent, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // left: list panel
        ScrollView scroll = new ScrollView(c);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setFillViewport(false);
        scroll.setClipToPadding(false);
        GradientDrawable panel = new GradientDrawable();
        panel.setColor(0x47000000);
        panel.setCornerRadius(dp(15));
        scroll.setBackground(panel);
        scroll.setPadding(dp(10), dp(6), dp(10), dp(8));
        mList = new LinearLayout(c);
        mList.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(mList, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams scrollLp = new LinearLayout.LayoutParams(dp(320), ViewGroup.LayoutParams.WRAP_CONTENT);
        mContent.addView(scroll, scrollLp);

        // right: preview
        LinearLayout right = new LinearLayout(c);
        right.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams rightLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        rightLp.setMarginStart(dp(26));
        mContent.addView(right, rightLp);

        LinearLayout head = new LinearLayout(c);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(dp(8), dp(8), 0, 0);
        FrameLayout rings = new FrameLayout(c);
        int[] sizes = {88, 74, 60};
        int[] alphas = {0x14, 0x24, 0};
        for (int i = 0; i < sizes.length; i++) {
            View ring = new View(c);
            GradientDrawable r = new GradientDrawable();
            r.setShape(GradientDrawable.OVAL);
            if (alphas[i] != 0) {
                r.setStroke(dp(1.5f), Color.argb(alphas[i], 255, 255, 255));
            } else {
                r.setColor(mPillColor);
            }
            ring.setBackground(r);
            rings.addView(ring, new FrameLayout.LayoutParams(dp(sizes[i]), dp(sizes[i]), Gravity.CENTER));
        }
        mHeadIcon = new ImageView(c);
        rings.addView(mHeadIcon, new FrameLayout.LayoutParams(dp(30), dp(30), Gravity.CENTER));
        head.addView(rings, new LinearLayout.LayoutParams(dp(88), dp(88)));
        LinearLayout headText = new LinearLayout(c);
        headText.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams headTextLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        headTextLp.setMarginStart(dp(18));
        head.addView(headText, headTextLp);
        mHeadTitle = text(c, "", 23, true, Color.WHITE);
        mHeadTitle.setSingleLine(true);
        mHeadTitle.setEllipsize(TextUtils.TruncateAt.END);
        headText.addView(mHeadTitle);
        mHeadDesc = text(c, "", 11, false, MUTED);
        mHeadDesc.setPadding(0, dp(4), 0, 0);
        mHeadDesc.setMaxLines(2);
        headText.addView(mHeadDesc);
        right.addView(head);

        mCard = new LinearLayout(c);
        mCard.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setColor((mPanelColor & 0x00FFFFFF) | 0xCC000000);
        cardBg.setCornerRadius(dp(14));
        mCard.setBackground(cardBg);
        mCard.setPadding(dp(17), dp(5), dp(17), dp(5));
        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cardLp.topMargin = dp(24);
        right.addView(mCard, cardLp);

        mHint = text(c, "", 9.5f, false, MUTED);
        mHint.setPadding(dp(4), dp(11), 0, 0);
        Drawable chev = tinted(c, R.drawable.beacon_set_chevron, MUTED);
        if (chev != null) {
            chev.setBounds(0, 0, dp(10), dp(10));
            mHint.setCompoundDrawablesRelative(chev, null, null, null);
            mHint.setCompoundDrawablePadding(dp(5));
        }
        right.addView(mHint);

        // place the panel at the same spot on screen whatever the host's insets are
        mRoot.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, orr, ob) -> position());

        return mRoot;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        if (mMainFragmentAdapter.getFragmentHost() != null) {
            mMainFragmentAdapter.getFragmentHost().notifyViewCreated(mMainFragmentAdapter);
        }
        if (mPending != null) {
            SettingsGroup g = mPending;
            mPending = null;
            update(g);
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        // back from a section's dialog: values may have changed
        if (!mItems.isEmpty() && mList != null) {
            mPeeks.clear();
            mFirstLine.clear();
            refreshRowValues();
            if (mShown != null) {
                showPreview(mShown);
            }
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        mRoot = null;
        mContent = null;
        mList = null;
        mLastFocused = null;
        mRowValues.clear();
    }

    @Override
    public void update(SettingsGroup group) {
        if (mList == null) {
            mPending = group;
            return;
        }
        clear();
        if (group == null || group.getItems() == null) {
            return;
        }
        // keep our order; anything we don't know goes at the end of App
        for (String key : ORDER) {
            for (SettingsItem item : group.getItems()) {
                if (key.equals(item.beaconKey)) {
                    mItems.add(item);
                }
            }
        }
        for (SettingsItem item : group.getItems()) {
            if (!mItems.contains(item)) {
                mItems.add(item);
            }
        }
        buildList();
    }

    @Override
    public void clear() {
        mItems.clear();
        mPeeks.clear();
        mFirstLine.clear();
        mRowValues.clear();
        mLastFocused = null;
        mShown = null;
        if (mList != null) {
            mList.removeAllViews();
        }
    }

    @Override
    public boolean isEmpty() {
        return mItems.isEmpty() && mPending == null;
    }

    private void buildList() {
        Context c = mList.getContext();
        View first = null;
        for (int i = 0; i < mItems.size(); i++) {
            SettingsItem item = mItems.get(i);
            int group = groupStartingAt(item, i);
            if (group >= 0) {
                TextView h = text(c, c.getString(GROUP_TITLES[group]), 8, true, MUTED);
                if (android.os.Build.VERSION.SDK_INT >= 21) {
                    h.setLetterSpacing(0.15f);
                }
                h.setPadding(dp(10), dp(group == 0 ? 8 : 12), 0, dp(5));
                mList.addView(h);
            }
            View row = row(c, item);
            mList.addView(row);
            if (first == null) {
                first = row;
            }
        }
        refreshRowValues();
        if (!mItems.isEmpty()) {
            showPreview(mItems.get(0));
        }
    }

    /** Index into GROUP_TITLES when this row starts a group, else -1. */
    private int groupStartingAt(SettingsItem item, int index) {
        for (int g = 0; g < GROUP_STARTS.length; g++) {
            String key = ORDER[GROUP_STARTS[g]];
            if (key.equals(item.beaconKey)) {
                return g;
            }
        }
        return index == 0 ? 0 : -1;
    }

    private View row(Context c, SettingsItem item) {
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setFocusable(true);
        row.setClickable(true);
        row.setPadding(dp(10), 0, dp(8), 0);
        GradientDrawable on = new GradientDrawable();
        on.setColor(PILL);
        on.setCornerRadius(dp(13));
        StateListDrawable bg = new StateListDrawable();
        bg.addState(new int[] {android.R.attr.state_focused}, on);
        bg.addState(new int[] {}, new GradientDrawable());
        row.setBackground(bg);
        ColorStateList fg = new ColorStateList(
                new int[][] {new int[] {android.R.attr.state_focused}, new int[] {}},
                new int[] {INK, Color.WHITE});
        ColorStateList fgMuted = new ColorStateList(
                new int[][] {new int[] {android.R.attr.state_focused}, new int[] {}},
                new int[] {0xFF4A5370, MUTED});

        ImageView icon = new ImageView(c);
        icon.setDuplicateParentStateEnabled(true);
        Drawable d = ContextCompat.getDrawable(c, iconFor(item));
        if (d != null) {
            d = DrawableCompat.wrap(d.mutate());
            DrawableCompat.setTintList(d, fg);
            icon.setImageDrawable(d);
        }
        row.addView(icon, new LinearLayout.LayoutParams(dp(14), dp(14)));

        TextView name = text(c, item.title, 11, true, Color.WHITE);
        name.setTextColor(fg);
        name.setDuplicateParentStateEnabled(true);
        name.setSingleLine(true);
        name.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams nameLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        nameLp.setMarginStart(dp(12));
        row.addView(name, nameLp);

        TextView value = text(c, "", 8.5f, false, MUTED);
        value.setTextColor(fgMuted);
        value.setDuplicateParentStateEnabled(true);
        value.setSingleLine(true);
        value.setEllipsize(TextUtils.TruncateAt.END);
        value.setGravity(Gravity.END);
        LinearLayout.LayoutParams valueLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        valueLp.setMarginStart(dp(10));
        row.addView(value, valueLp);
        if (item.beaconKey != null) {
            mRowValues.put(item.beaconKey, value);
        }

        ImageView chev = new ImageView(c);
        chev.setDuplicateParentStateEnabled(true);
        Drawable cd = ContextCompat.getDrawable(c, R.drawable.beacon_set_chevron);
        if (cd != null) {
            cd = DrawableCompat.wrap(cd.mutate());
            DrawableCompat.setTintList(cd, fgMuted);
            chev.setImageDrawable(cd);
        }
        LinearLayout.LayoutParams chevLp = new LinearLayout.LayoutParams(dp(11), dp(11));
        chevLp.setMarginStart(dp(5));
        row.addView(chev, chevLp);

        row.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                mLastFocused = v;
                showPreview(item);
            }
        });
        row.setOnClickListener(v -> open(item));
        row.setOnKeyListener((v, keyCode, event) -> {
            if (keyCode == KeyEvent.KEYCODE_DPAD_RIGHT) {
                if (event.getAction() == KeyEvent.ACTION_UP) {
                    open(item);
                }
                return true;
            }
            // the browse page sends any Up straight to the top bar; move between rows ourselves
            if (keyCode == KeyEvent.KEYCODE_DPAD_UP || keyCode == KeyEvent.KEYCODE_DPAD_DOWN) {
                View next = neighbour(v, keyCode == KeyEvent.KEYCODE_DPAD_UP ? -1 : 1);
                if (next == null) {
                    // top row: Up goes to the top bar; last row: Down stays put
                    return keyCode == KeyEvent.KEYCODE_DPAD_DOWN;
                }
                if (event.getAction() == KeyEvent.ACTION_DOWN) {
                    next.requestFocus();
                }
                return true;
            }
            return false;
        });

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(25));
        lp.bottomMargin = dp(2);
        row.setLayoutParams(lp);
        return row;
    }

    /** The next focusable row above (-1) or below (1), or null at the end. */
    private View neighbour(View row, int step) {
        if (mList == null) {
            return null;
        }
        int i = mList.indexOfChild(row);
        if (i < 0) {
            return null;
        }
        for (i += step; i >= 0 && i < mList.getChildCount(); i += step) {
            View child = mList.getChildAt(i);
            if (child.isFocusable() && child.getVisibility() == View.VISIBLE) {
                return child;
            }
        }
        return null;
    }

    /** Same as the old grid: ask for the settings password first when one is set. */
    private void open(SettingsItem item) {
        Context c = getContext();
        if (c == null || item.onClick == null) {
            return;
        }
        String password = GeneralData.instance(c).getSettingsPassword();
        if (password == null) {
            item.onClick.run();
        } else {
            SimpleEditDialog.showPassword(c, c.getString(R.string.enter_settings_password), null, newValue -> {
                if (Utils.passwordMatch(password, newValue)) {
                    item.onClick.run();
                    return true;
                }
                return false;
            });
        }
    }

    private void refreshRowValues() {
        for (SettingsItem item : mItems) {
            TextView v = item.beaconKey != null ? mRowValues.get(item.beaconKey) : null;
            if (v != null) {
                v.setText(summary(item));
            }
        }
    }

    private void showPreview(SettingsItem item) {
        Context c = getContext();
        if (c == null || mCard == null) {
            return;
        }
        mShown = item;
        mHeadTitle.setText(item.title);
        mHeadDesc.setText(descFor(c, item));
        mHeadIcon.setImageDrawable(tinted(c, iconFor(item), Color.WHITE));

        mCard.removeAllViews();
        List<String[]> lines = peek(item);
        boolean values = false;
        int shown = 0;
        for (String[] line : lines) {
            if (shown == MAX_PREVIEW) {
                break;
            }
            LinearLayout r = new LinearLayout(c);
            r.setOrientation(LinearLayout.HORIZONTAL);
            r.setGravity(Gravity.CENTER_VERTICAL);
            if (shown > 0) {
                View rule = new View(c);
                rule.setBackgroundColor(0x12FFFFFF);
                mCard.addView(rule, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(0.5f))));
            }
            TextView label = text(c, line[0], 12, false, Color.WHITE);
            label.setSingleLine(true);
            label.setEllipsize(TextUtils.TruncateAt.END);
            r.addView(label, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            if (!TextUtils.isEmpty(line[1])) {
                values = true;
                TextView value = text(c, line[1], 11, false, MUTED);
                value.setSingleLine(true);
                value.setEllipsize(TextUtils.TruncateAt.END);
                value.setGravity(Gravity.END);
                value.setMaxWidth(dp(230));
                LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                vlp.setMarginStart(dp(14));
                r.addView(value, vlp);
            }
            mCard.addView(r, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(37)));
            shown++;
        }
        mCard.setVisibility(shown > 0 ? View.VISIBLE : View.GONE);
        mHint.setText(values ? R.string.beacon_set_press_ok : R.string.beacon_set_press_ok_open);
    }

    /** Short current value for the row (right side, muted). */
    private String summary(SettingsItem item) {
        Context c = getContext();
        if (c == null) {
            return "";
        }
        if ("about".equals(item.beaconKey)) {
            try {
                return AppInfoHelpers.getAppVersionName(c);
            } catch (RuntimeException e) {
                return "";
            }
        }
        if ("accounts".equals(item.beaconKey)) {
            peek(item);
            return mAccountSummary != null ? mAccountSummary : "";
        }
        if ("ui".equals(item.beaconKey)) {
            try {
                return c.getString(MainUIData.instance(c).getColorScheme().nameResId);
            } catch (RuntimeException e) {
                return "";
            }
        }
        // these dialogs open with settings that say little on their own (subtitles here are only
        // a "this channel only" switch and looks; search starts with the voice engine)
        if ("subtitles".equals(item.beaconKey) || "search".equals(item.beaconKey) || "backup".equals(item.beaconKey)) {
            return "";
        }
        List<String[]> lines = peek(item);
        if ("player".equals(item.beaconKey)) {
            String presets = c.getString(com.liskovsoft.smartyoutubetv2.common.R.string.title_video_presets);
            for (String[] line : lines) {
                if (presets.contentEquals(line[0]) && !TextUtils.isEmpty(line[1])) {
                    return line[1];
                }
            }
            return "";
        }
        // first setting only, and never a count ("2 on" says nothing in a list)
        String[] first = mFirstLine.get(item.beaconKey);
        return first != null && !TextUtils.isEmpty(first[1]) ? first[1] : "";
    }

    /** The section's settings as label/value pairs; buttons (no value) only when nothing has a value. */
    private List<String[]> peek(SettingsItem item) {
        String key = item.beaconKey != null ? item.beaconKey : item.title;
        List<String[]> cached = mPeeks.get(key);
        if (cached != null) {
            return cached;
        }
        List<String[]> lines = new ArrayList<>();
        mPeeks.put(key, lines);
        Context c = getContext();
        if (c == null) {
            return lines;
        }

        if ("accounts".equals(item.beaconKey)) {
            // accounts load first (not a plain dialog); fill in when they arrive
            lines.add(new String[] {c.getString(R.string.beacon_set_guest), ""});
            MediaServiceManager.instance().loadAccounts(accounts -> onAccounts(item, accounts));
            return lines;
        }
        if (item.onClick == null) {
            return lines;
        }

        boolean hadBackup = BackupSettingsPresenter.hasInstance();
        List<OptionCategory> categories = AppDialogPresenter.instance(c).beaconCapture(item.onClick);
        if (!hadBackup && BackupSettingsPresenter.hasInstance()) {
            BackupSettingsPresenter.unhold();
        }
        if (categories == null) {
            return lines;
        }
        List<String[]> buttons = new ArrayList<>();
        String presets = c.getString(com.liskovsoft.smartyoutubetv2.common.R.string.title_video_presets);
        String disabled = c.getString(com.liskovsoft.smartyoutubetv2.common.R.string.option_disabled);
        for (OptionCategory cat : categories) {
            if (cat == null || cat.options == null || cat.options.isEmpty()) {
                continue;
            }
            switch (cat.type) {
                case OptionCategory.TYPE_RADIO_LIST: {
                    OptionItem picked = null;
                    for (OptionItem o : cat.options) {
                        if (o != null && o.isSelected()) {
                            picked = o;
                            break;
                        }
                    }
                    if (cat.title != null && picked != null && picked.getTitle() != null) {
                        String value = clean(picked.getTitle());
                        // "Disabled" preset = no fixed quality, the player picks
                        if (presets.contentEquals(cat.title) && disabled.equals(value)) {
                            value = c.getString(R.string.beacon_set_auto);
                        }
                        lines.add(new String[] {clean(cat.title), value});
                        firstLine(item, lines.get(lines.size() - 1));
                    }
                    break;
                }
                case OptionCategory.TYPE_CHECKBOX_LIST: {
                    if (cat.options.size() == 1 && cat.options.get(0) != null && cat.options.get(0).getTitle() != null) {
                        lines.add(new String[] {clean(cat.options.get(0).getTitle()), onOff(c, cat.options.get(0).isSelected())});
                        firstLine(item, lines.get(lines.size() - 1));
                    } else if (cat.title != null) {
                        int on = 0;
                        for (OptionItem o : cat.options) {
                            if (o != null && o.isSelected()) {
                                on++;
                            }
                        }
                        lines.add(new String[] {clean(cat.title), c.getString(R.string.beacon_set_n_on, on)});
                        // first switch of the first list reads as the section's on/off (e.g. Auto Frame Rate)
                        OptionItem o = cat.options.get(0);
                        if (o != null && o.getTitle() != null) {
                            firstLine(item, new String[] {clean(o.getTitle()), onOff(c, o.isSelected())});
                        }
                    }
                    break;
                }
                case OptionCategory.TYPE_SINGLE_SWITCH: {
                    OptionItem o = cat.options.get(0);
                    if (o != null && o.getTitle() != null) {
                        lines.add(new String[] {clean(o.getTitle()), onOff(c, o.isSelected())});
                        firstLine(item, lines.get(lines.size() - 1));
                    }
                    break;
                }
                case OptionCategory.TYPE_SINGLE_BUTTON:
                case OptionCategory.TYPE_STRING_LIST: {
                    if (cat.type == OptionCategory.TYPE_STRING_LIST && cat.title != null) {
                        buttons.add(new String[] {clean(cat.title), ""});
                    } else if (cat.options.get(0) != null && cat.options.get(0).getTitle() != null) {
                        buttons.add(new String[] {clean(cat.options.get(0).getTitle()), ""});
                    }
                    break;
                }
                default:
                    break;
            }
        }
        if (lines.isEmpty()) {
            lines.addAll(buttons);
        }
        return lines;
    }

    private void firstLine(SettingsItem item, String[] line) {
        if (item.beaconKey != null && !mFirstLine.containsKey(item.beaconKey)) {
            mFirstLine.put(item.beaconKey, line);
        }
    }

    private void onAccounts(SettingsItem item, List<Account> accounts) {
        Context c = getContext();
        if (c == null || mList == null) {
            return;
        }
        List<String[]> lines = new ArrayList<>();
        String current = null;
        Account selected = null;
        try {
            selected = MediaServiceManager.instance().getSelectedAccount();
        } catch (RuntimeException e) {
            // none
        }
        if (accounts != null) {
            for (Account account : accounts) {
                String name = !TextUtils.isEmpty(account.getName()) ? account.getName()
                        : !TextUtils.isEmpty(account.getEmail()) ? account.getEmail() : null;
                if (name == null) {
                    continue;
                }
                boolean isCurrent = account.isSelected() || (selected != null && (selected == account || selected.equals(account)
                        || (selected.getName() != null && selected.getName().equals(account.getName()))));
                if (isCurrent) {
                    current = name;
                }
                lines.add(new String[] {name, isCurrent ? c.getString(R.string.beacon_acct_signed_in) : ""});
            }
        }
        if (lines.isEmpty()) {
            lines.add(new String[] {c.getString(R.string.beacon_set_guest), ""});
        }
        mPeeks.put(item.beaconKey, lines);
        TextView v = mRowValues.get(item.beaconKey);
        if (v != null) {
            int n = accounts != null ? accounts.size() : 0;
            mAccountSummary = current != null ? (n > 1 ? c.getString(R.string.beacon_set_n_accounts, n) : current)
                    : c.getString(R.string.beacon_set_guest);
            v.setText(mAccountSummary);
        }
        if (mShown == item) {
            showPreview(item);
        }
    }

    private static String clean(CharSequence s) {
        return s.toString().replaceAll("\\s+", " ").trim();
    }

    private static String onOff(Context c, boolean on) {
        return c.getString(on ? R.string.beacon_set_on : R.string.beacon_set_off);
    }

    private static int iconFor(SettingsItem item) {
        String key = item.beaconKey != null ? item.beaconKey : "";
        switch (key) {
            case "accounts": return R.drawable.beacon_set_account;
            case "remote": return R.drawable.beacon_set_remote;
            case "backup": return R.drawable.beacon_set_backup;
            case "player": return R.drawable.beacon_set_player;
            case "subtitles": return R.drawable.beacon_set_subtitles;
            case "afr": return R.drawable.beacon_set_afr;
            case "sponsorblock": return R.drawable.beacon_set_sponsorblock;
            case "dearrow": return R.drawable.beacon_set_dearrow;
            case "ui": return R.drawable.beacon_set_ui;
            case "general": return R.drawable.beacon_set_general;
            case "language": return R.drawable.beacon_set_language;
            case "search": return R.drawable.beacon_set_search;
            case "about": return R.drawable.beacon_set_about;
            default: return R.drawable.beacon_set_general;
        }
    }

    private static String descFor(Context c, SettingsItem item) {
        String key = item.beaconKey != null ? item.beaconKey : "";
        int res;
        switch (key) {
            case "accounts": res = R.string.beacon_set_desc_accounts; break;
            case "remote": res = R.string.beacon_set_desc_remote; break;
            case "backup": res = R.string.beacon_set_desc_backup; break;
            case "player": res = R.string.beacon_set_desc_player; break;
            case "subtitles": res = R.string.beacon_set_desc_subtitles; break;
            case "afr": res = R.string.beacon_set_desc_afr; break;
            case "sponsorblock": res = R.string.beacon_set_desc_sponsorblock; break;
            case "dearrow": res = R.string.beacon_set_desc_dearrow; break;
            case "ui": res = R.string.beacon_set_desc_ui; break;
            case "general": res = R.string.beacon_set_desc_general; break;
            case "language": res = R.string.beacon_set_desc_language; break;
            case "search": res = R.string.beacon_set_desc_search; break;
            case "about": res = R.string.beacon_set_desc_about; break;
            default: return "";
        }
        return c.getString(res);
    }

    /** Puts the list panel at SCREEN_LEFT/SCREEN_TOP on screen. */
    private void position() {
        if (mRoot == null || mContent == null) {
            return;
        }
        int[] at = new int[2];
        mRoot.getLocationOnScreen(at);
        int left = Math.max(dp(8), dp(SCREEN_LEFT) - at[0]);
        int top = Math.max(dp(8), dp(SCREEN_TOP) - at[1]);
        int screenW = getResources().getDisplayMetrics().widthPixels;
        int screenH = getResources().getDisplayMetrics().heightPixels;
        // the page can be wider/taller than the screen (it slides under the side menu)
        int right = Math.max(0, at[0] + mRoot.getWidth() - screenW) + dp(34);
        int bottom = Math.max(0, at[1] + mRoot.getHeight() - screenH) + dp(12);
        if (mContent.getPaddingLeft() != left || mContent.getPaddingTop() != top
                || mContent.getPaddingRight() != right || mContent.getPaddingBottom() != bottom) {
            mContent.setPadding(left, top, right, bottom);
        }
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

    private TextView text(Context c, CharSequence s, float sp, boolean bold, int color) {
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

    /** Coming in from the side menu lands on the row that was focused last (else the first). */
    private final class FocusRoot extends FrameLayout {
        FocusRoot(Context c) {
            super(c);
            setDescendantFocusability(FOCUS_AFTER_DESCENDANTS);
        }

        @Override
        protected boolean onRequestFocusInDescendants(int direction, Rect previouslyFocusedRect) {
            if (mLastFocused != null && mLastFocused.isAttachedToWindow() && mLastFocused.requestFocus()) {
                return true;
            }
            if (mList != null) {
                for (int i = 0; i < mList.getChildCount(); i++) {
                    View child = mList.getChildAt(i);
                    if (child.isFocusable() && child.requestFocus()) {
                        return true;
                    }
                }
            }
            return super.onRequestFocusInDescendants(direction, previouslyFocusedRect);
        }
    }
}
