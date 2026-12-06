package com.muslimsalat.app.ui

import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.muslimsalat.app.R
import com.muslimsalat.app.alarm.AdhanService
import com.muslimsalat.app.alarm.AdhanState
import com.muslimsalat.app.alarm.Playing
import com.muslimsalat.app.app
import com.muslimsalat.app.core.Ramadan
import com.muslimsalat.app.core.ThemeChoice
import com.muslimsalat.app.data.AppState
import kotlinx.coroutines.delay
import java.time.Duration
import kotlin.math.roundToInt

/** Over the lock screen while the adhan plays: a large Stop, and any tap or volume key stops it. */
class AdhanActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(SystemBarStyle.dark(android.graphics.Color.TRANSPARENT), SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContent {
            AppTheme(ThemeChoice.DARK) {
                val playing by AdhanState.now.collectAsStateWithLifecycle()
                val state by app.repo.state.collectAsStateWithLifecycle()
                val now = playing
                if (now == null) {
                    LaunchedEffect(Unit) { finish() }
                } else {
                    var elapsed by remember { mutableStateOf(now.elapsed()) }
                    LaunchedEffect(now) {
                        while (true) {
                            elapsed = now.elapsed()
                            delay(500)
                        }
                    }
                    AdhanFull(state, now, elapsed, ::stop)
                }
            }
        }
    }

    private fun stop() {
        AdhanService.stopNow(this)
        finish()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (keyCode in KEYS) {
            stop()
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    private companion object {
        val KEYS = setOf(
            KeyEvent.KEYCODE_VOLUME_UP, KeyEvent.KEYCODE_VOLUME_DOWN, KeyEvent.KEYCODE_VOLUME_MUTE,
            KeyEvent.KEYCODE_SPACE, KeyEvent.KEYCODE_ESCAPE, KeyEvent.KEYCODE_ENTER,
        )
    }
}

@Composable
fun AdhanFull(state: AppState, playing: Playing, elapsed: Long, stop: () -> Unit) {
    val p = DarkPalette
    val context = androidx.compose.ui.platform.LocalContext.current
    val event = playing.event
    val data = state.data
    val city = data?.meta?.city.orEmpty()
    val ramadan = data?.let { Ramadan.day(it, event.date, state.settings.hijriAdjust) }
    val kicker = if (ramadan != null) stringResource(R.string.ramadan_kicker, ramadan, city) else stringResource(R.string.adhan_kicker, city)
    val label = stringResource(R.string.stop_the_adhan)
    BoxWithConstraints(
        Modifier.fillMaxSize().background(Color(0xFF0A0F22))
            .clickable(remember { MutableInteractionSource() }, indication = null, onClickLabel = label, onClick = stop)
            .testTag("adhan-full"),
    ) {
        val tall = maxHeight
        val roomy = tall >= 700.dp
        Arch(p.goldLine, if (roomy) 380.dp else 240.dp, Modifier.align(Alignment.TopCenter).padding(top = if (roomy) 96.dp else 40.dp))
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).heightIn(min = tall - 64.dp)
                .padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Txt(kicker.uppercase(), Type.label, p.muted, align = TextAlign.Center)
                Gap(if (roomy) 140.dp else 60.dp)
                Text(
                    if (event.iftar) "حَيَّ عَلَى الصَّلَاة" else "اللهُ أَكْبَرُ",
                    color = p.gold,
                    style = TextStyle(fontFamily = Amiri, fontWeight = FontWeight.Bold, fontSize = 46.sp, textDirection = TextDirection.Rtl),
                    textAlign = TextAlign.Center,
                )
                Heading(Words.prayer(context, event.prayer, event.jumuah, event.iftar), 44, align = TextAlign.Center, color = p.ink)
                val at = Words.time(context, state.settings, event.at, data?.meta?.zone ?: java.time.ZoneId.systemDefault())
                Txt(at, Type.row, p.muted)
                qiblaPlace(state)?.let { Txt(stringResource(R.string.qibla_from_north, it.bearing.roundToInt()), Type.smallBold, p.goldText) }
            }
            Column(Modifier.widthIn(max = 420.dp).fillMaxWidth().padding(top = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Column(
                    Modifier.size(128.dp).tap(CircleShape, onClick = stop).background(p.gold, CircleShape)
                        .semantics(mergeDescendants = true) { contentDescription = label }.testTag("stop"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Glyph(Icons.stop, 34.dp, p.onGold)
                    Txt(stringResource(R.string.action_stop), Type.row.copy(fontWeight = FontWeight.Bold), p.onGold)
                }
                Txt(stringResource(R.string.tap_to_stop), Type.small, p.muted, Modifier.padding(top = 8.dp), TextAlign.Center)
                Box(Modifier.padding(top = 14.dp)) { ProgressLine(elapsed.toFloat() / playing.durationMs, height = 4.dp) }
                Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Txt(Words.countdown(Duration.ofSeconds(elapsed / 1000)), Type.tiny, p.muted)
                    Txt(Words.countdown(Duration.ofSeconds(playing.durationMs / 1000)), Type.tiny, p.muted)
                }
            }
        }
    }
}
