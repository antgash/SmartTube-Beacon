package com.liskovsoft.smartyoutubetv2.tv.ui.signin;

import android.os.Bundle;
import androidx.leanback.app.GuidedStepSupportFragment;
import com.liskovsoft.smartyoutubetv2.tv.ui.common.LeanbackActivity;

public class SignInActivity extends LeanbackActivity {
    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (null == savedInstanceState) {
            // beacon: new sign-in screen (QR + steps in one panel); SignInFragment is the old GuidedStep one
            getSupportFragmentManager().beginTransaction()
                    .replace(android.R.id.content, new BeaconSignInFragment())
                    .commit();
        }
    }

    @Override
    public void finish() {
        super.finish();

        finishReally();
    }
}
