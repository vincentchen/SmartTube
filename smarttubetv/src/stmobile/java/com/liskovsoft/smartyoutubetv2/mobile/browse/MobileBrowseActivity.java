package com.liskovsoft.smartyoutubetv2.mobile.browse;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.leanback.app.BrowseSupportFragment;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup;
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
    // Bottom navigation (YouTube-style), mapped to original browse section ids.
    private static final int[] NAV_SECTION_IDS = {
            MediaGroup.TYPE_HOME,
            MediaGroup.TYPE_SHORTS,
            MediaGroup.TYPE_SUBSCRIPTIONS,
            MediaGroup.TYPE_SETTINGS
    };

    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private SwipeRefreshLayout mSwipeRefresh;
    private BrowsePresenter mBrowsePresenter;
    private final ImageView[] mNavIcons = new ImageView[NAV_SECTION_IDS.length];
    private final TextView[] mNavLabels = new TextView[NAV_SECTION_IDS.length];
    private boolean mHeadersShown;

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

        initBottomNav();

        View headersToggle = findViewById(R.id.btnHeadersToggle);
        if (headersToggle != null) {
            headersToggle.setOnClickListener(v -> toggleHeaders());
        }
    }

    private void toggleHeaders() {
        androidx.fragment.app.Fragment fragment = getSupportFragmentManager().findFragmentById(R.id.main_frame);

        if (fragment instanceof BrowseSupportFragment) {
            mHeadersShown = !mHeadersShown;
            // startHeadersTransition runs the real slide animation and applies the
            // margin offsets; setHeadersState alone only flips flags and looks
            // like nothing happened.
            ((BrowseSupportFragment) fragment).startHeadersTransition(mHeadersShown);

            View toggle = findViewById(R.id.btnHeadersToggle);
            if (toggle instanceof MenuToggleView) {
                ((MenuToggleView) toggle).setOpen(mHeadersShown);
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (mBrowsePresenter != null && mBrowsePresenter.getCurrentSection() != null) {
            updateBottomNav(mBrowsePresenter.getCurrentSection().getId());
        }
    }

    private void initBottomNav() {
        int[] itemIds = {R.id.navHome, R.id.navShorts, R.id.navSubscriptions, R.id.navYou};
        int[] iconIds = {R.id.navHomeIcon, R.id.navShortsIcon, R.id.navSubscriptionsIcon, R.id.navYouIcon};
        int[] labelIds = {R.id.navHomeLabel, R.id.navShortsLabel, R.id.navSubscriptionsLabel, R.id.navYouLabel};

        for (int i = 0; i < NAV_SECTION_IDS.length; i++) {
            mNavIcons[i] = findViewById(iconIds[i]);
            mNavLabels[i] = findViewById(labelIds[i]);
            View item = findViewById(itemIds[i]);
            int navIndex = i;
            if (item != null) {
                item.setOnClickListener(v -> {
                    mBrowsePresenter.selectSection(NAV_SECTION_IDS[navIndex]);
                    updateBottomNav(NAV_SECTION_IDS[navIndex]);
                });
            }
        }
    }

    private void updateBottomNav(int focusedSectionId) {
        int selectedColor = ContextCompat.getColor(this, R.color.mobile_nav_selected);
        int unselectedColor = ContextCompat.getColor(this, R.color.mobile_nav_unselected);

        for (int i = 0; i < NAV_SECTION_IDS.length; i++) {
            int color = NAV_SECTION_IDS[i] == focusedSectionId ? selectedColor : unselectedColor;

            if (mNavIcons[i] != null) {
                mNavIcons[i].setColorFilter(color);
            }
            if (mNavLabels[i] != null) {
                mNavLabels[i].setTextColor(color);
            }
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
