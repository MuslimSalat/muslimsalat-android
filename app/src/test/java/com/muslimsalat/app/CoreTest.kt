package com.muslimsalat.app

import com.muslimsalat.app.core.AdhanAction
import com.muslimsalat.app.core.AlertDecision
import com.muslimsalat.app.core.AlertMode
import com.muslimsalat.app.core.ApiParser
import com.muslimsalat.app.core.AsrChoice
import com.muslimsalat.app.core.AstrolabeModel
import com.muslimsalat.app.core.Banner
import com.muslimsalat.app.core.CacheInfo
import com.muslimsalat.app.core.DeviceState
import com.muslimsalat.app.core.EventKind
import com.muslimsalat.app.core.Fetch
import com.muslimsalat.app.core.ImsakMode
import com.muslimsalat.app.core.ParseResult
import com.muslimsalat.app.core.Prayer
import com.muslimsalat.app.core.Qibla
import com.muslimsalat.app.core.QuietReason
import com.muslimsalat.app.core.Ramadan
import com.muslimsalat.app.core.Ringer
import com.muslimsalat.app.core.RowState
import com.muslimsalat.app.core.RowType
import com.muslimsalat.app.core.SavedPlace
import com.muslimsalat.app.core.Schedule
import com.muslimsalat.app.core.Settings
import com.muslimsalat.app.core.Share
import com.muslimsalat.app.core.SettingsJson
import com.muslimsalat.app.core.TimesData
import com.muslimsalat.app.core.Today
import com.muslimsalat.app.core.UpdateMemory
import com.muslimsalat.app.core.Updates
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.util.TimeZone

/** Fixtures are real answers of the live API, saved on 6 December 2026. */
object Fixtures {
    fun load(name: String): TimesData {
        val body = javaClass.classLoader!!.getResource(name)!!.readText()
        return (ApiParser.parse(body) as ParseResult.Ok).data
    }

    val londonFebruary by lazy { load("london-2027-02-01.json") }
    val dubaiFebruary by lazy { load("dubai-2027-02-01.json") }
    val londonSpring by lazy { load("london-2027-03-20.json") }

    val settings = Settings(setupDone = true, chosenPlace = SavedPlace("london", "London", "England", "UK"))

    fun at(zone: String, text: String): Instant = LocalDateTime.parse(text).atZone(ZoneId.of(zone)).toInstant()

    /** A day built by hand, for edges the fixtures do not have. */
    fun data(zone: String, vararg items: String): TimesData {
        val body = """{"status_valid":1,"timezone_name":"$zone","latitude":"59.91","longitude":"10.75",
            "city":"Oslo","qibla_direction":"139.0","prayer_method_name":"Test","items":[${items.joinToString(",")}]}"""
        return (ApiParser.parse(body) as ParseResult.Ok).data
    }

    fun item(date: String, fajr: String, maghrib: String, isha: String, hijri: String = "1448-03-01") =
        """{"date_for":"$date","fajr":"$fajr","shurooq":"4:00 am","dhuhr":"1:20 pm","asr":"5:50 pm",
            "maghrib":"$maghrib","isha":"$isha","hijri_date":"$hijri"}"""
}

class ParsingTest {
    @Test
    fun clockTimes() {
        assertEquals(LocalTime.of(6, 5), ApiParser.time("6:05 am"))
        assertEquals(LocalTime.of(12, 5), ApiParser.time("12:05 pm"))
        assertEquals(LocalTime.of(0, 5), ApiParser.time("12:05 am"))
        assertEquals(LocalTime.of(18, 30), ApiParser.time("18:30"))
        assertNull(ApiParser.time(""))
        assertNull(ApiParser.time("13:05 pm"))
    }

    @Test
    fun datesAreNotPadded() {
        assertEquals(LocalDate.of(2026, 12, 6), ApiParser.date("2026-12-6"))
        assertNull(ApiParser.date("2026-2-30"))
    }

