package com.muslimsalat.app.data

import android.content.Context
import androidx.core.content.edit
import com.muslimsalat.app.Config
import com.muslimsalat.app.core.ApiParser
import com.muslimsalat.app.core.AppsInfo
import com.muslimsalat.app.core.CacheInfo
import com.muslimsalat.app.core.Fetch
import com.muslimsalat.app.core.ParseResult
import com.muslimsalat.app.core.Qibla
import com.muslimsalat.app.core.SavedPlace
import com.muslimsalat.app.core.Settings
import com.muslimsalat.app.core.SettingsJson
import com.muslimsalat.app.core.TimesData
import com.muslimsalat.app.core.UpdateMemory
import com.muslimsalat.app.core.Updates
import com.muslimsalat.app.core.coordinates
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.net.URLEncoder
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class AppState(
    val settings: Settings = Settings(),
    val data: TimesData? = null,
    val cache: CacheInfo? = null,
    val loading: Boolean = false,
    /** The last attempt could not reach the server; the saved times stay in use. */
    val offline: Boolean = false,
    /** The server does not know the place asked for. */
    val notFound: Boolean = false,
    val apps: AppsInfo? = null,
    val memory: UpdateMemory = UpdateMemory(),
)

/** The answer to a city search, shown for the user to confirm. */
sealed interface Lookup {
    data class Found(val data: TimesData) : Lookup
    data object NotFound : Lookup
    data object Offline : Lookup
}

