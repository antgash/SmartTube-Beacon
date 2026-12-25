package com.liskovsoft.smartyoutubetv2.tv.presenter;

import androidx.leanback.widget.HorizontalGridView;
import androidx.leanback.widget.ListRow;
import androidx.leanback.widget.ListRowPresenter;
import androidx.leanback.widget.ObjectAdapter;
import androidx.leanback.widget.Presenter;
import androidx.leanback.widget.RowPresenter;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.video.GridFragmentHelper;
import com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil;

public class CustomListRowPresenter extends ListRowPresenter {
    public CustomListRowPresenter() {
        super(ViewUtil.FOCUS_ZOOM_FACTOR, ViewUtil.FOCUS_DIMMER_ENABLED);
        setSelectEffectEnabled(ViewUtil.ROW_SELECT_EFFECT_ENABLED);
        setShadowEnabled(false); // beacon: text sits on the background, a card shadow would outline an empty box
    }

    @Override
    protected void onBindRowViewHolder(RowPresenter.ViewHolder holder, Object item) {
        // beacon: before the cards are attached, so the row is laid out only once
        alignRow(((ViewHolder) holder).getGridView(), ((ListRow) item).getAdapter());

        super.onBindRowViewHolder(holder, item);
    }

    private void alignRow(HorizontalGridView row, ObjectAdapter adapter) {
        Object first = adapter != null && adapter.size() > 0 ? adapter.get(0) : null;
        Presenter presenter = first != null ? adapter.getPresenter(first) : null;

        if (presenter instanceof ShortsCardPresenter) {
            GridFragmentHelper.alignRow(row, R.dimen.shorts_card_width, R.dimen.shorts_card_height);
        } else if (presenter instanceof VideoCardPresenter) {
            GridFragmentHelper.alignRow(row, R.dimen.card_width, R.dimen.card_height);
        } else {
            GridFragmentHelper.resetRow(row);
        }
    }
}
