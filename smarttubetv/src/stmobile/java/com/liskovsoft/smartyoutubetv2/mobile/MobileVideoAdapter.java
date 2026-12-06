package com.liskovsoft.smartyoutubetv2.mobile;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.recyclerview.widget.RecyclerView;
import com.liskovsoft.smartyoutubetv2.R;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import java.util.List;

/**
 * Adapter for mobile video list in RecyclerView.
 * Displays video titles in a simple list format suitable for phones.
 */
public class MobileVideoAdapter extends RecyclerView.Adapter<MobileVideoAdapter.ViewHolder> {
    private final List<Video> mVideos;
    private final android.content.Context mContext;

    public MobileVideoAdapter(List<Video> videos, android.content.Context context) {
        mVideos = videos;
        mContext = context;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(mContext)
                .inflate(R.layout.item_mobile_video, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Video video = mVideos.get(position);
        holder.bind(video);
    }

    @Override
    public int getItemCount() {
        return mVideos != null ? mVideos.size() : 0;
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        private final TextView mTitleTextView;

        public ViewHolder(View view) {
            super(view);
            mTitleTextView = view.findViewById(R.id.videoTitle);
        }

        public void bind(Video video) {
            if (video != null) {
                mTitleTextView.setText(video.getTitle());
            }
        }
    }
}