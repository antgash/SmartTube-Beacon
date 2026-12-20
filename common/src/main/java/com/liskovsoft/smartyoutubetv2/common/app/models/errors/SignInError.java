package com.liskovsoft.smartyoutubetv2.common.app.models.errors;

import android.content.Context;
import com.liskovsoft.smartyoutubetv2.common.R;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.YTSignInPresenter;

public class SignInError implements ErrorFragmentData {
    private final Context mContext;
    private final String mSectionTitle; // beacon: named in the sign-in page heading

    public SignInError(Context context) {
        this(context, null);
    }

    public SignInError(Context context, String sectionTitle) {
        mContext = context;
        mSectionTitle = sectionTitle;
    }

    /** beacon: the side-menu section this page is shown in, or null. */
    public String getSectionTitle() {
        return mSectionTitle;
    }

    @Override
    public void onAction() {
        YTSignInPresenter.instance(mContext).start();
    }

    @Override
    public String getMessage() {
        return mContext.getString(R.string.library_signin_to_show_more);
    }

    @Override
    public String getActionText() {
        return mContext.getString(R.string.action_signin);
    }
}
