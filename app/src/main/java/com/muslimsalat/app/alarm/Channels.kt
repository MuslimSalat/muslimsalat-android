package com.muslimsalat.app.alarm

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.ContentResolver
import android.content.Context
import android.media.AudioAttributes
import android.net.Uri
import com.muslimsalat.app.R

/** One category per kind of alert, so each can be changed in Android's own settings. */
object Channels {
    const val ADHAN = "adhan"
    const val CHIME = "chime"
    const val VIBRATE = "vibrate"
    const val SILENT = "silent"
    const val REMINDERS = "reminders"
    const val RAMADAN = "ramadan"
    const val RAMADAN_VIBRATE = "ramadan_vibrate"
    const val COUNTDOWN = "countdown"
    const val TAKBIR = "takbir"
    const val INFO = "info"

    private val BUZZ = longArrayOf(0, 400, 200, 400)

    fun create(context: Context) {
        val chime = sound(context, R.raw.chime)
        val takbir = sound(context, R.raw.adhan_short)
        val notification = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val alarm = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        fun channel(id: String, name: Int, about: Int, importance: Int, setUp: NotificationChannel.() -> Unit) =
            NotificationChannel(id, context.getString(name), importance).apply {
                description = context.getString(about)
                setUp()
            }

        val quiet: NotificationChannel.() -> Unit = {
            setSound(null, null)
            enableVibration(false)
        }
        val ringing: NotificationChannel.() -> Unit = {
            setSound(chime, notification)
            enableVibration(true)
        }
        val buzzing: NotificationChannel.() -> Unit = {
            setSound(null, null)
            enableVibration(true)
            vibrationPattern = BUZZ
        }

        context.getSystemService(NotificationManager::class.java).createNotificationChannels(
            listOf(
                // The adhan's sound comes from the service, which Stop can silence.
                channel(ADHAN, R.string.channel_adhan, R.string.channel_adhan_about, NotificationManager.IMPORTANCE_HIGH, quiet),
                channel(CHIME, R.string.channel_chime, R.string.channel_chime_about, NotificationManager.IMPORTANCE_HIGH, ringing),
                channel(VIBRATE, R.string.channel_vibrate, R.string.channel_vibrate_about, NotificationManager.IMPORTANCE_HIGH, buzzing),
                channel(SILENT, R.string.channel_silent, R.string.channel_silent_about, NotificationManager.IMPORTANCE_LOW, quiet),
                channel(REMINDERS, R.string.channel_reminders, R.string.channel_reminders_about, NotificationManager.IMPORTANCE_DEFAULT, ringing),
                channel(RAMADAN, R.string.channel_ramadan, R.string.channel_ramadan_about, NotificationManager.IMPORTANCE_HIGH, ringing),
                channel(RAMADAN_VIBRATE, R.string.channel_ramadan_vibrate, R.string.channel_ramadan_vibrate_about, NotificationManager.IMPORTANCE_HIGH, buzzing),
                channel(COUNTDOWN, R.string.channel_countdown, R.string.channel_countdown_about, NotificationManager.IMPORTANCE_LOW, quiet),
                channel(TAKBIR, R.string.channel_takbir, R.string.channel_takbir_about, NotificationManager.IMPORTANCE_HIGH) {
                    setSound(takbir, alarm)
                    enableVibration(true)
                },
                channel(INFO, R.string.channel_info, R.string.channel_info_about, NotificationManager.IMPORTANCE_DEFAULT) {},
            ),
        )
    }

    private fun sound(context: Context, raw: Int): Uri =
        Uri.parse("${ContentResolver.SCHEME_ANDROID_RESOURCE}://${context.packageName}/raw/${context.resources.getResourceEntryName(raw)}")
}
