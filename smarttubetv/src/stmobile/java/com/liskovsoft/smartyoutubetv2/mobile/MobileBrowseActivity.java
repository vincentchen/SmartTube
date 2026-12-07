package com.liskovsoft.smartyoutubetv2.mobile;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.BrowseSection;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.SettingsGroup;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.SettingsItem;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup;
import com.liskovsoft.smartyoutubetv2.common.app.models.errors.ErrorFragmentData;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.BrowsePresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.YTSignInPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.views.BrowseView;
import com.liskovsoft.smartyoutubetv2.common.app.views.ViewManager;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.youtubeapi.service.YouTubeServiceManager;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Phone adaptation of the original browse screen.
 * <p>
 * This activity implements the very same {@link BrowseView} contract as the TV
 * browse fragment and is driven by the original {@link BrowsePresenter}: sections,
 * groups, sign-in state, playback queue and pagination all go through the shared
 * logic. Only the rendering is phone-sized (section chips on top, one flat card list
 * below). Because Splash and playback return through the ViewManager to this screen,
 * returning from playback lands back on this list with the account state intact.
 */
public class MobileBrowseActivity extends AppCompatActivity implements BrowseView {
    private BrowsePresenter mBrowsePresenter;
    private MobileSectionAdapter mAdapter;
    private MobileCategoryAdapter mChipsAdapter;
    private RecyclerView mRecyclerView;
    private SwipeRefreshLayout mSwipeRefresh;
    private RecyclerView mChipsView;
    private View mProgress;
    private View mErrorContainer;
    private TextView mError;
    private Button mRetryButton;
    private Button mAccountButton;

    // Bottom navigation (YouTube-style), mapped to original browse section ids.
    private static final int[] NAV_SECTION_IDS = {
            MediaGroup.TYPE_HOME,
            MediaGroup.TYPE_SHORTS,
            MediaGroup.TYPE_SUBSCRIPTIONS,
            MediaGroup.TYPE_SETTINGS
    };
    private final ImageView[] mNavIcons = new ImageView[NAV_SECTION_IDS.length];
    private final TextView[] mNavLabels = new TextView[NAV_SECTION_IDS.length];

    private final List<BrowseSection> mSections = new ArrayList<>();
    private final Map<Integer, VideoGroup> mVideoGroups = new HashMap<>();
    private final Map<Integer, SettingsGroup> mSettingsGroups = new HashMap<>();
    private final List<Object> mFlatItems = new ArrayList<>();
    private final List<Integer> mHeaderPositions = new ArrayList<>();

