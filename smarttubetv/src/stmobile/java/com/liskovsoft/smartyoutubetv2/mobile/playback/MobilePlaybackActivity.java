package com.liskovsoft.smartyoutubetv2.mobile.playback;

import android.os.Bundle;
import android.view.MotionEvent;

import androidx.fragment.app.Fragment;

import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.PlaybackActivity;
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.PlaybackFragment;

/**
 * Phone copy of the original playback activity.
 * <p>
 * The original activity is subclassed (not duplicated) because original code casts
 * the host activity to {@code PlaybackActivity} in several places; a standalone copy
 * crashes with ClassCastException as soon as playback resumes. The only added
 * behavior is touch handling: a tap on the video area while the control panel is
 * shown hides it (previously touch only ever showed/reset the panel timer, so the
 * panel could not be dismissed by touch). Taps on the panel itself are untouched.
 */
public class MobilePlaybackActivity extends PlaybackActivity {
    private static final long TAP_TIMEOUT_MS = 400;
    private static final float TAP_TOLERANCE_PX = 32f;

    private PlaybackFragment mPlaybackFragment;

    private float mTouchDownX;
    private float mTouchDownY;
    private long mTouchDownTime;
    private boolean mWasOverlayShownAtDown;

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
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN && mPlaybackFragment != null) {
            mTouchDownX = event.getX();
            mTouchDownY = event.getY();
            mTouchDownTime = event.getEventTime();
            mWasOverlayShownAtDown = mPlaybackFragment.isOverlayShown();
        }

        boolean handled = super.dispatchTouchEvent(event);

        if (event.getActionMasked() == MotionEvent.ACTION_UP
                && mWasOverlayShownAtDown && mPlaybackFragment != null) {
            boolean isTap = event.getEventTime() - mTouchDownTime < TAP_TIMEOUT_MS
                    && Math.abs(event.getX() - mTouchDownX) < TAP_TOLERANCE_PX
                    && Math.abs(event.getY() - mTouchDownY) < TAP_TOLERANCE_PX;
            // Only taps in the upper video area dismiss the panel. The bottom
            // panel (including the speed button and its popup list) sits lower
            // than this, and must never be closed by the tap-to-hide logic.
            boolean isVideoArea = event.getY() < getWindow().getDecorView().getHeight() * 0.35f;

            if (isTap && isVideoArea) {
                mPlaybackFragment.showControls(false);
            }

            mWasOverlayShownAtDown = false;
        }

        return handled;
    }
}
