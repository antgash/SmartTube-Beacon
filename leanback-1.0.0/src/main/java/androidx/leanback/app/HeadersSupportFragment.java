/*
 * Copyright (C) 2014 The Android Open Source Project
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

package androidx.leanback.app;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.View;
import android.view.View.OnLayoutChangeListener;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.leanback.R;
import androidx.leanback.widget.ClassPresenterSelector;
import androidx.leanback.widget.DividerPresenter;
import androidx.leanback.widget.DividerRow;
import androidx.leanback.widget.FocusHighlightHelper;
import androidx.leanback.widget.HorizontalGridView;
import androidx.leanback.widget.ItemBridgeAdapter;
import androidx.leanback.widget.PresenterSelector;
import androidx.leanback.widget.Row;
import androidx.leanback.widget.RowHeaderPresenter;
import androidx.leanback.widget.SectionRow;
import androidx.leanback.widget.VerticalGridView;
import androidx.recyclerview.widget.RecyclerView;

/**
 * An fragment containing a list of row headers. Implementation must support three types of rows:
 * <ul>
 *     <li>{@link DividerRow} rendered by {@link DividerPresenter}.</li>
 *     <li>{@link Row} rendered by {@link RowHeaderPresenter}.</li>
 *     <li>{@link SectionRow} rendered by {@link RowHeaderPresenter}.</li>
 * </ul>
 * Use {@link #setPresenterSelector(PresenterSelector)} in subclass constructor to customize
 * Presenters. App may override {@link BrowseSupportFragment#onCreateHeadersSupportFragment()}.
 */
public class HeadersSupportFragment extends BaseRowSupportFragment {

    /**
     * Interface definition for a callback to be invoked when a header item is clicked.
     */
    public interface OnHeaderClickedListener {
        /**
         * Called when a header item has been clicked.
         *
         * @param viewHolder Row ViewHolder object corresponding to the selected Header.
         * @param row Row object corresponding to the selected Header.
         */
        void onHeaderClicked(RowHeaderPresenter.ViewHolder viewHolder, Row row);
    }

    /**
     * Interface definition for a callback to be invoked when a header item is selected.
     */
    public interface OnHeaderViewSelectedListener {
        /**
         * Called when a header item has been selected.
         *
         * @param viewHolder Row ViewHolder object corresponding to the selected Header.
         * @param row Row object corresponding to the selected Header.
         */
        void onHeaderSelected(RowHeaderPresenter.ViewHolder viewHolder, Row row);
    }

    private OnHeaderViewSelectedListener mOnHeaderViewSelectedListener;
    OnHeaderClickedListener mOnHeaderClickedListener;
    private boolean mHeadersEnabled = true;
    private boolean mHeadersGone = false;
    // beacon: icon rail (see BrowseSupportFragment)
    private boolean mRailMode;
    private View mActivatedHeader;
    private boolean mRailExpanded;
    private int mRailSelected = -1;
    private int mBackgroundColor;
    private Drawable mRailPanelDrawable; // beacon: open menu background (follows the page background)
    private boolean mBackgroundColorSet;

    private static final PresenterSelector sHeaderPresenter = new ClassPresenterSelector()
            .addClassPresenter(DividerRow.class, new DividerPresenter())
            .addClassPresenter(SectionRow.class,
                    new RowHeaderPresenter(R.layout.lb_section_header, false))
            .addClassPresenter(Row.class, new RowHeaderPresenter(R.layout.lb_header));

    public HeadersSupportFragment() {
        setPresenterSelector(sHeaderPresenter);
        FocusHighlightHelper.setupHeaderItemFocusHighlight(getBridgeAdapter());
    }

    public void setOnHeaderClickedListener(OnHeaderClickedListener listener) {
        mOnHeaderClickedListener = listener;
    }

    public void setOnHeaderViewSelectedListener(OnHeaderViewSelectedListener listener) {
        mOnHeaderViewSelectedListener = listener;
    }

    @Override
    VerticalGridView findGridViewFromRoot(View view) {
        return (VerticalGridView) view.findViewById(R.id.browse_headers);
    }

