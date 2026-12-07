package com.liskovsoft.smartyoutubetv2.mobile.browse;

import android.os.Bundle;

import androidx.annotation.Nullable;

import com.liskovsoft.smartyoutubetv2.tv.ui.browse.BrowseFragment;

/**
 * Phone copy of the original browse fragment.
 * <p>
 * All logic is inherited from the original {@link BrowseFragment} (itself driven by the
 * original BrowsePresenter); the only phone adaptation made here is hiding the left
 * category headers, which makes no sense with touch input on a narrow portrait screen.
 * Card sizes and other metrics come from the stmobile dimens overrides.
 */
public class MobileBrowseFragment extends BrowseFragment {
    @Override
    public void onActivityCreated(@Nullable Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);

        // The original setupUi() calls setHeadersState(HEADERS_ENABLED); on a phone
        // the left category strip is hidden instead (sections still scroll vertically
        // as rows and section focus still drives loading through the presenter).
        setHeadersState(HEADERS_HIDDEN);
        setHeadersTransitionOnBackEnabled(false);
    }
}
