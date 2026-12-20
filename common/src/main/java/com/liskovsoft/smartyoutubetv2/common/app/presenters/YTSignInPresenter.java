package com.liskovsoft.smartyoutubetv2.common.app.presenters;

import android.annotation.SuppressLint;
import android.content.Context;

import com.liskovsoft.mediaserviceinterfaces.ServiceManager;
import com.liskovsoft.sharedutils.mylogger.Log;
import com.liskovsoft.sharedutils.rx.RxHelper;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.dialogs.AccountSelectionPresenter;
import com.liskovsoft.youtubeapi.service.YouTubeServiceManager;

import io.reactivex.disposables.Disposable;

public class YTSignInPresenter extends SignInPresenter {
    private static final String TAG = YTSignInPresenter.class.getSimpleName();
    private static final String SIGN_IN_URL = "https://yt.be/activate"; // 18+, no search history
    private static final String QR_SIGN_IN_URL = "https://youtube.com/qr/activate/";
    //private static final String SIGN_IN_URL = "https://youtube.com/tv/activate"; // 18+, no search history
    //private static final String SIGN_IN_URL = "https://youtube.com/activate"; // age restricted, supports search history
    @SuppressLint("StaticFieldLeak")
    private static YTSignInPresenter sInstance;
    private final ServiceManager mService;
    private Disposable mSignInAction;
    // beacon: accounts that existed before this sign-in, so the new one can be picked out afterwards
    private java.util.List<com.liskovsoft.mediaserviceinterfaces.oauth.Account> mAccountsBefore;

    private YTSignInPresenter(Context context) {
        super(context);
        mService = YouTubeServiceManager.instance();
    }

    public static YTSignInPresenter instance(Context context) {
        if (sInstance == null) {
            sInstance = new YTSignInPresenter(context);
        }

        sInstance.setContext(context);

        return sInstance;
    }

    public void unhold() {
        RxHelper.disposeActions(mSignInAction);
        sInstance = null;
    }

    @Override
    public void onViewDestroyed() {
        super.onViewDestroyed();
        unhold();
    }

    @Override
    public void onViewInitialized() {
        super.onViewInitialized();
        RxHelper.disposeActions(mSignInAction);
        updateUserCode();
    }

    @Override
    public void onActionClicked() {
        if (getView() != null) {
            getView().close();
        }
    }

    private void updateUserCode() {
        java.util.List<com.liskovsoft.mediaserviceinterfaces.oauth.Account> before = mService.getSignInService().getAccounts();
        mAccountsBefore = before != null ? new java.util.ArrayList<>(before) : new java.util.ArrayList<>();
        mSignInAction = mService.getSignInService().signInObserve()
                .subscribe(
                        userCode ->
                                getView().showCode(userCode, SIGN_IN_URL, QR_SIGN_IN_URL + userCode.replace(" ", "-")),
                        error -> {
                            Log.e(TAG, "Sign in error: %s", error.getMessage());
                            if (getView() != null) {
                                getView().showCode(error.getMessage(), "");
                            }
                        },
                        () -> {
                            // Success
                            if (getView() != null) {
                                getView().close();
                            }

                            // beacon: switch straight to the account that was just added and say so
                            // (was: open the account picker dialog)
                            if (!switchToNewAccount()) {
                                AccountSelectionPresenter.instance(getContext()).show(true);
                            }
                        }
                 );
    }

    private boolean switchToNewAccount() {
        java.util.List<com.liskovsoft.mediaserviceinterfaces.oauth.Account> after = mService.getSignInService().getAccounts();
        if (after == null || getContext() == null) {
            return false;
        }
        com.liskovsoft.mediaserviceinterfaces.oauth.Account added = null;
        for (com.liskovsoft.mediaserviceinterfaces.oauth.Account account : after) {
            if (mAccountsBefore != null && mAccountsBefore.contains(account)) {
                continue;
            }
            if (added == null || account.isSelected()) {
                added = account;
            }
        }
        if (added == null) {
            return false;
        }
        AccountSelectionPresenter.instance(getContext()).selectAccount(added);
        String name = added.getName() != null ? added.getName() : added.getEmail();
        if (name != null) {
            com.liskovsoft.sharedutils.helpers.MessageHelpers.showMessage(getContext(),
                    getContext().getString(com.liskovsoft.smartyoutubetv2.common.R.string.beacon_signed_in_as, name));
        }
        return true;
    }

    /** beacon: code callbacks for the sign-in page shown right on Home when signed out. */
    public interface BeaconCodeListener {
        void onCode(String userCode, String signInUrl, String qrUrl);
        void onError(String message);
    }

    /**
     * beacon: start a sign-in without the sign-in screen (signed-out Home page, mockup smarttube-signed-out/B).
     * On success the new account is picked, same as the sign-in screen. Dispose the result to stop waiting.
     */
    public Disposable beaconSignInOnPage(BeaconCodeListener listener) {
        java.util.List<com.liskovsoft.mediaserviceinterfaces.oauth.Account> before = mService.getSignInService().getAccounts();
        mAccountsBefore = before != null ? new java.util.ArrayList<>(before) : new java.util.ArrayList<>();
        return mService.getSignInService().signInObserve()
                .subscribe(
                        userCode -> listener.onCode(userCode, SIGN_IN_URL, QR_SIGN_IN_URL + userCode.replace(" ", "-")),
                        error -> {
                            Log.e(TAG, "Sign in error: %s", error.getMessage());
                            listener.onError(error.getMessage());
                        },
                        () -> {
                            if (!switchToNewAccount()) {
                                AccountSelectionPresenter.instance(getContext()).show(true);
                            }
                        }
                );
    }

    public void start() {
        super.start();
        RxHelper.disposeActions(mSignInAction);
    }
}
