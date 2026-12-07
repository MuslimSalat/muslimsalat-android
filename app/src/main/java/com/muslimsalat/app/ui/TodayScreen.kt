package com.muslimsalat.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.muslimsalat.app.R
import com.muslimsalat.app.core.Prayer
import com.muslimsalat.app.core.Qibla
import com.muslimsalat.app.core.RowState
import com.muslimsalat.app.core.RowType
import com.muslimsalat.app.core.Today
import com.muslimsalat.app.core.TodayRow
import com.muslimsalat.app.core.TodayView
import com.muslimsalat.app.data.AppState
import java.time.Instant
import java.time.ZoneId
import kotlin.math.roundToInt

class TodayActions(
    val place: () -> Unit = {},
    val method: () -> Unit = {},
    val alert: (Prayer) -> Unit = {},
    val ramadan: () -> Unit = {},
    val retry: () -> Unit = {},
    val qibla: () -> Unit = {},
    val month: () -> Unit = {},
)

/** Home. [wide] puts the day and the coming week beside the countdown. */
@Composable
fun TodayScreen(
    state: AppState,
    now: Instant,
    wide: Boolean,
    actions: TodayActions,
    keyboard: Boolean = false,
    banner: @Composable () -> Unit = {},
) {
    val data = state.data
    val view = data?.let { Today.view(it, state.settings, now) }
    when {
        data != null && view != null -> {
            val ramadanStrip: @Composable () -> Unit = { if (view.ramadanDay != null) RamadanStrip(state, view, actions) }
            if (wide) {
                Row(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Header(state, view, now, actions)
                        banner()
                        ramadanStrip()
                        Hero(state, view, now, 88)
                        if (keyboard) Panel { ShortcutList() } else QiblaSummary(state, actions.qibla)
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        DayList(state, view, actions)
                        NextDays(state, view)
                    }
                }
            } else {
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Column(Modifier.readable(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Header(state, view, now, actions)
                        banner()
                        ramadanStrip()
                        Hero(state, view, now, if (view.ramadanDay != null) 54 else 58)
                        DayList(state, view, actions)
                    }
                }
            }
        }
        state.loading -> Loading(state, actions, banner)
        else -> NoTimes(state, actions, banner)
    }
}

private fun placeName(state: AppState): String =
    state.data?.meta?.city?.ifBlank { null } ?: state.settings.chosenPlace?.let { it.city.ifBlank { it.query } } ?: ""

@Composable
fun PlacePill(name: String, onClick: () -> Unit) {
    val p = LocalPalette.current
    val change = stringResource(R.string.change_place)
    Row(
        Modifier.heightIn(min = 48.dp).tap(Pill, label = change, onClick = onClick)
            .background(p.card, Pill).border(1.dp, p.line, Pill).padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Glyph(Icons.pin, 20.dp)
        Txt(name.ifEmpty { stringResource(R.string.choose_place) }, Type.row.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold))
        Glyph(Icons.down, 18.dp, p.muted)
    }
}

@Composable
fun Logo(size: androidx.compose.ui.unit.Dp, corner: androidx.compose.ui.unit.Dp = 12.dp) = Image(
    painterResource(R.drawable.logo), stringResource(R.string.app_name),
    Modifier.size(size).clip(RoundedCornerShape(corner)),
)

@Composable
private fun TopLine(state: AppState, actions: TodayActions) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        PlacePill(placeName(state), actions.place)
        Box(Modifier.weight(1f))
        Logo(44.dp)
    }
}

/** Place, date, and whose timetable these times are. */
@Composable
private fun Header(state: AppState, view: TodayView, now: Instant, actions: TodayActions) {
    val p = LocalPalette.current
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TopLine(state, actions)
        val date = Words.date(context, view.date)
        val hijri = view.hijri?.let { " · " + Words.hijri(context, it) }.orEmpty()
        val change = stringResource(R.string.change_method)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).heightIn(min = 44.dp).tap(RoundedCornerShape(8.dp), label = change, onClick = actions.method).padding(vertical = 2.dp)) {
                Txt(date + hijri, Type.small, p.muted)
                val whose = state.data?.meta?.methodName.orEmpty()
                if (whose.isNotBlank()) Txt(stringResource(R.string.times_of, whose), Type.tinyBold, p.goldText, Modifier.testTag("whose"))
            }
            IconTap(Icons.month, stringResource(R.string.month), actions.month, Modifier.testTag("open-month"), color = p.goldText)
            ShareButton(state, view.date, ShareWhat.DAY)
        }
    }
}

