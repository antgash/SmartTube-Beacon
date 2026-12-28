package com.liskovsoft.smartyoutubetv2.common.beacon;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Binder;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Process;
import android.os.SystemClock;
import android.text.TextUtils;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.liskovsoft.googlecommon.service.oauth.YouTubeAccount;
import com.liskovsoft.mediaserviceinterfaces.oauth.Account;
import com.liskovsoft.sharedutils.mylogger.Log;
import com.liskovsoft.sharedutils.prefs.GlobalPreferences;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.PlaybackPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.dialogs.AccountSelectionPresenter;
import com.liskovsoft.smartyoutubetv2.common.misc.MediaServiceManager;
import com.liskovsoft.smartyoutubetv2.common.prefs.AppPrefs;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * beacon: lets the beacon launcher tie an account to each of its (Nuvio) profiles. Only apps signed with the same
 * key as this one may call it, and no tokens ever leave the app.
 * <ul>
 * <li><code>call("accounts")</code>: the signed-in accounts as parallel lists <code>keys</code>, <code>names</code>
 * and <code>subs</code> (email or handle, may be empty), plus <code>selected</code> (a key, or "guest").</li>
 * <li><code>call("select", key, {name})</code>: makes that account the current one ("guest" = signed out). The
 * <code>name</code> is used when the key is no longer known. Answers <code>result</code> = ok, same, not_found, or
 * later: a video is playing, so the account changes once it stops.</li>
 * </ul>
 */
public class BeaconAccountsProvider extends ContentProvider {
    private static final String TAG = BeaconAccountsProvider.class.getSimpleName();
    public static final String METHOD_ACCOUNTS = "accounts";
    public static final String METHOD_SELECT = "select";
    public static final String GUEST = "guest";
    private static final long PLAYING_CHECK_MS = 5_000;
    private static final long LOAD_WAIT_MS = 4_000;
    private static final Handler sHandler = new Handler(Looper.getMainLooper());
    /** The switch waiting for the video to stop (main thread only). */
    private static Runnable sWaiting;

    @Override
    public boolean onCreate() {
        return true;
    }

    @Nullable
    @Override
    public Bundle call(@NonNull String method, @Nullable String arg, @Nullable Bundle extras) {
        checkCaller();

        Context context = getContext().getApplicationContext();

        if (METHOD_ACCOUNTS.equals(method)) {
            return list(loadAccounts(context));
        }

        if (METHOD_SELECT.equals(method)) {
            return result(select(context, loadAccounts(context), arg, extras != null ? extras.getString("name") : null));
        }

        return null;
    }

    private void checkCaller() {
        int uid = Binder.getCallingUid();

        if (uid != Process.myUid() && getContext().getPackageManager().checkSignatures(uid, Process.myUid()) != PackageManager.SIGNATURE_MATCH) {
            throw new SecurityException("Only beacon may use this");
        }
    }

    /** The app may have been started just for this call: its accounts are then read on another thread. Waits for them. */
    private static List<Account> loadAccounts(Context context) {
        MediaServiceManager manager = MediaServiceManager.instance();
        AppPrefs.instance(context); // listens for the account change, so per-account settings follow
        boolean hasStored = !TextUtils.isEmpty(GlobalPreferences.instance(context).getMediaServiceAccountData());

        List<Account> result = snapshot(manager);
        long until = SystemClock.uptimeMillis() + LOAD_WAIT_MS;

        // Loaded once the list has stopped growing
        while (hasStored && SystemClock.uptimeMillis() < until) {
            SystemClock.sleep(50);
            List<Account> next = snapshot(manager);
            if (!next.isEmpty() && next.size() == result.size()) {
                return next;
            }
            result = next;
        }

        return result;
    }

    private static List<Account> snapshot(MediaServiceManager manager) {
        List<Account> result = new ArrayList<>();
        manager.loadAccounts(accounts -> {
            if (accounts != null) {
                for (Account account : accounts) {
                    if (account != null && !account.isEmpty()) {
                        result.add(account);
                    }
                }
            }
        });
        return result;
    }

    static Bundle list(List<Account> accounts) {
        ArrayList<String> keys = new ArrayList<>();
        ArrayList<String> names = new ArrayList<>();
        ArrayList<String> subs = new ArrayList<>();
        String selected = GUEST;

        for (Account account : accounts) {
            keys.add(keyOf(account));
            names.add(nameOf(account));
            subs.add(account.getEmail() != null ? account.getEmail() : "");
            if (account.isSelected()) {
                selected = keyOf(account);
            }
        }

        Bundle bundle = result("ok");
        bundle.putStringArrayList("keys", keys);
        bundle.putStringArrayList("names", names);
        bundle.putStringArrayList("subs", subs);
        bundle.putString("selected", selected);
        return bundle;
    }

