package com.liskovsoft.smartyoutubetv2.mobile;

import android.os.Bundle;
import android.view.Window;
import androidx.appcompat.app.AppCompatActivity;
import com.liskovsoft.smartyoutubetv2.R;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.SearchPresenter;

/**
 * Mobile main activity - the entry point for the mobile version.
 * Uses AppCompat instead of Leanback for phone-sized screens.
 */
public class MobileMainActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        // Remove title bar for full-screen experience
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        
        setContentView(R.layout.activity_mobile_main);
        
        // Initialize search presenter
        SearchPresenter.instance(this).startSearch(null);
        
        // If there's no saved instance state, show the welcome/browse fragment
        if (savedInstanceState == null) {
            // Replace with mobile browse fragment
            getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.container, MobileBrowseFragment.newInstance())
                    .commitNow();
        }
    }
}