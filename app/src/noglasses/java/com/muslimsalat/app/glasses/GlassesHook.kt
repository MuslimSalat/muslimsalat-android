package com.muslimsalat.app.glasses

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import com.muslimsalat.app.App
import com.muslimsalat.app.core.AlarmEvent

/**
 * Store builds have no glasses features. Building with `-Pglasses` (testers only) compiles apps/meta-glasses/android/phone-app
 * in place of this file, with the same names.
 */
object GlassesHook {
    const val AVAILABLE = false

    fun start(app: App) {}
    fun launched(intent: Intent?) {}
    fun prayerTime(context: Context, event: AlarmEvent) {}

    @Composable
    fun SettingsRow(selected: Boolean, open: () -> Unit) {}

    @Composable
    fun Screen(onBack: (() -> Unit)?) {}
}
