package com.muslimsalat.app.ui

import android.content.Context
import android.text.format.DateFormat
import com.muslimsalat.app.R
import com.muslimsalat.app.core.AlertMode
import com.muslimsalat.app.core.HijriDate
import com.muslimsalat.app.core.Prayer
import com.muslimsalat.app.core.Settings
import com.muslimsalat.app.core.TimeFormat
import java.text.NumberFormat
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToLong

/** The words used for times and prayers, shared by screens, notifications and widgets. */
object Words {
    fun is24Hour(context: Context, settings: Settings) = when (settings.timeFormat) {
        TimeFormat.H12 -> false
        TimeFormat.H24 -> true
        TimeFormat.SYSTEM -> DateFormat.is24HourFormat(context)
    }

    fun time(context: Context, settings: Settings, at: Instant, zone: ZoneId): String {
        val locale = context.resources.configuration.locales[0] ?: Locale.getDefault()
        val h24 = is24Hour(context, settings)
        val pattern = DateFormat.getBestDateTimePattern(locale, if (h24) "Hm" else "hm")
        val text = DateTimeFormatter.ofPattern(pattern, locale).format(at.atZone(zone))
        // "3:55 pm", as in the approved design.
        return if (!h24 && locale.language == "en") text.lowercase(locale) else text
    }

    fun prayer(context: Context, prayer: Prayer, jumuah: Boolean = false, iftar: Boolean = false): String =
        context.getString(
            when {
                iftar -> R.string.prayer_iftar
                jumuah -> R.string.prayer_jumuah
                else -> when (prayer) {
                    Prayer.FAJR -> R.string.prayer_fajr
                    Prayer.SUNRISE -> R.string.prayer_sunrise
                    Prayer.DHUHR -> R.string.prayer_dhuhr
                    Prayer.ASR -> R.string.prayer_asr
                    Prayer.MAGHRIB -> R.string.prayer_maghrib
                    Prayer.ISHA -> R.string.prayer_isha
                }
            },
        )

    fun mode(context: Context, mode: AlertMode): String = context.getString(
        when (mode) {
            AlertMode.ADHAN -> R.string.mode_adhan
            AlertMode.CHIME -> R.string.mode_chime
            AlertMode.VIBRATE -> R.string.mode_vibrate
            AlertMode.SILENT -> R.string.mode_silent
            AlertMode.OFF -> R.string.mode_off
        },
    )

    fun locale(context: Context): Locale = context.resources.configuration.locales[0] ?: Locale.getDefault()

    private fun date(context: Context, skeleton: String, date: LocalDate): String {
        val locale = locale(context)
        return DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale).format(date)
    }

    /** "Sun 6 December". */
    fun date(context: Context, date: LocalDate) = date(context, "EEEdMMMM", date)

    fun shortDate(context: Context, date: LocalDate) = date(context, "EEEd", date)

    fun longDate(context: Context, date: LocalDate) = date(context, "dMMMM", date)

    /** "December 2026". */
    fun monthYear(context: Context, month: java.time.YearMonth): String {
        val locale = locale(context)
        return DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "LLLLy"), locale).format(month)
    }

    /** Without am or pm, for tables and widgets. */
    fun shortTime(context: Context, settings: Settings, at: Instant, zone: ZoneId): String =
        DateTimeFormatter.ofPattern(if (is24Hour(context, settings)) "HH:mm" else "h:mm", locale(context)).format(at.atZone(zone))

    fun hijri(context: Context, date: HijriDate): String =
        context.getString(R.string.hijri_date, date.day, context.getString(HIJRI_MONTHS[date.month - 1]), date.year)

    /** "1:13:48", or "13:48" in the last hour. */
    fun countdown(left: Duration): String {
        val seconds = ((left.toMillis() + 999) / 1000).coerceAtLeast(0)
        val h = seconds / 3600
        val m = seconds / 60 % 60
        val s = seconds % 60
        return if (h > 0) String.format(Locale.getDefault(), "%d:%02d:%02d", h, m, s)
        else String.format(Locale.getDefault(), "%d:%02d", m, s)
    }

    fun number(value: Double): String = NumberFormat.getIntegerInstance().format(value.roundToLong())

    private val HIJRI_MONTHS = intArrayOf(
        R.string.hijri_1, R.string.hijri_2, R.string.hijri_3, R.string.hijri_4, R.string.hijri_5, R.string.hijri_6,
        R.string.hijri_7, R.string.hijri_8, R.string.hijri_9, R.string.hijri_10, R.string.hijri_11, R.string.hijri_12,
    )
}
