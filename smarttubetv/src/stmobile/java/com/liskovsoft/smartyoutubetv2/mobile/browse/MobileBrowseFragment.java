package com.liskovsoft.smartyoutubetv2.mobile.browse;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.Nullable;

import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.BrowseFragment;

/**
 * Phone copy of the original browse fragment.
 * <p>
 * All logic is inherited from the original {@link BrowseFragment} (itself driven by the
 * original BrowsePresenter); the phone adaptations made here are hiding the left
 * category headers by default and wiring the title-bar menu button (added to the
 * copied title layout, on the same row as the search orb) to toggle them with the
 * original headers transition. Card sizes and other metrics come from the stmobile
 * dimens overrides.
 */
public class MobileBrowseFragment extends BrowseFragment {
    private boolean mHeadersShown;

    @Override
    public void onActivityCreated(@Nullable Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);

        // The original setupUi() calls setHeadersState(HEADERS_ENABLED); on a phone
        // the left category strip is hidden instead (sections still scroll vertically
        // as rows and section focus still drives loading through the presenter).
        setHeadersState(HEADERS_HIDDEN);
        setHeadersTransitionOnBackEnabled(false);

        View toggle = getView() != null ? getView().findViewById(R.id.btnHeadersToggle) : null;

        if (toggle != null) {
            toggle.setOnClickListener(v -> {
                mHeadersShown = !mHeadersShown;
                startHeadersTransition(mHeadersShown);

                if (toggle instanceof MenuToggleView) {
                    ((MenuToggleView) toggle).setOpen(mHeadersShown);
                }
            });
        }
    }
}
