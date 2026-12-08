package com.muslimsalat.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.muslimsalat.app.R
import com.muslimsalat.app.core.AlertMode
import com.muslimsalat.app.core.AsrChoice
import com.muslimsalat.app.core.ImsakMode
import com.muslimsalat.app.core.Prayer
import com.muslimsalat.app.core.REMINDER_CHOICES
import com.muslimsalat.app.core.SUHOOR_CHOICES
import com.muslimsalat.app.core.Settings
import com.muslimsalat.app.core.ThemeChoice
import com.muslimsalat.app.core.TimeFormat
import com.muslimsalat.app.data.AppState
import com.muslimsalat.app.data.Method
import com.muslimsalat.app.glasses.GlassesHook
import kotlin.math.roundToInt

typealias Update = ((Settings) -> Settings) -> Unit

/** A settings page: title, back, and a column that scrolls and stays readable on wide windows. */
@Composable
fun Page(title: String, onBack: (() -> Unit)?, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(Modifier.readable(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            TopBar(title, onBack)
            content()
        }
    }
}

@Composable
fun ListPanel(modifier: Modifier = Modifier, border: Color = LocalPalette.current.line, content: @Composable ColumnScope.() -> Unit) =
    Panel(modifier, PaddingValues(0.dp), border, content = content)

@Composable
private fun alertsSummary(settings: Settings): String {
    val context = LocalContext.current
    val modes = Prayer.entries.filter { it.isPrayer }.groupingBy { settings.mode(it) }.eachCount()
    val parts = modes.entries.sortedBy { it.key.ordinal }.map { "${Words.mode(context, it.key)} ${it.value}" }
    val sunrise = "${Words.prayer(context, Prayer.SUNRISE)} ${Words.mode(context, settings.mode(Prayer.SUNRISE)).lowercase()}"
    return (parts + sunrise).joinToString(" · ")
}

@Composable
fun methodSummary(state: AppState): String {
    val chosen = state.settings.method
    val whose = state.data?.meta?.methodName.orEmpty()
    return if (chosen != null) {
        state.settings.methodName ?: chosen
    } else {
        stringResource(R.string.automatic_mosque) + if (whose.isBlank()) "" else "\n" + stringResource(R.string.times_of, whose)
    }
}

@Composable
fun locationSummary(state: AppState): String {
    val name = state.data?.meta?.city?.ifBlank { null } ?: state.settings.chosenPlace?.city
    return listOfNotNull(name, if (state.settings.automaticLocation) stringResource(R.string.automatic_lower) else null)
        .joinToString(" · ")
        .ifEmpty { stringResource(R.string.choose_place) }
}

@Composable
fun AsrSetting(settings: Settings, update: Update) {
    val p = LocalPalette.current
    Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
        Txt(stringResource(R.string.prayer_asr), Type.bodyBold)
        Gap(8.dp)
        Segmented(
            listOf(stringResource(R.string.asr_automatic), stringResource(R.string.asr_standard), stringResource(R.string.asr_hanafi)),
            settings.asr.ordinal,
            { choice -> update { it.copy(asr = AsrChoice.entries[choice]) } },
            Modifier.testTag("asr"),
        )
        Txt(
            stringResource(
                when (settings.asr) {
                    AsrChoice.AUTO -> R.string.asr_automatic_about
                    AsrChoice.STANDARD -> R.string.asr_standard_about
                    AsrChoice.HANAFI -> R.string.asr_hanafi_about
                },
            ),
            Type.tiny, p.muted, Modifier.padding(top = 6.dp),
        )
    }
}

