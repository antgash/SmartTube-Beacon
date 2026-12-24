package com.liskovsoft.smartyoutubetv2.common.beacon;

import android.text.SpannableStringBuilder;
import android.text.Spanned;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * beacon: shortens the line under a card's title, so it fits in one line.<br/>
 * "NASA • 174K views • Streamed 1 day ago" becomes "NASA • 174K • Streamed 1d ago".<br/>
 * Only YouTube's English texts are changed, other languages stay as they are.
 */
public final class BeaconCardText {
    private static final String SPACE = "[\\s\\u00A0]";
    /** The whole part between two dots, so names like "5 views club" aren't touched */
    private static final Pattern VIEWS = Pattern.compile(
            "(?:^|•)" + SPACE + "*\\d[\\d.,]*" + SPACE + "?[KMB]?(" + SPACE + "+views?)(?=" + SPACE + "*(?:•|$))",
            Pattern.CASE_INSENSITIVE);
    /** The last part of the line. YouTube also has its own short form: 1y, 45m */
    private static final Pattern TIME = Pattern.compile(
            "(?:^|[\\s\\u00A0•])\\d+(" + SPACE + "*(seconds?|secs?|s|minutes?|mins?|m|hours?|hrs?|h|days?|d|weeks?|wks?|w|months?|mo|years?|yrs?|y))"
                    + SPACE + "+ago(?=" + SPACE + "*(?:•|$))",
            Pattern.CASE_INSENSITIVE);

    /** YouTube puts a dot or a wide gap between the parts of the line */
    private static final String GAP = "(?:" + SPACE + "*•|[\\s\\u00A0\\u2000-\\u200A\\u202F\\u3000]{2,}|[\\u2000-\\u200A\\u3000])";
    /** A gap, the end, or a view count right after the name */
    private static final Pattern NAME_END = Pattern.compile(
            GAP + "|" + SPACE + "+(?=[\\d.,]+[KMB]?" + SPACE + "+(?:views?|\\d+" + SPACE + "*[a-z]+" + SPACE + "+ago))|$",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern AND_MORE = Pattern.compile("^(.+?) and \\d+ more$");
    private static final String AND = " and ";

    /** Dots, spaces of any width and invisible marks */
    private static final String BLANK = "[\\s•·∙⋅\\p{Z}\\p{Cf}\\p{Co}]";
    /** The start of the line, or what is between two parts of it. A single space may be a part of a name. */
    private static final String BREAK = "(^|" + BLANK + "{2,}|[•·∙⋅])";
    private static final Pattern TIME_PART = Pattern.compile(
            BREAK + "((?:Streamed |Premiered )?\\d+(?:s|min|h|d|w|mo|yr)" + SPACE + "+ago)" + BLANK + "*$");
    /** YouTube writes view counts of that size as 1.9K or 1,976 */
    private static final Pattern YEAR = Pattern.compile("(?:18|19|20)\\d{2}");
    private static final Pattern VIEWS_PART = Pattern.compile(
            BREAK + "(No views|\\d[\\d.,]*" + SPACE + "?[KMB]?(?:" + SPACE + "+watching)?)" + BLANK + "*$",
            Pattern.CASE_INSENSITIVE);

    private BeaconCardText() {
    }

    public static CharSequence shorten(CharSequence text) {
        if (text == null || text.length() == 0) {
            return text;
        }

        CharSequence result = text;

        Matcher time = TIME.matcher(result);
        if (time.find()) {
            result = replace(result, time.start(1), time.end(1), shortUnit(time.group(2)));
        }

        Matcher views = VIEWS.matcher(result);
        if (views.find()) {
            result = replace(result, views.start(1), views.end(1), "");
        }

        return result;
    }

    /**
     * The channel part of the line, if it may hold more than one channel: "HBO Max and HBO" or
     * "Barack Obama and 3 more", but also a single channel like "Switch and Click". Otherwise null.
     */
    public static String getSharedName(CharSequence text) {
        if (text == null) {
            return null;
        }

        String name = getName(text);
        return name.indexOf(AND) > 0 ? name : null;
    }

    /**
     * The first channel, when the text alone is enough to tell. Otherwise null.
     */
    public static String getFirstChannel(String sharedName) {
        Matcher more = AND_MORE.matcher(sharedName);
        return more.find() ? more.group(1) : null;
    }

    /**
     * Leaves only the first channel in the line. Does nothing if the line doesn't start with that channel.
     */
    public static CharSequence keepFirstChannel(CharSequence text, String firstChannel) {
        if (text == null || firstChannel == null || firstChannel.isEmpty()) {
            return text;
        }

        String name = getName(text);
        return name.startsWith(firstChannel + AND) ? replace(text, firstChannel.length(), name.length(), "") : text;
    }

    /**
     * Where the time is in a shortened line: {end of the previous part, start, end}. Null if there's no time.
     */
    public static int[] findTime(CharSequence text) {
        return find(TIME_PART, text, text != null ? text.length() : 0);
    }

    /**
     * Where the view count is in a shortened line: {end of the previous part, start, end}. Null if there's none.
     */
    public static int[] findViews(CharSequence text) {
        int[] time = findTime(text);
        int[] views = find(VIEWS_PART, text, time != null ? time[0] : text != null ? text.length() : 0);
        // With no time after it, a lone number at the start or a movie's release year isn't a view count
        return views != null && time == null
                && (views[1] == 0 || YEAR.matcher(text.subSequence(views[1], views[2])).matches()) ? null : views;
    }

    private static int[] find(Pattern pattern, CharSequence text, int end) {
        if (text == null || end == 0) {
            return null;
        }

        Matcher matcher = pattern.matcher(text.subSequence(0, end));
        return matcher.find() ? new int[] {matcher.start(1), matcher.start(2), matcher.end(2)} : null;
    }

    private static String getName(CharSequence text) {
        Matcher end = NAME_END.matcher(text);
        return end.find() ? text.toString().substring(0, end.start()) : text.toString();
    }

    private static String shortUnit(String unit) {
        String name = unit.toLowerCase(Locale.US);
        if (name.startsWith("mo")) {
            return "mo";
        }
        switch (name.charAt(0)) {
            case 'm':
                return "min";
            case 'y':
                return "yr";
            default:
                return name.substring(0, 1); // s, h, d, w
        }
    }

    private static CharSequence replace(CharSequence text, int start, int end, String with) {
        if (text instanceof Spanned) { // keep icons and colors
            return new SpannableStringBuilder(text).replace(start, end, with);
        }
        return text.subSequence(0, start) + with + text.subSequence(end, text.length());
    }
}
