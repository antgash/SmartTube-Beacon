package com.liskovsoft.leanbackassistant.beacon;

import android.content.Context;

import com.liskovsoft.leanbackassistant.channels.ChannelsProvider;
import com.liskovsoft.leanbackassistant.media.ClipService;
import com.liskovsoft.leanbackassistant.media.Playlist;
import com.liskovsoft.mediaserviceinterfaces.data.MediaItem;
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

    private BeaconHomeRow() {}

    public static synchronized void publishFromApp(Context context, List<MediaItem> items) {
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

        new Thread(() -> {
            try {
                Playlist recommended = ClipService.instance(app).getRecommendedPlaylist();
                recommended.setClipsFromItems(copy);

                synchronized (WRITE_LOCK) {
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
