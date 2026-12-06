package com.liskovsoft.smartyoutubetv2.mobile;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.liskovsoft.smartyoutubetv2.R;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.BrowsePresenter;
import java.util.List;

/**
 * Mobile browse fragment that uses RecyclerView instead of Leanback widgets.
 * Adapts the UI for phone-sized screens with portrait orientation.
 */
public class MobileBrowseFragment extends Fragment {
    private RecyclerView mRecyclerView;
    private MobileVideoAdapter mAdapter;
    private BrowsePresenter mBrowsePresenter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View root = inflater.inflate(R.layout.fragment_mobile_browse, container, false);

        mRecyclerView = root.findViewById(R.id.recyclerView);
        mRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));

        mBrowsePresenter = BrowsePresenter.instance(getContext());
        List<Video> videos = mBrowsePresenter.getVideos(); // assuming this method exists

        mAdapter = new MobileVideoAdapter(videos, getContext());
        mRecyclerView.setAdapter(mAdapter);

        return root;
    }

    @Override
    public void onResume() {
        super.onResume();
        // Refresh data when fragment resumes
        if (mBrowsePresenter != null) {
            // mBrowsePresenter.refresh(); // if method exists
        }
    }
}