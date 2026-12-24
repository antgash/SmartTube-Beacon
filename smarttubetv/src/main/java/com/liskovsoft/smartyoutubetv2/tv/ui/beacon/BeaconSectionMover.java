package com.liskovsoft.smartyoutubetv2.tv.ui.beacon;

import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.app.Activity;
import android.content.res.TypedArray;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.util.TypedValue;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.leanback.widget.ArrayObjectAdapter;
import androidx.leanback.widget.PageRow;
import androidx.leanback.widget.VerticalGridView;
import androidx.recyclerview.widget.RecyclerView;

import com.liskovsoft.smartyoutubetv2.common.app.presenters.BrowsePresenter;
import com.liskovsoft.smartyoutubetv2.common.beacon.BeaconSounds;
import com.liskovsoft.smartyoutubetv2.tv.R;

import java.util.ArrayList;
import java.util.List;

/**
 * beacon: moves a side menu section in place, the way beacon's dock does it (HomeActivity.startRearrange).
 * The section is picked up, Up/Down slide it along the menu, OK puts it down and Back puts everything back.
 * Settings and the Update item keep their places.
 */
public final class BeaconSectionMover {
    private static final float LIFT_SCALE = 1.04f;
    private static final long LIFT_MS = 150;

    /** Told when a section is put down, wherever it ended up. */
    public interface Listener {
        void onPutDown();
    }

    private final Activity mActivity;
    private final BrowsePresenter mPresenter;
    private final VerticalGridView mGrid;
    private final ArrayObjectAdapter mRows;
    private final Listener mListener;
    private final int[] mGridLoc = new int[2];
    private final int[] mContentLoc = new int[2];
    private final int[] mItemLoc = new int[2];
    private final ViewTreeObserver.OnPreDrawListener mFollow = this::placeHint;

    private Object mRow; // the picked up section, null when there is none
    private int mShift; // how far it is from where it was picked up
    private boolean mOkDown;
    private View mItem;
    private View mPill;
    private Drawable mPillBackground;
    private TextView mHint;

    public BeaconSectionMover(Activity activity, BrowsePresenter presenter, VerticalGridView grid,
                              ArrayObjectAdapter rows, Listener listener) {
        mActivity = activity;
        mPresenter = presenter;
        mGrid = grid;
        mRows = rows;
        mListener = listener;
    }

    public boolean isActive() {
        return mRow != null;
    }

    /** @return true when the section was picked up */
    public boolean pickUp(int index) {
        if (isActive() || index < 0 || index >= mRows.size() || !isMovable(index)) {
            return false;
        }
        RecyclerView.ViewHolder holder = mGrid.findViewHolderForAdapterPosition(index);
        if (holder == null) {
            return false;
        }

        mRow = mRows.get(index);
        mShift = 0;
        mOkDown = false;
        mItem = holder.itemView;
        // the menu wraps each row in a frame
        mPill = mItem instanceof ViewGroup && ((ViewGroup) mItem).getChildCount() > 0 ? ((ViewGroup) mItem).getChildAt(0) : mItem;
        mPillBackground = mPill.getBackground();
        mPill.setBackground(liftedPill());
        if (!mPill.hasFocus()) {
            mPill.requestFocus();
        }
        scale(LIFT_SCALE);
        showHint();
        return true;
    }

    /** @return true when the key was used */
    public boolean onKey(KeyEvent event) {
        if (!isActive()) {
            return false;
        }
        boolean down = event.getAction() == KeyEvent.ACTION_DOWN;
        switch (event.getKeyCode()) {
            case KeyEvent.KEYCODE_DPAD_UP:
            case KeyEvent.KEYCODE_DPAD_DOWN:
                if (down && slide(event.getKeyCode() == KeyEvent.KEYCODE_DPAD_DOWN ? 1 : -1)) {
                    BeaconSounds.slide();
                }
                return true;
            case KeyEvent.KEYCODE_DPAD_LEFT:
            case KeyEvent.KEYCODE_DPAD_RIGHT:
            case KeyEvent.KEYCODE_MENU:
                return true;
            case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_ENTER:
            case KeyEvent.KEYCODE_NUMPAD_ENTER:
                // the OK press that chose "Rearrange" may still be ending: only a new press counts
                if (down) {
                    mOkDown |= event.getRepeatCount() == 0;
                } else if (mOkDown) {
                    putDown(true);
                }
                return true;
            case KeyEvent.KEYCODE_BACK:
                if (!down) {
                    putDown(false);
                }
                return true;
            default:
                return false;
        }
    }

    /** Puts the section down here, or back where it was. */
    public void putDown(boolean save) {
        if (!isActive()) {
            return;
        }
        if (!save) {
            while (mShift != 0 && slide(mShift > 0 ? -1 : 1)) {
                // back one place at a time
            }
        } else if (mShift != 0) {
            List<Integer> order = new ArrayList<>();
            for (int i = 0; i < mRows.size(); i++) {
                order.add(sectionId(i));
            }
            mPresenter.saveSectionOrder(order);
        }

        mRow = null;
        mPill.setBackground(mPillBackground);
        scale(1f);
        hideHint();
        mItem = null;
        mPill = null;
        mPillBackground = null;
        mListener.onPutDown();
    }

