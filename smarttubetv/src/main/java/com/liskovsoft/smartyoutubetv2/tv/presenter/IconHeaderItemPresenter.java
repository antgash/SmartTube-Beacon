package com.liskovsoft.smartyoutubetv2.tv.presenter;

import android.content.Context;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.widget.ImageViewCompat;
import androidx.leanback.widget.HeaderItem;
import androidx.leanback.widget.ListRow;
import androidx.leanback.widget.PageRow;
import androidx.leanback.widget.Presenter;
import androidx.leanback.widget.RowHeaderPresenter;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.DataSource;
import com.bumptech.glide.load.engine.GlideException;
import com.bumptech.glide.request.RequestListener;
import com.bumptech.glide.request.target.Target;
import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.sharedutils.mylogger.Log;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil;

public class IconHeaderItemPresenter extends RowHeaderPresenter {
    private static final String TAG = IconHeaderItemPresenter.class.getSimpleName();
    private float mUnselectedAlpha;
    private final int mResId;
    private final String mIconUrl;
    private Drawable mDefaultIcon;

    public IconHeaderItemPresenter(int resId, String iconUrl) {
        mResId = resId;
        mIconUrl = iconUrl;
    }

    @Override
    public ViewHolder onCreateViewHolder(ViewGroup viewGroup) {
        // beacon: side menu items stay fully lit; the current one gets a circle, the focused one a pill
        mUnselectedAlpha = 1.0f;
        LayoutInflater inflater = (LayoutInflater) viewGroup.getContext()
                .getSystemService(Context.LAYOUT_INFLATER_SERVICE);
        mDefaultIcon = new ColorDrawable(ContextCompat.getColor(viewGroup.getContext(), R.color.lb_grey));

        View view = inflater.inflate(R.layout.icon_header_item, null);
        view.setAlpha(mUnselectedAlpha); // Initialize icons to be at half-opacity.
        applyRailHighlights(view);

        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(Presenter.ViewHolder viewHolder, Object item) {
        HeaderItem headerItem;

        if (item instanceof PageRow) {
            headerItem = ((PageRow) item).getHeaderItem();
        } else {
            headerItem = ((ListRow) item).getHeaderItem();
        }

        View rootView = viewHolder.view;
        rootView.setFocusable(true);

        ImageView iconView = rootView.findViewById(R.id.header_icon);
        if (iconView != null) {
            if (mIconUrl != null) {
                Glide.with(rootView.getContext())
                        .load(mIconUrl)
                        .apply(ViewUtil.glideOptions().error(mDefaultIcon))
                        .listener(mErrorListener)
                        .into(iconView);

                //ViewUtil.makeMonochrome(iconView);
            } else {
                int resId = beaconIcon(mResId);
                Drawable icon = resId > 0 ? ContextCompat.getDrawable(rootView.getContext(), resId) : mDefaultIcon;
                iconView.setImageDrawable(icon);
                if (mResId > 0 && mResId != R.drawable.action_info) { // beacon: built-in icons follow the menu colour; Update keeps its red dot
                    ImageViewCompat.setImageTintList(iconView,
                            ContextCompat.getColorStateList(rootView.getContext(), R.color.beacon_rail_fg));
                }
            }
        }

        TextView label = rootView.findViewById(R.id.header_label);
        if (label != null) {
            label.setText(headerItem.getName());
            label.setTextColor(ContextCompat.getColorStateList(rootView.getContext(), R.color.beacon_rail_fg));
        }
    }

    /**
     * beacon: outline icon set from the menu mockups in place of SmartTube's section icons.
     */
    public static int beaconIcon(int resId) {
        if (resId == R.drawable.icon_home) return R.drawable.beacon_ic_home;
        if (resId == R.drawable.icon_shorts) return R.drawable.beacon_ic_shorts;
        if (resId == R.drawable.icon_trending) return R.drawable.beacon_ic_trending;
        if (resId == R.drawable.icon_kids_home) return R.drawable.beacon_ic_kids;
        if (resId == R.drawable.icon_sports) return R.drawable.beacon_ic_sports;
        if (resId == R.drawable.icon_live) return R.drawable.beacon_ic_live;
        if (resId == R.drawable.icon_gaming) return R.drawable.beacon_ic_gaming;
        if (resId == R.drawable.icon_news) return R.drawable.beacon_ic_news;
        if (resId == R.drawable.icon_music) return R.drawable.beacon_ic_music;
        if (resId == R.drawable.icon_channels) return R.drawable.beacon_ic_channels;
        if (resId == R.drawable.icon_subscriptions) return R.drawable.beacon_ic_subscriptions;
        if (resId == R.drawable.icon_history) return R.drawable.beacon_ic_history;
        if (resId == R.drawable.icon_blocked_channels) return R.drawable.beacon_ic_blocked;
        if (resId == R.drawable.icon_playlist) return R.drawable.beacon_ic_playlists;
        if (resId == R.drawable.icon_my_videos) return R.drawable.beacon_ic_myvideos;
        if (resId == R.drawable.icon_notification) return R.drawable.beacon_ic_notifications;
        if (resId == R.drawable.icon_queue) return R.drawable.beacon_ic_queue;
        if (resId == R.drawable.icon_settings) return R.drawable.beacon_ic_settings;
        if (resId == R.drawable.action_info) return R.drawable.beacon_ic_update; // side-menu Update item
        return resId;
    }

    /**
     * beacon: focused item in the open menu gets a pill in a lighter shade of the theme's colour
     * (?attr/beaconRailPill, white icon and text); faint circle on the current section.
     */
    private static void applyRailHighlights(View view) {
        Context context = view.getContext();
        int accent = 0x1FFFFFFF;
        float box = context.getResources().getDimension(R.dimen.beacon_rail_icon_box);

        android.content.res.TypedArray a = context.obtainStyledAttributes(new int[] {R.attr.beaconRailPill});
        int pillColor = a.getColor(0, 0xFF4B505B);
        a.recycle();
        GradientDrawable pill = new GradientDrawable();
        pill.setColor(pillColor);
        pill.setCornerRadius(box / 2);
        StateListDrawable rowBg = new StateListDrawable();
        rowBg.addState(new int[] {android.R.attr.state_focused}, pill);
        view.setBackground(rowBg);

        View icon = view.findViewById(R.id.header_icon);
        if (icon != null) {
            GradientDrawable circle = new GradientDrawable();
            circle.setShape(GradientDrawable.OVAL);
            circle.setColor(accent);
            StateListDrawable iconBg = new StateListDrawable();
            iconBg.addState(new int[] {android.R.attr.state_activated}, circle);
            icon.setBackground(iconBg);
        }
    }

    @Override
    public void onUnbindViewHolder(Presenter.ViewHolder viewHolder) {
        // NOP
    }

    // TODO: This is a temporary fix. Remove me when leanback onCreateViewHolder no longer sets the
    // mUnselectAlpha, and also assumes the xml inflation will return a RowHeaderView.
    @Override
    protected void onSelectLevelChanged(RowHeaderPresenter.ViewHolder holder) {
        holder.view.setAlpha(mUnselectedAlpha + holder.getSelectLevel() *
                (1.0f - mUnselectedAlpha));
    }

    private final RequestListener<Drawable> mErrorListener = new RequestListener<Drawable>() {
        @Override
        public boolean onLoadFailed(@Nullable GlideException e, Object model, Target<Drawable> target, boolean isFirstResource) {
            Log.e(TAG, "Glide load failed: " + e);
            return false;
        }

        @Override
        public boolean onResourceReady(Drawable resource, Object model, Target<Drawable> target, DataSource dataSource, boolean isFirstResource) {
            return false;
        }
    };
}
