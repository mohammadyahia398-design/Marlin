package com.marlin.app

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
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import android.view.Gravity
import android.view.WindowManager

/** True inside a dialog's confirm slot: its buttons take the accent fill. */
val LocalSoftPrimary = compositionLocalOf { false }

/** True inside a dialog's sheet: the soft parts turn light on dark. */
val LocalSoftDark = compositionLocalOf { false }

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
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect {
            window?.setDimAmount(Dimens.sheetDim)
            window?.setGravity(Gravity.BOTTOM)
            window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        }
        var shown by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { shown = true }
        val rise by animateFloatAsState(
            if (shown) 1f else 0f,
            spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow),
            label = "sheet-rise",
        )
        val shape = RoundedCornerShape(topStart = Dimens.radiusDialog, topEnd = Dimens.radiusDialog)
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onDismissRequest() },
            contentAlignment = Alignment.BottomCenter,
        ) {
            val most = maxHeight * Dimens.sheetHeight
            Column(
                modifier
                    .widthIn(max = Dimens.dialogMax)
                    .fillMaxWidth()
                    .heightIn(max = most)
                    .graphicsLayer {
                        translationY = (1f - rise) * size.height
                        alpha = rise.coerceIn(0f, 1f)
                    }
                    .clip(shape)
                    .background(Palette.glassDark.copy(alpha = Dimens.sheetAlpha), shape)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                    .padding(start = Dimens.pad16, end = Dimens.pad16, bottom = Dimens.pad16),
            ) {
                // The grip: a short pale bar on top, so the sheet reads as one that rose from below.
                Box(Modifier.fillMaxWidth().padding(vertical = Dimens.pad8), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(width = Dimens.touch, height = Dimens.pad4).background(Palette.white40, CircleShape))
                }
                CompositionLocalProvider(
                    LocalSoftDark provides true,
                    LocalContentColor provides Color.White,
                    LocalTextStyle provides TextStyle(fontSize = Dimens.textBody),
                ) {
                    if (title != null) {
                        CompositionLocalProvider(LocalTextStyle provides TextStyle(fontSize = Dimens.textTitle, fontWeight = FontWeight.SemiBold)) {
                            Box(Modifier.padding(bottom = Dimens.pad8)) { title() }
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
                        if (dismissButton != null) dismissButton()
                        CompositionLocalProvider(LocalSoftPrimary provides true) { confirmButton() }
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
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "soft-button",
    )
    val shape = RoundedCornerShape(Dimens.radius)
    val dark = LocalSoftDark.current
    val fill: Brush = when {
        dark && primary -> SolidColor(if (enabled) Color.White else Palette.white20)
        dark -> SolidColor(Palette.white12)
        primary -> if (enabled) Soft.accent else SolidColor(Soft.accentA.copy(alpha = 0.3f))
        else -> SolidColor(Soft.tint)
    }
    val base = when {
        dark && primary -> Soft.ink
        dark -> Color.White
        primary -> Color.White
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
            .background(fill, shape)
            .clickable(enabled = enabled, interactionSource = source, indication = null, onClick = onClick)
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
            cursorBrush = SolidColor(if (dark) Color.White else Soft.accentA),
            modifier = Modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused },
            decorationBox = { inner ->
                Box(
                    Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = Dimens.touch)
                        .background(fill, shape)
                        .border(Dimens.rim, ring, shape)
                        .padding(horizontal = Dimens.pad8, vertical = Dimens.pad8),
                ) { inner() }
            },
        )
    }
}

/** A soft check box: a squircle that fills with the accent and draws its tick. */
@Composable
fun SoftCheckbox(checked: Boolean, onCheckedChange: ((Boolean) -> Unit)?, modifier: Modifier = Modifier) {
    val fill by animateFloatAsState(
        if (checked) 1f else 0f,
        spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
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
                    checked && dark -> Modifier.background(Color.White, shape)
                    checked -> Modifier.background(Soft.accent, shape)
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
                    (if (dark) Soft.ink else Color.White).copy(alpha = fill),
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
        spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "soft-radio",
    )
    val source = remember { MutableInteractionSource() }
    val dark = LocalSoftDark.current
    val on = if (dark) Color.White else Soft.accentA
    Box(
        modifier
            .size(Dimens.iconLarge)
            .border(Dimens.pad4, if (selected) on else Soft.inkNow.copy(alpha = 0.3f), CircleShape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(interactionSource = source, indication = null) { onClick() }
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
                .then(if (dark) Modifier.background(Color.White, CircleShape) else Modifier.background(Soft.accent, CircleShape)),
        )
    }
}

/** A soft choice chip: tinted, and filled with the accent when selected. */
@Composable
fun SoftChip(selected: Boolean, onClick: () -> Unit, label: @Composable () -> Unit, modifier: Modifier = Modifier) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) 0.92f else 1f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "soft-chip",
    )
    val shape = RoundedCornerShape(Dimens.radius)
    val dark = LocalSoftDark.current
    val fill: Brush = when {
        selected && dark -> SolidColor(Color.White)
        selected -> Soft.accent
        else -> SolidColor(Soft.tintNow)
    }
    val ink = when {
        selected && dark -> Soft.ink
        selected -> Color.White
        else -> Soft.inkNow
    }
    Box(
        modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .background(fill, shape)
            .clickable(interactionSource = source, indication = null, onClick = onClick)
            .padding(horizontal = Dimens.pad8, vertical = Dimens.pad8),
    ) {
        CompositionLocalProvider(
            LocalContentColor provides ink,
            LocalTextStyle provides TextStyle(fontSize = Dimens.textBody),
        ) { label() }
    }
}

/** A floating soft panel: a wide faint shadow and a light fill, clipped to [shape]. */
@Composable
fun SoftSurface(
    modifier: Modifier = Modifier,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(Dimens.radius),
    content: @Composable () -> Unit,
) {
    Box(modifier.floating(shape, Dimens.elevation).clip(shape)) {
        CompositionLocalProvider(LocalContentColor provides Soft.ink) { content() }
    }
}
