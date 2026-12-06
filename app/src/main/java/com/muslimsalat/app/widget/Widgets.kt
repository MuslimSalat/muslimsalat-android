@file:SuppressLint("RestrictedApi") // Glance's resource ColorProvider is its documented way to follow day and night colours

package com.muslimsalat.app.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.os.SystemClock
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontFamily
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import android.annotation.SuppressLint
import androidx.glance.unit.ColorProvider
import com.muslimsalat.app.R
import com.muslimsalat.app.app
import com.muslimsalat.app.core.Prayer
import com.muslimsalat.app.core.RowState
import com.muslimsalat.app.core.RowType
import com.muslimsalat.app.core.Today
import com.muslimsalat.app.core.TodayView
import com.muslimsalat.app.data.AppState
import com.muslimsalat.app.ui.MainActivity
import com.muslimsalat.app.ui.Words
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import java.time.Instant

enum class WidgetKind(val label: Int, val about: Int, val receiver: Class<out GlanceAppWidgetReceiver>) {
    NEXT(R.string.widget_next, R.string.widget_next_about, NextWidgetReceiver::class.java),
    TODAY(R.string.widget_today, R.string.widget_today_about, TodayWidgetReceiver::class.java),
    SLIM(R.string.widget_slim, R.string.widget_slim_about, SlimWidgetReceiver::class.java),
}

object Widgets {
    /** Moved on every change, so a widget already being drawn reads the clock again. */
    internal val tick = MutableStateFlow(0L)

    fun update(context: Context, scope: CoroutineScope) {
        val app = context.applicationContext
        tick.value = System.nanoTime()
        scope.launch(Dispatchers.Default) {
            runCatching {
                NextWidget().updateAll(app)
                TodayWidget().updateAll(app)
                SlimWidget().updateAll(app)
            }
        }
    }

    fun pin(context: Context, kind: WidgetKind) {
        val manager = context.getSystemService(AppWidgetManager::class.java) ?: return
        if (manager.isRequestPinAppWidgetSupported) manager.requestPinAppWidget(ComponentName(context, kind.receiver), null, null)
    }
}

private val card = ColorProvider(R.color.widget_card)
private val ink = ColorProvider(R.color.widget_ink)
private val muted = ColorProvider(R.color.widget_muted)
private val dim = ColorProvider(R.color.widget_dim)
private val goldText = ColorProvider(R.color.widget_gold)
private val soft = ColorProvider(R.color.widget_soft)

private fun style(size: Int, color: ColorProvider = ink, bold: Boolean = false, serif: Boolean = false, align: TextAlign = TextAlign.Start) =
    TextStyle(
        color = color, fontSize = size.sp, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
        fontFamily = if (serif) FontFamily.Serif else null, textAlign = align,
    )

/** A widget that opens the app, and says so when there is nothing to show yet. */
abstract class PrayerWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val state by context.app.repo.state.collectAsState()
            val tick by Widgets.tick.collectAsState()
            val now = remember(tick, state) { Instant.now() }
            val data = state.data
            val view = if (state.settings.setupDone && data != null) Today.view(data, state.settings, now) else null
            Column(
                GlanceModifier.fillMaxSize().appWidgetBackground().background(card).cornerRadius(24.dp)
                    .padding(14.dp).clickable(actionStartActivity<MainActivity>()),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (view == null || data == null) {
                    Text(context.getString(R.string.app_name), style = style(16, goldText, true, true))
                    Text(context.getString(if (state.settings.setupDone) R.string.widget_open else R.string.widget_set_up), style = style(12, muted))
                } else {
                    Body(state, view, now)
                }
            }
        }
    }

    @Composable
    protected abstract fun Body(state: AppState, view: TodayView, now: Instant)
}

@Composable
private fun nextName(view: TodayView): String {
    val context = LocalContext.current
    val next = view.next
    return if (next.iftar) context.getString(R.string.iftar) else Words.prayer(context, next.prayer, next.jumuah)
}

@Composable
private fun clock(state: AppState, at: Instant): String =
    Words.time(LocalContext.current, state.settings, at, state.data!!.meta.zone)