    private boolean slide(int dir) {
        int from = mRows.indexOf(mRow);
        int to = from + dir;
        if (from < 0 || to < 0 || to >= mRows.size() || !isMovable(to)) {
            return false;
        }
        mRows.move(from, to);
        mShift += dir;
        return true;
    }

    private boolean isMovable(int index) {
        return mPresenter.isSectionMovable(sectionId(index));
    }

    private int sectionId(int index) {
        return (int) ((PageRow) mRows.get(index)).getHeaderItem().getId();
    }

    // ---------------------------------------------------------------- looks

    private void scale(float to) {
        // not view.animate(): the list uses (and cancels) that one to slide its rows
        ObjectAnimator.ofPropertyValuesHolder(mItem,
                PropertyValuesHolder.ofFloat(View.SCALE_X, to),
                PropertyValuesHolder.ofFloat(View.SCALE_Y, to)).setDuration(LIFT_MS).start();
    }

    private Drawable liftedPill() {
        GradientDrawable pill = new GradientDrawable();
        pill.setColor(themeColor(R.attr.beaconRailPill, 0xFF4B505B));
        pill.setCornerRadius(mActivity.getResources().getDimension(R.dimen.beacon_rail_icon_box) / 2);
        pill.setStroke(dp(1.5f), 0xD9FFFFFF);
        return pill;
    }

    /** The "how to move it" bubble, level with the picked up section, just outside the menu so every section stays in view. */
    private void showHint() {
        ViewGroup content = mActivity.findViewById(android.R.id.content);
        SpannableStringBuilder text = new SpannableStringBuilder();
        int[][] parts = {
                {R.string.beacon_rearrange_keys, R.string.beacon_rearrange_move},
                {R.string.beacon_rearrange_ok, R.string.beacon_rearrange_place},
                {R.string.beacon_rearrange_back, R.string.beacon_rearrange_cancel}};
        for (int[] part : parts) {
            int start = text.length();
            text.append(mActivity.getString(part[0]));
            text.setSpan(new ForegroundColorSpan(Color.WHITE), start, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            text.append(mActivity.getString(part[1]));
        }

        GradientDrawable panel = new GradientDrawable();
        panel.setColor(themeColor(R.attr.beaconMenuPanel, 0xFF282C33));
        panel.setCornerRadius(dp(14));
        panel.setStroke(Math.max(1, dp(0.5f)), 0x26FFFFFF);

        mHint = new TextView(mActivity);
        mHint.setText(text);
        mHint.setTextColor(0xFFB4B8C0);
        mHint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        mHint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        mHint.setSingleLine(true);
        mHint.setPadding(dp(14), dp(8), dp(14), dp(8));
        mHint.setBackground(panel);
        if (Build.VERSION.SDK_INT >= 21) {
            mHint.setElevation(dp(6));
        }
        mHint.setAlpha(0f);
        content.addView(mHint, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        mHint.getViewTreeObserver().addOnPreDrawListener(mFollow);
        mHint.animate().alpha(1f).setDuration(LIFT_MS).start();
    }

    private boolean placeHint() {
        TextView hint = mHint;
        if (hint == null || mItem == null) {
            return true;
        }
        ((View) hint.getParent()).getLocationInWindow(mContentLoc);
        mGrid.getLocationInWindow(mGridLoc);
        mItem.getLocationInWindow(mItemLoc);
        boolean rtl = mGrid.getLayoutDirection() == View.LAYOUT_DIRECTION_RTL;
        int x = rtl ? mGridLoc[0] - dp(12) - hint.getWidth() : mGridLoc[0] + mGrid.getWidth() + dp(12);
        float middle = mItemLoc[1] + mItem.getHeight() * mItem.getScaleY() / 2f;
        hint.setX(x - mContentLoc[0]);
        hint.setY(middle - hint.getHeight() / 2f - mContentLoc[1]);
        return true;
    }

    private void hideHint() {
        TextView hint = mHint;
        mHint = null;
        if (hint == null) {
            return;
        }
        hint.getViewTreeObserver().removeOnPreDrawListener(mFollow);
        ViewGroup parent = (ViewGroup) hint.getParent();
        hint.animate().alpha(0f).setDuration(120).withEndAction(() -> parent.removeView(hint)).start();
    }

    private int themeColor(int attr, int fallback) {
        TypedArray a = mActivity.obtainStyledAttributes(new int[] {attr});
        int color = a.getColor(0, fallback);
        a.recycle();
        return color;
    }

    private int dp(float value) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, mActivity.getResources().getDisplayMetrics()));
    }
}
