package com.muslimsalat.app.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import com.muslimsalat.app.R
import com.muslimsalat.app.core.AstrolabeModel
import com.muslimsalat.app.core.Prayer
import com.muslimsalat.app.core.RowState
import kotlin.math.cos
import kotlin.math.sin

/**
 * How much of the astrolabe is drawn, by how big it is shown: the whole instrument with its rete
 * and engraved names, a compact one, a bold one, and a glyph for a one-row widget. Lengths are in
 * the drawing's own 600-unit space; [count], [title] and [at] size the words the widget lays on top.
 */
enum class AstrolabeLevel(
    val window: Float, val path: Float, val well: Float, val scale: Float, val thickness: Float,
    val count: Float, val title: Float, val at: Float, val body: Int,
) {
    FULL(198f, 173f, 111f, 1f, 7.5f, 52f, 26f, 22f, R.drawable.clock_body_full),
    COMPACT(204f, 179f, 147f, 1.12f, 9f, 70f, 36f, 30f, R.drawable.clock_body_compact),
    FAR(226f, 202f, 172f, 1.45f, 13f, 82f, 44f, 36f, R.drawable.clock_body_far),
    GLYPH(204f, 160f, 0f, 2.1f, 22f, 0f, 0f, 0f, R.drawable.clock_body_far),
}

/**
 * Draws the prayer astrolabe into a picture a home screen can show. The fixed brass is artwork;
 * everything that moves is drawn from [AstrolabeModel]. A port of the Vision Pro app's clock.
 */
object AstrolabeArt {
    /** The drawing with its crown, in the 600-unit space. The dial's centre is [CENTRE_DROP] below the middle. */
    const val BOX_LEFT = 28f
    const val BOX_TOP = -22f
    const val BOX_WIDTH = 544f
    const val BOX_HEIGHT = 596f
    const val CENTRE_DROP = 300f - (BOX_TOP + BOX_HEIGHT / 2)

    private const val INK = 0xFF3A2503.toInt()
    private const val SUN = 0xFFFFD064.toInt()
    private const val CREAM = 0xFFFFF8E6.toInt()
    private const val LINES = 0xFFE8BE55.toInt()
    private const val NIGHT = 0xFF10172E.toInt()

    fun draw(context: Context, model: AstrolabeModel, level: AstrolabeLevel, width: Int): Bitmap {
        val height = (width * BOX_HEIGHT / BOX_WIDTH).toInt()
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val k = width / BOX_WIDTH
        canvas.scale(k, k)
        canvas.translate(-BOX_LEFT, -BOX_TOP)

        picture(context, canvas, if (model.ramadan) R.drawable.clock_crown_ramadan else R.drawable.clock_crown, RectF(0f, -60f, 600f, 100f))
        picture(context, canvas, level.body, RectF(0f, 0f, 600f, 600f))
        window(canvas, model, level)
        if (level == AstrolabeLevel.FULL) {
            canvas.save()
            canvas.rotate(model.rule, 300f, 300f)
            picture(context, canvas, R.drawable.clock_rete, RectF(0f, 0f, 600f, 600f), alpha = 217)
            canvas.restore()
        }
        sunPath(canvas, model, level)
        beads(context, canvas, model, level)
        rule(canvas, model, level)
        centre(context, canvas, model, level)
        return bitmap
    }

    private fun picture(context: Context, canvas: Canvas, id: Int, into: RectF, alpha: Int = 255) {
        val options = BitmapFactory.Options().apply { inScaled = false }
        val art = BitmapFactory.decodeResource(context.resources, id, options) ?: return
        canvas.drawBitmap(art, null, into, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply { this.alpha = alpha })
        art.recycle()
    }

    private fun fill(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }

