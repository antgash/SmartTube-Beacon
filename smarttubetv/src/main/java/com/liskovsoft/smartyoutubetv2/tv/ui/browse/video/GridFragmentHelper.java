package com.liskovsoft.smartyoutubetv2.tv.ui.browse.video;

import android.content.Context;
import android.content.ContextWrapper;
import android.content.res.Resources;
import android.content.res.TypedArray;
import android.graphics.Rect;
import android.os.Build.VERSION;
import android.util.DisplayMetrics;
import android.util.Pair;
import android.view.WindowManager;

import androidx.leanback.widget.HorizontalGridView;

import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup;
import com.liskovsoft.smartyoutubetv2.common.app.views.ViewManager;
import com.liskovsoft.smartyoutubetv2.common.beacon.BeaconThumbsShown;
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.adapter.VideoGroupObjectAdapter;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.BrowseActivity;

import java.util.HashMap;
import java.util.Map;

public class GridFragmentHelper {
    private static final Map<Pair<Integer, String>, Pair<Integer, Integer>> sCardDimensPx = new HashMap<>();
    private static final Runnable sInvalidate = GridFragmentHelper::invalidate;
    private static final int MIN_ADAPTER_SIZE = 6;
    private static final int TYPE_ROW = 0;
    private static final int TYPE_BROWSE_ROW = 1;
    private static final int TYPE_GRID = 2;
    private static final int TYPE_CHANNEL_LIST = 3;

    private static void invalidate() {
        sCardDimensPx.clear();
    }

    /**
     * Max number of cards that could fit horizontally
     */
    public static int getMaxColsNum(Context context, int cardWidthResId) {
        Resources res = context.getResources();
        int slot = res.getDimensionPixelSize(cardWidthResId) + res.getDimensionPixelSize(R.dimen.grid_item_horizontal_spacing);

        return Math.max(1, (int) (getGridWidthPx(context) / slot));
    }

    /**
     * beacon: columns of a full page grid for the "Thumbnails shown" setting
     */
    public static int getGridColsNum(Context context, int cardWidthResId) {
        return BeaconThumbsShown.getGridShown(getThumbsShown(context)) * getPerVideo(context, cardWidthResId);
    }

    private static float getThumbsShown(Context context) {
        return MainUIData.instance(context).getThumbsShown();
    }

    private static int getPerVideo(Context context, int cardWidthResId) {
        Resources res = context.getResources();

        return BeaconThumbsShown.getPerVideo(res.getDimensionPixelSize(R.dimen.card_width),
                res.getDimensionPixelSize(cardWidthResId), res.getDimensionPixelSize(R.dimen.grid_item_horizontal_spacing));
    }

    /**
     * beacon: from a row's first card to the edge of the screen. The home screen has the side menu on the left.
     */
    private static float getRowWidthPx(Context context) {
        TypedArray ta = context.obtainStyledAttributes(new int[] {R.attr.browsePaddingStart});
        int start = ta.getDimensionPixelSize(0, 0);
        ta.recycle();

        if (isBrowseScreen(context)) {
            start += context.getResources().getDimensionPixelSize(R.dimen.beacon_rail_width);
        }

        return getScreenWidthPx(context) - start;
    }

    private static boolean isBrowseScreen(Context context) {
        while (context instanceof ContextWrapper) {
            if (context instanceof BrowseActivity) {
                return true;
            }
            context = ((ContextWrapper) context).getBaseContext();
        }

        return false;
    }

    /**
     * Screen width without the grid sides
     */
    private static float getGridWidthPx(Context context) {
        int displayWidthPx = getScreenWidthPx(context);

        // Get into consideration space from grid sides
        return displayWidthPx - displayWidthPx * 0.1f * MainUIData.instance(context).getUIScale();
    }

    private static int getScreenWidthPx(Context context) {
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

        return displayWidthPx;
    }

    /**
     * beacon: size of a card in a full page grid
     */
    public static Pair<Integer, Integer> getGridCardDimensPx(Context context, int cardWidthResId, int cardHeightResId) {
        return getCardDimensPx(context, cardWidthResId, cardHeightResId, TYPE_GRID);
    }

    /**
     * beacon: size of a card in a row that scrolls sideways
     */
    public static Pair<Integer, Integer> getRowCardDimensPx(Context context, int cardWidthResId, int cardHeightResId) {
        return getCardDimensPx(context, cardWidthResId, cardHeightResId, isBrowseScreen(context) ? TYPE_BROWSE_ROW : TYPE_ROW);
    }

