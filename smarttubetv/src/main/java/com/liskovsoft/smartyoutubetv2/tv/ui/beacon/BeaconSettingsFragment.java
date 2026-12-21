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
import com.liskovsoft.smartyoutubetv2.common.app.presenters.BrowsePresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.settings.AccountSettingsPresenter;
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
 * and all its settings with their current values. OK or Right moves into that panel, where settings
 * change in place (lists open under their row); Left or Back returns to the list. Accounts' options
 * show there too once the accounts have loaded.
 *
 * The values come from the section's own dialog: AppDialogPresenter.beaconCapture builds it without
 * showing it, so the preview always matches what the dialog would show.
 */
public class BeaconSettingsFragment extends Fragment implements BrowseSupportFragment.MainFragmentAdapterProvider, SettingsSection {
    private static final int MUTED = 0xFFA9B2C8;
    private static final int INK = 0xFF111111;
    private static final int PILL = 0xFFF2F4F8;
    /** Where the list panel sits on screen, in dp (lines up with the old grid and the side menu). */
    private static final int SCREEN_LEFT = 80;
    private static final int SCREEN_TOP = 70;

    private static final String[] ORDER = {
            "accounts", "backup",
            "player", "subtitles", "afr", "sponsorblock", "dearrow",
            "ui", "general", "language", "search", "about"};
    private static final int[] GROUP_STARTS = {0, 2, 7};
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
    /** Accounts' dialog, built once the accounts have loaded (its show() loads them first). */
    private List<OptionCategory> mAccountSection;
    private List<Runnable> mAccountFinish = new ArrayList<>();

    private FocusRoot mRoot;
    private LinearLayout mContent;
    private LinearLayout mList;
    private View mLastFocused;
    private SettingsItem mShown;
    private ImageView mHeadIcon;
    private TextView mHeadTitle;
    private TextView mHeadDesc;
    private LinearLayout mCard;
    private ScrollView mPane;
    /** The shown section's dialog, built but not shown: its settings are changed right here. */
    private List<OptionCategory> mSection;
    private List<Runnable> mSectionFinish = new ArrayList<>();
    private boolean mDirty;
    private boolean mRebuilding;
    private TextView mCredit; // About: Lumen Tube's credit to SmartTube, shown under the settings
    private int mExpanded = -1;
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
        LinearLayout.LayoutParams rightLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
        rightLp.setMarginStart(dp(26));
        mContent.addView(right, rightLp);

