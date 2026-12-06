package com.muslimsalat.app.ui

import android.view.HapticFeedbackConstants
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.muslimsalat.app.R
import com.muslimsalat.app.core.Qibla
import com.muslimsalat.app.data.AppState
import com.muslimsalat.app.device.Compass
import com.muslimsalat.app.device.Reading
import kotlinx.coroutines.flow.Flow
import kotlin.math.abs
import kotlin.math.roundToInt

/** The website's astrolabe: the body turns against the heading; needle and Kaaba point to the Qibla. */
@Composable
fun Dial(size: Dp, heading: Float, bearing: Float, glow: Boolean = false) {
    val relative = bearing - heading
    val description = stringResource(R.string.dial_description)
    Box(Modifier.size(size).semantics { contentDescription = description }) {
        val halo = if (glow) Color(0xFFFFD064).copy(alpha = 0.75f) else Color(0xFF7896FF).copy(alpha = 0.2f)
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(
                Brush.radialGradient(0.55f to halo, 0.75f to halo.copy(alpha = halo.alpha * 0.6f), 1f to Color.Transparent, radius = this.size.minDimension * 0.56f),
                radius = this.size.minDimension * 0.56f,
            )
        }
        @Composable
        fun Layer(resource: Int, degrees: Float = 0f) =
            Image(painterResource(resource), null, Modifier.fillMaxSize().rotate(degrees))
        Layer(R.drawable.throne)
        Layer(R.drawable.body, -heading)
        Layer(R.drawable.rete, -heading)
        Layer(R.drawable.kaaba, relative)
        Layer(R.drawable.needle, relative)
        Layer(R.drawable.hub)
    }
}

/** The fixed mark at the top: where the device points. */
@Composable
private fun TopMark() = Canvas(Modifier.size(22.dp, 16.dp)) {
    val path = Path().apply {
        moveTo(0f, 0f)
        lineTo(size.width, 0f)
        lineTo(size.width / 2, size.height)
        close()
    }
    drawPath(path, Color(0xFFF6D37E))
}

@Composable
fun QiblaScreen(
    state: AppState,
    wide: Boolean,
    choosePlace: () -> Unit,
    hasCompass: Boolean = Compass.available(LocalContext.current),
    readings: Flow<Reading>? = null,
) {
    val p = LocalPalette.current
    val place = qiblaPlace(state)
    if (place == null) {
        Column(Modifier.fillMaxSize().padding(24.dp), Arrangement.spacedBy(16.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
            Glyph(Icons.compass, 64.dp)
            Txt(stringResource(R.string.qibla_needs_place), color = p.muted, align = TextAlign.Center)
            AppButton(stringResource(R.string.choose_place), choosePlace)
        }
        return
    }
    if (hasCompass) LiveCompass(place, readings) else Bearing(place, wide, choosePlace)
}

@Composable
private fun LiveCompass(place: QiblaPlace, readings: Flow<Reading>?) {
    val p = LocalPalette.current
    val context = LocalContext.current
    val view = LocalView.current
    val flow = remember(context) {
        readings ?: Compass.readings(context) {
            @Suppress("DEPRECATION")
            if (Build.VERSION.SDK_INT >= 30) view.display?.rotation ?: 0
            else context.getSystemService(android.view.WindowManager::class.java).defaultDisplay.rotation
        }
    }
    val reading by flow.collectAsStateWithLifecycle(null)
    val declination = remember(place.lat, place.lng) { Compass.declination(place.lat, place.lng, System.currentTimeMillis()) }
    val heading = reading?.let { Qibla.trueHeading(it.magnetic, declination) }
    val turn = heading?.let { Qibla.turn(place.bearing, it) }
    val facing = turn != null && Qibla.facing(turn)

    LaunchedEffect(facing) {
        if (facing) view.performHapticFeedback(if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.LONG_PRESS)
    }
    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val dial = min(min(maxWidth - 24.dp, maxHeight - 260.dp).coerceAtLeast(200.dp), 520.dp)
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.readable()) {
                TopBar(stringResource(R.string.qibla), null)
                Txt(stringResource(R.string.qibla_true_north, place.name), Type.small, p.muted)
            }
            if (reading?.lowAccuracy == true) {
                Notice(Icons.warn, stringResource(R.string.compass_low_title), stringResource(R.string.compass_low_text), Modifier.readable())
            }
            TopMark()
            Dial(dial, heading?.toFloat() ?: 0f, place.bearing.toFloat(), facing)
            val status = when {
                turn == null -> stringResource(R.string.compass_starting)
                facing -> stringResource(R.string.facing_qibla)
                turn > 0 -> stringResource(R.string.turn_right, abs(turn).roundToInt())
                else -> stringResource(R.string.turn_left, abs(turn).roundToInt())
            }
            Txt(status, Type.heading(30), if (facing) p.goldText else p.ink, Modifier.testTag("qibla-status").semantics { liveRegion = LiveRegionMode.Polite }, TextAlign.Center)
            Txt(
                stringResource(
                    when {
                        facing -> R.string.facing_hint
                        reading?.lowAccuracy == true -> R.string.reading_may_be_off
                        else -> R.string.hold_flat
                    },
                ),
                Type.body, p.muted, align = TextAlign.Center,
            )
            Txt(footing(place), Type.smallBold, p.muted, align = TextAlign.Center)
        }
    }
}

@Composable
private fun footing(place: QiblaPlace) =
    stringResource(R.string.degrees_from_north, place.bearing.roundToInt()) + " · " +
        stringResource(R.string.km_to_makkah, Words.number(Qibla.distanceToKaabaKm(place.lat, place.lng)))

/** No compass in this device (most Chromebooks): the bearing, and how to use it. */
@Composable
private fun Bearing(place: QiblaPlace, wide: Boolean, choosePlace: () -> Unit) {
    val p = LocalPalette.current
    val degrees = place.bearing.roundToInt() % 360
    val points = stringArrayResource(R.array.compass_points)
    val point = points[((place.bearing + 11.25) / 22.5).toInt() % 16]

    @Composable
    fun Details(modifier: Modifier) = Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Heading(stringResource(R.string.qibla_from, place.name), 34)
        Txt("$degrees°", Type.figures(96), p.goldText, Modifier.testTag("bearing"))
        Txt(stringResource(R.string.clockwise_from_north, point), Type.large, p.muted)
        Gap(8.dp)
        Txt(stringResource(R.string.km_to_makkah, Words.number(Qibla.distanceToKaabaKm(place.lat, place.lng))), Type.heading(22))
        Gap(8.dp)
        Panel { Txt(stringResource(R.string.no_compass, degrees), color = p.muted) }
        Gap(4.dp)
        AppButton(stringResource(R.string.change_place), choosePlace, look = ButtonLook.LINE, icon = Icons.pin)
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (wide) {
            val dial = min(min(maxWidth - 520.dp, maxHeight - 80.dp), 560.dp).coerceAtLeast(240.dp)
            Row(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
                Arrangement.spacedBy(40.dp, Alignment.CenterHorizontally),
                Alignment.CenterVertically,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    TopMark()
                    Dial(dial, 0f, place.bearing.toFloat())
                }
                Details(Modifier.width(430.dp))
            }
        } else {
            val dial = min(maxWidth - 24.dp, 360.dp)
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                TopMark()
                Dial(dial, 0f, place.bearing.toFloat())
                Details(Modifier.readable())
            }
        }
    }
}
