package com.muslimsalat.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.muslimsalat.app.R
import com.muslimsalat.app.core.ThemeChoice

/** The colours of the approved design (design/gen.py). */
@Immutable
data class Palette(
    val bg: Color,
    val card: Color,
    val card2: Color,
    val line: Color,
    val ink: Color,
    val muted: Color,
    val dim: Color,
    val gold: Color,
    val goldText: Color,
    val soft: Color,
    val goldLine: Color,
    val onGold: Color,
    val ok: Color,
    val okBg: Color,
    val okLine: Color,
    val nav: Color,
    val dark: Boolean,
)

val DarkPalette = Palette(
    bg = Color(0xFF10172E), card = Color(0xFF1A2342), card2 = Color(0xFF232E55), line = Color(0xFF303B63),
    ink = Color(0xFFF3F1EA), muted = Color(0xFFB4BCD3), dim = Color(0xFF929BB8), gold = Color(0xFFE8B83A),
    goldText = Color(0xFFE8B83A), soft = Color(0xFF312C1F), goldLine = Color(0xFF8A6E2C), onGold = Color(0xFF1A1400),
    ok = Color(0xFF9BD3AA), okBg = Color(0xFF173323), okLine = Color(0xFF2C5A3A), nav = Color(0xFF141C38), dark = true,
)

val LightPalette = Palette(
    bg = Color(0xFFFBFAF6), card = Color(0xFFFFFFFF), card2 = Color(0xFFF4F1E8), line = Color(0xFFE7E2D6),
    ink = Color(0xFF1F1D18), muted = Color(0xFF5E5A50), dim = Color(0xFF6E695E), gold = Color(0xFFB8860B),
    goldText = Color(0xFF7A5A0C), soft = Color(0xFFFBF3DE), goldLine = Color(0xFFE4C56E), onGold = Color(0xFF1F1D18),
    ok = Color(0xFF1E5A2B), okBg = Color(0xFFEAF4EC), okLine = Color(0xFFB9DABF), nav = Color(0xFFF4F1E8), dark = false,
)

val FocusRing = Color(0xFFFFB000)

val LocalPalette = staticCompositionLocalOf { DarkPalette }

@OptIn(ExperimentalTextApi::class)
private fun variable(resource: Int, weight: FontWeight, vararg axes: FontVariation.Setting) =
    Font(resource, weight, variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight), *axes))

val Inter = FontFamily(
    variable(R.font.inter, FontWeight.Normal),
    variable(R.font.inter, FontWeight.Medium),
    variable(R.font.inter, FontWeight.SemiBold),
    variable(R.font.inter, FontWeight.Bold),
)

@OptIn(ExperimentalTextApi::class)
val Fraunces = FontFamily(
    variable(R.font.fraunces, FontWeight.Medium, FontVariation.Setting("opsz", 48f)),
    variable(R.font.fraunces, FontWeight.SemiBold, FontVariation.Setting("opsz", 48f)),
)

val Amiri = FontFamily(Font(R.font.amiri_bold, FontWeight.Bold))

/** Text styles by the names used in the screens. */
object Type {
    private fun inter(size: Int, weight: FontWeight, line: Float = 1.4f) =
        TextStyle(fontFamily = Inter, fontSize = size.sp, fontWeight = weight, lineHeight = (size * line).sp)

    val tiny = inter(12, FontWeight.Normal)
    val tinyBold = inter(12, FontWeight.Bold)
    val small = inter(13, FontWeight.Normal)
    val smallBold = inter(13, FontWeight.SemiBold)
    val body = inter(15, FontWeight.Normal)
    val bodyBold = inter(15, FontWeight.SemiBold)
    val large = inter(16, FontWeight.Normal)
    val largeBold = inter(16, FontWeight.Bold)
    val row = inter(17, FontWeight.Medium)
    val label = inter(12, FontWeight.Bold).copy(letterSpacing = 0.96.sp)

    fun heading(size: Int) =
        TextStyle(fontFamily = Fraunces, fontSize = size.sp, fontWeight = FontWeight.SemiBold, lineHeight = (size * 1.2f).sp)

    /** The countdown: figures of equal width, so it does not jiggle. */
    fun figures(size: Int) = heading(size).copy(fontFeatureSettings = "tnum, lnum")
}

@Composable
fun AppTheme(choice: ThemeChoice, content: @Composable () -> Unit) {
    val dark = when (choice) {
        ThemeChoice.SYSTEM -> isSystemInDarkTheme()
        ThemeChoice.DARK -> true
        ThemeChoice.LIGHT -> false
    }
    val p = if (dark) DarkPalette else LightPalette
    val base = if (dark) darkColorScheme() else lightColorScheme()
    val colors = base.copy(
        primary = p.gold, onPrimary = p.onGold, primaryContainer = p.soft, onPrimaryContainer = p.goldText,
        secondary = p.goldText, onSecondary = p.onGold, secondaryContainer = p.soft, onSecondaryContainer = p.ink,
        background = p.bg, onBackground = p.ink, surface = p.bg, onSurface = p.ink,
        surfaceVariant = p.card2, onSurfaceVariant = p.muted,
        surfaceContainerLowest = p.bg, surfaceContainerLow = p.card, surfaceContainer = p.card,
        surfaceContainerHigh = p.card, surfaceContainerHighest = p.card2,
        outline = p.line, outlineVariant = p.line,
    )
    val type = Typography().run {
        copy(
            bodyLarge = Type.large, bodyMedium = Type.body, bodySmall = Type.small,
            labelLarge = Type.bodyBold, labelMedium = Type.tinyBold, labelSmall = Type.tiny,
            titleLarge = Type.heading(24), titleMedium = Type.largeBold, headlineSmall = Type.heading(24),
        )
    }
    MaterialTheme(colorScheme = colors, typography = type) {
        CompositionLocalProvider(LocalPalette provides p, LocalContentColor provides p.ink, content = content)
    }
}
