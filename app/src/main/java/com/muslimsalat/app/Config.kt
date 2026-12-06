package com.muslimsalat.app

object Config {
    /**
     * This app's own key, so the admin usage pages count it apart (SPEC section 2).
     * It identifies the app; if it is rotated, change migration 000042 together with it.
     */
    const val API_KEY = "ms_android_a865c673cb45a11f31b2a9e2e5e129c9"
    const val API_BASE = BuildConfig.API_BASE
    const val APPS_URL = BuildConfig.APPS_URL
    const val PLATFORM = "android"

    const val WEBSITE = "https://muslimsalat.com/"

    /** In-app purchase tips (SPEC section 8). They unlock nothing. */
    const val SUPPORT_ENABLED = BuildConfig.SUPPORT_ENABLED
    val TIP_PRODUCTS = listOf("tip3" to "$2.99", "tip10" to "$9.99", "tip25" to "$24.99", "tip50" to "$49.99")
        .map { (suffix, label) -> "com.muslimsalat.app.$suffix" to label }

    val ADHAN = R.raw.adhan

    /** The Fajr recording (with "as-salatu khayrun min an-nawm"), played for Fajr only. Already trimmed: no leading silence. */
    val ADHAN_FAJR = R.raw.adhan_fajr

    /** adhan.mp3 begins with almost nine seconds of silence and ends in silence. */
    const val ADHAN_START_MS = 8_800L
    const val ADHAN_END_MS = 211_800L

    /** adhan_fajr.mp3 is 242.3 s, trimmed, with its own fade-out. */
    const val ADHAN_FAJR_START_MS = 0L
    const val ADHAN_FAJR_END_MS = 242_300L
}
