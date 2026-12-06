package com.muslimsalat.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.muslimsalat.app.BuildConfig
import com.muslimsalat.app.R
import com.muslimsalat.app.alarm.Playing
import com.muslimsalat.app.core.AlertMode
import com.muslimsalat.app.core.Banner
import com.muslimsalat.app.core.Prayer
import com.muslimsalat.app.core.Updates
import com.muslimsalat.app.data.AppState
import com.muslimsalat.app.store.UpdateStep
import java.time.Duration

class BannerActions(
    val allowNotifications: () -> Unit = {},
    val allowExact: () -> Unit = {},
    val update: (required: Boolean) -> Unit = {},
    val dismissUpdate: (version: String) -> Unit = {},
    val restart: () -> Unit = {},
    val later: () -> Unit = {},
    val readNotice: (url: String) -> Unit = {},
    val seeNotice: (id: String) -> Unit = {},
)

/** Whether any prayer is meant to be heard, and so needs the permissions. */
private fun wantsAlerts(state: AppState) = Prayer.entries.any { state.settings.mode(it) != AlertMode.OFF }

/** At most one message above the times, the most urgent first. */
@Composable
fun HomeBanner(state: AppState, permissions: Permissions, step: UpdateStep, actions: BannerActions) {
    val context = LocalContext.current
    if (!permissions.notifications && wantsAlerts(state)) {
        Notice(
            Icons.warn, stringResource(R.string.notifications_off_title), stringResource(R.string.notifications_off_text), Modifier.testTag("banner"),
            actions = { AppButton(stringResource(R.string.allow_notifications), actions.allowNotifications, height = 44.dp) },
        )
        return
    }
    val adhanWanted = Prayer.entries.any { state.settings.mode(it) == AlertMode.ADHAN }
    val banner = Updates.banner(
        alarmDenied = !permissions.exactAlarms && adhanWanted,
        installed = BuildConfig.VERSION_NAME,
        info = state.apps,
        memory = state.memory,
        offline = state.offline && state.data != null,
    )
    val required = banner is Banner.UpdateRequired
    // A download under way takes the place of the "available" banner.
    if (step != UpdateStep.Idle && banner != Banner.AlarmPermission) {
        DownloadBanner(step, actions)
        return
    }
    val tag = Modifier.testTag("banner")
    when (banner) {
        Banner.AlarmPermission -> Notice(
            Icons.warn, stringResource(R.string.late_title), stringResource(R.string.late_text), tag,
            actions = { AppButton(stringResource(R.string.action_allow_exact), actions.allowExact, height = 44.dp) },
        )
        is Banner.UpdateRequired -> Notice(
            Icons.warn, stringResource(R.string.please_update), joined(stringResource(R.string.too_old), banner.message, stringResource(R.string.still_work)), tag,
            actions = { AppButton(stringResource(R.string.update_now), { actions.update(required) }, height = 44.dp) },
        )
        is Banner.NoticeBanner -> Notice(
            Icons.info, stringResource(R.string.notice), banner.notice.text, tag,
            onClose = { actions.seeNotice(banner.notice.id) },
            actions = {
                if (banner.notice.url.startsWith("https://")) {
                    AppButton(stringResource(R.string.read_more), { actions.readNotice(banner.notice.url) }, look = ButtonLook.LINE, height = 44.dp)
                }
                AppButton(stringResource(R.string.got_it), { actions.seeNotice(banner.notice.id) }, look = ButtonLook.TEXT, height = 44.dp)
            },
        )
        is Banner.UpdateAvailable -> Notice(
            Icons.update, stringResource(R.string.update_available), joined(stringResource(R.string.version, banner.version) + ".", banner.message), tag,
            onClose = { actions.dismissUpdate(banner.version) },
            actions = { AppButton(stringResource(R.string.update), { actions.update(required) }, height = 44.dp) },
        )
        Banner.Offline -> {
            val data = state.data ?: return
            val saved = state.cache?.fetchedAt?.let { Words.longDate(context, data.dateAt(it)) }.orEmpty()
            Notice(Icons.cloudOff, stringResource(R.string.offline), stringResource(R.string.offline_text, saved, Words.longDate(context, data.lastDate)), tag, Tone.OK)
        }
        null -> Unit
    }
}

private fun joined(vararg parts: String) = parts.filter { it.isNotBlank() }.joinToString(" ")

@Composable
private fun DownloadBanner(step: UpdateStep, actions: BannerActions) {
    when (step) {
        is UpdateStep.Downloading -> Notice(
            Icons.update, stringResource(R.string.downloading), stringResource(R.string.downloading_text, step.percent), Modifier.testTag("banner"),
            extra = { ProgressLine(step.percent / 100f, Modifier.padding(top = 8.dp)) },
        )
        UpdateStep.Ready -> Notice(
            Icons.check, stringResource(R.string.ready_title), stringResource(R.string.ready_text), Modifier.testTag("banner"),
            actions = {
                AppButton(stringResource(R.string.restart_now), actions.restart, height = 44.dp)
                AppButton(stringResource(R.string.later), actions.later, look = ButtonLook.TEXT, height = 44.dp)
            },
        )
        UpdateStep.Idle -> Unit
    }
}

/** Across the top of the app while the adhan plays. */
@Composable
fun AdhanBar(playing: Playing, elapsed: Long, keyboard: Boolean, stop: () -> Unit, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    val context = LocalContext.current
    val name = Words.prayer(context, playing.event.prayer, playing.event.jumuah, playing.event.iftar)
    val text = stringResource(
        R.string.adhan_bar, name,
        Words.countdown(Duration.ofSeconds(elapsed / 1000)), Words.countdown(Duration.ofSeconds(playing.durationMs / 1000)),
    )
    Row(
        modifier.fillMaxWidth().background(p.gold, CardShape).padding(horizontal = 14.dp, vertical = 8.dp).testTag("adhan-bar"),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Glyph(Icons.sound, 22.dp, p.onGold)
        Txt(text, Type.bodyBold, p.onGold, Modifier.weight(1f))
        if (keyboard) Txt(stringResource(R.string.space_stops), Type.small, p.onGold)
        Box(
            Modifier.heightIn(min = 40.dp).tap(Pill, onClick = stop).background(DarkPalette.bg, Pill).padding(horizontal = 20.dp),
            Alignment.Center,
        ) { Txt(stringResource(R.string.action_stop), Type.bodyBold, DarkPalette.ink) }
    }
}
