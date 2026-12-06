package com.muslimsalat.app.data

import com.muslimsalat.app.core.ApiParser
import com.muslimsalat.app.core.CacheInfo
import com.muslimsalat.app.core.ParseResult
import com.muslimsalat.app.core.TimesData
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.time.Instant

data class CachedTimes(val info: CacheInfo, val data: TimesData)

/** The server's own answers, kept whole, so every alert can be scheduled with no network. */
class TimesCache(private val file: File) {
    fun read(): CachedTimes? = try {
        if (!file.exists()) {
            null
        } else {
            val o = JSONObject(file.readText())
            val bodies = o.getJSONArray("responses")
            val parts = (0 until bodies.length()).mapNotNull { (ApiParser.parse(bodies.getString(it)) as? ParseResult.Ok)?.data }
            ApiParser.merge(parts)?.let { data ->
                CachedTimes(
                    CacheInfo(
                        o.getString("requestKey"),
                        Instant.ofEpochMilli(o.getLong("fetchedAt")),
                        o.optString("dataVersion").ifBlank { null },
                        o.getString("deviceZone"),
                    ),
                    data,
                )
            }
        }
    } catch (_: IOException) {
        null
    } catch (_: JSONException) {
        null
    }

    @Throws(IOException::class)
    fun write(info: CacheInfo, bodies: List<String>) {
        val o = JSONObject()
            .put("requestKey", info.requestKey)
            .put("fetchedAt", info.fetchedAt.toEpochMilli())
            .put("dataVersion", info.dataVersion.orEmpty())
            .put("deviceZone", info.deviceZone)
            .put("responses", JSONArray(bodies))
        val next = File(file.path + ".new")
        next.writeText(o.toString())
        if (!next.renameTo(file)) throw IOException("could not replace the times cache")
    }
}