@Composable
private fun RamadanStrip(state: AppState, view: TodayView, actions: TodayActions) {
    val p = LocalPalette.current
    val context = LocalContext.current
    val zone = state.data?.meta?.zone ?: ZoneId.systemDefault()
    val fajr = view.rows.firstOrNull { it.type == RowType.PRAYER && it.prayer == Prayer.FAJR }?.at
    val maghrib = view.rows.firstOrNull { it.type == RowType.PRAYER && it.prayer == Prayer.MAGHRIB }?.at
    Row(
        Modifier.fillMaxWidth().tap(RoundedCornerShape(12.dp), onClick = actions.ramadan)
            .background(p.soft, RoundedCornerShape(12.dp)).border(1.dp, p.goldLine, RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Glyph(Icons.moon, 20.dp)
        Txt(stringResource(R.string.ramadan_day, view.ramadanDay ?: 0), Type.bodyBold, p.goldText)
        if (fajr != null && maghrib != null) {
            Txt(
                stringResource(R.string.fast_from_to, Words.time(context, state.settings, fajr, zone), Words.time(context, state.settings, maghrib, zone)),
                Type.tiny, p.muted, Modifier.weight(1f), TextAlign.End,
            )
        }
    }
}

@Composable
fun Hero(state: AppState, view: TodayView, now: Instant, figures: Int) {
    val p = LocalPalette.current
    val context = LocalContext.current
    val zone = state.data?.meta?.zone ?: ZoneId.systemDefault()
    fun clock(at: Instant) = Words.time(context, state.settings, at, zone)
    val next = view.next
    val name = if (next.iftar) stringResource(R.string.iftar) else Words.prayer(context, next.prayer, next.jumuah)
    val countdown = Words.countdown(java.time.Duration.between(now, next.at))
    val spoken = stringResource(R.string.next_prayer_spoken, name, clock(next.at), countdown)
    Box(
        Modifier.fillMaxWidth().clip(CardShape).background(p.card).border(1.dp, p.goldLine, CardShape)
            .semantics(mergeDescendants = true) { contentDescription = spoken }
            .testTag("hero"),
    ) {
        Arch(p.goldLine, 170.dp, Modifier.align(Alignment.BottomEnd).offset(x = 18.dp, y = 26.dp).alpha(0.55f))
        Column(Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
            Txt(stringResource(if (view.ramadanDay != null) R.string.next else R.string.next_prayer).uppercase(), Type.label, p.muted)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Txt(name, Type.heading(32), modifier = Modifier.alignByBaseline().testTag("next-name"))
                Txt(clock(next.at), Type.large.copy(fontSize = Type.row.fontSize), p.muted, Modifier.alignByBaseline())
            }
            Txt(countdown, Type.figures(figures), p.goldText, Modifier.testTag("countdown"), maxLines = 1)
            Gap(8.dp)
            ProgressLine(view.progress(now))
            Gap(6.dp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                val since = view.since
                val before = view.rows.lastOrNull { it.type == RowType.PRAYER && it.at == since }
                Txt(
                    if (since != null && before != null) "${Words.prayer(context, before.prayer, before.jumuah, before.iftar)} ${clock(since)}"
                    else since?.let { clock(it) }.orEmpty(),
                    Type.tiny, p.muted,
                )
                Txt("${Words.prayer(context, next.prayer, next.jumuah)} ${clock(next.at)}", Type.tiny, p.muted)
            }
        }
    }
}

@Composable
private fun DayList(state: AppState, view: TodayView, actions: TodayActions) {
    val ramadan = view.ramadanDay != null
    Panel(padding = androidx.compose.foundation.layout.PaddingValues(6.dp), spacing = 2.dp) {
        view.rows.forEach { DayRow(state, it, if (ramadan) 44 else 54, actions) }
    }
}

