package com.liskovsoft.smartyoutubetv2.common.app.presenters;

import android.annotation.SuppressLint;
import android.content.Context;
import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup;
import com.liskovsoft.mediaserviceinterfaces.data.MediaItem;
import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.sharedutils.helpers.MessageHelpers;
import com.liskovsoft.sharedutils.mylogger.Log;
import com.liskovsoft.smartyoutubetv2.common.R;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.OptionItem;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.UiOptionItem;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.base.BasePresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.dialogs.VideoActionPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.dialogs.menu.VideoMenuPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.interfaces.VideoGroupPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.views.ChannelView;
import com.liskovsoft.smartyoutubetv2.common.misc.BrowseProcessorManager;
import com.liskovsoft.sharedutils.rx.RxHelper;
import com.liskovsoft.smartyoutubetv2.common.utils.LoadingManager;
import com.liskovsoft.mediaserviceinterfaces.data.MediaItemMetadata;
import com.liskovsoft.smartyoutubetv2.common.prefs.BlockedChannelData;
import com.liskovsoft.youtubeapi.service.YouTubeServiceManager;
import io.reactivex.Observable;
import io.reactivex.disposables.Disposable;

import java.util.ArrayList;
import java.util.List;

public class ChannelPresenter extends BasePresenter<ChannelView> implements VideoGroupPresenter {
    private static final String TAG = ChannelPresenter.class.getSimpleName();
    @SuppressLint("StaticFieldLeak")
    private static ChannelPresenter sInstance;
    private final BrowseProcessorManager mBrowseProcessor;
    private String mChannelId;
    private final List<List<MediaGroup>> mPendingGroups = new ArrayList<>();
    private Disposable mUpdateAction;
    private Disposable mScrollAction;
    private int mSortIdx;
    private Video mChannel;
    // beacon: channel page header (picture, name, subscribers, Subscribe + Block buttons)
    private Disposable mBeaconMetaAction;
    private boolean mBeaconMetaRequested;
    private String mBeaconAvatarUrl;
    private String mBeaconName;
    private String mBeaconSubs;
    private Boolean mBeaconSubscribed;
    private Runnable mBeaconHeaderListener;

    private interface OnChannelId {
        void onChannelId(String channelId);
    }

    public interface OnUploadsRow {
        void onUploadsRow(Observable<MediaGroup> row);
    }

    public ChannelPresenter(Context context) {
        super(context);
        mBrowseProcessor = new BrowseProcessorManager(getContext(), this::syncItem);
    }

    public static ChannelPresenter instance(Context context) {
        if (sInstance == null) {
            sInstance = new ChannelPresenter(context);
        }

        sInstance.setContext(context);

        return sInstance;
    }

    @Override
    public void onViewInitialized() {
        super.onViewInitialized();

        if (mChannelId != null) {
            getView().clear();
            updateRows(obtainChannelObservable(mChannelId));
        } else if (!mPendingGroups.isEmpty()) {
            getView().clear();
            for (List<MediaGroup> group : mPendingGroups) {
                updateRows(group);
            }
            mPendingGroups.clear();
        }
    }

    @Override
    public void onViewDestroyed() {
        super.onViewDestroyed();
        disposeActions();
    }

    @Override
    public void onFinish() {
        super.onFinish();

        // Destroy the cache only (!) when user pressed back (e.g. wants to explicitly kill the activity)
        // Otherwise keep the cache to easily restore in case activity is killed by the system.
        mChannelId = null;
        mPendingGroups.clear();
        disposeActions();
    }

    @Override
    public void onVideoItemSelected(Video item) {
        com.liskovsoft.smartyoutubetv2.common.beacon.StreamPrefetcher.onSelected(getContext(), item); // beacon
        // NOP
    }

    @Override
    public void onVideoItemClicked(Video item) {
        VideoActionPresenter.instance(getContext()).apply(item);
    }

    @Override
    public void onVideoItemLongClicked(Video item) {
        VideoMenuPresenter.instance(getContext()).showMenu(item);
    }

