package com.liskovsoft.smartyoutubetv2.mobile;

import android.content.ContentValues;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;

import com.liskovsoft.sharedutils.locale.LocaleUpdater;
import com.liskovsoft.smartyoutubetv2.common.app.views.AppDialogView;
import com.liskovsoft.smartyoutubetv2.common.app.views.BrowseView;
import com.liskovsoft.smartyoutubetv2.common.app.views.ChannelUploadsView;
import com.liskovsoft.smartyoutubetv2.common.app.views.ChannelView;
import com.liskovsoft.smartyoutubetv2.common.app.views.PlaybackView;
import com.liskovsoft.smartyoutubetv2.common.app.views.SearchView;
import com.liskovsoft.smartyoutubetv2.common.app.views.ViewManager;
import com.liskovsoft.smartyoutubetv2.common.app.views.WebBrowserView;
import com.liskovsoft.smartyoutubetv2.common.misc.PhoneMode;
import com.liskovsoft.smartyoutubetv2.common.prefs.AccountsData;
import com.liskovsoft.smartyoutubetv2.common.prefs.RemoteControlData;
import com.liskovsoft.smartyoutubetv2.mobile.browse.MobileBrowseActivity;
import com.liskovsoft.smartyoutubetv2.mobile.dialogs.MobileAppDialogActivity;
import com.liskovsoft.smartyoutubetv2.mobile.playback.MobilePlaybackActivity;
import com.liskovsoft.smartyoutubetv2.tv.ui.channel.ChannelActivity;
import com.liskovsoft.smartyoutubetv2.tv.ui.channeluploads.ChannelUploadsActivity;
import com.liskovsoft.smartyoutubetv2.tv.ui.main.MainApplication;
import com.liskovsoft.smartyoutubetv2.tv.ui.search.tags.SearchTagsActivity;
import com.liskovsoft.smartyoutubetv2.tv.ui.webbrowser.WebBrowserActivity;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Mobile application entry point.
 * <p>
 * Reuses the common initialization performed by {@link MainApplication} (which also loads
 * the persisted accounts for the original flow), re-points the ViewManager at the phone
 * screens (original splash initializes the app; browse/sign-in render with phone layouts;
 * playback returns to the phone browse screen), forces the Simplified Chinese locale via
 * the shared locale preference (applied by the original activities themselves), disables
 * the TV "finish app on cast disconnect" behavior, and installs crash logging to a text
 * file the user can retrieve from the phone.
 * <p>
 * NOTE: never wrap the Application base context here. The system casts the application
 * context to ContextImpl when instantiating manifest broadcast receivers, so a wrapped
 * context crashes the process whenever such a receiver fires.
 */
public class MobileApplication extends MainApplication {
    private static final String CRASH_LOG_FILE = "smarttube-crash-log.txt";

    @Override
    public void onCreate() {
        PhoneMode.setEnabled(true);

        super.onCreate();

        forceChineseLocale();

        // The TV flow can move the whole task to the background when a cast/remote
        // connection drops. On a phone that reads as the app randomly minimizing
        // itself, so keep that behavior off in the mobile flavor.
        RemoteControlData.instance(this).enableFinishOnDisconnect(false);

        // Remember the last selected account instead of asking on every launch
        // (the account can still be switched manually from the original settings).
        AccountsData.instance(this).selectAccountOnBoot(false);

        installCrashLogging();

        ViewManager viewManager = ViewManager.instance(this);

        viewManager.setRoot(MobileBrowseActivity.class);
        viewManager.register(BrowseView.class, MobileBrowseActivity.class);
        viewManager.register(PlaybackView.class, MobilePlaybackActivity.class, MobileBrowseActivity.class);
        // SignInView intentionally keeps the original registration from
        // MainApplication: sign-in (including the 本机登录 action on the original
        // sign-in page) runs through the existing flow unchanged.
        viewManager.register(SearchView.class, SearchTagsActivity.class, MobileBrowseActivity.class);
        viewManager.register(ChannelView.class, ChannelActivity.class, MobileBrowseActivity.class);
        viewManager.register(ChannelUploadsView.class, ChannelUploadsActivity.class, MobileBrowseActivity.class);
        viewManager.register(AppDialogView.class, MobileAppDialogActivity.class, MobileBrowseActivity.class);
        viewManager.register(WebBrowserView.class, WebBrowserActivity.class, MobileBrowseActivity.class);
    }

    /**
     * Forces Simplified Chinese through the shared locale preference. The original
     * activities apply the saved locale to their own base context, so the application
     * context itself stays a plain ContextImpl (required by broadcast receivers).
     */
    private void forceChineseLocale() {
        LocaleUpdater updater = new LocaleUpdater(this);
        updater.setPreferredLanguage("zh");
        updater.setPreferredCountry("CN");
        LocaleUpdater.clearCache();
    }

    /**
     * Appends every uncaught exception (with timestamp and thread) to
     * {@code Android/data/org.smarttube.beta/files/smarttube-crash-log.txt} and also
     * copies it to {@code Download/SmartTube/} via MediaStore so it is easy to find
     * in the file manager / Downloads. A startup marker is appended on each process
     * start, so repeated markers without a stack trace indicate the process is being
     * killed instead of crashing.
     */
    private void installCrashLogging() {
        appendToCrashLog("===== process started " + now() + " =====\n");

        Thread.UncaughtExceptionHandler previous = Thread.getDefaultUncaughtExceptionHandler();

        Thread.setDefaultUncaughtExceptionHandler((thread, throwable) -> {
            String report = buildCrashReport(thread, throwable);

            try {
                appendToCrashLog(report);
            } catch (Throwable ignored) {
            }

            try {
                copyToDownloads(report);
            } catch (Throwable ignored) {
            }

            if (previous != null) {
                previous.uncaughtException(thread, throwable);
            }
        });
    }

    private String buildCrashReport(Thread thread, Throwable throwable) {
        StringWriter writer = new StringWriter();
        writer.append("===== crash ").append(now()).append(" =====\n");
        writer.append("Thread: ").append(thread.getName()).append("\n");
        throwable.printStackTrace(new PrintWriter(writer));
        writer.append("\n");

        return writer.toString();
    }

    private void appendToCrashLog(String text) {
        try {
            File dir = getExternalFilesDir(null);
            if (dir == null) {
                return;
            }

            File file = new File(dir, CRASH_LOG_FILE);

            try (FileOutputStream out = new FileOutputStream(file, true)) {
                out.write(text.getBytes(StandardCharsets.UTF_8));
            }
        } catch (Throwable ignored) {
        }
    }

    private void copyToDownloads(String text) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            return;
        }

        ContentValues values = new ContentValues();
        values.put(MediaStore.Downloads.DISPLAY_NAME, "smarttube-crash-" + timestampForFile() + ".txt");
        values.put(MediaStore.Downloads.MIME_TYPE, "text/plain");
        values.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/SmartTube");

        Uri uri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
        if (uri == null) {
            return;
        }

        try (OutputStream out = getContentResolver().openOutputStream(uri, "w")) {
            if (out != null) {
                out.write(text.getBytes(StandardCharsets.UTF_8));
            }
        } catch (Throwable ignored) {
        }

        values.clear();
        values.put(MediaStore.Downloads.IS_PENDING, 0);
        getContentResolver().update(uri, values, null, null);
    }

    private String now() {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(new Date());
    }

    private String timestampForFile() {
        return new SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.US).format(new Date());
    }
}
