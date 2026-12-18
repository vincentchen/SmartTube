package com.liskovsoft.smartyoutubetv2.tv.ui.browse.video;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.Rect;
import android.os.Build.VERSION;
import android.util.DisplayMetrics;
import android.util.Pair;
import android.view.WindowManager;

import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup;
import com.liskovsoft.smartyoutubetv2.common.app.views.ViewManager;
import com.liskovsoft.smartyoutubetv2.common.misc.PhoneMode;
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.adapter.VideoGroupObjectAdapter;

import java.util.HashMap;
import java.util.Map;

public class GridFragmentHelper {
    private static final Map<Integer, Pair<Integer, Integer>> sCardDimensPx = new HashMap<>();
    private static final Map<Integer, Float> sMaxColsNum = new HashMap<>();
    private static final Runnable sInvalidate = GridFragmentHelper::invalidate;
    private static final int MIN_ADAPTER_SIZE = 6;

    private static void invalidate() {
        sCardDimensPx.clear();
        sMaxColsNum.clear();
    }

    /**
     * Max number of cards that could fit horizontally
     */
    public static int getMaxColsNum(Context context, int cardWidthResId) {
        return getMaxColsNum(context, cardWidthResId, 1.0f);
    }

    /**
     * Max number of cards that could fit horizontally
     */
    public static int getMaxColsNum(Context context, int cardWidthResId, float cardScale) {
        return (int) getMaxColsNumFloat(context, cardWidthResId, cardScale);
    }

    private static float getMaxColsNumFloat(Context context, int cardWidthResId, float cardScale) {
        Float maxColsNum = sMaxColsNum.get(cardWidthResId);

        if (maxColsNum != null) {
            return maxColsNum;
        }

        ViewManager.instance(context).addOnFinish(sInvalidate);

        maxColsNum = getMaxColsNumFloatInt(context, cardWidthResId, cardScale);

        sMaxColsNum.put(cardWidthResId, maxColsNum);

        return maxColsNum;
    }

    private static float getMaxColsNumFloatInt(Context context, int cardWidthResId, float cardScale) {
        Resources res = context.getResources();
        float uiScale = MainUIData.instance(context).getUIScale();
        int displayWidthPx;

        if (PhoneMode.isEnabled()) {
            // Phone build: regular video grids (home, subscriptions, ...) are a
            // single vertical column. Other grids (e.g. Shorts) still use the
            // normal multi-column calculation, based on the actual portrait width.
            if (cardWidthResId == R.dimen.card_width) {
                return 1f;
            }
            displayWidthPx = getPhoneScreenWidthPx(context);
        } else if (VERSION.SDK_INT >= 30 && Helpers.isCutoutMode(context)) {
            // Take into the account screen cutout/notch area
            Rect bounds = context.getSystemService(WindowManager.class)
                    .getCurrentWindowMetrics().getBounds();

            displayWidthPx = Math.max(bounds.width(), bounds.height());
        } else {
            // Use regular display metrics
            DisplayMetrics displayMetrics = res.getDisplayMetrics();
            displayWidthPx = Math.max(displayMetrics.widthPixels, displayMetrics.heightPixels);
        }

        float cardWidthPx = res.getDimensionPixelSize(cardWidthResId) * cardScale;
        float cardSpacingPx = res.getDimensionPixelSize(R.dimen.grid_item_horizontal_spacing);

        // Get into consideration space from grid sides
        return (displayWidthPx - displayWidthPx * 0.1f * uiScale) / (cardWidthPx + cardSpacingPx);
    }

    /**
     * Portrait screen width in pixels. Used by the phone build to size cards to
     * the actual available width instead of static width buckets.
     */
    private static int getPhoneScreenWidthPx(Context context) {
        if (VERSION.SDK_INT >= 30) {
            WindowManager windowManager = context.getSystemService(WindowManager.class);
            if (windowManager != null) {
                Rect bounds = windowManager.getCurrentWindowMetrics().getBounds();
                return Math.min(bounds.width(), bounds.height());
            }
        }

        DisplayMetrics displayMetrics = context.getResources().getDisplayMetrics();
        return Math.min(displayMetrics.widthPixels, displayMetrics.heightPixels);
    }

    /**
     * Phone build: a regular video card spanning the content width (screen width
     * minus the grid side margins), with a 16:9 thumbnail.
     */
    public static int getPhoneGridSideMarginPx(Context context) {
        return context.getResources().getDimensionPixelSize(R.dimen.grid_horizontal_margin);
    }

    public static Pair<Integer, Integer> getPhoneVideoCardDimensPx(Context context) {
        int sideMarginPx = getPhoneGridSideMarginPx(context);
        int widthPx = Math.max(1, getPhoneScreenWidthPx(context) - sideMarginPx * 2);
        int heightPx = Math.round(widthPx * 9f / 16f);
        return new Pair<>(widthPx, heightPx);
    }