    @Override
    public void onScrollEnd(Video item) {
        if (item == null) {
            Log.e(TAG, "Can't scroll. Video is null.");
            return;
        }

        if (item.getGroup() == null) {
            Log.e(TAG, "Can't scroll. Video group is null.");
            return;
        }

        VideoGroup group = item.getGroup();

        Log.d(TAG, "onScrollEnd: Group title: " + group.getTitle());

        continueGroup(group);
    }

    @Override
    public boolean hasPendingActions() {
        return RxHelper.isAnyActionRunning(mScrollAction, mUpdateAction);
    }

    public static boolean canOpenChannel(Video item) {
        if (item == null) {
            return false;
        }

        return item.videoId != null || item.channelId != null || item.belongsToChannelUploads();
    }

    public void openChannel(Video item) {
        mChannel = item;
        extractChannelId(item, this::openChannel);
    }

    public void openChannel(String channelId) {
        if (channelId == null) {
            return;
        }

        disposeActions();

        if (!channelId.equals(mChannelId)) {
            beaconResetHeader();
        }
        mChannelId = channelId;

        if (getView() != null) {
            getView().clear();
            updateRows(obtainChannelObservable(channelId));
            // Fix double results. Prevent from doing the same in onViewInitialized()
            //mChannelId = null;
        }

        getViewManager().startView(ChannelView.class);
    }

    public String getChannelId() {
        return mChannel != null && mChannel.channelId != null ? mChannel.channelId : mChannelId;
    }

    public void setChannelId(String channelId) {
        mChannelId = channelId;
    }

    public Video getChannel() {
        return mChannel;
    }

    public void setChannel(Video channel) {
        mChannel = channel;
    }

    private void disposeActions() {
        RxHelper.disposeActions(mUpdateAction, mScrollAction);
        getServiceManager().disposeActions();
        mSortIdx = 0;
        mBrowseProcessor.dispose();
    }

    private void updateRows(Observable<List<MediaGroup>> group) {
        Log.d(TAG, "updateRows: Start loading...");

        disposeActions();

        getView().showProgressBar(true);

        mUpdateAction = group
                .subscribe(
                        this::updateRows,
                        error -> {
                            Log.e(TAG, "updateRows error: %s", error.getMessage());
                            getView().showProgressBar(false);
                        }
                 );
    }

    public Observable<List<MediaGroup>> obtainChannelObservable(String channelId) {
        return getContentService().getChannelObserve(channelId);
    }

    public void updateRows(List<MediaGroup> mediaGroups) {
        if (getView() == null) { // starting from outside (e.g. MediaServiceManager)
            mChannelId = null;
            mPendingGroups.add(mediaGroups);
            getViewManager().startView(ChannelView.class);
            return;
        }

        // The view could be running in the background
        getViewManager().startView(ChannelView.class);

        for (MediaGroup mediaGroup : mediaGroups) {
            if (mediaGroup.getMediaItems() == null) {
                Log.e(TAG, "updateRowsHeader: MediaGroup is empty. Group Name: " + mediaGroup.getTitle());
                continue;
            }

            VideoGroup group = VideoGroup.from(mediaGroup);
            getView().update(group);
            mBrowseProcessor.process(group);
        }

        getView().showProgressBar(false);

        beaconLoadHeader(mediaGroups);
    }

    // ---------------------------------------------------------------- beacon: channel page header

    private void beaconResetHeader() {
        RxHelper.disposeActions(mBeaconMetaAction);
        mBeaconMetaRequested = false;
        mBeaconAvatarUrl = null;
        mBeaconName = null;
        mBeaconSubs = null;
        mBeaconSubscribed = null;
        beaconNotifyHeader();
    }

