package com.liskovsoft.smartyoutubetv2.mobile;

import android.content.Context;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup;
import com.liskovsoft.smartyoutubetv2.tv.R;

import java.util.ArrayList;
import java.util.List;

/**
 * Horizontal category chips shown above the phone browse list.
 * <p>
 * Position 0 is the pseudo "For you" entry (a {@code null} group, meaning the recommended
 * feed); every other position wraps one trending {@link MediaGroup}.
 */
public class MobileCategoryAdapter extends RecyclerView.Adapter<MobileCategoryAdapter.ViewHolder> {
    public interface OnCategoryClickListener {
        void onCategoryClick(MediaGroup group); // null = For you / recommended
    }

    private final Context mContext;
    private final List<MediaGroup> mGroups = new ArrayList<>();
    private final OnCategoryClickListener mListener;
    private int mSelectedPosition = 0;

    public MobileCategoryAdapter(Context context, OnCategoryClickListener listener) {
        mContext = context;
        mListener = listener;
    }

    public void setGroups(List<MediaGroup> groups) {
        mGroups.clear();

        if (groups != null) {
            mGroups.addAll(groups);
        }

        mSelectedPosition = 0;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        TextView view = (TextView) LayoutInflater.from(mContext)
                .inflate(R.layout.item_mobile_category_chip, parent, false);

        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        boolean selected = position == mSelectedPosition;

        holder.mLabel.setText(getLabel(position));
        holder.mLabel.setBackgroundResource(selected
                ? R.drawable.mobile_chip_selected
                : R.drawable.mobile_chip_unselected);
        holder.mLabel.setTextColor(ContextCompat.getColor(mContext,
                selected ? R.color.mobile_chip_selected_text : R.color.mobile_chip_unselected_text));
    }

    @Override
    public int getItemCount() {
        return mGroups.size() + 1; // +1 for the "For you" pseudo category
    }

    private String getLabel(int position) {
        if (position == 0) {
            return mContext.getString(R.string.mobile_category_for_you);
        }

        String title = mGroups.get(position - 1).getTitle();

        return TextUtils.isEmpty(title)
                ? mContext.getString(R.string.mobile_category_for_you)
                : title;
    }

    class ViewHolder extends RecyclerView.ViewHolder {
        private final TextView mLabel;

        ViewHolder(TextView view) {
            super(view);
            mLabel = view;

            view.setOnClickListener(v -> {
                int position = getAdapterPosition();
                if (position == RecyclerView.NO_POSITION || position == mSelectedPosition) {
                    return;
                }

                int previous = mSelectedPosition;
                mSelectedPosition = position;
                notifyItemChanged(previous);
                notifyItemChanged(position);

                if (mListener != null) {
                    mListener.onCategoryClick(position == 0 ? null : mGroups.get(position - 1));
                }
            });
        }
    }
}
