package com.liskovsoft.smartyoutubetv2.tv.presenter;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.widget.ImageView;
import android.widget.RelativeLayout;
import android.widget.TextView;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.View.OnFocusChangeListener;
import android.view.ViewGroup;

import androidx.core.content.ContextCompat;
import androidx.leanback.widget.Row;
import androidx.leanback.widget.RowPresenter;
import androidx.leanback.widget.SearchBar;
import androidx.leanback.widget.SearchEditText;
import androidx.leanback.widget.SearchOrbView;
import androidx.leanback.widget.SpeechOrbView;
import androidx.leanback.widget.SpeechRecognitionCallback;

import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.sharedutils.helpers.KeyHelpers;
import com.liskovsoft.sharedutils.helpers.MessageHelpers;
import com.liskovsoft.sharedutils.helpers.PermissionHelpers;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.ChannelPresenter;
import com.liskovsoft.smartyoutubetv2.common.misc.MotherActivity;
import com.liskovsoft.smartyoutubetv2.common.prefs.SearchData;
import com.liskovsoft.smartyoutubetv2.tv.BuildConfig;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil;

import net.gotev.speech.GoogleVoiceTypingDisabledException;
import net.gotev.speech.Speech;
import net.gotev.speech.SpeechDelegate;
import net.gotev.speech.SpeechRecognitionNotAvailable;
import net.gotev.speech.SpeechUtil;

import java.util.ArrayList;
import java.util.List;

public class ChannelHeaderPresenter extends RowPresenter {
    private static final String TAG = ChannelHeaderPresenter.class.getSimpleName();
    private static final String EXTRA_LEANBACK_BADGE_PRESENT = "LEANBACK_BADGE_PRESENT";
    private static final int REQUEST_SPEECH = 0x00000010;
    private static final int RESULTS_CHANGED = 0x1;
    private static final int QUERY_COMPLETE = 0x2;
    private boolean mIsKeyboardAutoShowEnabled;
    private boolean mIsKeyboardFixEnabled;
    private Drawable mBadgeDrawable;
    private int mStatus;
    private String mTitle;

    public interface ChannelHeaderProvider {
        boolean onSearchChange(String newQuery);
        boolean onSearchSubmit(String query);
        void onSearchSettingsClicked();
        String getChannelTitle();
    }

    public static class ChannelHeaderCallback extends Row implements ChannelHeaderProvider {
        @Override
        public boolean onSearchChange(String newQuery) {
            return false;
        }

        @Override
        public boolean onSearchSubmit(String query) {
            return false;
        }

        @Override
        public void onSearchSettingsClicked() {

        }

        @Override
        public String getChannelTitle() {
            return null;
        }
    }

    @Override
    protected ViewHolder createRowViewHolder(ViewGroup parent) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        View channelHeader = inflater.inflate(R.layout.channel_header, parent, false);
        init(channelHeader);

        setSelectEffectEnabled(ViewUtil.ROW_SELECT_EFFECT_ENABLED);

