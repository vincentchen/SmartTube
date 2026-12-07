package com.liskovsoft.smartyoutubetv2.mobile;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup;
import com.liskovsoft.mediaserviceinterfaces.data.MediaItem;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.PlaybackPresenter;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.youtubeapi.service.YouTubeServiceManager;

import java.util.List;

import io.reactivex.android.schedulers.AndroidSchedulers;
import io.reactivex.disposables.CompositeDisposable;
import io.reactivex.schedulers.Schedulers;

/**
 * Phone home screen: account header, category chips and a full-width video card list
 * with pull-to-refresh. Tapping a card opens the video in the app's own playback screen
 * ({@link PlaybackPresenter}).
 */
public class MobileBrowseActivity extends AppCompatActivity {
    private final CompositeDisposable mDisposable = new CompositeDisposable();

    private MobileVideoAdapter mAdapter;
    private SwipeRefreshLayout mSwipeRefresh;
    private View mProgress;
    private View mErrorContainer;
    private TextView mError;
    private Button mAccountButton;

    /** Currently selected category; {@code null} means the recommended ("For you") feed. */
    @Nullable
    private MediaGroup mCurrentGroup;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_mobile_browse);

        mProgress = findViewById(R.id.progress);
        mErrorContainer = findViewById(R.id.errorContainer);
        mError = findViewById(R.id.error);
        mAccountButton = findViewById(R.id.btnAccount);
        mSwipeRefresh = findViewById(R.id.swipeRefresh);

        RecyclerView list = findViewById(R.id.recyclerView);
        list.setLayoutManager(new LinearLayoutManager(this));

        mAdapter = new MobileVideoAdapter(this, this::openVideo);
        list.setAdapter(mAdapter);

        RecyclerView chips = findViewById(R.id.chipsRecyclerView);
        chips.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        chips.setAdapter(new MobileCategoryAdapter(this, group -> {
            mCurrentGroup = group;
            loadCurrent();
        }));

        Button retryButton = findViewById(R.id.btnRetry);
        if (retryButton != null) {
            retryButton.setOnClickListener(v -> loadCurrent());
        }

        if (mAccountButton != null) {
            mAccountButton.setOnClickListener(v ->
                    startActivity(new Intent(this, MobileSignInActivity.class)));
        }

        if (mSwipeRefresh != null) {
            mSwipeRefresh.setOnRefreshListener(this::loadCurrent);
        }

        loadCurrent();
        loadCategories();
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (mAccountButton != null) {
            boolean signed = YouTubeServiceManager.instance().getSignInService().isSigned();
            mAccountButton.setText(signed
                    ? R.string.mobile_account_signed_in
                    : R.string.mobile_signin_local);
        }
    }

    private void openVideo(MediaItem item) {
        if (item == null) {
            return;
        }

        PlaybackPresenter.instance(this).openVideo(Video.from(item));
    }

    private void loadCurrent() {
        setLoading(true);

        if (mCurrentGroup == null) {
            loadRecommended();
        } else {
            loadGroup(mCurrentGroup);
        }
    }

    private void loadRecommended() {
        mDisposable.add(
                YouTubeServiceManager.instance().getContentService().getRecommendedObserve()
                        .subscribeOn(Schedulers.io())
                        .observeOn(AndroidSchedulers.mainThread())
                        .subscribe(group -> onGroupLoaded(group.getMediaItems()),
                                this::onLoadError));
    }

    private void loadGroup(MediaGroup group) {
        List<MediaItem> items = group.getMediaItems();

        if (items != null && !items.isEmpty()) {
            onGroupLoaded(items);
            return;
        }

        mDisposable.add(
                YouTubeServiceManager.instance().getContentService().continueGroupObserve(group)
                        .subscribeOn(Schedulers.io())
                        .observeOn(AndroidSchedulers.mainThread())
                        .subscribe(continued -> onGroupLoaded(continued.getMediaItems()),
                                this::onLoadError));
    }

    private void loadCategories() {
        mDisposable.add(
                YouTubeServiceManager.instance().getContentService().getTrendingObserve()
                        .subscribeOn(Schedulers.io())
                        .observeOn(AndroidSchedulers.mainThread())
                        .subscribe(groups -> {
                            RecyclerView chips = findViewById(R.id.chipsRecyclerView);
                            if (chips != null && chips.getAdapter() instanceof MobileCategoryAdapter) {
                                ((MobileCategoryAdapter) chips.getAdapter()).setGroups(groups);
                            }
                        }, error -> {
                            // Categories are optional: keep the recommended feed working.
                        }));
    }

    private void onGroupLoaded(@Nullable List<MediaItem> items) {
        setLoading(false);
        mAdapter.setItems(items);

        if (items == null || items.isEmpty()) {
            showError(getString(R.string.mobile_home_empty));
        } else {
            mErrorContainer.setVisibility(View.GONE);
        }
    }

    private void onLoadError(Throwable error) {
        setLoading(false);

        if (mAdapter.getItemCount() == 0) {
            showError(error.getMessage());
        }
    }

    private void showError(String message) {
        mErrorContainer.setVisibility(View.VISIBLE);
        mError.setText(message);
    }

    private void setLoading(boolean loading) {
        if (mSwipeRefresh != null && mSwipeRefresh.isRefreshing()) {
            mSwipeRefresh.setRefreshing(false);
        }

        if (mProgress != null) {
            mProgress.setVisibility(loading && mAdapter != null && mAdapter.getItemCount() == 0
                    ? View.VISIBLE : View.GONE);
        }
    }

    @Override
    protected void onDestroy() {
        mDisposable.dispose();
        super.onDestroy();
    }
}