@Composable
private fun DayRow(state: AppState, row: TodayRow, height: Int, actions: TodayActions) {
    val p = LocalPalette.current
    val context = LocalContext.current
    val zone = state.data?.meta?.zone ?: ZoneId.systemDefault()
    val past = row.state == RowState.PAST
    val current = row.state == RowState.NOW
    val ink = if (past) p.dim else if (current) p.goldText else p.ink
    val bold = current || row.state == RowState.NEXT
    val name = when (row.type) {
        RowType.SUHOOR -> stringResource(R.string.suhoor_reminder)
        RowType.IMSAK -> stringResource(R.string.imsak)
        RowType.PRAYER -> Words.prayer(context, row.prayer, row.jumuah, row.iftar)
    }
    val note = when {
        row.type == RowType.IMSAK -> stringResource(R.string.stop_eating_soon)
        row.endsSuhoor -> stringResource(R.string.fajr_ends_suhoor)
        else -> ""
    }
    val time = Words.time(context, state.settings, row.at, zone)
    val alert = stringResource(R.string.alert_for, name, Words.mode(context, row.mode))
    val status = when (row.state) {
        RowState.NOW -> stringResource(R.string.now)
        RowState.NEXT -> stringResource(R.string.next)
        RowState.PAST -> stringResource(R.string.passed)
        RowState.UPCOMING -> ""
    }
    val shape = RoundedCornerShape(12.dp)
    val open: () -> Unit = { if (row.type == RowType.PRAYER) actions.alert(row.prayer) else actions.ramadan() }
    Row(
        Modifier.fillMaxWidth().heightIn(min = height.dp).tap(shape, label = alert, onClick = open)
            .then(if (current) Modifier.background(p.soft, shape).border(1.dp, p.goldLine, shape) else Modifier)
            .padding(start = 12.dp, end = 4.dp)
            .semantics(mergeDescendants = true) { stateDescription = status }
            .testTag("row-" + if (row.type == RowType.PRAYER) row.prayer.key else row.type.name.lowercase()),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Txt(name, Type.row.copy(fontWeight = if (bold) androidx.compose.ui.text.font.FontWeight.Bold else androidx.compose.ui.text.font.FontWeight.Medium), ink)
                if (current) Tag(stringResource(R.string.now), p.goldText, p.goldLine)
                if (row.state == RowState.NEXT) Tag(stringResource(R.string.next), p.muted, p.line)
            }
            if (note.isNotEmpty()) Txt(note, Type.tiny, if (past) p.dim else p.muted)
        }
        Txt(time, Type.row.copy(fontFeatureSettings = "tnum", fontWeight = if (bold) androidx.compose.ui.text.font.FontWeight.Bold else androidx.compose.ui.text.font.FontWeight.Medium), ink, maxLines = 1)
        Box(Modifier.size(40.dp, 44.dp), Alignment.Center) {
            Glyph(Icons.mode(row.mode), 20.dp, if (current) p.goldText else p.muted, alert)
        }
    }
}

@Composable
private fun Tag(text: String, color: androidx.compose.ui.graphics.Color, border: androidx.compose.ui.graphics.Color) =
    Txt(text.uppercase(), Type.label.copy(fontSize = Type.tiny.fontSize * 0.92f), color, Modifier.border(1.dp, border, Pill).padding(horizontal = 8.dp, vertical = 1.dp), maxLines = 1)

@Composable
private fun QiblaSummary(state: AppState, open: () -> Unit) {
    val p = LocalPalette.current
    val where = qiblaPlace(state) ?: return
    Panel(padding = androidx.compose.foundation.layout.PaddingValues(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Dial(132.dp, 0f, where.bearing.toFloat())
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Txt(stringResource(R.string.qibla), Type.heading(18))
                Txt(stringResource(R.string.degrees_from_north, where.bearing.roundToInt()), Type.bodyBold, p.goldText)
                Txt(stringResource(R.string.km_to_makkah, Words.number(Qibla.distanceToKaabaKm(where.lat, where.lng))), Type.small, p.muted)
                AppButton(stringResource(R.string.open_compass), open, look = ButtonLook.LINE, height = 44.dp)
            }
        }
    }
}

