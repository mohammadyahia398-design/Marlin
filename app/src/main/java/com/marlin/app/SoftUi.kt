package com.marlin.app

import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.foundation.layout.height
import kotlin.math.round
import android.view.Gravity
import android.view.WindowManager

/** True inside a dialog's confirm slot: its buttons take the accent fill. */
val LocalSoftPrimary = compositionLocalOf { false }

/** True inside a dialog's sheet: the soft parts turn light on dark. */
val LocalSoftDark = compositionLocalOf { false }

/** True when the next [SoftDialog] is a floating panel: rounded on every corner, beside the tool column, canvas undimmed. */
val LocalSoftFloating = compositionLocalOf { false }

/**
 * Marlin's own dialog: a dark sheet that rises from the bottom, so the canvas above it stays in view.
 * Same slots as the platform dialog, so a call site only changes its name.
 */
@Composable
fun SoftDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: @Composable (() -> Unit)? = null,
    title: @Composable (() -> Unit)? = null,
    text: @Composable (() -> Unit)? = null,
    /** The two buttons share the whole width, the confirm one twice as wide. One button per slot. */
    wideActions: Boolean = false,
) {
    val direction = LocalLayoutDirection.current
    val floating = LocalSoftFloating.current
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides direction) {
            val window = (LocalView.current.parent as? DialogWindowProvider)?.window
            SideEffect {
                window?.setDimAmount(if (floating) 0f else Dimens.sheetDim)
                window?.setGravity(Gravity.BOTTOM)
                window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
            }
            var shown by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) { shown = true }
            val rise by animateFloatAsState(
                if (shown) 1f else 0f,
                enterSpring(),
                label = "sheet-rise",
            )
            val shape = if (floating) RoundedCornerShape(Dimens.radiusPanel) else RoundedCornerShape(topStart = Dimens.radiusDialog, topEnd = Dimens.radiusDialog)
            BoxWithConstraints(
                Modifier
                    .fillMaxSize()
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onDismissRequest() }
                    // A floating panel leaves the tool column in sight and keeps a gap from the screen edge.
                    .then(if (floating) Modifier.padding(start = Dimens.touch + Dimens.pad8, end = Dimens.pad8, bottom = Dimens.pad8) else Modifier),
                contentAlignment = if (floating) Alignment.BottomStart else Alignment.BottomCenter,
            ) {
                val most = maxHeight * Dimens.sheetHeight
                Column(
                    modifier
                        .widthIn(max = if (floating) Dimens.panelWidth else Dimens.dialogMax)
                        .fillMaxWidth()
                        .heightIn(max = most)
                        .graphicsLayer {
                            translationY = (1f - rise) * size.height
                            alpha = rise.coerceIn(0f, 1f)
                        }
                        // Every dialog is blur and glass together (70%): what is behind it shows blurred and bent at the edges.
                        .glassSurface(shape, Palette.glassDialog)
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                        .padding(start = Dimens.pad16, end = Dimens.pad16, bottom = Dimens.pad16),
                ) {
                    // The grip: a short pale bar on top, so the sheet reads as one that rose from below.
                    Box(Modifier.fillMaxWidth().padding(vertical = Dimens.pad8), contentAlignment = Alignment.Center) {
                        if (!floating) Box(Modifier.size(width = Dimens.touch, height = Dimens.pad4).background(Palette.white40, CircleShape))
                    }
                    CompositionLocalProvider(
                        LocalSoftDark provides true,
                        LocalContentColor provides Palette.white,
                        LocalTextStyle provides TextStyle(fontSize = Dimens.textBody),
                    ) {
                        if (title != null) {
                            CompositionLocalProvider(LocalTextStyle provides TextStyle(fontSize = Dimens.textTitle, fontWeight = FontWeight.SemiBold)) {
                                Box(Modifier.padding(bottom = Dimens.pad8).semantics { heading() }) { title() }
                            }
                        }
                        if (text != null) {
                            Box(Modifier.weight(1f, fill = false)) { text() }
                        }
                        Row(
                            Modifier.fillMaxWidth().padding(top = Dimens.pad8),
                            horizontalArrangement = Arrangement.spacedBy(Dimens.pad8, Alignment.End),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (dismissButton != null) {
                                Box(if (wideActions) Modifier.weight(1f) else Modifier, propagateMinConstraints = true) { dismissButton() }
                            }
                            CompositionLocalProvider(LocalSoftPrimary provides true) {
                                Box(if (wideActions) Modifier.weight(2f) else Modifier, propagateMinConstraints = true) { confirmButton() }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** A soft pill button: springs when pressed; the confirm one is filled with the accent. */
@Composable
fun SoftButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    primary: Boolean = LocalSoftPrimary.current,
    content: @Composable RowScope.() -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed && enabled) 0.93f else 1f,
        pressSpring(),
        label = "soft-button",
    )
    val shape = RoundedCornerShape(Dimens.radius)
    val dark = LocalSoftDark.current
    val fill: Brush = when {
        dark && primary -> SolidColor(if (enabled) Palette.white else Palette.white20)
        dark -> SolidColor(Palette.white12)
        primary -> if (enabled) Soft.accent else SolidColor(Soft.accentA.copy(alpha = 0.3f))
        else -> SolidColor(Soft.tint)
    }
    val base = when {
        dark && primary -> Soft.ink
        dark -> Palette.white
        primary -> Palette.white
        else -> Soft.accentA
    }
    val ink = if (enabled) base else base.copy(alpha = 0.4f)
    Row(
        modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(
                if (primary && enabled && !dark) {
                    Modifier.shadow(Dimens.pad8, shape, clip = false, ambientColor = Soft.accentA, spotColor = Soft.accentA)
                } else {
                    Modifier
                },
            )
            // A secondary button on a dark sheet is blur and glass together; the others keep their flat fill.
            .then(if (dark && !primary) Modifier.glassPlate(shape) else Modifier.background(fill, shape))
            .clickable(enabled = enabled, role = Role.Button, interactionSource = source, indication = null, onClick = onClick)
            .defaultMinSize(minHeight = Dimens.touch)
            .padding(horizontal = Dimens.pad8, vertical = Dimens.pad8),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(
            LocalContentColor provides ink,
            LocalTextStyle provides TextStyle(fontSize = Dimens.textBody, fontWeight = FontWeight.Medium),
        ) { content() }
    }
}

/** A soft text field: a light fill, no outline; the accent ring shows only while it is focused. */
@Composable
fun SoftField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: @Composable (() -> Unit)? = null,
    singleLine: Boolean = false,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    isError: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(Dimens.radius)
    val dark = LocalSoftDark.current
    val ink = Soft.inkNow
    val fill = Soft.tintNow
    val ring = when {
        isError -> Soft.danger
        focused -> if (dark) Palette.white60 else Soft.accentA
        else -> Color.Transparent
    }
    Column(modifier) {
        if (label != null) {
            CompositionLocalProvider(
                LocalContentColor provides ink.copy(alpha = 0.6f),
                LocalTextStyle provides TextStyle(fontSize = Dimens.textRead),
            ) { Box(Modifier.padding(start = Dimens.pad8, bottom = Dimens.pad4)) { label() } }
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = singleLine,
            maxLines = maxLines,
            keyboardOptions = keyboardOptions,
            textStyle = TextStyle(color = ink, fontSize = Dimens.textBody),
            cursorBrush = SolidColor(if (dark) Palette.white else Soft.accentA),
            modifier = Modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused },
            decorationBox = { inner ->
                Box(
                    Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = Dimens.touch)
                        .then(if (dark) Modifier.glassSurface(shape, Palette.glassWell) else Modifier.background(fill, shape))
                        .border(Dimens.rim, ring, shape)
                        .padding(horizontal = Dimens.pad8, vertical = Dimens.pad8),
                ) { inner() }
            },
        )
    }
}

