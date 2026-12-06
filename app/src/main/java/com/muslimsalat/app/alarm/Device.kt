package com.muslimsalat.app.alarm

import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.media.AudioManager
import android.os.Build
import com.muslimsalat.app.core.DeviceState
import com.muslimsalat.app.core.Ringer

object Device {
    /** Whether Android lets the app ring at the exact minute ("Alarms & reminders"). */
    fun exactAlarms(context: Context) =
        Build.VERSION.SDK_INT < 31 || context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

    /** An alarm-stream adhan would sound even on a silent phone, so the app has to ask. */
    fun state(context: Context): DeviceState {
        val audio = context.getSystemService(AudioManager::class.java)
        val filter = context.getSystemService(NotificationManager::class.java).currentInterruptionFilter
        return DeviceState(
            exactAlarms = exactAlarms(context),
            ringer = when (audio.ringerMode) {
                AudioManager.RINGER_MODE_SILENT -> Ringer.SILENT
                AudioManager.RINGER_MODE_VIBRATE -> Ringer.VIBRATE
                else -> Ringer.NORMAL
            },
            doNotDisturb = filter != NotificationManager.INTERRUPTION_FILTER_ALL &&
                filter != NotificationManager.INTERRUPTION_FILTER_UNKNOWN,
            inCall = audio.mode != AudioManager.MODE_NORMAL,
        )
    }
}
