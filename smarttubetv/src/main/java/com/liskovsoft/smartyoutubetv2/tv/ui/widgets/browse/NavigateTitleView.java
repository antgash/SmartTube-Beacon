package com.liskovsoft.smartyoutubetv2.tv.ui.widgets.browse;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.View;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.leanback.widget.SearchOrbView;
import androidx.leanback.widget.SearchOrbView.Colors;
import androidx.leanback.widget.TitleView;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.request.target.SimpleTarget;
import com.bumptech.glide.request.transition.Transition;
import com.liskovsoft.mediaserviceinterfaces.oauth.Account;
import com.liskovsoft.sharedutils.locale.LocaleUtility;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.PlaybackPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.SearchPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.dialogs.AccountSelectionPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.settings.AccountSettingsPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.settings.LanguageSettingsPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.views.PlaybackView;
import com.liskovsoft.smartyoutubetv2.common.app.views.ViewManager;
import com.liskovsoft.smartyoutubetv2.common.misc.MediaServiceManager;
import com.liskovsoft.smartyoutubetv2.common.misc.MediaServiceManager.AccountChangeListener;
import com.liskovsoft.smartyoutubetv2.common.prefs.common.DataChangeBase.OnDataChange;
import com.liskovsoft.smartyoutubetv2.common.prefs.GeneralData;
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData;
import com.liskovsoft.smartyoutubetv2.common.utils.Utils;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.playerglue.tooltips.TooltipCompatHandler;
import com.liskovsoft.smartyoutubetv2.tv.ui.widgets.search.LongClickSearchOrbView;
import com.liskovsoft.smartyoutubetv2.tv.ui.widgets.time.DateTimeView;
import com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil;

import java.util.Locale;

import static androidx.leanback.widget.TitleViewAdapter.BRANDING_VIEW_VISIBLE;
import static androidx.leanback.widget.TitleViewAdapter.FULL_VIEW_VISIBLE;
import static androidx.leanback.widget.TitleViewAdapter.SEARCH_VIEW_VISIBLE;

/**
 * View that supports dpad navigation between children<br/>
 * NOTE: You should set android:nextFocusLeft and android:nextFocusRight<br/>
 * https://stackoverflow.com/questions/38169378/use-multiple-orb-buttons-or-other-buttons-in-the-leanbacks-title-view<br/>
 * https://stackoverflow.com/questions/40802470/add-button-to-browsefragment
 */
public class NavigateTitleView extends TitleView implements OnDataChange, AccountChangeListener {
    private LongClickSearchOrbView mAccountView;
    private SearchOrbView mLanguageView;
    private SearchOrbView mExitPip;
    private TextView mPipTitle;
    private int mSearchVisibility = View.INVISIBLE;
    private int mBrandingVisibility = View.INVISIBLE;
    private DateTimeView mGlobalClock;
    private DateTimeView mGlobalDate;
    private android.widget.ImageView mBeaconMark; // beacon: theme-coloured mark left of the clock
    private boolean mHasBeaconMark;
    private SearchOrbView mSearchOrbView;
    // beacon: TizenTube-style mic button + search bar (replace the round search button)
    private android.widget.ImageView mMicView;
    private TextView mSearchBarView;
    private View mSearchPill; // beacon: one pill holding the mic and the search field (mockup A, Dec 21)
    private boolean mIsBeaconSearchEnabled;
    private boolean mInitDone;
    private int mFlags = FULL_VIEW_VISIBLE;
    private int mIconWidth;
    private int mIconHeight;
    private boolean mIsSearchOrbEnabled;
    private boolean mIsAccountViewEnabled;
    private boolean mIsLanguageViewEnabled;
    private boolean mIsGlobalClockEnabled;

    public NavigateTitleView(Context context) {
        super(context);
    }

