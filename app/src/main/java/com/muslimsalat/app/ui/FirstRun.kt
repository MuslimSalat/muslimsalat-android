package com.muslimsalat.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.muslimsalat.app.R
import com.muslimsalat.app.core.AlertMode
import com.muslimsalat.app.core.AsrChoice
import com.muslimsalat.app.core.Prayer
import com.muslimsalat.app.core.Today
import com.muslimsalat.app.data.AppState
import java.time.Instant

/** A step of the first run: content above, its buttons at the foot. */
@Composable
private fun Step(step: Int?, centre: Boolean = false, buttons: @Composable ColumnScope.() -> Unit, content: @Composable ColumnScope.() -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize(), Alignment.TopCenter) {
        val tall = maxHeight
        Column(
            Modifier.widthIn(max = 520.dp).fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = tall)
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                Modifier.fillMaxWidth().then(if (centre) Modifier.heightIn(min = tall - 200.dp) else Modifier),
                verticalArrangement = if (centre) Arrangement.spacedBy(18.dp, Alignment.CenterVertically) else Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                content = content,
            )
            Column(Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                buttons()
                if (step != null) Dots(step)
            }
        }
    }
}

@Composable
private fun Dots(step: Int) {
    val p = LocalPalette.current
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)) {
        repeat(3) { Box(Modifier.width(if (it == step) 26.dp else 8.dp).height(8.dp).background(if (it == step) p.gold else p.line, Pill)) }
    }
    Txt(stringResource(R.string.step_of, step + 1, 3), Type.tiny, p.muted, Modifier.fillMaxWidth(), TextAlign.Center)
}

@Composable
private fun Title(text: String, about: String) {
    Column(Modifier.fillMaxWidth().padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Heading(text, 32)
        Txt(about, Type.large, LocalPalette.current.muted)
    }
}

private val wide = Modifier.fillMaxWidth()

@Composable
fun WelcomeStep(start: () -> Unit) {
    val p = LocalPalette.current
    Step(0, centre = true, buttons = { AppButton(stringResource(R.string.get_started), start, wide, height = 54.dp) }) {
        Logo(168.dp, 40.dp)
        val name = buildAnnotatedString {
            append("Muslim")
            withStyle(SpanStyle(color = p.gold)) { append("Salat") }
        }
        androidx.compose.material3.Text(name, style = Type.heading(38), color = p.ink)
        Txt(stringResource(R.string.welcome_text), Type.large, p.muted, Modifier.widthIn(max = 300.dp), TextAlign.Center)
        Txt(stringResource(R.string.no_account), Type.smallBold, p.goldText, align = TextAlign.Center)
    }
}

@Composable
fun LocationStep(finding: Boolean, useLocation: () -> Unit, search: () -> Unit) {
    val p = LocalPalette.current
    Step(1, buttons = {
        AppButton(stringResource(if (finding) R.string.finding_you else R.string.use_my_location), useLocation, wide, icon = Icons.pin, enabled = !finding, height = 54.dp)
        AppButton(stringResource(R.string.search_city), search, wide, ButtonLook.LINE, Icons.search, height = 54.dp)
    }) {
        Title(stringResource(R.string.where_are_you), stringResource(R.string.where_about))
        Arch(p.gold, 220.dp, Modifier.padding(vertical = 8.dp))
        Panel {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Glyph(Icons.pin, 26.dp)
                Column {
                    Txt(stringResource(R.string.use_my_location), Type.largeBold)
                    Txt(stringResource(R.string.location_promise), Type.small, p.muted)
                }
            }
        }
    }
}

private val FIRST_CHOICES = listOf(AlertMode.ADHAN, AlertMode.CHIME, AlertMode.VIBRATE)

@Composable
fun AlertsStep(state: AppState, update: Update, permissions: Permissions, requests: PermissionRequests, next: () -> Unit) {
    val context = LocalContext.current
    val mode = state.settings.mode(Prayer.FAJR)
    DisposableEffect(Unit) { onDispose { Sample.stop() } }
    Step(2, buttons = { AppButton(stringResource(R.string.continue_), next, wide, height = 54.dp) }) {
        Title(stringResource(R.string.how_call), stringResource(R.string.how_call_about))
        Segmented(
            FIRST_CHOICES.map { Words.mode(context, it) }, FIRST_CHOICES.indexOf(mode),
            { i -> update { it.withAllModes(FIRST_CHOICES[i]) } },
        )
        AppButton(stringResource(R.string.hear_sample), { Sample.play(context, mode, state.settings.adhanVolume) }, look = ButtonLook.LINE, icon = Icons.sound)
        Box(Modifier.fillMaxWidth()) { SectionLabel(stringResource(R.string.so_on_time)) }
        PermissionCards(permissions, requests)
    }
}

@Composable
fun DoneStep(state: AppState, now: Instant, change: (Route) -> Unit, done: () -> Unit) {
    val p = LocalPalette.current
    val context = LocalContext.current
    val data = state.data
    val view = data?.let { Today.view(it, state.settings, now) }
    Step(null, buttons = { AppButton(stringResource(R.string.done), done, wide, height = 54.dp) }) {
        val about = if (view != null && data != null) {
            stringResource(
                R.string.your_next,
                Words.prayer(context, view.next.prayer, view.next.jumuah, view.next.iftar),
                Words.time(context, state.settings, view.next.at, data.meta.zone),
            )
        } else {
            stringResource(if (state.loading) R.string.getting_times else R.string.no_times_text)
        }
        Title(stringResource(R.string.youre_set), about)
        if (view != null) Hero(state, view, now, 46)
        ListPanel {
            @Composable
            fun Item(title: Int, sub: String, route: Route, icon: androidx.compose.ui.graphics.vector.ImageVector, last: Boolean = false) =
                Line(stringResource(title), sub, icon = icon, last = last, right = { AppButton(stringResource(R.string.change), { change(route) }, look = ButtonLook.TEXT) })
            val place = data?.meta?.let { listOf(it.city, it.country).filter(String::isNotBlank).joinToString(", ") }
                ?: state.settings.chosenPlace?.city ?: stringResource(R.string.automatic_lower)
            Item(R.string.place, place, Route.LOCATION, Icons.pin)
            Item(R.string.method, methodSummary(state), Route.METHOD, Icons.today)
            Item(
                R.string.prayer_asr,
                stringResource(
                    when (state.settings.asr) {
                        AsrChoice.AUTO -> R.string.asr_as_mosque
                        AsrChoice.STANDARD -> R.string.asr_standard
                        AsrChoice.HANAFI -> R.string.asr_hanafi
                    },
                ),
                Route.SETTINGS, Icons.moon,
            )
            val modes = Prayer.entries.filter { it.isPrayer }.map { state.settings.mode(it) }.distinct()
            Item(
                R.string.alerts,
                modes.singleOrNull()?.let { stringResource(R.string.all_five, Words.mode(context, it)) } ?: stringResource(R.string.mixed_alerts),
                Route.ALERTS, Icons.sound, true,
            )
        }
        if (state.loading) Txt(stringResource(R.string.getting_times), Type.small, p.muted)
    }
}
