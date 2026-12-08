package com.muslimsalat.app.alarm

import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.muslimsalat.app.Config
import com.muslimsalat.app.app
import com.muslimsalat.app.core.AlarmEvent
import com.muslimsalat.app.core.EventKind
import com.muslimsalat.app.core.Prayer
import com.muslimsalat.app.glasses.GlassesHook
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.IOException

data class Playing(val event: AlarmEvent, val startedAt: Long, val durationMs: Long) {
    fun elapsed(now: Long = SystemClock.elapsedRealtime()) = (now - startedAt).coerceIn(0, durationMs)
}

/** What the screens watch to show the Stop bar. */
object AdhanState {
    internal val playing = MutableStateFlow<Playing?>(null)
    val now: StateFlow<Playing?> = playing.asStateFlow()
}

/** Plays the whole adhan with the app closed, and stops at once on Stop, a volume key or a tap. */
class AdhanService : Service() {
    private var player: MediaPlayer? = null
    private var focus: AudioFocusRequest? = null
    private val handler = Handler(Looper.getMainLooper())
    private val finish = Runnable { end(finished = true) }
    private var listening = false

    private val keys = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val playing = AdhanState.now.value ?: return
            // Starting playback itself can announce a volume change.
            if (playing.elapsed() < 800) return
            end(finished = false)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val event = intent?.takeIf { it.action == PLAY }?.event()
        if (event == null) {
            end(finished = false)
            return START_NOT_STICKY
        }
        val state = app.repo.current
        val notifier = Notifier(this)
        release()
        try {
            ServiceCompat.startForeground(
                this, Notifier.PLAYING_ID, notifier.playing(state, event),
                if (Build.VERSION.SDK_INT >= 29) ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK else 0,
            )
        } catch (_: IllegalStateException) {
            notifier.takbir(state, event)
            stopSelf()
            return START_NOT_STICKY
        }
        notifier.cancel(Notifier.id(event))
        notifier.cancel(Notifier.SUHOOR_ID)
        if (!start(event, state.settings.adhanVolume)) {
            notifier.takbir(state, event)
            end(finished = false)
        } else {
            GlassesHook.prayerTime(this, event)
        }
        return START_NOT_STICKY
    }

    private fun start(event: AlarmEvent, volume: Float): Boolean {
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()
        val audio = getSystemService(AudioManager::class.java)
        val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            .setAudioAttributes(attributes)
            .setOnAudioFocusChangeListener({ change ->
                if (change == AudioManager.AUDIOFOCUS_LOSS || change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) end(finished = false)
            }, handler)
            .build()
        focus = request
        // Refused focus (another alarm, say) does not stop the adhan: it is the user's alarm.
        audio.requestAudioFocus(request)
        val fajr = event.prayer == Prayer.FAJR
        val sound = if (fajr) Config.ADHAN_FAJR else Config.ADHAN
        val startMs = if (fajr) Config.ADHAN_FAJR_START_MS else Config.ADHAN_START_MS
        val endMs = if (fajr) Config.ADHAN_FAJR_END_MS else Config.ADHAN_END_MS
        return try {
            val p = MediaPlayer()
            player = p
            p.setAudioAttributes(attributes)
            resources.openRawResourceFd(sound).use { p.setDataSource(it.fileDescriptor, it.startOffset, it.length) }
            p.setVolume(volume, volume)
            p.setWakeMode(this, PowerManager.PARTIAL_WAKE_LOCK)
            p.setOnCompletionListener { end(finished = true) }
            p.setOnErrorListener { _, _, _ ->
                end(finished = false)
                true
            }
            p.prepare()
            // Past the silence at the start of the recording.
            p.seekTo(startMs.toInt())
            p.start()
            val duration = endMs - startMs
            AdhanState.playing.value = Playing(event, SystemClock.elapsedRealtime(), duration)
            handler.postDelayed(finish, duration)
            ContextCompat.registerReceiver(
                this, keys,
                IntentFilter().apply {
                    addAction(VOLUME_CHANGED)
                    addAction(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
                },
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
            listening = true
            true
        } catch (_: IOException) {
            false
        } catch (_: IllegalStateException) {
            false
        }
    }

    private fun release() {
        handler.removeCallbacks(finish)
        if (listening) {
            unregisterReceiver(keys)
            listening = false
        }
        player?.let {
            runCatching { it.stop() }
            it.release()
        }
        player = null
        focus?.let { getSystemService(AudioManager::class.java).abandonAudioFocusRequest(it) }
        focus = null
        AdhanState.playing.value = null
    }

    private fun end(finished: Boolean) {
        val event = AdhanState.now.value?.event
        release()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        if (finished && event != null && event.kind != EventKind.TEST) Notifier(this).played(app.repo.current, event)
        stopSelf()
    }

    override fun onDestroy() {
        release()
        super.onDestroy()
    }

    companion object {
        private const val PLAY = "com.muslimsalat.app.PLAY"
        private const val STOP = "com.muslimsalat.app.STOP"
        private const val VOLUME_CHANGED = "android.media.VOLUME_CHANGED_ACTION"

        /** [byHand]: the user asked for it now, so quiet modes were already overruled. */
        fun play(context: Context, event: AlarmEvent, byHand: Boolean): Intent =
            Intent(context, AdhanService::class.java)
                .setAction(PLAY)
                .setData(android.net.Uri.parse("ms://play/${event.id}/$byHand"))
                .putEvent(event)

        fun stop(context: Context): Intent = Intent(context, AdhanService::class.java).setAction(STOP)

        /** Safe to call at any time, including when nothing plays. */
        fun stopNow(context: Context) {
            if (AdhanState.now.value != null) context.startService(stop(context))
        }
    }
}
