package com.muslimsalat.app.ui

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.muslimsalat.app.R
import com.muslimsalat.app.alarm.Playing
import com.muslimsalat.app.core.Prayer
import com.muslimsalat.app.data.AppState
import com.muslimsalat.app.data.Lookup
import com.muslimsalat.app.data.Method
import com.muslimsalat.app.glasses.GlassesHook
import com.muslimsalat.app.store.TipState
import com.muslimsalat.app.store.UpdateStep
import java.time.Instant

/** Everything the screens can ask for. Tests fill in only what they use. */
class Actions(
    val update: Update = {},
    val lookUp: suspend (String) -> Lookup = { Lookup.Offline },
    val methods: suspend () -> List<Method> = { emptyList() },
    /** Turns automatic location on; answers false when the device would not say where it is. */
    val useLocation: (done: (Boolean) -> Unit) -> Unit = { it(false) },
    val retry: () -> Unit = {},
    val finishSetup: () -> Unit = {},
    val test: () -> Unit = {},
    val stopAdhan: () -> Unit = {},
    val buy: (String) -> Unit = {},
    val startTips: () -> Unit = {},
    val addWidget: (() -> Unit)? = null,
    val requests: PermissionRequests = PermissionRequests(),
    val banners: BannerActions = BannerActions(),
)

data class Ui(
    val state: AppState,
    val now: Instant,
    val permissions: Permissions = Permissions(),
    val tips: TipState = TipState(),
    val updateStep: UpdateStep = UpdateStep.Idle,
    val updateVersion: String? = null,
    val playing: Playing? = null,
    val elapsed: Long = 0,
    val finding: Boolean = false,
    val locationOff: Boolean = false,
    val hasCompass: Boolean = true,
)

private val MEDIUM = 600.dp
private val EXPANDED = 840.dp

@Composable
fun hasKeyboard(): Boolean {
    val c = LocalConfiguration.current
    return c.keyboard == Configuration.KEYBOARD_QWERTY && c.hardKeyboardHidden != Configuration.HARDKEYBOARDHIDDEN_YES
}

/**
 * The whole app at any window size: a bottom bar on phones, a rail from 600 dp, and two
 * panes from 840 dp (tablets, Chromebooks, resized windows).
 */
@Composable
fun AppRoot(nav: Navigator, ui: Ui, actions: Actions) {
    val p = LocalPalette.current
    var sheet by rememberSaveable { mutableStateOf<String?>(null) }
    BackHandler(nav.stack.size > 1) { nav.back() }
    BoxWithConstraints(Modifier.fillMaxSize().background(p.bg)) {
        val width = maxWidth
        val setup = ui.state.settings.setupDone
        val rail = setup && width >= MEDIUM
        val expanded = setup && width >= EXPANDED
        val bottom = setup && !rail && nav.current.isTab
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.weight(1f).fillMaxWidth()
                    // The bottom bar draws under the system's own, so the content stops above it.
                    .windowInsetsPadding(if (bottom) WindowInsets.safeDrawing.exclude(WindowInsets.navigationBars) else WindowInsets.safeDrawing)
                    .imePadding(),
            ) {
                if (rail) Rail(nav)
                Column(Modifier.weight(1f).fillMaxHeight()) {
                    ui.playing?.let { AdhanBar(it, ui.elapsed, hasKeyboard(), actions.stopAdhan, Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) }
                    Box(Modifier.weight(1f)) {
                        if (expanded && nav.section == Route.SETTINGS) {
                            TwoPaneSettings(nav, ui, actions)
                        } else {
                            Screen(nav, nav.current, ui, actions, expanded, { sheet = it.name }, canGoBack = true)
                        }
                    }
                }
            }
            if (bottom) BottomBar(nav)
        }
    }
    sheet?.let { name -> AlertSheet(Prayer.valueOf(name), ui.state.settings, actions.update) { sheet = null } }
    if (nav.help) ShortcutsDialog { nav.help = false }
}