    public NavigateTitleView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public NavigateTitleView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);

        // findViewById is null in constructor. Init mAccountView later.
    }

    @Override
    public View focusSearch(View focused, int direction) {
        View nextFoundFocusableViewInLayout = null;

        // Only concerned about focusing left and right at the moment
        if (direction == View.FOCUS_LEFT || direction == View.FOCUS_RIGHT) {

            // Try to find the next focusable item in this layout for the supplied direction
            int nextFoundFocusableViewInLayoutId = -1;
            switch(direction) {
                case View.FOCUS_LEFT :
                    nextFoundFocusableViewInLayoutId = focused.getNextFocusLeftId();
                    break;
                case View.FOCUS_RIGHT :
                    nextFoundFocusableViewInLayoutId = focused.getNextFocusRightId();
                    break;
            }

            // View id for next focus direction found....get the View
            if (nextFoundFocusableViewInLayoutId != -1) {
                nextFoundFocusableViewInLayout = findViewById(nextFoundFocusableViewInLayoutId);
            }
        }

        //  Return the found View in the layout if it's focusable
        if (nextFoundFocusableViewInLayout != null && nextFoundFocusableViewInLayout != focused && nextFoundFocusableViewInLayout.isFocusable()) {
            if (nextFoundFocusableViewInLayout.getVisibility() == View.VISIBLE) {
                return nextFoundFocusableViewInLayout;
            } else {
                return focusSearch(nextFoundFocusableViewInLayout, direction);
            }
        } else {
            // No focusable view found in layout...propagate to super (should invoke the BrowseFrameLayout.OnFocusSearchListener
            return super.focusSearch(focused, direction);
        }
    }

    @Override
    protected boolean onRequestFocusInDescendants(int direction, Rect previouslyFocusedRect) {
        // beacon: Up from the side menu goes to the profile picture right above it, not over to the search bar
        if (direction == View.FOCUS_UP && isSideMenuFocused() && mAccountView != null
                && mAccountView.getVisibility() == View.VISIBLE && mAccountView.requestFocus()) {
            return true;
        }
        // Gives focus to the SearchOrb first....if not...default to normal descendant focus search
        // beacon: the search bar takes the place of the search orb
        if (mSearchBarView != null && mSearchBarView.getVisibility() == View.VISIBLE && mSearchBarView.requestFocus()) {
            return true;
        }
        return getSearchAffordanceView().requestFocus() || super.onRequestFocusInDescendants(direction, previouslyFocusedRect);
    }

    /** beacon: the old view still holds the focus while this bar is being asked to take it */
    private boolean isSideMenuFocused() {
        View sideMenu = getRootView().findViewById(R.id.browse_headers_dock);
        return sideMenu != null && sideMenu.hasFocus();
    }

    @Override
    public void updateComponentsVisibility(int flags) {
        // Fix for: Fatal Exception: java.lang.IllegalStateException
        // Fragment has not been attached yet.
        // Inside: super.updateComponentsVisibility(flags);
        if (getWindowToken() == null) {
            return;
        }

        super.updateComponentsVisibility(flags);

        init();

        mFlags = flags;

        mSearchVisibility = (flags & SEARCH_VIEW_VISIBLE) == SEARCH_VIEW_VISIBLE
                ? View.VISIBLE : View.INVISIBLE;

        mBrandingVisibility = (flags & BRANDING_VIEW_VISIBLE) == BRANDING_VIEW_VISIBLE
                ? View.VISIBLE : View.INVISIBLE;

        if (mIsSearchOrbEnabled) {
            mSearchOrbView.setVisibility(View.GONE);
        }

        // beacon: the round search button is replaced by the mic button + search bar
        mSearchOrbView.setVisibility(View.GONE);
        if (mIsBeaconSearchEnabled) {
            setBeaconSearchVisibility(mSearchVisibility);
        }

        if (mIsAccountViewEnabled) {
            mAccountView.setVisibility(mSearchVisibility);
        }

        if (mIsLanguageViewEnabled) {
            mLanguageView.setVisibility(mSearchVisibility);
        }

        if (mExitPip != null && (PlaybackPresenter.instance(getContext()).isRunningInBackground() || mSearchVisibility != View.VISIBLE)) {
            mExitPip.setVisibility(mSearchVisibility);
            mPipTitle.setVisibility(mSearchVisibility);
        }

        if (mIsGlobalClockEnabled) {
            mGlobalClock.setVisibility(mBrandingVisibility);
        }

        if (mIsGlobalClockEnabled) {
            mGlobalDate.setVisibility(mBrandingVisibility);
        }

        if (mHasBeaconMark) {
            mBeaconMark.setVisibility(mBrandingVisibility);
        }
    }

    private void init() {
        if (mInitDone) {
            return;
        }

        MediaServiceManager.instance().addAccountListener(this);

        setupButtons();

        MainUIData mainUIData = MainUIData.instance(getContext());
        mainUIData.setOnChange(this);

        mInitDone = true;
    }

    private void setupButtons() {
        MainUIData mainUIData = MainUIData.instance(getContext());

        mSearchOrbView = findViewById(R.id.title_orb);

        mSearchPill = findViewById(R.id.beacon_search_pill);
        mMicView = findViewById(R.id.beacon_mic_orb);
        mMicView.setOnClickListener(v -> SearchPresenter.instance(getContext()).startVoice());
        TooltipCompatHandler.setTooltipText(mMicView, getContext().getString(R.string.title_search));
        mSearchBarView = findViewById(R.id.beacon_search_bar);
        mSearchBarView.setOnClickListener(v -> SearchPresenter.instance(getContext()).startSearch(null));
        applyBeaconSearchColors();

        mAccountView = findViewById(R.id.account_orb);
        // beacon: the focused orbs grow and glow past their row; don't let the bar clip them flat
        mAccountView.post(this::unclipBeaconOrbs);
        // beacon: open the account menu instead of cycling to the next account (which ended on "no account")
        mAccountView.setOnOrbClickedListener(v -> BeaconAccountMenu.show(mAccountView));
        mAccountView.setOnOrbLongClickedListener(v -> {
            AccountSettingsPresenter.instance(getContext()).show();
            return true;
        });
        TooltipCompatHandler.setTooltipText(mAccountView, getContext().getString(R.string.settings_accounts));

        mLanguageView = findViewById(R.id.language_orb);
        mLanguageView.setOnOrbClickedListener(v -> LanguageSettingsPresenter.instance(getContext()).show());
        TooltipCompatHandler.setTooltipText(mLanguageView, getContext().getString(R.string.settings_language_country));

        mExitPip = findViewById(R.id.exit_pip);
        mPipTitle = findViewById(R.id.pip_title);
        mExitPip.setOnOrbClickedListener(v -> ViewManager.instance(getContext()).startView(PlaybackView.class));
        if (mainUIData.isCardTextAutoScrollEnabled()) {
            ViewUtil.enableMarquee(mPipTitle);
        } else {
            ViewUtil.disableMarquee(mPipTitle); // beacon: the layout asks for scrolling
        }
        ViewUtil.setTextScrollSpeed(mPipTitle, mainUIData.getCardTextScrollSpeed());
        TooltipCompatHandler.setTooltipText(mExitPip, getContext().getString(R.string.return_to_background_video));

        mGlobalClock = findViewById(R.id.global_time);
        mGlobalClock.showDate(false);

        mGlobalDate = findViewById(R.id.global_date);
        mGlobalDate.showTime(false);
        mGlobalDate.showDate(true);

        // beacon: LumiTube mark, the same in every theme
        mBeaconMark = findViewById(R.id.beacon_top_mark);
        mHasBeaconMark = mBeaconMark != null;
        if (mHasBeaconMark) {
            mBeaconMark.setImageResource(R.drawable.beacon_top_mark);
            mBeaconMark.setVisibility(View.VISIBLE);
        }

        updateButtonsVisibility();
    }

    /**
     * beacon: let the focused (zoomed) orbs and their glow draw outside the button row and the
     * title view instead of being cut off flat at the top (Anthony's photo, Dec 13).
     */
    private void unclipBeaconOrbs() {
        android.view.ViewParent parent = mAccountView != null ? mAccountView.getParent() : null;
        for (int i = 0; i < 4 && parent instanceof android.view.ViewGroup; i++) {
            android.view.ViewGroup group = (android.view.ViewGroup) parent;
            group.setClipChildren(false);
            group.setClipToPadding(false);
            parent = group.getParent();
        }
    }

    /**
     * beacon: the pill, the mic and the search field go together. The mic and the field are hidden
     * with the pill so left/right focus (which skips hidden views) never lands on them.
     */
    private void setBeaconSearchVisibility(int visibility) {
        if (mSearchPill != null) {
            mSearchPill.setVisibility(visibility);
        }
        mMicView.setVisibility(visibility);
        mSearchBarView.setVisibility(visibility);
    }

    /**
     * beacon: one search pill with the mic inside (Anthony picked mockup A, Dec 21). At rest the pill
     * is the side menu's current-section fill (12% white over the theme's page colour) with a faint
     * edge; the mic sits in a slightly lighter circle, then a thin divider, magnifier and hint text.
     * Mic focused: its circle turns near-white with a dark icon. Search focused: the whole pill turns
     * near-white with dark text and icons.
     */
    private void applyBeaconSearchColors() {
        Context context = getContext();
        android.content.res.TypedArray a = context.obtainStyledAttributes(new int[] {R.attr.shelfBackground});
        int page = a.getColor(0, 0xFF1C1E22);
        a.recycle();
        int rest = mix(page, Color.WHITE, 0x1F / 255f);
        int light = ContextCompat.getColor(context, R.color.beacon_search_pill_focused);
        int dark = ContextCompat.getColor(context, R.color.beacon_search_pill_text_focused);
        int hint = ContextCompat.getColor(context, R.color.beacon_search_hint);
        float radius = getResources().getDimension(R.dimen.beacon_search_bar_height) / 2;
        int edge = Math.max(1, Math.round(getResources().getDisplayMetrics().density));

        android.graphics.drawable.GradientDrawable pillRest = new android.graphics.drawable.GradientDrawable();
        pillRest.setColor(rest);
        pillRest.setCornerRadius(radius);
        pillRest.setStroke(edge, 0x1AFFFFFF);
        android.graphics.drawable.GradientDrawable pillLit = new android.graphics.drawable.GradientDrawable();
        pillLit.setColor(light);
        pillLit.setCornerRadius(radius);
        pillLit.setStroke(edge, Color.WHITE);

        View divider = findViewById(R.id.beacon_search_divider);

        if (mSearchPill != null) {
            mSearchPill.setBackground(pillRest);
        }
        if (divider != null) {
            divider.setBackgroundColor(0x33FFFFFF);
        }

        // mic circle: lighter than the pill at rest, near-white with a dark icon when focused
        android.graphics.drawable.StateListDrawable micBg = new android.graphics.drawable.StateListDrawable();
        micBg.addState(new int[] {android.R.attr.state_focused}, circle(light));
        micBg.addState(new int[] {}, circle(0x14FFFFFF));
        android.content.res.ColorStateList micTint = new android.content.res.ColorStateList(
                new int[][] {new int[] {android.R.attr.state_focused}, new int[] {}},
                new int[] {dark, Color.WHITE});
        // while the search field is focused (pill lit), the mic shows dark on a faint dark circle
        android.graphics.drawable.Drawable micOnLit = circle(0x140E1426);
        android.content.res.ColorStateList micTintOnLit = android.content.res.ColorStateList.valueOf(dark);

        if (mMicView != null) {
            mMicView.setBackground(micBg);
            androidx.core.widget.ImageViewCompat.setImageTintList(mMicView, micTint);
        }

        if (mSearchBarView != null) {
            mSearchBarView.setBackgroundColor(Color.TRANSPARENT);
            android.content.res.ColorStateList text = new android.content.res.ColorStateList(
                    new int[][] {new int[] {android.R.attr.state_focused}, new int[] {}},
                    new int[] {dark, hint});
            mSearchBarView.setTextColor(text);
            androidx.core.widget.TextViewCompat.setCompoundDrawableTintList(mSearchBarView, text);
            mSearchBarView.setOnFocusChangeListener((v, hasFocus) -> {
                if (mSearchPill != null) {
                    mSearchPill.setBackground(hasFocus ? pillLit : pillRest);
                }
                if (divider != null) {
                    divider.setBackgroundColor(hasFocus ? 0x26000000 : 0x33FFFFFF);
                }
                if (mMicView != null) {
                    mMicView.setBackground(hasFocus ? micOnLit : micBg);
                    androidx.core.widget.ImageViewCompat.setImageTintList(mMicView, hasFocus ? micTintOnLit : micTint);
                }
            });
        }
    }

    private static android.graphics.drawable.GradientDrawable circle(int color) {
        android.graphics.drawable.GradientDrawable d = new android.graphics.drawable.GradientDrawable();
        d.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        d.setColor(color);
        return d;
    }

    private static int mix(int from, int to, float k) {
        return Color.rgb(Math.round(Color.red(from) + (Color.red(to) - Color.red(from)) * k),
                Math.round(Color.green(from) + (Color.green(to) - Color.green(from)) * k),
                Math.round(Color.blue(from) + (Color.blue(to) - Color.blue(from)) * k));
    }

    private void updateButtonsVisibility() {
        MainUIData mainUIData = MainUIData.instance(getContext());

        mIsSearchOrbEnabled = !mainUIData.isTopButtonEnabled(MainUIData.TOP_BUTTON_SEARCH);
        mIsAccountViewEnabled = mainUIData.isTopButtonEnabled(MainUIData.TOP_BUTTON_BROWSE_ACCOUNTS);
        mIsLanguageViewEnabled = mainUIData.isTopButtonEnabled(MainUIData.TOP_BUTTON_CHANGE_LANGUAGE);
        mIsGlobalClockEnabled = GeneralData.instance(getContext()).isGlobalClockEnabled();

        mSearchOrbView.setVisibility(View.GONE); // beacon: was mIsSearchOrbEnabled ? VISIBLE : GONE
        mIsBeaconSearchEnabled = mainUIData.isTopButtonEnabled(MainUIData.TOP_BUTTON_SEARCH);
        setBeaconSearchVisibility(mIsBeaconSearchEnabled ? View.VISIBLE : View.GONE);
        mAccountView.setVisibility(mIsAccountViewEnabled ? View.VISIBLE : View.GONE);
        mLanguageView.setVisibility(mIsLanguageViewEnabled ? View.VISIBLE : View.GONE);
        mGlobalClock.setVisibility(mIsGlobalClockEnabled ? View.VISIBLE : View.GONE);
        mGlobalDate.setVisibility(mIsGlobalClockEnabled ? View.VISIBLE : View.GONE);

        Utils.postDelayed(this::updateAccountIcon, 1_000); // give a time to engine to fetch an updated icon url
        //updateAccountIcon();
        updateLanguageIcon();
    }

    @Override
    protected void onVisibilityChanged(@NonNull View changedView, int visibility) {
        super.onVisibilityChanged(changedView, visibility);

        if (visibility == View.VISIBLE) { // scroll grid up, scroll grid down
            applyPipParameters();
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasWindowFocus) {
        super.onWindowFocusChanged(hasWindowFocus);

        if (hasWindowFocus) { // pip window closed, dialog closed
            applyPipParameters();
        }
    }

    @Override
    public void onAccountChanged(Account account) {
        updateAccountIcon();
    }

    private void applyPipParameters() {
        if (mExitPip != null) {
            int newVisibility = PlaybackPresenter.instance(getContext()).isRunningInBackground() ? mSearchVisibility : View.INVISIBLE;
            mExitPip.setVisibility(newVisibility);
            mPipTitle.setVisibility(newVisibility);

            if (newVisibility == View.VISIBLE) {
                Video video = PlaybackPresenter.instance(getContext()).getVideo();
                mPipTitle.setText(video != null ? String.format("%s - %s", video.getTitle(), video.getAuthor()) : "");
            }
        }
    }

    private void updateAccountIcon() {
        if (!mIsAccountViewEnabled) {
            return;
        }

        Account current = MediaServiceManager.instance().getSelectedAccount();

        if (current != null && current.getAvatarImageUrl() != null) {
            loadIcon(mAccountView, current.getAvatarImageUrl(), false);
            String accountName = current.getName() != null ? current.getName() : current.getEmail();
            //TooltipCompatHandler.setTooltipText(mAccountView, Utils.updateTooltip(getContext(), accountName));
            TooltipCompatHandler.setTooltipText(mAccountView, accountName);
        } else {
            Colors orbColors = mAccountView.getOrbColors();
            mAccountView.setOrbColors(new Colors(orbColors.color, orbColors.brightColor, ContextCompat.getColor(getContext(), R.color.orb_icon_color)));
            mAccountView.setOrbIcon(ContextCompat.getDrawable(getContext(), R.drawable.browse_title_account));
            TooltipCompatHandler.setTooltipText(mAccountView, getContext().getString(R.string.dialog_account_none));
        }
    }

    private void updateLanguageIcon() {
        if (!mIsLanguageViewEnabled) {
            return;
        }

        // Use delay to fix icon initialization on app boot
        Utils.postDelayed(() -> {
            Locale locale = LocaleUtility.getCurrentLocale(getContext());
            loadIcon(mLanguageView, Utils.getCountryFlagUrl(locale.getCountry()), true); // flag server could be down
            TooltipCompatHandler.setTooltipText(mLanguageView, String.format("%s (%s)", locale.getDisplayCountry(), locale.getDisplayLanguage()));
        }, 100);
    }

    private void loadIcon(SearchOrbView view, String url, boolean useCache) {
        if (view == null) {
            return;
        }

        // The view with GONE visibility has zero width and height
        if (view.getWidth() <= 0 || view.getHeight() <= 0) {
            Utils.postDelayed(() -> loadIcon(view, url, useCache), 500);
            return;
        }

        Context context = view.getContext();

        if (context instanceof Activity && !Utils.checkActivity((Activity) context)) {
            return;
        }

        // Size of the view might increase after icon change (bug on some firmwares). So, it's better to cache initial values.
        if (mIconWidth == 0 || mIconHeight == 0) {
            mIconWidth = view.getWidth();
            mIconHeight = view.getHeight();
        }

        try {
            loadIcon(context, view, url, mIconWidth, mIconHeight, useCache);
        } catch (ExceptionInInitializerError e) {
            // Glide Kivi error
            e.printStackTrace();
        }
    }

    private static void loadIcon(Context context, SearchOrbView view, String url, int iconWidth, int iconHeight, boolean useCache) {
        Glide.with(context)
                .load(url)
                .apply(ViewUtil.glideOptions())
                .diskCacheStrategy(useCache ? DiskCacheStrategy.ALL : DiskCacheStrategy.NONE)
                .circleCrop() // resize image
                .into(new SimpleTarget<Drawable>(iconWidth, iconHeight) {
                    @Override
                    public void onResourceReady(@NonNull Drawable resource, @Nullable Transition<? super Drawable> transition) {
                        Colors orbColors = view.getOrbColors();
                        view.setOrbColors(new Colors(orbColors.color, orbColors.brightColor, Color.TRANSPARENT));
                        view.setOrbIcon(resource);
                    }
                });
    }

    @Override
    public void onDataChange() {
        try {
            updateButtonsVisibility();
            updateComponentsVisibility(mFlags);
        } catch (IllegalStateException e) {
            // Fragment BrowseFragment has not been attached yet.
            e.printStackTrace();
        }
    }
}
