package com.muslimsalat.app.alarm

import android.Manifest
import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.muslimsalat.app.R
import com.muslimsalat.app.core.AlarmEvent
import com.muslimsalat.app.core.AlertMode
import com.muslimsalat.app.core.EventKind
import com.muslimsalat.app.core.Prayer
import com.muslimsalat.app.core.QuietReason
import com.muslimsalat.app.core.Today
import com.muslimsalat.app.data.AppState
import com.muslimsalat.app.ui.AdhanActivity
import com.muslimsalat.app.ui.MainActivity
import com.muslimsalat.app.ui.Words
import java.time.Instant
import kotlin.math.roundToInt

/** Every notification the app shows, worded as in the approved design. */
class Notifier(private val context: Context) {
    private val manager = NotificationManagerCompat.from(context)

    fun allowed() = Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun show(id: Int, notification: Notification) {
        if (!allowed()) return
        try {
            manager.notify(id, notification)
        } catch (_: SecurityException) {
            // The permission was taken away between the check and now.
        }
    }

    fun cancel(id: Int) = manager.cancel(id)

    private fun builder(channel: String) = NotificationCompat.Builder(context, channel)
        .setSmallIcon(R.drawable.ic_notification)
        .setColor(ContextCompat.getColor(context, R.color.gold))
        .setAutoCancel(true)
        .setContentIntent(open(MainActivity.TAB_TODAY))

    private fun open(tab: String): PendingIntent = PendingIntent.getActivity(
        context, 0,
        Intent(context, MainActivity::class.java)
            .setData(Uri.parse("ms://open/$tab"))
            .putExtra(MainActivity.EXTRA_TAB, tab)
            .putExtra(MainActivity.EXTRA_STOP, true)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
        IMMUTABLE,
    )

    private fun play(event: AlarmEvent): PendingIntent =
        PendingIntent.getForegroundService(context, 1, AdhanService.play(context, event, byHand = true), IMMUTABLE)

    private fun stop(): PendingIntent = PendingIntent.getService(context, 2, AdhanService.stop(context), IMMUTABLE)

    private fun dismiss(id: Int): PendingIntent = PendingIntent.getBroadcast(
        context, id,
        Intent(context, AlarmReceiver::class.java).setAction(AlarmReceiver.DISMISS).setData(Uri.parse("ms://dismiss/$id")),
        IMMUTABLE,
    )

    private fun city(state: AppState) = state.data?.meta?.city.orEmpty()

    private fun clock(state: AppState, at: Instant) =
        Words.time(context, state.settings, at, state.data?.meta?.zone ?: java.time.ZoneId.systemDefault())

    private fun title(state: AppState, event: AlarmEvent) = context.getString(
        R.string.title_prayer_at,
        Words.prayer(context, event.prayer, event.jumuah, event.iftar),
        clock(state, event.at),
    )

