/*
 * Copyright (C) 2017 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file except
 * in compliance with the License. You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software distributed under the License
 * is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express
 * or implied. See the License for the specific language governing permissions and limitations under
 * the License.
 */

package com.liskovsoft.leanbackassistant.media;

import androidx.tvprovider.media.tv.TvContractCompat;

import com.liskovsoft.googlecommon.common.helpers.ServiceHelper;
import com.liskovsoft.leanbackassistant.media.ClipService.GroupCallback;
import com.liskovsoft.mediaserviceinterfaces.ContentService;
import com.liskovsoft.mediaserviceinterfaces.ServiceManager;
import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup;
import com.liskovsoft.mediaserviceinterfaces.data.MediaItem;
import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.youtubeapi.service.YouTubeServiceManager;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class Playlist {
    private final String mName;
    private final String mDescription;
    private final String mVideoUri;
    private final String mBgImage;
    private final String mTitle;
    private final String mPlaylistId;
    private List<Clip> mClips;
    private boolean mChannelPublished;
    private long mChannelId = -1;
    private static final String DELIM = ",";
    private String mChannelKey;
    private String mProgramsKey;
    private String mPlaylistUrl;
    private int mLogoResId = -1;
    private final GroupCallback mCallback;
    private final boolean mIsDefault;
    private static final int MIN_PLAYLIST_SIZE = 40;
    /** beacon: Recommended is shown as soon as it can be, so it stops at the number of videos launchers show. */
    private static final int MIN_HOME_SIZE = 15;

    public Playlist(String name, String playlistId, GroupCallback callback) {
        this(name, playlistId, callback, false);
    }

    public Playlist(String name, String playlistId, GroupCallback callback, boolean isDefault) {
        this(name, Collections.emptyList(), playlistId, callback, isDefault);
    }

    public Playlist(String name, List<Clip> clips, String playlistId, GroupCallback callback, boolean isDefault) {
        mName = name;
        mTitle = "playlist title";
        mDescription = "playlist description";
        mVideoUri = "dsf";
        mBgImage = "asdf";
        mClips = clips;
        mPlaylistId = playlistId;
        mCallback = callback;
        mIsDefault = isDefault;
    }

    public String getName() {
        return mName;
    }

    public List<Clip> getClips() {
        if (mClips == null || mClips.isEmpty()) {
            mClips = createClips();
        }

        return mClips;
    }

    public String getDescription() {
        return mDescription;
    }

    public String getPlaylistId() {
        return mPlaylistId;
    }

    /**
     * Google TV fix: no dialog to set-up the channels.
     */
    public boolean isDefault() {
        return mIsDefault;
    }

    public boolean isChannelPublished() {
        return mChannelPublished;
    }

    public void setIsPublished(boolean channelPublished) {
        mChannelPublished = channelPublished;
    }

    public void setPublishedId(long id) {
        mChannelPublished = true;
        mChannelId = id;
    }

    public long getPublishedId() {
        return mChannelId;
    }

    public String toString() {
        return "Playlist { mName = '" + mName + "' mDescription = '" + mDescription
                + "' mVideoUri = '" + mVideoUri + "' mBgImage = '" + mBgImage + "' mTitle = '"
                + mTitle + "' mList = '" + mClips + "' mId = '" + mPlaylistId
                + "' mChannelPublished" + mChannelPublished + "'";
    }

    public String getPublishedClipsIds() {
        StringBuilder result = new StringBuilder();

        if (mClips != null) {
            for (Clip c : mClips) {
                long programId = c.getProgramId();

                if (programId == -1) { // not published
                    continue;
                }

                if (result.length() == 0) {
                    result.append(programId);
                } else {
                    result.append(DELIM);
                    result.append(programId);
                }

            }
        }

        return result.toString();
    }

    private static List<Long> parseClipIds(String clipsIds) {
        List<Long> result = new ArrayList<>();

        if (clipsIds != null && !clipsIds.isEmpty()) {
            String[] split = clipsIds.split(DELIM);

            for (String id : split) {
                result.add(Long.parseLong(id));
            }
        }

        return result;
    }

    public void restoreClipsIds(String clipsIds) {
        if (clipsIds != null && mClips != null) {
            List<Long> ids = parseClipIds(clipsIds);
            for (int i = 0; i < ids.size(); i++) {
                if (mClips.size() > i) { // avoid index of bound exception
                    Clip clip = mClips.get(i);
                    clip.setProgramId(ids.get(i));
                }
            }
        }
    }

    private int mRowOwner;

    /** beacon: whose account the videos are for (BeaconAccountKey.rowOwner), 0 when that isn't kept. */
    public void setRowOwner(int rowOwner) {
        mRowOwner = rowOwner;
    }

    public int getRowOwner() {
        return mRowOwner;
    }

    private boolean mHomeRules;

    /** beacon: apply the app's Home rules (see homeVisible) when this playlist fetches its own videos. */
    public void setHomeRules(boolean homeRules) {
        mHomeRules = homeRules;
    }

    /**
     * beacon: the videos SmartTube shows in Home's first row. Same rule as VideoGroup.isWatchedSuggestion (videos
     * you started and closed, or finished, are left out), plus no Shorts.
     */
    public static List<MediaItem> homeVisible(List<MediaItem> items) {
        List<MediaItem> result = new ArrayList<>();
        if (items == null) {
            return result;
        }
        for (MediaItem item : items) {
            if (item == null || item.isShorts()) {
                continue;
            }
            float watched = item.getPercentWatched();
            if (watched > 95 || watched == 10) { // 10 = Video.MIN_WATCHED_PERCENT
                continue;
            }
            result.add(item);
        }
        return result;
    }

    /**
     * beacon: fill the playlist with videos the app already loaded (its own Home > Recommended row), so the
     * home screen channel matches what was just on screen instead of waiting for the next background fetch.
     */
    public void setClipsFromItems(List<MediaItem> mediaItems) {
        List<MediaItem> items = new ArrayList<>(mediaItems);
        Helpers.removeDuplicates(items);
        mClips = convertToClips(items);
    }

    private List<Clip> createClips() {
        if (mCallback == null) {
            return null;
        }

        ServiceManager service = YouTubeServiceManager.instance();
        ContentService contentService = service.getContentService();
        MediaGroup selectedGroup = mCallback.call(contentService);

        if (selectedGroup != null) {
            List<MediaItem> mediaItems = selectedGroup.getMediaItems();
            List<Clip> clips;

            if (mediaItems != null && !mediaItems.isEmpty()) {
                loadMore(contentService, selectedGroup, mediaItems, mHomeRules);

                // Fix duplicated items inside ATV channels???
                Helpers.removeDuplicates(mediaItems);

                // beacon: the Recommended row leaves out what the app's own Home leaves out, also when this
                // background fetch fills it (after a reboot, before the app has opened)
                if (mHomeRules) {
                    mediaItems = homeVisible(mediaItems);
                }

                clips = convertToClips(mediaItems);
            } else {
                clips = new ArrayList<>();
            }

            return clips;
        }

        return null;
    }

    /** beacon: adds the row's next pages (3 at most) until there are enough videos. */
    public static void loadMore(ContentService contentService, MediaGroup first, List<MediaItem> mediaItems, boolean homeRules) {
        MediaGroup mediaGroup = first;

        for (int i = 0; i < 3; i++) {
            if (homeRules ? homeVisible(mediaItems).size() >= MIN_HOME_SIZE : mediaItems.size() >= MIN_PLAYLIST_SIZE) {
                break;
            }

            // Continue from the last page. Asking for the page after the first one each time brings the same videos again.
            mediaGroup = contentService.continueGroup(mediaGroup);

            if (mediaGroup == null || mediaGroup.getMediaItems() == null) {
                break;
            }

            mediaItems.addAll(mediaGroup.getMediaItems());
        }
    }

    @SuppressWarnings("RestrictedApi")
    private List<Clip> convertToClips(List<MediaItem> videos) {
        if (videos != null) {
            List<Clip> clips = new ArrayList<>();

            for (MediaItem v : videos) {
                clips.add(new Clip(
                        v.getTitle(),
                        Helpers.toString(v.getSecondTitle()),
                        v.getDurationMs(),
                        v.getBackgroundImageUrl(),
                        v.getCardImageUrl(),
                        ServiceHelper.videoIdToFullUrl(v.getVideoId()),
                        null,
                        false,
                        v.isLive(),
                        null,
                        Integer.toString(v.getId()),
                        null,
                        TvContractCompat.PreviewProgramColumns.ASPECT_RATIO_16_9));
            }

            return clips;
        }

        return null;
    }

    public void setChannelKey(String key) {
        mChannelKey = key;
    }

    public String getChannelKey() {
        return mChannelKey;
    }

    public void setProgramsKey(String key) {
        mProgramsKey = key;
    }

    public String getProgramsKey() {
        return mProgramsKey;
    }

    public String getPlaylistUrl() {
        return mPlaylistUrl;
    }

    public void setPlaylistUrl(String url) {
        mPlaylistUrl = url;
    }

    public int getLogoResId() {
        return mLogoResId;
    }

    public void setLogoResId(int resId) {
        mLogoResId = resId;
    }
}
