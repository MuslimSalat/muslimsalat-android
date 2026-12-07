package com.muslimsalat.app.core

import java.net.URLEncoder
import java.time.LocalDate

/**
 * The links people send: the website's own page for their place, whose preview picture
 * (a day, or a month's calendar) WhatsApp and the like draw by themselves. The place,
 * the method and the Asr rule go exactly as the website's share links carry them
 * (`v5/internal/web/preview.go`); method and asr only when the user chose them.
 */
object Share {
    const val SITE = "https://muslimsalat.com"

    private fun link(site: String, settings: Settings, date: LocalDate, suffix: String, calendar: Boolean): String? {
        val path = Fetch.placePath(settings) ?: return null
        val query = buildList {
            add("d=$date")
            settings.method?.let { add("method=" + URLEncoder.encode(it, "UTF-8")) }
            settings.asr.param?.let { add("asr=$it") }
            if (calendar) add("view=calendar")
        }.joinToString("&")
        return "$site/$path$suffix?$query" + if (calendar) "#month" else ""
    }

    /** One day's times. [date] is the day at the place. */
    fun day(settings: Settings, date: LocalDate, site: String = SITE) = link(site, settings, date, "", false)

    /** The month's calendar. */
    fun month(settings: Settings, date: LocalDate, site: String = SITE) = link(site, settings, date, "", true)

    /** The Ramadan timetable. */
    fun ramadan(settings: Settings, date: LocalDate, site: String = SITE) = link(site, settings, date, "/ramadan", false)
}
