package com.liskovsoft.smartyoutubetv2.mobile;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.liskovsoft.smartyoutubetv2.tv.R;

/**
 * Launcher activity of the mobile build. It shows a small welcome screen and opens the
 * phone-friendly browse screen.
 */
public class MobileMainActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_mobile_main);

        View browseButton = findViewById(R.id.btnBrowse);

        if (browseButton != null) {
            browseButton.setOnClickListener(v ->
                    startActivity(new Intent(this, MobileBrowseActivity.class)));
        }
    }
}
