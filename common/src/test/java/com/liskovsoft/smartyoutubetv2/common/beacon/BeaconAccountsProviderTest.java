package com.liskovsoft.smartyoutubetv2.common.beacon;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

import android.os.Bundle;

import com.liskovsoft.googlecommon.service.oauth.YouTubeAccount;
import com.liskovsoft.mediaserviceinterfaces.oauth.Account;
import com.liskovsoft.sharedutils.helpers.Helpers;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, application = android.app.Application.class)
public class BeaconAccountsProviderTest {
    private static final String TOKEN = "secret-token";
    private final Account mMain = account("Anthony", "a@example.com", null, true);
    private final Account mBrand = account("Garage", "a@example.com", "123", false);
    private final Account mOther = account("Marie", null, null, false);
    private final List<Account> mAll = Arrays.asList(mMain, mBrand, mOther);

    private static Account account(String name, String email, String pageId, boolean selected) {
        return YouTubeAccount.from(Helpers.mergeData(0, name, null, selected, TOKEN + name, email, true, pageId, null));
    }

    @Test
    public void channelsOfOneLoginHaveTheirOwnKeys() {
        assertEquals("e:a@example.com", BeaconAccountsProvider.keyOf(mMain));
        assertEquals("p:123", BeaconAccountsProvider.keyOf(mBrand));
        assertEquals("n:Marie", BeaconAccountsProvider.keyOf(mOther));
    }

    @Test
    public void findsByKeyThenByUniqueName() {
        assertSame(mBrand, BeaconAccountsProvider.find(mAll, "p:123", "Anthony"));
        assertSame(mOther, BeaconAccountsProvider.find(mAll, "e:gone@example.com", "Marie"));
        assertNull(BeaconAccountsProvider.find(mAll, "e:gone@example.com", "Nobody"));
        List<Account> twins = Arrays.asList(mOther, account("Marie", "m@example.com", "9", false));
        assertNull(BeaconAccountsProvider.find(twins, "e:gone@example.com", "Marie"));
    }

    @Test
    public void listHasNoTokens() {
        Bundle list = BeaconAccountsProvider.list(mAll);
        assertEquals(Arrays.asList("Anthony", "Garage", "Marie"), list.getStringArrayList("names"));
        assertEquals("e:a@example.com", list.getString("selected"));
        for (String key : list.keySet()) {
            assertFalse(String.valueOf(list.get(key)).contains(TOKEN));
        }
        assertEquals("guest", BeaconAccountsProvider.list(Collections.emptyList()).getString("selected"));
    }
}
