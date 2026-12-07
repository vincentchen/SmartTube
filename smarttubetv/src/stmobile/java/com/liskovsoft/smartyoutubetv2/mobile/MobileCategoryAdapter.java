package com.liskovsoft.smartyoutubetv2.mobile;

import android.content.Context;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.liskovsoft.smartyoutubetv2.tv.R;

import java.util.ArrayList;
import java.util.List;

/**
 * Horizontal section chips shown above the phone browse list. One chip per original
 * browse section; tapping a chip scrolls to that section and focuses it in the presenter.
 */
public class MobileCategoryAdapter extends RecyclerView.Adapter<MobileCategoryAdapter.ViewHolder> {
    public interface OnChipClickListener {
        void onChipClick(int sectionIndex);
    }

    private final Context mContext;
    private final List<String> mTitles = new ArrayList<>();
    private final OnChipClickListener mListener;
    private int mSelectedPosition = -1;

    public MobileCategoryAdapter(Context context, OnChipClickListener listener) {
        mContext = context;
        mListener = listener;
    }

    public void setTitles(List<String> titles) {
        mTitles.clear();

        if (titles != null) {
            mTitles.addAll(titles);
        }

        notifyDataSetChanged();
    }

    public void setSelectedPosition(int position) {
        if (position == mSelectedPosition) {
            return;
        }

        int previous = mSelectedPosition;
        mSelectedPosition = position;

        if (previous >= 0 && previous < mTitles.size()) {
            notifyItemChanged(previous);
        }
        if (position >= 0 && position < mTitles.size()) {
            notifyItemChanged(position);
        }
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

        holder.mLabel.setText(mTitles.get(position));
        holder.mLabel.setBackgroundResource(selected
                ? R.drawable.mobile_chip_selected
                : R.drawable.mobile_chip_unselected);
        holder.mLabel.setTextColor(ContextCompat.getColor(mContext,
                selected ? R.color.mobile_chip_selected_text : R.color.mobile_chip_unselected_text));
    }

    @Override
    public int getItemCount() {
        return mTitles.size();
    }

    class ViewHolder extends RecyclerView.ViewHolder {
        private final TextView mLabel;

        ViewHolder(TextView view) {
            super(view);
            mLabel = view;

            view.setOnClickListener(v -> {
                int position = getAdapterPosition();
                if (position != RecyclerView.NO_POSITION && mListener != null) {
                    mListener.onChipClick(position);
                }
            });
        }
    }
}
