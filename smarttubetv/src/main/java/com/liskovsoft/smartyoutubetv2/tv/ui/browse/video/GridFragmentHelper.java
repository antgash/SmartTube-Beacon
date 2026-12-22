package com.liskovsoft.smartyoutubetv2.tv.ui.browse.video;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.Rect;
import android.os.Build.VERSION;
import android.util.DisplayMetrics;
import android.util.Pair;
import android.view.WindowManager;

import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup;
import com.liskovsoft.smartyoutubetv2.common.app.views.ViewManager;
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.adapter.VideoGroupObjectAdapter;

import java.util.HashMap;
import java.util.Map;

public class GridFragmentHelper {
    private static final Map<Pair<Integer, Float>, Pair<Integer, Integer>> sCardDimensPx = new HashMap<>();
    private static final Runnable sInvalidate = GridFragmentHelper::invalidate;
    private static final int MIN_ADAPTER_SIZE = 6;
    private static final float MAX_GRID_SCALE = 1.0f;

    private static void invalidate() {
        sCardDimensPx.clear();
    }

    /**
     * beacon: full page grids don't grow past 1.0, so they keep at least 3 videos in a row. Rows (e.g. Home) do.
     */
    public static float getGridScale(Context context) {
        return Math.min(MainUIData.instance(context).getVideoGridScale(), MAX_GRID_SCALE);
    }

    /**
     * Max number of cards that could fit horizontally
     */
    public static int getMaxColsNum(Context context, int cardWidthResId) {
        return getMaxColsNum(context, cardWidthResId, 1.0f);
    }

    /**
     * Max number of cards that could fit horizontally
     */
    public static int getMaxColsNum(Context context, int cardWidthResId, float cardScale) {
        float cardSpacingPx = context.getResources().getDimensionPixelSize(R.dimen.grid_item_horizontal_spacing);

        return BeaconGridScale.getColumns(
                getGridWidthPx(context), context.getResources().getDimensionPixelSize(cardWidthResId), cardSpacingPx, cardScale);
    }

    /**
     * beacon: extra space to put on each side, so a grid that doesn't fill the screen stays in the middle
     */
    public static int getGridSideSpacePx(Context context, int cardWidthResId, int cardHeightResId, float cardScale) {
        float cardSpacingPx = context.getResources().getDimensionPixelSize(R.dimen.grid_item_horizontal_spacing);
        int columns = getMaxColsNum(context, cardWidthResId, cardScale);
        int cardWidth = getCardDimensPx(context, cardWidthResId, cardHeightResId, cardScale).first;

        return Math.max(0, (int) ((getGridWidthPx(context) - columns * (cardWidth + cardSpacingPx)) / 2));
    }

    /**
     * Screen width without the grid sides
     */
    private static float getGridWidthPx(Context context) {
        float uiScale = MainUIData.instance(context).getUIScale();

        Resources res = context.getResources();
        int displayWidthPx;

        // Take into the account screen orientation (e.g. when running on phone)
        if (VERSION.SDK_INT >= 30 && Helpers.isCutoutMode(context)) {
            // Take into the account screen cutout/notch area
            Rect bounds = context.getSystemService(WindowManager.class)
                    .getCurrentWindowMetrics().getBounds();

            displayWidthPx = Math.max(bounds.width(), bounds.height());
        } else {
            // Use regular display metrics
            DisplayMetrics displayMetrics = res.getDisplayMetrics();
            displayWidthPx = Math.max(displayMetrics.widthPixels, displayMetrics.heightPixels);
        }

        // Get into consideration space from grid sides
        return displayWidthPx - displayWidthPx * 0.1f * uiScale;
    }

    public static Pair<Integer, Integer> getCardDimensPx(Context context, int cardWidthResId, int cardHeightResId, float cardScale) {
        return getCardDimensPx(context, cardWidthResId, cardHeightResId, cardScale, false);
    }

