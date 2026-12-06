package com.muslimsalat.app

import android.app.AlarmManager
import android.view.KeyEvent
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.muslimsalat.app.alarm.AdhanService
import com.muslimsalat.app.alarm.AdhanState
import com.muslimsalat.app.alarm.AlarmScheduler
import com.muslimsalat.app.alarm.Device
import com.muslimsalat.app.core.AlarmEvent
import com.muslimsalat.app.core.AlertMode
import com.muslimsalat.app.core.EventKind
import com.muslimsalat.app.core.Prayer
import com.muslimsalat.app.data.AppState
import com.muslimsalat.app.data.Http
import com.muslimsalat.app.data.HttpAnswer
import com.muslimsalat.app.data.Repository
import com.muslimsalat.app.ui.MainActivity
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.IOException
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** The parts that need a real Android: the cache, the alarm clock, the service and the keys. */
@RunWith(AndroidJUnit4::class)
class DeviceTest {
    private val app: App = ApplicationProvider.getApplicationContext()
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private lateinit var original: Repository
    private val asked = mutableListOf<Pair<String, Map<String, String>>>()
    private var online = true

    private val server = Http { url, headers ->
        asked += url to headers
        if (!online) throw IOException("offline")
        HttpAnswer(200, Saved.text("london-2027-02-01.json"), null)
    }

    @Before
    fun fresh() {
        app.getSharedPreferences("test", 0).edit().clear().commit()
        app.filesDir.listFiles()?.filter { it.name.startsWith("test-") }?.forEach { it.delete() }
        original = app.repo
        app.repo = repository()
    }

    @After
    fun putBack() {
        AdhanService.stopNow(app)
        app.repo = original
        app.scheduler.reschedule(AppState())
    }

    private fun repository() = Repository(app, app.scope, server, prefsName = "test", now = { Instant.parse("2027-02-02T09:00:00Z") })

    @Test
    fun timesAreFetchedWithTheAppsKeyKeptAndLeftAloneOffline() = runBlocking {
        app.repo.update { Saved.settings() }
        assertTrue(app.repo.refresh(force = true))
        val (url, headers) = asked.first()
        assertTrue(url, url.contains("/London/monthly.json"))
        // No method and no asr: the local mosque's own timetable.
        assertFalse(url, url.contains("method=") || url.contains("asr="))
        assertEquals(Config.API_KEY, headers["X-API-Key"])

        online = false
        assertFalse(app.repo.refresh(force = true))
        assertTrue(app.repo.current.offline)
        // A new start reads the saved times without any network.
        val again = repository()
        assertEquals("London", again.current.data?.meta?.city)
        assertTrue(again.current.data!!.days.containsKey(LocalDate.of(2027, 2, 2)))
    }

    @Test
    fun theNextAdhanIsSetAsAnAlarmClock() {
        assumeTrue(Device.exactAlarms(app))
        val data = Saved.london
        val scheduler = AlarmScheduler(app, "test-alarms")
        // Shifted so that the fixture's times lie ahead of the real clock.
        val now = Saved.at(data, "2027-02-02T09:00:00")
        assumeTrue(now > Instant.now())
        val events = scheduler.reschedule(AppState(settings = Saved.settings(), data = data), now)
        val next = app.getSystemService(AlarmManager::class.java).nextAlarmClock
        assertTrue(next.triggerTime <= events.first { it.mode == AlertMode.ADHAN }.at.toEpochMilli())
        scheduler.reschedule(AppState(), now)
    }

    @Test
    fun theAdhanPlaysAsAServiceAndStopsAtOnce() {
        app.repo.update { Saved.settings() }
        val event = AlarmEvent(Instant.now().truncatedTo(ChronoUnit.MINUTES), EventKind.TEST, Prayer.MAGHRIB, LocalDate.now(), AlertMode.ADHAN)
        ActivityScenario.launch(MainActivity::class.java).use {
            app.startForegroundService(AdhanService.play(app, event, byHand = true))
            waitFor { AdhanState.now.value != null }
            instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_SPACE)
            waitFor { AdhanState.now.value == null }
        }
    }

    @Test
    fun numberKeysMoveBetweenTheTabs() {
        app.repo.update { Saved.settings() }
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            instrumentation.waitForIdleSync()
            instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_3)
            instrumentation.waitForIdleSync()
            scenario.recreate()
            val saved = android.os.Bundle()
            scenario.onActivity { activity -> instrumentation.callActivityOnSaveInstanceState(activity, saved) }
            assertEquals("TODAY,SETTINGS", saved.getString("nav"))
        }
    }

    private fun waitFor(condition: () -> Boolean) {
        val until = System.currentTimeMillis() + 10_000
        while (!condition()) {
            check(System.currentTimeMillis() < until) { "timed out" }
            Thread.sleep(50)
        }
    }
}
