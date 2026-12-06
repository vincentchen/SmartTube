package com.liskovsoft.smartyoutubetv2.mobile;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import com.liskovsoft.smartyoutubetv2.R;

/**
 * Mobile playback activity for video playback.
 * Adapted from the TV PlaybackActivity for phone-sized screens.
 */
public class MobilePlaybackActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Set layout for mobile playback
        setContentView(R.layout.activity_mobile_playback);
        // TODO: Add playback controls and ExoPlayer integration
    }
}