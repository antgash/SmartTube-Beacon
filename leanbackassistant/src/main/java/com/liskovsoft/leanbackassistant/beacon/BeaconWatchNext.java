package com.liskovsoft.leanbackassistant.beacon;

import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build.VERSION;
import android.provider.BaseColumns;
import android.text.TextUtils;

import androidx.annotation.WorkerThread;
import androidx.tvprovider.media.tv.TvContractCompat;
import androidx.tvprovider.media.tv.WatchNextProgram;

import com.liskovsoft.leanbackassistant.media.Clip;
import com.liskovsoft.leanbackassistant.media.Playlist;
import com.liskovsoft.leanbackassistant.utils.AppUtil;
import com.liskovsoft.sharedutils.mylogger.Log;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * beacon: publishes the Recommended row to the system Continue watching row (Watch Next), so launchers such as
 * beacon, Google TV and the Android TV home screen can show it. Off by default: switched on in
 * Settings > General ("Recommended in Continue watching"). Turned off, our rows are removed.
 *
 * Only this app's own Watch Next rows are touched (the provider only shows an app its own rows), and only those
 * whose internal provider id starts with {@link #PREFIX}. A title the person removed from the launcher's row
 * (browsable = 0) is not put back. When the list of videos hasn't changed, nothing is rewritten, so the
 * engagement times stay put and the row doesn't jump ahead of other apps on every refresh.
 */
@SuppressWarnings("RestrictedApi")
public final class BeaconWatchNext {
    private static final String TAG = BeaconWatchNext.class.getSimpleName();
    private static final String PREFIX = "beacon_rec:";
    private static final int MAX_ITEMS = 10;
    private static final String PREFS = "beacon_ui";
    private static final String KEY_ENABLED = "watch_next_recommended";
    private static final String[] PROJECTION = {
            BaseColumns._ID,
            TvContractCompat.WatchNextPrograms.COLUMN_INTERNAL_PROVIDER_ID,
            TvContractCompat.WatchNextPrograms.COLUMN_BROWSABLE
    };

    private BeaconWatchNext() {
    }

    public static boolean isSupported() {
        return VERSION.SDK_INT >= 26;
    }

    public static boolean isEnabled(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_ENABLED, false);
    }

    /** Saves the switch. Turning it off clears our rows right away (on a background thread). */
    public static void setEnabled(Context context, boolean enabled) {
        Context app = context.getApplicationContext();
        app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_ENABLED, enabled).apply();

        if (!enabled && isSupported()) {
            new Thread(() -> clear(app), "BeaconWatchNextClear").start();
        }
    }

    /** Removes every Watch Next row this class published, including ones the person hid. */
    @WorkerThread
    public static void clear(Context context) {
        List<Long> rows = new ArrayList<>();

        try (Cursor cursor = context.getContentResolver().query(
                TvContractCompat.WatchNextPrograms.CONTENT_URI, PROJECTION, null, null, null)) {
            if (cursor != null) {
                while (cursor.moveToNext()) {
                    String id = cursor.isNull(1) ? null : cursor.getString(1);
                    if (id != null && id.startsWith(PREFIX)) {
                        rows.add(cursor.getLong(0));
                    }
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "Watch Next query failed: " + e.getMessage());
            return;
        }

        for (long row : rows) {
            delete(context, row);
        }
    }

    @WorkerThread
    public static void publish(Context context, Playlist playlist) {
        if (!isSupported()) {
            return;
        }

        if (!isEnabled(context)) {
            clear(context);
            return;
        }

        if (playlist == null) {
            return;
        }

        List<Clip> clips = playlist.getClips();

        if (clips == null || clips.isEmpty()) {
            // Fetch failed or signed out without recommendations: keep what's there rather than blank the row.
            Log.d(TAG, "No recommended clips. Keeping current Watch Next rows.");
            return;
        }

        List<Clip> wanted = new ArrayList<>();
        Set<String> wantedIds = new HashSet<>();
        Map<String, Long> removedByUser = new HashMap<>();
        List<Long> ourRows = new ArrayList<>();
        List<String> ourIds = new ArrayList<>();

        try (Cursor cursor = context.getContentResolver().query(
                TvContractCompat.WatchNextPrograms.CONTENT_URI, PROJECTION, null, null, null)) {
            if (cursor != null) {
                while (cursor.moveToNext()) {
                    String id = cursor.isNull(1) ? null : cursor.getString(1);
                    if (id == null || !id.startsWith(PREFIX)) {
                        continue;
                    }
                    if (cursor.getInt(2) == 0) {
                        removedByUser.put(id, cursor.getLong(0));
                    } else {
                        ourIds.add(id);
                        ourRows.add(cursor.getLong(0));
                    }
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "Watch Next query failed: " + e.getMessage());
            return;
        }

        for (Clip clip : clips) {
            if (wanted.size() >= MAX_ITEMS) {
                break;
            }
            String id = providerId(clip);
            if (id == null || clip.isLive() || TextUtils.isEmpty(clip.getTitle()) || removedByUser.containsKey(id)
                    || !wantedIds.add(id)) {
                continue;
            }
            wanted.add(clip);
        }

        // A removed title that's no longer recommended doesn't need its hidden row any more.
        Set<String> allIds = new HashSet<>();
        for (Clip clip : clips) {
            allIds.add(providerId(clip));
        }
        for (Map.Entry<String, Long> removed : removedByUser.entrySet()) {
            if (!allIds.contains(removed.getKey())) {
                delete(context, removed.getValue());
            }
        }

        if (wanted.isEmpty()) {
            return;
        }

        List<String> wantedOrder = new ArrayList<>();
        for (Clip clip : wanted) {
            wantedOrder.add(providerId(clip));
        }

        if (wantedOrder.equals(ourIds)) {
            Log.d(TAG, "Recommended unchanged. Watch Next left as is.");
            return;
        }

        // Replace our visible rows. Rows the person removed stay (browsable = 0) while still recommended, so they stay hidden.
        for (long row : ourRows) {
            delete(context, row);
        }

        // Newest engagement first: the first recommended video gets the latest time.
        long now = System.currentTimeMillis();
        for (int i = 0; i < wanted.size(); i++) {
            insert(context, wanted.get(i), now - i * 1000L);
        }

        Log.d(TAG, "Published " + wanted.size() + " recommended videos to Watch Next.");
    }

    private static void delete(Context context, long row) {
        try {
            context.getContentResolver().delete(TvContractCompat.buildWatchNextProgramUri(row), null, null);
        } catch (Exception e) {
            Log.e(TAG, "Watch Next delete failed: " + e.getMessage());
        }
    }

    private static void insert(Context context, Clip clip, long engagedAt) {
        Uri card = TextUtils.isEmpty(clip.getCardImageUrl()) ? null : Uri.parse(clip.getCardImageUrl());
        Intent intent = AppUtil.getInstance(context).createAppIntent(clip.getVideoUrl());

        if (intent == null) {
            return;
        }

        WatchNextProgram.Builder builder = new WatchNextProgram.Builder();
        builder.setWatchNextType(TvContractCompat.WatchNextPrograms.WATCH_NEXT_TYPE_NEXT)
                .setLastEngagementTimeUtcMillis(engagedAt)
                .setType(TvContractCompat.WatchNextPrograms.TYPE_CLIP)
                .setTitle(clip.getTitle())
                .setDescription(clip.getDescription())
                .setPosterArtUri(card)
                .setPosterArtAspectRatio(TvContractCompat.WatchNextPrograms.ASPECT_RATIO_16_9)
                .setThumbnailUri(card)
                .setThumbnailAspectRatio(TvContractCompat.WatchNextPrograms.ASPECT_RATIO_16_9)
                .setIntent(intent)
                .setInternalProviderId(providerId(clip))
                .setContentId(providerId(clip));

        if (clip.getDurationMs() > 0) {
            builder.setDurationMillis((int) clip.getDurationMs());
        }

        try {
            ContentValues values = builder.build().toContentValues();
            Uri uri = context.getContentResolver().insert(TvContractCompat.WatchNextPrograms.CONTENT_URI, values);
            if (uri == null || uri.equals(Uri.EMPTY)) {
                Log.e(TAG, "Watch Next insert failed");
            }
        } catch (Exception e) {
            Log.e(TAG, "Watch Next insert failed: " + e.getMessage());
        }
    }

    /** "beacon_rec:" + the video URL, so the same video keeps the same id across refreshes. */
    private static String providerId(Clip clip) {
        String url = clip.getVideoUrl();
        return TextUtils.isEmpty(url) ? null : PREFIX + url;
    }
}
