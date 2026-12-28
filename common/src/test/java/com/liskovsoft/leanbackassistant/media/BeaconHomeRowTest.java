package com.liskovsoft.leanbackassistant.media;

import static org.junit.Assert.assertEquals;

import android.content.ComponentName;
import android.content.ContentProvider;
import android.content.ContentProviderOperation;
import android.content.ContentProviderResult;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.OperationApplicationException;
import android.database.Cursor;
import android.net.Uri;

import com.liskovsoft.leanbackassistant.channels.ChannelsProvider;
import com.liskovsoft.mediaserviceinterfaces.ContentService;
import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup;
import com.liskovsoft.mediaserviceinterfaces.data.MediaItem;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowPackageManager;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** The Home screen row beacon shows: how its videos are fetched and written. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, application = android.app.Application.class)
public class BeaconHomeRowTest {
    /** Stands in for Android's own TV provider. */
    public static class TvProvider extends ContentProvider {
        final List<String> titles = new ArrayList<>();
        int batches;
        boolean refuseBatches;
        private long mNextId = 100;

        @Override
        public boolean onCreate() {
            return true;
        }

        @Override
        public ContentProviderResult[] applyBatch(ArrayList<ContentProviderOperation> operations) throws OperationApplicationException {
            if (refuseBatches) {
                throw new OperationApplicationException("no");
            }
            batches++;
            return super.applyBatch(operations);
        }

        @Override
        public Uri insert(Uri uri, ContentValues values) {
            assertEquals(Integer.valueOf(42), values.getAsInteger("internal_provider_flag1"));
            titles.add(values.getAsLong("channel_id") + " " + values.getAsInteger("weight") + " " + values.getAsString("title"));
            return ContentUris.withAppendedId(uri, mNextId++);
        }

        @Override
        public int delete(Uri uri, String selection, String[] args) {
            assertEquals("7", uri.getQueryParameter("channel"));
            titles.clear();
            return 1;
        }

        @Override
        public int update(Uri uri, ContentValues values, String selection, String[] args) {
            return 1;
        }

        @Override
        public Cursor query(Uri uri, String[] projection, String selection, String[] args, String order) {
            return null;
        }

        @Override
        public String getType(Uri uri) {
            return null;
        }
    }

    private final Context mContext = RuntimeEnvironment.getApplication();
    private TvProvider mTv;

    @Before
    public void setUp() {
        mTv = Robolectric.buildContentProvider(TvProvider.class).create("android.media.tv").get();

        // The row links to the app's main screen
        ComponentName main = new ComponentName(mContext, "Main");
        IntentFilter filter = new IntentFilter(Intent.ACTION_MAIN);
        filter.addCategory(Intent.CATEGORY_LAUNCHER);
        ShadowPackageManager packages = Shadows.shadowOf(mContext.getPackageManager());
        packages.addActivityIfNotPresent(main);
        packages.addIntentFilterForActivity(main, filter);
    }

    private static Clip clip(String name, String url) {
        return new Clip(name, "", 1000, null, "https://i.ytimg.com/vi/" + name + "/hq720.jpg", url, null, false, false, null, name, null, 0);
    }

    private List<Clip> write() {
        List<Clip> clips = Arrays.asList(clip("one", "https://www.youtube.com/watch?v=one"), clip("ad", null),
                clip("two", "https://www.youtube.com/watch?v=two"));
        Playlist playlist = new Playlist("Recommended", clips, "1", null, true);
        playlist.setPublishedId(7);
        playlist.setRowOwner(42);
        playlist.setPlaylistUrl("https://www.youtube.com/recommended");
        mTv.titles.add("7 1 old");
        ChannelsProvider.createOrUpdateChannel(mContext, playlist);
        assertEquals(Arrays.asList("7 3 one", "7 1 two"), mTv.titles);
        return clips;
    }

    @Test
    public void rowIsWrittenInOneStep() {
        List<Clip> clips = write();
        assertEquals(1, mTv.batches);
        assertEquals(100, clips.get(0).getProgramId());
        assertEquals(-1, clips.get(1).getProgramId());
        assertEquals(101, clips.get(2).getProgramId());
    }

    @Test
    public void rowIsWrittenOneByOneWhenThatFails() {
        mTv.refuseBatches = true;
        write();
        assertEquals(0, mTv.batches);
    }

    private static MediaGroup page(int number, int size) {
        List<MediaItem> items = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            items.add((MediaItem) Proxy.newProxyInstance(MediaItem.class.getClassLoader(), new Class[] {MediaItem.class},
                    (proxy, method, args) -> method.getReturnType() == boolean.class ? (Object) false
                            : method.getReturnType() == int.class ? (Object) 0 : null));
        }
        return (MediaGroup) Proxy.newProxyInstance(MediaGroup.class.getClassLoader(), new Class[] {MediaGroup.class},
                (proxy, method, args) -> "getMediaItems".equals(method.getName()) ? items
                        : "getNextPageKey".equals(method.getName()) ? String.valueOf(number + 1) : null);
    }

    private static String pagesAsked(int firstSize, int pageSize, boolean homeRules) {
        List<String> asked = new ArrayList<>();
        ContentService service = (ContentService) Proxy.newProxyInstance(ContentService.class.getClassLoader(),
                new Class[] {ContentService.class}, (proxy, method, args) -> {
                    String key = ((MediaGroup) args[0]).getNextPageKey();
                    asked.add(key);
                    return page(Integer.parseInt(key), pageSize);
                });
        MediaGroup first = page(1, firstSize);
        Playlist.loadMore(service, first, new ArrayList<>(first.getMediaItems()), homeRules);
        return asked.toString();
    }

    @Test
    public void nextPagesFollowEachOtherUntilThereAreEnough() {
        assertEquals("[2, 3, 4]", pagesAsked(6, 6, false));
        assertEquals("[2, 3]", pagesAsked(6, 5, true));
        assertEquals("[]", pagesAsked(24, 8, true));
        assertEquals("[2, 3]", pagesAsked(24, 8, false));
    }
}