/** The coming days, for windows with room. */
@Composable
private fun NextDays(state: AppState, view: TodayView) {
    val p = LocalPalette.current
    val context = LocalContext.current
    val data = state.data ?: return
    val columns = listOf(Prayer.FAJR, Prayer.DHUHR, Prayer.ASR, Prayer.MAGHRIB, Prayer.ISHA)
    val days = (1L..5L).mapNotNull { data.days[view.date.plusDays(it)] }
    if (days.isEmpty()) return
    Panel(padding = androidx.compose.foundation.layout.PaddingValues(12.dp)) {
        @Composable
        fun TableRow(first: String, cells: List<String>, head: Boolean) {
            val style = if (head) Type.tinyBold else Type.small.copy(fontFeatureSettings = "tnum")
            val color = if (head) p.muted else p.ink
            if (!head) Box(Modifier.fillMaxWidth().height(1.dp).background(p.line))
            Row(Modifier.fillMaxWidth().padding(vertical = 7.dp)) {
                Txt(first, style, color, Modifier.weight(1.3f), maxLines = 1)
                cells.forEach { Txt(it, style, color, Modifier.weight(1f), TextAlign.End, maxLines = 1) }
            }
        }
        TableRow(stringResource(R.string.next_days), columns.map { Words.prayer(context, it) }, true)
        days.forEach { day ->
            TableRow(
                Words.shortDate(context, day.date),
                columns.map { prayer -> day.time(prayer)?.let { Words.shortTime(context, state.settings, data.instant(it), data.meta.zone) }.orEmpty() },
                false,
            )
        }
    }
}

@Composable
private fun Centred(state: AppState, actions: TodayActions, banner: @Composable () -> Unit, subtitle: String, content: @Composable ColumnScope.() -> Unit) {
    val p = LocalPalette.current
    val context = LocalContext.current
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(Modifier.readable(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            TopLine(state, actions)
            Txt(Words.date(context, java.time.LocalDate.now()) + subtitle, Type.small, p.muted)
            banner()
            content()
        }
    }
}

@Composable
private fun Loading(state: AppState, actions: TodayActions, banner: @Composable () -> Unit) {
    val p = LocalPalette.current
    Centred(state, actions, banner, " · " + stringResource(R.string.getting_times)) {
        @Composable
        fun Bar(width: Float, height: Int, alpha: Float = 1f) =
            Box(Modifier.fillMaxWidth(width).height(height.dp).alpha(alpha).background(p.card2, RoundedCornerShape(8.dp)))
        Panel(padding = androidx.compose.foundation.layout.PaddingValues(20.dp), spacing = 14.dp, modifier = Modifier.testTag("loading")) {
            Bar(0.35f, 14)
            Bar(0.7f, 60)
            Bar(1f, 6)
        }
        Panel(padding = androidx.compose.foundation.layout.PaddingValues(10.dp), spacing = 10.dp) {
            repeat(6) { Bar(1f, 44, 0.9f - it * 0.09f) }
        }
    }
}

@Composable
private fun NoTimes(state: AppState, actions: TodayActions, banner: @Composable () -> Unit) {
    val p = LocalPalette.current
    Centred(state, actions, banner, "") {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Glyph(Icons.cloudOff, 64.dp)
            val notFound = state.notFound
            Heading(stringResource(if (notFound) R.string.place_not_found else R.string.no_times_title), 28, align = TextAlign.Center)
            Txt(stringResource(if (notFound) R.string.place_not_found_text else R.string.no_times_text), color = p.muted, align = TextAlign.Center)
            AppButton(stringResource(R.string.try_again), actions.retry)
            AppButton(stringResource(R.string.choose_another_place), actions.place, look = ButtonLook.TEXT)
        }
    }
}

/** Where the Qibla is measured from. */
data class QiblaPlace(val name: String, val lat: Double, val lng: Double, val bearing: Double)

fun qiblaPlace(state: AppState): QiblaPlace? {
    val s = state.settings
    val meta = state.data?.meta
    val lat = if (s.automaticLocation) s.deviceLat ?: meta?.latitude else meta?.latitude ?: s.deviceLat
    val lng = if (s.automaticLocation) s.deviceLng ?: meta?.longitude else meta?.longitude ?: s.deviceLng
    if (lat == null || lng == null || (lat == 0.0 && lng == 0.0)) return null
    return QiblaPlace(meta?.city.orEmpty(), lat, lng, Qibla.bearing(lat, lng))
}

