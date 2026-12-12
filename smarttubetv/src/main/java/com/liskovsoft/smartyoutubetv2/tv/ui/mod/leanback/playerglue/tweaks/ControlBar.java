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
package com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.playerglue.tweaks;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.Rect;
import android.graphics.RectF;
import android.view.Gravity;
import android.view.ViewTreeObserver;
import android.widget.ImageView;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.playerglue.tooltips.BeaconControls;

import java.util.ArrayList;

class ControlBar extends LinearLayout {

    public interface OnChildFocusedListener {

        public void onChildFocusedListener(View child, View focused);
    }

    private int mChildMarginFromCenter;
    private OnChildFocusedListener mOnChildFocusedListener;
    // Can't set to static. Because we have two control bars.
    private int mLastFocusIndex = -1;
    // MOD: Sync focus index between rows
    private static int sSharedFocusIndex = -1;
    private boolean mIsSharedFocusEnabled = true;
    private boolean mDefaultFocusToMiddle = true;
    private boolean mFocusRecovery = true;

    // beacon: grouped row (gaps between groups, rounded capsule behind groups 2+, dark icon on the white focus disc)
    private final Paint mCapsulePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF mCapsuleRect = new RectF();
    private int mButtonGap;
    private int mGroupGap;
    private int mCapsulePad;
    private final ViewTreeObserver.OnGlobalFocusChangeListener mFocusTint =
            new ViewTreeObserver.OnGlobalFocusChangeListener() {
                @Override
                public void onGlobalFocusChanged(View oldFocus, View newFocus) {
                    updateFocusTint();
                }
            };

    public ControlBar(Context context, AttributeSet attrs) {
        super(context, attrs);
        resetFocus(); // MOD: reset global focus index
        initBeacon();
    }

    public ControlBar(Context context, AttributeSet attrs, int defStyle) {
        super(context, attrs, defStyle);
        resetFocus(); // MOD: reset global focus index
        initBeacon();
    }

    private boolean mDarkFocusIcons = true;

    private void initBeacon() {
        mButtonGap = getResources().getDimensionPixelSize(R.dimen.beacon_ctl_gap);
        mGroupGap = getResources().getDimensionPixelSize(R.dimen.beacon_ctl_group_gap);
        mCapsulePad = getResources().getDimensionPixelSize(R.dimen.beacon_ctl_capsule_pad);
        mCapsulePaint.setColor(BeaconPlayerTheme.capsule(getContext()));
        mDarkFocusIcons = BeaconPlayerTheme.isLight(BeaconPlayerTheme.focus(getContext()));
        setGravity(Gravity.CENTER_VERTICAL);
        setPadding(mCapsulePad, mCapsulePad, mCapsulePad, mCapsulePad);
        setClipToPadding(false);
        setWillNotDraw(false);
    }

    private static int groupOf(View child) {
        Object tag = child.getTag(R.id.beacon_ctl_group);
        return tag instanceof Integer ? (Integer) tag : BeaconControls.GROUP_MORE;
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        getViewTreeObserver().addOnGlobalFocusChangeListener(mFocusTint);
    }

    @Override
    protected void onDetachedFromWindow() {
        getViewTreeObserver().removeOnGlobalFocusChangeListener(mFocusTint);
        super.onDetachedFromWindow();
    }

    private void updateFocusTint() {
        for (int i = 0; i < getChildCount(); i++) {
            View child = getChildAt(i);
            View icon = child.findViewById(R.id.icon);
            if (!(icon instanceof ImageView)) {
                continue;
            }
            boolean dark = mDarkFocusIcons && child.hasFocus() && child.getTag(R.id.beacon_ctl_keep) == null;
            if (dark) {
                ((ImageView) icon).setColorFilter(0xFF111111, PorterDuff.Mode.SRC_IN);
            } else {
                ((ImageView) icon).clearColorFilter();
            }
        }
    }

    @Override
    protected void dispatchDraw(Canvas canvas) {
        // Capsule behind each run of buttons from the same group (channel and play/skip have none)
        int i = 0;
        int count = getChildCount();
        while (i < count) {
            View first = getChildAt(i);
            int group = groupOf(first);
            int j = i;
            while (j + 1 < count && groupOf(getChildAt(j + 1)) == group) {
                j++;
            }
            if (group >= BeaconControls.GROUP_SOCIAL && first.getVisibility() == View.VISIBLE) {
                View last = getChildAt(j);
                int top = Integer.MAX_VALUE;
                int bottom = Integer.MIN_VALUE;
                for (int k = i; k <= j; k++) {
                    top = Math.min(top, getChildAt(k).getTop());
                    bottom = Math.max(bottom, getChildAt(k).getBottom());
                }
                mCapsuleRect.set(first.getLeft() - mCapsulePad, top - mCapsulePad,
                        last.getRight() + mCapsulePad, bottom + mCapsulePad);
                float radius = mCapsuleRect.height() / 2f;
                canvas.drawRoundRect(mCapsuleRect, radius, radius, mCapsulePaint);
            }
            i = j + 1;
        }
        super.dispatchDraw(canvas);
    }