    @Override
    void onRowSelected(RecyclerView parent, RecyclerView.ViewHolder viewHolder,
            int position, int subposition) {
        // beacon: mark the current section so the rail can show it while collapsed
        View selected = viewHolder != null ? viewHolder.itemView : null;
        if (selected != mActivatedHeader) {
            if (mActivatedHeader != null) {
                mActivatedHeader.setActivated(false);
            }
            if (selected != null) {
                selected.setActivated(true);
            }
            mActivatedHeader = selected;
        }
        mRailSelected = position;
        updateRailHidden();
        if (mOnHeaderViewSelectedListener != null) {
            if (viewHolder != null && position >= 0) {
                ItemBridgeAdapter.ViewHolder vh = (ItemBridgeAdapter.ViewHolder) viewHolder;
                mOnHeaderViewSelectedListener.onHeaderSelected(
                        (RowHeaderPresenter.ViewHolder) vh.getViewHolder(), (Row) vh.getItem());
            } else {
                mOnHeaderViewSelectedListener.onHeaderSelected(null, null);
            }
        }
    }

    private final ItemBridgeAdapter.AdapterListener mAdapterListener =
            new ItemBridgeAdapter.AdapterListener() {
        @Override
        public void onCreate(final ItemBridgeAdapter.ViewHolder viewHolder) {
            View headerView = viewHolder.getViewHolder().view;
            headerView.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (mOnHeaderClickedListener != null) {
                        mOnHeaderClickedListener.onHeaderClicked(
                                (RowHeaderPresenter.ViewHolder) viewHolder.getViewHolder(),
                                (Row) viewHolder.getItem());
                    }
                }
            });
            if (mWrapper != null) {
                viewHolder.itemView.addOnLayoutChangeListener(sLayoutChangeListener);
            } else {
                headerView.addOnLayoutChangeListener(sLayoutChangeListener);
            }
        }

    };

    static OnLayoutChangeListener sLayoutChangeListener = new OnLayoutChangeListener() {
        @Override
        public void onLayoutChange(View v, int left, int top, int right, int bottom,
            int oldLeft, int oldTop, int oldRight, int oldBottom) {
            v.setPivotX(v.getLayoutDirection() == View.LAYOUT_DIRECTION_RTL ? v.getWidth() : 0);
            v.setPivotY(v.getMeasuredHeight() / 2);
        }
    };

    @Override
    int getLayoutResourceId() {
        return R.layout.lb_headers_fragment;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        final VerticalGridView listView = getVerticalGridView();
        if (listView == null) {
            return;
        }
        if (mBackgroundColorSet) {
            listView.setBackgroundColor(mBackgroundColor);
            updateFadingEdgeToBrandColor(mBackgroundColor);
        } else {
            Drawable d = listView.getBackground();
            if (d instanceof ColorDrawable) {
                updateFadingEdgeToBrandColor(((ColorDrawable) d).getColor());
            }
        }
        listView.addOnChildAttachStateChangeListener(new RecyclerView.OnChildAttachStateChangeListener() {
            @Override
            public void onChildViewAttachedToWindow(@NonNull View child) {
                applyRailHidden(listView, child);
            }

            @Override
            public void onChildViewDetachedFromWindow(@NonNull View child) {
                child.setAlpha(1f);
            }
        });
        // beacon: holding Up stops on the first section; a fresh press goes on up to the top bar
        // (profile, search).
        listView.setOnKeyInterceptListener(event -> onRailKey(event) || mRailMode
                && event.getKeyCode() == android.view.KeyEvent.KEYCODE_DPAD_UP
                && event.getAction() == android.view.KeyEvent.ACTION_DOWN
                && event.getRepeatCount() > 0
                && listView.getSelectedPosition() <= 0);
        if (mRailMode) {
            setRailMode(true);
            applyRailBackground(listView);
        }
        updateListViewVisibility();
    }

    /** beacon: sees each key pressed on the side menu first; true = used. */
    protected boolean onRailKey(android.view.KeyEvent event) {
        return false;
    }

    private void updateListViewVisibility() {
        final VerticalGridView listView = getVerticalGridView();
        if (listView != null) {
            getView().setVisibility(mHeadersGone ? View.GONE : View.VISIBLE);
            if (!mHeadersGone) {
                if (mHeadersEnabled || mRailMode) {
                    listView.setChildrenVisibility(View.VISIBLE);
                } else {
                    listView.setChildrenVisibility(View.INVISIBLE);
                }
            }
        }
    }

    void setHeadersEnabled(boolean enabled) {
        mHeadersEnabled = enabled;
        updateListViewVisibility();
    }

    void setRailMode(boolean railMode) {
        mRailMode = railMode;
        if (getView() != null) {
            View fadingView = getView().findViewById(R.id.fade_out_edge);
            if (fadingView != null) {
                fadingView.setVisibility(railMode ? View.GONE : View.VISIBLE);
            }
        }
        updateListViewVisibility();
    }

    /**
     * beacon: collapsed rail sits on the page background, expanded panel gets the brand colour.
     */
    void setRailExpanded(boolean expanded, int panelColor, int expandedWidth, Drawable panelDrawable) {
        if (!mRailMode || getVerticalGridView() == null) {
            return;
        }
        mRailExpanded = expanded;
        mBackgroundColor = panelColor;
        mBackgroundColorSet = true;
        mRailPanelDrawable = panelDrawable;
        VerticalGridView grid = getVerticalGridView();
        applyRailBackground(grid);
        // The list keeps its open width while collapsed (the rail just clips it), so labels don't re-wrap.
        ViewGroup.LayoutParams lp = grid.getLayoutParams();
        if (lp != null && lp.width != expandedWidth) {
            lp.width = expandedWidth;
            grid.setLayoutParams(lp);
        }
        updateRailHidden();
    }

    /**
     * beacon: while the rail is collapsed, icons above the current section are hidden so they
     * never show behind the profile picture. The open menu shows every section.
     */
    private void updateRailHidden() {
        VerticalGridView grid = getVerticalGridView();
        if (grid == null) {
            return;
        }
        for (int i = 0; i < grid.getChildCount(); i++) {
            applyRailHidden(grid, grid.getChildAt(i));
        }
    }

    void applyRailHidden(VerticalGridView grid, View child) {
        // beacon: the rail list stays put now (see setAlignment), so nothing sits behind the profile
        // picture and every icon is shown.
        child.setAlpha(1f);
        // The faint current-section circle behind the icon only shows in the collapsed rail; the open
        // menu has just the pill. The pill needs focus, which touch doesn't give, so there the circle stays.
        if (mIconId == 0) {
            mIconId = child.getResources().getIdentifier("header_icon", "id", child.getContext().getPackageName());
        }
        View icon = mIconId != 0 ? child.findViewById(mIconId) : null;
        if (icon != null && icon.getBackground() != null) {
            icon.getBackground().setAlpha(mRailMode && mRailExpanded && !grid.isInTouchMode() ? 0 : 255);
        }
        // Labels only show in the open menu. Hiding them as soon as the menu starts closing stops
        // them being squeezed into "..." while the panel slides back to the icons.
        if (mLabelId == 0) {
            mLabelId = child.getResources().getIdentifier("header_label", "id", child.getContext().getPackageName());
        }
        View label = mLabelId != 0 ? child.findViewById(mLabelId) : null;
        if (label != null) {
            label.setAlpha(!mRailMode || mRailExpanded ? 1f : 0f);
        }
    }

    private int mIconId;
    private int mLabelId;

    /**
     * beacon: in rail mode the list stays still and the selection moves (like TizenTube). The first
     * item sits at the given offset (grid top padding = low edge); the list only scrolls once the
     * selection passes 75% of the height, and stops at the last item.
     */
    @Override
    public void setAlignment(int windowAlignOffsetTop) {
        VerticalGridView grid = getVerticalGridView();
        if (!mRailMode || grid == null) {
            super.setAlignment(windowAlignOffsetTop);
            return;
        }
        // bottom padding = high edge, so the last section (Settings) stops a little above the screen
        // edge; rows 2dp apart (leanback 21dp), close like TizenTube
        float density = grid.getResources().getDisplayMetrics().density;
        int bottom = Math.round(20 * density);
        grid.setVerticalSpacing(Math.round(2 * density));
        grid.setPadding(grid.getPaddingLeft(), windowAlignOffsetTop, grid.getPaddingRight(), bottom);
        grid.setItemAlignmentOffset(0);
        grid.setItemAlignmentOffsetPercent(VerticalGridView.ITEM_ALIGN_OFFSET_PERCENT_DISABLED);
        grid.setWindowAlignmentOffset(0);
        grid.setWindowAlignmentOffsetPercent(75f);
        grid.setWindowAlignment(VerticalGridView.WINDOW_ALIGN_BOTH_EDGE);
    }

    void setHeadersGone(boolean gone) {
        mHeadersGone = gone;
        updateListViewVisibility();
    }

    static class NoOverlappingFrameLayout extends FrameLayout {

        public NoOverlappingFrameLayout(Context context) {
            super(context);
        }

        /**
         * Avoid creating hardware layer for header dock.
         */
        @Override
        public boolean hasOverlappingRendering() {
            return false;
        }
    }

    // Wrapper needed because of conflict between RecyclerView's use of alpha
    // for ADD animations, and RowHeaderPresenter's use of alpha for selected level.
    final ItemBridgeAdapter.Wrapper mWrapper = new ItemBridgeAdapter.Wrapper() {
        @Override
        public void wrap(View wrapper, View wrapped) {
            ((FrameLayout) wrapper).addView(wrapped);
        }

        @Override
        public View createWrapper(View root) {
            return new NoOverlappingFrameLayout(root.getContext());
        }
    };
    @Override
    void updateAdapter() {
        super.updateAdapter();
        ItemBridgeAdapter adapter = getBridgeAdapter();
        adapter.setAdapterListener(mAdapterListener);
        adapter.setWrapper(mWrapper);
    }

    void setBackgroundColor(int color) {
        if (mRailMode && mBackgroundColorSet) {
            return; // beacon: the rail keeps its own colour; colour schemes don't repaint it
        }
        mBackgroundColor = color;
        mBackgroundColorSet = true;

        if (getVerticalGridView() != null) {
            if (mRailMode) {
                applyRailBackground(getVerticalGridView());
            } else {
                getVerticalGridView().setBackgroundColor(mBackgroundColor);
            }
            updateFadingEdgeToBrandColor(mBackgroundColor);
        }
    }

    /**
     * beacon: collapsed rail is transparent; the open menu uses the page background drawable when the
     * fragment provides one (gradient backgrounds), else the panel colour.
     */
    private void applyRailBackground(View grid) {
        if (mRailExpanded && mRailPanelDrawable != null) {
            grid.setBackground(mRailPanelDrawable);
        } else {
            grid.setBackgroundColor(mRailExpanded && mBackgroundColorSet ? mBackgroundColor : Color.TRANSPARENT);
        }
    }

    private void updateFadingEdgeToBrandColor(int backgroundColor) {
        View fadingView = getView().findViewById(R.id.fade_out_edge);
        Drawable background = fadingView.getBackground();
        if (background instanceof GradientDrawable) {
            background.mutate();
            ((GradientDrawable) background).setColors(
                    new int[] {Color.TRANSPARENT, backgroundColor});
        }
    }

    @Override
    public void onTransitionStart() {
        super.onTransitionStart();
        if (!mHeadersEnabled) {
            // When enabling headers fragment,  the RowHeaderView gets a focus but
            // isShown() is still false because its parent is INVISIBLE, accessibility
            // event is not sent.
            // Workaround is: prevent focus to a child view during transition and put
            // focus on it after transition is done.
            final VerticalGridView listView = getVerticalGridView();
            if (listView != null) {
                listView.setDescendantFocusability(ViewGroup.FOCUS_BEFORE_DESCENDANTS);
                if (listView.hasFocus()) {
                    listView.requestFocus();
                }
            }
        }
    }

    @Override
    public void onTransitionEnd() {
        if (mHeadersEnabled) {
            final VerticalGridView listView = getVerticalGridView();
            if (listView != null) {
                listView.setDescendantFocusability(ViewGroup.FOCUS_AFTER_DESCENDANTS);
                if (listView.hasFocus()) {
                    listView.requestFocus();
                }
            }
        }
        super.onTransitionEnd();
    }

    public boolean isScrolling() {
        return getVerticalGridView().getScrollState()
                != HorizontalGridView.SCROLL_STATE_IDLE;
    }
}
