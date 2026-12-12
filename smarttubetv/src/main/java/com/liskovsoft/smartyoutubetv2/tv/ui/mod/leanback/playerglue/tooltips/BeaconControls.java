package com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.playerglue.tooltips;

import android.content.res.Resources;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import androidx.leanback.widget.Action;
import androidx.leanback.widget.PlaybackControlsRow;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.playerglue.tweaks.BeaconPlayerTheme;

/**
 * beacon: player buttons sit in one row, in groups:
 * channel | previous, play, next | like, dislike, playlist, queue, subscribe |
 * quality, speed, subtitles, repeat | everything else.
 */
public final class BeaconControls {
    public static final int GROUP_CHANNEL = 0;
    public static final int GROUP_TRANSPORT = 1;
    public static final int GROUP_SOCIAL = 2;
    public static final int GROUP_VIDEO = 3;
    public static final int GROUP_MORE = 4;

    private BeaconControls() {
    }

    public static int groupOf(Action action) {
        long id = action.getId();
        if (id == R.id.action_channel) {
            return GROUP_CHANNEL;
        }
        if (action instanceof PlaybackControlsRow.PlayPauseAction
                || action instanceof PlaybackControlsRow.SkipPreviousAction
                || action instanceof PlaybackControlsRow.SkipNextAction) {
            return GROUP_TRANSPORT;
        }
        if (id == R.id.action_thumbs_up || id == R.id.action_thumbs_down || id == R.id.action_playlist_add
                || id == R.id.action_playback_queue || id == R.id.action_subscribe) {
            return GROUP_SOCIAL;
        }
        if (id == R.id.lb_control_high_quality || id == R.id.action_video_speed
                || id == R.id.lb_control_closed_captioning || id == R.id.action_repeat) {
            return GROUP_VIDEO;
        }
        return GROUP_MORE;
    }

    /**
     * Sizes and backgrounds for one button. Called on every bind, so recycled views are reset.
     */
    static void style(View root, ImageView button, ImageView icon, Action action) {
        Resources res = root.getResources();
        int group = groupOf(action);
        boolean play = action instanceof PlaybackControlsRow.PlayPauseAction;

        root.setTag(R.id.beacon_ctl_group, group);
        root.setTag(R.id.beacon_ctl_play, play ? Boolean.TRUE : null);
        root.setTag(R.id.beacon_ctl_keep, group == GROUP_CHANNEL ? Boolean.TRUE : null);

        int size = res.getDimensionPixelSize(play ? R.dimen.beacon_ctl_play_size
                : group == GROUP_CHANNEL ? R.dimen.beacon_ctl_channel_size : R.dimen.beacon_ctl_size);
        int iconSize = res.getDimensionPixelSize(play ? R.dimen.beacon_ctl_play_icon
                : group == GROUP_CHANNEL ? R.dimen.beacon_ctl_channel_icon : R.dimen.beacon_ctl_icon);

        ViewGroup.LayoutParams lp = button.getLayoutParams();
        if (lp != null && (lp.width != size || lp.height != size)) {
            lp.width = size;
            lp.height = size;
            button.setLayoutParams(lp);
        }
        ViewGroup.LayoutParams ilp = icon.getLayoutParams();
        if (ilp != null && (ilp.width != iconSize || ilp.height != iconSize)) {
            ilp.width = iconSize;
            ilp.height = iconSize;
            icon.setLayoutParams(ilp);
        }

        button.setScaleType(ImageView.ScaleType.FIT_XY);
        button.setImageDrawable(BeaconPlayerTheme.focusSelector(button.getContext()));
        if (group == GROUP_TRANSPORT) {
            button.setBackground(BeaconPlayerTheme.softDisc(button.getContext()));
        } else {
            button.setBackground(null);
        }
    }
}
