package com.liskovsoft.smartyoutubetv2.mobile;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.youtubeapi.service.YouTubeServiceManager;

/**
 * Launcher activity of the mobile build. It shows a small welcome screen with the current
 * sign-in state, a local (on-device) sign-in entry point and the phone-friendly browse screen.
 */
public class MobileMainActivity extends AppCompatActivity {
    private TextView mAccountStatus;
    private View mSignInButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_mobile_main);

        mAccountStatus = findViewById(R.id.accountStatus);
        mSignInButton = findViewById(R.id.btnSignIn);
        View browseButton = findViewById(R.id.btnBrowse);

        if (browseButton != null) {
            browseButton.setOnClickListener(v ->
                    startActivity(new Intent(this, MobileBrowseActivity.class)));
        }

        if (mSignInButton != null) {
            mSignInButton.setOnClickListener(v ->
                    startActivity(new Intent(this, MobileSignInActivity.class)));
        }
    }

    @Override
    protected void onResume() {
        super.onResume();

        boolean signed = YouTubeServiceManager.instance().getSignInService().isSigned();

        if (mAccountStatus != null) {
            mAccountStatus.setText(signed
                    ? R.string.mobile_account_signed_in
                    : R.string.mobile_account_not_signed_in);
        }

        if (mSignInButton != null) {
            mSignInButton.setVisibility(signed ? View.GONE : View.VISIBLE);
        }
    }
}
