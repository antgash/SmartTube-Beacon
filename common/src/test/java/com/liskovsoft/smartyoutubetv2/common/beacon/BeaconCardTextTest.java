package com.liskovsoft.smartyoutubetv2.common.beacon;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

@RunWith(RobolectricTestRunner.class)
public class BeaconCardTextTest {
    @Test
    public void shortensViewsAndTime() {
        check("Lofi Girl • 17M views • 3 years ago", "Lofi Girl • 17M • 3yr ago");
        check("NASA • 174K views • Streamed 1 day ago", "NASA • 174K • Streamed 1d ago");
        check("A • 1 view • 3 months ago", "A • 1 • 3mo ago");
        check("A • 1,234 views • 12 hours ago", "A • 1,234 • 12h ago");
        check("A • 1.2K\u00A0views • 45\u00A0minutes ago", "A • 1.2K • 45min ago");
        check("82K views • 2 weeks ago", "82K • 2w ago");
    }

    @Test
    public void normalizesShortTimes() {
        check("Switch and Click  1.3M  2w ago", "Switch and Click  1.3M  2w ago");
        check("gameranx • 796K • 1mo ago", "gameranx • 796K • 1mo ago");
        check("A • 5K • 1y ago", "A • 5K • 1yr ago");
        check("A • 5K • 45m ago", "A • 5K • 45min ago");
    }

    @Test
    public void leavesOtherTextAlone() {
        check("5 views club • No views", "5 views club • No views");
        check("NASA • 132 watching", "NASA • 132 watching");
        check("Канал • 17 тыс. просмотров • 3 года назад", "Канал • 17 тыс. просмотров • 3 года назад");
        check("", "");
        assertNull(BeaconCardText.shorten(null));
    }

    @Test
    public void keepsFirstChannel() {
        checkFirst("Barack Obama and 3 more • 4.4M • 4mo ago", null, "Barack Obama • 4.4M • 4mo ago");
        checkFirst("Barack Obama and 3 more    4.4M    4mo ago", null, "Barack Obama    4.4M    4mo ago");
        checkFirst("Barack Obama and 3 more 4.4M 4mo ago", null, "Barack Obama 4.4M 4mo ago");
        checkFirst("Bloomberg Television and Bloomberg Originals    1M    2d ago", "Bloomberg Television", "Bloomberg Television    1M    2d ago");
        checkFirst("Switch and Click and HBO • 1M", "Switch and Click", "Switch and Click • 1M");
        checkFirst("HBO Max and HBO", "HBO Max", "HBO Max");
    }

    @Test
    public void keepsSingleChannelsWithAnd() {
        checkFirst("Switch and Click    1.3M    2w ago", "Switch and Click", "Switch and Click    1.3M    2w ago");
        checkFirst("bald and bankrupt • 1M", "bald and bankrupt", "bald and bankrupt • 1M");
        checkFirst("Switch and Click • 1M", null, "Switch and Click • 1M"); // not known yet
        assertNull(BeaconCardText.getSharedName("Bloomberg Television • 1M • 2d ago"));
        assertNull(BeaconCardText.getSharedName(null));
    }

    private static void checkFirst(String text, String realName, String expected) {
        String first = BeaconCardText.getFirstChannel(BeaconCardText.getSharedName(text));
        assertEquals(expected, BeaconCardText.keepFirstChannel(text, first != null ? first : realName).toString());
    }

    private static void check(String text, String expected) {
        assertEquals(expected, BeaconCardText.shorten(text).toString());
    }
}
