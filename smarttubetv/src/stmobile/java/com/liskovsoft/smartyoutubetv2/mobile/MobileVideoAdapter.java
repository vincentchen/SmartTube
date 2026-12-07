package com.liskovsoft.smartyoutubetv2.mobile;

import android.content.Context;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.bitmap.RoundedCorners;
import com.bumptech.glide.request.RequestOptions;
import com.liskovsoft.mediaserviceinterfaces.data.MediaItem;
import com.liskovsoft.smartyoutubetv2.tv.R;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Adapter for the phone browse list.
 * <p>
 * Layout follows the common mobile video-card pattern: a full-width 16:9 rounded
 * thumbnail with an optional live badge, a duration badge and a watch-progress bar,
 * followed by a two-line title and a single grey meta line
 * (channel · views / published time).
 */
public class MobileVideoAdapter extends RecyclerView.Adapter<MobileVideoAdapter.ViewHolder> {
    private static final int THUMBNAIL_RADIUS_DP = 14;
    private static final int SCREEN_PADDING_DP = 16;

    public interface OnItemClickListener {
        void onVideoClick(MediaItem item);
    }

    private final Context mContext;
    private final List<MediaItem> mItems = new ArrayList<>();
    private final RequestOptions mThumbnailOptions;
    private final OnItemClickListener mListener;

    public MobileVideoAdapter(Context context, OnItemClickListener listener) {
        mContext = context;
        mListener = listener;

        float density = context.getResources().getDisplayMetrics().density;
        int radiusPx = Math.round(THUMBNAIL_RADIUS_DP * density);
        mThumbnailOptions = new RequestOptions()
                .centerCrop()
                .transform(new RoundedCorners(radiusPx));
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

        // Full-width thumbnail with a 16:9 aspect ratio (screen width minus list padding).
        float density = mContext.getResources().getDisplayMetrics().density;
        int screenPaddingPx = Math.round(SCREEN_PADDING_DP * density);
        int thumbWidth = mContext.getResources().getDisplayMetrics().widthPixels - 2 * screenPaddingPx;
        View thumbnail = view.findViewById(R.id.videoThumbnail);
        thumbnail.getLayoutParams().height = thumbWidth * 9 / 16;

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

    private String buildMeta(MediaItem item) {
        List<String> parts = new ArrayList<>();

        String author = item.getAuthor();
        if (!TextUtils.isEmpty(author)) {
            parts.add(author.trim());
        }

        CharSequence secondTitle = item.getSecondTitle();
        if (secondTitle != null && !TextUtils.isEmpty(secondTitle)) {
            String extra = secondTitle.toString().trim();
            if (!extra.isEmpty() && (author == null || !extra.contains(author.trim()))) {
                parts.add(extra);
            }
        }

        return TextUtils.join(" · ", parts);
    }

    private String formatDuration(long durationMs) {
        long totalSeconds = durationMs / 1000;

        long hours = totalSeconds / 3600;
        long minutes = (totalSeconds % 3600) / 60;
        long seconds = totalSeconds % 60;

        return hours > 0
                ? String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
                : String.format(Locale.US, "%d:%02d", minutes, seconds);
    }

    class ViewHolder extends RecyclerView.ViewHolder {
        private final ImageView mThumbnail;
        private final TextView mLiveBadge;
        private final TextView mDurationBadge;
        private final ProgressBar mWatchProgress;
        private final TextView mTitle;
        private final TextView mMeta;

        ViewHolder(View view) {
            super(view);
            mThumbnail = view.findViewById(R.id.videoThumbnail);
            mLiveBadge = view.findViewById(R.id.liveBadge);
            mDurationBadge = view.findViewById(R.id.durationBadge);
            mWatchProgress = view.findViewById(R.id.watchProgress);
            mTitle = view.findViewById(R.id.videoTitle);
            mMeta = view.findViewById(R.id.videoMeta);

            view.setOnClickListener(v -> {
                int position = getAdapterPosition();
                if (mListener != null && position != RecyclerView.NO_POSITION) {
                    mListener.onVideoClick(mItems.get(position));
                }
            });
        }

        void bind(MediaItem item) {
            if (item == null) {
                return;
            }

            mTitle.setText(item.getTitle());
            mMeta.setText(buildMeta(item));
            mMeta.setVisibility(TextUtils.isEmpty(mMeta.getText()) ? View.GONE : View.VISIBLE);

            String thumbnailUrl = !TextUtils.isEmpty(item.getCardImageUrl())
                    ? item.getCardImageUrl()
                    : item.getBackgroundImageUrl();

            Glide.with(mContext)
                    .load(thumbnailUrl)
                    .apply(mThumbnailOptions)
                    .into(mThumbnail);

            mLiveBadge.setVisibility(item.isLive() ? View.VISIBLE : View.GONE);

            if (!item.isLive() && item.getDurationMs() > 0) {
                mDurationBadge.setText(formatDuration(item.getDurationMs()));
                mDurationBadge.setVisibility(View.VISIBLE);
            } else {
                mDurationBadge.setVisibility(View.GONE);
            }

            int percentWatched = item.getPercentWatched();
            if (percentWatched > 0 && percentWatched < 100) {
                mWatchProgress.setProgress(percentWatched);
                mWatchProgress.setVisibility(View.VISIBLE);
            } else {
                mWatchProgress.setVisibility(View.GONE);
            }
        }
    }
}
