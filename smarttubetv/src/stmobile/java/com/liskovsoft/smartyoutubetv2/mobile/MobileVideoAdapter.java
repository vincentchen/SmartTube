package com.liskovsoft.smartyoutubetv2.mobile;

import android.content.Context;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.liskovsoft.mediaserviceinterfaces.data.MediaItem;
import com.liskovsoft.smartyoutubetv2.tv.R;

import java.util.ArrayList;
import java.util.List;

/**
 * Adapter that renders {@link MediaItem}s in a simple phone-friendly list.
 */
public class MobileVideoAdapter extends RecyclerView.Adapter<MobileVideoAdapter.ViewHolder> {
    private final Context mContext;
    private final List<MediaItem> mItems = new ArrayList<>();

    public MobileVideoAdapter(Context context) {
        mContext = context;
    }

    public void setItems(List<MediaItem> items) {
        mItems.clear();

        if (items != null) {
            mItems.addAll(items);
        }

        notifyDataSetChanged();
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
        holder.bind(mItems.get(position));
    }

    @Override
    public int getItemCount() {
        return mItems.size();
    }

    class ViewHolder extends RecyclerView.ViewHolder {
        private final ImageView mThumbnail;
        private final TextView mTitle;
        private final TextView mAuthor;

        ViewHolder(View view) {
            super(view);
            mThumbnail = view.findViewById(R.id.videoThumbnail);
            mTitle = view.findViewById(R.id.videoTitle);
            mAuthor = view.findViewById(R.id.videoAuthor);
        }

        void bind(MediaItem item) {
            if (item == null) {
                return;
            }

            mTitle.setText(item.getTitle());
            mAuthor.setText(item.getAuthor());

            String thumbnailUrl = !TextUtils.isEmpty(item.getCardImageUrl())
                    ? item.getCardImageUrl()
                    : item.getBackgroundImageUrl();

            Glide.with(mContext)
                    .load(thumbnailUrl)
                    .into(mThumbnail);
        }
    }
}