    /** Stays the same when the person signs in again (unlike the token), and tells a login's channels apart. */
    static String keyOf(Account account) {
        String pageId = account instanceof YouTubeAccount ? ((YouTubeAccount) account).getPageIdToken() : null;

        if (!TextUtils.isEmpty(pageId)) {
            return "p:" + pageId;
        }

        return !TextUtils.isEmpty(account.getEmail()) ? "e:" + account.getEmail() : "n:" + account.getName();
    }

    private static String nameOf(Account account) {
        return !TextUtils.isEmpty(account.getName()) ? account.getName() : account.getEmail();
    }

    /** The account with this key, else the only one with this name, else null. */
    static Account find(List<Account> accounts, String key, String name) {
        for (Account account : accounts) {
            if (keyOf(account).equals(key)) {
                return account;
            }
        }

        Account match = null;

        for (Account account : accounts) {
            if (name != null && name.equals(nameOf(account))) {
                if (match != null) {
                    return null; // two of them: don't guess
                }
                match = account;
            }
        }

        return match;
    }

    private static String select(Context context, List<Account> accounts, String key, String name) {
        boolean guest = GUEST.equals(key);
        Account account = guest ? null : find(accounts, key, name);

        if (key == null || (!guest && account == null)) {
            return "not_found";
        }

        String[] answer = {"ok"};
        CountDownLatch done = new CountDownLatch(1);

        Runnable run = () -> {
            cancelWaiting(); // the newest choice wins
            if (isCurrent(account)) {
                answer[0] = "same";
            } else if (PlaybackPresenter.instance(context).isPlaying()) {
                answer[0] = "later";
                selectWhenStopped(context, account);
            } else {
                AccountSelectionPresenter.instance(context).selectAccount(account);
            }
            done.countDown();
        };

        if (Looper.myLooper() == Looper.getMainLooper()) {
            run.run();
        } else {
            sHandler.post(run);
            try {
                if (!done.await(10, TimeUnit.SECONDS)) {
                    return "later"; // the app is busy; it's still queued
                }
            } catch (InterruptedException e) {
                return "later";
            }
        }

        Log.d(TAG, "Account asked for by beacon: " + answer[0]);
        return answer[0];
    }

    private static boolean isCurrent(Account account) {
        Account current = MediaServiceManager.instance().getSelectedAccount();
        return account == null ? current == null : current != null && keyOf(account).equals(keyOf(current));
    }

    private static void selectWhenStopped(Context context, Account account) {
        sWaiting = () -> {
            if (PlaybackPresenter.instance(context).isPlaying()) {
                sHandler.postDelayed(sWaiting, PLAYING_CHECK_MS);
                return;
            }
            sWaiting = null;
            if (!isCurrent(account)) {
                AccountSelectionPresenter.instance(context).selectAccount(account);
            }
        };
        sHandler.postDelayed(sWaiting, PLAYING_CHECK_MS);
    }

    /** Someone picked an account by hand (or beacon asked for another one): forget the waiting switch. */
    public static void cancelWaiting() {
        if (sWaiting != null) {
            sHandler.removeCallbacks(sWaiting);
            sWaiting = null;
        }
    }

    private static Bundle result(String result) {
        Bundle bundle = new Bundle();
        bundle.putString("result", result);
        return bundle;
    }

    @Nullable
    @Override
    public Cursor query(@NonNull Uri uri, @Nullable String[] projection, @Nullable String selection, @Nullable String[] selectionArgs, @Nullable String sortOrder) {
        return null;
    }

    @Nullable
    @Override
    public String getType(@NonNull Uri uri) {
        return null;
    }

    @Nullable
    @Override
    public Uri insert(@NonNull Uri uri, @Nullable ContentValues values) {
        return null;
    }

    @Override
    public int delete(@NonNull Uri uri, @Nullable String selection, @Nullable String[] selectionArgs) {
        return 0;
    }

    @Override
    public int update(@NonNull Uri uri, @Nullable ContentValues values, @Nullable String selection, @Nullable String[] selectionArgs) {
        return 0;
    }
}
