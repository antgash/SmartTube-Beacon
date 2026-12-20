package com.liskovsoft.smartyoutubetv2.common.beacon;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.os.SystemClock;

import com.liskovsoft.smartyoutubetv2.common.app.models.data.BrowseSection;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.OptionCategory;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.OptionItem;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * beacon: long-press menus (video cards, channels, side menu sections) open in our themed side sheet
 * (Anthony picked mockup A, project files smarttube-longpress/) instead of SmartTube's plain dialog.
 *
 * A menu presenter calls {@link #requestVideo}/{@link #requestSection} right before it shows its dialog.
 * {@link com.liskovsoft.smartyoutubetv2.common.app.presenters.AppDialogPresenter#showDialog} then hands
 * the buttons to {@link #launch}, which opens BeaconMenuActivity (tv module). Anything that isn't a plain
 * list of buttons, or a menu opened from inside another dialog, keeps the stock dialog.
 */
public final class BeaconMenu {
    public static final int KIND_VIDEO = 0;
    public static final int KIND_CHANNEL = 1;
    public static final int KIND_SECTION = 2;

    private static final long REQUEST_TTL_MS = 5_000;
    private static final String ACTIVITY = "com.liskovsoft.smartyoutubetv2.tv.ui.beacon.BeaconMenuActivity";

    /** What the side sheet shows. */
    public static final class Data {
        public int kind;
        public CharSequence title;
        public CharSequence subtitle;
        public String imageUrl;
        public int sectionResId;
        public final List<OptionItem> items = new ArrayList<>();
        public final List<Runnable> onFinish = new ArrayList<>();
    }

    private static Data sRequest;
    private static long sRequestTime;
    private static Data sShown;

    private BeaconMenu() {
    }

    public static void requestVideo(Video video) {
        if (video == null) {
            return;
        }
        Data data = new Data();
        data.kind = video.isChannel() ? KIND_CHANNEL : KIND_VIDEO;
        data.title = video.getTitle();
        CharSequence second = video.getSecondTitle();
        data.subtitle = second != null && second.length() > 0 ? second : video.getAuthor();
        data.imageUrl = video.getCardImageUrl();
        request(data);
    }

    public static void requestSection(BrowseSection section, Video data) {
        if (section == null) {
            return;
        }
        Data d = new Data();
        d.kind = KIND_SECTION;
        d.title = section.getTitle();
        d.sectionResId = section.getResId();
        d.imageUrl = section.getIconUrl() != null ? section.getIconUrl() : data != null ? data.getCardImageUrl() : null;
        request(d);
    }

    private static void request(Data data) {
        sRequest = data;
        sRequestTime = SystemClock.elapsedRealtime();
    }

    /**
     * @return true when the menu went to the side sheet (the caller must not show its own dialog)
     */
    public static boolean launch(Context context, List<OptionCategory> categories, CharSequence title,
                                 Collection<Runnable> onFinish) {
        Data data = sRequest;
        boolean fresh = data != null && SystemClock.elapsedRealtime() - sRequestTime < REQUEST_TTL_MS;
        sRequest = null;

        if (!fresh || context == null || categories == null || categories.isEmpty()) {
            return false;
        }

        for (OptionCategory category : categories) {
            if (category == null || category.type != OptionCategory.TYPE_SINGLE_BUTTON
                    || category.options == null || category.options.size() != 1) {
                return false;
            }
        }

        for (OptionCategory category : categories) {
            data.items.add(category.options.get(0));
        }
        if (title != null && data.kind != KIND_SECTION) {
            data.title = title;
        }
        if (onFinish != null) {
            for (Runnable runnable : onFinish) {
                if (runnable != null) {
                    data.onFinish.add(runnable);
                }
            }
        }

        Intent intent = new Intent();
        intent.setClassName(context, ACTIVITY);
        if (!(context instanceof Activity)) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        }

        sShown = data;
        try {
            context.startActivity(intent);
        } catch (ActivityNotFoundException | SecurityException e) {
            sShown = null;
            return false;
        }

        return true;
    }

    /** For BeaconMenuActivity: the menu to show (null if there's none). */
    public static Data current() {
        return sShown;
    }

    /** For BeaconMenuActivity: forget the menu once it closes (its buttons hold on to screens). */
    public static void release(Data data) {
        if (sShown == data) {
            sShown = null;
        }
    }
}
