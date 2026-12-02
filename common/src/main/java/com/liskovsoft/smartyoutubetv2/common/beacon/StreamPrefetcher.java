package com.liskovsoft.smartyoutubetv2.common.beacon;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.PlaybackPresenter;
import com.liskovsoft.youtubeapi.service.YouTubeServiceManager;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * beacon build: when a video tile stays focused for a moment, looks up its streams in the background, so that
 * pressing Select starts playback without waiting for YouTube's player lookup (usually the longest part of the wait).
 * <p>
 * The lookup lands in the app's own one-video stream cache (the same one used when the next video is preloaded),
 * so memory use stays flat. Skipped for live and upcoming videos, and while a video is playing or paused in the
 * player (that video owns the cache). Only one lookup runs at a time; a newly focused tile never queues behind it.
 */
public final class StreamPrefetcher {
    /** How long a tile must stay focused before its streams are looked up. */
    private static final long DWELL_MS = 900;
    private static final Handler sHandler = new Handler(Looper.getMainLooper());
    private static final ExecutorService sExecutor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "beacon-prefetch");
        t.setDaemon(true);
        t.setPriority(Thread.MIN_PRIORITY);
        return t;
    });
    private static final AtomicBoolean sBusy = new AtomicBoolean();
    private static Runnable sPending;

    private StreamPrefetcher() {
    }

    /** Called whenever a tile gets focus. Cheap: it only (re)arms a timer. */
    public static void onSelected(Context context, Video item) {
        if (sPending != null) {
            sHandler.removeCallbacks(sPending);
            sPending = null;
        }

        if (context == null || item == null || item.videoId == null || item.isLive || item.isUpcoming || item.isChannel()) {
            return;
        }

        final String videoId = item.videoId;
        sPending = () -> {
            sPending = null;
            // A video already in the cache comes straight back from it, so refocusing a tile costs nothing.
            if (isPlayerActive(context) || !sBusy.compareAndSet(false, true)) {
                return;
            }
            sExecutor.execute(() -> {
                try {
                    YouTubeServiceManager.instance().getMediaItemService().getFormatInfo(videoId);
                } catch (Throwable ignored) {
                    // A failed lookup is simply done again when the video is opened.
                } finally {
                    sBusy.set(false);
                }
            });
        };
        sHandler.postDelayed(sPending, DWELL_MS);
    }

    private static boolean isPlayerActive(Context context) {
        try {
            PlaybackPresenter p = PlaybackPresenter.instance(context);
            return p.getVideo() != null && p.isEngineInitialized();
        } catch (Throwable e) {
            return true;
        }
    }
}