    private int mFocusedSectionIndex = -1;
    private boolean mProgressShowing;
    private String mLastPaginatedVideoId;
    private int mLastPaginatedItemCount = -1;
    private long mLastPaginationTimeMs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_mobile_browse);

        mProgress = findViewById(R.id.progress);
        mErrorContainer = findViewById(R.id.errorContainer);
        mError = findViewById(R.id.error);
        mRetryButton = findViewById(R.id.btnRetry);
        mAccountButton = findViewById(R.id.btnAccount);
        mSwipeRefresh = findViewById(R.id.swipeRefresh);
        mRecyclerView = findViewById(R.id.recyclerView);

        mAdapter = new MobileSectionAdapter(this, new MobileSectionAdapter.OnItemClickListener() {
            @Override
            public void onVideoClick(Video video) {
                mBrowsePresenter.onVideoItemClicked(video);
            }

            @Override
            public void onVideoLongClick(Video video) {
                mBrowsePresenter.onVideoItemLongClicked(video);
            }
        });
        mRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        mRecyclerView.setAdapter(mAdapter);
        mRecyclerView.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(RecyclerView recyclerView, int dx, int dy) {
                onListScrolled(dy);
            }

            @Override
            public void onScrollStateChanged(RecyclerView recyclerView, int newState) {
                // Focus a section only once scrolling settles. Firing onSectionFocused
                // for every header passed during a fling makes the presenter dispose
                // and restart section loads over and over.
                if (newState == RecyclerView.SCROLL_STATE_IDLE) {
                    focusSectionFromScroll();
                }
            }
        });

        // Phone behavior: back at the root exits the app. The TV flow instead moves
        // the task to the background (minimizes) so casting/background playback can
        // continue, which feels like the app randomly minimizing on a phone.
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                finishAndRemoveTask();
            }
        });

        RecyclerView chips = findViewById(R.id.chipsRecyclerView);
        mChipsView = chips;
        chips.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        mChipsAdapter = new MobileCategoryAdapter(this, this::focusSectionByIndex);
        chips.setAdapter(mChipsAdapter);

        if (mAccountButton != null) {
            mAccountButton.setOnClickListener(v -> YTSignInPresenter.instance(this).start());
        }

        if (mSwipeRefresh != null) {
            mSwipeRefresh.setOnRefreshListener(() -> mBrowsePresenter.refresh());
        }

        initBottomNav();

        mBrowsePresenter = BrowsePresenter.instance(this);
        mBrowsePresenter.setView(this);
        mBrowsePresenter.onViewInitialized();
    }

    @Override
    protected void onResume() {
        super.onResume();

        // Register as the top view (like LeanbackActivity does). Without this the
        // ViewManager never recognizes this screen as the current BrowseView, so
        // every presenter startView(BrowseView) call re-launches the activity and
        // the list keeps resetting right after launch.
        ViewManager.instance(this).addTop(this);

        mBrowsePresenter.onViewResumed();
        updateAccountButton();
    }

    @Override
    protected void onPause() {
        super.onPause();

        mBrowsePresenter.onViewPaused();
    }

    @Override
    protected void onDestroy() {
        mBrowsePresenter.onViewDestroyed();

        super.onDestroy();
    }

    private void updateAccountButton() {
        if (mAccountButton != null) {
            boolean signed = YouTubeServiceManager.instance().getSignInService().isSigned();
            mAccountButton.setText(signed
                    ? R.string.mobile_account_signed_in
                    : R.string.mobile_signin_local);
        }
    }

    // BrowseView implementation (original contract, phone rendering)

    @Override
    public void addSection(int index, BrowseSection section) {
        if (section == null) {
            return;
        }

        removeSectionInternal(section);

        int insertAt = index >= 0 && index < mSections.size() ? index : mSections.size();
        mSections.add(insertAt, section);
        rebuild();
    }

    @Override
    public void removeSection(BrowseSection section) {
        if (section == null) {
            return;
        }

        removeSectionInternal(section);
        rebuild();
    }

    private void removeSectionInternal(BrowseSection section) {
        for (int i = 0; i < mSections.size(); i++) {
            if (mSections.get(i).getId() == section.getId()) {
                mSections.remove(i);
                break;
            }
        }
        mVideoGroups.remove(section.getId());
        mSettingsGroups.remove(section.getId());
    }

    @Override
    public void removeAllSections() {
        mSections.clear();
        mVideoGroups.clear();
        mSettingsGroups.clear();
        mFocusedSectionIndex = -1;
        rebuild();
    }

    @Override
    public void selectSection(int index, boolean focusOnContent) {
        if (index < 0 || index >= mSections.size()) {
            return;
        }

        scrollToSection(index);
        focusSectionInternal(index);
    }

    @Override
    public void updateSection(VideoGroup group) {
        if (group == null || group.getSection() == null) {
            return;
        }

        mVideoGroups.put(group.getSection().getId(), group);
        hideErrorIfContentPresent();
        rebuild();
    }

    @Override
    public void updateSection(SettingsGroup group) {
        if (group == null || group.getCategory() == null) {
            return;
        }

        mSettingsGroups.put(group.getCategory().getId(), group);
        hideErrorIfContentPresent();
        rebuild();
    }

    @Override
    public void clearSection(BrowseSection section) {
        if (section == null) {
            return;
        }

        mVideoGroups.remove(section.getId());
        mSettingsGroups.remove(section.getId());
        rebuild();
    }

    @Override
    public void selectSectionItem(int index) {
        int sectionIndex = Math.max(mFocusedSectionIndex, 0);
        int headerPos = sectionIndex < mHeaderPositions.size() ? mHeaderPositions.get(sectionIndex) : -1;

        if (headerPos >= 0) {
            int target = Math.min(headerPos + 1 + Math.max(index, 0), mFlatItems.size() - 1);
            if (target >= 0) {
                mRecyclerView.scrollToPosition(target);
            }
        }
    }

    @Override
    public void selectSectionItem(Video item) {
        if (item == null) {
            return;
        }

        for (int i = 0; i < mFlatItems.size(); i++) {
            Object flat = mFlatItems.get(i);
            if (flat instanceof Video && ((Video) flat) == item) {
                mRecyclerView.scrollToPosition(i);
                return;
            }
        }
    }

    @Override
    public void showError(ErrorFragmentData data) {
        if (data == null || isDestroyed()) {
            return;
        }

        mErrorContainer.setVisibility(View.VISIBLE);
        mError.setText(data.getMessage());

        if (mRetryButton != null) {
            mRetryButton.setText(!TextUtils.isEmpty(data.getActionText())
                    ? data.getActionText()
                    : getString(R.string.mobile_signin_retry));
            mRetryButton.setOnClickListener(v -> {
                mErrorContainer.setVisibility(View.GONE);
                data.onAction();
            });
        }
    }

    private void hideErrorIfContentPresent() {
        if (!mVideoGroups.isEmpty() || !mSettingsGroups.isEmpty()) {
            mErrorContainer.setVisibility(View.GONE);
        }
    }

    @Override
    public void showProgressBar(boolean show) {
        mProgressShowing = show;

        if (mProgress != null) {
            mProgress.setVisibility(show ? View.VISIBLE : View.GONE);
        }

        if (mSwipeRefresh != null && !show) {
            mSwipeRefresh.setRefreshing(false);
        }
    }

    @Override
    public boolean isProgressBarShowing() {
        return mProgressShowing;
    }

    @Override
    public void focusOnContent() {
        // Touch UI has no D-pad focus to restore.
    }

    @Override
    public boolean isEmpty() {
        return mFlatItems.isEmpty();
    }

    @Override
    public void updateBadge() {
        // TV sidebar badge; not applicable on the phone layout.
    }

    // Rendering internals

    private void rebuild() {
        if (isDestroyed()) {
            return;
        }

        mFlatItems.clear();
        mHeaderPositions.clear();

        List<String> titles = new ArrayList<>();

        for (BrowseSection section : mSections) {
            titles.add(section.getTitle() != null ? section.getTitle() : "");

            mHeaderPositions.add(mFlatItems.size());
            mFlatItems.add(section);

            VideoGroup videoGroup = mVideoGroups.get(section.getId());
            if (videoGroup != null && videoGroup.getVideos() != null) {
                mFlatItems.addAll(videoGroup.getVideos());
                continue;
            }

            SettingsGroup settingsGroup = mSettingsGroups.get(section.getId());
            if (settingsGroup != null && settingsGroup.getItems() != null) {
                mFlatItems.addAll(settingsGroup.getItems());
            }
        }

        mChipsAdapter.setTitles(titles);
        if (mFocusedSectionIndex >= 0) {
            mChipsAdapter.setSelectedPosition(Math.min(mFocusedSectionIndex, titles.size() - 1));
        }

        mAdapter.setItems(new ArrayList<>(mFlatItems));
    }

    private void focusSectionByIndex(int index) {
        scrollToSection(index);
        focusSectionInternal(index);
    }

    private void focusSectionInternal(int index) {
        if (index < 0 || index >= mSections.size()) {
            return;
        }

        mChipsAdapter.setSelectedPosition(index);
        updateBottomNav(mSections.get(index).getId());

        if (index != mFocusedSectionIndex) {
            mFocusedSectionIndex = index;
            mBrowsePresenter.onSectionFocused(mSections.get(index).getId());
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
                item.setOnClickListener(v -> onBottomNavClicked(navIndex));
            }
        }
    }

    private void onBottomNavClicked(int navIndex) {
        int sectionId = NAV_SECTION_IDS[navIndex];

        for (int i = 0; i < mSections.size(); i++) {
            if (mSections.get(i).getId() == sectionId) {
                focusSectionByIndex(i);
                return;
            }
        }
    }

    private void updateBottomNav(int focusedSectionId) {
        int selectedColor = ContextCompat.getColor(this, R.color.mobile_chip_selected_bg);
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

    private void scrollToSection(int index) {
        if (index < 0 || index >= mHeaderPositions.size()) {
            return;
        }

        mRecyclerView.scrollToPosition(mHeaderPositions.get(index));
    }

    private void focusSectionFromScroll() {
        LinearLayoutManager layoutManager = (LinearLayoutManager) mRecyclerView.getLayoutManager();
        if (layoutManager == null) {
            return;
        }

        int firstVisible = layoutManager.findFirstVisibleItemPosition();

        int currentSection = -1;
        for (int i = 0; i < mHeaderPositions.size(); i++) {
            if (mHeaderPositions.get(i) <= firstVisible) {
                currentSection = i;
            } else {
                break;
            }
        }

        if (currentSection >= 0 && currentSection != mFocusedSectionIndex) {
            focusSectionInternal(currentSection);
        }
    }

    private void onListScrolled(int dy) {
        // Auto-hide the category chips while scrolling down (like mobile app bars),
        // bring them back when scrolling up.
        if (mChipsView != null) {
            if (dy > 8 && mChipsView.getVisibility() == View.VISIBLE) {
                mChipsView.setVisibility(View.GONE);
            } else if (dy < -8 && mChipsView.getVisibility() == View.GONE) {
                mChipsView.setVisibility(View.VISIBLE);
            }
        }

        LinearLayoutManager layoutManager = (LinearLayoutManager) mRecyclerView.getLayoutManager();
        if (layoutManager == null) {
            return;
        }

        int lastVisible = layoutManager.findLastVisibleItemPosition();

        // Pagination: continue the group of the last video when reaching the end.
        // Guarded by video id + list size + time so a group that appends nothing
        // (or keeps re-emitting the same items) is not re-requested in a loop.
        if (!mProgressShowing && lastVisible >= mFlatItems.size() - 2 && lastVisible >= 0) {
            long now = System.currentTimeMillis();

            for (int i = Math.min(lastVisible, mFlatItems.size() - 1); i >= 0; i--) {
                Object item = mFlatItems.get(i);
                if (item instanceof Video) {
                    Video video = (Video) item;
                    boolean sameVideo = video.videoId != null && video.videoId.equals(mLastPaginatedVideoId);
                    boolean sameSize = mFlatItems.size() == mLastPaginatedItemCount;

                    if (!(sameVideo && sameSize) && now - mLastPaginationTimeMs > 1000) {
                        mLastPaginatedVideoId = video.videoId;
                        mLastPaginatedItemCount = mFlatItems.size();
                        mLastPaginationTimeMs = now;
                        mBrowsePresenter.onScrollEnd(video);
                    }
                    break;
                }
            }
        }
    }
}
