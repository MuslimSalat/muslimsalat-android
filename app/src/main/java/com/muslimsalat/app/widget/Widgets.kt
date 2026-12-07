package com.muslimsalat.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.util.Log
import android.util.SizeF
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import com.muslimsalat.app.R
import com.muslimsalat.app.app
import com.muslimsalat.app.core.AstrolabeModel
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
import kotlinx.coroutines.launch
import java.time.Instant
import kotlin.math.min
import kotlin.math.roundToInt

enum class WidgetKind(val label: Int, val about: Int, val receiver: Class<out PrayerWidget>) {
    NEXT(R.string.widget_next, R.string.widget_next_about, NextWidgetReceiver::class.java),
    TODAY(R.string.widget_today, R.string.widget_today_about, TodayWidgetReceiver::class.java),
    SLIM(R.string.widget_slim, R.string.widget_slim_about, SlimWidgetReceiver::class.java),
}

object Widgets {
    fun update(context: Context, scope: CoroutineScope) {
        val app = context.applicationContext
        scope.launch(Dispatchers.Default) {
            val manager = app.getSystemService(AppWidgetManager::class.java) ?: return@launch
            WidgetKind.entries.forEach { kind ->
                manager.getAppWidgetIds(ComponentName(app, kind.receiver)).forEach { id ->
                    WidgetViews(app, kind).tryShow(manager, id)
                }
            }
        }
    }

    fun pin(context: Context, kind: WidgetKind) {
        val manager = context.getSystemService(AppWidgetManager::class.java) ?: return
        if (manager.isRequestPinAppWidgetSupported) manager.requestPinAppWidget(ComponentName(context, kind.receiver), null, null)
    }
}

/** A home screen widget: redrawn when the system asks, when its size changes and at each prayer. */
abstract class PrayerWidget(private val kind: WidgetKind) : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) = redraw(context, manager, ids)

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) =
        redraw(context, manager, intArrayOf(id))

    private fun redraw(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val pending = goAsync()
        val app = context.applicationContext
        Thread {
            try {
                ids.forEach { WidgetViews(app, kind).tryShow(manager, it) }
            } finally {
                pending.finish()
            }
        }.start()
    }
}

class NextWidgetReceiver : PrayerWidget(WidgetKind.NEXT)

class TodayWidgetReceiver : PrayerWidget(WidgetKind.TODAY)

class SlimWidgetReceiver : PrayerWidget(WidgetKind.SLIM)

/**
 * Builds what one widget shows at the size it has. Every layout leads with the astrolabe and gives
 * the rest of its space to words, so a resized widget changes shape rather than growing a gap.
 */