@Composable
private fun TwoPaneSettings(nav: Navigator, ui: Ui, actions: Actions) {
    val detail = nav.current.takeIf { it != Route.SETTINGS } ?: Route.ALERTS
    Row(Modifier.fillMaxSize().padding(horizontal = 8.dp)) {
        Box(Modifier.width(400.dp)) { SettingsList(ui.state, actions.update, nav::detail, selected = detail) }
        Box(Modifier.weight(1f)) {
            Screen(nav, detail, ui, actions, expanded = true, alert = {}, canGoBack = nav.stack.size > 3)
        }
    }
}

@Composable
private fun Screen(
    nav: Navigator,
    route: Route,
    ui: Ui,
    actions: Actions,
    expanded: Boolean,
    alert: (Prayer) -> Unit,
    canGoBack: Boolean,
) {
    val state = ui.state
    val back: (() -> Unit)? = if (canGoBack) ({ nav.back(); Unit }) else null
    when (route) {
        Route.TODAY -> TodayScreen(
            state, ui.now, expanded,
            TodayActions(
                place = { nav.open(Route.LOCATION) },
                method = { nav.open(Route.METHOD) },
                alert = alert,
                ramadan = { nav.open(Route.RAMADAN) },
                retry = actions.retry,
                qibla = { nav.tab(Route.QIBLA) },
                month = { nav.open(Route.MONTH) },
            ),
            keyboard = hasKeyboard(),
        ) { HomeBanner(state, ui.permissions, ui.updateStep, actions.banners) }

        Route.MONTH -> MonthScreen(state, ui.now, back)
        Route.QIBLA -> QiblaScreen(state, expanded, { nav.open(Route.LOCATION) }, ui.hasCompass)
        Route.SETTINGS -> SettingsList(state, actions.update, nav::open)
        Route.LOCATION -> {
            val focus = nav.searchWanted
            LocationScreen(
                state, actions.update, actions.lookUp,
                useAutomatic = { actions.useLocation {} },
                locationOff = ui.locationOff,
                chosen = {
                    nav.searchWanted = false
                    nav.back()
                },
                onBack = back,
                focusSearch = focus,
            )
        }
        Route.METHOD -> MethodScreen(state, actions.update, actions.methods, back)
        Route.ASR -> Page(stringResource(R.string.prayer_asr), back) { ListPanel { AsrSetting(state.settings, actions.update) } }
        Route.ALERTS -> AlertsScreen(state, actions.update, ui.permissions, { nav.open(Route.HEALTH) }, actions.test, back)
        Route.HEALTH -> HealthScreen(ui.permissions, actions.requests, back ?: { nav.back(); Unit })
        Route.RAMADAN -> RamadanScreen(state, actions.update, back)
        Route.GLASSES -> GlassesHook.Screen(back)
        Route.DISPLAY -> DisplayScreen(
            state, actions.update, ui.updateVersion, { actions.banners.update(false) }, actions.addWidget, { nav.open(Route.ABOUT) }, back,
        )
        Route.ABOUT -> AboutScreen(ui.tips, nav::open, back)
        Route.PRIVACY -> PrivacyScreen(back ?: { nav.back(); Unit })
        Route.LICENCES -> LicencesScreen(back ?: { nav.back(); Unit })
        Route.SUPPORT -> SupportScreen(ui.tips, actions.buy, actions.startTips, back ?: { nav.back(); Unit })
        Route.WELCOME -> WelcomeStep { nav.open(Route.FIRST_LOCATION) }
        Route.FIRST_LOCATION -> LocationStep(
            ui.finding,
            useLocation = { actions.useLocation { found -> nav.open(if (found) Route.FIRST_ALERTS else Route.FIRST_SEARCH) } },
            search = { nav.open(Route.FIRST_SEARCH) },
        )
        Route.FIRST_SEARCH -> LocationScreen(
            state, actions.update, actions.lookUp,
            useAutomatic = { actions.useLocation { found -> if (found) nav.open(Route.FIRST_ALERTS) } },
            locationOff = ui.locationOff,
            chosen = { nav.open(Route.FIRST_ALERTS) },
            onBack = back,
        )
        Route.FIRST_ALERTS -> AlertsStep(state, actions.update, ui.permissions, actions.requests) { nav.open(Route.FIRST_DONE) }
        Route.FIRST_DONE -> DoneStep(state, ui.now, { nav.open(if (it == Route.SETTINGS) Route.ASR else it) }) {
            actions.finishSetup()
            nav.tab(Route.TODAY)
        }
    }
}

