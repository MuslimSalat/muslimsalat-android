@file:SuppressLint("RestrictedApi") // Glance's resource ColorProvider is its documented way to follow day and night colours

package com.muslimsalat.app.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.os.SystemClock
import android.util.TypedValue
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.ColorFilter
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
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

private fun style(size: Float, color: ColorProvider = ink, bold: Boolean = false, serif: Boolean = false, align: TextAlign = TextAlign.Start) =
    TextStyle(
        color = color, fontSize = size.sp, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
        fontFamily = if (serif) FontFamily.Serif else null, textAlign = align,
    )

/**
 * How much bigger than its smallest size a widget has been made. Text grows with it, so a
 * widget stretched across the home screen is filled, not left with empty space around its
 * smallest layout.
 */
@Composable
private fun scale(smallest: DpSize): Float {
    val size = LocalSize.current
    return minOf(size.width / smallest.width, size.height / smallest.height).coerceIn(0.9f, 2.4f)
}

/** The height left in the widget once [used] dp are taken up (never less than a small gap). */
@Composable
private fun freeHeight(used: Float): Float = (LocalSize.current.height.value - used).coerceAtLeast(4f)

/** A widget that opens the app, and says so when there is nothing to show yet. */
abstract class PrayerWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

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
                    Text(context.getString(R.string.app_name), style = style(16f, goldText, true, true))
                    Text(context.getString(if (state.settings.setupDone) R.string.widget_open else R.string.widget_set_up), style = style(12f, muted))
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
private fun Countdown(layout: Int, until: Instant, now: Instant, textSp: Float) {
    val views = RemoteViews(LocalContext.current.packageName, layout)
    views.setTextViewTextSize(R.id.countdown, TypedValue.COMPLEX_UNIT_SP, textSp)
    views.setChronometerCountDown(R.id.countdown, true)
    views.setChronometer(R.id.countdown, SystemClock.elapsedRealtime() + (until.toEpochMilli() - now.toEpochMilli()), null, true)
    AndroidRemoteViews(views)
}

private val NEXT_SMALLEST = DpSize(150.dp, 150.dp)
private val TODAY_SMALLEST = DpSize(300.dp, 140.dp)
private val SLIM_SMALLEST = DpSize(300.dp, 56.dp)

class NextWidget : PrayerWidget() {
    @Composable
    override fun Body(state: AppState, view: TodayView, now: Instant) {
        val context = LocalContext.current
        val s = scale(NEXT_SMALLEST)
        val ramadan = view.ramadanDay
        val fajr = view.rows.firstOrNull { it.type == RowType.PRAYER && it.prayer == Prayer.FAJR }
        val line = if (ramadan != null && fajr != null) {
            context.getString(R.string.suhoor_ends, clock(state, fajr.at))
        } else {
            context.getString(R.string.at_time, clock(state, view.next.at))
        }
        // Free height is shared above and below the middle, worked out from the real size.
        val gap = freeHeight(14f * 2 + (12 * 1.5f + 24 * 1.6f + 30 * 1.6f + 12 * 1.5f) * s) / 2
        Column(GlanceModifier.fillMaxSize()) {
            if (ramadan != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(ImageProvider(R.drawable.widget_moon), null, GlanceModifier.size((14 * s).dp), colorFilter = ColorFilter.tint(goldText))
                    Spacer(GlanceModifier.width((4 * s).dp))
                    Text(context.getString(R.string.ramadan_day, ramadan), style = style(12f * s, goldText, true), maxLines = 1)
                }
            } else {
                Text(state.data!!.meta.city, style = style(12f * s, muted, true), maxLines = 1)
            }
            Spacer(GlanceModifier.height(gap.dp))
            Text(nextName(view), style = style(24f * s, ink, true, true), maxLines = 1)
            Row { Countdown(R.layout.widget_countdown_large, view.next.at, now, 30f * s) }
            Spacer(GlanceModifier.height(gap.dp))
            Text(line, style = style(12f * s, muted), maxLines = 2)
        }
    }
}

class TodayWidget : PrayerWidget() {
    @Composable
    override fun Body(state: AppState, view: TodayView, now: Instant) {
        val context = LocalContext.current
        val data = state.data!!
        val s = scale(TODAY_SMALLEST)
        val gap = freeHeight(14f * 2 + (32 + 62f) * s)
        Column(GlanceModifier.fillMaxSize()) {
            Box(GlanceModifier.fillMaxWidth().height((32 * s).dp)) {
                Row(GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                    Text(context.getString(R.string.next_in, nextName(view)), style = style(13f * s, muted, true), maxLines = 1)
                    Spacer(GlanceModifier.width((8 * s).dp))
                    Countdown(R.layout.widget_countdown_medium, view.next.at, now, 24f * s)
                }
                Box(GlanceModifier.fillMaxSize(), contentAlignment = Alignment.CenterEnd) {
                    Text(data.meta.city, style = style(12f * s, muted, true), maxLines = 1)
                }
            }
            // Spare height goes to the prayer cells (taller cells and highlight), not to a blank gap.
            Spacer(GlanceModifier.height((gap * 0.4f).dp))
            Row(GlanceModifier.fillMaxWidth()) {
                view.rows.filter { it.type == RowType.PRAYER && it.prayer.isPrayer }.forEach { row ->
                    val color = when (row.state) {
                        RowState.PAST -> dim
                        RowState.NOW -> goldText
                        else -> ink
                    }
                    val cell = GlanceModifier.defaultWeight().padding(vertical = (8 * s + gap * 0.3f).dp)
                    Column(
                        if (row.state == RowState.NOW) cell.background(soft).cornerRadius(12.dp) else cell,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(Words.prayer(context, row.prayer, row.jumuah), style = style(11f * s, color, align = TextAlign.Center), maxLines = 1)
                        Spacer(GlanceModifier.height((2 * s).dp))
                        Text(Words.shortTime(context, state.settings, row.at, data.meta.zone), style = style(15f * s, color, true, align = TextAlign.Center), maxLines = 1)
                    }
                }
            }
        }
    }
}

class SlimWidget : PrayerWidget() {
    @Composable
    override fun Body(state: AppState, view: TodayView, now: Instant) {
        val context = LocalContext.current
        val s = scale(SLIM_SMALLEST)
        val city = state.data!!.meta.city
        val current = view.current
        Box(GlanceModifier.fillMaxSize()) {
            Row(GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                Image(
                    ImageProvider(R.drawable.logo), context.getString(R.string.app_name),
                    GlanceModifier.size((40 * s).dp).cornerRadius((10 * s).dp),
                )
                Spacer(GlanceModifier.width((10 * s).dp))
                Column {
                    Text("${nextName(view)} ${clock(state, view.next.at)}", style = style(15f * s, ink, true), maxLines = 1)
                    val sub = if (current != null) {
                        context.getString(R.string.now_and_city, Words.prayer(context, current.prayer, current.jumuah, current.iftar), city)
                    } else {
                        city
                    }
                    Text(sub, style = style(12f * s, muted), maxLines = 1)
                }
            }
            // The countdown sits over the right edge, in its own layer, so it never pushes the text.
            Box(GlanceModifier.fillMaxSize(), contentAlignment = Alignment.CenterEnd) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Countdown(R.layout.widget_countdown_medium, view.next.at, now, 22f * s)
                }
            }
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
