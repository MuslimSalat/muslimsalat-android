package com.muslimsalat.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.muslimsalat.app.R

val CardShape = RoundedCornerShape(16.dp)
val Pill = RoundedCornerShape(percent = 50)

/** A clear ring around whatever the keyboard is on. */
fun Modifier.focusRing(shape: Shape = CardShape): Modifier = composed {
    var focused by remember { mutableStateOf(false) }
    onFocusChanged { focused = it.isFocused }.then(if (focused) Modifier.border(3.dp, FocusRing, shape) else Modifier)
}

/** Clickable, with the keyboard ring and the shape's own ripple. */
fun Modifier.tap(shape: Shape = CardShape, enabled: Boolean = true, role: Role = Role.Button, label: String? = null, onClick: () -> Unit): Modifier =
    focusRing(shape).clip(shape).clickable(enabled = enabled, role = role, onClickLabel = label, onClick = onClick)

@Composable
fun Txt(
    text: String,
    style: TextStyle = Type.body,
    color: Color = LocalPalette.current.ink,
    modifier: Modifier = Modifier,
    align: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE,
) = Text(text, modifier, color = color, style = style, textAlign = align, maxLines = maxLines)

@Composable
fun Heading(text: String, size: Int, modifier: Modifier = Modifier, align: TextAlign? = null, color: Color = LocalPalette.current.ink) =
    Txt(text, Type.heading(size), color, modifier.semantics { heading() }, align)

@Composable
fun Glyph(icon: ImageVector, size: Dp = 22.dp, color: Color = LocalPalette.current.goldText, description: String? = null, modifier: Modifier = Modifier) =
    Icon(icon, description, modifier.size(size), tint = color)

@Composable
fun Panel(
    modifier: Modifier = Modifier,
    padding: PaddingValues = PaddingValues(16.dp),
    border: Color = LocalPalette.current.line,
    spacing: Dp = 0.dp,
    content: @Composable ColumnScope.() -> Unit,
) = Column(
    modifier.fillMaxWidth().background(LocalPalette.current.card, CardShape).border(1.dp, border, CardShape).clip(CardShape).padding(padding),
    verticalArrangement = Arrangement.spacedBy(spacing),
    content = content,
)

enum class ButtonLook { GOLD, LINE, TEXT }

@Composable
fun AppButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    look: ButtonLook = ButtonLook.GOLD,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    height: Dp = 48.dp,
) {
    val p = LocalPalette.current
    val content = when (look) {
        ButtonLook.GOLD -> p.onGold
        ButtonLook.LINE -> p.ink
        ButtonLook.TEXT -> p.goldText
    }
    Row(
        modifier
            .heightIn(min = height)
            .tap(Pill, enabled, onClick = onClick)
            .background(if (look == ButtonLook.GOLD) p.gold else Color.Transparent, Pill)
            .then(if (look == ButtonLook.LINE) Modifier.border(1.dp, p.line, Pill) else Modifier)
            .padding(horizontal = if (look == ButtonLook.TEXT) 12.dp else 22.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) Glyph(icon, 20.dp, content)
        Txt(label, Type.bodyBold, content, align = TextAlign.Center)
    }
}

@Composable
fun IconTap(icon: ImageVector, description: String, onClick: () -> Unit, modifier: Modifier = Modifier, color: Color = LocalPalette.current.ink, size: Dp = 22.dp) =
    Box(modifier.size(48.dp).tap(CircleShape, onClick = onClick).semantics { contentDescription = description }, Alignment.Center) {
        Glyph(icon, size, color)
    }

/** One choice of a few, side by side. */
@Composable
fun Segmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    Row(
        modifier.fillMaxWidth().background(p.card, Pill).border(1.dp, p.line, Pill).padding(4.dp).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEachIndexed { i, option ->
            val on = i == selected
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .focusRing(Pill)
                    .clip(Pill)
                    .background(if (on) p.gold else Color.Transparent)
                    .selectable(on, role = Role.RadioButton) { onSelect(i) }
                    .padding(horizontal = 4.dp, vertical = 8.dp),
                Alignment.Center,
            ) {
                Txt(option, if (on) Type.bodyBold else Type.body, if (on) p.onGold else p.ink, align = TextAlign.Center, maxLines = 1)
            }
        }
    }
}