    @Test
    fun liveAnswer() {
        val data = Fixtures.londonFebruary
        assertEquals(ZoneId.of("Europe/London"), data.meta.zone)
        assertEquals(28, data.days.size)
        assertTrue(data.meta.methodName.contains("Regent"))
        assertEquals(LocalDateTime.of(2027, 2, 8, 5, 47), data.days.getValue(LocalDate.of(2027, 2, 8)).fajr)
    }

    @Test
    fun placeNotFoundAndNonsense() {
        val notFound = ApiParser.parse("""{"status_valid":0,"status_error":{"invalid_query":"Could not find"}}""")
        assertEquals(ParseResult.NotFound("Could not find"), notFound)
        assertEquals(ParseResult.Invalid, ApiParser.parse("<html>502</html>"))
        assertEquals(ParseResult.Invalid, ApiParser.parse("""{"hello":1}"""))
    }

    @Test
    fun ishaAfterMidnightBelongsToTheNextDate() {
        val data = Fixtures.data("Europe/Oslo", Fixtures.item("2027-6-1", "2:30 am", "10:20 pm", "1:19 am"))
        val day = data.days.getValue(LocalDate.of(2027, 6, 1))
        assertEquals(LocalDateTime.of(2027, 6, 2, 1, 19), day.isha)
        assertEquals(LocalDateTime.of(2027, 6, 1, 22, 20), day.maghrib)
    }
}

class TimeZoneTest {
    @Test
    fun timesAreReadInThePlacesZoneNotTheDevices() {
        val saved = TimeZone.getDefault()
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("Pacific/Auckland"))
            val data = Fixtures.londonFebruary
            assertEquals(Instant.parse("2027-02-08T05:47:00Z"), data.instant(LocalDate.of(2027, 2, 8), Prayer.FAJR))
            assertEquals(Instant.parse("2027-02-08T01:40:00Z"), Fixtures.dubaiFebruary.instant(LocalDate.of(2027, 2, 8), Prayer.FAJR))
        } finally {
            TimeZone.setDefault(saved)
        }
    }

    @Test
    fun summerTimeChangeIsFollowed() {
        val data = Fixtures.londonSpring
        val before = data.days.getValue(LocalDate.of(2027, 3, 27)).dhuhr!!
        val after = data.days.getValue(LocalDate.of(2027, 3, 28)).dhuhr!!
        assertEquals(0, data.instant(before).atZone(ZoneId.of("UTC")).hour - before.hour)
        assertEquals(-1, data.instant(after).atZone(ZoneId.of("UTC")).hour - after.hour)
    }

    @Test
    fun todayFollowsThePlacesCalendar() {
        // 23:30 UTC on the 7th is already the 8th in Dubai.
        val view = Today.view(Fixtures.dubaiFebruary, Fixtures.settings, Instant.parse("2027-02-07T23:30:00Z"))!!
        assertEquals(LocalDate.of(2027, 2, 8), view.date)
    }
}

class ScheduleTest {
    private fun day(data: TimesData, date: String, settings: Settings = Fixtures.settings) =
        Schedule.events(
            data, settings,
            Fixtures.at(data.meta.zone.id, "${date}T00:00:00"), Fixtures.at(data.meta.zone.id, "${date}T23:59:00"),
        )

    @Test
    fun fiveAdhansByDefaultAndNothingAtSunrise() {
        // 5 February 2027 is a Friday before Ramadan.
        val events = day(Fixtures.londonFebruary, "2027-02-05")
        assertEquals(listOf(Prayer.FAJR, Prayer.DHUHR, Prayer.ASR, Prayer.MAGHRIB, Prayer.ISHA), events.map { it.prayer })
        assertTrue(events.all { it.mode == AlertMode.ADHAN && it.kind == EventKind.PRAYER })
        assertTrue(events.single { it.prayer == Prayer.DHUHR }.jumuah)
        assertFalse(events.any { it.iftar })
    }