    public static Pair<Integer, Integer> getCardDimensPx(Context context, int cardWidthResId, int cardHeightResId, float cardScale) {
        return getCardDimensPx(context, cardWidthResId, cardHeightResId, cardScale, false);
    }

    public static Pair<Integer, Integer> getCardDimensPx(Context context, int cardWidthResId, int cardHeightResId, float cardScale, boolean isSingleColumn) {
        Pair<Integer, Integer> cardDimensPx = sCardDimensPx.get(cardWidthResId);
        if (cardDimensPx != null) {
            return cardDimensPx;
        }

        cardDimensPx = getCardDimensPxInt(context, cardWidthResId, cardHeightResId, cardScale, isSingleColumn);

        sCardDimensPx.put(cardWidthResId, cardDimensPx);

        return cardDimensPx;
    }

    /**
     * Calculate card dimension depending on card scale param<br/>
     * Trying to not leave empty space (useful in grids).
     */
    private static Pair<Integer, Integer> getCardDimensPxInt(Context context, int cardWidthResId, int cardHeightResId, float cardScale, boolean isSingleColumn) {
        Resources res = context.getResources();

        float cardWidthPx = res.getDimensionPixelSize(cardWidthResId) * cardScale;
        float cardHeightPx = res.getDimensionPixelSize(cardHeightResId) * cardScale;

        // Get into consideration the space from the grid sides
        float colsNum = getMaxColsNumFloat(context, cardWidthResId, cardScale);
        int colsNumRounded = (int) colsNum;
        float colsReminder = (colsNum - colsNumRounded) / colsNumRounded;

        float width = cardWidthPx + cardWidthPx * colsReminder;
        float height = cardHeightPx + cardHeightPx * colsReminder;

        if (isSingleColumn) { // single column grids have a huge margin
            width -= res.getDimensionPixelSize(R.dimen.grid_horizontal_margin);
        }

        return new Pair<>((int) width, (int) height);
    }

    public interface RowFreezer {
        void freeze(boolean freeze);
    }

    public static VideoGroupObjectAdapter findRelatedAdapter(Map<Integer, VideoGroupObjectAdapter> mediaGroupAdapters, VideoGroup group, RowFreezer freezer) {
        if (group == null || mediaGroupAdapters == null) {
            return null;
        }

        int mediaGroupId = group.getId();

        VideoGroupObjectAdapter existingAdapter = mediaGroupAdapters.get(mediaGroupId);

        // Find out could we continue an existing one (vertical scroll YouTube layout)
        if (existingAdapter == null) {
            Float value = sMaxColsNum.get(group.isShorts() ? R.dimen.shorts_card_width : R.dimen.card_width);
            int minAdapterSize = value != null ? value.intValue() : MIN_ADAPTER_SIZE;

            for (VideoGroupObjectAdapter adapter : mediaGroupAdapters.values()) {
                if (canMergeWithGroup(adapter, group)) {
                    // Remain other rows of the same type untitled (usually the such rows share the same titles)
                    group.setTitle(null);

                    if (adapter.size() < minAdapterSize && group.getSize() < minAdapterSize) {
                        int missingCount = minAdapterSize - adapter.size();
                        if (group.getSize() > missingCount) {
                            // Split the group to match 'minAdapterSize'
                            VideoGroup missingGroup = VideoGroup.from(group.getVideos().subList(0, missingCount));
                            missingGroup.setId(missingGroup.hashCode());
                            group.removeAllBefore(missingCount);
                            freezer.freeze(true);
                            adapter.add(missingGroup);
                            freezer.freeze(false);
                        } else {
                            existingAdapter = adapter; // continue inside a caller
                        }
                        break;
                    }
                }
            }
        }

        return existingAdapter;
    }

    private static boolean canMergeWithGroup(VideoGroupObjectAdapter adapter, VideoGroup group) {
        if (adapter.isEmpty())
            return false;

        VideoGroup lastGroup = adapter.getAll().get(adapter.size() - 1).getGroup();
        boolean matchedRowFound = lastGroup != null
                && lastGroup.getMediaGroup() != null
                && lastGroup.getMediaGroup().getNextPageKey() == null
                && group.getMediaGroup() != null
                && group.getMediaGroup().getNextPageKey() == null
                && lastGroup.getType() == group.getType()
                && lastGroup.isShorts() == group.isShorts()
                && (Helpers.equals(lastGroup.getTitle(), group.getTitle())
                    || lastGroup.getTitle() == null); // we could set title to null in the previous iteration
        return matchedRowFound;
    }
}