    public static Pair<Integer, Integer> getCardDimensPx(Context context, int cardWidthResId, int cardHeightResId, float cardScale, boolean isSingleColumn) {
        Pair<Integer, Float> key = new Pair<>(cardWidthResId, cardScale);
        Pair<Integer, Integer> cardDimensPx = sCardDimensPx.get(key);
        if (cardDimensPx != null) {
            return cardDimensPx;
        }

        ViewManager.instance(context).addOnFinish(sInvalidate);

        cardDimensPx = getCardDimensPxInt(context, cardWidthResId, cardHeightResId, cardScale, isSingleColumn);

        sCardDimensPx.put(key, cardDimensPx);

        return cardDimensPx;
    }

    /**
     * beacon: the card follows the scale evenly. 1.0 is the size that fills the screen.
     */
    private static Pair<Integer, Integer> getCardDimensPxInt(Context context, int cardWidthResId, int cardHeightResId, float cardScale, boolean isSingleColumn) {
        Resources res = context.getResources();

        float cardWidthPx = res.getDimensionPixelSize(cardWidthResId);
        float cardHeightPx = res.getDimensionPixelSize(cardHeightResId);
        float cardSpacingPx = res.getDimensionPixelSize(R.dimen.grid_item_horizontal_spacing);

        float width = BeaconGridScale.getCardWidth(getGridWidthPx(context), cardWidthPx, cardSpacingPx, cardScale);
        float height = cardHeightPx * width / cardWidthPx;

        if (isSingleColumn) { // single column grids have a huge margin
            width -= res.getDimensionPixelSize(R.dimen.grid_horizontal_margin);
        }

        return new Pair<>((int) width, (int) height);
    }

    public interface RowFreezer {
        void freeze(boolean freeze);
    }

    public static VideoGroupObjectAdapter findRelatedAdapter(Context context, Map<Integer, VideoGroupObjectAdapter> mediaGroupAdapters, VideoGroup group, RowFreezer freezer) {
        if (group == null || mediaGroupAdapters == null) {
            return null;
        }

        int mediaGroupId = group.getId();

        VideoGroupObjectAdapter existingAdapter = mediaGroupAdapters.get(mediaGroupId);

        // Find out could we continue an existing one (vertical scroll YouTube layout)
        if (existingAdapter == null) {
            int minAdapterSize = context != null ? getMaxColsNum(
                    context, group.isShorts() ? R.dimen.shorts_card_width : R.dimen.card_width,
                    MainUIData.instance(context).getVideoGridScale()) : MIN_ADAPTER_SIZE;

            for (VideoGroupObjectAdapter adapter : mediaGroupAdapters.values()) {
                if (canMergeWithGroup(adapter, group)) {
                    // Remain other rows of the same type untitled (usually the such rows share the same titles)
                    group.setTitle(null);

                    if (adapter.size() < minAdapterSize && group.getSize() < minAdapterSize) {
                        int missingCount = minAdapterSize - adapter.size();
                        if (group.getSize() > missingCount) {
                            // Split the group to match 'minAdapterSize'
                            VideoGroup missingGroup = VideoGroup.from(group.getVideos().subList(0, missingCount));
                            missingGroup.setId(missingGroup.hashCode());
                            group.removeAllBefore(missingCount);
                            freezer.freeze(true);
                            adapter.add(missingGroup);
                            freezer.freeze(false);
                        } else {
                            existingAdapter = adapter; // continue inside a caller
                        }
                        break;
                    }
                }
            }
        }

        return existingAdapter;
    }

    private static boolean canMergeWithGroup(VideoGroupObjectAdapter adapter, VideoGroup group) {
        if (adapter.isEmpty())
            return false;

        VideoGroup lastGroup = adapter.getAll().get(adapter.size() - 1).getGroup();
        boolean matchedRowFound = lastGroup != null
                && lastGroup.getMediaGroup() != null
                && lastGroup.getMediaGroup().getNextPageKey() == null
                && group.getMediaGroup() != null
                && group.getMediaGroup().getNextPageKey() == null
                && lastGroup.getType() == group.getType()
                && lastGroup.isShorts() == group.isShorts()
                && (Helpers.equals(lastGroup.getTitle(), group.getTitle())
                    || lastGroup.getTitle() == null); // we could set title to null in the previous iteration
        return matchedRowFound;
    }
}