private data class Tab(val route: Route, val icon: androidx.compose.ui.graphics.vector.ImageVector, val label: Int)

private fun tabs() = listOf(
    Tab(Route.TODAY, Icons.today, R.string.today),
    Tab(Route.QIBLA, Icons.compass, R.string.qibla),
    Tab(Route.SETTINGS, Icons.gear, R.string.settings),
)

@Composable
private fun TabButton(tab: Tab, on: Boolean, pill: Int, select: () -> Unit, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    Column(
        modifier.focusRing().selectable(on, role = Role.Tab, onClick = select).padding(vertical = 6.dp).testTag("tab-${tab.route.name.lowercase()}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(Modifier.size(pill.dp, 30.dp).background(if (on) p.soft else Color.Transparent, Pill), Alignment.Center) {
            Glyph(tab.icon, 22.dp, if (on) p.goldText else p.muted)
        }
        Txt(stringResource(tab.label), if (on) Type.tinyBold else Type.tiny, if (on) p.ink else p.muted, maxLines = 1)
    }
}

@Composable
private fun BottomBar(nav: Navigator) {
    val p = LocalPalette.current
    Column(Modifier.fillMaxWidth().background(p.nav).windowInsetsPadding(WindowInsets.navigationBars)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.line))
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp).selectableGroup()) {
            tabs().forEach { TabButton(it, nav.section == it.route, 62, { nav.tab(it.route) }, Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun Rail(nav: Navigator) {
    val p = LocalPalette.current
    Row(Modifier.fillMaxHeight().background(p.nav)) {
        Column(
            Modifier.width(96.dp).fillMaxHeight().verticalScroll(rememberScrollState()).padding(top = 20.dp).selectableGroup(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Logo(52.dp, 14.dp)
            Gap(10.dp)
            tabs().forEach { TabButton(it, nav.section == it.route, 56, { nav.tab(it.route) }, Modifier.width(80.dp)) }
        }
        Box(Modifier.width(1.dp).fillMaxHeight().background(p.line))
    }
}

@Composable
fun ShortcutList() {
    val p = LocalPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Glyph(Icons.keyboard, 20.dp)
            Txt(stringResource(R.string.keyboard), Type.bodyBold)
        }
        listOf(
            "1 2 3" to R.string.keys_tabs, "Ctrl F" to R.string.keys_search, "Space Esc" to R.string.keys_stop,
            "Tab Enter" to R.string.keys_move, "Ctrl R" to R.string.keys_refresh, "?" to R.string.keys_list,
        ).forEach { (keys, what) ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.widthIn(min = 96.dp)) {
                    Txt(
                        keys, Type.tinyBold,
                        modifier = Modifier.background(p.card2, RoundedCornerShape(6.dp)).border(1.dp, p.line, RoundedCornerShape(6.dp)).padding(horizontal = 8.dp, vertical = 1.dp),
                    )
                }
                Txt(stringResource(what), Type.small, p.muted)
            }
        }
    }
}

@Composable
private fun ShortcutsDialog(close: () -> Unit) {
    AlertDialog(
        onDismissRequest = close,
        containerColor = LocalPalette.current.card,
        text = { ShortcutList() },
        confirmButton = { AppButton(stringResource(R.string.done), close) },
        modifier = Modifier.testTag("shortcuts"),
    )
}