    private fun shade(shader: Shader) = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.shader = shader }

    private fun stroke(color: Int, width: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.STROKE
        strokeWidth = width
        strokeCap = Paint.Cap.ROUND
    }

    private fun alpha(color: Int, a: Float) = (color and 0x00FFFFFF) or ((a * 255).toInt() shl 24)

    private fun x(r: Float, degrees: Float) = 300f + r * sin(Math.toRadians(degrees.toDouble())).toFloat()

    private fun y(r: Float, degrees: Float) = 300f - r * cos(Math.toRadians(degrees.toDouble())).toFloat()

    private fun round(r: Float) = RectF(300f - r, 300f - r, 300f + r, 300f + r)

    private fun brass() = shade(
        LinearGradient(
            100f, 100f, 500f, 500f,
            intArrayOf(0xFFFFF3C2.toInt(), 0xFFE8BE55.toInt(), 0xFFA57318.toInt()), floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP,
        ),
    )

    /** The night window, with the day lit from sunrise to Maghrib and the plate's engraved circles. */
    private fun window(canvas: Canvas, model: AstrolabeModel, level: AstrolabeLevel) {
        val r = level.window
        canvas.drawCircle(300f, 300f, r + 4, brass())
        canvas.drawCircle(300f, 300f, r + 4, stroke(INK, 2f))
        val night = RadialGradient(
            300f - r * 0.2f, 300f - r * 0.4f, r * 1.6f,
            intArrayOf(0xFF2B3C86.toInt(), 0xFF17225A.toInt(), 0xFF0A0F2E.toInt()), floatArrayOf(0f, 0.6f, 1f), Shader.TileMode.CLAMP,
        )
        canvas.drawCircle(300f, 300f, r - 1, shade(night))
        canvas.drawCircle(300f, 300f, r - 1, stroke(INK, 1.5f))
        val day = RadialGradient(
            300f, 130f, 230f,
            intArrayOf(0xFF6F93E0.toInt(), 0xFF3D57AE.toInt(), 0xFF25347A.toInt()), floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP,
        )
        canvas.drawArc(round(r - 2), model.day.start - 90, model.day.sweep, true, shade(day))
        for (a in listOf(model.day.start, model.day.start + model.day.sweep)) {
            canvas.drawLine(300f, 300f, x(r - 3, a), y(r - 3, a), stroke(alpha(LINES, 0.8f), 1.6f))
        }
        canvas.save()
        canvas.clipPath(Path().apply { addCircle(300f, 300f, r - 3, Path.Direction.CW) })
        val engraved = alpha(LINES, if (level == AstrolabeLevel.FULL) 0.26f else 0.18f)
        for (i in 1..7) canvas.drawCircle(300f, 300f - i * 13, r + 14 - i * 24, stroke(engraved, 1.2f))
        for (i in listOf(-4, -3, -2, -1, 1, 2, 3, 4)) {
            val line = Path().apply {
                moveTo(300f, 195f)
                quadTo(300f + i * 52, 290f, 300f + i * 36, 505f)
            }
            canvas.drawPath(line, stroke(engraved, 1f))
        }
        canvas.restore()
    }

    private fun sunPath(canvas: Canvas, model: AstrolabeModel, level: AstrolabeLevel) {
        val r = level.path
        val dashed = stroke(alpha(LINES, 0.85f), 1.4f).apply { pathEffect = DashPathEffect(floatArrayOf(2f, 8f), 0f) }
        canvas.drawCircle(300f, 300f, r, dashed)
        model.elapsed?.let { canvas.drawArc(round(r), it.start - 90, it.sweep, false, stroke(0xFF7F92DE.toInt(), level.thickness)) }
        canvas.drawArc(round(r), model.remaining.start - 90, model.remaining.sweep, false, stroke(SUN, level.thickness + 2))
    }

    private fun glow(canvas: Canvas, cx: Float, cy: Float, r: Float, strength: Float) {
        val halo = RadialGradient(
            cx, cy, r,
            intArrayOf(alpha(0xFFE08A, 0.95f * strength), alpha(0xFFE08A, 0.95f * strength), alpha(0xFFC84A, 0f)),
            floatArrayOf(0f, 0.2f, 1f), Shader.TileMode.CLAMP,
        )
        canvas.drawCircle(cx, cy, r, shade(halo))
    }

    private fun beads(context: Context, canvas: Canvas, model: AstrolabeModel, level: AstrolabeLevel) {
        val r = level.path
        val s = level.scale
        for (bead in model.beads) {
            val cx = x(r, bead.angle)
            val cy = y(r, bead.angle)
            // Sunrise is hollow: it is not a prayer.
            if (bead.prayer == Prayer.SUNRISE) {
                canvas.drawCircle(cx, cy, 6.5f * s, fill(NIGHT))
                canvas.drawCircle(cx, cy, 6.5f * s, stroke(CREAM, 2.6f))
                continue
            }
            if (bead.state == RowState.NEXT) {
                glow(canvas, cx, cy, 34 * s, 0.75f)
                canvas.drawCircle(cx, cy, 20 * s, stroke(SUN, 4 * s))
                canvas.drawCircle(cx, cy, 12.5f * s, fill(SUN))
                canvas.drawCircle(cx, cy, 12.5f * s, stroke(INK, 1.5f))
            } else {
                if (bead.state == RowState.NOW) canvas.drawCircle(cx, cy, 15.5f * s, stroke(SUN, 2.5f))
                val a = if (bead.state == RowState.PAST) 0.55f else 1f
                canvas.drawCircle(cx, cy, 10 * s, fill(alpha(CREAM, a)))
                canvas.drawCircle(cx, cy, 10 * s, stroke(alpha(INK, a), 1.5f))
            }
            if (level == AstrolabeLevel.FULL) label(context, canvas, bead, r)
        }
    }

    /** The prayer's name engraved in Arabic inside its bead. */
    private fun label(context: Context, canvas: Canvas, bead: AstrolabeModel.Bead, r: Float) {
        val text = when {
            bead.iftar -> "الإفطار"
            bead.prayer == Prayer.FAJR -> "الفجر"
            bead.prayer == Prayer.DHUHR -> if (bead.jumuah) "الجمعة" else "الظهر"
            bead.prayer == Prayer.ASR -> "العصر"
            bead.prayer == Prayer.MAGHRIB -> "المغرب"
            else -> "العشاء"
        }
        val lit = bead.state == RowState.NEXT || bead.state == RowState.NOW
        val a = if (bead.state == RowState.PAST) 0.62f else 1f
        val cx = x(r - 38, bead.angle)
        val cy = y(r - 38, bead.angle)
        val wrapped = ((bead.angle % 360) + 540) % 360 - 180
        val turn = if (wrapped in -100f..100f) bead.angle else bead.angle + 180
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = context.resources.getFont(R.font.amiri_bold)
            textSize = if (bead.state == RowState.NEXT) 24f else 20f
            textAlign = Paint.Align.CENTER
        }
        val baseline = cy - (paint.ascent() + paint.descent()) / 2
        canvas.save()
        canvas.rotate(turn, cx, cy)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 5f
        paint.strokeJoin = Paint.Join.ROUND
        paint.color = alpha(0x0B1030, a)
        canvas.drawText(text, cx, baseline, paint)
        paint.style = Paint.Style.FILL
        paint.color = alpha(if (lit) SUN else CREAM, a)
        canvas.drawText(text, cx, baseline, paint)
        canvas.restore()
    }

    /** The brass blade from the centre to the limb, with the sun or the crescent riding it. */
    private fun rule(canvas: Canvas, model: AstrolabeModel, level: AstrolabeLevel) {
        val inner = if (level.well > 0) level.well + 3 else 0f
        val blade = Path().apply {
            moveTo(294.5f, 300f - inner)
            lineTo(297.4f, 68f)
            lineTo(300f, 53f)
            lineTo(302.6f, 68f)
            lineTo(305.5f, 300f - inner)
            close()
        }
        canvas.save()
        canvas.rotate(model.rule, 300f, 300f)
        canvas.drawPath(blade, brass().apply { setShadowLayer(4f, 2f, 4f, 0x73000000) })
        canvas.drawPath(blade, stroke(INK, 1.6f))
        canvas.restore()

        val cx = x(level.path, model.rule)
        val cy = y(level.path, model.rule)
        val k = when (level) {
            AstrolabeLevel.FULL -> 1f
            AstrolabeLevel.COMPACT -> 1.1f
            AstrolabeLevel.FAR -> 1.4f
            AstrolabeLevel.GLYPH -> 2f
        }
        if (model.isDay) {
            glow(canvas, cx, cy, 30 * k, 1f)
            canvas.drawCircle(cx, cy, 11.5f * k, fill(0xFFFFE9A0.toInt()))
            canvas.drawCircle(cx, cy, 11.5f * k, stroke(0xFFA96A0B.toInt(), 2f))
        } else {
            canvas.drawCircle(cx, cy, 15 * k, fill(NIGHT))
            canvas.drawCircle(cx, cy, 15 * k, stroke(INK, 1.5f))
            val r = 10 * k
            val moon = Path().apply { addCircle(cx, cy, r, Path.Direction.CW) }
            val bite = Path().apply { addCircle(cx + r * 0.52f, cy - r * 0.28f, r * 0.9f, Path.Direction.CW) }
            moon.op(bite, Path.Op.DIFFERENCE)
            canvas.drawPath(moon, fill(0xFFFFF4D6.toInt()))
        }
    }

    /** The well that holds the countdown, or the hub of the glyph. */
    private fun centre(context: Context, canvas: Canvas, model: AstrolabeModel, level: AstrolabeLevel) {
        val well = level.well
        if (well <= 0) {
            val cap = RadialGradient(290f, 286f, 54f, 0xFFFFF3C4.toInt(), 0xFF7A5010.toInt(), Shader.TileMode.CLAMP)
            canvas.drawCircle(300f, 300f, 34f, shade(cap))
            canvas.drawCircle(300f, 300f, 34f, stroke(INK, 3f))
            return
        }
        canvas.drawCircle(300f, 300f, well, brass().apply { setShadowLayer(4f, 2f, 4f, 0x73000000) })
        canvas.drawCircle(300f, 300f, well, stroke(INK, 2f))
        val inside = RadialGradient(300f, 300f - well * 0.36f, well * 1.5f, 0xFF1D2A63.toInt(), 0xFF0B1030.toInt(), Shader.TileMode.CLAMP)
        canvas.drawCircle(300f, 300f, well - 8, shade(inside))
        canvas.drawCircle(300f, 300f, well - 8, stroke(INK, 1.5f))
        canvas.drawCircle(300f, 300f, well - 13, stroke(alpha(SUN, 0.55f), 1f))
        val dots = if (level == AstrolabeLevel.FULL) 48 else 36
        for (i in 0 until dots) {
            val a = i * 360f / dots
            canvas.drawCircle(x(well - 4, a), y(well - 4, a), if (level == AstrolabeLevel.FULL) 1.5f else 1.9f, fill(INK))
        }
        if (level == AstrolabeLevel.FULL) {
            val k = if (model.ramadan) 0.34f else 0.42f
            val cy = if (model.ramadan) 442f else 449f
            picture(context, canvas, R.drawable.clock_dome, RectF(300 - 100 * k, cy - 80 * k, 300 + 100 * k, cy + 80 * k))
        }
    }
}
