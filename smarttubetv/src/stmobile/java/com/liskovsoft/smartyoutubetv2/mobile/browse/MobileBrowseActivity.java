package com.liskovsoft.smartyoutubetv2.mobile.browse;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;

import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.liskovsoft.smartyoutubetv2.common.app.presenters.BrowsePresenter;
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.common.LeanbackActivity;

/**
 * Phone copy of the original browse activity.
 * <p>
 * Same content and lifecycle as the original BrowseActivity (it is a LeanbackActivity,
 * so ViewManager top-view registration and back behavior match the original), with the
 * fragment wrapped in a SwipeRefreshLayout for pull-to-refresh. The refresh spinner is
 * stopped once the presenter has no pending actions anymore.
 */
public class MobileBrowseActivity extends LeanbackActivity {
    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private SwipeRefreshLayout mSwipeRefresh;
    private BrowsePresenter mBrowsePresenter;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.fragment_mobile_main);

        mBrowsePresenter = BrowsePresenter.instance(this);
        mSwipeRefresh = findViewById(R.id.swipeRefresh);

        if (mSwipeRefresh != null) {
            mSwipeRefresh.setOnRefreshListener(this::refresh);
            mSwipeRefresh.setOnChildScrollUpCallback((parent, child) -> canScrollUp(child));
        }
    }

    private void refresh() {
        mBrowsePresenter.refresh();
        mHandler.postDelayed(this::stopRefreshingWhenIdle, 300);
    }

    private void stopRefreshingWhenIdle() {
        if (mSwipeRefresh == null || !mSwipeRefresh.isRefreshing()) {
            return;
        }

        if (mBrowsePresenter.hasPendingActions()) {
            mHandler.postDelayed(this::stopRefreshingWhenIdle, 300);
        } else {
            mSwipeRefresh.setRefreshing(false);
        }
    }

    /**
     * Pull-to-refresh may only engage when the rows list itself cannot scroll up
     * (i.e. it is already at the very top), mirroring a normal phone list.
     */
    private boolean canScrollUp(View child) {
        RecyclerView recyclerView = findScrollableRecyclerView(child);

        return recyclerView != null && recyclerView.canScrollVertically(-1);
    }

    private RecyclerView findScrollableRecyclerView(View view) {
        if (view instanceof RecyclerView) {
            return (RecyclerView) view;
        }

        if (view instanceof ViewGroup) {
            RecyclerView best = null;

            for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) {
                RecyclerView candidate = findScrollableRecyclerView(((ViewGroup) view).getChildAt(i));

                // The rows list is the tallest vertical RecyclerView in the hierarchy
                // (the headers list next to it is narrow).
                if (candidate != null && (best == null || candidate.getHeight() > best.getHeight())) {
                    best = candidate;
                }
            }

            return best;
        }

        return null;
    }

    @Override
    protected void initTheme() {
        int browseThemeResId = MainUIData.instance(this).getColorScheme().browseThemeResId;
        if (browseThemeResId > 0) {
            setTheme(browseThemeResId);
        }
    }

    @Override
    protected void onDestroy() {
        mHandler.removeCallbacksAndMessages(null);

        super.onDestroy();
    }
}
