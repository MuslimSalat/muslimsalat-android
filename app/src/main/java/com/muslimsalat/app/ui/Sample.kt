package com.muslimsalat.app.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import com.muslimsalat.app.R
import com.muslimsalat.app.core.AlertMode

/** "Hear a sample": the opening takbir, the chime or the buzz. */
object Sample {
    private var player: MediaPlayer? = null

    fun play(context: Context, mode: AlertMode, volume: Float) {
        stop()
        val sound = when (mode) {
            AlertMode.ADHAN -> R.raw.adhan_short
            AlertMode.CHIME -> R.raw.chime
            AlertMode.VIBRATE -> {
                val vibrator = context.getSystemService(Vibrator::class.java)
                if (Build.VERSION.SDK_INT >= 26) vibrator?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 400, 200, 400), -1))
                return
            }
            else -> return
        }
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()
        player = runCatching {
            MediaPlayer().apply {
                setAudioAttributes(attributes)
                context.resources.openRawResourceFd(sound).use { setDataSource(it.fileDescriptor, it.startOffset, it.length) }
                if (mode == AlertMode.ADHAN) setVolume(volume, volume)
                setOnCompletionListener { Sample.stop() }
                prepare()
                start()
            }
        }.getOrNull()
    }

    fun stop() {
        player?.release()
        player = null
    }
}