    @Test
    fun sunriseCanOnlyBeASilentNotice() {
        val events = day(Fixtures.londonFebruary, "2027-02-05", Fixtures.settings.withMode(Prayer.SUNRISE, AlertMode.ADHAN))
        assertEquals(AlertMode.SILENT, events.single { it.prayer == Prayer.SUNRISE }.mode)
    }

    @Test
    fun eachPrayerHasItsOwnMode() {
        val s = Fixtures.settings.withAllModes(AlertMode.VIBRATE).withMode(Prayer.ASR, AlertMode.OFF)
        val events = day(Fixtures.londonFebruary, "2027-02-05", s)
        assertEquals(4, events.size)
        assertTrue(events.all { it.mode == AlertMode.VIBRATE })
    }

    @Test
    fun iftarIsTheMaghribAlertAndFiresOnce() {
        val data = Fixtures.dubaiFebruary
        val events = day(data, "2027-02-19")
        val atMaghrib = events.filter { it.at == data.instant(LocalDate.of(2027, 2, 19), Prayer.MAGHRIB) }
        assertEquals(1, atMaghrib.size)
        assertTrue(atMaghrib.single().iftar)
        assertEquals(AlertMode.ADHAN, atMaghrib.single().mode)
        assertEquals(1, events.count { it.iftar })
    }

    @Test
    fun suhoorAndImsakAreNeverAnAdhan() {
        val data = Fixtures.dubaiFebruary // Imsak 10 minutes before Fajr
        val events = day(data, "2027-02-19")
        val suhoor = events.single { it.kind == EventKind.SUHOOR }
        val imsak = events.single { it.kind == EventKind.IMSAK }
        assertEquals(Fixtures.at("Asia/Dubai", "2027-02-19T04:53:00"), suhoor.at)
        assertEquals(Fixtures.at("Asia/Dubai", "2027-02-19T05:23:00"), imsak.at)
        assertEquals(AlertMode.CHIME, suhoor.mode)
        assertEquals(AlertMode.CHIME, imsak.mode)
        val vibrate = day(data, "2027-02-19", Fixtures.settings.copy(imsakMode = ImsakMode.VIBRATE))
        assertEquals(AlertMode.VIBRATE, vibrate.single { it.kind == EventKind.IMSAK }.mode)
    }

    @Test
    fun whereImsakIsFajrThereIsNoSecondAlert() {
        val data = Fixtures.londonFebruary
        val events = day(data, "2027-02-19")
        assertTrue(events.none { it.kind == EventKind.IMSAK })
        val fajr = data.instant(LocalDate.of(2027, 2, 19), Prayer.FAJR)!!
        assertEquals(1, events.count { it.at == fajr })
        assertEquals(fajr.minusSeconds(30 * 60), events.single { it.kind == EventKind.SUHOOR }.at)
    }

    @Test
    fun suhoorCanBeSwitchedOffAndNothingOfItOutsideRamadan() {
        assertTrue(day(Fixtures.dubaiFebruary, "2027-02-19", Fixtures.settings.copy(suhoorMinutes = 0)).none { it.kind == EventKind.SUHOOR })
        assertTrue(day(Fixtures.dubaiFebruary, "2027-02-03").none { it.kind == EventKind.SUHOOR || it.kind == EventKind.IMSAK })
    }

    @Test
    fun remindersComeBeforePrayersOnly() {
        val s = Fixtures.settings.copy(reminderMinutes = 15).withMode(Prayer.SUNRISE, AlertMode.SILENT)
        val events = day(Fixtures.londonFebruary, "2027-02-05", s)
        val reminders = events.filter { it.kind == EventKind.REMINDER }
        assertEquals(5, reminders.size)
        assertTrue(reminders.none { it.prayer == Prayer.SUNRISE })
        val asr = Fixtures.londonFebruary.instant(LocalDate.of(2027, 2, 5), Prayer.ASR)!!
        assertEquals(asr.minusSeconds(900), reminders.single { it.prayer == Prayer.ASR }.at)
    }

