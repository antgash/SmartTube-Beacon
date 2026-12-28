package com.liskovsoft.leanbackassistant.beacon;

import android.content.Context;

import com.liskovsoft.leanbackassistant.channels.ChannelsProvider;
import com.liskovsoft.leanbackassistant.media.ClipService;
import com.liskovsoft.leanbackassistant.media.Playlist;
import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup;
import com.liskovsoft.mediaserviceinterfaces.data.MediaItem;
import com.liskovsoft.youtubeapi.service.YouTubeServiceManager;
import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.sharedutils.mylogger.Log;

import java.util.ArrayList;
import java.util.List;

/**
 * beacon: YouTube hands out a fresh Recommended list on every load, so the home screen channel (written by the
 * 15-minute background task) quickly stops matching what the app shows. Whenever the app's own Home section
 * loads its first row, that same list is written to the Recommended home screen channel (and Continue
 * watching, when that's on), so beacon's streaming row and Continue watching follow the app.
 */
public final class BeaconHomeRow {
    private static final String TAG = BeaconHomeRow.class.getSimpleName();
    private static String sLastSig;
    /** Held while the Recommended channel / Watch Next are written, by the app (here) or the background task. */
    public static final Object WRITE_LOCK = new Object();
    /** The app's Home has written the row in this process; the background task must not replace it. */
    private static volatile boolean sFromApp;

    /**
     * Whether the background task (app start, every 15 minutes) should leave the Recommended row alone. While the
     * app is running, its Home list is what's on screen, and the task's own YouTube fetch returns a different
     * list. Once Android ends the app, the task fills the row again, and the next Home load takes over.
     */
    public static boolean appOwnsRow() {
        return sFromApp;
    }

    /** Another account was chosen: the background task fills the row again until the app's Home has loaded for it. */
    public static synchronized void onAccountChange() {
        sFromApp = false;
        sLastSig = null;
    }

    private BeaconHomeRow() {}

    /** Titles to put in the row: the app's first page is often only 4-6, so more pages are fetched behind it. */
    private static final int WANTED = 15;

    /**
     * The videos the app actually shows from a page of the row. The app leaves out videos you've started or
     * finished and blocked channels from Home's first row; the same rule (VideoGroup.add) is applied here.
     */
    public interface Filter {
        List<MediaItem> visible(MediaGroup group);
    }

    public static synchronized void publishFromApp(Context context, MediaGroup group, Filter filter) {
        List<MediaItem> items = group != null && filter != null ? filter.visible(group) : null;
        if (context == null || items == null || items.isEmpty()) {
            return;
        }

        StringBuilder sig = new StringBuilder();
        for (MediaItem item : items) {
            sig.append(item.getVideoId()).append(',');
        }

        if (sig.toString().equals(sLastSig)) {
            return; // same list as last time: nothing to rewrite
        }

        sLastSig = sig.toString();
        final Context app = context.getApplicationContext();
        final List<MediaItem> copy = new ArrayList<>(items);
        final MediaGroup first = group;
        final int owner = BeaconAccountKey.currentRowOwner();

        new Thread(() -> {
            try {
                // The same row's next pages, in the app's order, so beacon gets more than the first handful.
                MediaGroup next = first;
                for (int i = 0; i < 3 && copy.size() < WANTED && next != null; i++) {
                    next = YouTubeServiceManager.instance().getContentService().continueGroup(next);
                    if (next != null && next.getMediaItems() != null) {
                        copy.addAll(filter.visible(next));
                    }
                }

                // Shorts are vertical and look out of place in a TV row
                List<MediaItem> keep = new ArrayList<>();
                for (MediaItem item : copy) {
                    if (item != null && !item.isShorts()) {
                        keep.add(item);
                    }
                }
                copy.clear();
                copy.addAll(keep);

                Playlist recommended = ClipService.instance(app).getRecommendedPlaylist();
                recommended.setClipsFromItems(copy);
                recommended.setRowOwner(owner);

                synchronized (WRITE_LOCK) {
                    if (owner != BeaconAccountKey.currentRowOwner()) {
                        return; // another account was chosen meanwhile
                    }

                    sFromApp = true;

                    if (Helpers.isATVChannelsSupported(app)) {
                        ChannelsProvider.createOrUpdateChannel(app, recommended);
                    }

                    BeaconWatchNext.publish(app, recommended);
                }
                Log.d(TAG, "Home screen Recommended row follows the app: " + copy.size() + " videos");
            } catch (Throwable e) {
                Log.e(TAG, "publishFromApp: " + e.getMessage());
            }
        }, "beacon-home-row").start();
    }
}
