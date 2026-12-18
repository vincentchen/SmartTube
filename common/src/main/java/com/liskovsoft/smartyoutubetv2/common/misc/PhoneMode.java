package com.liskovsoft.smartyoutubetv2.common.misc;

/**
 * Runtime flag set by the phone build ({@code MobileApplication}) so shared code can
 * adapt a few presentation choices without duplicating presenters or data loading.
 * The TV build never enables it.
 */
public final class PhoneMode {
    private static boolean sEnabled;

    private PhoneMode() {
    }

    public static void setEnabled(boolean enabled) {
        sEnabled = enabled;
    }

    public static boolean isEnabled() {
        return sEnabled;
    }
}