    @Test
    fun ishaThatEqualsTheNextFajrSoundsOnce() {
        val data = Fixtures.data(
            "Europe/Oslo",
            Fixtures.item("2027-6-1", "2:30 am", "10:20 pm", "1:19 am"),
            Fixtures.item("2027-6-2", "1:19 am", "10:21 pm", "1:18 am"),
        )
        val clash = Fixtures.at("Europe/Oslo", "2027-06-02T01:19:00")
        val events = Schedule.events(data, Fixtures.settings, clash.minusSeconds(60), clash.plusSeconds(60))
        assertEquals(listOf(Prayer.FAJR), events.map { it.prayer })
    }

    @Test
    fun onlyFutureAlertsWithStableIds() {
        val now = Fixtures.at("Europe/London", "2027-02-05T13:00:00")
        val events = Schedule.events(Fixtures.londonFebruary, Fixtures.settings, now, now.plusSeconds(86_400))
        assertTrue(events.all { it.at > now })
        assertEquals(events.size, events.map { it.id }.toSet().size)
        assertEquals("ms.2027-02-05.asr", events.first().id)
    }
}

class RamadanTest {
    @Test
    fun detectedFromTheHijriMonth() {
        val data = Fixtures.londonFebruary
        assertNull(Ramadan.day(data, LocalDate.of(2027, 2, 7), 0))
        assertEquals(1, Ramadan.day(data, LocalDate.of(2027, 2, 8), 0))
        assertEquals(12, Ramadan.day(data, LocalDate.of(2027, 2, 19), 0))
    }

    @Test
    fun adjustmentMovesTheStart() {
        val data = Fixtures.londonFebruary
        assertEquals(1, Ramadan.day(data, LocalDate.of(2027, 2, 7), 1))
        assertNull(Ramadan.day(data, LocalDate.of(2027, 2, 8), -1))
        assertEquals(1, Ramadan.day(data, LocalDate.of(2027, 2, 10), -2))
    }

    @Test
    fun adjustmentWorksAtTheEdgeOfTheCache() {
        val data = Fixtures.data("Europe/Oslo", Fixtures.item("2027-2-8", "5:00 am", "5:00 pm", "7:00 pm", "1448-09-01"))
        assertNull(Ramadan.day(data, LocalDate.of(2027, 2, 8), -1))
        assertEquals(3, Ramadan.day(data, LocalDate.of(2027, 2, 8), 2))
    }
}

class TodayTest {
    private val dubai = Fixtures.dubaiFebruary

    private fun view(text: String, settings: Settings = Fixtures.settings) =
        Today.view(dubai, settings, Fixtures.at("Asia/Dubai", text))!!

    @Test
    fun currentAndNext() {
        val v = view("2027-02-19T16:30:00")
        assertEquals(Prayer.MAGHRIB, v.next.prayer)
        assertTrue(v.next.iftar)
        assertEquals(Prayer.ASR, v.current!!.prayer)
        assertEquals(12, v.ramadanDay)
        assertEquals(RowState.NOW, v.rows.single { it.type == RowType.PRAYER && it.prayer == Prayer.ASR }.state)
        assertEquals(RowState.PAST, v.rows.single { it.type == RowType.IMSAK }.state)
        assertEquals(8, v.rows.size)
    }

    @Test
    fun fridayDhuhrIsJumuah() {
        assertTrue(view("2027-02-19T09:00:00").next.jumuah)
    }

    @Test
    fun betweenSunriseAndDhuhrNoPrayerIsCurrent() {
        val v = view("2027-02-03T09:00:00")
        assertNull(v.current)
        assertEquals(Prayer.DHUHR, v.next.prayer)
    }

    @Test
    fun afterIshaTheNextPrayerIsTomorrowsFajr() {
        val v = view("2027-02-03T23:00:00")
        assertEquals(Prayer.FAJR, v.next.prayer)
        assertEquals(LocalDate.of(2027, 2, 4), v.next.date)
        assertEquals(LocalDate.of(2027, 2, 3), v.date)
    }

