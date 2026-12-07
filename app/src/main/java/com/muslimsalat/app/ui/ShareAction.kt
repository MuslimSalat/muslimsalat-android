package com.muslimsalat.app.ui

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.muslimsalat.app.R
import com.muslimsalat.app.core.Share
import com.muslimsalat.app.data.AppState
import java.time.LocalDate

/** What a share button sends: a line of words, then the website's link for the place. */
enum class ShareWhat { DAY, MONTH }

/** The share sheet with the link; WhatsApp and the like draw the preview picture from the page. */
fun shareTimes(context: Context, state: AppState, date: LocalDate, what: ShareWhat, ramadan: Boolean) {
    val settings = state.settings
    val city = state.data?.meta?.city?.ifBlank { null } ?: settings.chosenPlace?.let { it.city.ifBlank { it.query } } ?: return
    val (url, text) = when {
        what == ShareWhat.DAY -> Share.day(settings, date) to context.getString(R.string.share_day_text, city, Words.date(context, date))
        ramadan -> Share.ramadan(settings, date) to context.getString(R.string.share_ramadan_text, city)
        else -> Share.month(settings, date) to context.getString(R.string.share_month_text, city, Words.longDate(context, date))
    }
    if (url == null) return
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, text)
        putExtra(Intent.EXTRA_TEXT, "$text\n$url")
    }
    context.startActivity(Intent.createChooser(send, context.getString(R.string.share_chooser)))
}

/** The share button of a screen. */
@Composable
fun ShareButton(state: AppState, date: LocalDate, what: ShareWhat, ramadan: Boolean = false) {
    val context = LocalContext.current
    val label = stringResource(if (what == ShareWhat.DAY) R.string.share_times_label else R.string.share_calendar_label)
    IconTap(Icons.share, label, { shareTimes(context, state, date, what, ramadan) }, color = LocalPalette.current.goldText)
}
