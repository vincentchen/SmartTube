package com.liskovsoft.smartyoutubetv2.mobile.browse;

import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;

import androidx.annotation.Nullable;
import androidx.leanback.app.BrowseSupportFragment;
import androidx.leanback.widget.TitleViewAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.BrowseFragment;

/**
 * Phone copy of the original browse fragment.
 * <p>
 * All logic is inherited from the original {@link BrowseFragment} (itself driven by the
 * original BrowsePresenter); the phone adaptations made here are hiding the left
 * category headers by default and wiring the title-bar menu button (added to the
 * copied title layout, on the same row as the search orb) to toggle them with the
 * original headers transition. The button icon is synced from the actual headers
 * transition state (listener + resume), so it cannot drift from the real state when
 * headers are shown/hidden by other paths (category tap, focus changes, restore).
 * Card sizes and other metrics come from the stmobile dimens overrides.
 */
public class MobileBrowseFragment extends BrowseFragment {
    private ViewTreeObserver.OnGlobalLayoutListener mTitleVisibilityGuard;

    @Override
    public void onActivityCreated(@Nullable Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);

        // The original setupUi() calls setHeadersState(HEADERS_ENABLED); on a phone
        // the left category strip is hidden instead (sections still scroll vertically
        // as rows and section focus still drives loading through the presenter).
        setHeadersState(HEADERS_HIDDEN);
        setHeadersTransitionOnBackEnabled(false);

        setBrowseTransitionListener(new BrowseSupportFragment.BrowseTransitionListener() {
            @Override
            public void onHeadersTransitionStart(boolean withHeaders) {
                syncMenuIcon(withHeaders);

                if (withHeaders) {
                    scrollHeadersToTop();
                }
            }

            @Override
            public void onHeadersTransitionStop(boolean withHeaders) {
                syncMenuIcon(withHeaders);
                forceTitleVisible();
            }
        });

        // The original hides the title bar whenever the selected row is not the
        // first one with content (updateTitleViewVisibility on selection/transition
        // changes). On a phone the title bar must stay put, so re-assert its
        // visibility whenever a layout pass finds it hidden.
        if (getView() != null) {
            mTitleVisibilityGuard = this::forceTitleVisibleIfHidden;
            getView().getViewTreeObserver().addOnGlobalLayoutListener(mTitleVisibilityGuard);
        }

        View toggle = getView() != null ? getView().findViewById(R.id.btnHeadersToggle) : null;

        if (toggle != null) {
            toggle.setOnClickListener(v -> {
                startHeadersTransition(!isShowingHeaders());
                syncMenuIcon(isShowingHeaders());
            });
        }
    }

    @Override
    public void onResume() {
        super.onResume();

        syncMenuIcon(isShowingHeaders());
        forceTitleVisible();
    }

    @Override
    public void onDestroyView() {
        if (mTitleVisibilityGuard != null && getView() != null && getView().getViewTreeObserver().isAlive()) {
            getView().getViewTreeObserver().removeOnGlobalLayoutListener(mTitleVisibilityGuard);
            mTitleVisibilityGuard = null;
        }

        super.onDestroyView();
    }

    private void forceTitleVisibleIfHidden() {
        if (getTitleView() != null && getTitleView().getVisibility() != View.VISIBLE) {
            forceTitleVisible();
        }
    }

    private void forceTitleVisible() {
        if (getTitleView() != null) {
            getTitleView().setVisibility(View.VISIBLE);
        }

        if (getTitleViewAdapter() != null) {
            getTitleViewAdapter().updateComponentsVisibility(TitleViewAdapter.FULL_VIEW_VISIBLE);
        }
    }

    private void syncMenuIcon(boolean headersShown) {
        View toggle = getView() != null ? getView().findViewById(R.id.btnHeadersToggle) : null;

        if (toggle instanceof MenuToggleView) {
            ((MenuToggleView) toggle).setOpen(headersShown);
        }
    }

    private void scrollHeadersToTop() {
        if (getHeadersSupportFragment() == null || getHeadersSupportFragment().getView() == null) {
            return;
        }

        View headersRoot = getHeadersSupportFragment().getView();
        headersRoot.post(() -> {
            RecyclerView headersList = findRecyclerView(headersRoot);

            if (headersList != null) {
                headersList.scrollToPosition(0);
            }
        });
    }

    private RecyclerView findRecyclerView(View view) {
        if (view instanceof RecyclerView) {
            return (RecyclerView) view;
        }

        if (view instanceof ViewGroup) {
            for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) {
                RecyclerView found = findRecyclerView(((ViewGroup) view).getChildAt(i));
                if (found != null) {
                    return found;
                }
            }
        }

        return null;
    }
}