    /**
     * The channel's picture, subscriber count and whether we're subscribed come with a video's metadata:
     * use the video the channel was opened from, or else the first of the channel's own videos.
     */
    private void beaconLoadHeader(List<MediaGroup> mediaGroups) {
        if (mBeaconMetaRequested) {
            return;
        }

        String channelId = getChannelId();
        MediaItem pick = null;
        Video from = mChannel != null && mChannel.videoId != null && !mChannel.isChannel()
                && (channelId == null || mChannel.channelId == null || channelId.equals(mChannel.channelId)) ? mChannel : null;

        if (from == null && mediaGroups != null) {
            for (MediaGroup group : mediaGroups) {
                if (group == null || group.getMediaItems() == null) {
                    continue;
                }
                for (MediaItem item : group.getMediaItems()) {
                    if (item != null && item.getVideoId() != null
                            && (channelId == null || item.getChannelId() == null || channelId.equals(item.getChannelId()))) {
                        pick = item;
                        break;
                    }
                }
                if (pick != null) {
                    break;
                }
            }
        }

        if (from == null && pick == null) {
            return;
        }

        mBeaconMetaRequested = true;
        RxHelper.disposeActions(mBeaconMetaAction);

        Observable<MediaItemMetadata> observable;
        try {
            if (from != null) {
                observable = from.mediaItem != null
                        ? YouTubeServiceManager.instance().getMediaItemService().getMetadataObserve(from.mediaItem)
                        : YouTubeServiceManager.instance().getMediaItemService().getMetadataObserve(from.videoId);
            } else {
                observable = YouTubeServiceManager.instance().getMediaItemService().getMetadataObserve(pick);
            }
        } catch (RuntimeException e) {
            Log.e(TAG, "beacon header: %s", e.getMessage());
            return;
        }

        mBeaconMetaAction = observable.subscribe(
                metadata -> {
                    if (metadata == null) {
                        return;
                    }
                    if (metadata.getAuthorImageUrl() != null) {
                        mBeaconAvatarUrl = metadata.getAuthorImageUrl();
                    }
                    if (metadata.getAuthor() != null) {
                        mBeaconName = metadata.getAuthor();
                    }
                    if (metadata.getSubscriberCount() != null) {
                        mBeaconSubs = metadata.getSubscriberCount();
                    }
                    mBeaconSubscribed = metadata.isSubscribed();
                    beaconNotifyHeader();
                },
                error -> Log.e(TAG, "beacon header error: %s", error.getMessage())
        );
    }

    public void setBeaconHeaderListener(Runnable listener) {
        mBeaconHeaderListener = listener;
    }

    private void beaconNotifyHeader() {
        Runnable listener = mBeaconHeaderListener;
        if (listener != null) {
            new android.os.Handler(android.os.Looper.getMainLooper()).post(listener);
        }
    }

    public String getBeaconAvatarUrl() {
        if (mBeaconAvatarUrl != null) {
            return mBeaconAvatarUrl;
        }
        return mChannel != null && mChannel.isChannel() ? mChannel.getCardImageUrl() : null;
    }

    public String getBeaconName() {
        if (mBeaconName != null) {
            return mBeaconName;
        }
        // beacon: until the channel details load, only use a plain name. getAuthor() on a video card can
        // fall back to the card's whole info line ("Fireship  1.5M  2d ago"), which flashed in the header.
        if (mChannel != null) {
            if (mChannel.isChannel() && mChannel.getTitle() != null) {
                return mChannel.getTitle();
            }
            if (mChannel.author != null && !mChannel.author.startsWith("@")) {
                return mChannel.author.split(Video.TERTIARY_TEXT_DELIM)[0].trim();
            }
        }
        String id = getChannelId();
        return id != null && id.startsWith("@") ? id : null;
    }

    public String getBeaconSubs() {
        return mBeaconSubs != null ? mBeaconSubs : mChannel != null ? mChannel.subscriberCount : null;
    }

    public boolean isBeaconSubscribed() {
        return mBeaconSubscribed != null ? mBeaconSubscribed : mChannel != null && mChannel.isSubscribed;
    }

