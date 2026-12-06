package com.muslimsalat.app.alarm

import android.content.Context
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import com.muslimsalat.app.core.AdhanAction
import com.muslimsalat.app.core.AlarmEvent
import com.muslimsalat.app.core.AlertDecision
import com.muslimsalat.app.core.AlertMode
import com.muslimsalat.app.core.EventKind
import com.muslimsalat.app.data.AppState
import java.time.Duration
import java.time.Instant

/** What happens at the moment an alarm goes off. */
class Alerts(private val context: Context) {
    private val prefs = context.getSharedPreferences("fired", Context.MODE_PRIVATE)
    private val notifier = Notifier(context)

    fun fire(event: AlarmEvent, state: AppState, now: Instant = Instant.now()) {
        // An adhan long after its time would mislead (the device was off, or its clock moved).
        if (Duration.between(event.at, now) > LATE) return
        if (event.kind != EventKind.TEST && !firstTime(event.id, now)) return
        when (event.kind) {
            EventKind.REMINDER -> notifier.reminder(state, event)
            EventKind.SUHOOR -> notifier.suhoor(state, event)
            EventKind.IMSAK -> notifier.imsak(state, event)
            EventKind.PRAYER, EventKind.TEST -> when (event.mode) {
                AlertMode.ADHAN -> adhan(event, state)
                AlertMode.OFF -> Unit
                else -> notifier.prayer(state, event)
            }
        }
    }

    private fun adhan(event: AlarmEvent, state: AppState) {
        when (val action = AlertDecision.adhan(Device.state(context), state.settings.breakThrough)) {
            AdhanAction.Play -> try {
                ContextCompat.startForegroundService(context, AdhanService.play(context, event, byHand = false))
            } catch (_: IllegalStateException) {
                // Android refused to start the service from the background.
                notifier.takbir(state, event)
            }
            AdhanAction.ShortTakbir -> notifier.takbir(state, event)
            is AdhanAction.Quiet -> notifier.quiet(state, event, action.reason)
        }
    }

    /** The same prayer never sounds twice, however alarms are rebuilt around it. */
    private fun firstTime(id: String, now: Instant): Boolean {
        val last = prefs.getLong(id, 0)
        if (now.toEpochMilli() - last < REPEAT.toMillis()) return false
        prefs.edit {
            prefs.all.filter { now.toEpochMilli() - (it.value as? Long ?: 0) > Duration.ofDays(3).toMillis() }
                .keys.forEach { remove(it) }
            putLong(id, now.toEpochMilli())
        }
        return true
    }

    companion object {
        val LATE: Duration = Duration.ofMinutes(15)
        private val REPEAT: Duration = Duration.ofHours(1)
    }
}
