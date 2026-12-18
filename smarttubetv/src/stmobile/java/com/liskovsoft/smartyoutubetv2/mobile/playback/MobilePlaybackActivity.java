package com.liskovsoft.smartyoutubetv2.mobile.playback;

import android.graphics.Rect;
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;

import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.RecyclerView;

import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.service.VideoStateService;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.OptionCategory;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.OptionItem;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.UiOptionItem;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.AppDialogPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.PlaybackPresenter;
import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerData;
import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerTweaksData;
import com.liskovsoft.smartyoutubetv2.common.utils.Utils;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.PlaybackActivity;
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.PlaybackFragment;

import java.util.ArrayList;
import java.util.List;

/**
 * Phone copy of the original playback activity.
 * <p>
 * The original activity is subclassed (not duplicated) because original code casts
 * the host activity to {@code PlaybackActivity} in several places; a standalone copy
 * crashes with ClassCastException as soon as playback resumes. Phone touch additions:
 * <ul>
 *   <li>a tap on the video area while the control panel is shown hides it (previously
 *       touch only ever showed/reset the panel timer);</li>
 *   <li>a tap on the speed button opens the original speed selection list dialog
 *       (previously a short tap only toggled/cycled the speed, the list was bound to
 *       long-press which touch users cannot reasonably perform).</li>
 * </ul>
 * Taps on the panel itself (other than the speed button opening the list) are untouched.
 */
public class MobilePlaybackActivity extends PlaybackActivity {
    private static final long TAP_TIMEOUT_MS = 400;
    private static final float TAP_TOLERANCE_PX = 32f;
    private static final int SPEED_LIST_CATEGORY_ID = 990001;

    private PlaybackFragment mPlaybackFragment;

    private float mTouchDownX;
    private float mTouchDownY;
    private long mTouchDownTime;
    private boolean mWasOverlayShownAtDown;
    private boolean mSpeedButtonPressed;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Fragment fragment =
                getSupportFragmentManager().findFragmentByTag(getString(R.string.playback_tag));
        if (fragment instanceof PlaybackFragment) {
            mPlaybackFragment = (PlaybackFragment) fragment;
        }
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();

        if (action == MotionEvent.ACTION_DOWN && mPlaybackFragment != null) {
            mTouchDownX = event.getX();
            mTouchDownY = event.getY();
            mTouchDownTime = event.getEventTime();
            mWasOverlayShownAtDown = mPlaybackFragment.isOverlayShown();
            mSpeedButtonPressed = isSpeedButtonAt(event.getRawX(), event.getRawY());

            if (mSpeedButtonPressed) {
                // Consume the gesture so the original toggle/cycle click never fires;
                // the selection list opens on UP instead.
                return true;
            }
        }

        if (mSpeedButtonPressed) {
            if (action == MotionEvent.ACTION_UP) {
                mSpeedButtonPressed = false;

                if (isTap(event)) {
                    showSpeedList();
                }
            } else if (action == MotionEvent.ACTION_CANCEL) {
                mSpeedButtonPressed = false;
            }

            return true;
        }

        boolean handled = super.dispatchTouchEvent(event);

        if (action == MotionEvent.ACTION_UP
                && mWasOverlayShownAtDown && mPlaybackFragment != null) {
            // Any tap outside the bottom controls popup hides it. Using the
            // popup's real bounds (instead of a fixed top part of the screen)
            // lets all surrounding video area dismiss the panel while taps on
            // the panel itself (buttons, seek bar, title) leave it open.
            boolean isOutsidePopup = !isInsidePlaybackPopup(event.getRawX(), event.getRawY());

            if (isTap(event) && isOutsidePopup) {
                mPlaybackFragment.showControls(false);
            }

            mWasOverlayShownAtDown = false;
        }

