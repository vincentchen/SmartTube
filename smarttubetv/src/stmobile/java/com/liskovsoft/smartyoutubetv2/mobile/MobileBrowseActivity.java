package com.liskovsoft.smartyoutubetv2.mobile;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.liskovsoft.smartyoutubetv2.R;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.BrowsePresenter;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import java.util.List;

/**
 * Mobile browse activity that displays videos in a RecyclerView.
 * Adapted from the TV BrowseActivity for phone-sized screens.
 */
public class MobileBrowseActivity extends AppCompatActivity {
    private RecyclerView mRecyclerView;
    private MobileVideoAdapter mAdapter;
    private BrowsePresenter mBrowsePresenter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_mobile_browse);

        mRecyclerView = findViewById(R.id.recyclerView);
        mRecyclerView.setHasFixedSize(true);
        mRecyclerView.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.VERTICAL, false));

        mBrowsePresenter = BrowsePresenter.instance(this);
        List<Video> videos = mBrowsePresenter.getVideos(); // assuming this method exists

        mAdapter = new MobileVideoAdapter(videos, this);
        mRecyclerView.setAdapter(mAdapter);
    }
}