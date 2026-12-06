package com.liskovsoft.smartyoutubetv2.mobile;

import android.app.Application;
import android.content.res.Configuration;
import android.os.Build;
import androidx.annotation.Keep;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.SearchPresenter;
import com.liskovsoft.smartyoutubetv2.common.misc.GlobalKeyTranslator;
import com.liskovsoft.smartyoutubetv2.common.misc.MotherActivity;
import com.liskovsoft.sharedutils.locale.LocaleContextWrapperAlt;

/**
 * Mobile application class that initializes common components and sets Chinese locale.
 */
public class MobileApplication extends com.liskovsoft.smartyoutubetv2.tv.ui.main.MainApplication {

    @Override
    public void onCreate() {
        super.onCreate();
        // Set Chinese locale as default
        setChineseLocale(this);
    }
    
    @SuppressWarnings("unused")
    @Keep
    public static void setChineseLocale(Application application) {
        // Set Chinese (Simplified) as the default locale
        String language = "zh"; // Chinese
        LocaleContextWrapperAlt.wrap(application, language);
    }
    
    @Override
    protected void attachBaseContext(MotherActivity newBase) {
        // Apply Chinese locale to base context
        super.attachBaseContext(LocaleContextWrapperAlt.wrap(newBase, "zh"));
    }
}