class Repository(
    context: Context,
    private val scope: CoroutineScope,
    private val http: Http = UrlHttp,
    private val apiBase: String = Config.API_BASE,
    private val appsUrl: String = Config.APPS_URL,
    prefsName: String = "muslimsalat",
    private val now: () -> Instant = Instant::now,
    /** Called after anything that changes what should be scheduled or shown. */
    private val onChange: () -> Unit = {},
) {
    private val prefs = context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
    private val timesCache = TimesCache(File(context.filesDir, "$prefsName-times.json"))
    private val methodsFile = File(context.filesDir, "$prefsName-methods.json")
    private val fetching = Mutex()

    private val _state: MutableStateFlow<AppState>
    val state: StateFlow<AppState>

    init {
        val cached = timesCache.read()
        _state = MutableStateFlow(
            AppState(
                settings = SettingsJson.read(prefs.getString(SETTINGS, null)),
                data = cached?.data,
                cache = cached?.info,
                apps = prefs.getString(APPS_BODY, null)?.let { Updates.parse(it, Config.PLATFORM) },
                memory = UpdateMemory(prefs.getString(DISMISSED, null), prefs.getString(NOTICE, null)),
            ),
        )
        state = _state.asStateFlow()
    }

    val current: AppState get() = _state.value

    /** Saves the settings at once, then refetches in the background if they ask for other times. */
    fun update(transform: (Settings) -> Settings) {
        var changed = false
        synchronized(this) {
            val old = _state.value.settings
            val new = transform(old)
            if (new != old) {
                prefs.edit { putString(SETTINGS, SettingsJson.write(new)) }
                _state.update { it.copy(settings = new, notFound = false) }
                changed = true
            }
        }
        if (!changed) return
        onChange()
        scope.launch { refresh() }
    }

    /** Where the device is. Times are refetched only after a move of more than a few kilometres. */
    fun deviceAt(lat: Double, lng: Double) {
        val s = current.settings
        if (!Qibla.moved(s.deviceLat, s.deviceLng, lat, lng)) return
        // Rounded as it is sent, so what is stored is exactly what was asked for.
        val (a, b) = coordinates(lat, lng).split(",").map { it.toDouble() }
        update { it.copy(deviceLat = a, deviceLng = b) }
    }

    /** The user turned automatic location on, and this is where the device is. */
    fun useDevice(lat: Double, lng: Double) {
        val (a, b) = coordinates(lat, lng).split(",").map { it.toDouble() }
        update { s ->
            val moved = Qibla.moved(s.deviceLat, s.deviceLng, a, b)
            s.copy(automaticLocation = true, deviceLat = if (moved) a else s.deviceLat, deviceLng = if (moved) b else s.deviceLng)
        }
    }

    /** Fetches a month of times and the next one, if the cache no longer answers. */
    suspend fun refresh(force: Boolean = false): Boolean = fetching.withLock {
        withContext(Dispatchers.IO) {
            val at = now()
            val s = current
            val zone = ZoneId.systemDefault().id
            if (!force && !Fetch.needed(s.cache, s.data, s.settings, s.apps?.dataVersion, zone, at)) return@withContext true
            val key = s.settings.requestKey() ?: return@withContext false
            _state.update { it.copy(loading = true) }
            val today = s.data?.dateAt(at) ?: LocalDate.now()
            val bodies = mutableListOf<String>()
            val parts = mutableListOf<TimesData>()
            var notFound = false
            var failed = false
            for (date in Fetch.monthDates(today)) {
                val url = Fetch.monthUrl(apiBase, s.settings, date) ?: break
                try {
                    val answer = http.get(url, apiHeaders())
                    when (val result = ApiParser.parse(answer.body)) {
                        is ParseResult.Ok -> {
                            bodies += answer.body
                            parts += result.data
                        }
                        is ParseResult.NotFound -> notFound = true
                        ParseResult.Invalid -> failed = true
                    }
                } catch (_: IOException) {
                    failed = true
                }
                if (failed || notFound) break
            }
            val data = if (failed || notFound) null else ApiParser.merge(parts)
            if (data == null) {
                _state.update { it.copy(loading = false, offline = failed, notFound = notFound) }
                return@withContext false
            }
            val info = CacheInfo(key, at, s.apps?.dataVersion, zone)
            try {
                timesCache.write(info, bodies)
            } catch (_: IOException) {
                // The times are still good in memory; the next launch fetches again.
            }
            _state.update { it.copy(data = data, cache = info, loading = false, offline = false, notFound = false) }
            onChange()
            true
        }
    }

    suspend fun lookUp(query: String): Lookup = withContext(Dispatchers.IO) {
        // No method and no asr: a search shows the local mosque's own times.
        val asked = Settings(chosenPlace = SavedPlace(query.trim(), "", "", ""))
        val url = Fetch.monthUrl(apiBase, asked, LocalDate.now())?.replace("/monthly.json", "/daily.json")
            ?: return@withContext Lookup.NotFound
        try {
            when (val result = ApiParser.parse(http.get(url, apiHeaders()).body)) {
                is ParseResult.Ok -> Lookup.Found(result.data)
                is ParseResult.NotFound -> Lookup.NotFound
                ParseResult.Invalid -> Lookup.Offline
            }
        } catch (_: IOException) {
            Lookup.Offline
        }
    }

    suspend fun methods(): List<Method> = withContext(Dispatchers.IO) {
        val saved = if (methodsFile.exists()) Methods.parse(methodsFile.readText()) else emptyList()
        val fresh = now().toEpochMilli() - methodsFile.lastModified() < WEEK
        if (saved.isNotEmpty() && fresh) return@withContext saved
        try {
            val body = http.get("$apiBase/api/methods.json", apiHeaders()).body
            val list = Methods.parse(body)
            if (list.isNotEmpty()) methodsFile.writeText(body)
            list.ifEmpty { saved }
        } catch (_: IOException) {
            saved
        }
    }

    /** SPEC section 7. Silent when anything goes wrong; never in the way of an alert. */
    suspend fun checkApps() = withContext(Dispatchers.IO) {
        try {
            val etag = prefs.getString(APPS_ETAG, null)
            val headers = if (etag != null && prefs.contains(APPS_BODY)) mapOf("If-None-Match" to etag) else emptyMap()
            val answer = http.get(appsUrl, headers)
            if (answer.code == 200) {
                val info = Updates.parse(answer.body, Config.PLATFORM)
                if (info != null) {
                    val before = current.apps?.dataVersion
                    prefs.edit {
                        putString(APPS_BODY, answer.body)
                        putString(APPS_ETAG, answer.etag)
                    }
                    if (before != null && before != info.dataVersion) methodsFile.delete()
                    _state.update { it.copy(apps = info) }
                }
            }
        } catch (_: IOException) {
            // Tried again at the next launch.
        }
    }

    fun dismissUpdate(version: String) {
        prefs.edit { putString(DISMISSED, version) }
        _state.update { it.copy(memory = it.memory.copy(dismissedVersion = version)) }
    }

    fun seeNotice(id: String) {
        prefs.edit { putString(NOTICE, id) }
        _state.update { it.copy(memory = it.memory.copy(seenNotice = id)) }
    }

    private fun apiHeaders() = mapOf("X-API-Key" to Config.API_KEY)

    private companion object {
        const val SETTINGS = "settings"
        const val APPS_BODY = "apps.body"
        const val APPS_ETAG = "apps.etag"
        const val DISMISSED = "update.dismissed"
        const val NOTICE = "notice.seen"
        const val WEEK = 7 * 24 * 3600_000L
    }
}
