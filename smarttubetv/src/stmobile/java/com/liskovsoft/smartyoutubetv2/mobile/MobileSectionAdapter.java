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
import com.liskovsoft.smartyoutubetv2.common.app.models.data.BrowseSection;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.SettingsItem;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.tv.R;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Flat sectioned adapter for the phone browse screen.
 * <p>
 * The list is a flattened view of the original browse sections: a section header,
 * followed by either video cards (full-width 16:9 rounded thumbnail, live/duration
 * badges, watch progress, two-line title, grey meta line) or settings rows.
 */
public class MobileSectionAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    private static final int TYPE_HEADER = 0;
    private static final int TYPE_VIDEO = 1;
    private static final int TYPE_SETTINGS = 2;

    private static final int THUMBNAIL_RADIUS_DP = 14;
    private static final int SCREEN_PADDING_DP = 16;

    public interface OnItemClickListener {
        void onVideoClick(Video video);

        void onVideoLongClick(Video video);
    }

    private final Context mContext;
    private final List<Object> mItems = new ArrayList<>();
    private final RequestOptions mThumbnailOptions;
    private final OnItemClickListener mListener;

    public MobileSectionAdapter(Context context, OnItemClickListener listener) {
        mContext = context;
        mListener = listener;

        float density = context.getResources().getDisplayMetrics().density;
        int radiusPx = Math.round(THUMBNAIL_RADIUS_DP * density);
        mThumbnailOptions = new RequestOptions()
                .centerCrop()
                .transform(new RoundedCorners(radiusPx));
    }

    public void setItems(List<Object> items) {
        mItems.clear();

        if (items != null) {
            mItems.addAll(items);
        }

        notifyDataSetChanged();
    }

    @Override
    public int getItemViewType(int position) {
        Object item = mItems.get(position);

        if (item instanceof BrowseSection) {
            return TYPE_HEADER;
        } else if (item instanceof SettingsItem) {
            return TYPE_SETTINGS;
        }

        return TYPE_VIDEO;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(mContext);

        switch (viewType) {
            case TYPE_HEADER:
                return new HeaderViewHolder(inflater.inflate(R.layout.item_mobile_section_header, parent, false));
            case TYPE_SETTINGS:
                return new SettingsViewHolder(inflater.inflate(R.layout.item_mobile_settings_row, parent, false));
            default:
                View view = inflater.inflate(R.layout.item_mobile_video, parent, false);
                resizeThumbnail(view);
                return new VideoViewHolder(view);
        }
    }

    /** Full-width thumbnail with a 16:9 aspect ratio (screen width minus list padding). */
    private void resizeThumbnail(View itemView) {
        float density = mContext.getResources().getDisplayMetrics().density;
        int screenPaddingPx = Math.round(SCREEN_PADDING_DP * density);
        int thumbWidth = mContext.getResources().getDisplayMetrics().widthPixels - 2 * screenPaddingPx;
        itemView.findViewById(R.id.videoThumbnail).getLayoutParams().height = thumbWidth * 9 / 16;
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        Object item = mItems.get(position);

        if (holder instanceof HeaderViewHolder && item instanceof BrowseSection) {
            ((HeaderViewHolder) holder).bind((BrowseSection) item);
        } else if (holder instanceof SettingsViewHolder && item instanceof SettingsItem) {
            ((SettingsViewHolder) holder).bind((SettingsItem) item);
        } else if (holder instanceof VideoViewHolder && item instanceof Video) {
            ((VideoViewHolder) holder).bind((Video) item);
        }
    }

    @Override
    public int getItemCount() {
        return mItems.size();
    }

    private String buildMeta(Video item) {
        List<String> parts = new ArrayList<>();

        if (!TextUtils.isEmpty(item.author)) {
            parts.add(item.author.trim());
        }

        if (item.secondTitle != null && !TextUtils.isEmpty(item.secondTitle)) {
            String extra = item.secondTitle.toString().trim();
            if (!extra.isEmpty() && (item.author == null || !extra.contains(item.author.trim()))) {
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

    static class HeaderViewHolder extends RecyclerView.ViewHolder {
        private final TextView mTitle;

        HeaderViewHolder(View view) {
            super(view);
            mTitle = view.findViewById(R.id.sectionTitle);
        }

        void bind(BrowseSection section) {
            mTitle.setText(section.getTitle());
        }
    }

    class SettingsViewHolder extends RecyclerView.ViewHolder {
        private final TextView mTitle;
        private SettingsItem mItem;

        SettingsViewHolder(View view) {
            super(view);
            mTitle = view.findViewById(R.id.settingsTitle);
            view.setOnClickListener(v -> {
                if (mItem != null && mItem.onClick != null) {
                    mItem.onClick.run();
                }
            });
        }

        void bind(SettingsItem item) {
            mItem = item;
            mTitle.setText(item.title);
        }
    }

    class VideoViewHolder extends RecyclerView.ViewHolder {
        private final ImageView mThumbnail;
        private final TextView mLiveBadge;
        private final TextView mDurationBadge;
        private final ProgressBar mWatchProgress;
        private final TextView mTitle;
        private final TextView mMeta;
        private Video mVideo;

        VideoViewHolder(View view) {
            super(view);
            mThumbnail = view.findViewById(R.id.videoThumbnail);
            mLiveBadge = view.findViewById(R.id.liveBadge);
            mDurationBadge = view.findViewById(R.id.durationBadge);
            mWatchProgress = view.findViewById(R.id.watchProgress);
            mTitle = view.findViewById(R.id.videoTitle);
            mMeta = view.findViewById(R.id.videoMeta);

            view.setOnClickListener(v -> {
                if (mListener != null && mVideo != null) {
                    mListener.onVideoClick(mVideo);
                }
            });
            view.setOnLongClickListener(v -> {
                if (mListener != null && mVideo != null) {
                    mListener.onVideoLongClick(mVideo);
                    return true;
                }
                return false;
            });
        }

        void bind(Video item) {
            mVideo = item;

            mTitle.setText(item.getTitle());
            mMeta.setText(buildMeta(item));
            mMeta.setVisibility(TextUtils.isEmpty(mMeta.getText()) ? View.GONE : View.VISIBLE);

            String thumbnailUrl = !TextUtils.isEmpty(item.cardImageUrl)
                    ? item.cardImageUrl
                    : item.bgImageUrl;

            // Application context: Glide.with(activity) throws if the activity is
            // already destroyed while a recycled holder is still binding.
            Glide.with(mContext.getApplicationContext())
                    .load(thumbnailUrl)
                    .apply(mThumbnailOptions)
                    .into(mThumbnail);

            mLiveBadge.setVisibility(item.isLive ? View.VISIBLE : View.GONE);

            long durationMs = item.getDurationMs();
            if (!item.isLive && durationMs > 0) {
                mDurationBadge.setText(formatDuration(durationMs));
                mDurationBadge.setVisibility(View.VISIBLE);
            } else {
                mDurationBadge.setVisibility(View.GONE);
            }

            int percentWatched = (int) item.percentWatched;
            if (percentWatched > 0 && percentWatched < 100) {
                mWatchProgress.setProgress(percentWatched);
                mWatchProgress.setVisibility(View.VISIBLE);
            } else {
                mWatchProgress.setVisibility(View.GONE);
            }
        }
    }
}
