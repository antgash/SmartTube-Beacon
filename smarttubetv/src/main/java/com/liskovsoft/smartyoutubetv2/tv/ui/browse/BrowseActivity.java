package com.liskovsoft.smartyoutubetv2.tv.ui.browse;

import android.os.Bundle;
import android.view.KeyEvent;

import com.liskovsoft.mediaserviceinterfaces.oauth.Account;
import com.liskovsoft.sharedutils.helpers.MessageHelpers;
import com.liskovsoft.smartyoutubetv2.common.beacon.BeaconSplashState;
import com.liskovsoft.smartyoutubetv2.common.misc.MediaServiceManager;
import com.liskovsoft.smartyoutubetv2.common.misc.MediaServiceManager.AccountChangeListener;
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData;
import com.liskovsoft.smartyoutubetv2.common.utils.Utils;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.beacon.BeaconSplash;
import com.liskovsoft.smartyoutubetv2.tv.ui.common.LeanbackActivity;

public class BrowseActivity extends LeanbackActivity implements AccountChangeListener {
    private static final String TAG = BrowseActivity.class.getSimpleName();
    private String mLook;
    private boolean mIsLookOutdated;
    private boolean mIsResumed;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mLook = getLook();
        MediaServiceManager.instance().addAccountListener(this);
        try {
            setContentView(R.layout.fragment_main);
        } catch (NoClassDefFoundError e) {
            // Failed resolution of: Landroidx/lifecycle/ViewTreeLifecycleOwner;
            MessageHelpers.showMessage(this, e.getMessage());
        }

        // beacon: first launch covers Home with the logo splash while it loads
        if (BeaconSplashState.takePending()) {
            BeaconSplash.show(this);
        }
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getAction() == KeyEvent.ACTION_DOWN) {
            BeaconSplash.dismissNow(); // a key press means the user wants Home now
        }
        return super.dispatchKeyEvent(event);
    }

    @Override
    protected void onDestroy() {
        MediaServiceManager.instance().removeAccountListener(this);
        BeaconSplash.release(this);
        super.onDestroy();
    }

    @Override
    protected void onResume() {
        super.onResume();
        mIsResumed = true;
        applyLookIfNeeded();
    }

    @Override
    protected void onPause() {
        mIsResumed = false;
        super.onPause();
    }

    /**
     * beacon: accounts have their own settings, so the new one can have another color scheme or size. Those are only
     * read at the start, so the app restarts itself, as after picking a color scheme. Not while it's in the
     * background (beacon switched the account): then it happens when the app is opened again.
     */
    @Override
    public void onAccountChanged(Account account) {
        mIsLookOutdated = !getLook().equals(mLook);
        if (mIsResumed) {
            applyLookIfNeeded();
        }
    }

    private void applyLookIfNeeded() {
        if (mIsLookOutdated) {
            mIsLookOutdated = false;
            Utils.restartTheApp(this);
        }
    }

    private String getLook() {
        MainUIData data = MainUIData.instance(this);
        return data.getColorScheme().nameResId + ":" + data.getUIScale() + ":" + data.getThumbsShown();
    }

    @Override
    protected void initTheme() {
        int browseThemeResId = MainUIData.instance(this).getColorScheme().browseThemeResId;
        if (browseThemeResId > 0) {
            setTheme(browseThemeResId);
        }
    }
}
