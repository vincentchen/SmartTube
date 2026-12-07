package com.liskovsoft.smartyoutubetv2.mobile;

import android.content.Context;

import com.liskovsoft.sharedutils.locale.LocaleContextWrapperAlt;
import com.liskovsoft.smartyoutubetv2.tv.ui.main.MainApplication;

/**
 * Mobile application entry point.
 * <p>
 * Reuses the common initialization performed by {@link MainApplication} and forces the
 * Simplified Chinese locale, so the mobile build always runs in Chinese regardless of the
 * device language.
 */
public class MobileApplication extends MainApplication {
    private static final String DEFAULT_LANGUAGE = "zh";

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(LocaleContextWrapperAlt.wrap(base, DEFAULT_LANGUAGE));
    }
}
