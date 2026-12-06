package com.muslimsalat.app.core

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Locale

/** The six times of a day. Sunrise ends Fajr; it is never a prayer and never gets an adhan. */
enum class Prayer(val key: String) {
    FAJR("fajr"), SUNRISE("sunrise"), DHUHR("dhuhr"), ASR("asr"), MAGHRIB("maghrib"), ISHA("isha");

    val isPrayer: Boolean get() = this != SUNRISE
}

enum class AlertMode { ADHAN, CHIME, VIBRATE, SILENT, OFF }

/** AUTO sends no `asr`, so the local mosque's Asr stays. */
enum class AsrChoice(val param: String?) { AUTO(null), STANDARD("shafi"), HANAFI("hanafi") }

enum class ImsakMode { CHIME, VIBRATE }
enum class TimeFormat { SYSTEM, H12, H24 }
enum class ThemeChoice { SYSTEM, LIGHT, DARK }

val REMINDER_CHOICES = listOf(0, 5, 10, 15, 20, 30)
val SUHOOR_CHOICES = listOf(0, 15, 30, 45, 60)

val DEFAULT_MODES: Map<Prayer, AlertMode> =
    Prayer.entries.associateWith { if (it == Prayer.SUNRISE) AlertMode.OFF else AlertMode.ADHAN }

data class SavedPlace(val query: String, val city: String, val state: String, val country: String) {
    /** "state, country" with repeats dropped (the API can answer state == city). */
    val region: String get() = listOf(state, country).filter { it.isNotBlank() && it != city }.joinToString(", ")
}

data class Settings(
    val setupDone: Boolean = false,
    val automaticLocation: Boolean = false,
    val deviceLat: Double? = null,
    val deviceLng: Double? = null,
    val chosenPlace: SavedPlace? = null,
    val savedPlaces: List<SavedPlace> = emptyList(),
    /** null = automatic: the local mosque. Only ever set by the user's choice. */
    val method: String? = null,
    val methodName: String? = null,
    val asr: AsrChoice = AsrChoice.AUTO,
    val modes: Map<Prayer, AlertMode> = DEFAULT_MODES,
    val reminderMinutes: Int = 0,
    val adhanVolume: Float = 0.8f,
    val breakThrough: Boolean = false,
    val suhoorMinutes: Int = 30,
    val imsakAlert: Boolean = true,
    val imsakMode: ImsakMode = ImsakMode.CHIME,
    val hijriAdjust: Int = 0,
    val timeFormat: TimeFormat = TimeFormat.SYSTEM,
    val theme: ThemeChoice = ThemeChoice.SYSTEM,
    val ongoingCountdown: Boolean = false,
) {
    fun mode(prayer: Prayer): AlertMode {
        val m = modes[prayer] ?: DEFAULT_MODES.getValue(prayer)
        return if (prayer == Prayer.SUNRISE && m != AlertMode.OFF) AlertMode.SILENT else m
    }

    fun withMode(prayer: Prayer, mode: AlertMode) = copy(modes = modes + (prayer to mode))

    /** One mode for the five prayers; sunrise keeps its own setting. */
    fun withAllModes(mode: AlertMode) =
        copy(modes = modes + Prayer.entries.filter { it.isPrayer }.associateWith { mode })

    /** What goes in the URL path, or null while no place is known. */
    fun placeQuery(): String? =
        if (automaticLocation && deviceLat != null && deviceLng != null) coordinates(deviceLat, deviceLng)
        else chosenPlace?.query

    /** Changes whenever the cached times no longer answer the settings. */
    fun requestKey(): String? = placeQuery()?.let { "$it|${method.orEmpty()}|${asr.param.orEmpty()}" }
}

fun coordinates(lat: Double, lng: Double): String = String.format(Locale.US, "%.4f,%.4f", lat, lng)

data class HijriDate(val year: Int, val month: Int, val day: Int) {
    companion object {
        const val RAMADAN = 9

        fun parse(text: String): HijriDate? {
            val parts = text.trim().split("-").mapNotNull { it.toIntOrNull() }
            return if (parts.size == 3 && parts[1] in 1..12 && parts[2] in 1..30) HijriDate(parts[0], parts[1], parts[2]) else null
        }
    }
}

/** One date at the place. Times are wall-clock times there; a time past midnight carries the next date. */
data class DayTimes(
    val date: LocalDate,
    val fajr: LocalDateTime?,
    val sunrise: LocalDateTime?,
    val dhuhr: LocalDateTime?,
    val asr: LocalDateTime?,
    val maghrib: LocalDateTime?,
    val isha: LocalDateTime?,
    val imsak: LocalDateTime?,
    val hijri: HijriDate?,
) {
    fun time(prayer: Prayer): LocalDateTime? = when (prayer) {
        Prayer.FAJR -> fajr
        Prayer.SUNRISE -> sunrise
        Prayer.DHUHR -> dhuhr
        Prayer.ASR -> asr
        Prayer.MAGHRIB -> maghrib
        Prayer.ISHA -> isha
    }
}

data class PlaceMeta(
    val city: String,
    val state: String,
    val country: String,
    val countryCode: String,
    val latitude: Double,
    val longitude: Double,
    val zone: ZoneId,
    val qibla: Double,
    val methodId: String,
    val methodName: String,
)

data class TimesData(val meta: PlaceMeta, val days: Map<LocalDate, DayTimes>) {
    val lastDate: LocalDate get() = days.keys.max()

    fun instant(time: LocalDateTime): Instant = time.atZone(meta.zone).toInstant()

    fun instant(date: LocalDate, prayer: Prayer): Instant? = days[date]?.time(prayer)?.let { instant(it) }

    fun dateAt(now: Instant): LocalDate = now.atZone(meta.zone).toLocalDate()
}