/**
 * A number as a slider: drag the knob to change it, tap the value to type it.
 * [value] is the text, [range] the span of the slider, [step] its grain.
 */
@Composable
fun SoftNumberField(
    value: String,
    onValueChange: (String) -> Unit,
    range: ClosedFloatingPointRange<Float>,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    step: Float = 1f,
    onFinished: () -> Unit = {},
    trackHeight: Dp = Dimens.touch,
    hollowThumb: Boolean = false,
) {
    var typing by remember { mutableStateOf(false) }
    val dark = LocalSoftDark.current
    val ink = Soft.inkNow
    val trackColor = Soft.tintNow
    val on: Brush = if (dark) SolidColor(Palette.white) else Soft.accent
    val current = (parseNumber(value) ?: range.start).coerceIn(range.start, range.endInclusive)
    val span = (range.endInclusive - range.start).coerceAtLeast(0.0001f)
    val frac = (current - range.start) / span
    val latest by rememberUpdatedState(onValueChange)
    val finished by rememberUpdatedState(onFinished)
    val shape = RoundedCornerShape(Dimens.radius)
    Column(modifier) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = Dimens.pad8),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            CompositionLocalProvider(
                LocalContentColor provides ink.copy(alpha = 0.6f),
                LocalTextStyle provides TextStyle(fontSize = Dimens.textRead),
            ) { label() }
            if (typing) {
                val focus = remember { FocusRequester() }
                var text by remember { mutableStateOf(value) }
                var seen by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) { focus.requestFocus() }
                BasicTextField(
                    value = text,
                    onValueChange = {
                        text = it
                        latest(it)
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = {
                        typing = false
                        finished()
                    }),
                    textStyle = TextStyle(color = ink, fontSize = Dimens.textBody, textAlign = TextAlign.Center),
                    cursorBrush = SolidColor(ink),
                    modifier = Modifier
                        .widthIn(min = Dimens.thumbBig)
                        .focusRequester(focus)
                        .onFocusChanged { state ->
                            if (state.isFocused) {
                                seen = true
                            } else if (seen) {
                                typing = false
                                finished()
                            }
                        }
                        .background(trackColor, shape)
                        .padding(horizontal = Dimens.pad8, vertical = Dimens.pad8),
                )
            } else {
                Text(
                    text = value,
                    color = ink,
                    fontSize = Dimens.textBody,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .widthIn(min = Dimens.thumbBig)
                        .clip(shape)
                        .clickable { typing = true }
                        .background(trackColor, shape)
                        .padding(horizontal = Dimens.pad8, vertical = Dimens.pad8),
                )
            }
        }
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(trackHeight)
                .pointerInput(range, step) {
                    val pick = { x: Float ->
                        val r = Dimens.icon.toPx() / 2f
                        val f = ((x - r) / (size.width - 2f * r).coerceAtLeast(1f)).coerceIn(0f, 1f)
                        val raw = range.start + f * (range.endInclusive - range.start)
                        val snapped = (round(raw / step) * step).coerceIn(range.start, range.endInclusive)
                        latest(fmt(snapped))
                    }
                    detectTapGestures {
                        pick(it.x)
                        finished()
                    }
                }
                .pointerInput(range, step) {
                    val pick = { x: Float ->
                        val r = Dimens.icon.toPx() / 2f
                        val f = ((x - r) / (size.width - 2f * r).coerceAtLeast(1f)).coerceIn(0f, 1f)
                        val raw = range.start + f * (range.endInclusive - range.start)
                        val snapped = (round(raw / step) * step).coerceIn(range.start, range.endInclusive)
                        latest(fmt(snapped))
                    }
                    detectHorizontalDragGestures(
                        onDragStart = { pick(it.x) },
                        onDragEnd = { finished() },
                        onDragCancel = { finished() },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            pick(change.position.x)
                        },
                    )
                },
        ) {
            val r = Dimens.icon.toPx() / 2f
            val th = Dimens.pad4.toPx()
            val cy = size.height / 2f
            val x = r + frac * (size.width - 2f * r)
            drawRoundRect(
                color = trackColor,
                topLeft = Offset(0f, cy - th / 2f),
                size = Size(size.width, th),
                cornerRadius = CornerRadius(th / 2f),
            )
            drawRoundRect(
                brush = on,
                topLeft = Offset(0f, cy - th / 2f),
                size = Size(x, th),
                cornerRadius = CornerRadius(th / 2f),
            )
            if (hollowThumb) {
                // A ring with a dim centre, as in the reference: the track shows through less than through a bare ring.
                val ring = Dimens.rim.toPx()
                drawCircle(color = Palette.black.copy(alpha = 0.5f), radius = r, center = Offset(x, cy))
                drawCircle(brush = on, radius = r - ring / 2f, center = Offset(x, cy), style = Stroke(ring))
            } else {
                drawCircle(brush = on, radius = r, center = Offset(x, cy))
            }
        }
    }
}