    /**
     * beacon: a scrolled row moves by whole cards, so the first one always lines up with the row's title
     */
    public static void alignRow(HorizontalGridView row, int cardWidthResId, int cardHeightResId) {
        Context context = row.getContext();
        int spacing = context.getResources().getDimensionPixelSize(R.dimen.grid_item_horizontal_spacing);
        int width = getRowCardDimensPx(context, cardWidthResId, cardHeightResId).first;
        int cards = BeaconThumbsShown.getRowWholeCards(getThumbsShown(context), getPerVideo(context, cardWidthResId));
        // The row is as wide as the screen, also on the home screen, where it goes on past the right edge
        int paddingEnd = getScreenWidthPx(context) - row.getPaddingStart() - cards * (width + spacing) + spacing;

        row.setPaddingRelative(row.getPaddingStart(), row.getPaddingTop(), Math.max(0, paddingEnd), row.getPaddingBottom());
        row.setWindowAlignmentOffsetPercent(HorizontalGridView.WINDOW_ALIGN_OFFSET_PERCENT_DISABLED);
        row.setWindowAlignmentOffset(
                row.getPaddingStart() + BeaconThumbsShown.getRowFocusPlace(cards) * (width + spacing) + width / 2);
        row.setHideScrolledOut(true);
    }

    /**
     * beacon: undo {@link #alignRow}, a view could be reused by a row of another kind
     */
    public static void resetRow(HorizontalGridView row) {
        TypedArray ta = row.getContext().obtainStyledAttributes(new int[] {R.attr.browsePaddingEnd});
        int paddingEnd = ta.getDimensionPixelSize(0, 0);
        ta.recycle();

        row.setPaddingRelative(row.getPaddingStart(), row.getPaddingTop(), paddingEnd, row.getPaddingBottom());
        row.setWindowAlignmentOffsetPercent(50); // leanback's default
        row.setWindowAlignmentOffset(0);
        row.setHideScrolledOut(false);
    }

    /**
     * beacon: size of a card in the channel list next to a grid
     */
    public static Pair<Integer, Integer> getChannelListCardDimensPx(Context context, int cardWidthResId, int cardHeightResId) {
        return getCardDimensPx(context, cardWidthResId, cardHeightResId, TYPE_CHANNEL_LIST);
    }

    private static Pair<Integer, Integer> getCardDimensPx(Context context, int cardWidthResId, int cardHeightResId, int type) {
        Pair<Integer, String> key = new Pair<>(cardWidthResId, type + ":" + getThumbsShown(context));
        Pair<Integer, Integer> cardDimensPx = sCardDimensPx.get(key);
        if (cardDimensPx != null) {
            return cardDimensPx;
        }

        ViewManager.instance(context).addOnFinish(sInvalidate);

        cardDimensPx = getCardDimensPxInt(context, cardWidthResId, cardHeightResId, type);

        sCardDimensPx.put(key, cardDimensPx);

        return cardDimensPx;
    }

    private static Pair<Integer, Integer> getCardDimensPxInt(Context context, int cardWidthResId, int cardHeightResId, int type) {
        Resources res = context.getResources();

        float cardWidthPx = res.getDimensionPixelSize(cardWidthResId);
        float cardHeightPx = res.getDimensionPixelSize(cardHeightResId);
        float cardSpacingPx = res.getDimensionPixelSize(R.dimen.grid_item_horizontal_spacing);
        float shown = getThumbsShown(context);

        float width;
        if (type == TYPE_CHANNEL_LIST) {
            width = BeaconThumbsShown.getChannelListWidth(getGridWidthPx(context), cardSpacingPx, shown);
        } else if (type == TYPE_GRID) {
            width = BeaconThumbsShown.getGridCardWidth(
                    getGridWidthPx(context), cardSpacingPx, shown, getPerVideo(context, cardWidthResId));
        } else {
            width = BeaconThumbsShown.getRowCardWidth(
                    getRowWidthPx(context), cardSpacingPx, shown, getPerVideo(context, cardWidthResId));
            width = (float) Math.ceil(width); // or a sliver of the next card shows at the edge
        }

        float height = cardHeightPx * width / cardWidthPx;

        if (type == TYPE_CHANNEL_LIST) { // single column grids have a huge margin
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
            int minAdapterSize = context != null ? (int) Math.ceil(getThumbsShown(context)
                    * getPerVideo(context, group.isShorts() ? R.dimen.shorts_card_width : R.dimen.card_width)) : MIN_ADAPTER_SIZE;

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