@Composable
fun SettingsList(state: AppState, update: Update, open: (Route) -> Unit, selected: Route? = null, onBack: (() -> Unit)? = null) {
    val settings = state.settings
    val context = LocalContext.current
    Page(stringResource(R.string.settings), onBack) {
        SectionLabel(stringResource(R.string.section_times))
        ListPanel {
            Line(stringResource(R.string.location), locationSummary(state), icon = Icons.pin, onClick = { open(Route.LOCATION) }, selected = selected == Route.LOCATION)
            Line(stringResource(R.string.method), methodSummary(state), icon = Icons.today, onClick = { open(Route.METHOD) }, selected = selected == Route.METHOD)
            AsrSetting(settings, update)
        }
        SectionLabel(stringResource(R.string.section_alerts))
        ListPanel {
            Line(stringResource(R.string.alerts), alertsSummary(settings), icon = Icons.sound, onClick = { open(Route.ALERTS) }, selected = selected == Route.ALERTS)
            val suhoor = if (settings.suhoorMinutes > 0) stringResource(R.string.suhoor_summary, settings.suhoorMinutes) else stringResource(R.string.suhoor_off)
            Line(stringResource(R.string.hijri_9), suhoor, icon = Icons.moon, onClick = { open(Route.RAMADAN) }, last = !GlassesHook.AVAILABLE, selected = selected == Route.RAMADAN)
            GlassesHook.SettingsRow(selected == Route.GLASSES) { open(Route.GLASSES) }
        }
        SectionLabel(stringResource(R.string.section_app))
        ListPanel {
            val format = stringResource(if (Words.is24Hour(context, settings)) R.string.hours_24 else R.string.hours_12)
            val theme = stringResource(
                when (settings.theme) {
                    ThemeChoice.SYSTEM -> R.string.theme_system_long
                    ThemeChoice.LIGHT -> R.string.theme_light_long
                    ThemeChoice.DARK -> R.string.theme_dark_long
                },
            )
            Line(stringResource(R.string.display), "$format · $theme", icon = Icons.gear, onClick = { open(Route.DISPLAY) }, selected = selected == Route.DISPLAY, minHeight = 52.dp)
            Line(stringResource(R.string.widgets_countdown), stringResource(R.string.widgets_countdown_about), icon = Icons.today, onClick = { open(Route.DISPLAY) }, minHeight = 52.dp)
            Line(
                stringResource(R.string.language),
                stringResource(R.string.follow_system_in, Words.locale(context).getDisplayLanguage(Words.locale(context))),
                icon = Icons.compass, onClick = { if (!context.openLanguageSettings()) open(Route.DISPLAY) }, minHeight = 52.dp,
            )
            Line(stringResource(R.string.about_privacy), icon = Icons.lock, onClick = { open(Route.ABOUT) }, last = true, selected = selected == Route.ABOUT, minHeight = 52.dp)
        }
    }
}

@Composable
private fun RadioLine(title: String, sub: String, on: Boolean, onClick: () -> Unit, last: Boolean = false) {
    val p = LocalPalette.current
    Line(
        title, sub, last = last, minHeight = 62.dp,
        modifier = Modifier.focusRing().selectable(on, role = Role.RadioButton, onClick = onClick),
        right = {
            Box(Modifier.size(22.dp).border(2.dp, if (on) p.gold else p.muted, CircleShape), Alignment.Center) {
                if (on) Box(Modifier.size(12.dp).background(p.gold, CircleShape))
            }
        },
    )
}

@Composable
fun TextEntry(value: String, onChange: (String) -> Unit, hint: String, modifier: Modifier = Modifier, onDone: () -> Unit = {}) {
    val p = LocalPalette.current
    BasicTextField(
        value, onChange,
        modifier.semantics { contentDescription = hint },
        textStyle = Type.large.copy(color = p.ink),
        singleLine = true,
        cursorBrush = SolidColor(p.gold),
        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Search),
        keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSearch = { onDone() }),
        decorationBox = { field ->
            Box(contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty()) Txt(hint, Type.large, p.muted)
                field()
            }
        },
    )
}

