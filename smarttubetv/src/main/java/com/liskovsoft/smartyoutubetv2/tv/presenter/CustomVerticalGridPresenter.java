package com.liskovsoft.smartyoutubetv2.tv.presenter;

import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.leanback.widget.VerticalGridPresenter;
import androidx.leanback.widget.VerticalGridView;
import com.liskovsoft.smartyoutubetv2.common.misc.PhoneMode;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.video.GridFragmentHelper;
import com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil;

public class CustomVerticalGridPresenter extends VerticalGridPresenter {
    private final int mLayoutResId;
    private final int mRootResId;
    private boolean mFillPhoneWidth;

    public CustomVerticalGridPresenter() {
        this(-1, -1);
    }

    public CustomVerticalGridPresenter(int layoutResId, int rootResId) {
        super(ViewUtil.FOCUS_ZOOM_FACTOR, ViewUtil.FOCUS_DIMMER_ENABLED);

        mLayoutResId = layoutResId;
        mRootResId = rootResId;
    }

    /**
     * Phone build only: let a single-column video grid span the screen width.
     */
    public void setFillPhoneWidth(boolean fillPhoneWidth) {
        mFillPhoneWidth = fillPhoneWidth;
    }

    @Override
    protected void initializeGridViewHolder(ViewHolder vh) {
        super.initializeGridViewHolder(vh);

        if (mFillPhoneWidth && PhoneMode.isEnabled() && vh.getGridView() != null) {
            // The TV layout uses 56dp side padding and a wrap_content grid that is
            // centered, which leaves big empty bars next to a single phone column.
            // Make the grid match the parent and use the same small side margin as
            // the phone card width calculation.
            VerticalGridView grid = vh.getGridView();
            ViewGroup.LayoutParams lp = grid.getLayoutParams();

            if (lp != null) {
                lp.width = ViewGroup.LayoutParams.MATCH_PARENT;
                lp.height = ViewGroup.LayoutParams.MATCH_PARENT;
                grid.setLayoutParams(lp);
            }

            int sideMarginPx = GridFragmentHelper.getPhoneGridSideMarginPx(grid.getContext());
            grid.setPadding(sideMarginPx, grid.getPaddingTop(), sideMarginPx, grid.getPaddingBottom());
            grid.setGravity(Gravity.START | Gravity.TOP);
        }
    }

    /**
     * Subclass may override this to inflate a different layout.
     */
    @Override
    protected ViewHolder createGridViewHolder(ViewGroup parent) {
        if (mLayoutResId > 0 && mRootResId > 0) {
            View root = LayoutInflater.from(parent.getContext()).inflate(
                    mLayoutResId, parent, false);
            return new ViewHolder(root.findViewById(mRootResId));
        }

        ViewHolder viewHolder = super.createGridViewHolder(parent);

        // Not working!!!
        // Tweaking grid to fix broken UI layout on some devices like Shield
        //if (viewHolder.getGridView() != null) {
        //    viewHolder.getGridView().setGravity(Gravity.TOP | Gravity.START);
        //    viewHolder.getGridView().setItemViewCacheSize(0);
        //    //viewHolder.getGridView().setItemAlignmentOffsetPercent(0);
        //    //viewHolder.getGridView().setItemAlignmentOffsetWithPadding(true);
        //}

        return viewHolder;
    }
}
