package com.liskovsoft.smartyoutubetv2.tv.ui.browse.video;

/**
 * beacon: card sizes for the "Video grid scale" setting.<br/>
 * Stretching the cards to fill the row made nearby scales look the same (0.8 - 1.0) and others jump (1.0 - 1.1).
 * Here only 1.0 is stretched, the other scales are a plain multiple of it.
 */
final class BeaconGridScale {
    /** Shrink the cards by up to this much when that makes room for one more column */
    private static final float MAX_SHRINK = 0.06f;

    private BeaconGridScale() {
    }

    static int getColumns(float gridWidth, float cardWidth, float spacing, float scale) {
        float width = getScaledWidth(gridWidth, cardWidth, spacing, scale);
        int columns = Math.max(1, (int) (gridWidth / (width + spacing)));

        return scale != 1.0f && getFillWidth(gridWidth, spacing, columns + 1) >= width * (1 - MAX_SHRINK) ? columns + 1 : columns;
    }

    static float getCardWidth(float gridWidth, float cardWidth, float spacing, float scale) {
        int columns = getColumns(gridWidth, cardWidth, spacing, scale);

        return Math.min(getScaledWidth(gridWidth, cardWidth, spacing, scale), getFillWidth(gridWidth, spacing, columns));
    }

    private static float getScaledWidth(float gridWidth, float cardWidth, float spacing, float scale) {
        float columns = gridWidth / (cardWidth + spacing);

        return cardWidth * columns / Math.max(1, (int) columns) * scale;
    }

    /** Card width that makes this many columns take the whole row */
    private static float getFillWidth(float gridWidth, float spacing, int columns) {
        return gridWidth / columns - spacing;
    }
}
