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

                if (Helpers.isATVChannelsSupported(app)) {
                    ChannelsProvider.createOrUpdateChannel(app, recommended);
                }

                BeaconWatchNext.publish(app, recommended);
                Log.d(TAG, "Home screen Recommended row follows the app: " + copy.size() + " videos");
            } catch (Throwable e) {
                Log.e(TAG, "publishFromApp: " + e.getMessage());
            }
        }, "beacon-home-row").start();
    }
}