    @Test
    fun beforeALateIshaItIsStillYesterday() {
        val data = Fixtures.data(
            "Europe/Oslo",
            Fixtures.item("2027-6-1", "2:30 am", "10:20 pm", "1:19 am"),
            Fixtures.item("2027-6-2", "2:30 am", "10:21 pm", "1:18 am"),
        )
        val v = Today.view(data, Fixtures.settings, Fixtures.at("Europe/Oslo", "2027-06-02T00:30:00"))!!
        assertEquals(LocalDate.of(2027, 6, 1), v.date)
        assertEquals(Prayer.ISHA, v.next.prayer)
        assertEquals(Prayer.MAGHRIB, v.current!!.prayer)
    }

    @Test
    fun anOutOfDateCacheAnswersNothing() {
        assertNull(Today.view(dubai, Fixtures.settings, Instant.parse("2027-05-01T00:00:00Z")))
    }
}

class FetchTest {
    private val london = Fixtures.settings

    @Test
    fun noMethodOrAsrUnlessTheUserChoseOne() {
        val auto = Fetch.monthUrl("https://muslimsalat.com", london, LocalDate.of(2026, 12, 3))!!
        assertEquals("https://muslimsalat.com/london/monthly.json?date=2026-12-03&ramadan=1", auto)
        val chosen = Fetch.monthUrl("https://x", london.copy(method = "mwl", asr = AsrChoice.HANAFI), LocalDate.of(2026, 12, 3))!!
        assertTrue(chosen.endsWith("&method=mwl&asr=hanafi"))
    }

    @Test
    fun placesAreEncodedAndCoordinatesRounded() {
        val named = london.copy(chosenPlace = SavedPlace("new york", "New York", "", ""))
        assertTrue(Fetch.monthUrl("https://x", named, LocalDate.of(2026, 12, 3))!!.startsWith("https://x/new%20york/"))
        val gps = london.copy(automaticLocation = true, deviceLat = 51.507412, deviceLng = -0.127789)
        assertTrue(Fetch.monthUrl("https://x", gps, LocalDate.of(2026, 12, 3))!!.startsWith("https://x/51.5074,-0.1278/"))
    }

    @Test
    fun theAstrolabeReadsNoonAtTheTopAndLightsTheNextPrayer() {
        val data = Fixtures.londonFebruary
        val zone = data.meta.zone
        fun dial(wallClock: String): AstrolabeModel {
            val now = Fixtures.at("Europe/London", wallClock)
            return AstrolabeModel.of(Today.view(data, Fixtures.settings, now)!!, zone, now)
        }

        val noon = dial("2027-02-02T12:00:00")
        assertEquals(0f, noon.rule, 0.01f)
        assertTrue(noon.isDay)
        assertEquals(6, noon.beads.size)
        val next = noon.beads.single { it.state == RowState.NEXT }
        assertEquals(next.angle, noon.remaining.start + noon.remaining.sweep, 0.01f)

        // After Isha the next prayer is tomorrow's Fajr, over the bottom of the dial.
        val night = dial("2027-02-02T23:00:00")
        assertFalse(night.isDay)
        assertEquals(Prayer.FAJR, night.beads.single { it.state == RowState.NEXT }.prayer)
        assertTrue(night.remaining.sweep > 0f && night.remaining.sweep < 180f)
    }

    @Test
    fun shareLinksAreTheWebsitesOwn() {
        val day = LocalDate.of(2026, 12, 7)
        assertEquals("https://muslimsalat.com/london?d=2026-12-07", Share.day(london, day))
        assertEquals("https://muslimsalat.com/london?d=2026-12-07&view=calendar#month", Share.month(london, day))
        assertEquals("https://muslimsalat.com/london/ramadan?d=2026-12-07", Share.ramadan(london, day))
        val chosen = london.copy(method = "mwl", asr = AsrChoice.HANAFI)
        assertEquals("https://x/london?d=2026-12-07&method=mwl&asr=hanafi", Share.day(chosen, day, "https://x"))
        assertEquals("https://x/london?d=2026-12-07&method=mwl&asr=hanafi&view=calendar#month", Share.month(chosen, day, "https://x"))
        val gps = london.copy(automaticLocation = true, deviceLat = 51.507412, deviceLng = -0.127789)
        assertEquals("https://x/51.5074,-0.1278?d=2026-12-07", Share.day(gps, day, "https://x"))
        val named = london.copy(chosenPlace = SavedPlace("new york", "New York", "", ""))
        assertEquals("https://x/new%20york?d=2026-12-07", Share.day(named, day, "https://x"))
        assertNull(Share.day(Settings(), day))
    }

