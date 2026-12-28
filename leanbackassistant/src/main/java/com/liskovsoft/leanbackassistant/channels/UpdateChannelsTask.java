package com.liskovsoft.leanbackassistant.channels;

import android.content.Context;

import androidx.annotation.RequiresApi;

import com.liskovsoft.leanbackassistant.beacon.BeaconAccountKey;
import com.liskovsoft.leanbackassistant.beacon.BeaconHomeRow;
import com.liskovsoft.leanbackassistant.beacon.BeaconWatchNext;
import com.liskovsoft.leanbackassistant.media.ClipService;
import com.liskovsoft.leanbackassistant.media.Playlist;
import com.liskovsoft.leanbackassistant.recommendations.RecommendationsProvider;
import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.sharedutils.mylogger.Log;
import com.liskovsoft.sharedutils.prefs.GlobalPreferences;

@RequiresApi(21)
public class UpdateChannelsTask {
    private static final String TAG = UpdateChannelsTask.class.getSimpleName();
    private final Context mContext;
    private final GlobalPreferences mPrefs;
    private final ClipService mService;

    public UpdateChannelsTask(Context context) {
        mContext = context;

        Log.d(TAG, "Creating GlobalPreferences...");
        mPrefs = GlobalPreferences.instance(context);
        mService = ClipService.instance(context);
    }

    public void run() {
        updateChannels();
        updateRecommendations();
    }

    private void updateChannels() {
        // beacon: one Recommended fetch feeds both the home screen channel and Continue watching (Watch Next).
        // While the app's own Home has written that row (BeaconHomeRow), it is left alone so it keeps matching the app.
        Playlist recommended = BeaconHomeRow.appOwnsRow() ? null : fetchRecommended();

        // Recommended goes first: it's the row people have on their home screen, and after an account change they're
        // looking at it. Subscriptions and History each need their own fetches.
        try {
            synchronized (BeaconHomeRow.WRITE_LOCK) {
                if (recommended != null && !BeaconHomeRow.appOwnsRow() && Helpers.isATVChannelsSupported(mContext)) {
                    updateOrPublishChannel(recommended);
                }
            }
        } catch (Exception e) {
            Log.e(TAG, e.getMessage());
            e.printStackTrace();
        }

        try {
            synchronized (BeaconHomeRow.WRITE_LOCK) {
                if (recommended != null && !BeaconHomeRow.appOwnsRow()) {
                    BeaconWatchNext.publish(mContext, recommended);
                }
            }
        } catch (Exception e) {
            Log.e(TAG, e.getMessage());
            e.printStackTrace();
        }

        if (Helpers.isATVChannelsSupported(mContext)) {
            try {
                updateOrPublishChannel(mService.getSubscriptionsPlaylist());
                updateOrPublishChannel(mService.getHistoryPlaylist());
            } catch (Exception e) {
                Log.e(TAG, e.getMessage());
                e.printStackTrace();
            }
        }
    }

    /** Fetched before anything is locked or written. Null when the account keeps changing: the next run gets it. */
    private Playlist fetchRecommended() {
        for (int i = 0; i < 2; i++) {
            Playlist recommended = mService.getRecommendedPlaylist();
            recommended.setHomeRules(true);
            recommended.setRowOwner(BeaconAccountKey.currentRowOwner());

            try {
                recommended.getClips();
            } catch (Exception e) {
                Log.e(TAG, e.getMessage());
            }

            // Another account was chosen meanwhile (or the accounts were only just read): these may be the wrong videos
            if (recommended.getRowOwner() == BeaconAccountKey.currentRowOwner()) {
                return recommended;
            }
        }

        return null;
    }

    private void updateRecommendations() {
        if (Helpers.isATVRecommendationsSupported(mContext)) {
            try {
                updateOrPublishRecommendations(getSinglePreferredPlaylist());
            } catch (Exception e) {
                Log.e(TAG, e.getMessage());
                e.printStackTrace();
            }
        }
    }

    private Playlist getSinglePreferredPlaylist() {
        Playlist playlist = null;

        switch (mPrefs.getRecommendedPlaylistType()) {
            case GlobalPreferences.PLAYLIST_TYPE_RECOMMENDATIONS:
                playlist = mService.getRecommendedPlaylist();
                break;
            case GlobalPreferences.PLAYLIST_TYPE_SUBSCRIPTIONS:
                playlist = mService.getSubscriptionsPlaylist();
                break;
            case GlobalPreferences.PLAYLIST_TYPE_HISTORY:
                playlist = mService.getHistoryPlaylist();
                break;
        }

        return playlist;
    }

    private void updateOrPublishRecommendations(Playlist playlist) {
        Log.d(TAG, "Syncing recommended: " + playlist.getName());
        RecommendationsProvider.createOrUpdateRecommendations(mContext, playlist);
    }

    private void updateOrPublishChannel(Playlist playlist) {
        Log.d(TAG, "Syncing channel: " + playlist.getName());
        ChannelsProvider.createOrUpdateChannel(mContext, playlist);
    }
}
