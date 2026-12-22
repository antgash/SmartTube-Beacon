package com.liskovsoft.smartyoutubetv2.tv.ui.beacon;

import android.content.Context;
import android.util.AttributeSet;
import android.widget.FrameLayout;
import androidx.annotation.Nullable;
import com.liskovsoft.smartyoutubetv2.tv.R;

/**
 * beacon: fades its content out at the top edge, so rows scrolling up under a pinned title don't end in a hard cut.
 */
public class BeaconFadeTopLayout extends FrameLayout {
    private float mStrength;

    public BeaconFadeTopLayout(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);

        setWillNotDraw(false); // the system draws fading edges in draw(), which plain layouts skip
        setVerticalFadingEdgeEnabled(true);
        setFadingEdgeLength(getResources().getDimensionPixelSize(R.dimen.beacon_playlist_fade));
    }

    /**
     * @param strength 0 - no fade, 1 - full fade
     */
    public void setFadeStrength(float strength) {
        if (mStrength != strength) {
            mStrength = strength;
            invalidate();
        }
    }

    @Override
    protected float getTopFadingEdgeStrength() {
        return mStrength;
    }

    @Override
    protected float getBottomFadingEdgeStrength() {
        return 0;
    }
}
