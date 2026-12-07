package com.muslimsalat.app.core

import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * The numbers behind the astrolabe clock: a 24-hour dial with noon at the top, turning
 * clockwise at 15 degrees an hour. The same dial as the other MuslimSalat apps.
 */
data class AstrolabeModel(
    val beads: List<Bead>,
    /** Where the brass rule points: now. */
    val rule: Float,
    /** The sun rides the rule by day, the crescent by night. */
    val isDay: Boolean,
    /** The lit part of the window, sunrise to Maghrib. */
    val day: Arc,
    /** From the last prayer or sunrise to now. */
    val elapsed: Arc?,
    /** From now to the next prayer. */
    val remaining: Arc,
    val ramadan: Boolean,
) {
    data class Bead(val prayer: Prayer, val angle: Float, val state: RowState, val jumuah: Boolean, val iftar: Boolean)

    /** A stretch of the dial: where it starts and how far it runs clockwise. */
    data class Arc(val start: Float, val sweep: Float)

    companion object {
        fun of(view: TodayView, zone: ZoneId, now: Instant): AstrolabeModel {
            fun angle(at: Instant): Float {
                // Wall-clock hours, so a clock-change day still reads as the dial reads.
                val local = at.atZone(zone).toLocalDateTime()
                val hours = ChronoUnit.DAYS.between(view.date, local.toLocalDate()) * 24 + local.hour + local.minute / 60.0
                return ((hours - 12) * 15).toFloat()
            }

            fun arc(from: Float, to: Float) = Arc(from, ((to - from) % 360 + 360) % 360)

            val rows = view.rows.filter { it.type == RowType.PRAYER }
            // After Isha the next prayer is tomorrow's: it is lit at the same place on the dial.
            val marked = rows.any { it.state == RowState.NEXT }
            val beads = rows.map {
                val state = if (!marked && it.prayer == view.next.prayer) RowState.NEXT else it.state
                Bead(it.prayer, angle(it.at), state, it.jumuah, it.iftar)
            }
            val sunrise = rows.first { it.prayer == Prayer.SUNRISE }.at
            val maghrib = rows.first { it.prayer == Prayer.MAGHRIB }.at
            val rule = angle(now)
            return AstrolabeModel(
                beads = beads,
                rule = rule,
                isDay = now >= sunrise && now < maghrib,
                day = arc(angle(sunrise), angle(maghrib)),
                elapsed = view.since?.let { arc(angle(it), rule) },
                remaining = arc(rule, angle(view.next.at)),
                ramadan = view.ramadanDay != null,
            )
        }
    }
}