    public void beaconToggleSubscribe() {
        String channelId = getChannelId();
        if (channelId == null || channelId.startsWith("@")) {
            MessageHelpers.showMessage(getContext(), R.string.wait_data_loading);
            return;
        }
        boolean subscribed = isBeaconSubscribed();
        try {
            Observable<Void> observable = subscribed
                    ? YouTubeServiceManager.instance().getMediaItemService().unsubscribeObserve(channelId)
                    : YouTubeServiceManager.instance().getMediaItemService().subscribeObserve(channelId);
            RxHelper.execute(observable);
        } catch (RuntimeException e) {
            Log.e(TAG, "beacon subscribe: %s", e.getMessage());
            return;
        }
        mBeaconSubscribed = !subscribed;
        if (mChannel != null) {
            mChannel.isSubscribed = mBeaconSubscribed;
        }
        MessageHelpers.showMessage(getContext(), mBeaconSubscribed ? R.string.subscribed_to_channel : R.string.unsubscribed_from_channel);
        beaconNotifyHeader();
    }

    public boolean isBeaconBlocked() {
        String name = getBeaconName();
        return name != null && BlockedChannelData.instance(getContext()).containsChannel(getChannelId(), name);
    }

    public void beaconToggleBlock() {
        String name = getBeaconName();
        if (name == null) {
            MessageHelpers.showMessage(getContext(), R.string.wait_data_loading);
            return;
        }
        String channelId = getChannelId();
        BlockedChannelData data = BlockedChannelData.instance(getContext());
        if (data.containsChannel(channelId, name)) {
            data.removeChannel(channelId, name);
            MessageHelpers.showMessage(getContext(), R.string.channel_unblocked);
        } else {
            data.addChannel(channelId, name);
            MessageHelpers.showMessage(getContext(), R.string.channel_blocked);
        }
        // show the Blocked channels section with the first one, hide it with the last (same as the menu)
        if (data.getChannelCount() == 1) {
            BrowsePresenter.instance(getContext()).enableSection(MediaGroup.TYPE_BLOCKED_CHANNELS, true);
        } else if (data.isEmpty()) {
            BrowsePresenter.instance(getContext()).enableSection(MediaGroup.TYPE_BLOCKED_CHANNELS, false);
        }
        beaconNotifyHeader();
    }

    private void continueGroup(VideoGroup group) {
        boolean scrollInProgress = mScrollAction != null && !mScrollAction.isDisposed();

        if (scrollInProgress) {
            return;
        }

        if (getView() == null) {
            Log.e(TAG, "Can't continue group. The view is null.");
            return;
        }

        if (group == null) {
            Log.e(TAG, "Can't continue group. The group is null.");
            return;
        }

        Log.d(TAG, "continueGroup: start continue group: " + group.getTitle());

        MediaGroup mediaGroup = group.getMediaGroup();
        if (mediaGroup == null || mediaGroup.getNextPageKey() == null) {
            return;
        }

        getView().showProgressBar(true);
        mScrollAction = getContentService().continueGroupObserve(mediaGroup)
                .subscribe(
                        continueMediaGroup -> {
                            VideoGroup newGroup = VideoGroup.from(group, continueMediaGroup);
                            if (!continueMediaGroup.isEmpty()) {
                                getView().update(newGroup);
                                mBrowseProcessor.process(newGroup);
                            }
                        },
                        error -> {
                            Log.e(TAG, "continueGroup error: %s", error.getMessage());
                            if (getView() != null) {
                                getView().showProgressBar(false);
                            }
                        },
                        () -> getView().showProgressBar(false)
                );
    }

    /**
     * Sort channel content: move Uploads on top.
     */
    private void moveToTopIfNeeded(List<MediaGroup> mediaGroups) {
        moveToTop(mediaGroups, R.string.playlists_row_name);
        moveToTop(mediaGroups, R.string.popular_uploads_row_name);
        moveToTop(mediaGroups, R.string.uploads_row_name);
        moveToTop(mediaGroups, R.string.live_now_row_name);
    }

    private void moveToTop(List<MediaGroup> mediaGroups, int rowNameResId) {
        if (rowNameResId <= 0) {
            return;
        }

        String rowName = getContext().getString(rowNameResId);

        List<MediaGroup> group = Helpers.removeIf(mediaGroups, value -> rowName.equals(value.getTitle()));

        if (group != null) {
            mediaGroups.addAll(0, group);
        }
    }

