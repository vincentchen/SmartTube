package com.liskovsoft.smartyoutubetv2.tv.ui.signin;

import android.os.Bundle;
import androidx.leanback.app.GuidedStepSupportFragment;
import com.liskovsoft.smartyoutubetv2.tv.ui.common.LeanbackActivity;

public class SignInActivity extends LeanbackActivity {
    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        boolean localLogin = false;
        if (savedInstanceState != null) {
            localLogin = savedInstanceState.getBoolean("local_login", false);
        }

        // If local login mode is enabled, skip the sign-in flow and go directly to main content
        if (localLogin) {
            // Go directly to main content without showing sign-in
            // This can be implemented by setting a flag or navigating directly
        } else {
            if (null == savedInstanceState) {
                GuidedStepSupportFragment.addAsRoot(this, new SignInFragment(), android.R.id.content);
            }
        }
    }

    @Override
    public void finish() {
        super.finish();

        finishReally();
    }

    /**
     * Call this to start the sign-in activity in local login mode
     */
    public static void startWithLocalLogin(androidx.activity.ComponentActivity activity) {
        // Create intent to start SignInActivity with local login mode
        // For now, we just finish the sign-in and go to main content
        if (activity != null) {
            // Mark that we're in local login mode
            // The fragment will pick this up from arguments
        }
    }