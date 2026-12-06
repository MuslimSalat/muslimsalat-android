package com.muslimsalat.app.alarm

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.muslimsalat.app.app

/** The alarms the app set for itself. */
class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.app
        when (intent.action) {
            FIRE -> {
                intent.event()?.let { Alerts(app).fire(it, app.repo.current) }
                app.changed()
            }
            BOUNDARY -> app.changed()
            DISMISS -> Notifier(app).cancel(intent.data?.lastPathSegment?.toIntOrNull() ?: return)
        }
    }

    companion object {
        const val FIRE = "com.muslimsalat.app.FIRE"
        const val BOUNDARY = "com.muslimsalat.app.BOUNDARY"
        const val DISMISS = "com.muslimsalat.app.DISMISS"
    }
}

/**
 * Alarms are forgotten at a restart and wrong after a clock change. This only puts them
 * back; it never starts the adhan service (Android forbids that from a restart).
 */
class SystemReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in ACTIONS) return
        val app = context.app
        app.changed()
        val state = app.repo.current
        if (intent.action == Intent.ACTION_TIMEZONE_CHANGED && state.settings.setupDone && state.settings.automaticLocation) {
            // There is no background location: only the open app can see where the user now is.
            Notifier(app).timeZoneChanged()
        }
        RefreshWorker.soon(app)
    }

    private companion object {
        val ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED,
        )
    }
}
