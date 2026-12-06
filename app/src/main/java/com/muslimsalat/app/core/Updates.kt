package com.muslimsalat.app.core

import org.json.JSONException
import org.json.JSONObject

data class Notice(val id: String, val text: String, val url: String)

/** This platform's part of /api/apps.json (SPEC section 7). */
data class AppsInfo(
    val dataVersion: String,
    val notice: Notice?,
    val latest: String,
    val minimum: String,
    val storeUrl: String,
    val message: String,
)

data class UpdateMemory(val dismissedVersion: String? = null, val seenNotice: String? = null)

/** At most one banner shows, the highest of these. */
sealed interface Banner {
    data object AlarmPermission : Banner
    data class UpdateRequired(val message: String) : Banner
    data class NoticeBanner(val notice: Notice) : Banner
    data class UpdateAvailable(val version: String, val message: String) : Banner
    data object Offline : Banner
}

object Updates {
    /** null when the body is not apps.json (the check then does nothing). */
    fun parse(body: String, platform: String = "android"): AppsInfo? = try {
        val root = JSONObject(body)
        val mine = root.optJSONObject("platforms")?.optJSONObject(platform)
        val version = root.optString("data_version")
        if (mine == null || version.isBlank()) {
            null
        } else {
            val notice = root.optJSONObject("notice")?.let {
                if (it.optString("id").isBlank() || it.optString("text").isBlank()) null
                else Notice(it.optString("id"), it.optString("text"), it.optString("url"))
            }
            AppsInfo(
                version, notice, mine.optString("latest"), mine.optString("minimum"),
                mine.optString("store_url"), mine.optString("message"),
            )
        }
    } catch (_: JSONException) {
        null
    }

    /** Numeric, part by part: 1.10.0 is newer than 1.9.0. */
    fun compare(a: String, b: String): Int {
        fun parts(v: String) = v.trim().split(".").map { p -> p.takeWhile { it.isDigit() }.toIntOrNull() ?: 0 }
        val x = parts(a)
        val y = parts(b)
        for (i in 0 until maxOf(x.size, y.size)) {
            val c = x.getOrElse(i) { 0 }.compareTo(y.getOrElse(i) { 0 })
            if (c != 0) return c
        }
        return 0
    }

    fun belowMinimum(installed: String, info: AppsInfo?) =
        info != null && info.minimum.isNotBlank() && compare(installed, info.minimum) < 0

    fun newer(installed: String, info: AppsInfo?) =
        info != null && info.latest.isNotBlank() && compare(info.latest, installed) > 0

    fun banner(
        alarmDenied: Boolean,
        installed: String,
        info: AppsInfo?,
        memory: UpdateMemory,
        offline: Boolean,
    ): Banner? = when {
        alarmDenied -> Banner.AlarmPermission
        belowMinimum(installed, info) -> Banner.UpdateRequired(info!!.message)
        info?.notice != null && info.notice.id != memory.seenNotice -> Banner.NoticeBanner(info.notice)
        newer(installed, info) && info!!.latest != memory.dismissedVersion -> Banner.UpdateAvailable(info.latest, info.message)
        offline -> Banner.Offline
        else -> null
    }
}
