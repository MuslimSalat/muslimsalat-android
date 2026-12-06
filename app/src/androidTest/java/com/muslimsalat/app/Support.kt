package com.muslimsalat.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.test.platform.app.InstrumentationRegistry
import com.muslimsalat.app.core.ApiParser
import com.muslimsalat.app.core.ParseResult
import com.muslimsalat.app.core.SavedPlace
import com.muslimsalat.app.core.Settings
import com.muslimsalat.app.core.TimeFormat
import com.muslimsalat.app.core.TimesData
import com.muslimsalat.app.data.AppState
import java.time.Instant
import java.time.LocalDateTime

/** Real answers from muslimsalat.com, the same files the unit tests read. */
object Saved {
    fun text(name: String): String =
        InstrumentationRegistry.getInstrumentation().context.assets.open(name).bufferedReader().use { it.readText() }

    fun times(name: String): TimesData = (ApiParser.parse(text(name)) as ParseResult.Ok).data

    val london by lazy { times("london-2027-02-01.json") }
    val dubai by lazy { times("dubai-2027-02-01.json") }

    fun at(data: TimesData, wallClock: String): Instant = data.instant(LocalDateTime.parse(wallClock))

    fun settings(query: String = "London") = Settings(
        setupDone = true,
        chosenPlace = SavedPlace(query, query, "", ""),
        timeFormat = TimeFormat.H12,
    )
}

/** A state the screens can change, as the repository would. */
class Held(initial: AppState) {
    var state by mutableStateOf(initial)
    fun update(change: (Settings) -> Settings) {
        state = state.copy(settings = change(state.settings))
    }
}
