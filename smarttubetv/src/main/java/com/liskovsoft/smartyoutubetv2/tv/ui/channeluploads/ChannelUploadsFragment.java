package com.liskovsoft.smartyoutubetv2.tv.ui.channeluploads;

import android.animation.ArgbEvaluator;
import android.animation.ValueAnimator;
import android.content.res.Resources;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.leanback.widget.OnChildViewHolderSelectedListener;
import androidx.leanback.widget.VerticalGridView;
import androidx.recyclerview.widget.RecyclerView;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.ChannelUploadsPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.interfaces.VideoGroupPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.views.ChannelUploadsView;
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.beacon.BeaconFadeTopLayout;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.video.GridFragmentHelper;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.video.VideoGridFragment;
import com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.misc.ProgressBarManager;

public class ChannelUploadsFragment extends VideoGridFragment implements ChannelUploadsView {
    private static final String SELECTED_ITEM_INDEX = "SelectedItemIndex";
    private ProgressBarManager mProgressBarManager;
    private ChannelUploadsPresenter mChannelUploadsPresenter;
    private boolean mIsFragmentCreated;
    private int mRestoredItemIndex = -1;
    // beacon: pinned title
    private static final float TITLE_SCROLLED_SCALE = 0.72f;
    private static final int TITLE_ANIMATION_MS = 200;
    private final ArgbEvaluator mColorEvaluator = new ArgbEvaluator();
    private TextView mTitle;
    private BeaconFadeTopLayout mGridDock;
    private ValueAnimator mTitleAnimator;
    private float mTitleProgress; // 0 - first row, 1 - scrolled
    private float mTitleTarget;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(null); // Real restore takes place in the presenter

        mRestoredItemIndex = savedInstanceState != null ? savedInstanceState.getInt(SELECTED_ITEM_INDEX, -1) : -1;
        mIsFragmentCreated = true;
        mChannelUploadsPresenter = ChannelUploadsPresenter.instance(getContext());
        mChannelUploadsPresenter.setView(this);

        mProgressBarManager = new ProgressBarManager();
    }

    @Override
    protected VideoGroupPresenter getMainPresenter() {
        return ChannelUploadsPresenter.instance(getContext());
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);

        // Not robust. Because tab content often changed after reloading.
        outState.putInt(SELECTED_ITEM_INDEX, getPosition());
    }

    @Override
    public void onActivityCreated(@Nullable Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);

        // Don't move to onCreateView
        mProgressBarManager.setRootView((ViewGroup) getActivity().findViewById(android.R.id.content).getRootView());

        mChannelUploadsPresenter.onViewInitialized();

        // Restore state after crash
        setPosition(mRestoredItemIndex);
        mRestoredItemIndex = -1;
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.beacon_playlist_grid, container, false);
    }

    @Override
    public void onViewCreated(View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        mTitle = view.findViewById(R.id.beacon_playlist_title);
        mGridDock = view.findViewById(R.id.browse_grid_dock);
        mTitleTarget = 0;
        applyTitleProgress(0);

        setupGridPadding();
        setupTitleShrink();
    }

    @Override
    protected void centerGrid() {
        // setupGridPadding() centers the cards on this page
    }

    @Override
    public void onDestroyView() {
        cancelTitleAnimation();
        mTitle = null;
        mGridDock = null;

        super.onDestroyView();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        mChannelUploadsPresenter.onViewDestroyed();
    }

    public void onFinish() {
        mChannelUploadsPresenter.onFinish();
    }

    @Override
    public void onResume() {
        super.onResume();

        if (!mIsFragmentCreated) {
            mChannelUploadsPresenter.onViewResumed();
        }

        mIsFragmentCreated = false;
    }

    @Override
    public void showProgressBar(boolean show) {
        if (show) {
            mProgressBarManager.show();
        } else {
            mProgressBarManager.hide();
        }
    }

    @Override
    public void showTitle(String title) {
        if (mTitle != null) {
            mTitle.setText(title);
        }
    }

    /**
     * beacon: center the cards, so the gaps on the left and right match, and leave room for the title
     */
    private void setupGridPadding() {
        VerticalGridView browseGrid = getBrowseGrid();

        if (browseGrid == null) {
            return;
        }

        Resources res = getResources();
        int columns = getGridPresenter().getNumberOfColumns();
        int cardWidth = GridFragmentHelper.getCardDimensPx(
                getContext(), R.dimen.card_width, R.dimen.card_height, MainUIData.instance(getContext()).getVideoGridScale()).first;
        int cardsWidth = columns * cardWidth + (columns - 1) * res.getDimensionPixelSize(R.dimen.grid_item_horizontal_spacing);
        int side = Math.max(browseGrid.getPaddingLeft(), (res.getDisplayMetrics().widthPixels - cardsWidth) / 2);

        browseGrid.setPadding(side, res.getDimensionPixelSize(R.dimen.beacon_playlist_first_row_top), side, browseGrid.getPaddingBottom());

        ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) mTitle.getLayoutParams();
        params.leftMargin = side;
        params.rightMargin = side;
        mTitle.setLayoutParams(params);
    }

    /**
     * beacon: the title stays on top, but gets smaller and gray once the selection leaves the first row
     */
    private void setupTitleShrink() {
        VerticalGridView browseGrid = getBrowseGrid();

        if (browseGrid == null) {
            return;
        }

        int columns = getGridPresenter().getNumberOfColumns();

        browseGrid.addOnChildViewHolderSelectedListener(new OnChildViewHolderSelectedListener() {
            @Override
            public void onChildViewHolderSelected(RecyclerView parent, RecyclerView.ViewHolder child, int position, int subposition) {
                animateTitle(position >= columns ? 1 : 0); // NO_POSITION (empty grid) counts as the top
            }
        });
    }

    private void animateTitle(float target) {
        if (mTitleTarget == target) {
            return;
        }

        mTitleTarget = target;
        cancelTitleAnimation();
        mTitleAnimator = ValueAnimator.ofFloat(mTitleProgress, target);
        mTitleAnimator.setDuration(TITLE_ANIMATION_MS);
        mTitleAnimator.addUpdateListener(animation -> applyTitleProgress((float) animation.getAnimatedValue()));
        mTitleAnimator.start();
    }

    private void applyTitleProgress(float progress) {
        mTitleProgress = progress;

        if (mTitle == null) {
            return;
        }

        float scale = 1 - (1 - TITLE_SCROLLED_SCALE) * progress;
        boolean isRtl = mTitle.getLayoutDirection() == View.LAYOUT_DIRECTION_RTL;
        mTitle.setPivotX(isRtl ? mTitle.getWidth() : 0);
        mTitle.setPivotY(0);
        mTitle.setScaleX(scale);
        mTitle.setScaleY(scale);
        mTitle.setTextColor((int) mColorEvaluator.evaluate(progress,
                ContextCompat.getColor(mTitle.getContext(), R.color.beacon_playlist_title),
                ContextCompat.getColor(mTitle.getContext(), R.color.beacon_playlist_title_scrolled)));
        mGridDock.setFadeStrength(progress);
    }

    private void cancelTitleAnimation() {
        if (mTitleAnimator != null) {
            mTitleAnimator.cancel();
            mTitleAnimator = null;
        }
    }
}
