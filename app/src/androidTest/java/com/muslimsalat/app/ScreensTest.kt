package com.muslimsalat.app

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.ForcedSize
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.muslimsalat.app.core.AlertMode
import com.muslimsalat.app.core.AsrChoice
import com.muslimsalat.app.core.Prayer
import com.muslimsalat.app.core.Settings
import com.muslimsalat.app.core.ThemeChoice
import com.muslimsalat.app.data.AppState
import com.muslimsalat.app.data.Lookup
import com.muslimsalat.app.store.Tip
import com.muslimsalat.app.store.TipState
import com.muslimsalat.app.ui.Actions
import com.muslimsalat.app.ui.AppRoot
import com.muslimsalat.app.ui.AppTheme
import com.muslimsalat.app.ui.Navigator
import com.muslimsalat.app.ui.Permissions
import com.muslimsalat.app.ui.Route
import com.muslimsalat.app.ui.Ui
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant

@RunWith(AndroidJUnit4::class)
class ScreensTest {
    @get:Rule
    val compose = createComposeRule()

    private val phone = DpSize(400.dp, 860.dp)
    private val tablet = DpSize(1280.dp, 800.dp)

    private fun show(
        held: Held,
        now: Instant,
        nav: Navigator = Navigator(listOf(Route.TODAY)),
        size: DpSize = phone,
        ui: (Ui) -> Ui = { it },
        actions: Actions = Actions(update = held::update),
    ): Navigator {
        compose.setContent {
            Window(size) {
                AppTheme(ThemeChoice.DARK) { AppRoot(nav, ui(Ui(held.state, now)), actions) }
            }
        }
        return nav
    }

    @Composable
    private fun Window(size: DpSize, content: @Composable () -> Unit) =
        DeviceConfigurationOverride(DeviceConfigurationOverride.ForcedSize(size)) { content() }

    private fun london() = Held(AppState(settings = Saved.settings(), data = Saved.london))

    private val afternoon get() = Saved.at(Saved.london, "2027-02-02T14:30:00")

    @Test
    fun todayShowsTheNextPrayerAndWhoseTimesTheseAre() {
        show(london(), afternoon)
        compose.onNodeWithTag("next-name", useUnmergedTree = true).assertTextEquals("Maghrib")
        compose.onNodeWithTag("whose", useUnmergedTree = true).assertTextContains(Saved.london.meta.methodName, substring = true)
        Prayer.entries.forEach { compose.onNodeWithTag("row-${it.key}").performScrollTo().assertIsDisplayed() }
    }

    @Test
    fun theMonthListsTheCachedDaysFromToday() {
        show(london(), afternoon)
        compose.onNodeWithTag("open-month").performClick()
        compose.onNodeWithTag("month-table").assertIsDisplayed()
        compose.onNodeWithTag("day-2027-02-02").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("day-2027-02-20").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun ramadanShowsIftarOnceWithImsakAndSuhoor() {
        val held = Held(AppState(settings = Saved.settings("Dubai"), data = Saved.dubai))
        show(held, Saved.at(Saved.dubai, "2027-02-19T16:30:00"))
        compose.onNodeWithText("Ramadan 12").assertIsDisplayed()
        compose.onNodeWithTag("next-name", useUnmergedTree = true).assertTextEquals("Iftar")
        compose.onNodeWithTag("row-suhoor").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("row-imsak").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("row-maghrib").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Iftar — Maghrib", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun aPrayersAlertIsChangedFromItsRow() {
        val held = london()
        show(held, afternoon)
        compose.onNodeWithTag("row-asr").performScrollTo().performClick()
        compose.onNodeWithTag("choice-chime").performClick()
        compose.runOnIdle { assertEquals(AlertMode.CHIME, held.state.settings.mode(Prayer.ASR)) }
    }

    @Test
    fun choosingAsrIsExplicitAndAutomaticIsOneTapAway() {
        val held = london()
        val nav = show(held, afternoon)
        compose.onNodeWithTag("tab-settings").performClick()
        compose.onNodeWithText("Hanafi").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(AsrChoice.HANAFI, held.state.settings.asr) }
        compose.onNodeWithText("Automatic").performClick()
        compose.runOnIdle {
            assertEquals(AsrChoice.AUTO, held.state.settings.asr)
            assertEquals(Route.SETTINGS, nav.current)
        }
    }

