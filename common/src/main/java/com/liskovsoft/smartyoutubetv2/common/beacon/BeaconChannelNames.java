package com.liskovsoft.smartyoutubetv2.common.beacon;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import com.liskovsoft.sharedutils.mylogger.Log;
import com.liskovsoft.sharedutils.okhttp.OkHttpManager;

import org.json.JSONObject;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import okhttp3.Response;

/**
 * beacon: YouTube writes "HBO Max and HBO" on videos posted by two channels, which looks just like a single
 * channel called "Switch and Click". This asks YouTube once who the video's own channel is and remembers it.
 */
public final class BeaconChannelNames {
    private static final String TAG = BeaconChannelNames.class.getSimpleName();
    private static final String PREFS = "beacon_channel_names";
    private static final int MAX_NAMES = 500;
    private static final ExecutorService sExecutor = Executors.newSingleThreadExecutor();
    private static final Handler sHandler = new Handler(Looper.getMainLooper());
    /** Names that couldn't be looked up. Not asked again until the app restarts. */
    private static final Set<String> sFailed = new HashSet<>();

    public interface OnName {
        void onName(String firstChannel);
    }

    private BeaconChannelNames() {
    }

    /** The first channel if it's already known, otherwise null. */
    public static String getKnown(Context context, String sharedName) {
        String first = BeaconCardText.getFirstChannel(sharedName);
        return first != null ? first : prefs(context).getString(sharedName, null);
    }

    /** Call from the main thread. The callback comes on the main thread, and only if a name was found. */
    public static void find(Context context, String videoId, String sharedName, OnName callback) {
        if (videoId == null || sFailed.contains(sharedName)) {
            return;
        }

        Context app = context.getApplicationContext();
        sExecutor.execute(() -> {
            String name = prefs(app).getString(sharedName, null); // an earlier card may have asked already
            if (name == null) {
                name = load(videoId);
                // Anything that isn't at the start of the line can't be used
                if (name != null && (sharedName.equals(name) || sharedName.startsWith(name + " and "))) {
                    save(app, sharedName, name);
                } else {
                    name = null;
                }
            }

            String result = name;
            sHandler.post(() -> {
                if (result != null) {
                    callback.onName(result);
                } else {
                    sFailed.add(sharedName);
                }
            });
        });
    }

    private static String load(String videoId) {
        String url = "https://www.youtube.com/oembed?format=json&url="
                + Uri.encode("https://www.youtube.com/watch?v=" + videoId);
        try (Response response = OkHttpManager.instance().doGetRequest(url)) {
            if (response == null || !response.isSuccessful() || response.body() == null) {
                return null;
            }
            String name = new JSONObject(response.body().string()).optString("author_name");
            return name.isEmpty() ? null : name;
        } catch (Exception e) {
            Log.e(TAG, "Can't get the channel name: " + e);
            return null;
        }
    }

    private static void save(Context context, String sharedName, String name) {
        SharedPreferences prefs = prefs(context);
        SharedPreferences.Editor editor = prefs.edit();
        if (prefs.getAll().size() >= MAX_NAMES) {
            editor.clear();
        }
        editor.putString(sharedName, name).apply();
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