internal class WidgetViews(
    private val context: Context,
    private val kind: WidgetKind,
    private val state: AppState = context.app.repo.current,
    private val now: Instant = Instant.now(),
) {
    private val data = state.data
    private val view: TodayView? = if (state.settings.setupDone && data != null) Today.view(data, state.settings, now) else null
    private val art = HashMap<Pair<AstrolabeLevel, Int>, Bitmap>()

    fun show(manager: AppWidgetManager, id: Int) {
        manager.updateAppWidget(id, views(manager.getAppWidgetOptions(id)))
    }

    /** One widget that cannot be drawn must not stop the others. */
    fun tryShow(manager: AppWidgetManager, id: Int) {
        runCatching { show(manager, id) }.onFailure { Log.w("Widgets", "Could not draw widget $id", it) }
    }

    private fun views(options: Bundle): RemoteViews {
        if (view == null) return message()
        val fallback = when (kind) {
            WidgetKind.NEXT -> SizeF(160f, 160f)
            WidgetKind.TODAY -> SizeF(320f, 160f)
            WidgetKind.SLIM -> SizeF(320f, 64f)
        }
        if (Build.VERSION.SDK_INT >= 31) {
            @Suppress("DEPRECATION")
            val sizes = options.getParcelableArrayList<SizeF>(AppWidgetManager.OPTION_APPWIDGET_SIZES)
            if (!sizes.isNullOrEmpty()) return RemoteViews(sizes.associateWith { sized(it) })
        }
        fun option(key: String, other: Float) = options.getInt(key).let { if (it > 0) it.toFloat() else other }
        // Before Android 12 the launcher gives a range: narrow and tall in portrait, wide and short in landscape.
        val portrait = SizeF(
            option(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, fallback.width),
            option(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, fallback.height),
        )
        val landscape = SizeF(
            option(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, fallback.width),
            option(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, fallback.height),
        )
        return RemoteViews(sized(landscape), sized(portrait))
    }

    /** The layout that suits [size], in dp. */
    fun sized(size: SizeF): RemoteViews {
        val w = size.width
        val h = size.height
        return when {
            h < 100f || (kind == WidgetKind.SLIM && h < 130f) || (kind != WidgetKind.TODAY && w > h * 2.6f) -> bar(w, h)
            kind != WidgetKind.NEXT && w >= 230f && h < w * 0.85f -> side(w, h)
            kind != WidgetKind.NEXT && w >= 230f -> tall(w, h)
            else -> clockOnly(w, h)
        }
    }

    private fun message(): RemoteViews = open(RemoteViews(context.packageName, R.layout.widget_loading)).apply {
        setTextViewText(R.id.sub, context.getString(if (state.settings.setupDone) R.string.widget_open else R.string.widget_set_up))
    }

    private fun open(views: RemoteViews): RemoteViews {
        val intent = Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        views.setOnClickPendingIntent(android.R.id.background, PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_IMMUTABLE))
        return views
    }

    private fun layout(id: Int) = open(RemoteViews(context.packageName, id))

    private fun nextName(): String {
        val next = view!!.next
        return if (next.iftar) context.getString(R.string.iftar) else Words.prayer(context, next.prayer, next.jumuah)
    }

    private fun time(at: Instant) = Words.time(context, state.settings, at, data!!.meta.zone)

    private fun nextAt() = context.getString(R.string.at_time, time(view!!.next.at))

    /** The city, or in Ramadan the day of the fast and, with room for it, when suhoor ends. */
    private fun foot(views: RemoteViews, width: Float) {
        val day = view!!.ramadanDay
        val fajr = view.rows.firstOrNull { it.type == RowType.PRAYER && it.prayer == Prayer.FAJR }
        val text = when {
            day == null -> data!!.meta.city
            width >= 260f && fajr != null ->
                context.getString(R.string.ramadan_day, day) + " · " + context.getString(R.string.suhoor_ends, time(fajr.at))
            else -> context.getString(R.string.ramadan_day, day)
        }
        views.setTextViewText(R.id.foot, text)
        views.setTextColor(R.id.foot, context.getColor(if (day == null) R.color.widget_muted else R.color.widget_gold))
    }

    private fun RemoteViews.textDp(id: Int, dp: Float) = setTextViewTextSize(id, TypedValue.COMPLEX_UNIT_DIP, dp)

    private fun px(dp: Float) = (dp * context.resources.displayMetrics.density).roundToInt()

    /** The picture of the astrolabe, [width] dp wide on screen. */
    private fun picture(level: AstrolabeLevel, width: Float): Bitmap {
        val pixels = px(width).coerceIn(96, 720)
        return art.getOrPut(level to pixels) {
            AstrolabeArt.draw(context, AstrolabeModel.of(view!!, data!!.meta.zone, now), level, pixels)
        }
    }

    /** A countdown the home screen runs by itself. */
    private fun countdown(views: RemoteViews) {
        val until = SystemClock.elapsedRealtime() + (view!!.next.at.toEpochMilli() - now.toEpochMilli())
        views.setChronometerCountDown(R.id.countdown, true)
        views.setChronometer(R.id.countdown, until, null, true)
    }

    /** The astrolabe in a box of [width] by [height] dp, with the next prayer in its well. */
    private fun dial(views: RemoteViews, width: Float, height: Float) {
        val clock = min(width, height * AstrolabeArt.BOX_WIDTH / AstrolabeArt.BOX_HEIGHT).coerceAtLeast(40f)
        val level = when {
            clock >= 270f -> AstrolabeLevel.FULL
            clock >= 175f -> AstrolabeLevel.COMPACT
            else -> AstrolabeLevel.FAR
        }
        val unit = clock / AstrolabeArt.BOX_WIDTH
        views.setImageViewBitmap(R.id.clock, picture(level, clock))
        views.setContentDescription(R.id.clock, "${nextName()} ${nextAt()}")
        views.setViewPadding(R.id.centre, 0, px(2 * AstrolabeArt.CENTRE_DROP * unit), 0, 0)
        views.setTextViewText(R.id.name, nextName())
        views.setTextViewText(R.id.at, nextAt())
        // Ten hours and more need one digit more room.
        val long = view!!.next.at.epochSecond - now.epochSecond >= 36_000
        views.textDp(R.id.countdown, level.count * unit * if (long) 0.86f else 1f)
        views.textDp(R.id.name, (level.title * unit).coerceAtLeast(9f))
        views.textDp(R.id.at, (level.at * unit).coerceAtLeast(8f))
        views.setViewVisibility(R.id.at, if (clock >= 120f) View.VISIBLE else View.GONE)
        countdown(views)
    }

    private fun clockOnly(w: Float, h: Float): RemoteViews = layout(R.layout.widget_clock).also { views ->
        val footSize = (w * 0.07f).coerceIn(11f, 18f)
        // The line under the clock only where the clock, held by the width, leaves room for it.
        val room = h - 12f - (w - 12f) * AstrolabeArt.BOX_HEIGHT / AstrolabeArt.BOX_WIDTH
        val foot = h >= 130f && (room >= footSize || h >= 150f)
        views.setViewVisibility(R.id.foot, if (foot) View.VISIBLE else View.GONE)
        views.textDp(R.id.foot, footSize)
        foot(views, w)
        dial(views, w - 12f, h - 12f - if (foot) footSize * 1.3f else 0f)
    }

    private fun side(w: Float, h: Float): RemoteViews = layout(R.layout.widget_side).also { views ->
        val header = h >= 128f
        views.setViewVisibility(R.id.foot, if (header) View.VISIBLE else View.GONE)
        val line = (h - 16f) / if (header) 6f else 5f
        val column = (w - 16f) * 10f / 21f
        val text = min(line * 0.54f, column * 0.105f).coerceIn(9f, 24f)
        views.textDp(R.id.foot, text * 0.85f)
        foot(views, column)
        times(views, text, text * 1.18f)
        dial(views, (w - 16f) * 11f / 21f, h - 16f)
    }

    private fun tall(w: Float, h: Float): RemoteViews = layout(R.layout.widget_tall).also { views ->
        val text = ((w - 16f) / 5f * 0.19f).coerceIn(10f, 20f)
        views.textDp(R.id.foot, text)
        foot(views, w)
        times(views, text, text * 1.3f)
        dial(views, w - 16f, h - 16f - text * 1.4f - (text * 2.8f + 16f))
    }

    /** The five prayers, the one whose time it is lit. */
    private fun times(views: RemoteViews, nameDp: Float, timeDp: Float) {
        val rows = intArrayOf(R.id.row0, R.id.row1, R.id.row2, R.id.row3, R.id.row4)
        val names = intArrayOf(R.id.name0, R.id.name1, R.id.name2, R.id.name3, R.id.name4)
        val times = intArrayOf(R.id.time0, R.id.time1, R.id.time2, R.id.time3, R.id.time4)
        view!!.rows.filter { it.type == RowType.PRAYER && it.prayer.isPrayer }.forEachIndexed { i, row ->
            val color = context.getColor(
                when (row.state) {
                    RowState.PAST -> R.color.widget_dim
                    RowState.NOW -> R.color.widget_gold
                    else -> R.color.widget_ink
                },
            )
            views.setTextViewText(names[i], Words.prayer(context, row.prayer, row.jumuah))
            views.setTextViewText(times[i], Words.shortTime(context, state.settings, row.at, data!!.meta.zone))
            views.setTextColor(names[i], color)
            views.setTextColor(times[i], color)
            views.textDp(names[i], nameDp)
            views.textDp(times[i], timeDp)
            views.setInt(rows[i], "setBackgroundResource", if (row.state == RowState.NOW) R.drawable.widget_soft_pill else 0)
        }
    }

    private fun bar(w: Float, h: Float): RemoteViews {
        val small = w < 230f
        val views = layout(if (small) R.layout.widget_bar_small else R.layout.widget_bar)
        // The glyph is as tall as the bar, but never takes the room the words need.
        val glyph = min((h - 8f).coerceAtLeast(32f) * AstrolabeArt.BOX_WIDTH / AstrolabeArt.BOX_HEIGHT, w * 0.26f)
        val room = w - 34f - glyph
        views.setImageViewBitmap(R.id.clock, picture(AstrolabeLevel.GLYPH, glyph))
        if (small) {
            views.setTextViewText(R.id.title, nextName())
            views.textDp(R.id.title, (room / 5f).coerceIn(11f, 18f))
            views.textDp(R.id.countdown, (room / 4.8f).coerceIn(12f, 26f))
        } else {
            val current = view!!.current
            val city = data!!.meta.city
            views.setTextViewText(R.id.title, "${nextName()} ${time(view.next.at)}")
            views.setTextViewText(
                R.id.sub,
                if (current != null) {
                    context.getString(R.string.now_and_city, Words.prayer(context, current.prayer, current.jumuah, current.iftar), city)
                } else {
                    city
                },
            )
            // "Maghrib 3:55 pm" beside the countdown has to fit across.
            val text = min(h * 0.26f, room / 14.2f).coerceIn(11f, 22f)
            views.textDp(R.id.title, text)
            views.textDp(R.id.sub, text * 0.78f)
            views.textDp(R.id.countdown, text * 1.45f)
        }
        countdown(views)
        return views
    }
}
