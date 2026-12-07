package com.liskovsoft.smartyoutubetv2.mobile;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

/**
 * Launcher entry point of the mobile build.
 * <p>
 * This is the same SmartTube app (same applicationId as the TV beta build), just with a
 * phone-sized UI. Instead of a separate welcome screen, it forwards straight to the phone
 * browse screen; the account / local sign-in entry point lives in that screen's header,
 * mirroring the account page of the original UI.
 */
public class MobileMainActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        startActivity(new Intent(this, MobileBrowseActivity.class));
        finish();
    }
}
