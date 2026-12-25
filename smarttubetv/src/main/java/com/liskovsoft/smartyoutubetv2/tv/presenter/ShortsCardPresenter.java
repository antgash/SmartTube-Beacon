package com.liskovsoft.smartyoutubetv2.tv.presenter;

import android.content.Context;
import android.util.Pair;
import com.liskovsoft.smartyoutubetv2.tv.R;

public class ShortsCardPresenter extends VideoCardPresenter {
    public ShortsCardPresenter() {
        this(false);
    }

    public ShortsCardPresenter(boolean isGrid) {
        super(isGrid);
    }

    @Override
    protected Pair<Integer, Integer> getCardDimensPx(Context context) {
        return getCardDimensPx(context, R.dimen.shorts_card_width, R.dimen.shorts_card_height);
    }
}
