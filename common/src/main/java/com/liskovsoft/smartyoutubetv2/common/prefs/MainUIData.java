package com.liskovsoft.smartyoutubetv2.common.prefs;

import android.annotation.SuppressLint;
import android.content.Context;
import android.os.Build;

import androidx.core.math.MathUtils;

import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.smartyoutubetv2.common.beacon.BeaconThumbsShown;
import com.liskovsoft.smartyoutubetv2.common.R;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.dialogs.menu.providers.ContextMenuManager;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.dialogs.menu.providers.ContextMenuProvider;
import com.liskovsoft.smartyoutubetv2.common.prefs.AppPrefs.ProfileChangeListener;
import com.liskovsoft.smartyoutubetv2.common.prefs.common.DataChangeBase;
import com.liskovsoft.smartyoutubetv2.common.utils.ClickbaitRemover;
import com.liskovsoft.smartyoutubetv2.common.utils.Utils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class MainUIData extends DataChangeBase implements ProfileChangeListener {
    private static final String MAIN_UI_DATA = "main_ui_data2";
    private static final String BEACON_STATIC_TITLES = "beacon_static_titles_v1";
    private static final String BEACON_ONE_LINE_SUBTITLES = "beacon_one_line_subtitles_v1";
    private static final String BEACON_THUMBS_SHOWN = "beacon_thumbs_shown";
    private static final String BEACON_CARD_TEXT_SCALE = "beacon_card_text_scale"; // own key, so upstream can add fields to MAIN_UI_DATA
    public static final int CARD_PREVIEW_DISABLED = 0;
    public static final int CARD_PREVIEW_MUTED = 1;
    public static final int CARD_PREVIEW_FULL = 2;
    public static final int CARD_SIZE_SMALL = 0;
    public static final int CARD_SIZE_MEDIUM = 1;
    public static final int CARD_SIZE_LARGE = 2;
    public static final int CHANNEL_SORTING_NEW_CONTENT = 0;
    public static final int CHANNEL_SORTING_NAME = 1;
    public static final int CHANNEL_SORTING_DEFAULT = 2;
    public static final int CHANNEL_SORTING_LAST_VIEWED = 3;
    public static final int CHANNEL_SORTING_NAME2 = 4;
    public static final int PLAYLISTS_STYLE_GRID = 0;
    public static final int PLAYLISTS_STYLE_ROWS = 1;
    public static final long MENU_ITEM_RECENT_PLAYLIST = 1;
    public static final long MENU_ITEM_ADD_TO_QUEUE = 1 << 1;
    public static final long MENU_ITEM_PIN_TO_SIDEBAR = 1 << 2;
    public static final long MENU_ITEM_SHARE_LINK = 1 << 3;
    public static final long MENU_ITEM_SELECT_ACCOUNT = 1 << 4;
    public static final long MENU_ITEM_NOT_INTERESTED = 1 << 5;
    public static final long MENU_ITEM_REMOVE_FROM_HISTORY = 1 << 6;
    public static final long MENU_ITEM_MOVE_SECTION_UP = 1 << 7;
    public static final long MENU_ITEM_MOVE_SECTION_DOWN = 1 << 8;
    public static final long MENU_ITEM_OPEN_DESCRIPTION = 1 << 9;
    public static final long MENU_ITEM_RENAME_SECTION = 1 << 10;
    public static final long MENU_ITEM_PLAY_VIDEO = 1 << 11;
    public static final long MENU_ITEM_SAVE_REMOVE_PLAYLIST = 1 << 12;
    public static final long MENU_ITEM_ADD_TO_PLAYLIST = 1 << 13;
    public static final long MENU_ITEM_SUBSCRIBE = 1 << 14;
    public static final long MENU_ITEM_CREATE_PLAYLIST = 1 << 15;
    public static final long MENU_ITEM_STREAM_REMINDER = 1 << 16;
    public static final long MENU_ITEM_ADD_TO_NEW_PLAYLIST = 1 << 17;
    public static final long MENU_ITEM_SHARE_EMBED_LINK = 1 << 18;
    public static final long MENU_ITEM_SHOW_QUEUE = 1 << 19;
    public static final long MENU_ITEM_PLAYLIST_ORDER = 1 << 20;
    public static final long MENU_ITEM_TOGGLE_HISTORY = 1 << 21;
    public static final long MENU_ITEM_CLEAR_HISTORY = 1 << 22;
    public static final long MENU_ITEM_UPDATE_CHECK = 1 << 23;
    public static final long MENU_ITEM_OPEN_CHANNEL = 1 << 24;
    public static final long MENU_ITEM_REMOVE_FROM_SUBSCRIPTIONS = 1 << 25;
    public static final long MENU_ITEM_PLAY_VIDEO_INCOGNITO = 1 << 26;
    public static final long MENU_ITEM_MARK_AS_WATCHED = 1 << 27;
    public static final long MENU_ITEM_EXCLUDE_FROM_CONTENT_BLOCK = 1 << 28;
    public static final long MENU_ITEM_OPEN_PLAYLIST = 1 << 29;
    public static final long MENU_ITEM_EXIT_FROM_PIP = 1 << 30;
    public static final long MENU_ITEM_OPEN_COMMENTS = 1L << 31;
    public static final long MENU_ITEM_SHARE_QR_LINK = 1L << 32;
    public static final long MENU_ITEM_PLAY_NEXT = 1L << 33;
    public static final long MENU_ITEM_RENAME_PLAYLIST = 1L << 34;
    public static final long MENU_ITEM_NOT_RECOMMEND_CHANNEL = 1L << 35;
    public static final long MENU_ITEM_PLAY_FROM_START = 1L << 36;
    public static final long MENU_ITEM_BLOCK_CHANNEL = 1L << 37;
    public static final long MENU_ITEM_ADD_TO_WATCH_LATER = 1L << 38;
    public static final int TOP_BUTTON_BROWSE_ACCOUNTS = 1;
    public static final int TOP_BUTTON_CHANGE_LANGUAGE = 1 << 1;
    public static final int TOP_BUTTON_SEARCH = 1 << 2;
    public static final int TOP_BUTTON_DEFAULT = TOP_BUTTON_SEARCH | TOP_BUTTON_BROWSE_ACCOUNTS;
    public static final long UI_TWEAK_ROUNDED_CORNERS = 1;
    public static final long MENU_ITEM_DEFAULT = MENU_ITEM_PIN_TO_SIDEBAR | MENU_ITEM_NOT_INTERESTED | MENU_ITEM_NOT_RECOMMEND_CHANNEL
            | MENU_ITEM_REMOVE_FROM_HISTORY | MENU_ITEM_BLOCK_CHANNEL | MENU_ITEM_MOVE_SECTION_UP | MENU_ITEM_MOVE_SECTION_DOWN
            | MENU_ITEM_RENAME_SECTION | MENU_ITEM_SAVE_REMOVE_PLAYLIST | MENU_ITEM_ADD_TO_PLAYLIST | MENU_ITEM_CREATE_PLAYLIST
            | MENU_ITEM_RENAME_PLAYLIST | MENU_ITEM_ADD_TO_NEW_PLAYLIST | MENU_ITEM_STREAM_REMINDER | MENU_ITEM_PLAYLIST_ORDER
            | MENU_ITEM_OPEN_CHANNEL | MENU_ITEM_REMOVE_FROM_SUBSCRIPTIONS | MENU_ITEM_PLAY_NEXT | MENU_ITEM_OPEN_PLAYLIST
            | MENU_ITEM_SUBSCRIBE | MENU_ITEM_CLEAR_HISTORY;
    private static final Long[] MENU_ITEM_DEFAULT_ORDER = {
            MENU_ITEM_EXIT_FROM_PIP, MENU_ITEM_PLAY_VIDEO, MENU_ITEM_PLAY_VIDEO_INCOGNITO, MENU_ITEM_PLAY_FROM_START, MENU_ITEM_REMOVE_FROM_HISTORY,
            MENU_ITEM_STREAM_REMINDER, MENU_ITEM_RECENT_PLAYLIST, MENU_ITEM_ADD_TO_WATCH_LATER, MENU_ITEM_ADD_TO_PLAYLIST, MENU_ITEM_CREATE_PLAYLIST,
            MENU_ITEM_RENAME_PLAYLIST, MENU_ITEM_ADD_TO_NEW_PLAYLIST, MENU_ITEM_NOT_INTERESTED, MENU_ITEM_NOT_RECOMMEND_CHANNEL, MENU_ITEM_BLOCK_CHANNEL,
            MENU_ITEM_REMOVE_FROM_SUBSCRIPTIONS, MENU_ITEM_MARK_AS_WATCHED, MENU_ITEM_PLAYLIST_ORDER, MENU_ITEM_PLAY_NEXT, MENU_ITEM_ADD_TO_QUEUE,
            MENU_ITEM_SHOW_QUEUE, MENU_ITEM_OPEN_CHANNEL, MENU_ITEM_OPEN_PLAYLIST, MENU_ITEM_SUBSCRIBE, MENU_ITEM_EXCLUDE_FROM_CONTENT_BLOCK,
            MENU_ITEM_PIN_TO_SIDEBAR, MENU_ITEM_SAVE_REMOVE_PLAYLIST, MENU_ITEM_OPEN_DESCRIPTION, MENU_ITEM_OPEN_COMMENTS, MENU_ITEM_SHARE_LINK,
            MENU_ITEM_SHARE_EMBED_LINK, MENU_ITEM_SHARE_QR_LINK, MENU_ITEM_SELECT_ACCOUNT, MENU_ITEM_TOGGLE_HISTORY, MENU_ITEM_CLEAR_HISTORY,
            MENU_ITEM_MOVE_SECTION_UP, MENU_ITEM_MOVE_SECTION_DOWN, MENU_ITEM_RENAME_SECTION, MENU_ITEM_UPDATE_CHECK
    };
    public static final long UI_TWEAK_DEFAULT = UI_TWEAK_ROUNDED_CORNERS;
    @SuppressLint("StaticFieldLeak")
    private static MainUIData sInstance;
    private final Context mContext;
    private final AppPrefs mPrefs;
    private boolean mIsCardMultilineTitleEnabled;
    private boolean mIsCardMultilineSubtitleEnabled;
    private boolean mIsCardTextAutoScrollEnabled;
    private int mCardTitleLinesNum;
    private float mUIScale;
    private float mVideoGridScale;
    private float mCardTextScale;
    private float mThumbsShown;
    private int mCardSize;
    private final List<ColorScheme> mColorSchemes = new ArrayList<>();
    private int mColorSchemeIndex;
    private int mChannelCategorySorting;
    private int mPlaylistsStyle;
    private boolean mIsUploadsOldLookEnabled;
    private boolean mIsUploadsAutoLoadEnabled;
    private float mCardTextScrollSpeed;
    private long mMenuItems;
    private int mTopButtons;
    private int mThumbQuality;
    private List<Long> mMenuItemsOrdered;
    private boolean mIsChannelsFilterEnabled;
    private boolean mIsChannelSearchBarEnabled;
    private boolean mIsPinnedChannelRowsEnabled;
    private int mCardPreviewType;
    private final Runnable mPersistStateInt = this::persistStateInt;
    private boolean mIsUnlocalizedTitlesEnabled;
    private long mUiTweaks;

    private MainUIData(Context context) {
        mContext = context;
        mPrefs = AppPrefs.instance(context);
        mPrefs.addListener(this);
        initColorSchemes();
        restoreState();
    }

    public static MainUIData instance(Context context) {
        if (sInstance == null) {
            sInstance = new MainUIData(context.getApplicationContext());
        }

        return sInstance;
    }

    public boolean isCardMultilineTitleEnabled() {
        return mIsCardMultilineTitleEnabled;
    }

    public void setCardMultilineTitleEnabled(boolean enable) {
        mIsCardMultilineTitleEnabled = enable;
        persistState();
    }

    public boolean isCardMultilineSubtitleEnabled() {
        return mIsCardMultilineSubtitleEnabled;
    }

    public void setCardMultilineSubtitleEnabled(boolean enable) {
        mIsCardMultilineSubtitleEnabled = enable;
        persistState();
    }

    public boolean isCardTextAutoScrollEnabled() {
        return mIsCardTextAutoScrollEnabled;
    }

    public void setCardTextAutoScrollEnabled(boolean enable) {
        mIsCardTextAutoScrollEnabled = enable;
        persistState();
    }

    public int getCardTitleLinesNum() {
        return mCardTitleLinesNum;
    }

    public void setCartTitleLinesNum(int lines) {
        mCardTitleLinesNum = lines;
        persistState();
    }

    public int getThumbQuality() {
        return mThumbQuality;
    }

    public void setThumbQuality(int quality) {
        mThumbQuality = quality;
        persistState();
    }

    public int getCardSize() {
        return Build.VERSION.SDK_INT <= 19 ? CARD_SIZE_MEDIUM : mCardSize;
    }

    public void setCardSize(int size) {
        mCardSize = size;
        persistState();
    }

    public float getCardScale() {
        switch (getCardSize()) {
            case CARD_SIZE_SMALL:
                return 0.75f;
            case CARD_SIZE_LARGE:
                return 1.25f;
            default:
                return 1.0f;
        }
    }

    public float getVideoGridScale() {
        // Fixing the bug with chaotic cards positioning on Android 4.4 devices.
        if (Build.VERSION.SDK_INT <= 19) {
            return 1.2f;
        }

        // Keep presets within the grid's 0.5x to 1.5x range. Allow for UI zoom
        // without shrinking a grid the user has already enlarged.
        float maxScale = 1.5f / Math.max(1.0f, mUIScale);
        return MathUtils.clamp(mVideoGridScale * getCardScale(), 0.5f, Math.max(mVideoGridScale, maxScale));
    }

    // Keep the numeric grid setting independent of the card size preset.
    public float getVideoGridScaleSetting() {
        return mVideoGridScale;
    }

    public void setVideoGridScaleSetting(float scale) {
        mVideoGridScale = scale;

        persistState();
    }

    /**
     * beacon: how many videos fit across the screen, 6 to 2 with halves. Replaces the video grid scale.
     */
    public float getThumbsShown() {
        // Android 4.4 can't place cards of other sizes (see above), the setting is hidden there
        return Build.VERSION.SDK_INT <= 19 ? 2.5f : mThumbsShown;
    }

    public void setThumbsShown(float shown) {
        mThumbsShown = shown;
        mPrefs.setProfileData(BEACON_THUMBS_SHOWN, String.valueOf(shown));
        onDataChange();
    }

    /**
     * beacon: size of the title and the line under it on video cards. 1.0 is the normal size.
     */
    public float getCardTextScale() {
        return mCardTextScale;
    }

    public void setCardTextScale(float scale) {
        mCardTextScale = scale;
        mPrefs.setProfileData(BEACON_CARD_TEXT_SCALE, String.valueOf(scale));
        onDataChange();
    }

    public float getUIScale() {
        return mUIScale;
    }

    public void setUIScale(float scale) {
        mUIScale = scale;

        persistState();
    }

    public List<ColorScheme> getColorSchemes() {
        return mColorSchemes;
    }

    public ColorScheme getColorScheme() {
        return mColorSchemes.get(mColorSchemeIndex);
    }

    public void setColorScheme(ColorScheme scheme) {
        mColorSchemeIndex = mColorSchemes.indexOf(scheme);
        persistState();
    }

    public int getChannelCategorySorting() {
        return mChannelCategorySorting;
    }

    public void setChannelCategorySorting(int type) {
        mChannelCategorySorting = type;
        persistState();
    }

    public int getPlaylistsStyle() {
        return mPlaylistsStyle;
    }

    public void setPlaylistsStyle(int type) {
        mPlaylistsStyle = type;
        persistState();
    }

    public boolean isUploadsOldLookEnabled() {
        return mIsUploadsOldLookEnabled;
    }

    public void setUploadsOldLookEnabled(boolean enable) {
        mIsUploadsOldLookEnabled = enable;
        persistState();
    }

    public boolean isChannelsFilterEnabled() {
        return mIsChannelsFilterEnabled;
    }

    public void setChannelsFilterEnabled(boolean enable) {
        mIsChannelsFilterEnabled = enable;
        persistState();
    }

    public boolean isPinnedChannelRowsEnabled() {
        return mIsPinnedChannelRowsEnabled;
    }

    public void setPinnedChannelRowsEnabled(boolean enable) {
        mIsPinnedChannelRowsEnabled = enable;
        persistState();
    }

    public boolean isChannelSearchBarEnabled() {
        return mIsChannelSearchBarEnabled;
    }

    public void setChannelSearchBarEnabled(boolean enable) {
        mIsChannelSearchBarEnabled = enable;
        persistState();
    }

    public boolean isUploadsAutoLoadEnabled() {
        return mIsUploadsAutoLoadEnabled;
    }

    public void setUploadsAutoLoadEnabled(boolean enable) {
        mIsUploadsAutoLoadEnabled = enable;
        persistState();
    }

    public float getCardTextScrollSpeed() {
        return mCardTextScrollSpeed;
    }

    public void setCardTextScrollSpeed(float factor) {
        mCardTextScrollSpeed = factor;

        setCardTextAutoScrollEnabled(true);

        persistState();
    }

    public boolean isMenuItemEnabled(long menuItems) {
        return (mMenuItems & menuItems) == menuItems;
    }

    public void setMenuItemEnabled(long menuItems) {
        mMenuItems |= menuItems;
        persistState();
    }

    public void setMenuItemDisabled(long menuItems) {
        mMenuItems &= ~menuItems;
        persistState();
    }

    public List<Long> getMenuItemsOrdered() {
        return Collections.unmodifiableList(mMenuItemsOrdered);
    }

    public int getMenuItemIndex(long menuItem) {
        return mMenuItemsOrdered.indexOf(menuItem);
    }

    public void setMenuItemIndex(int index, Long menuItem) {
        //int currentIndex = getMenuItemIndex(menuItem);
        //index = currentIndex < index ? index - 1 : index;

        mMenuItemsOrdered.remove(menuItem);

        if (index <= mMenuItemsOrdered.size()) {
            mMenuItemsOrdered.add(index, menuItem);
        } else {
            mMenuItemsOrdered.add(menuItem);
        }

        persistState();
    }

    public boolean isTopButtonEnabled(int button) {
        return (mTopButtons & button) == button;
    }

    public void setTopButtonEnabled(int button) {
        mTopButtons |= button;
        persistState();
    }

    public void setTopButtonDisabled(int button) {
        mTopButtons &= ~button;
        persistState();
    }

    public int getCardPreviewType() {
        return mCardPreviewType;
    }

    public void setCardPreviewType(int type) {
        mCardPreviewType = type;
        persistState();
    }

    public boolean isUnlocalizedTitlesEnabled() {
        return mIsUnlocalizedTitlesEnabled;
    }

    public void setUnlocalizedTitlesEnabled(boolean enabled) {
        mIsUnlocalizedTitlesEnabled = enabled;
        persistState();
    }

    public boolean isUiTweakEnabled(long uiTweaks) {
        return (mUiTweaks & uiTweaks) == uiTweaks;
    }

    public void setUiTweakEnabled(long uiTweaks) {
        mUiTweaks |= uiTweaks;
        persistState();
    }

    public void setUiTweakDisabled(long uiTweaks) {
        mUiTweaks &= ~uiTweaks;
        persistState();
    }

    private void initColorSchemes() {
        // beacon: our backgrounds are the only themes (Anthony, Dec 11). Upstream schemes and OLED variants removed.
        mColorSchemes.add(new ColorScheme(
                R.string.beacon_bg_charcoal,
                "App.Theme.Beacon.Charcoal.Player",
                "App.Theme.Beacon.Charcoal.Browse",
                "App.Theme.DarkGrey.Preferences",
                mContext));
        mColorSchemes.add(new ColorScheme(
                R.string.beacon_bg_midnight,
                "App.Theme.Beacon.Midnight.Player",
                "App.Theme.Beacon.Midnight.Browse",
                "App.Theme.DarkGrey.Preferences",
                mContext));
        mColorSchemes.add(new ColorScheme(
                R.string.beacon_bg_plum,
                "App.Theme.Beacon.Plum.Player",
                "App.Theme.Beacon.Plum.Browse",
                "App.Theme.DarkGrey.Preferences",
                mContext));
        mColorSchemes.add(new ColorScheme(
                R.string.beacon_bg_deep_teal,
                "App.Theme.Beacon.DeepTeal.Player",
                "App.Theme.Beacon.DeepTeal.Browse",
                "App.Theme.DarkGrey.Preferences",
                mContext));
        mColorSchemes.add(new ColorScheme(
                R.string.beacon_bg_wine,
                "App.Theme.Beacon.Wine.Player",
                "App.Theme.Beacon.Wine.Browse",
                "App.Theme.DarkGrey.Preferences",
                mContext));
        mColorSchemes.add(new ColorScheme(
                R.string.beacon_bg_espresso,
                "App.Theme.Beacon.Espresso.Player",
                "App.Theme.Beacon.Espresso.Browse",
                "App.Theme.DarkGrey.Preferences",
                mContext));
        mColorSchemes.add(new ColorScheme(
                R.string.beacon_bg_oled,
                "App.Theme.Beacon.Oled.Player",
                "App.Theme.Beacon.Oled.Browse",
                "App.Theme.DarkGrey.Preferences",
                mContext));
    }

    private void restoreState() {
        String data = mPrefs.getProfileData(MAIN_UI_DATA);

        String[] split = Helpers.splitData(data);

        //mIsCardAnimatedPreviewsEnabled = Helpers.parseBoolean(split, 0, true);
        mVideoGridScale = Math.round(Helpers.parseFloat(split, 1, 1.0f) * 10) / 10f; // beacon: 0.1 steps only (1.25 and 1.35 are gone)
        mUIScale = Helpers.parseFloat(split, 2, 1.0f);
        String thumbsShown = mPrefs.getProfileData(BEACON_THUMBS_SHOWN);
        if (thumbsShown != null) {
            mThumbsShown = BeaconThumbsShown.normalize(Helpers.parseFloat(thumbsShown, BeaconThumbsShown.DEFAULT));
        } else { // first start with this setting: stay close to the size this profile had
            mThumbsShown = BeaconThumbsShown.fromOldScale(mVideoGridScale, mUIScale);
            mPrefs.setProfileData(BEACON_THUMBS_SHOWN, String.valueOf(mThumbsShown));
        }
        mCardTextScale = Helpers.parseFloat(mPrefs.getProfileData(BEACON_CARD_TEXT_SCALE), 1.0f);
        mColorSchemeIndex = Helpers.parseInt(split, 3, 0); // beacon: Charcoal
        mIsCardMultilineTitleEnabled = Helpers.parseBoolean(split, 4, true);
        mChannelCategorySorting = Helpers.parseInt(split, 5, CHANNEL_SORTING_LAST_VIEWED);
        mPlaylistsStyle = Helpers.parseInt(split, 6, PLAYLISTS_STYLE_GRID);
        mCardTitleLinesNum = Helpers.parseInt(split, 7, 1);
        mIsCardTextAutoScrollEnabled = Helpers.parseBoolean(split, 8, false); // beacon: long titles stay still
        mIsUploadsOldLookEnabled = Helpers.parseBoolean(split, 9, false);
        mIsUploadsAutoLoadEnabled = Helpers.parseBoolean(split, 10, true);
        mCardTextScrollSpeed = Helpers.parseFloat(split, 11, 2);
        mMenuItems = Helpers.parseLong(split, 12, MENU_ITEM_DEFAULT);
        mTopButtons = Helpers.parseInt(split, 13, TOP_BUTTON_DEFAULT);
        // 14
        mThumbQuality = Helpers.parseInt(split, 15, ClickbaitRemover.THUMB_QUALITY_DEFAULT);
        mIsCardMultilineSubtitleEnabled = Helpers.parseBoolean(split, 16, false); // beacon: no empty line at the bottom of the card panel
        mMenuItemsOrdered = Helpers.parseLongList(split, 17);
        mIsChannelsFilterEnabled = Helpers.parseBoolean(split, 18, true);
        mIsChannelSearchBarEnabled = Helpers.parseBoolean(split, 19, true);
        mIsPinnedChannelRowsEnabled = Helpers.parseBoolean(split, 20, true);
        mCardPreviewType = Helpers.parseInt(split, 21, CARD_PREVIEW_DISABLED);
        mIsUnlocalizedTitlesEnabled = Helpers.parseBoolean(split, 22, false);
        mUiTweaks = Helpers.parseLong(split, 23, UI_TWEAK_DEFAULT);
        mCardSize = Helpers.parseInt(split, 24, CARD_SIZE_MEDIUM);

        int idx = -1;
        for (Long menuItem : MENU_ITEM_DEFAULT_ORDER) {
            idx++;
            if (!mMenuItemsOrdered.contains(menuItem)) {
                if (idx < mMenuItemsOrdered.size()) {
                    mMenuItemsOrdered.add(idx, menuItem);
                } else {
                    mMenuItemsOrdered.add(menuItem);
                }

                boolean isEnabled = (MENU_ITEM_DEFAULT & menuItem) == menuItem;
                if (isEnabled) {
                    mMenuItems |= menuItem;
                }
            }
        }

        for (ContextMenuProvider provider : new ContextMenuManager(mContext).getProviders()) {
            if (!mMenuItemsOrdered.contains(provider.getId())) {
                mMenuItemsOrdered.add(provider.getId());
            }
        }

        if (mColorSchemes.size() <= mColorSchemeIndex) {
            mColorSchemeIndex = mColorSchemes.size() - 1;
        }

        // beacon: the theme list was replaced by our backgrounds, so old saved indexes mean nothing now.
        // Start every install on Charcoal once; users can pick another background afterwards.
        android.content.SharedPreferences beaconPrefs = mContext.getSharedPreferences("beacon_ui", Context.MODE_PRIVATE);
        if (!beaconPrefs.getBoolean("bg_schemes_v1", false)) {
            beaconPrefs.edit().putBoolean("bg_schemes_v1", true).apply();
            mColorSchemeIndex = 0;
            persistState();
        }
        
        updateDefaultValues();

        // beacon: long titles no longer scroll. Switch it off once for each saved profile;
        // it can still be turned back on in Settings.
        if (mPrefs.getProfileData(BEACON_STATIC_TITLES) == null) {
            mIsCardTextAutoScrollEnabled = false;
            persistStateInt(); // saved right away so it can't be lost after the marker is set
            mPrefs.setProfileData(BEACON_STATIC_TITLES, "1");
        }

        // beacon: one line under the title, so the card panel has no empty space at the bottom. Same as above:
        // switched off once for each saved profile, "Multiline subtitles" in Settings brings it back.
        if (mPrefs.getProfileData(BEACON_ONE_LINE_SUBTITLES) == null) {
            mIsCardMultilineSubtitleEnabled = false;
            persistStateInt();
            mPrefs.setProfileData(BEACON_ONE_LINE_SUBTITLES, "1");
        }
    }

    public void persistNow() {
        Utils.post(mPersistStateInt);
    }

    private void persistState() {
        onDataChange();
        Utils.postDelayed(mPersistStateInt, 10_000);
    }

    private void persistStateInt() {
        mPrefs.setProfileData(MAIN_UI_DATA, Helpers.mergeData(null,
                mVideoGridScale, mUIScale, mColorSchemeIndex, mIsCardMultilineTitleEnabled,
                mChannelCategorySorting, mPlaylistsStyle, mCardTitleLinesNum, mIsCardTextAutoScrollEnabled,
                mIsUploadsOldLookEnabled, mIsUploadsAutoLoadEnabled, mCardTextScrollSpeed, mMenuItems, mTopButtons,
                null, mThumbQuality, mIsCardMultilineSubtitleEnabled, Helpers.mergeList(mMenuItemsOrdered),
                mIsChannelsFilterEnabled, mIsChannelSearchBarEnabled, mIsPinnedChannelRowsEnabled, mCardPreviewType,
                mIsUnlocalizedTitlesEnabled, mUiTweaks, mCardSize));
    }

    public static class ColorScheme {
        public final int nameResId;
        public final int playerThemeResId;
        public final int browseThemeResId;
        public final int settingsThemeResId;

        public ColorScheme(int nameResId,
                           String playerTheme,
                           String browseTheme,
                           String settingsTheme,
                           Context context) {
            this.nameResId = nameResId;
            this.playerThemeResId = Helpers.getResourceId(playerTheme, "style", context);
            this.browseThemeResId = Helpers.getResourceId(browseTheme, "style", context);
            this.settingsThemeResId = Helpers.getResourceId(settingsTheme, "style", context);
        }
    }

    private void updateDefaultValues() {
        // Enable only certain items (not all, like it was)
        if (mMenuItems >>> 30 == 0b1) { // check leftmost bit (old format)
            int bits = 32 - 27;
            mMenuItems = mMenuItems << bits >>> bits; // remove auto enabled bits
        }

        if (mChannelCategorySorting == CHANNEL_SORTING_NAME2) {
            mChannelCategorySorting = CHANNEL_SORTING_NAME;
        }

        if (mChannelCategorySorting == CHANNEL_SORTING_DEFAULT) {
            mChannelCategorySorting = CHANNEL_SORTING_LAST_VIEWED;
        }
    }

    @Override
    public void onProfileChanged() {
        restoreState();
        onDataChange();
    }
}
