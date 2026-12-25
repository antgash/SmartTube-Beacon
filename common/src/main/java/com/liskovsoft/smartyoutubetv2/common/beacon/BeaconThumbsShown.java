package com.liskovsoft.smartyoutubetv2.common.beacon;

/**
 * beacon: card sizes for the "Thumbnails shown" setting (how many videos fit across the screen).<br/>
 * Rows like Home take halves: 3.5 is three whole videos and half of the next one. Full page grids can't scroll
 * sideways, so there a half counts as one more whole video, and they never show fewer than 3.
 */
public final class BeaconThumbsShown {
    public static final float DEFAULT = 3;
    private static final float MIN = 2;
    private static final float MAX = 6;
    private static final float STEP = 0.5f;
    private static final int MIN_GRID = 3;
    /** The channel list next to a grid stops shrinking here, so the names stay readable */
    private static final float MAX_CHANNEL_LIST = 4.5f;

    private BeaconThumbsShown() {
    }

    /** Biggest number (smallest thumbnails) first */
    public static float[] getSteps() {
        float[] steps = new float[(int) ((MAX - MIN) / STEP) + 1];
        for (int i = 0; i < steps.length; i++) {
            steps[i] = MAX - i * STEP;
        }
        return steps;
    }

    /** Nearest step */
    public static float normalize(float shown) {
        return Math.max(MIN, Math.min(MAX, Math.round(shown / STEP) * STEP));
    }

    /** The step closest to what the old "Video grid scale" and the UI scale showed on Home (544 px cards, 30 px apart) */
    public static float fromOldScale(float gridScale, float uiScale) {
        return normalize(1752 / (544 * gridScale * uiScale + 30));
    }

    public static String format(float shown) {
        return shown == (int) shown ? String.valueOf((int) shown) : String.valueOf(shown);
    }

    /** Videos across a full page */
    public static int getGridShown(float shown) {
        return Math.max(MIN_GRID, (int) Math.ceil(shown));
    }

    /** How many cards of this kind take the place of one video: 1 for videos, 2 for Shorts */
    public static int getPerVideo(float videoWidth, float cardWidth, float spacing) {
        return Math.max(1, Math.round((videoWidth + spacing) / (cardWidth + spacing)));
    }

    /**
     * @param rowWidth from the first card's left edge to the edge of the screen
     */
    public static float getRowCardWidth(float rowWidth, float spacing, float shown, int perVideo) {
        return rowWidth / (shown * perVideo) - spacing;
    }

    /** Whole cards in a row. The row stops here at its end, so the first card always lines up with the title. */
    public static int getRowWholeCards(float shown, int perVideo) {
        return Math.max(1, (int) (shown * perVideo));
    }

    /** Where the selected card stays while a row scrolls (0 is the first place): the middle, or the place before it */
    public static int getRowFocusPlace(int wholeCards) {
        return (wholeCards - 1) / 2;
    }

    public static float getGridCardWidth(float gridWidth, float spacing, float shown, int perVideo) {
        return gridWidth / (getGridShown(shown) * perVideo) - spacing;
    }

    /** Channel list next to a grid: a bit narrower than a video */
    public static float getChannelListWidth(float gridWidth, float spacing, float shown) {
        return gridWidth * 3 / (4 * Math.min(getGridShown(shown), MAX_CHANNEL_LIST)) - spacing;
    }
}