@Composable
private fun SwitchTrack(on: Boolean) {
    val p = LocalPalette.current
    Box(Modifier.width(48.dp).height(30.dp).background(if (on) p.gold else p.card2, Pill).border(1.dp, p.line, Pill)) {
        Box(Modifier.offset(x = if (on) 23.dp else 4.dp, y = 5.dp).size(20.dp).background(if (on) p.onGold else p.muted, CircleShape))
    }
}

@Composable
fun SwitchLine(title: String, sub: String, on: Boolean, onChange: (Boolean) -> Unit, last: Boolean = false) {
    Line(
        title, sub, last = last,
        modifier = Modifier.focusRing().toggleable(on, role = Role.Switch, onValueChange = onChange),
        right = { SwitchTrack(on) },
    )
}

/** A row of a list: icon, title, one line below, something on the right. */
@Composable
fun Line(
    title: String,
    sub: String = "",
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    onClick: (() -> Unit)? = null,
    last: Boolean = false,
    selected: Boolean = false,
    minHeight: Dp = 60.dp,
    right: (@Composable () -> Unit)? = null,
) {
    val p = LocalPalette.current
    Column(modifier.then(if (onClick != null) Modifier.tap(onClick = onClick) else Modifier)) {
        Row(
            Modifier.fillMaxWidth().background(if (selected) p.soft else Color.Transparent).heightIn(min = minHeight).padding(horizontal = 14.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) Glyph(icon)
            Column(Modifier.weight(1f)) {
                Txt(title, Type.bodyBold)
                if (sub.isNotEmpty()) Txt(sub, Type.small, p.muted)
            }
            if (right != null) right() else if (onClick != null) Glyph(Icons.chevron, 18.dp, p.muted)
        }
        if (!last) Box(Modifier.fillMaxWidth().height(1.dp).background(p.line))
    }
}

@Composable
fun SectionLabel(text: String) = Txt(text.uppercase(), Type.label, LocalPalette.current.goldText, Modifier.padding(horizontal = 4.dp).semantics { heading() })

@Composable
fun TopBar(title: String, onBack: (() -> Unit)?) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        if (onBack != null) IconTap(Icons.back, stringResource(R.string.back), onBack, Modifier.offset(x = (-10).dp), size = 24.dp)
        if (title.isNotEmpty()) Heading(title, 26)
    }
}

enum class Tone { GOLD, OK }

/** The one message above the times. */
@Composable
fun Notice(
    icon: ImageVector,
    title: String,
    text: String,
    modifier: Modifier = Modifier,
    tone: Tone = Tone.GOLD,
    onClose: (() -> Unit)? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
    extra: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val p = LocalPalette.current
    val strong = if (tone == Tone.GOLD) p.goldText else p.ok
    Row(
        modifier.fillMaxWidth()
            .background(if (tone == Tone.GOLD) p.soft else p.okBg, CardShape)
            .border(1.dp, if (tone == Tone.GOLD) p.goldLine else p.okLine, CardShape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Glyph(icon, 22.dp, strong)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Txt(title, Type.bodyBold, strong)
            if (text.isNotEmpty()) Txt(text, Type.small)
            extra?.invoke(this)
            if (actions != null) Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), content = actions)
        }
        if (onClose != null) IconTap(Icons.close, stringResource(R.string.dismiss), onClose, Modifier.offset(x = 10.dp, y = (-10).dp), p.muted, 18.dp)
    }
}

/** The pointed double arch of the design. */
@Composable
fun Arch(color: Color, size: Dp, modifier: Modifier = Modifier) {
    val paths = remember {
        listOf(
            "M20 200V108C20 62 70 52 100 14c30 38 80 48 80 94v92",
            "M36 200V112c0-36 40-48 64-76 24 28 64 40 64 76v88",
        ).map { PathParser().parsePathString(it).toPath() }
    }
    Canvas(modifier.size(size)) {
        val k = this.size.width / 200f
        scale(k, k, pivot = androidx.compose.ui.geometry.Offset.Zero) {
            paths.forEach { drawPath(it, color, style = Stroke(1.2f, cap = StrokeCap.Round)) }
        }
    }
}

@Composable
fun ProgressLine(fraction: Float, modifier: Modifier = Modifier, height: Dp = 6.dp) {
    val p = LocalPalette.current
    Box(modifier.fillMaxWidth().height(height).background(p.line, Pill)) {
        Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).height(height).background(p.gold, Pill))
    }
}

/** Keeps single-column screens readable on wide windows. */
fun Modifier.readable(): Modifier = widthIn(max = 640.dp).fillMaxWidth()

@Composable
fun Gap(height: Dp) = Spacer(Modifier.height(height))
