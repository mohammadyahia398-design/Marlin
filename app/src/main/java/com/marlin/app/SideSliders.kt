package com.marlin.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import com.composables.icons.lucide.R as LucideR

/** The slider position (0 at the bottom, 1 at the top) of a touch at [y] in a track [h] high. */
private fun sliderT(y: Float, h: Float, pad: Float): Float = ((h - pad - y) / (h - 2f * pad)).coerceIn(0f, 1f)

/** Thickness 1 – 200: finer steps at the thin end. */
private fun widthOf(t: Float): Float = 1f + 199f * t * t

private fun tOfWidth(w: Float): Float = Math.sqrt(((w - 1f) / 199f).coerceIn(0f, 1f).toDouble()).toFloat()

/** Brush size 4 – 100: finer steps at the small end. */
private fun brushOf(t: Float): Float = 4f + 96f * t * t

private fun tOfBrush(s: Float): Float = Math.sqrt(((s - 4f) / 96f).coerceIn(0f, 1f).toDouble()).toFloat()

/**
 * A dark glass capsule with wide vertical sliders (Hi Paint look): «السُمك» for the free pencil, «الحجم» for the
 * other brushes and «الشفافية» for the selected shapes. A round thumb carries the icon; no numbers or names show
 * (a reader still hears both). Each slider shows only when it has work; [onWidth] reports the capsule's width (0 when hidden).
 */
@Composable
fun SideSliders(editor: Editor, modifier: Modifier = Modifier, onWidth: (Int) -> Unit = {}) {
    val showWidth = editor.tool == Tool.Pencil && editor.brush.mode == BrushMode.Pencil
    val showBrush = editor.tool == Tool.Pencil && editor.brush.mode != BrushMode.Pencil && editor.brush.mode != BrushMode.Scissors
    val first = editor.selectedShapes.firstOrNull()
    if (!showWidth && !showBrush && first == null) {
        SideEffect { onWidth(0) }
        return
    }
    val track = if (LocalCompact.current) Dimens.sliderTrackCompact else Dimens.sliderTrack
    var live by remember { mutableStateOf<Float?>(null) }
    OnDark {
        Column(
            modifier
                .onSizeChanged { onWidth(it.width) }
                .glass(RoundedCornerShape(50))
                .padding(horizontal = Dimens.pad4, vertical = Dimens.pad8),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Dimens.pad8),
        ) {
            if (showWidth) {
                VSlider(
                    name = stringResource(R.string.slider_width),
                    shown = Math.round(editor.pencilWidth).toString(),
                    icon = LucideR.drawable.lucide_ic_pen_line,
                    t = tOfWidth(editor.pencilWidth),
                    height = track,
                    onChange = { editor.changePencil(widthOf(it), editor.pencilSmooth) },
                    onDone = {},
                )
            }
            if (showBrush) {
                VSlider(
                    name = stringResource(R.string.slider_size),
                    shown = Math.round(editor.brush.size).toString(),
                    icon = LucideR.drawable.lucide_ic_brush,
                    t = tOfBrush(editor.brush.size),
                    height = track,
                    onChange = { editor.brush.size = brushOf(it) },
                    onDone = {},
                )
            }
            if (first != null) {
                val saved = ((first.color shr 24) and 0xFF).toFloat() / 255f
                val t = live ?: saved
                VSlider(
                    name = stringResource(R.string.slider_opacity),
                    shown = Math.round(t * 100f).toString() + "%",
                    icon = LucideR.drawable.lucide_ic_contrast,
                    t = t,
                    height = track,
                    onChange = { live = it },
                    onDone = {
                        // One history step per touch, not one per move.
                        live?.let { editor.setOpacity(it * 100f) }
                        live = null
                    },
                )
            }
        }
    }
}

/** TalkBack steps of 5% (19 values between the ends). */
private const val SLIDER_STEPS = 19

@Composable
private fun VSlider(
    name: String,
    shown: String,
    icon: Int,
    t: Float,
    height: Dp,
    onChange: (Float) -> Unit,
    onDone: () -> Unit,
) {
    val change by rememberUpdatedState(onChange)
    val done by rememberUpdatedState(onDone)
    val thumb = Dimens.sliderThumb
    val level = t.coerceIn(0f, 1f)
    Box(
        Modifier
            .width(Dimens.touch)
            .height(height)
            .semantics(mergeDescendants = true) {
                contentDescription = name
                stateDescription = shown
                progressBarRangeInfo = ProgressBarRangeInfo(level, 0f..1f, SLIDER_STEPS)
                setProgress { v ->
                    change(v.coerceIn(0f, 1f))
                    done()
                    true
                }
            }
            .pointerInput(Unit) {
                detectTapGestures { p ->
                    change(sliderT(p.y, size.height.toFloat(), thumb.toPx() / 2f))
                    done()
                }
            }
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragStart = { p -> change(sliderT(p.y, size.height.toFloat(), thumb.toPx() / 2f)) },
                    onDragEnd = { done() },
                    onDragCancel = { done() },
                    onVerticalDrag = { c, _ ->
                        c.consume()
                        change(sliderT(c.position.y, size.height.toFloat(), thumb.toPx() / 2f))
                    },
                )
            },
    ) {
        // A wide capsule track: faint empty part, frosted white from the bottom up to the thumb (as the reference volume bar).
        Canvas(Modifier.fillMaxSize()) {
            val w = Dimens.sliderTrackW.toPx()
            val x = (size.width - w) / 2f
            val capsule = Path().apply { addRoundRect(RoundRect(x, 0f, x + w, size.height, CornerRadius(w / 2f, w / 2f))) }
            drawPath(capsule, Palette.white12)
            val cy = thumb.toPx() / 2f + (size.height - thumb.toPx()) * (1f - level)
            clipPath(capsule) { drawRect(Palette.white80, Offset(x, cy), Size(w, size.height - cy)) }
        }
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .offset(y = (height - thumb) * (1f - level))
                .size(thumb)
                .background(Palette.white80, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Image(painterResource(icon), null, Modifier.size(Dimens.icon), colorFilter = ColorFilter.tint(Soft.ink))
        }
    }
}
