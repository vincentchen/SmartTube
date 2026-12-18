package com.liskovsoft.smartyoutubetv2.mobile.dialogs;

import android.app.Fragment;
import android.app.FragmentManager;
import android.graphics.Rect;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;

import androidx.recyclerview.widget.RecyclerView;

import com.liskovsoft.sharedutils.helpers.KeyHelpers;
import com.liskovsoft.sharedutils.mylogger.Log;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.PlaybackPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.views.PlaybackView;
import com.liskovsoft.smartyoutubetv2.common.app.views.ViewManager;
import com.liskovsoft.smartyoutubetv2.common.misc.GlobalKeyTranslator;
import com.liskovsoft.smartyoutubetv2.common.misc.MotherActivity;
import com.liskovsoft.smartyoutubetv2.common.misc.PlayerKeyTranslator;
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.dialogs.AppDialogFragment;
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.PlaybackActivity;

/**
 * Phone copy of the original AppDialogActivity.
 * <p>
 * Identical to the original except for touch handling: on a phone, tapping outside
 * the dialog's action list dismisses it, instead of requiring the back key (which is
 * what every original Leanback dialog demands). Overlay dialogs shown during playback
 * keep their original behavior.
 */
public class MobileAppDialogActivity extends MotherActivity {
    private static final String TAG = MobileAppDialogActivity.class.getSimpleName();
    private AppDialogFragment mFragment;
    private GlobalKeyTranslator mGlobalKeyTranslator;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.fragment_app_settings);
        mFragment = (AppDialogFragment) getFragmentManager().findFragmentById(R.id.app_settings_fragment);

        mGlobalKeyTranslator = new PlayerKeyTranslator(this);
        mGlobalKeyTranslator.apply();
    }

    @Override
    protected void initTheme() {
        int settingsThemeResId = MainUIData.instance(this).getColorScheme().settingsThemeResId;
        if (settingsThemeResId > 0) {
            setTheme(settingsThemeResId);
        }
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        // Touch outside the visible dialog content dismisses it (phone habit).
        // Use the topmost child dialog: a long-text popup (e.g. video info over
        // playback) has no action list, only its message text, while the list
        // of the dialog underneath still fills the screen.
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN && mFragment != null) {
            View dialogView = getTopmostDialogView();

            if (dialogView != null) {
                Rect contentRect = new Rect();

                if (findDialogContentRect(dialogView, contentRect)
                        && !contentRect.contains((int) event.getRawX(), (int) event.getRawY())) {
                    dismissTopmostDialog();
                    return true;
                }
            }
        }

        return super.dispatchTouchEvent(event);
    }

    private View getTopmostDialogView() {
        View topView = mFragment.getView();
        FragmentManager fragmentManager = mFragment.getChildFragmentManager();

        if (fragmentManager != null) {
            java.util.List<Fragment> fragments = fragmentManager.getFragments();
            for (int i = fragments.size() - 1; i >= 0; i--) {
                Fragment fragment = fragments.get(i);
                if (fragment != null && fragment.isVisible() && fragment.getView() != null) {
                    topView = fragment.getView();
                    break;
                }
            }
        }

        return topView;
    }

    private boolean findDialogContentRect(View root, Rect outRect) {
        View message = root.findViewById(android.R.id.message);
        if (message != null && message.getVisibility() == View.VISIBLE
                && message.getGlobalVisibleRect(outRect)) {
            return true;
        }

        RecyclerView actionsView = findFirstRecyclerView(root);
        return actionsView != null && actionsView.getVisibility() == View.VISIBLE
                && actionsView.getGlobalVisibleRect(outRect);
    }

    private void dismissTopmostDialog() {
        if (mFragment.canGoBack()) {
            mFragment.goBack();
        } else {
            finish();
        }
    }

    private RecyclerView findFirstRecyclerView(View view) {
        if (view instanceof RecyclerView) {
            return (RecyclerView) view;
        }

        if (view instanceof ViewGroup) {
            for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) {
                RecyclerView found = findFirstRecyclerView(((ViewGroup) view).getChildAt(i));
                if (found != null) {
                    return found;
                }
            }
        }

        return null;
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        KeyEvent newEvent = mGlobalKeyTranslator.translate(event);
        return handleNavigation(newEvent) || super.dispatchKeyEvent(newEvent);
    }

    private boolean handleNavigation(KeyEvent event) {
        if (event == null) {
            return false;
        }

        // Toggle dialog
        if (!mFragment.isOverlay() && (KeyHelpers.isLeftRightKey(event.getKeyCode()) || KeyHelpers.isMenuKey(event.getKeyCode()))) {
            if (event.getAction() == KeyEvent.ACTION_DOWN) {
                finish();
            }
            return true;
        }

        // Notification dialog type. Imitate notification behavior.
        if (mFragment.isOverlay() && (KeyHelpers.isNavigationKey(event.getKeyCode()) || KeyHelpers.isMenuKey(event.getKeyCode()))) {
            if (event.getAction() == KeyEvent.ACTION_DOWN) {
                finish();
            }
            PlaybackView view = PlaybackPresenter.instance(this).getView();
            if (view instanceof androidx.fragment.app.Fragment) {
                android.app.Activity activity = ((androidx.fragment.app.Fragment) view).getActivity();
                if (activity != null) {
                    activity.dispatchKeyEvent(event);
                }
            }
            return true;
        }

        return false;
    }

    @Override
    public void finish() {
        // NOTE: Fragment's onDestroy/onDestroyView are not reliable way to catch dialog finish
        Log.d(TAG, "Dialog finish");
        if (mFragment != null) { // fragment isn't created yet (expandable = true)
            if (isBackPressed() && mFragment.canGoBack()) {
                mFragment.goBack();
                // No additional event like onResume is fired, so we should reset the state explicitly
                resetBackState();
                return;
            }

            mFragment.onFinish();
        }

        // Destroy dialog when BACK is pressed. NoHistory isn't reliable if combined with singleInstance
        finishReally();
    }

    @Override
    protected void onUserLeaveHint() {
        super.onUserLeaveHint();

        // Respect PIP mode
        if (ViewManager.instance(this).getTopView() == PlaybackView.class && PlaybackPresenter.instance(this).getContext() instanceof PlaybackActivity) {
            ((PlaybackActivity) PlaybackPresenter.instance(this).getContext()).onUserLeaveHint();
        }

        finish();
    }
}
