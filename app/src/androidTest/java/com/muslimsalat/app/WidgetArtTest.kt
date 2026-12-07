package com.muslimsalat.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.util.SizeF
import android.view.View
import android.widget.FrameLayout
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.muslimsalat.app.core.ApiParser
import com.muslimsalat.app.core.AstrolabeModel
import com.muslimsalat.app.core.ParseResult
import com.muslimsalat.app.core.Today
import com.muslimsalat.app.data.AppState
import com.muslimsalat.app.widget.AstrolabeArt
import com.muslimsalat.app.widget.AstrolabeLevel
import com.muslimsalat.app.widget.WidgetKind
import com.muslimsalat.app.widget.WidgetViews
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.Instant

/**
 * Draws every widget shape to a picture, so it can be looked at without arranging a home screen.
 * The pictures, and the two samples the widget picker shows, are left in the app's files:
 * Android/data/com.muslimsalat.app/files/widgets.
 */
@RunWith(AndroidJUnit4::class)
class WidgetArtTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val out = File(context.getExternalFilesDir(null), "widgets").apply { mkdirs() }

    /** The afternoon the approved design shows. */
    private val sample = (ApiParser.parse(
        """{"status_valid":1,"timezone_name":"Europe/London","latitude":"51.51","longitude":"-0.13",
        "city":"London","qibla_direction":"119.0","prayer_method_name":"Sample","items":[
        {"date_for":"2026-12-07","fajr":"6:05 am","shurooq":"7:52 am","dhuhr":"11:57 am","asr":"1:37 pm",
        "maghrib":"3:55 pm","isha":"5:33 pm","hijri_date":"1448-06-27"}]}""",
    ) as ParseResult.Ok).data

    private fun save(bitmap: Bitmap, name: String) = File(out, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }

    private fun render(kind: WidgetKind, state: AppState, now: Instant, w: Int, h: Int, name: String) {
        val density = context.resources.displayMetrics.density
        val width = (w * density).toInt()
        val height = (h * density).toInt()
        instrumentation.runOnMainSync {
            val views = WidgetViews(context, kind, state, now).sized(SizeF(w.toFloat(), h.toFloat()))
            val view = views.apply(context, FrameLayout(context))
            view.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY))
            view.layout(0, 0, width, height)
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            view.draw(Canvas(bitmap))
            save(bitmap, name)
        }
    }

    @Test
    fun everyShapeDraws() {
        val now = Saved.at(sample, "2026-12-07T14:42:00")
        val day = AppState(settings = Saved.settings(), data = sample)
        val ramadan = AppState(settings = Saved.settings(), data = Saved.london)
        val evening = Saved.at(Saved.london, "2027-02-20T16:10:00")

        render(WidgetKind.NEXT, day, now, 180, 200, "next")
        render(WidgetKind.NEXT, day, now, 90, 100, "next-tiny")
        render(WidgetKind.NEXT, day, now, 340, 380, "next-large")
        render(WidgetKind.NEXT, ramadan, evening, 180, 200, "next-ramadan")
        render(WidgetKind.NEXT, ramadan, evening, 340, 380, "next-large-ramadan")
        render(WidgetKind.TODAY, day, now, 380, 200, "today")
        render(WidgetKind.TODAY, day, now, 320, 120, "today-short")
        render(WidgetKind.TODAY, day, now, 380, 400, "today-tall")
        render(WidgetKind.TODAY, ramadan, evening, 380, 200, "today-ramadan")
        render(WidgetKind.SLIM, day, now, 380, 80, "slim")
        render(WidgetKind.SLIM, day, now, 180, 80, "slim-small")
        render(WidgetKind.SLIM, day, now, 300, 56, "slim-least")

        val model = AstrolabeModel.of(Today.view(sample, day.settings, now)!!, sample.meta.zone, now)
        save(AstrolabeArt.draw(context, model, AstrolabeLevel.FAR, 480), "sample-clock")
        save(AstrolabeArt.draw(context, model, AstrolabeLevel.GLYPH, 200), "sample-glyph")
        assertTrue(File(out, "today.png").length() > 0)
    }
}
