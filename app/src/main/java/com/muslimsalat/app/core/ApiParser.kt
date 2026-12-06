package com.muslimsalat.app.core

import org.json.JSONException
import org.json.JSONObject
import java.time.DateTimeException
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

sealed interface ParseResult {
    data class Ok(val data: TimesData) : ParseResult

    /** The API answered, but does not know the place (status_valid 0). */
    data class NotFound(val message: String) : ParseResult

    /** Not an answer we understand. */
    data object Invalid : ParseResult
}

object ApiParser {
    private val CLOCK = Regex("""^\s*(\d{1,2}):(\d{2})\s*([ap]\.?m\.?)?\s*$""", RegexOption.IGNORE_CASE)

    /** "6:05 am", "12:05 pm" or "18:05". */
    fun time(text: String): LocalTime? {
        val m = CLOCK.find(text) ?: return null
        var hour = m.groupValues[1].toInt()
        val minute = m.groupValues[2].toInt()
        val half = m.groupValues[3].lowercase()
        if (half.isNotEmpty()) {
            if (hour !in 1..12) return null
            hour %= 12
            if (half.startsWith("p")) hour += 12
        }
        return if (hour in 0..23 && minute in 0..59) LocalTime.of(hour, minute) else null
    }

    /** The API does not pad dates: "2026-12-6". */
    fun date(text: String): LocalDate? {
        val p = text.trim().split("-").mapNotNull { it.toIntOrNull() }
        if (p.size != 3) return null
        return try {
            LocalDate.of(p[0], p[1], p[2])
        } catch (_: DateTimeException) {
            null
        }
    }

    fun day(item: JSONObject): DayTimes? {
        val date = date(item.optString("date_for")) ?: return null
        fun at(name: String): LocalDateTime? = time(item.optString(name))?.let { date.atTime(it) }
        val dhuhr = at("dhuhr")
        val sunrise = at("shurooq")
        // Far north, a night time can fall on the other side of midnight.
        var fajr = at("fajr")
        if (fajr != null && sunrise != null && fajr.isAfter(sunrise)) fajr = fajr.minusDays(1)
        var maghrib = at("maghrib")
        if (maghrib != null && dhuhr != null && maghrib.isBefore(dhuhr)) maghrib = maghrib.plusDays(1)
        var isha = at("isha")
        val evening = maghrib ?: dhuhr
        if (isha != null && evening != null && isha.isBefore(evening)) isha = isha.plusDays(1)
        var imsak = at("imsak")
        if (imsak != null && fajr != null) {
            if (imsak.isAfter(fajr.plusHours(12))) imsak = imsak.minusDays(1)
            if (imsak.isBefore(fajr.minusHours(12))) imsak = imsak.plusDays(1)
        }
        return DayTimes(date, fajr, sunrise, dhuhr, at("asr"), maghrib, isha, imsak, HijriDate.parse(item.optString("hijri_date")))
    }

    fun parse(body: String): ParseResult = try {
        val root = JSONObject(body)
        if (root.optInt("status_valid", 0) != 1) {
            val error = root.optJSONObject("status_error")?.optString("invalid_query").orEmpty()
            if (root.has("status_valid")) ParseResult.NotFound(error) else ParseResult.Invalid
        } else {
            val items = root.getJSONArray("items")
            val days = (0 until items.length()).mapNotNull { day(items.getJSONObject(it)) }.associateBy { it.date }
            val zone = zone(root.optString("timezone_name"))
            if (days.isEmpty() || zone == null) {
                ParseResult.Invalid
            } else {
                ParseResult.Ok(
                    TimesData(
                        PlaceMeta(
                            city = root.optString("city"),
                            state = root.optString("state"),
                            country = root.optString("country"),
                            countryCode = root.optString("country_code"),
                            latitude = root.optString("latitude").toDoubleOrNull() ?: 0.0,
                            longitude = root.optString("longitude").toDoubleOrNull() ?: 0.0,
                            zone = zone,
                            qibla = root.optString("qibla_direction").toDoubleOrNull() ?: 0.0,
                            methodId = root.optString("prayer_method_id"),
                            methodName = root.optString("prayer_method_name"),
                        ),
                        days,
                    ),
                )
            }
        }
    } catch (_: JSONException) {
        ParseResult.Invalid
    }

    private fun zone(name: String): ZoneId? = try {
        if (name.isBlank()) null else ZoneId.of(name)
    } catch (_: DateTimeException) {
        null
    }

    /** Joins several answers for one place; later answers win, and give the place's details. */
    fun merge(parts: List<TimesData>): TimesData? =
        parts.lastOrNull()?.let { last -> TimesData(last.meta, parts.fold(emptyMap()) { all, p -> all + p.days }) }
}
