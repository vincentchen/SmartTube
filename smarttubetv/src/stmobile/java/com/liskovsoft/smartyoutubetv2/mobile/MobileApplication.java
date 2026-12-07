package com.liskovsoft.smartyoutubetv2.mobile;

import android.content.ContentValues;
import android.content.Context;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;

import com.liskovsoft.sharedutils.locale.LocaleContextWrapperAlt;
import com.liskovsoft.smartyoutubetv2.common.prefs.RemoteControlData;
import com.liskovsoft.smartyoutubetv2.tv.ui.main.MainApplication;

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
 * The mobile flavor uses the original app flow as-is (Splash -> original browse ->
 * original playback/sign-in); only resources such as dimens are adapted for phones in
 * the stmobile source set. On top of the shared initialization this class forces the
 * Simplified Chinese locale, disables the TV "finish app on cast disconnect" behavior
 * (which looks like random minimizing on a phone), and installs crash logging that
 * writes uncaught exceptions to a text file the user can retrieve from the phone.
 */
public class MobileApplication extends MainApplication {
    private static final String DEFAULT_LANGUAGE = "zh";
    private static final String CRASH_LOG_FILE = "smarttube-crash-log.txt";

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(LocaleContextWrapperAlt.wrap(base, DEFAULT_LANGUAGE));
    }

    @Override
    public void onCreate() {
        super.onCreate();

        RemoteControlData.instance(this).enableFinishOnDisconnect(false);

        installCrashLogging();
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
