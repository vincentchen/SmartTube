package com.liskovsoft.smartyoutubetv2.mobile;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.youtubeapi.service.YouTubeServiceManager;

import io.reactivex.android.schedulers.AndroidSchedulers;
import io.reactivex.disposables.CompositeDisposable;
import io.reactivex.schedulers.Schedulers;

/**
 * Phone-friendly browse screen. Loads the recommended videos and renders them in a simple
 * vertical {@link RecyclerView} list.
 */
public class MobileBrowseActivity extends AppCompatActivity {
    private final CompositeDisposable mDisposable = new CompositeDisposable();
    private MobileVideoAdapter mAdapter;
    private View mProgress;
    private TextView mError;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_mobile_browse);

        RecyclerView list = findViewById(R.id.recyclerView);
        list.setLayoutManager(new LinearLayoutManager(this));

        mAdapter = new MobileVideoAdapter(this);
        list.setAdapter(mAdapter);

        mProgress = findViewById(R.id.progress);
        mError = findViewById(R.id.error);

        loadRecommended();
    }

    private void loadRecommended() {
        mProgress.setVisibility(View.VISIBLE);
        mError.setVisibility(View.GONE);

        mDisposable.add(
                YouTubeServiceManager.instance().getContentService().getRecommendedObserve()
                        .subscribeOn(Schedulers.io())
                        .observeOn(AndroidSchedulers.mainThread())
                        .subscribe(group -> {
                            mProgress.setVisibility(View.GONE);
                            mAdapter.setItems(group.getMediaItems());
                        }, error -> {
                            mProgress.setVisibility(View.GONE);
                            mError.setVisibility(View.VISIBLE);
                            mError.setText(error.getMessage());
                        }));
    }

    @Override
    protected void onDestroy() {
        mDisposable.dispose();
        super.onDestroy();
    }
}
