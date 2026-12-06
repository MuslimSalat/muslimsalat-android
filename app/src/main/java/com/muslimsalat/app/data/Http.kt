package com.muslimsalat.app.data

import com.muslimsalat.app.BuildConfig
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

data class HttpAnswer(val code: Int, val body: String, val etag: String?)

fun interface Http {
    @Throws(IOException::class)
    fun get(url: String, headers: Map<String, String>): HttpAnswer
}

object UrlHttp : Http {
    override fun get(url: String, headers: Map<String, String>): HttpAnswer {
        val connection = URL(url).openConnection() as HttpURLConnection
        return try {
            connection.connectTimeout = 15_000
            connection.readTimeout = 30_000
            connection.setRequestProperty("Accept", "application/json")
            connection.setRequestProperty("User-Agent", "MuslimSalat-Android/${BuildConfig.VERSION_NAME}")
            headers.forEach { (name, value) -> connection.setRequestProperty(name, value) }
            val code = connection.responseCode
            val stream = if (code >= 400) connection.errorStream else connection.inputStream
            val body = if (code == 304) "" else stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            HttpAnswer(code, body, connection.getHeaderField("ETag"))
        } finally {
            connection.disconnect()
        }
    }
}
