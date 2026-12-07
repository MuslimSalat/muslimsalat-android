package com.muslimsalat.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.muslimsalat.app.R
import com.muslimsalat.app.core.DayTimes
import com.muslimsalat.app.core.Prayer
import com.muslimsalat.app.core.Ramadan
import com.muslimsalat.app.data.AppState
import java.time.Instant
import java.time.YearMonth

/** The times of every cached day, a month at a time, so a few days ahead (or Ramadan) can be read at a glance. */
@Composable
fun MonthScreen(state: AppState, now: Instant, onBack: (() -> Unit)?) {
    val p = LocalPalette.current
    val context = LocalContext.current
    val data = state.data
    val today = data?.dateAt(now)
    val months = data?.days?.keys?.map { YearMonth.from(it) }?.distinct()?.sorted().orEmpty()
    var shown by rememberSaveable { mutableStateOf(today?.let { YearMonth.from(it).toString() }.orEmpty()) }
    val month = runCatching { YearMonth.parse(shown) }.getOrNull()?.takeIf { it in months } ?: months.firstOrNull { it == today?.let(YearMonth::from) } ?: months.firstOrNull()

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(Modifier.readable(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.fillMaxWidth()) {
                TopBar(stringResource(R.string.month), onBack)
                if (data != null && today != null && month != null) {
                    val date = if (month == YearMonth.from(today)) today else month.atDay(1)
                    val ramadan = data.days.keys.any { YearMonth.from(it) == month && Ramadan.day(data, it, state.settings.hijriAdjust) != null }
                    Box(Modifier.align(Alignment.CenterEnd)) { ShareButton(state, date, ShareWhat.MONTH, ramadan) }
                }
            }
            if (data == null || today == null || month == null) {
                Txt(stringResource(R.string.no_times_text), color = p.muted)
                return@Column
            }
            val index = months.indexOf(month)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (index > 0) IconTap(Icons.back, stringResource(R.string.month_previous), { shown = months[index - 1].toString() }, Modifier.testTag("month-previous"), size = 24.dp)
                else Spacer(Modifier.size(48.dp))
                Heading(Words.monthYear(context, month), 22, Modifier.weight(1f), TextAlign.Center)
                if (index < months.lastIndex) IconTap(Icons.chevron, stringResource(R.string.month_next), { shown = months[index + 1].toString() }, Modifier.testTag("month-next"), size = 24.dp)
                else Spacer(Modifier.size(48.dp))
            }
            val columns = buildList {
                add(Prayer.FAJR)
                if (LocalConfiguration.current.screenWidthDp >= 480) add(Prayer.SUNRISE)
                addAll(listOf(Prayer.DHUHR, Prayer.ASR, Prayer.MAGHRIB, Prayer.ISHA))
            }
            val days = data.days.values.filter { YearMonth.from(it.date) == month }.sortedBy { it.date }
            Panel(padding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 6.dp), modifier = Modifier.testTag("month-table")) {
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp, horizontal = 4.dp)) {
                    Box(Modifier.weight(1.45f))
                    columns.forEach { Txt(Words.prayer(context, it), Type.tinyBold, p.muted, Modifier.weight(1f), TextAlign.End, maxLines = 1) }
                }
                days.forEach { day -> DayLine(state, day, columns, day.date == today, day.date < today) }
            }
            Txt(stringResource(R.string.month_more), Type.tiny, p.muted)
        }
    }
}

@Composable
private fun DayLine(state: AppState, day: DayTimes, columns: List<Prayer>, today: Boolean, past: Boolean) {
    val p = LocalPalette.current
    val context = LocalContext.current
    val data = state.data ?: return
    val ink = if (past) p.dim else if (today) p.goldText else p.ink
    val shape = RoundedCornerShape(10.dp)
    val ramadan = Ramadan.day(data, day.date, state.settings.hijriAdjust)
    Row(
        Modifier.fillMaxWidth().heightIn(min = 44.dp).then(if (today) Modifier.background(p.soft, shape) else Modifier).padding(horizontal = 4.dp, vertical = 4.dp)
            .testTag("day-" + day.date),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1.45f)) {
            Txt(Words.shortDate(context, day.date), Type.small.copy(fontWeight = if (today) androidx.compose.ui.text.font.FontWeight.Bold else androidx.compose.ui.text.font.FontWeight.Medium), ink, maxLines = 1)
            if (ramadan != null) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Glyph(Icons.moon, 12.dp, p.goldText)
                    Txt(Words.number(ramadan.toDouble()), Type.tinyBold, p.goldText, maxLines = 1)
                }
            }
        }
        columns.forEach { prayer ->
            val time = day.time(prayer)?.let { Words.shortTime(context, state.settings, data.instant(it), data.meta.zone) }.orEmpty()
            Txt(
                time, Type.small.copy(fontFeatureSettings = "tnum", fontWeight = if (today) androidx.compose.ui.text.font.FontWeight.Bold else androidx.compose.ui.text.font.FontWeight.Normal),
                ink, Modifier.weight(1f), TextAlign.End, maxLines = 1,
            )
        }
    }
}