    public void clear() {
        if (getView() != null) {
            getView().clear();
        }
        mChannel = null;
        mChannelId = null;
    }

    private void extractChannelId(Video item, OnChannelId callback) {
        if (item != null) {
            if (item.channelId != null) {
                callback.onChannelId(item.channelId);
            } else if (item.videoId != null) {
                LoadingManager.showLoading(getContext(), true);
                getServiceManager().loadMetadata(item, metadata -> {
                    LoadingManager.showLoading(getContext(), false);
                    callback.onChannelId(metadata.getChannelId());
                    item.channelId = metadata.getChannelId();
                },
                e -> LoadingManager.showLoading(getContext(), false),
                () -> LoadingManager.showLoading(getContext(), false));
            } else if (item.belongsToChannelUploads()) {
                LoadingManager.showLoading(getContext(), true);
                // Maybe this is subscribed items view
                ChannelUploadsPresenter.instance(getContext())
                        .obtainGroup(item, group -> {
                            LoadingManager.showLoading(getContext(), false);
                            // Some uploads groups doesn't contain channel button.
                            // Use data from first item instead.
                            if (group.getChannelId() == null) {
                                List<MediaItem> mediaItems = group.getMediaItems();

                                // Filter collaborative items
                                MediaItem first = Helpers.findFirst(mediaItems, mediaItem -> Helpers.startsWith(mediaItem.getAuthor(), item.getAuthor()));

                                if (first == null && mediaItems != null && !mediaItems.isEmpty()) {
                                    first = mediaItems.get(0);
                                }

                                if (first != null) {
                                    extractChannelId(Video.from(first), callback);
                                }

                                return;
                            }

                            callback.onChannelId(group.getChannelId());
                            item.channelId = group.getChannelId();
                        },
                        e -> LoadingManager.showLoading(getContext(), false),
                        () -> LoadingManager.showLoading(getContext(), false));
            }
        }
    }

    public void onSearchSettingsClicked() {
        Observable<List<MediaGroup>> sorting = getContentService().getChannelSortingOptionsObserve(getChannelId());
        Disposable result = sorting.subscribe(
                items -> {
                    AppDialogPresenter dialogPresenter = AppDialogPresenter.instance(getContext());
                    List<OptionItem> options = new ArrayList<>();
                    int idx = 0;
                    for (MediaGroup group : items) {
                        final int tempIdx = idx;
                        options.add(UiOptionItem.from(group.getTitle(), item -> {
                            //dialogPresenter.closeDialog();
                            Observable<MediaGroup> continuation = getContentService().continueGroupObserve(group);
                            Disposable result2 = continuation.subscribe(mediaGroup -> {
                                if (getView() == null) {
                                    return;
                                }

                                VideoGroup replace = VideoGroup.from(mediaGroup);
                                replace.setId(144);
                                replace.setPosition(0);
                                replace.setAction(VideoGroup.ACTION_REPLACE);
                                getView().update(replace);
                                //getView().setPosition(1);
                                mSortIdx = tempIdx;
                            });
                        }, mSortIdx == idx));
                        idx++;
                    }
                    dialogPresenter.appendRadioCategory(getContext().getString(R.string.search_sorting), options);
                    dialogPresenter.showDialog();
                },
                error -> Log.e(TAG, "onSearchSettingsClicked error: %s", error.getMessage())
        );
    }

    public boolean onSearchSubmit(String query) {
        Observable<MediaGroup> search = getContentService().getChannelSearchObserve(getChannelId(), query);
        Disposable result = search.subscribe(
                items -> {
                    if (getView() == null) {
                        return;
                    }

                    VideoGroup update = VideoGroup.from(items);

                    if (update.isEmpty()) {
                        MessageHelpers.showMessage(getContext(), R.string.nothing_found);
                        return;
                    }

                    update.setId(112);
                    update.setPosition(0);
                    update.setAction(VideoGroup.ACTION_REPLACE);
                    getView().update(update);
                    getView().setPosition(1);
                },
                error -> Log.e(TAG, "onSearchSubmit error: %s", error.getMessage())
        );

        return true;
    }
}
