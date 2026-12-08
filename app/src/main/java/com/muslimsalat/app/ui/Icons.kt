package com.muslimsalat.app.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp
import com.muslimsalat.app.core.AlertMode

/** The line icons of the approved design, drawn from the same paths. None is star-shaped. */
object Icons {
    private fun circle(x: Float, y: Float, r: Float) = "M${x - r} ${y}a$r $r 0 1 0 ${2 * r} 0a$r $r 0 1 0 ${-2 * r} 0z"

    private fun box(x: Float, y: Float, w: Float, h: Float, r: Float) =
        "M${x + r} ${y}h${w - 2 * r}a$r $r 0 0 1 $r ${r}v${h - 2 * r}a$r $r 0 0 1 ${-r} ${r}h${-(w - 2 * r)}" +
            "a$r $r 0 0 1 ${-r} ${-r}v${-(h - 2 * r)}a$r $r 0 0 1 $r ${-r}z"

    private fun line(name: String, vararg paths: String, filled: Boolean = false): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f, autoMirror = name == "chev" || name == "back").apply {
            for (d in paths) {
                addPath(
                    pathData = PathParser().parsePathString(d).toNodes(),
                    fill = if (filled) SolidColor(Color.Black) else null,
                    stroke = SolidColor(Color.Black),
                    strokeLineWidth = 1.8f,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                )
            }
        }.build()

    val pin by lazy { line("pin", "M12 21s-7-6.2-7-11.5a7 7 0 0 1 14 0C19 14.8 12 21 12 21z", circle(12f, 9.5f, 2.5f)) }
    val chevron by lazy { line("chev", "M9 6l6 6-6 6") }
    val down by lazy { line("down", "M6 9l6 6 6-6") }
    val back by lazy { line("back", "M15 6l-6 6 6 6") }
    val sound by lazy { line("sound", "M4 10v4h4l5 4V6l-5 4z", "M16.5 8.5a5 5 0 0 1 0 7M19 6a8.5 8.5 0 0 1 0 12") }
    val chime by lazy { line("chime", "M6 16V11a6 6 0 0 1 12 0v5l1.5 2h-15z", "M10 21h4") }
    val vibrate by lazy { line("vib", box(8f, 4f, 8f, 16f, 2f), "M4 8v8M20 8v8") }
    val silent by lazy { line("silent", "M6 16V11a6 6 0 0 1 9.5-4.9M18 11v5l1.5 2H8M10 21h4M4 4l16 16") }
    val off by lazy { line("off", circle(12f, 12f, 8f), "M6.5 6.5l11 11") }
    val today by lazy { line("today", box(4f, 5f, 16f, 15f, 3f), "M4 10h16M9 3v4M15 3v4") }
    val month by lazy { line("month", box(4f, 5f, 16f, 15f, 3f), "M4 10h16M9 3v4M15 3v4M8 14h.1M12 14h.1M16 14h.1M8 17.5h.1M12 17.5h.1") }
    val share by lazy { line("share", "M12 15V4M8 7.5L12 4l4 3.5", "M8 11H6.5A1.5 1.5 0 0 0 5 12.5v6A1.5 1.5 0 0 0 6.5 20h11a1.5 1.5 0 0 0 1.5-1.5v-6a1.5 1.5 0 0 0-1.5-1.5H16") }
    val compass by lazy { line("compass", circle(12f, 12f, 9f), "M15.5 8.5l-2 5-5 2 2-5z") }
    val gear by lazy { line("gear", "M4 7h10M18 7h2M4 17h2M10 17h10", circle(16f, 7f, 2f), circle(8f, 17f, 2f)) }
    val search by lazy { line("search", circle(11f, 11f, 6.5f), "M16 16l4.5 4.5") }
    val check by lazy { line("check", "M5 12.5l4.5 4.5L19 7.5") }
    val warn by lazy { line("warn", "M12 4l9 16H3z", "M12 10v4M12 17.5v.1") }
    val cloudOff by lazy { line("cloudoff", "M7 18h10a4 4 0 0 0 1-7.9A6 6 0 0 0 9 7M6.5 10.5A4 4 0 0 0 7 18M4 4l16 16") }
    val glasses by lazy { line("glasses", circle(7f, 14f, 3.5f), circle(17f, 14f, 3.5f), "M10.5 14h3M3.5 14L5.5 7M20.5 14L18.5 7") }
    val moon by lazy { line("moon", "M19 14.5A8 8 0 1 1 9.5 5a6.5 6.5 0 0 0 9.5 9.5z") }
    val stop by lazy { line("stop", box(7f, 7f, 10f, 10f, 2f), filled = true) }
    val plus by lazy { line("plus", "M12 5v14M5 12h14") }
    val minus by lazy { line("minus", "M5 12h14") }
    val alarm by lazy { line("alarm", circle(12f, 13f, 7f), "M12 10v3l2 2M5 5L3 7M19 5l2 2") }
    val lock by lazy { line("lock", box(6f, 11f, 12f, 9f, 2f), "M9 11V8a3 3 0 0 1 6 0v3") }
    val keyboard by lazy { line("key", box(3f, 7f, 18f, 11f, 2f), "M7 11h.1M11 11h.1M15 11h.1M8 14.5h8") }
    val update by lazy { line("update", "M12 4v10M7.5 10L12 14.5 16.5 10", "M5 19h14") }
    val close by lazy { line("close", "M6 6l12 12M18 6L6 18") }
    val info by lazy { line("info", circle(12f, 12f, 8.5f), "M12 11v5M12 8v.1") }
    val heart by lazy { line("heart", "M12 20s-8-4.8-8-11a4.5 4.5 0 0 1 8-2.8A4.5 4.5 0 0 1 20 9c0 6.2-8 11-8 11z", filled = true) }

    fun mode(mode: AlertMode) = when (mode) {
        AlertMode.ADHAN -> sound
        AlertMode.CHIME -> chime
        AlertMode.VIBRATE -> vibrate
        AlertMode.SILENT -> silent
        AlertMode.OFF -> off
    }
}
