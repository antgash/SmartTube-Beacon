package com.liskovsoft.smartyoutubetv2.common.prefs;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.liskovsoft.googlecommon.service.oauth.YouTubeAccount;
import com.liskovsoft.mediaserviceinterfaces.oauth.Account;
import com.liskovsoft.sharedutils.helpers.Helpers;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/** beacon: separate settings per account are on by default and start as a copy of the shared ones. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, application = android.app.Application.class)
public class AppPrefsProfileTest {
    private static final String KEY = "main_ui_data2";
    private final Account mAnthony = account("Anthony G");
    private final Account mMarie = account("Marie");
    private AppPrefs mPrefs;

    private static Account account(String name) {
        return YouTubeAccount.from(Helpers.mergeData(0, name, null, true, "token", null, true, null, null));
    }

    @Before
    public void setUp() {
        mPrefs = AppPrefs.instance(RuntimeEnvironment.getApplication());
    }

    @Test
    public void accountsStartFromSharedSettingsThenDiffer() {
        assertTrue(mPrefs.isMultiProfilesEnabled());
        mPrefs.setData(KEY, "shared"); // from before this was on by default

        mPrefs.onAccountChanged(mAnthony);
        assertEquals("shared", mPrefs.getProfileData(KEY));
        mPrefs.setProfileData(KEY, "anthony");

        mPrefs.onAccountChanged(mMarie);
        assertEquals("shared", mPrefs.getProfileData(KEY));
        mPrefs.setProfileData(KEY, "marie");

        mPrefs.onAccountChanged(mAnthony);
        assertEquals("anthony", mPrefs.getProfileData(KEY));

        mPrefs.enableMultiProfiles(false);
        assertEquals("shared", mPrefs.getProfileData(KEY));
        mPrefs.enableMultiProfiles(true);
        assertEquals("anthony", mPrefs.getProfileData(KEY));
    }

    @Test
    public void accountsWithTheirOwnSettingsAreLeftAlone() {
        mPrefs.setData("general_data", "shared general");
        mPrefs.setData("Old_" + KEY, "own");
        mPrefs.onAccountChanged(account("Old"));
        assertEquals("own", mPrefs.getProfileData(KEY));
        assertNull(mPrefs.getProfileData("general_data"));
    }
}