    @Test
    fun firstRunSearchesWithoutLocationAndFinishes() {
        val held = Held(AppState(settings = Settings()))
        var finished = false
        val nav = Navigator(listOf(Route.WELCOME))
        show(
            held, afternoon, nav,
            actions = Actions(
                update = { change ->
                    held.update(change)
                    if (held.state.settings.chosenPlace != null) held.state = held.state.copy(data = Saved.london)
                },
                lookUp = { Lookup.Found(Saved.london) },
                finishSetup = { finished = true },
            ),
        )
        compose.onNodeWithText("Get started").performClick()
        compose.onNodeWithText("Search for a city").performClick()
        compose.onNodeWithTag("city").performTextInput("London")
        compose.onNodeWithText("Search").performClick()
        compose.onNodeWithText("Use this place").performScrollTo().performClick()
        compose.onNodeWithText("Continue").performScrollTo().performClick()
        compose.onNodeWithText("Done").performScrollTo().performClick()
        compose.runOnIdle {
            assertTrue(finished)
            assertEquals(Route.TODAY, nav.current)
            assertEquals("London", held.state.settings.chosenPlace?.query)
            // Nothing was chosen, so nothing replaces the local mosque's timetable.
            assertNull(held.state.settings.method)
            assertEquals(AsrChoice.AUTO, held.state.settings.asr)
        }
    }

    @Test
    fun refusedExactAlarmsAreSaidPlainly() {
        show(london(), afternoon, ui = { it.copy(permissions = Permissions(exactAlarms = false)) })
        compose.onNodeWithText("The adhan may be late").assertIsDisplayed()
    }

    @Test
    fun aPhoneShowsSettingsAlone() {
        show(london(), afternoon, Navigator(listOf(Route.TODAY, Route.SETTINGS)))
        assertEquals(0, compose.onAllNodesWithTag("set-all").fetchSemanticsNodes().size)
    }

    @Test
    fun aTabletShowsSettingsBesideTheirPage() {
        show(london(), afternoon, Navigator(listOf(Route.TODAY, Route.SETTINGS)), tablet)
        compose.onNodeWithTag("set-all").assertIsDisplayed()
        compose.onNodeWithText("Calculation method").assertIsDisplayed()
    }

    @Test
    fun withoutACompassTheBearingIsShown() {
        show(london(), afternoon, Navigator(listOf(Route.TODAY, Route.QIBLA)), tablet, ui = { it.copy(hasCompass = false) })
        compose.onNodeWithTag("bearing", useUnmergedTree = true).assertTextEquals("119°")
    }

    @Test
    fun supportIsReachedOnlyThroughAboutAndOnlyWithProducts() {
        val tips = TipState(listOf(Tip("com.muslimsalat.app.tip3", "$2.99", true), Tip("com.muslimsalat.app.tip50", "$49.99", false)))
        val nav = show(london(), afternoon, Navigator(listOf(Route.TODAY, Route.ABOUT)), ui = { it.copy(tips = tips) })
        compose.onNodeWithText("Support MuslimSalat").performClick()
        compose.runOnIdle { assertEquals(Route.SUPPORT, nav.current) }
        compose.onNodeWithTag("com.muslimsalat.app.tip3").assertIsDisplayed()
        compose.onNodeWithText("Your support is entirely optional. Every feature stays free whether or not you contribute.").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun withNothingToSellSupportIsHidden() {
        show(london(), afternoon, Navigator(listOf(Route.TODAY, Route.ABOUT)))
        compose.onNodeWithText("Support MuslimSalat").assertDoesNotExist()
    }
}
