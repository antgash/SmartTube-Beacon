package com.liskovsoft.smartyoutubetv2.common.beacon;

import android.app.Activity;
import android.app.ActivityManager;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.os.Build;

/**
 * beacon build: gives each task its own name and icon for the TV's recent apps screen.
 * <p>
 * Without this, recents looks the name and icon up from the task's first activity (for example
 * {@code tv.ui.browse.BrowseActivity}). That lookup can fail in the recents screen (seen on Shield after
 * app updates), which then shows the raw class name and the generic green Android icon. A task description
 * set by the app itself is always used first, so the app's name and icon show every time.
 */
public final class RecentsCard {
    private RecentsCard() {
    }

    @SuppressWarnings("deprecation")
    public static void apply(Activity activity) {
        if (activity == null || Build.VERSION.SDK_INT < 21) {
            return;
        }
        try {
            PackageManager pm = activity.getPackageManager();
            ApplicationInfo info = activity.getApplicationInfo();
            String label = String.valueOf(info.loadLabel(pm));
            Drawable icon = info.loadIcon(pm);
            int size = Math.max(48, Math.min(512, (int) (96 * activity.getResources().getDisplayMetrics().density)));
            Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
            icon.setBounds(0, 0, size, size);
            icon.draw(new Canvas(bitmap));
            activity.setTaskDescription(new ActivityManager.TaskDescription(label, bitmap));
        } catch (Throwable ignored) {
            // Recents falls back to its own lookup.
        }
    }
}
