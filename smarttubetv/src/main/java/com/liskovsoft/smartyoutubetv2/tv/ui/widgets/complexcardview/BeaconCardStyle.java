package com.liskovsoft.smartyoutubetv2.tv.ui.widgets.complexcardview;

import android.graphics.Outline;
import android.graphics.drawable.GradientDrawable;
import android.os.Build.VERSION;
import android.view.View;
import android.view.ViewOutlineProvider;
import com.liskovsoft.smartyoutubetv2.tv.R;

/**
 * beacon: TizenTube-style thumbnails. Rounded corners on the picture itself
 * (the text under it has no box) and a white ring around the focused one.
 */
public final class BeaconCardStyle {
    private BeaconCardStyle() {
    }

    public static void applyThumbStyle(View thumb) {
        if (thumb == null || VERSION.SDK_INT < 21) {
            return;
        }

        final float radius = thumb.getResources().getDimension(R.dimen.beacon_thumb_radius);
        thumb.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), radius);
            }
        });
        thumb.setClipToOutline(true);
    }

    public static void setThumbFocused(View thumb, boolean focused) {
        if (thumb == null || VERSION.SDK_INT < 23) {
            return;
        }

        if (!focused) {
            thumb.setForeground(null);
            return;
        }

        // One small drawable per view, made on first focus and reused after that
        Object tag = thumb.getTag(R.id.beacon_thumb_ring);
        GradientDrawable ring;
        if (tag instanceof GradientDrawable) {
            ring = (GradientDrawable) tag;
        } else {
            ring = new GradientDrawable();
            ring.setShape(GradientDrawable.RECTANGLE);
            ring.setCornerRadius(thumb.getResources().getDimension(R.dimen.beacon_thumb_radius));
            ring.setStroke(thumb.getResources().getDimensionPixelSize(R.dimen.beacon_thumb_focus_ring), 0xFFF1F1F1);
            ring.setColor(0x00000000);
            thumb.setTag(R.id.beacon_thumb_ring, ring);
        }
        thumb.setForeground(ring);
    }
}
