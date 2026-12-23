package com.liskovsoft.smartyoutubetv2.tv.ui.beacon;

import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.TypedArray;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.core.widget.ImageViewCompat;

import com.bumptech.glide.Glide;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.OptionItem;
import com.liskovsoft.smartyoutubetv2.common.beacon.BeaconMenu;
import com.liskovsoft.smartyoutubetv2.common.beacon.BeaconSounds;
import com.liskovsoft.smartyoutubetv2.common.misc.MotherActivity;
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData;
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData.ColorScheme;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.presenter.IconHeaderItemPresenter;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * beacon: long-press menu as a themed side sheet (Anthony picked mockup A, project files smarttube-longpress/).
 * Rounded panel on the right in the theme's colours: thumbnail (or channel picture / section icon), title and
 * info at the top, then the menu's buttons with icons, grouped under Watch / Channel / Hide / More. The focused
 * row gets the theme's side-menu pill. Buttons and their order come from SmartTube's own menu presenters
 * (see {@link BeaconMenu}); a button runs exactly what it ran in the stock dialog.
 */
public class BeaconMenuActivity extends MotherActivity {
    private static final int MUTED = 0xFF9A9EA8;
    private static final int TEXT = 0xFFE4E6EA;
    private static final int ICON = 0xFFC9CCD3;

    private static final int GROUP_TOP = 0; // no heading
    private static final int GROUP_WATCH = 1;
    private static final int GROUP_CHANNEL = 2;
    private static final int GROUP_HIDE = 3;
    private static final int GROUP_MOVE = 4;
    private static final int GROUP_MORE = 5;
    private static final int[] GROUP_ORDER = {GROUP_TOP, GROUP_WATCH, GROUP_CHANNEL, GROUP_HIDE, GROUP_MOVE, GROUP_MORE};

    private BeaconMenu.Data mData;
    private boolean mFinishRun;
    private int mPill = 0xFF4B505B;
    private int mGlow = 0xFF282C33;

    /** Icon + group for one of SmartTube's menu strings; formatted strings ("Add to %s") match by prefix. */
    private static final class Spec {
        final int icon;
        final int group;
        final String prefix;
        final String suffix;

        Spec(int icon, int group, String prefix, String suffix) {
            this.icon = icon;
            this.group = group;
            this.prefix = prefix;
            this.suffix = suffix;
        }
    }

    private final Map<String, Spec> mExact = new HashMap<>();
    private final List<Spec> mFormatted = new ArrayList<>();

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

        mData = BeaconMenu.current();
        if (mData == null || mData.items.isEmpty()) {
            finish();
            return;
        }

        readThemeColours();
        buildSpecs();

