package com.muslimsalat.app.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.edit
import com.muslimsalat.app.core.AlarmEvent
import com.muslimsalat.app.core.AlertMode
import com.muslimsalat.app.core.EventKind
import com.muslimsalat.app.core.Prayer
import com.muslimsalat.app.core.Schedule
import com.muslimsalat.app.core.TimesData
import com.muslimsalat.app.data.AppState
import com.muslimsalat.app.ui.MainActivity
import java.time.Duration
import java.time.Instant
import java.time.temporal.ChronoUnit

/**
 * Keeps the next few days of alerts in Android's alarm clock, worked out from the saved
 * times: nothing here needs the network. Rebuilt after every alert, change, boot or update.
 */
class AlarmScheduler(private val context: Context, prefsName: String = "alarms") {
    private val prefs = context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
    private val alarms = context.getSystemService(AlarmManager::class.java)

    /** Returns what was scheduled. */
    @Synchronized
    fun reschedule(state: AppState, now: Instant = Instant.now()): List<AlarmEvent> {
        val data = state.data
        val events = if (state.settings.setupDone && data != null) {
            Schedule.events(data, state.settings, now, now.plus(HORIZON))
        } else {
            emptyList()
        }
        val ids = events.map { it.id }.toSet()
        for (old in prefs.getStringSet(IDS, emptySet()).orEmpty() - ids) cancel(old)
        events.forEach(::set)
        prefs.edit { putStringSet(IDS, ids) }
        boundary(if (state.settings.setupDone) data else null, now)
        if (state.settings.setupDone && data != null && ChronoUnit.DAYS.between(data.dateAt(now), data.lastDate) <= 2) {
            Notifier(context).timesRunningOut()
        }
        return events
    }

    /** "Test the adhan": the real path, a few seconds from now. */
    @Synchronized
    fun test(prayer: Prayer, state: AppState, after: Duration = Duration.ofSeconds(10), now: Instant = Instant.now()): AlarmEvent {
        val at = now.plus(after)
        val date = state.data?.dateAt(at) ?: java.time.LocalDate.now()
        val event = AlarmEvent(at, EventKind.TEST, prayer, date, AlertMode.ADHAN)
        set(event)
        return event
    }

    private fun intent(id: String) =
        Intent(context, AlarmReceiver::class.java).setAction(AlarmReceiver.FIRE).setData(Uri.parse("ms://alarm/$id"))

    private fun set(event: AlarmEvent) {
        val fire = PendingIntent.getBroadcast(context, 0, intent(event.id).putEvent(event), Notifier.IMMUTABLE)
        val at = event.at.toEpochMilli()
        try {
            when {
                !Device.exactAlarms(context) -> alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, fire)
                event.kind == EventKind.REMINDER || event.kind == EventKind.SUHOOR ->
                    alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, fire)
                // An alarm clock is never delayed by Doze and may start the adhan service.
                else -> alarms.setAlarmClock(AlarmManager.AlarmClockInfo(at, show()), fire)
            }
        } catch (_: SecurityException) {
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, fire)
        }
    }

    private fun show() = PendingIntent.getActivity(context, 5, Intent(context, MainActivity::class.java), Notifier.IMMUTABLE)

    private fun cancel(id: String) {
        val pending = PendingIntent.getBroadcast(context, 0, intent(id), PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)
        if (pending != null) {
            alarms.cancel(pending)
            pending.cancel()
        }
    }

    /** A gentle alarm (it never wakes the device) at the next change of what widgets show. */
    private fun boundary(data: TimesData?, now: Instant) {
        val pending = PendingIntent.getBroadcast(
            context, 6, Intent(context, AlarmReceiver::class.java).setAction(AlarmReceiver.BOUNDARY), Notifier.IMMUTABLE,
        )
        if (data == null) {
            alarms.cancel(pending)
            return
        }
        val today = data.dateAt(now)
        val times = (-1L..1L).flatMap { offset -> Prayer.entries.mapNotNull { data.instant(today.plusDays(offset), it) } }
        val midnight = today.plusDays(1).atStartOfDay(data.meta.zone).toInstant()
        val next = (times + midnight).filter { it > now }.minOrNull() ?: return
        alarms.set(AlarmManager.RTC, next.toEpochMilli() + 1_000, pending)
    }

    companion object {
        val HORIZON: Duration = Duration.ofHours(72)
        private const val IDS = "ids"
    }
}
