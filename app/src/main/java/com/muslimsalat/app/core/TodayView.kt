package com.muslimsalat.app.core

import java.time.Instant
import java.time.LocalDate

enum class RowState { PAST, NOW, NEXT, UPCOMING }
enum class RowType { PRAYER, SUHOOR, IMSAK }

data class TodayRow(
    val type: RowType,
    val prayer: Prayer,
    val at: Instant,
    val state: RowState,
    val mode: AlertMode,
    val iftar: Boolean = false,
    val jumuah: Boolean = false,
    /** Fajr in Ramadan: the time suhoor ends. */
    val endsSuhoor: Boolean = false,
)

data class Moment(val prayer: Prayer, val date: LocalDate, val at: Instant, val iftar: Boolean, val jumuah: Boolean)

data class TodayView(
    val date: LocalDate,
    val hijri: HijriDate?,
    val ramadanDay: Int?,
    val rows: List<TodayRow>,
    val next: Moment,
    /** The prayer whose time it is now; null between sunrise and Dhuhr. */
    val current: Moment?,
    /** When the stretch before [next] began (the previous prayer or sunrise). */
    val since: Instant?,
) {
    fun progress(now: Instant): Float {
        val start = since ?: return 0f
        val whole = (next.at.toEpochMilli() - start.toEpochMilli()).coerceAtLeast(1)
        return ((now.toEpochMilli() - start.toEpochMilli()).toFloat() / whole).coerceIn(0f, 1f)
    }
}

object Today {
    /** What the home screen, the widgets and the countdown show at [now]; null when the cache cannot answer. */
    fun view(data: TimesData, settings: Settings, now: Instant): TodayView? {
        var date = data.dateAt(now)
        // After midnight but before yesterday's Isha, yesterday is still going.
        val lateIsha = data.instant(date.minusDays(1), Prayer.ISHA)
        if (lateIsha != null && now < lateIsha) date = date.minusDays(1)
        val day = data.days[date] ?: return null

        val moments = (-1L..2L).flatMap { offset ->
            val d = date.plusDays(offset)
            val ramadan = Ramadan.day(data, d, settings.hijriAdjust) != null
            Prayer.entries.mapNotNull { p ->
                data.instant(d, p)?.let { Moment(p, d, it, ramadan && p == Prayer.MAGHRIB, isJumuah(d, p)) }
            }
        }.sortedBy { it.at }

        val next = moments.firstOrNull { it.at > now && it.prayer.isPrayer } ?: return null
        val last = moments.lastOrNull { it.at <= now }
        val current = last?.takeIf { it.prayer.isPrayer }
        val ramadanDay = Ramadan.day(data, date, settings.hijriAdjust)

        fun state(prayer: Prayer, at: Instant) = when {
            current != null && current.date == date && current.prayer == prayer -> RowState.NOW
            next.date == date && next.prayer == prayer -> RowState.NEXT
            at <= now -> RowState.PAST
            else -> RowState.UPCOMING
        }

        val rows = mutableListOf<TodayRow>()
        val fajr = day.fajr
        val imsak = day.imsak?.takeIf { fajr != null && it.isBefore(fajr) }
        if (ramadanDay != null && fajr != null) {
            fun extra(type: RowType, at: Instant, mode: AlertMode) =
                rows.add(TodayRow(type, Prayer.FAJR, at, if (at <= now) RowState.PAST else RowState.UPCOMING, mode))
            if (settings.suhoorMinutes > 0) {
                extra(RowType.SUHOOR, data.instant(imsak ?: fajr).minusSeconds(settings.suhoorMinutes * 60L), AlertMode.CHIME)
            }
            if (imsak != null) {
                val mode = when {
                    !settings.imsakAlert -> AlertMode.OFF
                    settings.imsakMode == ImsakMode.VIBRATE -> AlertMode.VIBRATE
                    else -> AlertMode.CHIME
                }
                extra(RowType.IMSAK, data.instant(imsak), mode)
            }
        }
        for (p in Prayer.entries) {
            val at = data.instant(date, p) ?: continue
            rows += TodayRow(
                RowType.PRAYER, p, at, state(p, at), settings.mode(p),
                iftar = ramadanDay != null && p == Prayer.MAGHRIB,
                jumuah = isJumuah(date, p),
                endsSuhoor = ramadanDay != null && p == Prayer.FAJR,
            )
        }
        return TodayView(date, Ramadan.hijri(data, date, settings.hijriAdjust), ramadanDay, rows, next, current, last?.at)
    }
}
