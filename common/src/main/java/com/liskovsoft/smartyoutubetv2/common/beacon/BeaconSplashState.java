package com.liskovsoft.smartyoutubetv2.common.beacon;

/**
 * beacon build: decides when the Lumen Tube logo splash plays.
 * <p>
 * Only on the first plain launch of the app process (launcher tap with no link). The splash covers Home while its
 * first row, profile picture and thumbnails load underneath. Links from other apps (beacon's Continue watching,
 * TV channel rows, voice search) never wait for it.
 */
public final class BeaconSplashState {
    private static boolean sDecided;
    private static boolean sPending;

    private BeaconSplashState() {
    }

    /** Plain launch: show the splash if nothing has opened in this process yet. */
    public static void requestOnFirstLaunch() {
        if (!sDecided) {
            sDecided = true;
            sPending = true;
        }
    }

    /** Any launch has been handled: later launches in this process skip the splash. */
    public static void markLaunched() {
        sDecided = true;
    }

    /** Home asks once whether to cover itself with the splash. */
    public static boolean takePending() {
        boolean pending = sPending;
        sPending = false;
        return pending;
    }
}
