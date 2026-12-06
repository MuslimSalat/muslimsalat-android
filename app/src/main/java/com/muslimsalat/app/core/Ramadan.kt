package com.muslimsalat.app.core

import java.time.LocalDate

object Ramadan {
    /**
     * The Hijri date shown on [date] after the user's moon-sighting adjustment:
     * +1 means the Hijri calendar here is a day ahead of the calculated one.
     */
    fun hijri(data: TimesData, date: LocalDate, adjust: Int): HijriDate? {
        if (adjust != 0) data.days[date.plusDays(adjust.toLong())]?.hijri?.let { return it }
        val base = data.days[date]?.hijri ?: return null
        if (adjust == 0) return base
        // Outside the cache: count on from this date, taking the month as 30 days.
        var day = base.day + adjust
        var month = base.month
        var year = base.year
        if (day < 1) {
            day += 30
            month -= 1
            if (month < 1) {
                month = 12
                year -= 1
            }
        } else if (day > 30) {
            day -= 30
            month += 1
            if (month > 12) {
                month = 1
                year += 1
            }
        }
        return HijriDate(year, month, day)
    }

    /** 1..30 during Ramadan, otherwise null. */
    fun day(data: TimesData, date: LocalDate, adjust: Int): Int? =
        hijri(data, date, adjust)?.takeIf { it.month == HijriDate.RAMADAN }?.day
}
