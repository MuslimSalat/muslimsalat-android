package com.muslimsalat.app.ui

import android.appwidget.AppWidgetManager
import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import android.view.KeyboardShortcutGroup
import android.view.KeyboardShortcutInfo
import android.view.Menu
import android.view.MotionEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.muslimsalat.app.BuildConfig
import com.muslimsalat.app.R
import com.muslimsalat.app.alarm.AdhanService
import com.muslimsalat.app.alarm.AdhanState
import com.muslimsalat.app.app
import com.muslimsalat.app.core.Prayer
import com.muslimsalat.app.core.Today
import com.muslimsalat.app.core.Updates
import com.muslimsalat.app.device.Compass
import com.muslimsalat.app.device.DeviceLocation
import com.muslimsalat.app.glasses.GlassesHook
import com.muslimsalat.app.store.PlayUpdates
import com.muslimsalat.app.store.Tips
import com.muslimsalat.app.widget.WidgetKind
import com.muslimsalat.app.widget.Widgets
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant

class MainActivity : ComponentActivity() {
    private lateinit var nav: Navigator
    private lateinit var updates: PlayUpdates
    private lateinit var tips: Tips

    /** Play's immediate update is offered once per launch, and never from an alert. */
    private var updateOffered = false
    private var finding by mutableStateOf(false)
    private var locationOff by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val launcher = registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) {}
        updates = PlayUpdates(this, launcher)
        tips = Tips(this)
        nav = savedInstanceState?.getString(NAV)?.let(Navigator::restore)
            ?: Navigator(listOf(if (app.repo.current.settings.setupDone) Route.TODAY else Route.WELCOME))
        updateOffered = savedInstanceState?.getBoolean(OFFERED) ?: false
        if (savedInstanceState == null) handle(intent)
        setContent { Content() }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                app.repo.checkApps()
                if (!updateOffered && Updates.belowMinimum(BuildConfig.VERSION_NAME, app.repo.current.apps) && AdhanState.now.value == null) {
                    updateOffered = true
                    updates.require()
                }
                followDevice()
                app.repo.refresh()
            }
        }
    }

    /** With automatic location, each time the app is used: has the user travelled? */
    private suspend fun followDevice() {
        val settings = app.repo.current.settings
        if (!settings.setupDone || !settings.automaticLocation) return
        locationOff = !DeviceLocation.allowed(this)
        DeviceLocation.current(this)?.let { app.repo.deviceAt(it.latitude, it.longitude) }
    }

    private fun handle(intent: Intent?) {
        if (intent == null) return
        GlassesHook.launched(intent)
        if (intent.getBooleanExtra(EXTRA_STOP, false)) {
            updateOffered = true
            AdhanService.stopNow(this)
        }
        val tab = intent.getStringExtra(EXTRA_TAB) ?: return
        if (!app.repo.current.settings.setupDone) return
        when (tab) {
            TAB_QIBLA -> nav.tab(Route.QIBLA)
            TAB_TODAY -> nav.tab(Route.TODAY)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handle(intent)
    }

    override fun onResume() {
        super.onResume()
        updates.resume()
        tips.start()
        app.changed()
    }

    override fun onStop() {
        Sample.stop()
        super.onStop()
    }

    override fun onDestroy() {
        updates.close()
        tips.close()
        super.onDestroy()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(NAV, nav.save())
        outState.putBoolean(OFFERED, updateOffered)
    }

    /** The adhan stops on any tap. The tap still does what it was meant to do. */
    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_DOWN) AdhanService.stopNow(this)
        return super.dispatchTouchEvent(event)
    }

    // Calling super is the normal way to pass the key on; lint wrongly treats it as restricted.
    @SuppressLint("RestrictedApi")
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (AdhanState.now.value != null && event.keyCode in STOP_KEYS) {
            if (event.action == KeyEvent.ACTION_DOWN) AdhanService.stopNow(this)
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    /** Shortcuts, for keys that no field or button on screen wanted. */
    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        val setup = app.repo.current.settings.setupDone
        if (keyCode == KeyEvent.KEYCODE_ESCAPE) {
            if (nav.back()) return true
        } else if (setup) {
            when {
                event.isCtrlPressed && keyCode == KeyEvent.KEYCODE_F -> nav.search()
                event.isCtrlPressed && keyCode == KeyEvent.KEYCODE_R -> lifecycleScope.launch { app.repo.refresh(force = true) }
                keyCode == KeyEvent.KEYCODE_1 || keyCode == KeyEvent.KEYCODE_NUMPAD_1 -> nav.tab(Route.TODAY)
                keyCode == KeyEvent.KEYCODE_2 || keyCode == KeyEvent.KEYCODE_NUMPAD_2 -> nav.tab(Route.QIBLA)
                keyCode == KeyEvent.KEYCODE_3 || keyCode == KeyEvent.KEYCODE_NUMPAD_3 -> nav.tab(Route.SETTINGS)
                event.unicodeChar == '?'.code -> nav.help = true
                else -> return super.onKeyDown(keyCode, event)
            }
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onProvideKeyboardShortcuts(data: MutableList<KeyboardShortcutGroup>, menu: Menu?, deviceId: Int) {
        super.onProvideKeyboardShortcuts(data, menu, deviceId)
        fun key(label: Int, code: Int, meta: Int = 0) = KeyboardShortcutInfo(getString(label), code, meta)
        data.add(
            KeyboardShortcutGroup(
                getString(R.string.app_name),
                listOf(
                    key(R.string.today, KeyEvent.KEYCODE_1),
                    key(R.string.qibla, KeyEvent.KEYCODE_2),
                    key(R.string.settings, KeyEvent.KEYCODE_3),
                    key(R.string.keys_search, KeyEvent.KEYCODE_F, KeyEvent.META_CTRL_ON),
                    key(R.string.keys_refresh, KeyEvent.KEYCODE_R, KeyEvent.META_CTRL_ON),
                    key(R.string.keys_stop, KeyEvent.KEYCODE_SPACE),
                ),
            ),
        )
    }

    @Composable
    private fun Content() {
        val state by app.repo.state.collectAsStateWithLifecycle()
        val tipState by tips.state.collectAsStateWithLifecycle()
        val step by updates.step.collectAsStateWithLifecycle()
        val playing by AdhanState.now.collectAsStateWithLifecycle()
        val now = clock()
        var choosingWidget by remember { mutableStateOf(false) }

        AppTheme(state.settings.theme) {
            val dark = LocalPalette.current.dark
            val view = LocalView.current
            SideEffect {
                val bars = WindowCompat.getInsetsController(window, view)
                bars.isAppearanceLightStatusBars = !dark
                bars.isAppearanceLightNavigationBars = !dark
            }
            val (permissions, requests) = rememberPermissions()
            val useLocation = rememberLocator()
            val widgets = remember { getSystemService(AppWidgetManager::class.java)?.isRequestPinAppWidgetSupported == true }
            val newer = state.apps?.takeIf { Updates.newer(BuildConfig.VERSION_NAME, it) }
            fun storePage() {
                val url = state.apps?.storeUrl?.takeIf { it.startsWith("https://") || it.startsWith("market://") }
                if (!openUrl(url ?: "market://details?id=$packageName")) openUrl("https://play.google.com/store/apps/details?id=$packageName")
            }
            val ui = Ui(
                state = state,
                now = now,
                permissions = permissions,
                tips = tipState,
                updateStep = step,
                updateVersion = newer?.latest,
                playing = playing,
                elapsed = playing?.elapsed() ?: 0,
                finding = finding,
                locationOff = locationOff,
                hasCompass = remember { Compass.available(this) },
            )
            val actions = Actions(
                update = app.repo::update,
                lookUp = app.repo::lookUp,
                methods = app.repo::methods,
                useLocation = useLocation,
                retry = { lifecycleScope.launch { app.repo.refresh(force = true) } },
                finishSetup = { app.repo.update { it.copy(setupDone = true) } },
                test = {
                    val current = app.repo.current
                    val next = current.data?.let { Today.view(it, current.settings, Instant.now())?.next?.prayer }
                    app.scheduler.test(next ?: Prayer.DHUHR, current)
                },
                stopAdhan = { AdhanService.stopNow(this) },
                buy = { tips.buy(this, it) },
                startTips = tips::start,
                addWidget = if (widgets) ({ choosingWidget = true }) else null,
                requests = requests,
                banners = BannerActions(
                    allowNotifications = requests.notifications,
                    allowExact = requests.exactAlarms,
                    update = { required -> updates.update(required, ::storePage) },
                    dismissUpdate = app.repo::dismissUpdate,
                    restart = { if (AdhanState.now.value == null) updates.restart() },
                    later = updates::later,
                    readNotice = { openUrl(it) },
                    seeNotice = app.repo::seeNotice,
                ),
            )
            AppRoot(nav, ui, actions)
            if (choosingWidget) WidgetChooser { kind ->
                choosingWidget = false
                if (kind != null) Widgets.pin(this, kind)
            }
        }
    }

    /** The current time, moving once a second while the app is on screen. */
    @Composable
    private fun clock(): Instant {
        val owner = LocalLifecycleOwner.current
        val now by produceState(Instant.now(), owner) {
            owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (true) {
                    value = Instant.now()
                    delay(1000 - value.toEpochMilli() % 1000)
                }
            }
        }
        return now
    }

    @Composable
    private fun rememberLocator(): (done: (Boolean) -> Unit) -> Unit {
        var waiting by remember { mutableStateOf<((Boolean) -> Unit)?>(null) }
        fun find(done: (Boolean) -> Unit) {
            finding = true
            lifecycleScope.launch {
                val here = DeviceLocation.current(this@MainActivity)
                finding = false
                if (here != null) app.repo.useDevice(here.latitude, here.longitude)
                // Said plainly: the search is always there instead.
                locationOff = here == null
                done(here != null)
            }
        }
        val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            val done = waiting ?: {}
            waiting = null
            if (granted) {
                find(done)
            } else {
                locationOff = true
                done(false)
            }
        }
        return { done ->
            if (DeviceLocation.allowed(this)) {
                find(done)
            } else {
                waiting = done
                ask.launch(DeviceLocation.PERMISSION)
            }
        }
    }

    @Composable
    private fun WidgetChooser(chosen: (WidgetKind?) -> Unit) {
        AlertDialog(
            onDismissRequest = { chosen(null) },
            containerColor = LocalPalette.current.card,
            title = { Txt(stringResource(R.string.add_widget), Type.heading(20)) },
            text = {
                ListPanel {
                    WidgetKind.entries.forEach { kind ->
                        Line(stringResource(kind.label), stringResource(kind.about), onClick = { chosen(kind) }, last = kind == WidgetKind.entries.last())
                    }
                }
            },
            confirmButton = { AppButton(stringResource(R.string.cancel), { chosen(null) }, look = ButtonLook.TEXT) },
        )
    }

    companion object {
        const val EXTRA_TAB = "tab"
        const val EXTRA_STOP = "stop"
        const val TAB_TODAY = "today"
        const val TAB_QIBLA = "qibla"
        private const val NAV = "nav"
        private const val OFFERED = "offered"
        private val STOP_KEYS = setOf(KeyEvent.KEYCODE_SPACE, KeyEvent.KEYCODE_ESCAPE, KeyEvent.KEYCODE_MEDIA_STOP)
    }
}