    void setDefaultFocusToMiddle(boolean defaultFocusToMiddle) {
        mDefaultFocusToMiddle = defaultFocusToMiddle;
    }

    /**
     * MOD: enable/disable focus restoration
     */
    void setFocusRecovery(boolean focusRecovery) {
        mFocusRecovery = focusRecovery;
    }

    /**
     * MOD: synced navigation between rows
     */
    void setSharedFocusEnabled(boolean enabled) {
        mIsSharedFocusEnabled = enabled;
    }

    void resetFocus() {
        setFocusIndex(-1);
    }

    int getDefaultFocusIndex() {
        // beacon: start on play/pause
        for (int i = 0; i < getChildCount(); i++) {
            if (getChildAt(i).getTag(R.id.beacon_ctl_play) != null) {
                return i;
            }
        }
        return mDefaultFocusToMiddle ? getChildCount() / 2 : 0;
    }

    @Override
    protected boolean onRequestFocusInDescendants(int direction, Rect previouslyFocusedRect) {
        if (getChildCount() > 0) {
            // MOD: fix situation when rows have different length
            if (getFocusIndex() >= getChildCount()) {
                setFocusIndex(getChildCount() - 1);
            }

            int index = getFocusIndex() >= 0 && getFocusIndex() < getChildCount()
                    ? getFocusIndex() : getDefaultFocusIndex();

            if (getChildAt(index).requestFocus(direction, previouslyFocusedRect)) {
                return true;
            }
        }
        return super.onRequestFocusInDescendants(direction, previouslyFocusedRect);
    }

    @Override
    public void addFocusables(ArrayList<View> views, int direction, int focusableMode) {
        if ((direction == ViewGroup.FOCUS_UP || direction == ViewGroup.FOCUS_DOWN)) {
            if (getFocusIndex() >= 0 && getFocusIndex() < getChildCount()) {
                views.add(getChildAt(getFocusIndex()));
            } else if (getChildCount() > 0) {
                views.add(getChildAt(getDefaultFocusIndex()));
            }
        } else {
            super.addFocusables(views, direction, focusableMode);
        }
    }

    public void setOnChildFocusedListener(OnChildFocusedListener listener) {
        mOnChildFocusedListener = listener;
    }

    public void setChildMarginFromCenter(int marginFromCenter) {
        mChildMarginFromCenter = marginFromCenter;
    }

    @Override
    public void requestChildFocus(View child, View focused) {
        super.requestChildFocus(child, focused);
        updateFocusTint();
        if (mFocusRecovery) {
            setFocusIndex(indexOfChild(child));
        }
        if (mOnChildFocusedListener != null) {
            mOnChildFocusedListener.onChildFocusedListener(child, focused);
        }
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
        if (mButtonGap > 0) {
            // beacon: fixed small gap between buttons, bigger gap between groups
            int extra = 0;
            for (int i = 1; i < getChildCount(); i++) {
                View child = getChildAt(i);
                int margin = mButtonGap + (groupOf(getChildAt(i - 1)) != groupOf(child) ? mGroupGap : 0);
                LayoutParams lp = (LayoutParams) child.getLayoutParams();
                if (lp.getMarginStart() != margin) {
                    extra += margin - lp.getMarginStart();
                    lp.setMarginStart(margin);
                    child.setLayoutParams(lp);
                }
            }
            if (extra != 0) {
                super.onMeasure(widthMeasureSpec, heightMeasureSpec);
            }
            return;
        }
        if (mChildMarginFromCenter <= 0) {
            return;
        }

        int totalExtraMargin = 0;
        for (int i = 0; i < getChildCount() - 1; i++) {
            View first = getChildAt(i);
            View second = getChildAt(i+1);
            int measuredWidth = first.getMeasuredWidth() + second.getMeasuredWidth();
            int marginStart = mChildMarginFromCenter - measuredWidth / 2;
            LayoutParams lp = (LayoutParams) second.getLayoutParams();
            int extraMargin = marginStart - lp.getMarginStart();
            lp.setMarginStart(marginStart);
            second.setLayoutParams(lp);
            totalExtraMargin += extraMargin;
        }
        setMeasuredDimension(getMeasuredWidth() + totalExtraMargin, getMeasuredHeight());
    }

    private void setFocusIndex(int index) {
        mLastFocusIndex = index;
        if (index != -1) // don't reset global focus between player launches
            sSharedFocusIndex = index;
    }

    private int getFocusIndex() {
        return mIsSharedFocusEnabled ? sSharedFocusIndex : mLastFocusIndex;
    }
}