/** A soft check box: a squircle that fills with the accent and draws its tick. */
@Composable
fun SoftCheckbox(checked: Boolean, onCheckedChange: ((Boolean) -> Unit)?, modifier: Modifier = Modifier) {
    val fill by animateFloatAsState(
        if (checked) 1f else 0f,
        pressSpring(),
        label = "soft-check",
    )
    val source = remember { MutableInteractionSource() }
    val shape = SquircleShape(4.0)
    val dark = LocalSoftDark.current
    val ink = Soft.inkNow
    val fillOff = Soft.tintNow
    Box(
        modifier
            .padding(Dimens.pad8)
            .size(Dimens.iconLarge)
            .graphicsLayer {
                scaleX = 0.9f + 0.1f * fill
                scaleY = 0.9f + 0.1f * fill
            }
            .then(
                when {
                    checked && dark -> Modifier.background(Palette.white, shape)
                    checked -> Modifier.background(Soft.accent, shape)
                    dark -> Modifier.glassPlate(RoundedCornerShape(25)).border(Dimens.rim, ink.copy(alpha = 0.3f), RoundedCornerShape(25))
                    else -> Modifier.background(fillOff, shape).border(Dimens.rim, ink.copy(alpha = 0.3f), shape)
                },
            )
            .then(
                if (onCheckedChange != null) {
                    Modifier.clickable(interactionSource = source, indication = null) { onCheckedChange(!checked) }
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(Dimens.iconLarge)) {
            if (fill > 0.01f) {
                val tick = Path()
                tick.moveTo(size.width * 0.26f, size.height * 0.52f)
                tick.lineTo(size.width * 0.43f, size.height * 0.68f)
                tick.lineTo(size.width * 0.74f, size.height * 0.34f)
                drawPath(
                    tick,
                    (if (dark) Soft.ink else Palette.white).copy(alpha = fill),
                    style = Stroke(width = Dimens.iconCheck.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            }
        }
    }
}

/** A soft radio dot: a ring with an accent dot that springs in. */
@Composable
fun SoftRadio(selected: Boolean, onClick: (() -> Unit)?, modifier: Modifier = Modifier) {
    val dot by animateFloatAsState(
        if (selected) 1f else 0f,
        pressSpring(),
        label = "soft-radio",
    )
    val source = remember { MutableInteractionSource() }
    val dark = LocalSoftDark.current
    val on = if (dark) Palette.white else Soft.accentA
    Box(
        modifier
            .size(Dimens.iconLarge)
            .then(if (dark) Modifier.glassPlate(CircleShape) else Modifier)
            .border(Dimens.pad4, if (selected) on else Soft.inkNow.copy(alpha = 0.3f), CircleShape)
            .then(
                if (onClick != null) {
                    Modifier.semantics { this.selected = selected }.clickable(role = Role.RadioButton, interactionSource = source, indication = null) { onClick() }
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(Dimens.pad8)
                .graphicsLayer {
                    scaleX = dot
                    scaleY = dot
                }
                .then(if (dark) Modifier.background(Palette.white, CircleShape) else Modifier.background(Soft.accent, CircleShape)),
        )
    }
}

/** A soft choice chip: tinted, and filled with the accent when selected. */
@Composable
fun SoftChip(selected: Boolean, onClick: () -> Unit, label: @Composable () -> Unit, modifier: Modifier = Modifier, pill: Boolean = false) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) 0.92f else 1f,
        pressSpring(),
        label = "soft-chip",
    )
    val shape = if (pill) CircleShape else RoundedCornerShape(Dimens.radius)
    val dark = LocalSoftDark.current
    val fill: Brush = when {
        selected && dark -> SolidColor(Palette.white)
        selected -> Soft.accent
        else -> SolidColor(Soft.tintNow)
    }
    val ink = when {
        selected && dark -> Soft.ink
        selected -> Palette.white
        else -> Soft.inkNow
    }
    Box(
        modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            // An unchosen chip on a dark sheet is blur and glass together; the chosen one stays frosted white.
            .then(if (dark && !selected) Modifier.glassPlate(shape) else Modifier.background(fill, shape))
            .semantics { this.selected = selected }
            .clickable(role = Role.Button, interactionSource = source, indication = null, onClick = onClick)
            .then(if (pill) Modifier.heightIn(min = Dimens.touchBar) else Modifier)
            .padding(horizontal = if (pill) Dimens.pad16 else Dimens.pad8, vertical = Dimens.pad8),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(
            LocalContentColor provides ink,
            LocalTextStyle provides TextStyle(fontSize = Dimens.textBody),
        ) { label() }
    }
}

/** A tappable color swatch for the reader: its hex as the name, a button role, and whether it is the chosen one. */
fun Modifier.swatchTap(c: Long, chosen: Boolean, onPick: () -> Unit): Modifier =
    this
        .semantics {
            contentDescription = hexOf(c)
            this.selected = chosen
        }
        .clickable(role = Role.Button, onClick = onPick)
