package com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.playerglue.tweaks;

import android.content.Context;
import android.graphics.Rect;
import android.util.AttributeSet;
import android.view.View;
import android.widget.HorizontalScrollView;

/**
 * beacon: holds the player button row. When more buttons are switched on than fit in the panel,
 * the row slides sideways to keep the focused button in view.
 */
public class BeaconControlsScroller extends HorizontalScrollView {
    public BeaconControlsScroller(Context context) {
        super(context);
        init();
    }

    public BeaconControlsScroller(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public BeaconControlsScroller(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        // HorizontalScrollView makes itself focusable; only the buttons should take focus.
        setFocusable(false);
        setHorizontalScrollBarEnabled(false);
        setSmoothScrollingEnabled(true);
        setOverScrollMode(View.OVER_SCROLL_NEVER);
    }

    /**
     * Let the button row pick the button (it remembers the last one, else play/pause)
     * instead of the scroll view's nearest-visible search.
     */
    @Override
    protected boolean onRequestFocusInDescendants(int direction, Rect previouslyFocusedRect) {
        View child = getChildCount() > 0 ? getChildAt(0) : null;
        return child != null && child.requestFocus(direction, previouslyFocusedRect);
    }
}
