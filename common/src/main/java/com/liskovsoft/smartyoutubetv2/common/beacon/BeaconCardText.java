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
