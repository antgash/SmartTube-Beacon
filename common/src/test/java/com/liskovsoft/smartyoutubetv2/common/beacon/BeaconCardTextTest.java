package com.liskovsoft.smartyoutubetv2.common.beacon;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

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

    @Test
    public void findsViewsAndTime() {
        checkParts("IGN • 3.5K • 35min ago", "IGN", "3.5K", "35min ago");
        checkParts("IGN     3.5K     35min ago", "IGN", "3.5K", "35min ago");
        checkParts("IGN\u2003\u20033.5K \u200E•\u200E 35min ago", "IGN", "3.5K", "35min ago");
        checkParts("NASA • 174K • Streamed 1d ago", "NASA", "174K", "Streamed 1d ago");
        checkParts("82K • 2w ago", "", "82K", "2w ago");
        checkParts("NASA • 132 watching", "NASA", "132 watching", null);
        checkParts("NASA • No views • 5s ago", "NASA", "No views", "5s ago");
        checkParts("Top 10 • 2d ago", "Top 10", null, "2d ago");
        checkParts("Studio 54", "Studio 54", null, null);
        checkParts("1984", "1984", null, null);
        checkParts("Drama • 1976", "Drama • 1976", null, null);
        checkParts("Drama     1976", "Drama     1976", null, null);
        checkParts("NASA • 1,976", "NASA", "1,976", null);
        checkParts("NASA • 976", "NASA", "976", null);
        checkParts("NASA • 1976 • 2d ago", "NASA", "1976", "2d ago");
        checkParts("Playlist • 50 videos", "Playlist • 50 videos", null, null);
        checkParts("Канал • 17 тыс. просмотров • 3 года назад", "Канал • 17 тыс. просмотров • 3 года назад", null, null);
        checkParts("", "", null, null);
        assertNull(BeaconCardText.findViews(null));
    }

    private static void checkParts(String text, String rest, String views, String time) {
        int[] v = BeaconCardText.findViews(text);
        int[] t = BeaconCardText.findTime(text);
        assertEquals(views, v != null ? text.substring(v[1], v[2]) : null);
        assertEquals(time, t != null ? text.substring(t[1], t[2]) : null);
        assertEquals(rest, text.substring(0, v != null ? v[0] : t != null ? t[0] : text.length()));
    }

    private static void checkFirst(String text, String realName, String expected) {
        String first = BeaconCardText.getFirstChannel(BeaconCardText.getSharedName(text));
        assertEquals(expected, BeaconCardText.keepFirstChannel(text, first != null ? first : realName).toString());
    }

    private static void check(String text, String expected) {
        assertEquals(expected, BeaconCardText.shorten(text).toString());
    }
}