        LinearLayout head = new LinearLayout(c);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(dp(8), dp(8), 0, 0);
        FrameLayout rings = new FrameLayout(c);
        int[] sizes = {64, 54, 44}; // smaller heading, more room for the settings (Anthony, Dec 21)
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
        rings.addView(mHeadIcon, new FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER));
        head.addView(rings, new LinearLayout.LayoutParams(dp(64), dp(64)));
        LinearLayout headText = new LinearLayout(c);
        headText.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams headTextLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        headTextLp.setMarginStart(dp(14));
        head.addView(headText, headTextLp);
        mHeadTitle = text(c, "", 18, true, Color.WHITE);
        mHeadTitle.setSingleLine(true);
        mHeadTitle.setEllipsize(TextUtils.TruncateAt.END);
        headText.addView(mHeadTitle);
        mHeadDesc = text(c, "", 11.5f, false, MUTED);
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
        mPane = new ScrollView(c);
        mPane.setVerticalScrollBarEnabled(false);
        mPane.setClipToPadding(false);
        // card of settings, then (About only) the credit for SmartTube written out on the page
        LinearLayout paneBody = new LinearLayout(c);
        paneBody.setOrientation(LinearLayout.VERTICAL);
        paneBody.addView(mCard, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        mCredit = text(c, c.getString(R.string.beacon_set_about_credit), 12.5f, false, 0xFFDDE2EE);
        mCredit.setLineSpacing(dp(3), 1f);
        mCredit.setPadding(dp(17), dp(16), dp(17), 0);
        mCredit.setVisibility(View.GONE);
        paneBody.addView(mCredit, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        mPane.addView(paneBody, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cardLp.topMargin = dp(16);
        right.addView(mPane, cardLp);

        mHint = text(c, "", 10.5f, false, MUTED);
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
        view.getViewTreeObserver().addOnGlobalFocusChangeListener(mFocusWatch);
    }

    private final Runnable mReleaseCheck = () -> {
        if (mRoot == null || !isOnPage(mRoot.findFocus())) {
            holdSections(false);
        }
    };

    /**
     * beacon: while focus is anywhere on this page, side-menu rebuilds (a setting that adds or
     * removes a section, account changes) wait; they run once focus leaves the page. A rebuild
     * recreates this page, which closed the open list and sent focus to the search bar.
     * Checked a moment later, because rebuilding the panel hands focus away for an instant.
     */
    private final android.view.ViewTreeObserver.OnGlobalFocusChangeListener mFocusWatch = (oldFocus, newFocus) -> {
        if (mRoot == null) {
            return;
        }
        if (isOnPage(newFocus)) {
            holdSections(true);
        } else {
            mRoot.removeCallbacks(mReleaseCheck);
            mRoot.postDelayed(mReleaseCheck, 150);
        }
    };

    private boolean isOnPage(View v) {
        if (v == null || mRoot == null) {
            return false;
        }
        View at = v;
        while (at != null) {
            if (at == mRoot) {
                return true;
            }
            android.view.ViewParent parent = at.getParent();
            at = parent instanceof View ? (View) parent : null;
        }
        return false;
    }

    private void holdSections(boolean hold) {
        Context c = getContext();
        if (c == null) {
            return;
        }
        if (hold) {
            BrowsePresenter.instance(c).beaconHoldSections(true);
        } else {
            // run outside of whatever focus change or teardown is in progress
            Context app = c.getApplicationContext();
            new android.os.Handler(android.os.Looper.getMainLooper())
                    .post(() -> BrowsePresenter.instance(app).beaconHoldSections(false));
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
                Object tag = paneFocusTag();
                showPreview(mShown);
                if (tag != null) {
                    focusPaneRow(tag);
                }
            }
        }
    }

    @Override
    public void onStop() {
        super.onStop();
        commitSection();
        holdSections(false);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        commitSection();
        if (mRoot != null) {
            mRoot.removeCallbacks(mReleaseCheck);
            mRoot.getViewTreeObserver().removeOnGlobalFocusChangeListener(mFocusWatch);
        }
        holdSections(false);
        mRoot = null;
        mContent = null;
        mPane = null;
        mCard = null;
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
                TextView h = text(c, c.getString(GROUP_TITLES[group]), 9, true, MUTED);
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
        row.addView(icon, new LinearLayout.LayoutParams(dp(15), dp(15)));

        TextView name = text(c, item.title, 12.5f, true, Color.WHITE);
        name.setTextColor(fg);
        name.setDuplicateParentStateEnabled(true);
        name.setSingleLine(true);
        name.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams nameLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        nameLp.setMarginStart(dp(12));
        row.addView(name, nameLp);

        TextView value = text(c, "", 9.5f, false, MUTED);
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
            if (hasFocus && !mRebuilding) {
                mLastFocused = v;
                commitSection();
                showPreview(item);
            }
        });
        row.setOnClickListener(v -> enterPane(item));
        row.setOnKeyListener((v, keyCode, event) -> {
            if (keyCode == KeyEvent.KEYCODE_DPAD_RIGHT) {
                if (event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0) {
                    enterPane(item);
                }
                return true;
            }
            // the browse page sends any Up straight to the top bar; move between rows ourselves
            if (keyCode == KeyEvent.KEYCODE_DPAD_UP || keyCode == KeyEvent.KEYCODE_DPAD_DOWN) {
                View next = neighbour(v, keyCode == KeyEvent.KEYCODE_DPAD_UP ? -1 : 1);
                if (next == null) {
                    // top row: a held Up stops here, a fresh press goes on to the top bar; last row: Down stays put
                    return keyCode == KeyEvent.KEYCODE_DPAD_DOWN || event.getRepeatCount() > 0;
                }
                if (event.getAction() == KeyEvent.ACTION_DOWN) {
                    next.requestFocus();
                }
                return true;
            }
            return false;
        });

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(28));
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
        if (mShown != item) {
            mExpanded = -1;
        }
        mShown = item;
        mHeadTitle.setText(item.title);
        mHeadDesc.setText(descFor(c, item));
        mHeadIcon.setImageDrawable(tinted(c, iconFor(item), Color.WHITE));
        mPane.scrollTo(0, 0);

        mSection = null;
        if ("accounts".equals(item.beaconKey)) {
            mSection = mAccountSection;
            if (mSection == null) {
                peek(item); // starts loading; the panel fills in when they arrive
            } else if (!mDirty) {
                mSectionFinish = new ArrayList<>(mAccountFinish);
            }
        } else if (item.onClick != null) {
            boolean hadBackup = BackupSettingsPresenter.hasInstance();
            AppDialogPresenter p = AppDialogPresenter.instance(c);
            mSection = p.beaconCapture(item.onClick);
            if (!mDirty) {
                mSectionFinish = p.beaconCapturedFinish();
            }
            if (!hadBackup && BackupSettingsPresenter.hasInstance()) {
                BackupSettingsPresenter.unhold();
            }
        }
        buildPane(c, item);
    }

    /** Rows for every setting of the section; OK changes it here (lists open in place). */
    private void buildPane(Context c, SettingsItem item) {
        // removing the focused row hands focus to the list for a moment; that must not rebuild
        // the panel again while this one is being built (it doubled every line)
        mRebuilding = true;
        try {
            mCard.removeAllViews();
        } finally {
            mRebuilding = false;
        }
        int shown = 0;
        if (mSection == null) {
            // accounts (loads first) or a section we can't build: read-only lines, OK opens it as before
            for (String[] line : peek(item)) {
                addPaneRow(c, line[0], line[1], 0, null, false, null);
                shown++;
            }
        } else {
            java.util.Set<String> seen = new java.util.HashSet<>();
            for (int ci = 0; ci < mSection.size(); ci++) {
                OptionCategory cat = mSection.get(ci);
                if (cat == null || cat.options == null || cat.options.isEmpty()) {
                    continue;
                }
                // never list the same setting twice
                CharSequence firstTitle = cat.options.get(0) != null ? cat.options.get(0).getTitle() : null;
                if (!seen.add(cat.type + "|" + cat.title + "|" + firstTitle)) {
                    continue;
                }
                final int fci = ci;
                boolean single = cat.type == OptionCategory.TYPE_SINGLE_SWITCH
                        || (cat.type == OptionCategory.TYPE_CHECKBOX_LIST && cat.options.size() == 1);
                if (single) {
                    OptionItem o = cat.options.get(0);
                    if (o == null || o.getTitle() == null) {
                        continue;
                    }
                    addPaneRow(c, clean(o.getTitle()), onOff(c, o.isSelected()), 0, "c" + ci, false, () -> {
                        toggle(c, o);
                        changed("c" + fci);
                    });
                    shown++;
                } else if (cat.type == OptionCategory.TYPE_SINGLE_BUTTON) {
                    OptionItem o = cat.options.get(0);
                    if (o == null || o.getTitle() == null) {
                        continue;
                    }
                    addPaneRow(c, clean(o.getTitle()), "", 0, "c" + ci, false, () -> {
                        mDirty = true;
                        o.onSelect(true);
                    });
                    shown++;
                } else if (cat.type == OptionCategory.TYPE_RADIO_LIST || cat.type == OptionCategory.TYPE_CHECKBOX_LIST
                        || cat.type == OptionCategory.TYPE_STRING_LIST) {
                    if (cat.title == null) {
                        continue;
                    }
                    String value = "";
                    int pickedIndex = cat.type == OptionCategory.TYPE_RADIO_LIST ? radioPick(cat) : -1;
                    if (pickedIndex >= 0) {
                        value = presetValue(c, cat, clean(cat.options.get(pickedIndex).getTitle()));
                    } else if (cat.type == OptionCategory.TYPE_CHECKBOX_LIST) {
                        int on = 0;
                        for (OptionItem o : cat.options) {
                            if (o != null && o.isSelected()) {
                                on++;
                            }
                        }
                        value = c.getString(R.string.beacon_set_n_on, on);
                    }
                    boolean open = mExpanded == ci;
                    addPaneRow(c, clean(cat.title), value, 0, "c" + ci, open, () -> {
                        mExpanded = mExpanded == fci ? -1 : fci;
                        buildPane(c, item);
                        focusPaneRow("c" + fci);
                        if (mExpanded == fci) {
                            scrollRowToTop("c" + fci);
                        }
                    });
                    shown++;
                    if (open) {
                        for (int oi = 0; oi < cat.options.size(); oi++) {
                            OptionItem o = cat.options.get(oi);
                            if (o == null || o.getTitle() == null) {
                                continue;
                            }
                            final String tag = "c" + ci + "o" + oi;
                            boolean ticked = cat.type == OptionCategory.TYPE_RADIO_LIST ? oi == pickedIndex : o.isSelected();
                            int mark = cat.type == OptionCategory.TYPE_STRING_LIST ? 0 : (ticked ? 1 : 2);
                            addPaneRow(c, presetValue(c, cat, clean(o.getTitle())), "", mark, tag, false, () -> {
                                if (cat.type == OptionCategory.TYPE_RADIO_LIST) {
                                    o.onSelect(true);
                                    mExpanded = -1;
                                    changed("c" + fci);
                                } else if (cat.type == OptionCategory.TYPE_CHECKBOX_LIST) {
                                    toggle(c, o);
                                    changed(tag);
                                } else {
                                    mDirty = true;
                                    o.onSelect(true);
                                }
                            });
                        }
                    }
                }
            }
        }
        mCard.setVisibility(shown > 0 ? View.VISIBLE : View.GONE);
        if (mCredit != null) {
            mCredit.setVisibility("about".equals(item.beaconKey) ? View.VISIBLE : View.GONE);
        }
        // room below the card so an open list's heading can scroll up to the top of the panel
        mPane.setPadding(0, 0, 0, mExpanded >= 0 ? getResources().getDisplayMetrics().heightPixels : 0);
        mHint.setText(mSection != null && shown > 0 ? R.string.beacon_set_press_ok : R.string.beacon_set_press_ok_open);
    }

    /**
     * One line of the panel. mark: 0 none, 1 selected (check), 2 not selected. action null = not focusable.
     */
    private void addPaneRow(Context c, String label, String value, int mark, Object tag, boolean open, Runnable action) {
        boolean option = mark != 0 || (tag instanceof String && ((String) tag).contains("o"));
        if (tag != null && mCard.findViewWithTag(tag) != null) {
            return;
        }
        if (mCard.getChildCount() > 0 && !option) {
            View rule = new View(c);
            rule.setBackgroundColor(0x12FFFFFF);
            mCard.addView(rule, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(0.5f))));
        }
        LinearLayout r = new LinearLayout(c);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setTag(tag);
        r.setPadding(dp(option ? 26 : 12), 0, dp(12), 0);
        ColorStateList fg = new ColorStateList(
                new int[][] {new int[] {android.R.attr.state_focused}, new int[] {}},
                new int[] {INK, Color.WHITE});
        ColorStateList fgMuted = new ColorStateList(
                new int[][] {new int[] {android.R.attr.state_focused}, new int[] {}},
                new int[] {0xFF4A5370, MUTED});
        if (action != null) {
            r.setFocusable(true);
            r.setClickable(true);
            GradientDrawable on = new GradientDrawable();
            on.setColor(PILL);
            on.setCornerRadius(dp(13));
            StateListDrawable bg = new StateListDrawable();
            bg.addState(new int[] {android.R.attr.state_focused}, on);
            bg.addState(new int[] {}, new GradientDrawable());
            r.setBackground(bg);
            r.setOnClickListener(v -> action.run());
            r.setOnKeyListener(this::onPaneKey);
        }
        if (mark != 0) {
            ImageView m = new ImageView(c);
            m.setDuplicateParentStateEnabled(true);
            Drawable d = ContextCompat.getDrawable(c, mark == 1 ? R.drawable.beacon_mi_check_circle : R.drawable.beacon_set_dot);
            if (d != null) {
                d = DrawableCompat.wrap(d.mutate());
                DrawableCompat.setTintList(d, mark == 1 ? fg : fgMuted);
                m.setImageDrawable(d);
            }
            LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(dp(13), dp(13));
            mlp.setMarginEnd(dp(10));
            r.addView(m, mlp);
        }
        TextView l = text(c, label, option ? 12.5f : 13.5f, false, Color.WHITE);
        l.setTextColor(fg);
        l.setDuplicateParentStateEnabled(true);
        l.setSingleLine(true);
        l.setEllipsize(TextUtils.TruncateAt.END);
        r.addView(l, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (!TextUtils.isEmpty(value)) {
            TextView v = text(c, value, 12, false, MUTED);
            v.setTextColor(fgMuted);
            v.setDuplicateParentStateEnabled(true);
            v.setSingleLine(true);
            v.setEllipsize(TextUtils.TruncateAt.END);
            v.setGravity(Gravity.END);
            v.setMaxWidth(dp(230));
            LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            vlp.setMarginStart(dp(14));
            r.addView(v, vlp);
        }
        if (action != null && mark == 0 && (open || isListRow(tag))) {
            ImageView chev = new ImageView(c);
            chev.setDuplicateParentStateEnabled(true);
            Drawable cd = ContextCompat.getDrawable(c, R.drawable.beacon_set_chevron);
            if (cd != null) {
                cd = DrawableCompat.wrap(cd.mutate());
                DrawableCompat.setTintList(cd, fgMuted);
                chev.setImageDrawable(cd);
            }
            chev.setRotation(open ? 270 : 90);
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(dp(11), dp(11));
            clp.setMarginStart(dp(6));
            r.addView(chev, clp);
        }
        mCard.addView(r, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(option ? 33 : 40)));
    }

    /**
     * Flips a switch or tick box. Any follow-up dialog the setting would open (e.g. the context menu's
     * "Position of ..." picker after ticking an item) is dropped: toggles just toggle here.
     * Password prompts and other non-dialog screens still show.
     */
    private static void toggle(Context c, OptionItem o) {
        AppDialogPresenter.instance(c).beaconCapture(() -> o.onSelect(!o.isSelected()));
    }

    /** Once laid out, scrolls the panel so this row sits at its top (an opened list then shows below it). */
    private void scrollRowToTop(Object tag) {
        if (mPane == null) {
            return;
        }
        mPane.getViewTreeObserver().addOnPreDrawListener(new android.view.ViewTreeObserver.OnPreDrawListener() {
            @Override
            public boolean onPreDraw() {
                if (mPane == null) {
                    return true;
                }
                mPane.getViewTreeObserver().removeOnPreDrawListener(this);
                View row = mCard != null ? mCard.findViewWithTag(tag) : null;
                if (row != null) {
                    mPane.smoothScrollTo(0, Math.max(0, mCard.getTop() + row.getTop() - dp(4)));
                }
                return true;
            }
        });
    }

    /** The option a radio list has picked: the last ticked one (Accounts always ticks "None" too). */
    private static int radioPick(OptionCategory cat) {
        int picked = -1;
        for (int i = 0; i < cat.options.size(); i++) {
            OptionItem o = cat.options.get(i);
            if (o != null && o.isSelected() && o.getTitle() != null) {
                picked = i;
            }
        }
        return picked;
    }

    /** A category row that opens a list in place (radio, checkbox or button list). */
    private boolean isListRow(Object tag) {
        if (!(tag instanceof String) || mSection == null) {
            return false;
        }
        String t = (String) tag;
        if (t.contains("o")) {
            return false;
        }
        try {
            OptionCategory cat = mSection.get(Integer.parseInt(t.substring(1)));
            return (cat.type == OptionCategory.TYPE_RADIO_LIST || cat.type == OptionCategory.TYPE_CHECKBOX_LIST
                    || cat.type == OptionCategory.TYPE_STRING_LIST) && cat.options.size() > 1;
        } catch (RuntimeException e) {
            return false;
        }
    }

    private String presetValue(Context c, OptionCategory cat, String value) {
        String presets = c.getString(com.liskovsoft.smartyoutubetv2.common.R.string.title_video_presets);
        String disabled = c.getString(com.liskovsoft.smartyoutubetv2.common.R.string.option_disabled);
        if (cat.title != null && presets.contentEquals(cat.title) && disabled.equals(value)) {
            return c.getString(R.string.beacon_set_auto);
        }
        return value;
    }

    /** A setting changed: rebuild from the saved values, keep focus on the same line, update the row value. */
    private void changed(String focusTag) {
        mDirty = true;
        mPeeks.clear();
        mFirstLine.clear();
        refreshRowValues();
        if (mShown != null) {
            int scroll = mPane.getScrollY();
            showPreview(mShown);
            mPane.scrollTo(0, scroll);
            focusPaneRow(focusTag);
        }
    }

    private boolean onPaneKey(View v, int keyCode, KeyEvent event) {
        switch (keyCode) {
            case KeyEvent.KEYCODE_DPAD_LEFT:
                if (event.getAction() == KeyEvent.ACTION_DOWN) {
                    leavePane();
                }
                return true;
            case KeyEvent.KEYCODE_DPAD_RIGHT:
                return true;
            case KeyEvent.KEYCODE_BACK:
                if (event.getAction() == KeyEvent.ACTION_UP) {
                    leavePane();
                }
                return true;
            case KeyEvent.KEYCODE_DPAD_UP:
            case KeyEvent.KEYCODE_DPAD_DOWN: {
                int step = keyCode == KeyEvent.KEYCODE_DPAD_UP ? -1 : 1;
                int i = mCard.indexOfChild(v);
                if (event.getAction() == KeyEvent.ACTION_DOWN && i >= 0) {
                    for (i += step; i >= 0 && i < mCard.getChildCount(); i += step) {
                        View next = mCard.getChildAt(i);
                        if (next.isFocusable()) {
                            next.requestFocus();
                            break;
                        }
                    }
                }
                return true;
            }
            default:
                return false;
        }
    }

    /** OK or Right on a list row: into the panel (accounts and the like open as before). */
    private void enterPane(SettingsItem item) {
        if (mShown != item) {
            showPreview(item);
        }
        if (mSection == null || firstPaneRow() == null) {
            open(item);
            return;
        }
        Context c = getContext();
        String password = c != null ? GeneralData.instance(c).getSettingsPassword() : null;
        if (password == null) {
            focusFirstPaneRow();
        } else {
            SimpleEditDialog.showPassword(c, c.getString(R.string.enter_settings_password), null, newValue -> {
                if (Utils.passwordMatch(password, newValue)) {
                    focusFirstPaneRow();
                    return true;
                }
                return false;
            });
        }
    }

    private void leavePane() {
        mExpanded = -1;
        if (mLastFocused != null && mLastFocused.isAttachedToWindow()) {
            mLastFocused.requestFocus();
        }
    }

    /** Runs what the section's dialog runs when closed (e.g. restart for a new language), once per visit. */
    private void commitSection() {
        if (!mDirty) {
            return;
        }
        mDirty = false;
        List<Runnable> finish = mSectionFinish;
        mSectionFinish = new ArrayList<>();
        for (Runnable r : finish) {
            if (r != null) {
                try {
                    r.run();
                } catch (RuntimeException e) {
                    // a section's close step failing shouldn't take the page down
                }
            }
        }
    }

    private View firstPaneRow() {
        if (mCard == null) {
            return null;
        }
        for (int i = 0; i < mCard.getChildCount(); i++) {
            if (mCard.getChildAt(i).isFocusable()) {
                return mCard.getChildAt(i);
            }
        }
        return null;
    }

    private void focusFirstPaneRow() {
        View first = firstPaneRow();
        if (first != null) {
            first.requestFocus();
        }
    }

    private void focusPaneRow(Object tag) {
        if (mCard == null) {
            return;
        }
        View v = mCard.findViewWithTag(tag);
        if (v != null && v.isFocusable()) {
            v.requestFocus();
        } else {
            focusFirstPaneRow();
        }
    }

    private Object paneFocusTag() {
        if (mCard == null) {
            return null;
        }
        View f = mCard.findFocus();
        while (f != null && f.getParent() != mCard) {
            f = f.getParent() instanceof View ? (View) f.getParent() : null;
        }
        return f != null ? f.getTag() : null;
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
                    int pi = radioPick(cat);
                    OptionItem picked = pi >= 0 ? cat.options.get(pi) : null;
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
        // the Accounts dialog built from these accounts, for changing them in the panel
        AppDialogPresenter p = AppDialogPresenter.instance(c);
        mAccountSection = p.beaconCapture(() -> AccountSettingsPresenter.instance(c).beaconBuild(accounts));
        mAccountFinish = p.beaconCapturedFinish();
        if (mShown == item) {
            Object tag = paneFocusTag();
            int scroll = mPane != null ? mPane.getScrollY() : 0;
            showPreview(item);
            if (mPane != null) {
                mPane.scrollTo(0, scroll);
            }
            if (tag != null) {
                focusPaneRow(tag);
            }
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
        // ignore the slide the open side menu gives the page (it pushes the rows right), so the
        // panel keeps its resting place when the menu closes again
        for (android.view.ViewParent p = mRoot.getParent(); p instanceof View; p = p.getParent()) {
            at[0] -= Math.round(((View) p).getTranslationX());
        }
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
