package com.muslimsalat.app.core

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

object SettingsJson {
    fun write(s: Settings): String = JSONObject().apply {
        put("setupDone", s.setupDone)
        put("automatic", s.automaticLocation)
        s.deviceLat?.let { put("lat", it) }
        s.deviceLng?.let { put("lng", it) }
        s.chosenPlace?.let { put("place", place(it)) }
        put("saved", JSONArray(s.savedPlaces.map { place(it) }))
        s.method?.let { put("method", it) }
        s.methodName?.let { put("methodName", it) }
        put("asr", s.asr.name)
        put("modes", JSONObject().apply { s.modes.forEach { (p, m) -> put(p.name, m.name) } })
        put("reminder", s.reminderMinutes)
        put("volume", s.adhanVolume.toDouble())
        put("breakThrough", s.breakThrough)
        put("suhoor", s.suhoorMinutes)
        put("imsakAlert", s.imsakAlert)
        put("imsakMode", s.imsakMode.name)
        put("hijriAdjust", s.hijriAdjust)
        put("timeFormat", s.timeFormat.name)
        put("theme", s.theme.name)
        put("countdown", s.ongoingCountdown)
    }.toString()

    /** Unreadable or missing values fall back to the defaults. */
    fun read(text: String?): Settings {
        val d = Settings()
        if (text.isNullOrBlank()) return d
        return try {
            val o = JSONObject(text)
            val modes = o.optJSONObject("modes")
            val saved = o.optJSONArray("saved")
            Settings(
                setupDone = o.optBoolean("setupDone", false),
                automaticLocation = o.optBoolean("automatic", false),
                deviceLat = if (o.has("lat")) o.getDouble("lat") else null,
                deviceLng = if (o.has("lng")) o.getDouble("lng") else null,
                chosenPlace = o.optJSONObject("place")?.let { place(it) },
                savedPlaces = saved?.let { a -> (0 until a.length()).mapNotNull { place(a.getJSONObject(it)) } }.orEmpty(),
                method = o.optString("method").ifBlank { null },
                methodName = o.optString("methodName").ifBlank { null },
                asr = enum(o.optString("asr"), d.asr),
                modes = Prayer.entries.associateWith { enum(modes?.optString(it.name), d.modes.getValue(it)) },
                reminderMinutes = o.optInt("reminder", d.reminderMinutes),
                adhanVolume = o.optDouble("volume", d.adhanVolume.toDouble()).toFloat().coerceIn(0f, 1f),
                breakThrough = o.optBoolean("breakThrough", d.breakThrough),
                suhoorMinutes = o.optInt("suhoor", d.suhoorMinutes),
                imsakAlert = o.optBoolean("imsakAlert", d.imsakAlert),
                imsakMode = enum(o.optString("imsakMode"), d.imsakMode),
                hijriAdjust = o.optInt("hijriAdjust", 0).coerceIn(-2, 2),
                timeFormat = enum(o.optString("timeFormat"), d.timeFormat),
                theme = enum(o.optString("theme"), d.theme),
                ongoingCountdown = o.optBoolean("countdown", false),
            )
        } catch (_: JSONException) {
            d
        }
    }

    private fun place(p: SavedPlace) =
        JSONObject().put("query", p.query).put("city", p.city).put("state", p.state).put("country", p.country)

    private fun place(o: JSONObject): SavedPlace? =
        o.optString("query").ifBlank { null }?.let { SavedPlace(it, o.optString("city"), o.optString("state"), o.optString("country")) }

    private inline fun <reified T : Enum<T>> enum(name: String?, fallback: T): T =
        enumValues<T>().firstOrNull { it.name == name } ?: fallback
}
