package com.liskovsoft.smartyoutubetv2.tv.ui.browse;

import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;
import androidx.leanback.app.BrowseSupportFragment;
import androidx.leanback.app.HeadersSupportFragment;
import androidx.leanback.widget.ArrayObjectAdapter;
import androidx.leanback.widget.HeaderItem;
import androidx.leanback.widget.ListRowPresenter;
import androidx.leanback.widget.PageRow;
import androidx.leanback.widget.Presenter;
import androidx.leanback.widget.PresenterSelector;
import androidx.leanback.widget.TitleHelper;
import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.BrowseSection;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.SettingsGroup;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup;
import com.liskovsoft.smartyoutubetv2.common.app.models.errors.ErrorFragmentData;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.BrowsePresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.SearchPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.SplashPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.views.BrowseView;
import com.liskovsoft.smartyoutubetv2.common.misc.CrashRestorer;
import com.liskovsoft.smartyoutubetv2.common.utils.Utils;
import com.liskovsoft.smartyoutubetv2.tv.ui.beacon.BeaconSectionMover;
import com.liskovsoft.smartyoutubetv2.tv.ui.beacon.BeaconSplash;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.presenter.IconHeaderItemPresenter;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.dialog.ErrorDialogFragment;
import com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.headers.ExtendedHeadersSupportFragment;
import com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.misc.ProgressBarManager;

import java.util.HashMap;
import java.util.Map;

/*
 * Main class to show BrowseFragment with header and rows of videos
 */
public class BrowseFragment extends BrowseSupportFragment implements BrowseView {
    private static final String TAG = BrowseFragment.class.getSimpleName();
    private ArrayObjectAdapter mSectionRowAdapter;
    private BrowsePresenter mBrowsePresenter;
    private Map<Integer, BrowseSection> mSections;
    private BrowseSectionFragmentFactory mSectionFragmentFactory;
    private Handler mHandler;
    private ProgressBarManager mProgressBarManager;
    private boolean mIsFragmentCreated;
    private boolean mFocusOnContent;
    private boolean mCloseMenuOnSection; // beacon: a tap in the open menu chose another section
    private CrashRestorer mCrashRestorer;
    private BeaconSectionMover mSectionMover;
    private final Runnable mReleaseAfterMove = this::releaseAfterMove;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(null);

        if (getContext() == null) {
            return;
        }
        
        mCrashRestorer = new CrashRestorer(getContext(), savedInstanceState);
        mIsFragmentCreated = true;

        mSections = new HashMap<>();
        mHandler = new Handler();
        mBrowsePresenter = BrowsePresenter.instance(getContext());
        mBrowsePresenter.setView(this);
        mProgressBarManager = new ProgressBarManager();

        setupAdapter();
        setupFragmentFactory();
        setupUi();

