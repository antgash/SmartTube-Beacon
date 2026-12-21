package com.liskovsoft.smartyoutubetv2.common.app.models.errors;

import java.util.List;

/**
 * beacon: the side-menu Update item's page data. The tv side draws it as a card (mockup
 * smarttube-update/A-update-card); {@link #getMessage()} / {@link #getActionText()} keep the stock
 * text page working as a fallback.
 */
public class AppUpdateError implements ErrorFragmentData {
    private final String mVersionName;
    private final List<String> mChangelog;
    private final String mMessage;
    private final String mActionText;
    private final Runnable mInstall;
    private final Runnable mLater;

    public AppUpdateError(String versionName, List<String> changelog, String message, String actionText,
                          Runnable install, Runnable later) {
        mVersionName = versionName;
        mChangelog = changelog;
        mMessage = message;
        mActionText = actionText;
        mInstall = install;
        mLater = later;
    }

    public String getVersionName() {
        return mVersionName;
    }

    public List<String> getChangelog() {
        return mChangelog;
    }

    /** Hides the Update item until the next update check finds it again. */
    public void onLater() {
        if (mLater != null) {
            mLater.run();
        }
    }

    @Override
    public void onAction() {
        if (mInstall != null) {
            mInstall.run();
        }
    }

    @Override
    public String getMessage() {
        return mMessage;
    }

    @Override
    public String getActionText() {
        return mActionText;
    }
}