    /** The notification of the service that plays the adhan, with its Stop button. */
    fun playing(state: AppState, event: AlarmEvent): Notification {
        val ramadanFajr = event.prayer == Prayer.FAJR && state.data?.let {
            com.muslimsalat.app.core.Ramadan.day(it, event.date, state.settings.hijriAdjust)
        } != null
        val text = when {
            event.kind == EventKind.TEST -> context.getString(R.string.adhan_test)
            ramadanFajr -> context.getString(R.string.adhan_playing_suhoor_ended)
            else -> context.getString(R.string.adhan_playing_in, city(state))
        }
        val full = PendingIntent.getActivity(
            context, 3,
            Intent(context, AdhanActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            IMMUTABLE,
        )
        return builder(Channels.ADHAN)
            .setContentTitle(title(state, event))
            .setContentText(text)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setFullScreenIntent(full, true)
            .setDeleteIntent(stop())
            .addAction(0, context.getString(R.string.action_stop), stop())
            .addAction(0, context.getString(R.string.action_qibla), open(MainActivity.TAB_QIBLA))
            .build()
    }

    /** What stays behind once the adhan has finished. */
    fun played(state: AppState, event: AlarmEvent) = show(
        id(event),
        builder(Channels.SILENT)
            .setContentTitle(title(state, event))
            .setContentText(context.getString(R.string.time_for_prayer, city(state)))
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build(),
    )

    /** A prayer (or sunrise) that is set to chime, vibrate or appear silently. */
    fun prayer(state: AppState, event: AlarmEvent) {
        val channel = when (event.mode) {
            AlertMode.CHIME -> Channels.CHIME
            AlertMode.VIBRATE -> Channels.VIBRATE
            else -> Channels.SILENT
        }
        val text = if (event.prayer == Prayer.SUNRISE) {
            context.getString(R.string.sunrise_notice, city(state))
        } else {
            context.getString(R.string.time_for_prayer, city(state))
        }
        show(
            id(event),
            builder(channel).setContentTitle(title(state, event)).setContentText(text)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .build(),
        )
    }

    /** The adhan was due but the device asked for quiet. */
    fun quiet(state: AppState, event: AlarmEvent, reason: QuietReason) {
        val text = when (reason) {
            QuietReason.DO_NOT_DISTURB -> R.string.not_played_dnd
            QuietReason.SILENT -> R.string.not_played_silent
            QuietReason.VIBRATE -> R.string.not_played_vibrate
            QuietReason.CALL -> R.string.not_played_call
        }
        show(
            id(event),
            builder(if (reason == QuietReason.VIBRATE) Channels.VIBRATE else Channels.SILENT)
                .setContentTitle(title(state, event))
                .setContentText(context.getString(text))
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .addAction(0, context.getString(R.string.action_play_now), play(event))
                .build(),
        )
    }

    /** Without "Alarms & reminders" the full adhan cannot start by itself. */
    fun takbir(state: AppState, event: AlarmEvent) {
        val builder = builder(Channels.TAKBIR)
            .setContentTitle(title(state, event))
            .setContentText(context.getString(R.string.takbir_only))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(play(event))
            .addAction(0, context.getString(R.string.action_play_adhan), play(event))
        if (Build.VERSION.SDK_INT >= 31) {
            val allow = PendingIntent.getActivity(
                context, 4,
                Intent(ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}")),
                IMMUTABLE,
            )
            builder.addAction(0, context.getString(R.string.action_allow_exact), allow)
        }
        show(id(event), builder.build())
    }

    fun reminder(state: AppState, event: AlarmEvent) {
        val prayer = Words.prayer(context, event.prayer, event.jumuah, event.iftar)
        val at = event.at.plusSeconds(event.minutesBefore * 60L)
        show(
            REMINDER_ID,
            builder(Channels.REMINDERS)
                .setContentTitle(context.resources.getQuantityString(R.plurals.reminder_title, event.minutesBefore, prayer, event.minutesBefore))
                .setContentText(context.getString(R.string.reminder_text, clock(state, at), city(state)))
                .setTimeoutAfter(event.minutesBefore * 60_000L)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .build(),
        )
    }

    fun suhoor(state: AppState, event: AlarmEvent) {
        val data = state.data ?: return
        val day = data.days[event.date] ?: return
        val fajr = day.fajr?.let { data.instant(it) } ?: return
        val imsak = day.imsak?.takeIf { it.isBefore(day.fajr) }?.let { data.instant(it) }
        val text = if (imsak != null) {
            context.getString(R.string.suhoor_text_imsak, clock(state, imsak), clock(state, fajr))
        } else {
            context.getString(R.string.suhoor_text, clock(state, fajr))
        }
        show(
            SUHOOR_ID,
            builder(Channels.RAMADAN)
                .setContentTitle(context.resources.getQuantityString(R.plurals.suhoor_title, event.minutesBefore, event.minutesBefore))
                .setContentText(text)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .addAction(0, context.getString(R.string.action_dismiss), dismiss(SUHOOR_ID))
                .build(),
        )
    }

    fun imsak(state: AppState, event: AlarmEvent) {
        val data = state.data ?: return
        val fajr = data.instant(event.date, Prayer.FAJR) ?: return
        cancel(SUHOOR_ID)
        show(
            IMSAK_ID,
            builder(if (event.mode == AlertMode.VIBRATE) Channels.RAMADAN_VIBRATE else Channels.RAMADAN)
                .setContentTitle(context.getString(R.string.imsak_title))
                .setContentText(context.getString(R.string.imsak_text, clock(state, fajr)))
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .build(),
        )
    }

    fun timeZoneChanged() = show(
        ZONE_ID,
        builder(Channels.INFO)
            .setContentTitle(context.getString(R.string.timezone_title))
            .setContentText(context.getString(R.string.timezone_text))
            .addAction(0, context.getString(R.string.action_update), open(MainActivity.TAB_TODAY))
            .build(),
    )

    fun timesRunningOut() = show(
        STALE_ID,
        builder(Channels.INFO)
            .setContentTitle(context.getString(R.string.stale_title))
            .setContentText(context.getString(R.string.stale_text))
            .setStyle(NotificationCompat.BigTextStyle().bigText(context.getString(R.string.stale_text)))
            .setOnlyAlertOnce(true)
            .build(),
    )

    /** The optional ongoing notification with a live timer to the next prayer. */
    fun countdown(state: AppState, now: Instant = Instant.now()) {
        val data = state.data
        val view = if (state.settings.ongoingCountdown && state.settings.setupDone && data != null) {
            Today.view(data, state.settings, now)
        } else {
            null
        }
        if (view == null || data == null) {
            cancel(COUNTDOWN_ID)
            return
        }
        val next = view.next
        val after = Today.view(data, state.settings, next.at)?.next
        val text = after?.let {
            val name = Words.prayer(context, it.prayer, it.jumuah, it.iftar)
            val current = view.current
            if (current != null) {
                context.getString(
                    R.string.countdown_now_then,
                    Words.prayer(context, current.prayer, current.jumuah, current.iftar), name, clock(state, it.at),
                )
            } else {
                context.getString(R.string.countdown_then, name, clock(state, it.at))
            }
        }
        val progress = (view.progress(now) * 100).roundToInt()
        show(
            COUNTDOWN_ID,
            builder(Channels.COUNTDOWN)
                .setContentTitle(context.getString(R.string.countdown_title, Words.prayer(context, next.prayer, next.jumuah, next.iftar), clock(state, next.at)))
                .setContentText(text)
                .setWhen(next.at.toEpochMilli())
                .setUsesChronometer(true)
                .setChronometerCountDown(true)
                .setShowWhen(true)
                .setProgress(100, progress, false)
                .setOngoing(true)
                .setAutoCancel(false)
                .setOnlyAlertOnce(true)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .build(),
        )
    }

    companion object {
        const val IMMUTABLE = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        const val PLAYING_ID = 1
        private const val REMINDER_ID = 200
        const val SUHOOR_ID = 210
        private const val IMSAK_ID = 211
        private const val COUNTDOWN_ID = 300
        private const val ZONE_ID = 301
        private const val STALE_ID = 302

        /** One notification per prayer: today's replaces yesterday's. */
        fun id(event: AlarmEvent) = 100 + event.prayer.ordinal
    }
}
