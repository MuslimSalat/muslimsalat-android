package com.muslimsalat.app.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.muslimsalat.app.R
import com.muslimsalat.app.core.Prayer
import com.muslimsalat.app.core.SavedPlace
import com.muslimsalat.app.core.TimesData
import com.muslimsalat.app.data.AppState
import com.muslimsalat.app.data.Lookup
import kotlinx.coroutines.launch

private data class Search(val query: String, val result: Lookup?)

private fun placeFrom(query: String, data: TimesData) =
    SavedPlace(query, data.meta.city.ifBlank { query }, data.meta.state, data.meta.country)

/**
 * Choosing where the user is. A search is confirmed ("city, state, country" and whose
 * times) before it is used. Refusing location never blocks: search is always here.
 */
@Composable
fun LocationScreen(
    state: AppState,
    update: Update,
    lookUp: suspend (String) -> Lookup,
    useAutomatic: () -> Unit,
    locationOff: Boolean,
    chosen: () -> Unit,
    onBack: (() -> Unit)?,
    focusSearch: Boolean = false,
) {
    val p = LocalPalette.current
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    var query by rememberSaveable { mutableStateOf("") }
    var search by remember { mutableStateOf<Search?>(null) }
    var forget by remember { mutableStateOf<SavedPlace?>(null) }
    val field = remember { FocusRequester() }
    LaunchedEffect(focusSearch) { if (focusSearch) field.requestFocus() }

    fun find() {
        val asked = query.trim()
        if (asked.isEmpty()) return
        focus.clearFocus()
        search = Search(asked, null)
        scope.launch {
            val result = lookUp(asked)
            if (search?.query == asked) search = Search(asked, result)
        }
    }

    fun use(place: SavedPlace) {
        update { it.copy(automaticLocation = false, chosenPlace = place) }
        chosen()
    }

    fun save(place: SavedPlace) =
        update { s -> s.copy(savedPlaces = (s.savedPlaces.filterNot { it.query.equals(place.query, true) } + place)) }

    Page(stringResource(R.string.location), onBack) {
        if (locationOff) Notice(Icons.pin, stringResource(R.string.location_off_title), stringResource(R.string.location_off_text))
        Row(
            Modifier.fillMaxWidth().heightIn(min = 54.dp).background(p.card, Pill).border(2.dp, p.gold, Pill).padding(start = 16.dp, end = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Glyph(Icons.search, 20.dp, p.muted)
            TextEntry(query, { query = it }, stringResource(R.string.city), Modifier.weight(1f).focusRequester(field).testTag("city"), ::find)
            AppButton(stringResource(R.string.search), ::find, height = 42.dp)
        }
        val found = search
        if (found != null) {
            when (val result = found.result) {
                null -> Txt(stringResource(R.string.searching), color = p.muted)
                is Lookup.Found -> FoundPlace(state, found.query, result.data, ::use, ::save)
                Lookup.NotFound -> Panel(spacing = 6.dp) {
                    Txt(stringResource(R.string.not_found_title, found.query), Type.row)
                    Txt(stringResource(R.string.not_found_text), Type.body, p.muted)
                }
                Lookup.Offline -> Panel(spacing = 6.dp) {
                    Txt(stringResource(R.string.search_offline_title), Type.row)
                    Txt(stringResource(R.string.search_offline_text), Type.body, p.muted)
                }
            }
        }
        ListPanel {
            val automatic = state.settings.automaticLocation
            val city = state.data?.meta?.city.orEmpty()
            SwitchLine(
                stringResource(R.string.asr_automatic),
                if (automatic && city.isNotBlank()) stringResource(R.string.automatic_checked, city) else stringResource(R.string.automatic_about),
                automatic,
                { on -> if (on) useAutomatic() else update { it.copy(automaticLocation = false, chosenPlace = currentPlace(state) ?: it.chosenPlace) } },
                last = true,
            )
        }
        val saved = state.settings.savedPlaces
        if (saved.isNotEmpty()) {
            SectionLabel(stringResource(R.string.saved_places))
            ListPanel {
                saved.forEachIndexed { i, place ->
                    SavedLine(
                        place,
                        inUse = !state.settings.automaticLocation && state.settings.chosenPlace?.query.equals(place.query, true),
                        last = i == saved.lastIndex,
                        use = { use(place) },
                        forget = { forget = place },
                    )
                }
            }
        }
    }

    forget?.let { place ->
        AlertDialog(
            onDismissRequest = { forget = null },
            containerColor = p.card,
            title = { Txt(stringResource(R.string.remove_place, place.city), Type.heading(20)) },
            confirmButton = {
                AppButton(stringResource(R.string.remove), {
                    update { s -> s.copy(savedPlaces = s.savedPlaces - place) }
                    forget = null
                })
            },
            dismissButton = { AppButton(stringResource(R.string.cancel), { forget = null }, look = ButtonLook.TEXT) },
        )
    }
}

private fun currentPlace(state: AppState): SavedPlace? {
    val data = state.data ?: return null
    if (data.meta.city.isBlank()) return null
    // Sent as the city's name, so its local mosque keeps matching.
    return SavedPlace(listOf(data.meta.city, data.meta.country).filter { it.isNotBlank() }.joinToString(", "), data.meta.city, data.meta.state, data.meta.country)
}

@Composable
private fun FoundPlace(state: AppState, query: String, data: TimesData, use: (SavedPlace) -> Unit, save: (SavedPlace) -> Unit) {
    val p = LocalPalette.current
    val context = LocalContext.current
    val place = placeFrom(query, data)
    val saved = state.settings.savedPlaces.any { it.query.equals(query, true) }
    Panel(border = p.goldLine, spacing = 4.dp, modifier = Modifier.testTag("result")) {
        Txt(stringResource(R.string.found).uppercase(), Type.label, p.goldText)
        Txt(place.city, Type.heading(24))
        if (place.region.isNotBlank()) Txt(place.region, Type.body, p.muted)
        if (data.meta.methodName.isNotBlank()) Txt(stringResource(R.string.times_of, data.meta.methodName), Type.smallBold, p.goldText)
        val today = data.days[data.dateAt(java.time.Instant.now())] ?: data.days.values.minByOrNull { it.date }
        val parts = listOf(Prayer.FAJR, Prayer.MAGHRIB).mapNotNull { prayer ->
            today?.time(prayer)?.let { "${Words.prayer(context, prayer)} ${Words.time(context, state.settings, data.instant(it), data.meta.zone)}" }
        }
        if (parts.isNotEmpty()) Txt(stringResource(R.string.today_times, parts.joinToString(" · ")), Type.small, p.muted)
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AppButton(stringResource(R.string.use_this_place), {
                save(place)
                use(place)
            })
            AppButton(stringResource(if (saved) R.string.saved else R.string.save), { save(place) }, look = ButtonLook.LINE, icon = if (saved) Icons.check else Icons.plus, enabled = !saved)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SavedLine(place: SavedPlace, inUse: Boolean, last: Boolean, use: () -> Unit, forget: () -> Unit) {
    val p = LocalPalette.current
    val remove = stringResource(R.string.remove)
    val region = if (inUse) listOf(place.region, stringResource(R.string.in_use_lower)).filter { it.isNotBlank() }.joinToString(" · ") else place.region
    Line(
        place.city, region, icon = Icons.pin, last = last,
        modifier = Modifier.focusRing().combinedClickable(onClick = use, onLongClick = forget, onLongClickLabel = remove),
        right = { if (inUse) Glyph(Icons.check, 20.dp, p.ok) else Glyph(Icons.chevron, 18.dp, p.muted) },
    )
}