/** Automatic (the local mosque) is the default and always one tap away. */
@Composable
fun MethodScreen(state: AppState, update: Update, methods: suspend () -> List<Method>, onBack: (() -> Unit)?) {
    val p = LocalPalette.current
    val list by produceState<List<Method>?>(null) { value = methods() }
    var filter by rememberSaveable { mutableStateOf("") }
    val chosen = state.settings.method
    val automatic: () -> Unit = { update { it.copy(method = null, methodName = null) } }
    Page(stringResource(R.string.method), onBack) {
        if (chosen != null) {
            Notice(
                Icons.warn, stringResource(R.string.method_replaces_title),
                stringResource(R.string.method_replaces_text, state.settings.methodName ?: chosen),
                actions = { AppButton(stringResource(R.string.back_to_automatic), automatic, height = 44.dp) },
            )
        }
        ListPanel(border = if (chosen == null) p.goldLine else p.line) {
            val now = state.data?.meta?.methodName.orEmpty()
            RadioLine(
                stringResource(R.string.automatic_mosque),
                if (chosen == null && now.isNotBlank()) stringResource(R.string.recommended_now, now) else stringResource(R.string.recommended),
                chosen == null, automatic, last = true,
            )
        }
        Row(
            Modifier.fillMaxWidth().heightIn(min = 50.dp).background(p.card, Pill).border(1.dp, p.line, Pill).padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Glyph(Icons.search, 20.dp, p.muted)
            TextEntry(filter, { filter = it }, stringResource(R.string.filter_methods), Modifier.weight(1f))
        }
        val all = list
        when {
            all == null -> Txt(stringResource(R.string.getting_methods), color = p.muted)
            all.isEmpty() -> Txt(stringResource(R.string.methods_unavailable), color = p.muted)
            else -> {
                val shown = all.filter { it.name.contains(filter.trim(), ignoreCase = true) }
                if (shown.isNotEmpty()) {
                    ListPanel {
                        shown.forEachIndexed { i, method ->
                            val about = when {
                                method.id == chosen -> stringResource(R.string.in_use)
                                method.summary.isNotEmpty() -> method.summary + if (method.verified) " · " + stringResource(R.string.verified) else ""
                                else -> stringResource(R.string.from_methods_list)
                            }
                            RadioLine(method.name, about, method.id == chosen, { update { it.copy(method = method.id, methodName = method.name) } }, i == shown.lastIndex)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeChip(prayer: String, mode: AlertMode, choices: List<AlertMode>, onChoose: (AlertMode) -> Unit, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    val context = LocalContext.current
    var open by remember { mutableStateOf(false) }
    val label = stringResource(R.string.alert_for, prayer, Words.mode(context, mode))
    Box(modifier) {
        Row(
            Modifier.heightIn(min = 40.dp).tap(Pill, label = label) { open = true }
                .background(p.card2, Pill).border(1.dp, p.line, Pill).padding(start = 12.dp, end = 10.dp)
                .semantics(mergeDescendants = true) { contentDescription = label },
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Glyph(Icons.mode(mode), 16.dp)
            Txt(Words.mode(context, mode), Type.smallBold)
            Glyph(Icons.down, 14.dp, p.muted)
        }
        DropdownMenu(open, { open = false }, containerColor = p.card2) {
            choices.forEach { choice ->
                DropdownMenuItem(
                    text = { Txt(Words.mode(context, choice)) },
                    leadingIcon = { Glyph(Icons.mode(choice), 18.dp) },
                    onClick = {
                        open = false
                        onChoose(choice)
                    },
                )
            }
        }
    }
}

fun choicesFor(prayer: Prayer): List<AlertMode> =
    if (prayer.isPrayer) AlertMode.entries else listOf(AlertMode.OFF, AlertMode.SILENT)

@Composable
fun AlertsScreen(state: AppState, update: Update, permissions: Permissions, health: () -> Unit, test: () -> Unit, onBack: (() -> Unit)?) {
    val p = LocalPalette.current
    val context = LocalContext.current
    val settings = state.settings
    var testing by remember { mutableStateOf(false) }
    Page(stringResource(R.string.alerts), onBack) {
        ListPanel {
            val common = Prayer.entries.filter { it.isPrayer }.map { settings.mode(it) }.distinct().singleOrNull()
            Line(stringResource(R.string.set_all), stringResource(R.string.set_all_about), minHeight = 54.dp, right = {
                ModeChip(stringResource(R.string.set_all), common ?: AlertMode.ADHAN, AlertMode.entries, { mode -> update { it.withAllModes(mode) } }, Modifier.testTag("set-all"))
            })
            Prayer.entries.forEach { prayer ->
                val name = Words.prayer(context, prayer)
                Line(
                    name, if (prayer.isPrayer) "" else stringResource(R.string.sunrise_about), last = prayer == Prayer.ISHA, minHeight = 52.dp,
                    right = { ModeChip(name, settings.mode(prayer), choicesFor(prayer), { mode -> update { it.withMode(prayer, mode) } }, Modifier.testTag("mode-${prayer.key}")) },
                )
            }
        }
        Panel(padding = PaddingValues(12.dp)) {
            Txt(stringResource(R.string.reminder_before), Type.bodyBold)
            Gap(8.dp)
            val off = stringResource(R.string.mode_off)
            Segmented(
                REMINDER_CHOICES.map { if (it == 0) off else Words.number(it.toDouble()) },
                REMINDER_CHOICES.indexOf(settings.reminderMinutes).coerceAtLeast(0),
                { i -> update { it.copy(reminderMinutes = REMINDER_CHOICES[i]) } },
                Modifier.testTag("reminder"),
            )
            Gap(10.dp)
            val label = stringResource(R.string.adhan_volume)
            Txt(label, Type.bodyBold)
            var volume by remember(settings.adhanVolume) { mutableStateOf(settings.adhanVolume) }
            Slider(
                volume, { volume = it },
                Modifier.focusRing(Pill).semantics { contentDescription = label },
                valueRange = 0.05f..1f,
                onValueChangeFinished = { update { it.copy(adhanVolume = (volume * 100).roundToInt() / 100f) } },
                colors = SliderDefaults.colors(thumbColor = p.gold, activeTrackColor = p.gold, inactiveTrackColor = p.line),
            )
        }
        ListPanel {
            SwitchLine(stringResource(R.string.break_through), stringResource(R.string.break_through_about), settings.breakThrough, { on -> update { it.copy(breakThrough = on) } })
            Line(
                stringResource(R.string.alert_health),
                stringResource(if (permissions.all) R.string.all_allowed else R.string.something_off),
                onClick = health, minHeight = 52.dp,
                right = { Glyph(if (permissions.all) Icons.check else Icons.warn, 20.dp, if (permissions.all) p.ok else p.goldText) },
            )
            Line(
                stringResource(R.string.test_adhan),
                stringResource(if (testing) R.string.test_coming else R.string.test_about),
                onClick = {
                    testing = true
                    test()
                },
                last = true, minHeight = 52.dp,
            )
        }
        LaunchedEffect(testing) {
            if (testing) {
                kotlinx.coroutines.delay(12_000)
                testing = false
            }
        }
    }
}

@Composable
fun PermissionCard(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, text: String, granted: Boolean, button: String, ask: () -> Unit) {
    val p = LocalPalette.current
    Panel(padding = PaddingValues(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Glyph(icon, 24.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Txt(title, Type.bodyBold)
                Txt(text, Type.tiny, p.muted)
            }
            if (granted) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Glyph(Icons.check, 18.dp, p.ok)
                    Txt(stringResource(R.string.allowed), Type.smallBold, p.ok)
                }
            } else {
                AppButton(button, ask, Modifier.widthIn(max = 120.dp), height = 44.dp)
            }
        }
    }
}

@Composable
fun PermissionCards(permissions: Permissions, requests: PermissionRequests) {
    val allow = stringResource(R.string.allow)
    PermissionCard(Icons.chime, stringResource(R.string.perm_notifications), stringResource(R.string.perm_notifications_about), permissions.notifications, allow, requests.notifications)
    PermissionCard(Icons.alarm, stringResource(R.string.perm_exact), stringResource(R.string.perm_exact_about), permissions.exactAlarms, allow, requests.exactAlarms)
    PermissionCard(Icons.lock, stringResource(R.string.perm_full), stringResource(R.string.perm_full_about), permissions.fullScreen, allow, requests.fullScreen)
}

@Composable
fun HealthScreen(permissions: Permissions, requests: PermissionRequests, onBack: (() -> Unit)?) {
    val context = LocalContext.current
    Page(stringResource(R.string.alert_health), onBack) {
        PermissionCards(permissions, requests)
        AppButton(stringResource(R.string.sound_categories), { context.openChannelSettings() }, look = ButtonLook.LINE)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlertSheet(prayer: Prayer, settings: Settings, update: Update, close: () -> Unit) {
    val p = LocalPalette.current
    val context = LocalContext.current
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    DisposableEffect(Unit) { onDispose { Sample.stop() } }
    ModalBottomSheet(onDismissRequest = close, sheetState = sheet, containerColor = p.card, contentColor = p.ink) {
        Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(start = 14.dp, end = 14.dp, bottom = 20.dp)) {
            Heading(stringResource(R.string.alert_title, Words.prayer(context, prayer)), 24, Modifier.padding(start = 6.dp, bottom = 10.dp))
            val mode = settings.mode(prayer)
            choicesFor(prayer).forEach { choice ->
                val on = choice == mode
                val shape = RoundedCornerShape(14.dp)
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 62.dp).focusRing(shape)
                        .background(if (on) p.soft else Color.Transparent, shape)
                        .selectable(on, role = Role.RadioButton) { update { it.withMode(prayer, choice) } }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                        .testTag("choice-${choice.name.lowercase()}"),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Glyph(Icons.mode(choice))
                    Column(Modifier.weight(1f)) {
                        val (title, about) = when (choice) {
                            AlertMode.ADHAN -> R.string.mode_adhan to R.string.mode_adhan_about
                            AlertMode.CHIME -> R.string.mode_chime to R.string.mode_chime_about
                            AlertMode.VIBRATE -> R.string.mode_vibrate_only to R.string.mode_vibrate_about
                            AlertMode.SILENT -> R.string.mode_silent_notice to R.string.mode_silent_about
                            AlertMode.OFF -> R.string.mode_off to R.string.mode_off_about
                        }
                        Txt(stringResource(title), Type.bodyBold)
                        Txt(stringResource(about), Type.tiny, p.muted)
                    }
                    if (on) Glyph(Icons.check, 20.dp)
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 12.dp, start = 6.dp, end = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                AppButton(
                    stringResource(R.string.preview), { Sample.play(context, settings.mode(prayer), settings.adhanVolume) },
                    look = ButtonLook.LINE, icon = Icons.sound, enabled = mode != AlertMode.OFF && mode != AlertMode.SILENT,
                )
                AppButton(stringResource(R.string.done), close)
            }
        }
    }
}

@Composable
fun RamadanScreen(state: AppState, update: Update, onBack: (() -> Unit)?) {
    val p = LocalPalette.current
    val settings = state.settings
    Page(stringResource(R.string.hijri_9), onBack) {
        Notice(Icons.moon, stringResource(R.string.ramadan_auto_title), stringResource(R.string.ramadan_auto_text))
        Panel {
            Txt(stringResource(R.string.suhoor_before), Type.bodyBold)
            Gap(10.dp)
            val off = stringResource(R.string.mode_off)
            Segmented(
                SUHOOR_CHOICES.map { if (it == 0) off else Words.number(it.toDouble()) },
                SUHOOR_CHOICES.indexOf(settings.suhoorMinutes).coerceAtLeast(0),
                { i -> update { it.copy(suhoorMinutes = SUHOOR_CHOICES[i]) } },
                Modifier.testTag("suhoor"),
            )
            Txt(stringResource(R.string.never_adhan), Type.tiny, p.muted, Modifier.padding(top = 8.dp))
        }
        ListPanel {
            SwitchLine(stringResource(R.string.imsak_alert), stringResource(R.string.imsak_alert_about), settings.imsakAlert, { on -> update { it.copy(imsakAlert = on) } })
            Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Segmented(
                    listOf(stringResource(R.string.mode_chime), stringResource(R.string.mode_vibrate)),
                    settings.imsakMode.ordinal,
                    { i -> update { it.copy(imsakMode = ImsakMode.entries[i]) } },
                )
                Txt(stringResource(R.string.imsak_equals_fajr), Type.tiny, p.muted, Modifier.padding(top = 8.dp))
            }
        }
        ListPanel {
            Line(stringResource(R.string.iftar), stringResource(R.string.iftar_about), last = true, right = { Glyph(Icons.check, 20.dp, p.ok) })
        }
        Panel(padding = PaddingValues(14.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Txt(stringResource(R.string.hijri_adjust), Type.bodyBold)
                    Txt(stringResource(R.string.hijri_adjust_about), Type.tiny, p.muted)
                }
                @Composable
                fun Step(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, by: Int) =
                    IconTap(icon, label, { update { it.copy(hijriAdjust = (it.hijriAdjust + by).coerceIn(-2, 2)) } }, Modifier.border(1.dp, p.line, CircleShape))
                Step(Icons.minus, stringResource(R.string.day_earlier), -1)
                val value = settings.hijriAdjust
                Txt(if (value > 0) "+$value" else "$value", Type.heading(22), modifier = Modifier.testTag("hijri-adjust"))
                Step(Icons.plus, stringResource(R.string.day_later), 1)
            }
        }
    }
}

@Composable
fun DisplayScreen(
    state: AppState,
    update: Update,
    updateVersion: String?,
    startUpdate: () -> Unit,
    addWidget: (() -> Unit)?,
    about: () -> Unit,
    onBack: (() -> Unit)?,
) {
    val context = LocalContext.current
    val settings = state.settings
    Page(stringResource(R.string.display_general), onBack) {
        Panel(padding = PaddingValues(14.dp)) {
            Txt(stringResource(R.string.time_format), Type.bodyBold)
            Gap(8.dp)
            val system = stringResource(R.string.system)
            Segmented(
                listOf(system, stringResource(R.string.hours_12), stringResource(R.string.hours_24)), settings.timeFormat.ordinal,
                { i -> update { it.copy(timeFormat = TimeFormat.entries[i]) } }, Modifier.testTag("time-format"),
            )
            Gap(12.dp)
            Txt(stringResource(R.string.theme), Type.bodyBold)
            Gap(8.dp)
            Segmented(
                listOf(system, stringResource(R.string.light), stringResource(R.string.dark)), settings.theme.ordinal,
                { i -> update { it.copy(theme = ThemeChoice.entries[i]) } }, Modifier.testTag("theme"),
            )
        }
        ListPanel {
            SwitchLine(
                stringResource(R.string.ongoing_countdown), stringResource(R.string.ongoing_countdown_about), settings.ongoingCountdown,
                { on -> update { it.copy(ongoingCountdown = on) } }, last = addWidget == null,
            )
            if (addWidget != null) {
                Line(stringResource(R.string.add_widget), stringResource(R.string.add_widget_about), onClick = addWidget, last = true, right = { Glyph(Icons.plus, 20.dp) })
            }
        }
        ListPanel {
            val languages = android.os.Build.VERSION.SDK_INT >= 33
            Line(
                stringResource(R.string.language), stringResource(if (languages) R.string.follow_system else R.string.follow_system_only), icon = Icons.compass,
                onClick = if (languages) ({ context.openLanguageSettings(); Unit }) else null,
            )
            Line(stringResource(R.string.privacy), stringResource(R.string.privacy_short), icon = Icons.lock, onClick = about)
            Line(
                stringResource(R.string.about), stringResource(R.string.about_version, com.muslimsalat.app.BuildConfig.VERSION_NAME),
                icon = Icons.today, onClick = about, last = updateVersion == null,
            )
            if (updateVersion != null) {
                Line(
                    stringResource(R.string.update_available), stringResource(R.string.update_row, updateVersion), icon = Icons.update, last = true,
                    right = { AppButton(stringResource(R.string.update), startUpdate, look = ButtonLook.TEXT) },
                )
            }
        }
    }
}

fun android.content.Context.openLanguageSettings(): Boolean =
    android.os.Build.VERSION.SDK_INT >= 33 && open(
        android.content.Intent(android.provider.Settings.ACTION_APP_LOCALE_SETTINGS, android.net.Uri.parse("package:$packageName")),
    )

fun android.content.Context.openChannelSettings() = open(
    android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, packageName),
)
