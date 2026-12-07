package com.muslimsalat.app.core

import java.net.URLEncoder
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** What is remembered about the cached times. */
data class CacheInfo(
    val requestKey: String,
    val fetchedAt: Instant,
    val dataVersion: String?,
    val deviceZone: String,
)

object Fetch {
    /**
     * monthly.json answers from the given date to the end of its month, so: from a few
     * days ago (for the Hijri adjustment and late Isha), then all of next month.
     */
    fun monthDates(today: LocalDate): List<LocalDate> {
        val back = today.minusDays(3)
        val dates = mutableListOf(back)
        if (back.month != today.month) dates += today.withDayOfMonth(1)
        dates += today.plusMonths(1).withDayOfMonth(1)
        return dates
    }

    /**
     * The URL of a month of times. `method` and `asr` go only when the user chose them:
     * without them the server answers with the local mosque's own timetable.
     */
    fun monthUrl(base: String, settings: Settings, date: LocalDate): String? {
        val path = placePath(settings) ?: return null
        val query = buildList {
            add("date=$date")
            add("ramadan=1")
            settings.method?.let { add("method=" + URLEncoder.encode(it, "UTF-8")) }
            settings.asr.param?.let { add("asr=$it") }
        }.joinToString("&")
        return "$base/$path/monthly.json?$query"
    }

    /** The place as the website and the API take it in a path: a name, or "lat,lng". */
    fun placePath(settings: Settings): String? =
        settings.placeQuery()?.let { URLEncoder.encode(it, "UTF-8").replace("+", "%20").replace("%2C", ",") }

    fun needed(
        cache: CacheInfo?,
        data: TimesData?,
        settings: Settings,
        dataVersion: String?,
        deviceZone: String,
        now: Instant,
    ): Boolean {
        val key = settings.requestKey() ?: return false
        if (cache == null || data == null) return true
        if (cache.requestKey != key) return true
        if (dataVersion != null && dataVersion != cache.dataVersion) return true
        if (cache.deviceZone != deviceZone) return true
        val today = data.dateAt(now)
        if (data.dateAt(cache.fetchedAt).month != today.month) return true
        if (ChronoUnit.DAYS.between(today, data.lastDate) < 20) return true
        return Duration.between(cache.fetchedAt, now) > Duration.ofDays(7)
    }
}
