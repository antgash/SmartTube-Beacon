package com.liskovsoft.leanbackassistant.beacon;

import android.text.TextUtils;

import com.liskovsoft.googlecommon.service.oauth.YouTubeAccount;
import com.liskovsoft.mediaserviceinterfaces.oauth.Account;
import com.liskovsoft.youtubeapi.service.YouTubeServiceManager;

/** beacon: names an account for the launcher, without tokens. */
public final class BeaconAccountKey {
    public static final String GUEST = "guest";

    private BeaconAccountKey() {
    }

    /** Stays the same when the person signs in again (unlike the token), and tells a login's channels apart. */
    public static String of(Account account) {
        String pageId = account instanceof YouTubeAccount ? ((YouTubeAccount) account).getPageIdToken() : null;

        if (!TextUtils.isEmpty(pageId)) {
            return "p:" + pageId;
        }

        return !TextUtils.isEmpty(account.getEmail()) ? "e:" + account.getEmail() : "n:" + account.getName();
    }

    /**
     * The number put on the Recommended row's videos: whose account they were fetched for. Only a hash, because other
     * apps can read the row. beacon works out the same number (TubeAccounts.rowOwner there). Never 0.
     */
    public static int rowOwner(Account account) {
        int hash = (account != null ? of(account) : GUEST).hashCode();
        return hash != 0 ? hash : 1;
    }

    /** The same for the account in use now. */
    public static int currentRowOwner() {
        return rowOwner(YouTubeServiceManager.instance().getSignInService().getSelectedAccount());
    }
}
