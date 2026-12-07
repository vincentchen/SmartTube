package com.liskovsoft.smartyoutubetv2.mobile;

import android.content.Context;

import com.liskovsoft.sharedutils.locale.LocaleContextWrapperAlt;
import com.liskovsoft.smartyoutubetv2.common.app.views.AppDialogView;
import com.liskovsoft.smartyoutubetv2.common.app.views.BrowseView;
import com.liskovsoft.smartyoutubetv2.common.app.views.ChannelUploadsView;
import com.liskovsoft.smartyoutubetv2.common.app.views.ChannelView;
import com.liskovsoft.smartyoutubetv2.common.app.views.PlaybackView;
import com.liskovsoft.smartyoutubetv2.common.app.views.SearchView;
import com.liskovsoft.smartyoutubetv2.common.app.views.SignInView;
import com.liskovsoft.smartyoutubetv2.common.app.views.ViewManager;
import com.liskovsoft.smartyoutubetv2.common.app.views.WebBrowserView;
import com.liskovsoft.smartyoutubetv2.common.prefs.RemoteControlData;
import com.liskovsoft.smartyoutubetv2.tv.ui.channel.ChannelActivity;
import com.liskovsoft.smartyoutubetv2.tv.ui.channeluploads.ChannelUploadsActivity;
import com.liskovsoft.smartyoutubetv2.tv.ui.dialogs.AppDialogActivity;
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.PlaybackActivity;
import com.liskovsoft.smartyoutubetv2.tv.ui.main.MainApplication;
import com.liskovsoft.smartyoutubetv2.tv.ui.search.tags.SearchTagsActivity;
import com.liskovsoft.smartyoutubetv2.tv.ui.webbrowser.WebBrowserActivity;

/**
 * Mobile application entry point.
 * <p>
 * Reuses the common initialization performed by {@link MainApplication} (which also loads
 * the persisted accounts for the original flow), forces the Simplified Chinese locale, and
 * re-points the ViewManager at the phone screens: the original splash still initializes
 * the app, browse and sign-in render with phone layouts, and playback returns to the
 * phone browse screen instead of the TV one.
 */
public class MobileApplication extends MainApplication {
    private static final String DEFAULT_LANGUAGE = "zh";

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(LocaleContextWrapperAlt.wrap(base, DEFAULT_LANGUAGE));
    }

    @Override
    public void onCreate() {
        super.onCreate();

        // The TV flow can move the whole task to the background when a cast/remote
        // connection drops. On a phone that reads as the app randomly minimizing
        // itself, so keep that behavior off in the mobile flavor.
        RemoteControlData.instance(this).enableFinishOnDisconnect(false);

        ViewManager viewManager = ViewManager.instance(this);

        viewManager.setRoot(MobileBrowseActivity.class);
        viewManager.register(BrowseView.class, MobileBrowseActivity.class);
        viewManager.register(PlaybackView.class, PlaybackActivity.class, MobileBrowseActivity.class);
        viewManager.register(SignInView.class, MobileSignInActivity.class, MobileBrowseActivity.class);
        viewManager.register(SearchView.class, SearchTagsActivity.class, MobileBrowseActivity.class);
        viewManager.register(ChannelView.class, ChannelActivity.class, MobileBrowseActivity.class);
        viewManager.register(ChannelUploadsView.class, ChannelUploadsActivity.class, MobileBrowseActivity.class);
        viewManager.register(AppDialogView.class, AppDialogActivity.class, MobileBrowseActivity.class);
        viewManager.register(WebBrowserView.class, WebBrowserActivity.class, MobileBrowseActivity.class);
    }
}
