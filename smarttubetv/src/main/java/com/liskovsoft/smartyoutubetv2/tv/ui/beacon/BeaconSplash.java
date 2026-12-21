package com.liskovsoft.smartyoutubetv2.tv.ui.beacon;

import android.app.Activity;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

/**
 * beacon build: Lumen Tube logo splash shown over Home on the first launch.
 * <p>
 * Home is created and starts loading right away underneath; the splash only covers it. It lifts once the first
 * row has arrived (plus a short moment so the profile picture and thumbnails can draw), never before the logo
 * animation has finished and never later than {@link #MAX_MS}. Any key press lifts it at once.
 */
public final class BeaconSplash {
    private static final long MIN_MS = 1150;      // logo animation length
    private static final long IMAGE_GRACE_MS = 400; // after the first row arrives, time for images to draw
    private static final long MAX_MS = 2600;      // slow network: don't hold the user any longer
    private static final long FADE_MS = 250;
    private static BeaconSplash sCurrent;

    private final Activity mActivity;
    private final BeaconSplashView mView;
    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private final long mStartedAt = SystemClock.uptimeMillis();
    private final Runnable mDismiss = this::dismiss;
    private boolean mDismissing;

    private BeaconSplash(Activity activity) {
        mActivity = activity;
        mView = new BeaconSplashView(activity);
    }

    public static void show(Activity activity) {
        View content = activity.findViewById(android.R.id.content);
        if (!(content instanceof ViewGroup) || sCurrent != null) {
            return;
        }
        BeaconSplash splash = new BeaconSplash(activity);
        ((ViewGroup) content).addView(splash.mView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        splash.mHandler.postDelayed(splash.mDismiss, MAX_MS);
        sCurrent = splash;
    }

    /** Home has something to show: lift the splash once the logo has played. */
    public static void onContentReady() {
        BeaconSplash splash = sCurrent;
        if (splash == null || splash.mDismissing) {
            return;
        }
        long now = SystemClock.uptimeMillis();
        long at = Math.max(splash.mStartedAt + MIN_MS, now + IMAGE_GRACE_MS);
        splash.mHandler.removeCallbacks(splash.mDismiss);
        splash.mHandler.postDelayed(splash.mDismiss, Math.min(at, splash.mStartedAt + MAX_MS) - now);
    }

    public static void dismissNow() {
        if (sCurrent != null) {
            sCurrent.dismiss();
        }
    }

    /** Activity going away: drop the splash without animating. */
    public static void release(Activity activity) {
        BeaconSplash splash = sCurrent;
        if (splash != null && splash.mActivity == activity) {
            splash.mHandler.removeCallbacksAndMessages(null);
            splash.mView.stop();
            sCurrent = null;
        }
    }

    private void dismiss() {
        if (mDismissing) {
            return;
        }
        mDismissing = true;
        mHandler.removeCallbacks(mDismiss);
        mView.animate().alpha(0f).setDuration(FADE_MS).withEndAction(() -> {
            mView.stop();
            if (mView.getParent() instanceof ViewGroup) {
                ((ViewGroup) mView.getParent()).removeView(mView);
            }
            if (sCurrent == this) {
                sCurrent = null;
            }
        }).start();
    }
}