    @Test
    fun aFewDaysBackAndNextMonth() {
        assertEquals(listOf(LocalDate.of(2026, 12, 3), LocalDate.of(2027, 1, 1)), Fetch.monthDates(LocalDate.of(2026, 12, 6)))
        assertEquals(
            listOf(LocalDate.of(2026, 11, 28), LocalDate.of(2026, 12, 1), LocalDate.of(2027, 1, 1)),
            Fetch.monthDates(LocalDate.of(2026, 12, 1)),
        )
    }

    @Test
    fun whenToFetchAgain() {
        val data = Fixtures.londonFebruary
        val now = Fixtures.at("Europe/London", "2027-02-02T12:00:00")
        val cache = CacheInfo(london.requestKey()!!, now.minusSeconds(3600), "v1", "Europe/London")
        fun needed(
            s: Settings = london, version: String? = "v1", zone: String = "Europe/London", at: Instant = now,
        ) = Fetch.needed(cache, data, s, version, zone, at)
        assertFalse(needed())
        assertFalse("a failed update check changes nothing", needed(version = null))
        assertTrue("new data_version", needed(version = "v2"))
        assertTrue("method chosen", needed(s = london.copy(method = "mwl")))
        assertTrue("asr chosen", needed(s = london.copy(asr = AsrChoice.HANAFI)))
        assertTrue("device time zone", needed(zone = "Europe/Paris"))
        assertTrue("running out", needed(at = now.plusSeconds(9 * 86_400)))
        assertTrue(Fetch.needed(null, null, london, null, "Europe/London", now))
        assertFalse(Fetch.needed(null, null, Settings(), null, "Europe/London", now))
    }
}

class UpdateTest {
    private val body = """{"data_revision":1,"data_version":"abc","notice":{"id":"n1","text":"Hello"},
        "platforms":{"android":{"latest":"1.10.0","minimum":"1.0.0","store_url":"","message":""}}}"""

    @Test
    fun versionsCompareAsNumbers() {
        assertTrue(Updates.compare("1.10.0", "1.9.0") > 0)
        assertEquals(0, Updates.compare("1.0", "1.0.0"))
        assertTrue(Updates.compare("1.0.1", "1.1") < 0)
    }

    @Test
    fun otherAnswersAreIgnored() {
        // Until apps.json is deployed the live address answers "place not found".
        assertNull(Updates.parse("""{"status_valid":0,"query":"apps"}"""))
        assertNull(Updates.parse("<html>"))
        assertNotNull(Updates.parse(body))
    }

    @Test
    fun noticeAndUpdateShowOnce() {
        val info = Updates.parse(body)
        val first = Updates.banner(false, "1.0.0", info, UpdateMemory(), false)
        assertTrue(first is Banner.NoticeBanner)
        val second = Updates.banner(false, "1.0.0", info, UpdateMemory(seenNotice = "n1"), false)
        assertEquals(Banner.UpdateAvailable("1.10.0", ""), second)
        assertNull(Updates.banner(false, "1.0.0", info, UpdateMemory("1.10.0", "n1"), false))
        assertEquals(Banner.Offline, Updates.banner(false, "1.0.0", info, UpdateMemory("1.10.0", "n1"), true))
    }

