package com.liskovsoft.smartyoutubetv2.mobile;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.youtubeapi.service.YouTubeServiceManager;

import io.reactivex.android.schedulers.AndroidSchedulers;
import io.reactivex.disposables.CompositeDisposable;
import io.reactivex.schedulers.Schedulers;

/**
 * Phone-friendly browse screen. Loads the recommended videos and renders them in a
 * two-column grid that fits a portrait phone screen.
 */
public class MobileBrowseActivity extends AppCompatActivity {
    private static final int GRID_SPAN_COUNT = 2;

    private final CompositeDisposable mDisposable = new CompositeDisposable();
    private MobileVideoAdapter mAdapter;
    private View mProgress;
    private TextView mError;
    private Button mAccountButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_mobile_browse);

        RecyclerView list = findViewById(R.id.recyclerView);
        list.setLayoutManager(new GridLayoutManager(this, GRID_SPAN_COUNT));

        mAdapter = new MobileVideoAdapter(this);
        list.setAdapter(mAdapter);

        mProgress = findViewById(R.id.progress);
        mError = findViewById(R.id.error);
        mAccountButton = findViewById(R.id.btnAccount);

        if (mAccountButton != null) {
            mAccountButton.setOnClickListener(v ->
                    startActivity(new Intent(this, MobileSignInActivity.class)));
        }

        loadRecommended();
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