        return handled;
    }

    private boolean isInsidePlaybackPopup(float rawX, float rawY) {
        View decor = getWindow().getDecorView();
        View transportRow = findViewWithId(decor, R.id.transport_row);

        if (transportRow == null) {
            return false;
        }

        // Use the whole controls row (title/description + transport controls),
        // not just the transport part, as the popup area.
        View popup = transportRow;

        while (popup.getParent() instanceof ViewGroup) {
            View parent = (View) popup.getParent();

            if (parent instanceof RecyclerView) {
                break;
            }

            popup = parent;
        }

        if (!popup.isShown()) {
            return false;
        }

        Rect popupRect = new Rect();

        if (!popup.getGlobalVisibleRect(popupRect)) {
            return false;
        }

        return popupRect.contains((int) rawX, (int) rawY);
    }

    private View findViewWithId(View view, int id) {
        if (view.getId() == id) {
            return view;
        }

        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;

            for (int i = 0; i < group.getChildCount(); i++) {
                View found = findViewWithId(group.getChildAt(i), id);

                if (found != null) {
                    return found;
                }
            }
        }

        return null;
    }

    private boolean isTap(MotionEvent event) {
        return event.getEventTime() - mTouchDownTime < TAP_TIMEOUT_MS
                && Math.abs(event.getX() - mTouchDownX) < TAP_TOLERANCE_PX
                && Math.abs(event.getY() - mTouchDownY) < TAP_TOLERANCE_PX;
    }

    private boolean isSpeedButtonAt(float rawX, float rawY) {
        View touched = findTouchedView(getWindow().getDecorView(), rawX, rawY);

        while (touched != null && touched != getWindow().getDecorView()) {
            if (touched.getId() == R.id.action_video_speed) {
                return true;
            }

            Object parent = touched.getParent();
            touched = parent instanceof View ? (View) parent : null;
        }

        return false;
    }

    private View findTouchedView(View view, float rawX, float rawY) {
        if (!view.isShown()) {
            return null;
        }

        Rect rect = new Rect();

        if (!view.getGlobalVisibleRect(rect) || !rect.contains((int) rawX, (int) rawY)) {
            return null;
        }

        if (view instanceof ViewGroup) {
            for (int i = ((ViewGroup) view).getChildCount() - 1; i >= 0; i--) {
                View found = findTouchedView(((ViewGroup) view).getChildAt(i), rawX, rawY);
                if (found != null) {
                    return found;
                }
            }
        }

        return view;
    }

    private void showSpeedList() {
        if (mPlaybackFragment == null) {
            return;
        }

        PlayerTweaksData tweaksData = PlayerTweaksData.instance(this);
        float[] speeds = tweaksData.isLongSpeedListEnabled() ? Utils.SPEED_LIST_LONG
                : tweaksData.isExtraLongSpeedListEnabled() ? Utils.SPEED_LIST_EXTRA_LONG
                : Utils.SPEED_LIST_SHORT;
        List<OptionItem> items = new ArrayList<>();

        for (float speed : speeds) {
            items.add(UiOptionItem.from(
                    String.valueOf(speed),
                    optionItem -> mPlaybackFragment.setSpeed(speed),
                    mPlaybackFragment.getSpeed() == speed));
        }

        OptionCategory category = OptionCategory.from(
                SPEED_LIST_CATEGORY_ID,
                OptionCategory.TYPE_RADIO_LIST,
                getString(R.string.video_speed),
                items);

        AppDialogPresenter dialogPresenter = AppDialogPresenter.instance(this);
        dialogPresenter.appendCategory(category);
        dialogPresenter.showDialog(getString(R.string.video_speed), this::saveSpeedPerVideo);
    }

    private void saveSpeedPerVideo() {
        Video video = PlaybackPresenter.instance(this).getVideo();

        if (video == null) {
            return;
        }

        VideoStateService.State state = VideoStateService.instance(this).getByVideoId(video.videoId);

        if (state != null && PlayerData.instance(this).isSpeedPerVideoEnabled()) {
            VideoStateService.instance(this).save(new VideoStateService.State(
                    state.video, state.positionMs, state.durationMs,
                    PlayerData.instance(this).getSpeed(video.channelId)));
        }
    }
}