    @Test
    fun tooOldPersistsButNeverTouchesAlerts() {
        val info = Updates.parse(body.replace("\"minimum\":\"1.0.0\"", "\"minimum\":\"1.5.0\""))
        val banner = Updates.banner(false, "1.0.0", info, UpdateMemory("1.10.0", "n1"), false)
        assertTrue(banner is Banner.UpdateRequired)
        // The schedule does not know about versions at all: the same five alerts.
        val now = Fixtures.at("Europe/London", "2027-02-05T00:00:00")
        assertEquals(5, Schedule.events(Fixtures.londonFebruary, Fixtures.settings, now, now.plusSeconds(86_000)).size)
        assertEquals(Banner.AlarmPermission, Updates.banner(true, "1.0.0", info, UpdateMemory(), false))
    }
}

class QiblaTest {
    @Test
    fun londonToTheKaaba() {
        assertEquals(118.99, Qibla.bearing(51.508129, -0.128005), 0.1)
        assertEquals(4794.0, Qibla.distanceToKaabaKm(51.508129, -0.128005), 5.0)
    }

    @Test
    fun turningTheShortWay() {
        assertEquals(37.0, Qibla.turn(119.0, 82.0), 1e-9)
        assertEquals(-20.0, Qibla.turn(350.0, 10.0), 1e-9)
        assertEquals(20.0, Qibla.turn(10.0, 350.0), 1e-9)
        assertTrue(Qibla.facing(Qibla.turn(119.0, 117.0)))
        assertEquals(1.0, Qibla.trueHeading(359.5, 1.5), 1e-9)
    }

    @Test
    fun movingAboutFiveKilometresRefetches() {
        assertTrue(Qibla.moved(null, null, 51.5, -0.12))
        assertFalse(Qibla.moved(51.5074, -0.1278, 51.53, -0.12))
        assertTrue(Qibla.moved(51.5074, -0.1278, 53.4808, -2.2426))
    }
}

class SettingsTest {
    @Test
    fun savedAndReadBack() {
        val s = Settings(
            setupDone = true, automaticLocation = true, deviceLat = 1.5, deviceLng = 2.5,
            chosenPlace = SavedPlace("q", "c", "s", "n"), savedPlaces = listOf(SavedPlace("a", "b", "c", "d")),
            method = "mwl", methodName = "Muslim World League", asr = AsrChoice.HANAFI, reminderMinutes = 10,
            suhoorMinutes = 45, hijriAdjust = -1, breakThrough = true, ongoingCountdown = true,
        ).withMode(Prayer.ASR, AlertMode.CHIME)
        assertEquals(s, SettingsJson.read(SettingsJson.write(s)))
    }

    @Test
    fun defaultsAreAutomatic() {
        val s = SettingsJson.read(null)
        assertNull(s.method)
        assertEquals(AsrChoice.AUTO, s.asr)
        assertEquals(Settings(), SettingsJson.read("not json"))
    }
}

class AlertDecisionTest {
    private val normal = DeviceState(exactAlarms = true, ringer = Ringer.NORMAL, doNotDisturb = false, inCall = false)

    @Test
    fun quietModesAreHonouredUnlessAllowedThrough() {
        assertEquals(AdhanAction.Play, AlertDecision.adhan(normal, false))
        assertEquals(AdhanAction.Quiet(QuietReason.DO_NOT_DISTURB), AlertDecision.adhan(normal.copy(doNotDisturb = true), false))
        assertEquals(AdhanAction.Quiet(QuietReason.SILENT), AlertDecision.adhan(normal.copy(ringer = Ringer.SILENT), false))
        assertEquals(AdhanAction.Quiet(QuietReason.VIBRATE), AlertDecision.adhan(normal.copy(ringer = Ringer.VIBRATE), false))
        assertEquals(AdhanAction.Play, AlertDecision.adhan(normal.copy(doNotDisturb = true, ringer = Ringer.SILENT), true))
    }

    @Test
    fun aCallIsNeverInterruptedAndNoPermissionMeansTheShortTakbir() {
        assertEquals(AdhanAction.Quiet(QuietReason.CALL), AlertDecision.adhan(normal.copy(inCall = true), true))
        assertEquals(AdhanAction.ShortTakbir, AlertDecision.adhan(normal.copy(exactAlarms = false), true))
    }
}