/** A live countdown the home screen runs by itself. */
@Composable
private fun Countdown(layout: Int, until: Instant, now: Instant) {
    val views = RemoteViews(LocalContext.current.packageName, layout)
    views.setChronometerCountDown(R.id.countdown, true)
    views.setChronometer(R.id.countdown, SystemClock.elapsedRealtime() + (until.toEpochMilli() - now.toEpochMilli()), null, true)
    AndroidRemoteViews(views)
}

class NextWidget : PrayerWidget() {
    @Composable
    override fun Body(state: AppState, view: TodayView, now: Instant) {
        val context = LocalContext.current
        val ramadan = view.ramadanDay
        if (ramadan != null) {
            Text(context.getString(R.string.ramadan_day, ramadan), style = style(12, goldText, true), maxLines = 1)
        } else {
            Text(state.data!!.meta.city, style = style(12, muted, true), maxLines = 1)
        }
        Text(nextName(view), style = style(22, ink, true, true), maxLines = 1)
        Countdown(R.layout.widget_countdown_large, view.next.at, now)
        val fajr = view.rows.firstOrNull { it.type == RowType.PRAYER && it.prayer == Prayer.FAJR }
        val line = if (ramadan != null && fajr != null) {
            context.getString(R.string.suhoor_ends, clock(state, fajr.at))
        } else {
            context.getString(R.string.at_time, clock(state, view.next.at))
        }
        Text(line, style = style(12, muted), maxLines = 1)
    }
}

class TodayWidget : PrayerWidget() {
    @Composable
    override fun Body(state: AppState, view: TodayView, now: Instant) {
        val context = LocalContext.current
        val data = state.data!!
        Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(context.getString(R.string.next_in, nextName(view)), style = style(13, muted, true), maxLines = 1)
            Spacer(GlanceModifier.width(8.dp))
            Countdown(R.layout.widget_countdown_medium, view.next.at, now)
            Spacer(GlanceModifier.defaultWeight())
            Text(data.meta.city, style = style(12, muted, true), maxLines = 1)
        }
        Spacer(GlanceModifier.height(6.dp))
        Row(GlanceModifier.fillMaxWidth()) {
            view.rows.filter { it.type == RowType.PRAYER && it.prayer.isPrayer }.forEach { row ->
                val color = when (row.state) {
                    RowState.PAST -> dim
                    RowState.NOW -> goldText
                    else -> ink
                }
                val cell = GlanceModifier.defaultWeight().padding(vertical = 6.dp)
                Column(
                    if (row.state == RowState.NOW) cell.background(soft).cornerRadius(12.dp) else cell,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(Words.prayer(context, row.prayer, row.jumuah), style = style(11, color, align = TextAlign.Center), maxLines = 1)
                    Text(Words.shortTime(context, state.settings, row.at, data.meta.zone), style = style(14, color, true, align = TextAlign.Center), maxLines = 1)
                }
            }
        }
    }
}

class SlimWidget : PrayerWidget() {
    @Composable
    override fun Body(state: AppState, view: TodayView, now: Instant) {
        val context = LocalContext.current
        val city = state.data!!.meta.city
        val current = view.current
        Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Image(ImageProvider(R.drawable.logo), context.getString(R.string.app_name), GlanceModifier.size(40.dp))
            Spacer(GlanceModifier.width(10.dp))
            Column(GlanceModifier.defaultWeight()) {
                Text("${nextName(view)} ${clock(state, view.next.at)}", style = style(15, ink, true), maxLines = 1)
                val sub = if (current != null) {
                    context.getString(R.string.now_and_city, Words.prayer(context, current.prayer, current.jumuah, current.iftar), city)
                } else {
                    city
                }
                Text(sub, style = style(12, muted), maxLines = 1)
            }
            Countdown(R.layout.widget_countdown_medium, view.next.at, now)
        }
    }
}

class NextWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = NextWidget()
}

class TodayWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TodayWidget()
}

class SlimWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SlimWidget()
}
