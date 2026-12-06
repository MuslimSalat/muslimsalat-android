package com.muslimsalat.app.data

import org.json.JSONArray
import org.json.JSONException

data class Method(val id: String, val name: String, val verified: Boolean, val summary: String)

object Methods {
    fun parse(body: String): List<Method> = try {
        val list = JSONArray(body)
        (0 until list.length()).mapNotNull { i ->
            val m = list.getJSONObject(i)
            val settings = m.optJSONArray("settings")
            val angles = (0 until (settings?.length() ?: 0))
                .map { settings!!.getJSONObject(it) }
                .filter { it.optString("label") == "Fajr" || it.optString("label") == "Isha" }
                .joinToString(" · ") { "${it.optString("label")} ${it.optString("value")}" }
            if (m.optString("id").isBlank()) null
            else Method(m.optString("id"), m.optString("name"), m.optBoolean("verified"), angles)
        }
    } catch (_: JSONException) {
        emptyList()
    }
}