        enableMainFragmentScaling(false);
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);

        // Called when the activity is paused
        mCrashRestorer.persistHeaderIndex(outState, getSelectedPosition());
        mCrashRestorer.persistVideo(outState, mBrowsePresenter.getCurrentVideo());
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View root = super.onCreateView(inflater, container, savedInstanceState);

        mProgressBarManager.setRootView((ViewGroup) root);

        // beacon: the pinned top bar is solid, so rows and rail icons scroll away behind it.
        // It shows the page gradient lined up with the window, so it blends into the page.
        if (getTitleView() != null) {
            android.graphics.drawable.Drawable pageBg = getRailPanelDrawable();
            if (pageBg != null) {
                getTitleView().setBackground(pageBg);
            } else {
                getTitleView().setBackgroundColor(getPageColor());
            }
        }

        return root;
    }

    /**
     * beacon: the open side menu matches the page background of the current colour scheme.
     */
    @Override
    protected int getRailPanelColor() {
        return getPageColor();
    }

    /**
     * beacon: the open side menu uses the same background as the page (gradient included),
     * a touch lighter so it reads as a panel.
     */
    @Override
    protected android.graphics.drawable.Drawable getRailPanelDrawable() {
        if (getContext() == null) {
            return null;
        }
        android.content.res.TypedArray a = getContext().obtainStyledAttributes(new int[] {android.R.attr.windowBackground});
        android.graphics.drawable.Drawable bg = a.getDrawable(0);
        a.recycle();
        if (bg == null) {
            return null;
        }
        return new WindowAlignedDrawable(bg.mutate());
    }

    /**
     * beacon: draws the page background as if it filled the whole window, so the open menu shows
     * exactly the colour of the page beside it (the gradient lines up instead of restarting at the
     * top of the menu). The view it's set on is its callback.
     */
    private static final class WindowAlignedDrawable extends android.graphics.drawable.Drawable {
        private final android.graphics.drawable.Drawable mInner;
        private final int[] mLoc = new int[2];

        WindowAlignedDrawable(android.graphics.drawable.Drawable inner) {
            mInner = inner;
        }

        @Override
        public void draw(@NonNull android.graphics.Canvas canvas) {
            android.graphics.Rect b = getBounds();
            int offsetY = 0;
            int height = b.height();
            int width = b.width();
            if (getCallback() instanceof View) {
                View v = (View) getCallback();
                v.getLocationInWindow(mLoc);
                offsetY = mLoc[1];
                View root = v.getRootView();
                if (root != null && root.getHeight() > 0) {
                    height = root.getHeight();
                    width = Math.max(width, root.getWidth());
                }
            }
            int save = canvas.save();
            canvas.clipRect(b);
            canvas.translate(b.left, b.top - offsetY);
            mInner.setBounds(0, 0, width, height);
            mInner.draw(canvas);
            canvas.restoreToCount(save);
        }

        @Override
        public void setAlpha(int alpha) {
            mInner.setAlpha(alpha);
        }

        @Override
        public void setColorFilter(android.graphics.ColorFilter colorFilter) {
            mInner.setColorFilter(colorFilter);
        }

        @Override
        public int getOpacity() {
            return android.graphics.PixelFormat.OPAQUE;
        }
    }

    private int getPageColor() {
        try {
            return ContextCompat.getColor(getContext(), Helpers.getThemeAttr(getContext(), R.attr.shelfBackground));
        } catch (Exception e) {
            return ContextCompat.getColor(getContext(), R.color.beacon_charcoal_bg);
        }
    }

    @Override
    public void onActivityCreated(Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);

        setupEventListeners();

        prepareEntranceTransition();

        mBrowsePresenter.onViewInitialized();

        // Restore state after crash
        mCrashRestorer.restoreHeader((idx, video) -> {
            selectSection(idx, true);
            selectSectionItem(video);
        });
        mCrashRestorer.restorePlayback();
    }

    @Override
    public HeadersSupportFragment onCreateHeadersSupportFragment() {
        return new ExtendedHeadersSupportFragment();
    }

    private void setupEventListeners() {
        getHeadersSupportFragment().setOnHeaderClickedListener(
                (viewHolder, row) -> {
                    long headerId = row.getHeaderItem().getId();
                    int newPosition = indexOf(headerId);

                    // beacon: the remote's OK always lands on the focused section, a finger or mouse doesn't
                    if (viewHolder.view.isInTouchMode() || !viewHolder.view.isFocused()) {
                        onSectionTapped(newPosition);
                        return;
                    }

                    if (getHeadersSupportFragment().getSelectedPosition() != newPosition) {
                        // touch screen support
                        getHeadersSupportFragment().setSelectedPosition(newPosition);
                    } else {
                        // update section when clicked or pressed
                        mBrowsePresenter.onSectionFocused((int) headerId);
                        startHeadersTransitionSafe(false);
                    }
                }
        );

        ((ExtendedHeadersSupportFragment) getHeadersSupportFragment()).setOnHeaderLongPressedListener(
                (viewHolder, row) -> {
                    long headerId = row.getHeaderItem().getId();

                    mBrowsePresenter.onSectionLongPressed((int) headerId);
                }
        );

        ((ExtendedHeadersSupportFragment) getHeadersSupportFragment()).setOnRailKeyListener(
                event -> mSectionMover != null && mSectionMover.onKey(event));

        setOnSearchClickedListener(view -> SearchPresenter.instance(getContext()).startSearch(null));
    }

    /**
     * beacon: a finger (or mouse) on the side menu; the remote never gets here. A tap on the icon strip opens
     * the menu on that section, as moving onto it with the remote does. A tap in the open menu goes to the
     * section and closes the menu.
     */
    private void onSectionTapped(int position) {
        if (mSectionMover != null) {
            mSectionMover.putDown(true); // Rearrange: a tap is the same as OK
            return;
        }

        if (isInHeadersTransition()) {
            return; // still sliding
        }

        if (isShowingHeaders()) {
            // the menu closes once the new page is in place; closing it while the pages swap can reopen it
            mCloseMenuOnSection = getSelectedPosition() != position;
            selectSection(position, true);
            return;
        }

        mCloseMenuOnSection = false;

        if (getSelectedPosition() != position) {
            // not through the menu list: it only reports its own selection while the menu is open
            selectSection(position, false);
        }

        startHeadersTransitionSafe(true);
    }

    private void setupFragmentFactory() {
        mSectionFragmentFactory = new BrowseSectionFragmentFactory(
                (row) -> {
                    if (mCloseMenuOnSection) {
                        // the previous page can still answer in between, which resets mFocusOnContent
                        mCloseMenuOnSection = false;
                        mFocusOnContent = true;
                    }
                    focusOnContentIfNeeded();
                    mBrowsePresenter.onSectionFocused(getSelectedHeaderId());
                }
        );

        getMainFragmentRegistry().registerFragment(PageRow.class, mSectionFragmentFactory);
    }

    private int indexOf(long headerId) {
        for (int i = 0; i < mSectionRowAdapter.size(); i++) {
            PageRow row = (PageRow) mSectionRowAdapter.get(i);
            HeaderItem header = row.getHeaderItem();
            if (header.getId() == headerId) {
                return i;
            }
        }

        return 0;
    }

    private void setupAdapter() {
        // Map category results from the database to ListRow objects.
        // This Adapter is used to render the MainFragment sidebar labels.
        mSectionRowAdapter = new ArrayObjectAdapter(new ListRowPresenter());
        setAdapter(mSectionRowAdapter);
    }

    private void setupUi() {
        if (getContext() == null) {
            return;
        }

        setHeadersState(HEADERS_ENABLED);
        setHeadersTransitionOnBackEnabled(true);

        int brandColorRes = Helpers.getThemeAttr(getContext(), R.attr.brandColor);
        int brandAccentColorRes = Helpers.getThemeAttr(getContext(), R.attr.brandAccentColor);

        updateBadge();

        // This title replaces badge in case one is null
        //setTitle(getString(R.string.browse_title));

        // Set fastLane (or headers) background color
        setBrandColor(ContextCompat.getColor(getContext(), brandColorRes));

        // Set search icon color.
        setSearchAffordanceColor(ContextCompat.getColor(getContext(), brandAccentColorRes));

        setHeaderPresenterSelector(new PresenterSelector() {
            private final Map<Integer, Presenter> mPresenterMap = new HashMap<>();

            @Override
            public Presenter getPresenter(Object o) {
                Presenter presenter = mPresenterMap.get(o.hashCode());

                if (presenter == null) {
                    presenter = new IconHeaderItemPresenter(getHeaderResId(o), getIconUrl(o));
                    mPresenterMap.put(o.hashCode(), presenter);
                }

                return presenter;
            }

            private int getHeaderResId(Object o) {
                if (o instanceof PageRow) {
                    return ((SectionHeaderItem) ((PageRow) o).getHeaderItem()).getResId();
                }

                return -1;
            }

            private String getIconUrl(Object o) {
                if (o instanceof PageRow) {
                    return ((SectionHeaderItem) ((PageRow) o).getHeaderItem()).getIconUrl();
                }

                return null;
            }
        });
    }

    private int getSelectedHeaderId() {
        if (getSelectedPosition() >= mSectionRowAdapter.size()) {
            return -1;
        }

        return (int) ((PageRow) mSectionRowAdapter.get(getSelectedPosition())).getHeaderItem().getId();
    }
    
    public void updateErrorIfEmpty(ErrorFragmentData data) {
        mHandler.postDelayed(() -> showErrorIfEmpty(data), 500); // need delay because header may be not updated
    }

    @Override
    public void showError(ErrorFragmentData data) {
        BeaconSplash.onContentReady();
        replaceMainFragment(new ErrorDialogFragment(data));
    }

    private void showErrorIfEmpty(ErrorFragmentData data) {
        if (isEmpty()) {
            replaceMainFragment(new ErrorDialogFragment(data));
        }
    }

    private void replaceMainFragment(Fragment fragment) {
        //Object mainFragment = Helpers.getField(this,"mMainFragment");
        Fragment mainFragment = getMainFragment();

        if (mainFragment != null && fragment != null && mainFragment != fragment) {
            Helpers.setField(this, "mMainFragment", fragment);

            FragmentTransaction ft = getChildFragmentManager().beginTransaction();
            ft.replace(R.id.scale_frame, fragment);
            //mFocusOnContent = !isShowingHeaders(); // Fix focus lost when error fragment shown and sidebar is hidden
            mFocusOnContent = hasFocus(); // Maintain focus
            ft.runOnCommit(this::focusOnContentIfNeeded);
            ft.commitAllowingStateLoss(); // FIX: "Can not perform this action after onSaveInstanceState"
        }
    }

    @Override
    public void addSection(int index, BrowseSection section) {
        if (section == null) {
            return;
        }

        if (mSections.get(section.getId()) != null && (index == -1 || indexOf(section.getId()) == index)) {
            return;
        }

        removeSection(section);

        mSections.put(section.getId(), section);
        createHeader(index, section);
    }

    @Override
    public void removeSection(BrowseSection section) {
        if (section == null) {
            return;
        }

        cancelRearrange();
        mSections.remove(section.getId());
        removeHeader(section);
    }

    @Override
    public void removeAllSections() {
        cancelRearrange();
        mSections.clear();
        mSectionRowAdapter.clear();
    }

    /** beacon: Up/Down move the section in place, OK puts it down, Back puts it back. */
    @Override
    public void rearrangeSection(BrowseSection section) {
        if (section == null || getActivity() == null || mSections.get(section.getId()) == null) {
            return;
        }

        cancelRearrange();
        mSectionMover = new BeaconSectionMover(getActivity(), mBrowsePresenter,
                getHeadersSupportFragment().getVerticalGridView(), mSectionRowAdapter,
                () -> mHandler.postDelayed(mReleaseAfterMove, 250)); // once the menu has settled
        // the page stays as it is, and side menu rebuilds wait, until the section is put down
        holdPage(true);
        mBrowsePresenter.beaconHoldSections(true);
        if (!mSectionMover.pickUp(indexOf(section.getId()))) {
            releaseAfterMove();
        }
    }

    private void cancelRearrange() {
        if (mSectionMover != null) {
            mSectionMover.putDown(false);
            releaseAfterMove();
        }
    }

    private void releaseAfterMove() {
        mHandler.removeCallbacks(mReleaseAfterMove);
        mSectionMover = null;
        holdPage(false);
        mBrowsePresenter.beaconHoldSections(false);
    }

    @Override
    public void updateSection(VideoGroup group) {
        if (group != null && !group.isEmpty()) {
            BeaconSplash.onContentReady();
        }
        restoreMainFragment();

        mSectionFragmentFactory.updateCurrentFragment(group);

        fixInvisibleSearchOrb();
    }

    @Override
    public void updateSection(SettingsGroup group) {
        BeaconSplash.onContentReady();
        restoreMainFragment();

        mSectionFragmentFactory.updateCurrentFragment(group);
    }

    @Override
    public void selectSection(int index, boolean focusOnContent) {
        if (index >= 0 && mSectionRowAdapter.size() > 0) {
            mFocusOnContent = focusOnContent; // focus after header transition

            // Fix refresh current section
            if (getSelectedPosition() == index) {
                // update section manually
                // headers transition event not fired on the same index
                focusOnContentIfNeeded();
                mBrowsePresenter.onSectionFocused(getSelectedHeaderId());
            }

            // Need select again if current header is removed previously (can't check for it right now)
            // Fallback to the last section if index above size
            setSelectedPosition(index < mSectionRowAdapter.size() ? index : mSectionRowAdapter.size() - 1, false);
        }
    }

    @Override
    public void focusOnContent() {
        startHeadersTransitionSafe(false);
        if (getMainFragment() != null && getMainFragment().getView() != null) {
            getMainFragment().getView().requestFocus();
        }
    }

    /**
     * Usually called after header transition or fragment transaction
     */
    private void focusOnContentIfNeeded() {
        if (mFocusOnContent) {
            focusOnContent();
            mFocusOnContent = false;
        }
    }

    private boolean hasFocus() {
        if (getMainFragment() == null || getMainFragment().getView() == null) {
            return false;
        }

        return getMainFragment().getView().hasFocus();
    }

    @Override
    public void selectSectionItem(int index) {
        if (index >= 0) {
            mSectionFragmentFactory.setCurrentFragmentItemIndex(index);
        }
    }

    @Override
    public void selectSectionItem(Video item) {
        if (item != null) {
            mSectionFragmentFactory.selectCurrentFragmentItem(item);
        }
    }

    /**
     * Fix: IllegalStateException: "Can not perform this action after onSaveInstanceState"
     */
    private void startHeadersTransitionSafe(boolean withHeaders) {
        // Fix: IllegalStateException: "Can not perform this action after onSaveInstanceState"
        if (!Utils.checkActivity(getActivity())) {
            return;
        }

        try {
            startHeadersTransition(withHeaders);
        } catch (IllegalStateException e) {
            // NOP
        }
    }

    /**
     * Restore after the error fragment
     */
    private void restoreMainFragment() {
        Fragment currentFragment = mSectionFragmentFactory.getCurrentFragment();

        if (currentFragment != null) {
            replaceMainFragment(currentFragment);
        }
    }

    private void createHeader(int index, BrowseSection header) {
        HeaderItem headerItem = new SectionHeaderItem(header);

        PageRow pageRow = new PageRow(headerItem);
        if (index == -1 || mSectionRowAdapter.size() < index) {
            mSectionRowAdapter.add(pageRow); // add to the end
        } else {
            mSectionRowAdapter.add(index, pageRow);
        }
    }

    private void removeHeader(BrowseSection header) {
        Object foundHeader = null;

        for (Object item : mSectionRowAdapter.unmodifiableList()) {
            if (((PageRow) item).getHeaderItem().getId() == header.getId()) {
                foundHeader = item;
                break;
            }
        }

        if (foundHeader != null) {
            mSectionRowAdapter.remove(foundHeader);
        }
    }

    @Override
    public void clearSection(BrowseSection section) {
        mSectionFragmentFactory.clearCurrentFragment();
    }

    @Override
    public void onDestroyView() {
        mSectionFragmentFactory.cleanup();

        super.onDestroyView();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        mBrowsePresenter.onViewDestroyed();
    }

    @Override
    public void onPause() {
        super.onPause();

        cancelRearrange();

        if (!mIsFragmentCreated) {
            mBrowsePresenter.onViewPaused();
        }
    }

    @Override
    public void onResume() {
        super.onResume();

        if (!mIsFragmentCreated) {
            mBrowsePresenter.onViewResumed();
        }

        mIsFragmentCreated = false;
    }

    /**
     * Fix suddenly invisible search orb<br/>
     * Could happen on topmost category when the page partially scrolled<br/>
     * More info: {@link TitleHelper}
     */
    private void fixInvisibleSearchOrb() {
        if (isShowingTitle() && getTitleView() != null && getTitleView().getVisibility() != View.VISIBLE) {
            getTitleView().setVisibility(View.VISIBLE);
        }
    }

    @Override
    public void showProgressBar(boolean show) {
        Runnable callback;

        if (show) {
            callback = mProgressBarManager::show;
        } else {
            callback = mProgressBarManager::hide;
        }

        // Essential. Need to run on the main thread.
        new Handler(Looper.getMainLooper()).post(callback);
    }

    @Override
    public boolean isProgressBarShowing() {
        return mProgressBarManager.isShowing();
    }

    @Override
    public boolean isEmpty() {
        return mSectionFragmentFactory == null || mSectionFragmentFactory.isEmpty();
    }

    @Override
    public void updateBadge() {
        if (getContext() == null) {
            return;
        }

        SplashPresenter splashPresenter = SplashPresenter.instance(getContext());

        if (splashPresenter == null) {
            return;
        }

        int appLogoRes = Helpers.getThemeAttr(getContext(), R.attr.appLogo);

        Drawable bridgeIcon = Utils.getDrawable(getContext(), splashPresenter.getBridgePackageName(), "app_icon");

        // Top right corner logo
        // beacon: no logo in the top bar in any colour scheme (TizenTube-style look)
        //setBadgeDrawable(bridgeIcon != null ? bridgeIcon : appLogoRes > 0 ? ContextCompat.getDrawable(getContext(), appLogoRes) : null);
        setBadgeDrawable(null);
    }

    /**
     * beacon: the open side menu is as wide as its longest section name, with the same gap
     * on the right as on the left.
     */
    @Override
    protected int getRailExpandedWidth() {
        if (getContext() == null || mSectionRowAdapter == null || mSectionRowAdapter.size() == 0) {
            return super.getRailExpandedWidth();
        }

        android.widget.TextView probe = new android.widget.TextView(getContext());
        probe.setTextAppearance(getContext(), R.style.TextAppearance_Leanback_Header);
        // same size/font as the label in icon_header_item.xml
        probe.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 17);
        probe.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL));
        android.text.TextPaint paint = probe.getPaint();
        float maxLabel = getResources().getDisplayMetrics().scaledDensity * 150; // label's maxWidth (150sp)
        float widest = 0;

        for (int i = 0; i < mSectionRowAdapter.size(); i++) {
            Object item = mSectionRowAdapter.get(i);
            if (item instanceof PageRow && ((PageRow) item).getHeaderItem() != null) {
                String name = ((PageRow) item).getHeaderItem().getName();
                if (name != null) {
                    widest = Math.max(widest, paint.measureText(name));
                }
            }
        }

        float sidePadding = getResources().getDimension(R.dimen.beacon_rail_side_padding);
        float iconBox = getResources().getDimension(R.dimen.beacon_rail_icon_box);
        float labelGap = getResources().getDimension(R.dimen.beacon_rail_label_gap);

        return (int) Math.ceil(sidePadding + iconBox + labelGap + Math.min(widest, maxLabel) + labelGap + sidePadding);
    }
}
