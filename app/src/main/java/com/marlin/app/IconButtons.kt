package com.marlin.app

import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import kotlinx.coroutines.delay

/** True on a short screen (landscape phone): bars shrink so the canvas keeps its room. */
val LocalCompact = compositionLocalOf { false }

/** A narrow portrait screen (under 600dp wide, not compact): the top bar keeps four buttons and the layers button moves to the bottom row. */
val LocalNarrow = compositionLocalOf { false }

/** True inside a dark glass bar: its icons and text are white. Popup menus turn it off again. */
val LocalOnDark = compositionLocalOf { false }

@Composable
fun OnDark(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalOnDark provides true, content = content)
}

/**
 * A button that shows only its icon; a long press shows [name]. [value] stays readable under the
 * icon (a size or a distance). Without an icon the name is written instead. It springs when
 * pressed, and the active one wears a soft disc. Two sizes only, chosen by [big].
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun IconTap(
    icon: Int?,
    name: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    active: Boolean = false,
    value: String? = null,
    outlined: Boolean = false,
    dark: Boolean = false,
    /** The button opens further options: a small rounded corner is drawn inside it, taking no room. */
    more: Boolean = false,
    /** The two sizes: false = [Dimens.touch] with [Dimens.icon], true = [Dimens.touchBig] with [Dimens.iconLarge]. */
    big: Boolean = false,
    /** When given, a long press runs it (opens a tool group) instead of showing the name. */
    onLongClick: (() -> Unit)? = null,
    /** Replaces the white or ink color of the icon, as the faint red of «حذف». */
    tint: Color? = null,
    /** What a reader says about the button's state beyond chosen or disabled (as a waiting selection). */
    state: String? = null,
    /** A chosen button shows it by the color of its icon only, with no disc behind it. */
    inkOnly: Boolean = false,
    /** The name shows under the button, as a light pill: for bars at the top of the screen. */
    tipBelow: Boolean = false,
) {
    val onDark = dark || LocalOnDark.current
    var tip by remember { mutableStateOf(false) }
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) 0.86f else 1f,
        pressSpring(),
        label = "press",
    )
    // The chosen button wears a soft round disc, never the accent color.
    val shape: Shape = if (icon != null) (if (active) CircleShape else SquircleShape(4.0)) else RoundedCornerShape(Dimens.radius)
    val fill: Brush = when {
        active && inkOnly -> SolidColor(Color.Transparent)
        active -> SolidColor(Palette.activeDisc(onDark))
        // On glass an icon button wears no plate of its own; a text button keeps one so it still reads as a button.
        outlined -> SolidColor(if (onDark) (if (icon == null) Palette.white12 else Color.Transparent) else Soft.tint)
        else -> SolidColor(Color.Transparent)
    }
    val base = tint ?: if (active && inkOnly) Palette.cyan else if (onDark) Palette.white else Soft.ink
    val ink = if (enabled) base else base.copy(alpha = 0.5f)
    val minSide = if (big) Dimens.touchBig else Dimens.touch
    val iconSize = if (big) Dimens.iconLarge else Dimens.icon
    Box(
        modifier
            .defaultMinSize(minWidth = minSide, minHeight = minSide)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            // A text button on glass wears a glass plate of its own so it still reads as a button.
            .then(if (outlined && onDark && icon == null && !active) Modifier.glassPlate(RoundedCornerShape(Dimens.radius)) else Modifier.background(fill, shape))
            .drawWithContent {
                drawContent()
                if (more) {
                    val edge = Dimens.iconCornerEdge.toPx()
                    val arm = Dimens.iconCornerArm.toPx()
                    val bend = Dimens.iconCornerBend.toPx()
                    val x = size.width - edge
                    val y = size.height - edge
                    val corner = Path().apply {
                        moveTo(x - arm, y)
                        lineTo(x - bend, y)
                        quadraticTo(x, y, x, y - bend)
                        lineTo(x, y - arm)
                    }
                    drawPath(corner, ink.copy(alpha = ink.alpha * 0.6f), style = Stroke(Dimens.iconCornerStroke.toPx(), cap = StrokeCap.Round))
                }
            }
            // Always clickable, so a disabled button can still tell its name.
            .combinedClickable(interactionSource = source, indication = null, role = Role.Button, onLongClick = { if (onLongClick != null && enabled) onLongClick() else tip = true }) {
                if (enabled) onClick()
            }
            .semantics {
                if (!enabled) disabled()
                if (active) selected = true
                if (state != null) stateDescription = state
            }
            .padding(horizontal = Dimens.pad4, vertical = Dimens.pad4),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (icon != null) {
                Icon(painterResource(icon), contentDescription = name, tint = ink, modifier = Modifier.size(iconSize))
            } else {
                Text(name, color = ink, fontSize = Dimens.textBody, maxLines = 1)
            }
            if (value != null) Text(value, color = ink, fontSize = Dimens.textValue, maxLines = 1)
        }
        if (tip) {
            val lift = with(LocalDensity.current) { Dimens.touch.roundToPx() }
            val direction = LocalLayoutDirection.current
            Popup(alignment = Alignment.TopCenter, offset = IntOffset(0, if (tipBelow) lift else -lift)) {
                CompositionLocalProvider(LocalLayoutDirection provides direction) {
                    Box(Modifier.glass(RoundedCornerShape(50), tint = if (tipBelow) Palette.barLight else Palette.glassSurfaceDeep)) {
                        Text(name, color = if (tipBelow) Soft.ink else Palette.white, fontSize = Dimens.textBody, modifier = Modifier.padding(horizontal = Dimens.pad8, vertical = Dimens.pad8))
                    }
                }
            }
            LaunchedEffect(Unit) {
                delay(Dimens.tipMs)
                tip = false
            }
        }
    }
}