        FrameLayout root = new FrameLayout(this);
        root.setBackground(new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[] {0x40000000, 0x99000000}));
        root.setOnClickListener(v -> finish());

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setClickable(true);
        panel.setPadding(dp(12), dp(12), dp(12), dp(12));
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[] {mGlow, blend(mGlow, 0xFF000000, 0.35f), 0xFF121316});
        bg.setCornerRadius(dp(16));
        bg.setStroke(Math.max(1, dp(0.5f)), 0x10FFFFFF);
        panel.setBackground(bg);
        if (Build.VERSION.SDK_INT >= 21) {
            panel.setElevation(dp(12));
        }
        FrameLayout.LayoutParams plp = new FrameLayout.LayoutParams(dp(292), ViewGroup.LayoutParams.MATCH_PARENT, Gravity.END);
        plp.setMargins(dp(12), dp(12), dp(12), dp(12));
        root.addView(panel, plp);

        addHeader(panel);

        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setFillViewport(false);
        scroll.setClipToPadding(false);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(list, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        panel.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        View first = addRows(list);

        setContentView(root);
        BeaconSounds.open();

        if (first != null) {
            first.post(first::requestFocus);
        }
    }

    // ---------------------------------------------------------------- header

    private void addHeader(LinearLayout panel) {
        if (mData.kind == BeaconMenu.KIND_VIDEO) {
            ImageView thumb = new ImageView(this);
            thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
            thumb.setBackgroundColor(0x22FFFFFF);
            roundCorners(thumb, dp(9));
            panel.addView(thumb, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(268 * 9 / 16f)));
            loadImage(thumb, mData.imageUrl, false);

            TextView title = text(mData.title, 14, Color.WHITE, true);
            title.setMaxLines(2);
            title.setEllipsize(TextUtils.TruncateAt.END);
            title.setLineSpacing(0, 1.1f);
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            tlp.setMargins(dp(3), dp(8), dp(3), dp(3));
            panel.addView(title, tlp);

            if (!TextUtils.isEmpty(mData.subtitle)) {
                TextView sub = text(mData.subtitle.toString(), 10, MUTED, false);
                sub.setSingleLine(true);
                sub.setEllipsize(TextUtils.TruncateAt.END);
                LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                slp.setMargins(dp(3), 0, dp(3), dp(4));
                panel.addView(sub, slp);
            }
            return;
        }

        // channel or side menu section: round picture/icon with the name next to it
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(4), dp(2), dp(4), dp(10));

        FrameLayout disc = new FrameLayout(this);
        GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(mPill);
        disc.setBackground(circle);
        int size = dp(40);
        int icon = mData.kind == BeaconMenu.KIND_SECTION && mData.sectionResId > 0
                ? IconHeaderItemPresenter.beaconIcon(mData.sectionResId) : 0;
        if (icon > 0) {
            ImageView iv = new ImageView(this);
            iv.setImageResource(icon);
            ImageViewCompat.setImageTintList(iv, ColorStateList.valueOf(Color.WHITE));
            disc.addView(iv, new FrameLayout.LayoutParams(dp(19), dp(19), Gravity.CENTER));
        } else if (!TextUtils.isEmpty(mData.imageUrl)) {
            ImageView iv = new ImageView(this);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            disc.addView(iv, new FrameLayout.LayoutParams(size, size));
            loadImage(iv, mData.imageUrl, true);
        }
        row.addView(disc, new LinearLayout.LayoutParams(size, size));

        LinearLayout names = new LinearLayout(this);
        names.setOrientation(LinearLayout.VERTICAL);
        TextView title = text(mData.title, 15, Color.WHITE, true);
        title.setMaxLines(2);
        title.setEllipsize(TextUtils.TruncateAt.END);
        names.addView(title);
        CharSequence subtitle = mData.kind == BeaconMenu.KIND_SECTION ? getString(R.string.beacon_menu_section) : mData.subtitle;
        if (!TextUtils.isEmpty(subtitle)) {
            TextView sub = text(subtitle.toString(), 10, MUTED, false);
            sub.setSingleLine(true);
            sub.setEllipsize(TextUtils.TruncateAt.END);
            names.addView(sub);
        }
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        nlp.leftMargin = dp(10);
        row.addView(names, nlp);

        panel.addView(row, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    private void loadImage(ImageView view, String url, boolean circle) {
        if (TextUtils.isEmpty(url)) {
            return;
        }
        try {
            if (circle) {
                Glide.with(this).load(url).circleCrop().into(view);
            } else {
                Glide.with(this).load(url).centerCrop().into(view);
            }
        } catch (RuntimeException e) {
            // no picture is fine
        }
    }

    // ---------------------------------------------------------------- rows

    /** Adds the buttons grouped under their headings; returns the first row (gets focus). */
    private View addRows(LinearLayout list) {
        List<List<OptionItem>> groups = new ArrayList<>();
        List<List<Spec>> specs = new ArrayList<>();
        for (int i = 0; i < GROUP_ORDER.length; i++) {
            groups.add(new ArrayList<>());
            specs.add(new ArrayList<>());
        }

        for (OptionItem item : mData.items) {
            Spec spec = specFor(item.getTitle());
            int index = indexOf(spec != null ? spec.group : GROUP_MORE);
            groups.get(index).add(item);
            specs.get(index).add(spec);
        }

        View first = null;
        boolean anyAbove = false;
        for (int g = 0; g < GROUP_ORDER.length; g++) {
            List<OptionItem> items = groups.get(g);
            if (items.isEmpty()) {
                continue;
            }
            int label = labelFor(GROUP_ORDER[g]);
            if (label != 0) {
                TextView heading = text(getString(label).toUpperCase(), 8, MUTED, false);
                if (Build.VERSION.SDK_INT >= 21) {
                    heading.setLetterSpacing(0.12f);
                }
                heading.setPadding(dp(11), dp(anyAbove ? 9 : 3), dp(11), dp(4));
                list.addView(heading);
            } else if (anyAbove) {
                list.addView(new View(this), new LinearLayout.LayoutParams(1, dp(8)));
            }
            for (int i = 0; i < items.size(); i++) {
                View row = createRow(items.get(i), specs.get(g).get(i));
                list.addView(row, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(32)));
                if (first == null) {
                    first = row;
                }
            }
            anyAbove = true;
        }

        return first;
    }

    private View createRow(OptionItem item, Spec spec) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(11), 0, dp(11), 0);
        row.setFocusable(true);
        row.setClickable(true);

        GradientDrawable pill = new GradientDrawable();
        pill.setCornerRadius(dp(16));
        pill.setColor(mPill);

        ImageView icon = new ImageView(this);
        icon.setImageResource(spec != null ? spec.icon : R.drawable.beacon_mi_more);
        ImageViewCompat.setImageTintList(icon, ColorStateList.valueOf(ICON));
        row.addView(icon, new LinearLayout.LayoutParams(dp(14), dp(14)));

        TextView label = text(item.getTitle() != null ? item.getTitle().toString() : "", 12, TEXT, false);
        label.setSingleLine(true);
        label.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        llp.leftMargin = dp(10);
        row.addView(label, llp);

        row.setOnFocusChangeListener((v, hasFocus) -> {
            v.setBackground(hasFocus ? pill : null);
            label.setTextColor(hasFocus ? Color.WHITE : TEXT);
            label.setTypeface(hasFocus ? Typeface.create("sans-serif-medium", Typeface.NORMAL) : Typeface.DEFAULT);
            ImageViewCompat.setImageTintList(icon, ColorStateList.valueOf(hasFocus ? Color.WHITE : ICON));
        });
        row.setOnClickListener(v -> select(item));
        return row;
    }

    private void select(OptionItem item) {
        // same order as the stock dialog closing: old menu work is let go, then the button runs
        runFinish();
        finish();
        item.onSelect(true);
    }

    private void runFinish() {
        if (mFinishRun || mData == null) {
            return;
        }
        mFinishRun = true;
        for (Runnable runnable : mData.onFinish) {
            try {
                runnable.run();
            } catch (RuntimeException e) {
                e.printStackTrace();
            }
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        runFinish();
        BeaconMenu.release(mData);
    }

    // ---------------------------------------------------------------- icons and groups

    private void buildSpecs() {
        // watch / save
        put(com.liskovsoft.smartyoutubetv2.common.R.string.return_to_background_video, R.drawable.beacon_mi_play, GROUP_WATCH);
        put(com.liskovsoft.smartyoutubetv2.common.R.string.play_video, R.drawable.beacon_mi_play, GROUP_WATCH);
        put(com.liskovsoft.smartyoutubetv2.common.R.string.play_video_incognito, R.drawable.beacon_mi_play, GROUP_WATCH);
        put(com.liskovsoft.smartyoutubetv2.common.R.string.play_from_start, R.drawable.beacon_ic_restart, GROUP_WATCH);
        put(com.liskovsoft.smartyoutubetv2.common.R.string.play_next, R.drawable.beacon_mi_play_next, GROUP_WATCH);
        put(com.liskovsoft.smartyoutubetv2.common.R.string.add_to_playback_queue, R.drawable.beacon_ic_queue, GROUP_WATCH);
        put(com.liskovsoft.smartyoutubetv2.common.R.string.remove_from_playback_queue, R.drawable.beacon_ic_queue, GROUP_WATCH);
        put(com.liskovsoft.smartyoutubetv2.common.R.string.action_playback_queue, R.drawable.beacon_ic_queue, GROUP_WATCH);
        put(com.liskovsoft.smartyoutubetv2.common.R.string.set_stream_reminder, R.drawable.beacon_mi_bell, GROUP_WATCH);
        put(com.liskovsoft.smartyoutubetv2.common.R.string.unset_stream_reminder, R.drawable.beacon_mi_bell, GROUP_WATCH);
        put(com.liskovsoft.smartyoutubetv2.common.R.string.add_video_to_watch_later, R.drawable.beacon_ic_history, GROUP_WATCH);
        put(com.liskovsoft.smartyoutubetv2.common.R.string.dialog_add_to_playlist, R.drawable.beacon_mi_playlist_add, GROUP_WATCH);
        put(com.liskovsoft.smartyoutubetv2.common.R.string.dialog_add_to, R.drawable.beacon_mi_playlist_add, GROUP_WATCH);
        put(com.liskovsoft.smartyoutubetv2.common.R.string.dialog_remove_from, R.drawable.beacon_ic_playlists, GROUP_WATCH);
        put(com.liskovsoft.smartyoutubetv2.common.R.string.add_video_to_new_playlist, R.drawable.beacon_ic_plus, GROUP_WATCH);
        put(com.liskovsoft.smartyoutubetv2.common.R.string.create_playlist, R.drawable.beacon_ic_plus, GROUP_WATCH);
        put(com.liskovsoft.smartyoutubetv2.common.R.string.save_playlist, R.drawable.beacon_mi_playlist_add, GROUP_WATCH);
        put(com.liskovsoft.smartyoutubetv2.common.R.string.remove_playlist, R.drawable.beacon_ic_playlists, GROUP_WATCH);
        put(com.liskovsoft.smartyoutubetv2.common.R.string.remove_playlist_fmt, R.drawable.beacon_ic_playlists, GROUP_WATCH);
        put(com.liskovsoft.smartyoutubetv2.common.R.string.rename_playlist, R.drawable.beacon_mi_rename, GROUP_WATCH);
        put(com.liskovsoft.smartyoutubetv2.common.R.string.playlist_order, R.drawable.beacon_mi_sort, GROUP_WATCH);

        // channel
        put(com.liskovsoft.smartyoutubetv2.common.R.string.open_channel, R.drawable.beacon_mi_channel, GROUP_CHANNEL);
        put(com.liskovsoft.smartyoutubetv2.common.R.string.open_channel_uploads, R.drawable.beacon_mi_channel, GROUP_CHANNEL);
        put(com.liskovsoft.smartyoutubetv2.common.R.string.open_playlist, R.drawable.beacon_ic_playlists, GROUP_CHANNEL);
        put(com.liskovsoft.smartyoutubetv2.common.R.string.subscribe_to_channel, R.drawable.beacon_mi_bell, GROUP_CHANNEL);
        put(com.liskovsoft.smartyoutubetv2.common.R.string.unsubscribe_from_channel, R.drawable.beacon_mi_bell, GROUP_CHANNEL);
        put(com.liskovsoft.smartyoutubetv2.common.R.string.subscribe_unsubscribe_from_channel, R.drawable.beacon_mi_bell, GROUP_CHANNEL);
        put(com.liskovsoft.smartyoutubetv2.common.R.string.mark_channel_as_watched, R.drawable.beacon_mi_check_circle, GROUP_CHANNEL);

        // hide
        put(com.liskovsoft.smartyoutubetv2.common.R.string.not_interested, R.drawable.beacon_mi_eye_off, GROUP_HIDE);
        put(com.liskovsoft.smartyoutubetv2.common.R.string.not_recommend_channel, R.drawable.beacon_mi_person_minus, GROUP_HIDE);
        put(com.liskovsoft.smartyoutubetv2.common.R.string.dialog_block_channel, R.drawable.beacon_ic_blocked, GROUP_HIDE);
        put(com.liskovsoft.smartyoutubetv2.common.R.string.dialog_unblock_channel, R.drawable.beacon_ic_blocked, GROUP_HIDE);
        put(com.liskovsoft.smartyoutubetv2.common.R.string.remove_from_history, R.drawable.beacon_mi_trash, GROUP_HIDE);
        put(com.liskovsoft.smartyoutubetv2.common.R.string.remove_from_subscriptions, R.drawable.beacon_mi_person_minus, GROUP_HIDE);
        put(com.liskovsoft.smartyoutubetv2.common.R.string.mark_as_watched, R.drawable.beacon_mi_check_circle, GROUP_HIDE);
        put(com.liskovsoft.smartyoutubetv2.common.R.string.content_block_exclude_channel, R.drawable.beacon_ic_blocked, GROUP_HIDE);
        put(com.liskovsoft.smartyoutubetv2.common.R.string.content_block_stop_excluding_channel, R.drawable.beacon_ic_blocked, GROUP_HIDE);

        // side menu section
        put(com.liskovsoft.smartyoutubetv2.common.R.string.refresh_section, R.drawable.beacon_mi_refresh, GROUP_TOP);
        put(com.liskovsoft.smartyoutubetv2.common.R.string.unpin_from_sidebar, R.drawable.beacon_mi_unpin, GROUP_TOP);
        put(com.liskovsoft.smartyoutubetv2.common.R.string.mark_all_channels_watched, R.drawable.beacon_mi_check_circle, GROUP_TOP);
        put(com.liskovsoft.smartyoutubetv2.common.R.string.move_section_up, R.drawable.beacon_mi_arrow_up, GROUP_MOVE);
        put(com.liskovsoft.smartyoutubetv2.common.R.string.move_section_down, R.drawable.beacon_mi_arrow_down, GROUP_MOVE);
        put(com.liskovsoft.smartyoutubetv2.common.R.string.rename_section, R.drawable.beacon_mi_rename, GROUP_MOVE);

        // more
        put(com.liskovsoft.smartyoutubetv2.common.R.string.pin_channel, R.drawable.beacon_mi_pin, GROUP_MORE);
        put(com.liskovsoft.smartyoutubetv2.common.R.string.pin_playlist, R.drawable.beacon_mi_pin, GROUP_MORE);
        put(com.liskovsoft.smartyoutubetv2.common.R.string.action_video_info, R.drawable.beacon_mi_info, GROUP_MORE);
        put(com.liskovsoft.smartyoutubetv2.common.R.string.open_comments, R.drawable.beacon_mi_comment, GROUP_MORE);
        put(com.liskovsoft.smartyoutubetv2.common.R.string.share_link, R.drawable.beacon_mi_share, GROUP_MORE);
        put(com.liskovsoft.smartyoutubetv2.common.R.string.share_embed_link, R.drawable.beacon_mi_share, GROUP_MORE);
        put(com.liskovsoft.smartyoutubetv2.common.R.string.share_qr_link, R.drawable.beacon_mi_share, GROUP_MORE);
        put(com.liskovsoft.smartyoutubetv2.common.R.string.dialog_account_list, R.drawable.beacon_ic_guest, GROUP_MORE);
        put(com.liskovsoft.smartyoutubetv2.common.R.string.pause_history, R.drawable.beacon_ic_history, GROUP_MORE);
        put(com.liskovsoft.smartyoutubetv2.common.R.string.resume_history, R.drawable.beacon_ic_history, GROUP_MORE);
        put(com.liskovsoft.smartyoutubetv2.common.R.string.clear_history, R.drawable.beacon_mi_trash, GROUP_MORE);
        put(com.liskovsoft.smartyoutubetv2.common.R.string.check_for_updates, R.drawable.beacon_mi_refresh, GROUP_MORE);
    }

    private void put(int stringId, int icon, int group) {
        String marker = "\u0001";
        String text;
        try {
            text = getString(stringId, marker);
        } catch (RuntimeException e) {
            try {
                text = getString(stringId);
            } catch (RuntimeException e2) {
                return;
            }
        }
        int at = text.indexOf(marker);
        if (at < 0) {
            if (!mExact.containsKey(text)) {
                mExact.put(text, new Spec(icon, group, null, null));
            }
        } else {
            String prefix = text.substring(0, at);
            String suffix = text.substring(at + marker.length());
            if (!prefix.isEmpty() || !suffix.isEmpty()) {
                mFormatted.add(new Spec(icon, group, prefix, suffix));
            }
        }
    }

    private Spec specFor(CharSequence title) {
        if (title == null) {
            return null;
        }
        String text = title.toString();
        Spec spec = mExact.get(text);
        if (spec != null) {
            return spec;
        }
        Spec best = null;
        int bestLength = -1;
        for (Spec f : mFormatted) {
            if (text.startsWith(f.prefix) && text.endsWith(f.suffix)
                    && text.length() > f.prefix.length() + f.suffix.length()) {
                int length = f.prefix.length() + f.suffix.length();
                if (length > bestLength) {
                    best = f;
                    bestLength = length;
                }
            }
        }
        return best;
    }

    private static int indexOf(int group) {
        for (int i = 0; i < GROUP_ORDER.length; i++) {
            if (GROUP_ORDER[i] == group) {
                return i;
            }
        }
        return GROUP_ORDER.length - 1;
    }

    private static int labelFor(int group) {
        switch (group) {
            case GROUP_WATCH:
                return R.string.beacon_menu_watch;
            case GROUP_CHANNEL:
                return R.string.beacon_menu_channel;
            case GROUP_HIDE:
                return R.string.beacon_menu_hide;
            case GROUP_MOVE:
                return R.string.beacon_menu_move;
            case GROUP_MORE:
                return R.string.beacon_menu_more;
            default:
                return 0;
        }
    }

    // ---------------------------------------------------------------- helpers

    private void readThemeColours() {
        try {
            ColorScheme scheme = MainUIData.instance(this).getColorScheme();
            Context themed = new android.view.ContextThemeWrapper(this, scheme.browseThemeResId);
            TypedArray a = themed.obtainStyledAttributes(new int[] {R.attr.beaconRailPill, R.attr.beaconMenuPanel});
            mPill = a.getColor(0, mPill);
            mGlow = a.getColor(1, mGlow);
            a.recycle();
        } catch (RuntimeException e) {
            // keep Charcoal colours
        }
    }

    private TextView text(CharSequence value, float sp, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextColor(color);
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        view.setTypeface(bold ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        view.setIncludeFontPadding(false);
        return view;
    }

    private static void roundCorners(View view, int radius) {
        if (Build.VERSION.SDK_INT < 21) {
            return;
        }
        view.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View v, Outline outline) {
                outline.setRoundRect(0, 0, v.getWidth(), v.getHeight(), radius);
            }
        });
        view.setClipToOutline(true);
    }

    private static int blend(int from, int to, float amount) {
        float keep = 1 - amount;
        int r = Math.round(Color.red(from) * keep + Color.red(to) * amount);
        int g = Math.round(Color.green(from) * keep + Color.green(to) * amount);
        int b = Math.round(Color.blue(from) * keep + Color.blue(to) * amount);
        return Color.rgb(r, g, b);
    }

    private int dp(float value) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, getResources().getDisplayMetrics()));
    }
}
