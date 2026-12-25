package com.liskovsoft.smartyoutubetv2.common.beacon;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class BeaconThumbsShownTest {
    // 1080p: rows start 168 px from the left, grids get 90% of the screen, cards are 30 px apart
    private static final float ROW = 1920 - 168;
    private static final float GRID = 1728;
    private static final float GAP = 30;

    @Test
    public void stepsGoFromSixToTwoWithHalves() {
        assertArrayEquals(new float[] {6, 5.5f, 5, 4.5f, 4, 3.5f, 3, 2.5f, 2}, BeaconThumbsShown.getSteps(), 0);
        assertEquals("3", BeaconThumbsShown.format(3));
        assertEquals("3.5", BeaconThumbsShown.format(3.5f));
    }

    @Test
    public void rowsShowExactlyThatMany() {
        for (float shown : BeaconThumbsShown.getSteps()) {
            float card = BeaconThumbsShown.getRowCardWidth(ROW, GAP, shown, 1);
            int whole = (int) shown;
            float left = ROW - whole * (card + GAP); // room for the next card
            assertEquals(shown == whole ? 0 : (card + GAP) / 2, left, 0.01f);
        }
    }

    @Test
    public void gridsFillThePageWithWholeCards() {
        for (float shown : BeaconThumbsShown.getSteps()) {
            int columns = BeaconThumbsShown.getGridShown(shown);
            assertTrue(columns >= 3 && columns >= shown);
            for (int perVideo = 1; perVideo <= 2; perVideo++) {
                float card = BeaconThumbsShown.getGridCardWidth(GRID, GAP, shown, perVideo);
                assertEquals(GRID, columns * perVideo * (card + GAP), 0.01f);
            }
        }
        assertEquals(4, BeaconThumbsShown.getGridShown(3.5f));
        assertEquals(3, BeaconThumbsShown.getGridShown(2));
    }

    @Test
    public void channelListFitsNextToItsVideos() {
        for (float shown : BeaconThumbsShown.getSteps()) {
            int columns = BeaconThumbsShown.getGridShown(shown) - 1;
            float videos = columns * (BeaconThumbsShown.getGridCardWidth(GRID, GAP, shown, 1) + GAP);
            float list = BeaconThumbsShown.getChannelListWidth(GRID, GAP, shown) + GAP;
            assertTrue(list + videos <= GRID + 0.01f);
        }
        assertEquals(402, BeaconThumbsShown.getChannelListWidth(GRID, GAP, 3), 0.01f); // as before
    }

    @Test
    public void selectedCardStaysOnAWholePlace() {
        assertEquals(6, BeaconThumbsShown.getRowWholeCards(6, 1));
        assertEquals(3, BeaconThumbsShown.getRowWholeCards(3.5f, 1));
        assertEquals(7, BeaconThumbsShown.getRowWholeCards(3.5f, 2));
        assertEquals(1, BeaconThumbsShown.getRowFocusPlace(3)); // the middle one
        assertEquals(0, BeaconThumbsShown.getRowFocusPlace(2));
        assertEquals(2, BeaconThumbsShown.getRowFocusPlace(6));
    }

    @Test
    public void twoShortsPerVideo() {
        assertEquals(1, BeaconThumbsShown.getPerVideo(520, 520, 30));
        assertEquals(2, BeaconThumbsShown.getPerVideo(520, 240, 30));
        assertEquals(2, BeaconThumbsShown.getPerVideo(312, 144, 18)); // UI scale 0.6
    }

    @Test
    public void oldScaleBecomesTheClosestStep() {
        assertEquals(3, BeaconThumbsShown.fromOldScale(1.0f, 1), 0);
        assertEquals(3, BeaconThumbsShown.fromOldScale(1.1f, 1), 0);
        assertEquals(2, BeaconThumbsShown.fromOldScale(1.5f, 1), 0);
        assertEquals(6, BeaconThumbsShown.fromOldScale(0.5f, 1), 0);
        assertEquals(2, BeaconThumbsShown.normalize(0), 0);
        assertEquals(6, BeaconThumbsShown.normalize(99), 0);
    }
}