        return new ViewHolder(channelHeader);
    }

    private void init(View header) {
        Context context = header.getContext();
        SearchData searchData = SearchData.instance(context);
        mIsKeyboardAutoShowEnabled = searchData.isKeyboardAutoShowEnabled();
        mIsKeyboardFixEnabled = searchData.isKeyboardFixEnabled();
        SearchBar searchBar = header.findViewById(R.id.lb_search_bar);
        SearchOrbView searchOrbView = searchBar.findViewById(R.id.lb_search_bar_search_orb);
        SpeechOrbView speechOrbView = searchBar.findViewById(R.id.lb_search_bar_speech_orb);
        SearchEditText searchTextEditor = searchBar.findViewById(R.id.lb_search_text_editor);
        SearchOrbView searchSettingsOrbView = searchBar.findViewById(R.id.search_settings_orb);
        // Default recognizer. Used when there's no speech callbacks specified.
        searchBar.setSpeechRecognizer(SpeechRecognizer.createSpeechRecognizer(context));
        searchBar.setOnFocusChangeListener((v, focused) -> {
            Log.d(TAG, "search bar focused");
        });
        searchBar.setPermissionListener(() -> PermissionHelpers.verifyMicPermissions(context));
        searchTextEditor.setSelectAllOnFocus(true); // Select all on focus (easy clear previous search)
        searchTextEditor.setOnFocusChangeListener((v, focused) -> {
            Log.d(TAG, "on search field focused");

            beaconSearchFocused(header, focused);

            if (mIsKeyboardAutoShowEnabled && focused) {
                Helpers.showKeyboardAlt(v.getContext(), v);
            }
        });

        if (mIsKeyboardFixEnabled) {
            KeyHelpers.fixEnterKey(searchTextEditor);
        }

        searchOrbView.setOnFocusChangeListener((v, focused) -> {
            if (focused) {
                Helpers.hideKeyboard(context, v);
            }
        });

        searchSettingsOrbView.setOnFocusChangeListener((v, focused) -> {
            if (focused) {
                Helpers.hideKeyboard(context, v);
            }
        });

        beaconInit(header, searchBar, speechOrbView, searchOrbView, searchSettingsOrbView, searchTextEditor);

        OnFocusChangeListener previousListener = speechOrbView.getOnFocusChangeListener();
        speechOrbView.setOnFocusChangeListener((v, focused) -> {
            if (!focused) {
                stopSpeechService(context);
            }

            // beacon: before the previous listener, which may switch the mic to its listening look
            beaconMicColors(speechOrbView, focused, false);

            // Fix: Enable edit field dynamic style: white/grey, listening/non listening
            if (previousListener != null) {
                previousListener.onFocusChange(v, focused);
            }

            // beacon: the previous listener also sets SmartTube's own text colours
            beaconTextColors(searchTextEditor, false);
        });
    }

    @Override
    protected void onBindRowViewHolder(ViewHolder vh, Object item) {
        super.onBindRowViewHolder(vh, item);

        beaconFillWidth(vh.view);

        ChannelHeaderProvider provider = (ChannelHeaderProvider) item;
        SearchBar searchBar = vh.view.findViewById(R.id.lb_search_bar);
        Context context = searchBar.getContext();
        SearchOrbView searchOrbView = searchBar.findViewById(R.id.lb_search_bar_search_orb);
        SpeechOrbView speechOrbView = searchBar.findViewById(R.id.lb_search_bar_speech_orb);
        SearchEditText searchTextEditor = searchBar.findViewById(R.id.lb_search_text_editor);
        SearchOrbView searchSettingsOrbView = searchBar.findViewById(R.id.search_settings_orb);
        // beacon: the channel's name now sits on the left (beaconBind); the search box just says Search
        searchBar.setTitle(null);
        View headerView = vh.view;
        ChannelPresenter.instance(context).setBeaconHeaderListener(() -> beaconBind(headerView));
        beaconBind(headerView);
        switch (SearchData.instance(context).getSpeechRecognizerType()) {
            case SearchData.SPEECH_RECOGNIZER_SYSTEM:
                // NOP
                break;
            case SearchData.SPEECH_RECOGNIZER_INTENT:
                searchBar.setSpeechRecognizer(null);
                searchBar.setSpeechRecognitionCallback(new RecognizerIntentCallback(context, provider, searchBar));
                break;
            case SearchData.SPEECH_RECOGNIZER_GOTEV:
                searchBar.setSpeechRecognizer(null);
                Speech.init(context);
                searchBar.setSpeechRecognitionCallback(new GotevCallback(context, provider, searchBar, speechOrbView));
                break;
        }
        searchBar.setSearchBarListener(new SearchBar.SearchBarListener() {
            @Override
            public void onSearchQueryChange(String query) {
                if (BuildConfig.DEBUG) Log.v(TAG, String.format("onSearchQueryChange %s %s", query,
                        null == provider ? "(null)" : provider));
                if (null != provider) {
                    retrieveResults(provider, query);
                }
            }

            @Override
            public void onSearchQuerySubmit(String query) {
                if (BuildConfig.DEBUG) Log.v(TAG, String.format("onSearchQuerySubmit %s", query));
                submitQuery(provider, query);
            }

            @Override
            public void onKeyboardDismiss(String query) {
                if (BuildConfig.DEBUG) Log.v(TAG, String.format("onKeyboardDismiss %s", query));
                // MOD: don't focus on results row after hiding keyboard
                //queryComplete();
            }
        });
        searchTextEditor.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                // NOP
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                // NOP
            }

            @Override
            public void afterTextChanged(Editable s) {
                //Utils.enableScreensaver(getActivity(), true);
            }
        });
        searchOrbView.setOnOrbClickedListener(v -> submitQuery(provider, getSearchBarText(searchTextEditor)));
        searchSettingsOrbView.setOnOrbClickedListener(v -> provider.onSearchSettingsClicked());

        if (null != mBadgeDrawable) {
            setBadgeDrawable(searchBar, mBadgeDrawable);
        }

        if (null != mTitle) {
            setTitle(searchBar, mTitle);
        }
    }

    private final class RecognizerIntentCallback implements SpeechRecognitionCallback {
        private final Context mContext;
        private final ChannelHeaderProvider mProvider;
        private final SearchBar mSearchBar;

        public RecognizerIntentCallback(Context context, ChannelHeaderProvider provider, SearchBar searchBar) {
            mContext = context;
            mProvider = provider;
            mSearchBar = searchBar;
        }

        @Override
        public void recognizeSpeech() {
            if (PermissionHelpers.hasMicPermissions(mContext)) {
                MessageHelpers.showMessage(mContext, R.string.disable_mic_permission);
            }

            try {
                if (mContext instanceof MotherActivity) {
                    ((MotherActivity) mContext).addOnResult(this::onActivityResult);
                    ((MotherActivity) mContext).startActivityForResult(getRecognizerIntent(mSearchBar), REQUEST_SPEECH);
                }
            } catch (ActivityNotFoundException e) {
                Log.e(TAG, "Cannot find activity for speech recognizer", e);
            } catch (NullPointerException e) {
                Log.e(TAG, "Speech recognizer can't obtain applicationInfo", e);
            }
        }

        private void onActivityResult(int requestCode, int resultCode, Intent data) {
            if (requestCode == REQUEST_SPEECH) {
                switch (resultCode) {
                    case Activity.RESULT_OK:
                        String result = getRecognizerResult(data);
                        if (result != null) {
                            submitQuery(mProvider, result);
                        }
                        break;
                    case Activity.RESULT_CANCELED:
                        Log.i(TAG, "Recognizer canceled");
                        break;
                }
            }
        }
    }

    private final class GotevCallback implements SpeechRecognitionCallback {
        private final Context mContext;
        private final ChannelHeaderProvider mProvider;
        private final SearchBar mSearchBar;
        private final SpeechOrbView mSpeechOrbView;

        public GotevCallback(Context context, ChannelHeaderProvider provider, SearchBar searchBar, SpeechOrbView speechOrbView) {
            mContext = context;
            mProvider = provider;
            mSearchBar = searchBar;
            mSpeechOrbView = speechOrbView;
        }

        @Override
        public void recognizeSpeech() {
            try {
                // you must have android.permission.RECORD_AUDIO granted at this point
                PermissionHelpers.verifyMicPermissions(mContext);
                Speech.getInstance().startListening(new SpeechDelegate() {
                    @Override
                    public void onStartOfSpeech() {
                        com.liskovsoft.sharedutils.mylogger.Log.i(TAG, "speech recognition is now active");
                        showListening(mSpeechOrbView);
                    }

                    @Override
                    public void onSpeechRmsChanged(float value) {
                        com.liskovsoft.sharedutils.mylogger.Log.d(TAG, "rms is now: " + value);
                    }

                    @Override
                    public void onSpeechPartialResults(List<String> results) {
                        StringBuilder str = new StringBuilder();
                        for (String res : results) {
                            str.append(res).append(" ");
                        }

                        String result = str.toString().trim();
                        com.liskovsoft.sharedutils.mylogger.Log.i(TAG, "partial result: " + result);
                        applyExternalQuery(mProvider, mSearchBar, result, true);

                        showNotListening(mSpeechOrbView);
                    }

                    @Override
                    public void onSpeechResult(String result) {
                        com.liskovsoft.sharedutils.mylogger.Log.i(TAG, "result: " + result);
                        applyExternalQuery(mProvider, mSearchBar, result, true);

                        showNotListening(mSpeechOrbView);
                    }
                });
            } catch (SpeechRecognitionNotAvailable | GoogleVoiceTypingDisabledException exc) {
                com.liskovsoft.sharedutils.mylogger.Log.e(TAG, "Speech recognition is not available on this device!");
                // You can prompt the user if he wants to install Google App to have
                // speech recognition, and then you can simply call:
                try {
                    SpeechUtil.redirectUserToGoogleAppOnPlayStore(mContext);
                } catch (ActivityNotFoundException e) {
                    e.printStackTrace();
                }
            }
        }
    }

    /**
     * Returns an intent that can be used to request speech recognition.
     * Built from the base {@link RecognizerIntent#ACTION_RECOGNIZE_SPEECH} plus
     * extras:
     *
     * <ul>
     * <li>{@link RecognizerIntent#EXTRA_LANGUAGE_MODEL} set to
     * {@link RecognizerIntent#LANGUAGE_MODEL_FREE_FORM}</li>
     * <li>{@link RecognizerIntent#EXTRA_PARTIAL_RESULTS} set to true</li>
     * <li>{@link RecognizerIntent#EXTRA_PROMPT} set to the search bar hint text</li>
     * </ul>
     */
    private Intent getRecognizerIntent(SearchBar searchBar) {
        Intent recognizerIntent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        recognizerIntent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        recognizerIntent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
        if (searchBar != null && searchBar.getHint() != null) {
            recognizerIntent.putExtra(RecognizerIntent.EXTRA_PROMPT, searchBar.getHint());
        }
        recognizerIntent.putExtra(EXTRA_LEANBACK_BADGE_PRESENT, mBadgeDrawable != null);
        return recognizerIntent;
    }

    private String getRecognizerResult(Intent intent) {
        ArrayList<String> matches = intent.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
        return matches != null && matches.size() > 0 ? matches.get(0) : null;
    }

    private void submitQuery(ChannelHeaderProvider provider, String query) {
        if (query == null) {
            return;
        }
        
        if (null != provider) {
            provider.onSearchSubmit(query);
        }
    }

    private String getSearchBarText(SearchEditText searchTextEditor) {
        return searchTextEditor.getText().toString();
    }

    private void retrieveResults(ChannelHeaderProvider provider, String searchQuery) {
        if (BuildConfig.DEBUG) Log.v(TAG, "retrieveResults " + searchQuery);
        if (provider.onSearchChange(searchQuery)) {
            mStatus &= ~QUERY_COMPLETE;
        }
    }

    private void stopSpeechService(Context context) {
        // Note: Other services don't need to be stopped

        if (SearchData.instance(context).getSpeechRecognizerType() != SearchData.SPEECH_RECOGNIZER_GOTEV) {
            return;
        }

        try {
            Speech.getInstance().stopListening();
        } catch (IllegalArgumentException | NoSuchMethodError e) { // Speech service not registered/Android 4 (no such method)
            e.printStackTrace();
        }
    }

    private void setTitle(SearchBar searchBar, String title) {
        mTitle = title;
        if (null != searchBar) {
            searchBar.setTitle(title);
        }
    }

    private void setBadgeDrawable(SearchBar searchBar, Drawable drawable) {
        mBadgeDrawable = drawable;
        if (null != searchBar) {
            searchBar.setBadgeDrawable(drawable);
        }
    }

    private void applyExternalQuery(ChannelHeaderProvider provider, SearchBar mSearchBar, String query, boolean submit) {
        if (query == null || mSearchBar == null) {
            return;
        }
        mSearchBar.setSearchQuery(query);
        if (submit) {
            submitQuery(provider, query);
        }
    }

    private void showListening(SpeechOrbView speechOrbView) {
        if (speechOrbView != null) {
            speechOrbView.showListening();
        }
    }

    private void showNotListening(SpeechOrbView speechOrbView) {
        if (speechOrbView != null) {
            speechOrbView.showNotListening();
        }

        //if (mSearchTextEditor != null) {
        //    // Hide "Speak to search" when not listening
        //    mSearchTextEditor.setHint("");
        //}
    }

    // ---------------------------------------------------------------- beacon: channel page top

    /**
     * beacon: channel page top (Anthony picked mockup A2, project files smarttube-channel-top/).
     * Left: channel picture, name, subscribers, Subscribe + Block buttons. Right edge: SmartTube's own
     * search bar laid out as Home's search pill (NavigateTitleView: mic inside, divider, magnifier, text)
     * and the settings button. The separate search button is hidden, the keyboard's search key submits.
     * A long name pushes the buttons right until they reach the search group, then the name scrolls.
     */
    private void beaconInit(View header, SearchBar searchBar, SpeechOrbView speechOrb, SearchOrbView searchOrb,
                            SearchOrbView settingsOrb, SearchEditText editor) {
        Context context = header.getContext();
        android.content.res.Resources res = context.getResources();
        int height = res.getDimensionPixelSize(R.dimen.beacon_search_bar_height);
        int mic = res.getDimensionPixelSize(R.dimen.beacon_search_mic_size);
        int micInset = (height - mic) / 2;

        searchBar.setPadding(0, 0, 0, 0);

        RelativeLayout items = searchBar.findViewById(R.id.lb_search_bar_items);
        RelativeLayout.LayoutParams itemsLp = (RelativeLayout.LayoutParams) items.getLayoutParams();
        itemsLp.addRule(RelativeLayout.END_OF, 0);
        itemsLp.addRule(RelativeLayout.RIGHT_OF, 0);
        itemsLp.width = res.getDimensionPixelSize(R.dimen.beacon_search_bar_width);
        itemsLp.height = height;
        itemsLp.setMargins(0, 0, 0, 0);
        itemsLp.setMarginStart(0);
        items.setLayoutParams(itemsLp);

        // the mic sits on top of the pill's left end and doesn't grow out of it when focused
        resizeOrb(speechOrb, mic);
        View micIcon = speechOrb.findViewById(androidx.leanback.R.id.icon);
        if (micIcon != null) {
            ViewGroup.LayoutParams lp = micIcon.getLayoutParams();
            lp.width = dp(context, 16);
            lp.height = dp(context, 16);
            micIcon.setLayoutParams(lp);
        }
        speechOrb.setFocusedZoom(1f);
        RelativeLayout.LayoutParams speechLp = (RelativeLayout.LayoutParams) speechOrb.getLayoutParams();
        speechLp.setMarginStart(micInset);
        speechLp.leftMargin = micInset;
        speechOrb.setLayoutParams(speechLp);
        speechOrb.bringToFront();

        int dividerStart = micInset + mic + dp(context, 8);
        View divider = new View(context);
        divider.setId(R.id.beacon_search_divider);
        items.addView(divider, pillChild(dp(context, 1), dp(context, 16), dividerStart));

        int glassSize = dp(context, 15);
        int glassStart = dividerStart + dp(context, 1) + dp(context, 10);
        ImageView glass = new ImageView(context);
        glass.setId(R.id.beacon_search_glass);
        glass.setImageResource(R.drawable.beacon_ic_search_outline);
        items.addView(glass, pillChild(glassSize, glassSize, glassStart));

        int textStart = glassStart + glassSize + dp(context, 8);
        editor.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, res.getDimension(R.dimen.beacon_search_text_size));
        ViewGroup.MarginLayoutParams editLp = (ViewGroup.MarginLayoutParams) editor.getLayoutParams();
        editLp.setMarginStart(textStart);
        editLp.leftMargin = textStart;
        editLp.setMarginEnd(dp(context, 16));
        editLp.rightMargin = dp(context, 16);
        editor.setLayoutParams(editLp);
        if (android.os.Build.VERSION.SDK_INT >= 29) {
            // the stock cursor is light and would vanish on the lit pill
            android.graphics.drawable.GradientDrawable cursor = new android.graphics.drawable.GradientDrawable();
            cursor.setSize(dp(context, 1), 0);
            cursor.setColor(ContextCompat.getColor(context, R.color.beacon_search_pill_text_focused));
            editor.setTextCursorDrawable(cursor);
        }

        searchOrb.setVisibility(View.GONE);
        resizeOrb(settingsOrb, height);
        RelativeLayout.LayoutParams settingsLp = (RelativeLayout.LayoutParams) settingsOrb.getLayoutParams();
        settingsLp.addRule(RelativeLayout.START_OF, 0);
        settingsLp.addRule(RelativeLayout.LEFT_OF, 0);
        settingsLp.addRule(RelativeLayout.ALIGN_PARENT_END, 0);
        settingsLp.addRule(RelativeLayout.ALIGN_PARENT_RIGHT, 0);
        settingsLp.addRule(RelativeLayout.RIGHT_OF, R.id.lb_search_bar_items);
        settingsLp.setMarginStart(dp(context, 10));
        settingsLp.leftMargin = dp(context, 10);
        settingsLp.setMarginEnd(0);
        settingsLp.rightMargin = 0;
        settingsOrb.setLayoutParams(settingsLp);

        // theme colours: 12% white over the page at rest, the side-menu pill when focused
        int[] colors = beaconColors(context);
        settingsOrb.setOrbColors(new SearchOrbView.Colors(colors[0], colors[1], Color.WHITE));
        beaconSearchFocused(header, false);

        speechOrb.setNextFocusRightId(R.id.lb_search_text_editor);
        editor.setNextFocusLeftId(R.id.lb_search_bar_speech_orb);
        editor.setNextFocusRightId(R.id.search_settings_orb);
        settingsOrb.setNextFocusLeftId(R.id.lb_search_text_editor);

        TextView subscribe = header.findViewById(R.id.beacon_channel_subscribe);
        TextView block = header.findViewById(R.id.beacon_channel_block);
        if (subscribe != null) {
            subscribe.setOnClickListener(v -> ChannelPresenter.instance(v.getContext()).beaconToggleSubscribe());
            subscribe.setOnFocusChangeListener((v, focused) -> beaconBind(header));
            subscribe.setNextFocusRightId(R.id.beacon_channel_block);
        }
        if (block != null) {
            block.setOnClickListener(v -> ChannelPresenter.instance(v.getContext()).beaconToggleBlock());
            block.setOnFocusChangeListener((v, focused) -> beaconBind(header));
            block.setNextFocusLeftId(R.id.beacon_channel_subscribe);
            block.setNextFocusRightId(R.id.lb_search_bar_speech_orb);
            speechOrb.setNextFocusLeftId(R.id.beacon_channel_block);
        }

        TextView name = header.findViewById(R.id.beacon_channel_name);
        if (name != null) {
            name.setSelected(true); // marquee runs only when the name doesn't fit
        }
    }

    private void beaconBind(View header) {
        Context context = header.getContext();
        ChannelPresenter presenter = ChannelPresenter.instance(context);
        int[] colors = beaconColors(context);

        ImageView avatar = header.findViewById(R.id.beacon_channel_avatar);
        TextView name = header.findViewById(R.id.beacon_channel_name);
        TextView subs = header.findViewById(R.id.beacon_channel_subs);
        TextView subscribe = header.findViewById(R.id.beacon_channel_subscribe);
        TextView block = header.findViewById(R.id.beacon_channel_block);

        if (avatar != null) {
            String url = presenter.getBeaconAvatarUrl();
            android.graphics.drawable.GradientDrawable circle = new android.graphics.drawable.GradientDrawable();
            circle.setShape(android.graphics.drawable.GradientDrawable.OVAL);
            circle.setColor(colors[0]);
            avatar.setBackground(circle);
            Object shown = avatar.getTag(R.id.beacon_channel_avatar);
            if (url != null && !url.equals(shown)) {
                avatar.setTag(R.id.beacon_channel_avatar, url);
                try {
                    com.bumptech.glide.Glide.with(context).load(url).circleCrop().into(avatar);
                } catch (RuntimeException e) {
                    // the circle stays
                }
            }
        }

        if (name != null) {
            String value = presenter.getBeaconName();
            name.setText(value != null ? value : ""); // blank until the details load
            name.setSelected(true);
        }

        if (subs != null) {
            String value = presenter.getBeaconSubs();
            subs.setText(value);
            subs.setVisibility(value != null && !value.isEmpty() ? View.VISIBLE : View.GONE);
        }

        if (subscribe != null) {
            boolean subscribed = presenter.isBeaconSubscribed();
            subscribe.setText(subscribed ? R.string.beacon_channel_subscribed : R.string.beacon_channel_subscribe);
            styleButton(subscribe, subscribed ? R.drawable.beacon_ic_check : R.drawable.beacon_mi_bell, !subscribed, colors);
        }

        if (block != null) {
            boolean blocked = presenter.isBeaconBlocked();
            block.setText(blocked ? R.string.beacon_channel_unblock : R.string.beacon_channel_block);
            styleButton(block, R.drawable.beacon_ic_blocked, false, colors);
        }
    }

    /** Rest: white pill (main action) or a faint one; focused: the theme's pill with a white ring. */
    private static void styleButton(TextView button, int icon, boolean primary, int[] colors) {
        Context context = button.getContext();
        boolean focused = button.isFocused();
        float radius = context.getResources().getDimension(R.dimen.beacon_channel_button_height) / 2;
        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
        bg.setCornerRadius(radius);
        int text;
        if (focused) {
            bg.setColor(colors[1]);
            bg.setStroke(dp(context, 2), Color.WHITE);
            text = Color.WHITE;
        } else if (primary) {
            bg.setColor(0xFFF1F1F1);
            text = 0xFF111111;
        } else {
            bg.setColor(0x24FFFFFF);
            text = Color.WHITE;
        }
        button.setBackground(bg);
        button.setTextColor(text);
        android.graphics.drawable.Drawable d = ContextCompat.getDrawable(context, icon);
        if (d != null) {
            d = androidx.core.graphics.drawable.DrawableCompat.wrap(d.mutate());
            androidx.core.graphics.drawable.DrawableCompat.setTint(d, text);
            int size = dp(context, 12);
            d.setBounds(0, 0, size, size);
        }
        button.setCompoundDrawablesRelative(d, null, null, null);
    }

    /**
     * The row container hugs its content, which left the search group in the middle of the screen
     * after a short channel name. Stretch it so the group reaches the right edge.
     */
    private static void beaconFillWidth(View header) {
        if (header.getParent() instanceof View) {
            View container = (View) header.getParent();
            ViewGroup.LayoutParams lp = container.getLayoutParams();
            if (lp != null && lp.width != ViewGroup.LayoutParams.MATCH_PARENT) {
                lp.width = ViewGroup.LayoutParams.MATCH_PARENT;
                container.setLayoutParams(lp);
            }
        }
    }

    /** Same looks as Home's pill (NavigateTitleView.applyBeaconSearchColors): the whole pill lights up near-white. */
    private static void beaconSearchFocused(View header, boolean focused) {
        Context context = header.getContext();
        View items = header.findViewById(R.id.lb_search_bar_items);
        View divider = header.findViewById(R.id.beacon_search_divider);
        ImageView glass = header.findViewById(R.id.beacon_search_glass);

        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
        bg.setCornerRadius(context.getResources().getDimension(R.dimen.beacon_search_bar_height) / 2);
        bg.setColor(focused ? ContextCompat.getColor(context, R.color.beacon_search_pill_focused) : beaconColors(context)[0]);
        bg.setStroke(Math.max(1, dp(context, 1)), focused ? Color.WHITE : 0x1AFFFFFF);
        items.setBackground(bg);
        divider.setBackgroundColor(focused ? 0x26000000 : 0x33FFFFFF);
        glass.setColorFilter(beaconTextColor(context, focused));
        beaconTextColors(header.findViewById(R.id.lb_search_text_editor), focused);
        beaconMicColors(header.findViewById(R.id.lb_search_bar_speech_orb), false, focused);
    }

    private static void beaconTextColors(TextView editor, boolean focused) {
        int color = beaconTextColor(editor.getContext(), focused);
        editor.setTextColor(color);
        editor.setHintTextColor(color);
    }

    private static int beaconTextColor(Context context, boolean focused) {
        return ContextCompat.getColor(context, focused ? R.color.beacon_search_pill_text_focused : R.color.beacon_search_hint);
    }

    /** Mic circle: near-white with a dark icon when focused, faint dark on the lit pill, otherwise a bit lighter than the pill. */
    private static void beaconMicColors(SpeechOrbView mic, boolean focused, boolean pillLit) {
        Context context = mic.getContext();
        int circle = focused ? ContextCompat.getColor(context, R.color.beacon_search_pill_focused) : pillLit ? 0x140E1426 : 0x14FFFFFF;
        int icon = focused || pillLit ? ContextCompat.getColor(context, R.color.beacon_search_pill_text_focused) : Color.WHITE;
        SearchOrbView.Colors colors = new SearchOrbView.Colors(circle, circle, icon);
        mic.setNotListeningOrbColors(colors);
        mic.setOrbColors(colors);
    }

    private static RelativeLayout.LayoutParams pillChild(int width, int height, int start) {
        RelativeLayout.LayoutParams lp = new RelativeLayout.LayoutParams(width, height);
        lp.addRule(RelativeLayout.CENTER_VERTICAL);
        lp.setMarginStart(start);
        lp.leftMargin = start;
        return lp;
    }

    /** [rest, focused]: 12% white over the theme's page colour, and the theme's side-menu pill. */
    private static int[] beaconColors(Context context) {
        android.content.res.TypedArray a = context.obtainStyledAttributes(new int[] {R.attr.shelfBackground, R.attr.beaconRailPill});
        int page = a.getColor(0, 0xFF1C1E22);
        int pill = a.getColor(1, 0xFF4B505B);
        a.recycle();
        float k = 0x1F / 255f;
        int rest = Color.rgb(Math.round(Color.red(page) + (255 - Color.red(page)) * k),
                Math.round(Color.green(page) + (255 - Color.green(page)) * k),
                Math.round(Color.blue(page) + (255 - Color.blue(page)) * k));
        return new int[] {rest, pill};
    }

    private static void resizeOrb(View orbView, int size) {
        View disc = orbView.findViewById(androidx.leanback.R.id.search_orb);
        if (disc != null) {
            android.view.ViewGroup.LayoutParams lp = disc.getLayoutParams();
            lp.width = size;
            lp.height = size;
            disc.setLayoutParams(lp);
        }
    }

    private static int dp(Context context, float value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }
}
