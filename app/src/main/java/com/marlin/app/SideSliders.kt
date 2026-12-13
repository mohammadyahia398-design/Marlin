package com.marlin.app

import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private const val SLIDER_PAD = 9f

/** The slider position (0 at the bottom, 1 at the top) of a touch at [y] in a track [h] high. */
private fun sliderT(y: Float, h: Float, pad: Float): Float = ((h - pad - y) / (h - 2f * pad)).coerceIn(0f, 1f)

/** Thickness 1 – 200: finer steps at the thin end. */
private fun widthOf(t: Float): Float = 1f + 199f * t * t

private fun tOfWidth(w: Float): Float = Math.sqrt(((w - 1f) / 199f).coerceIn(0f, 1f).toDouble()).toFloat()

/** Brush size 4 – 100: finer steps at the small end. */
private fun brushOf(t: Float): Float = 4f + 96f * t * t

private fun tOfBrush(s: Float): Float = Math.sqrt(((s - 4f) / 96f).coerceIn(0f, 1f).toDouble()).toFloat()

/**
 * A slim glass column at the right edge with vertical sliders: «السُمك» for the free pencil, «الحجم»
 * for the other brushes and «الشفافية» for the selected shapes. Each shows only when it has work.
 */
@Composable
fun SideSliders(editor: Editor, modifier: Modifier = Modifier) {
    val showWidth = editor.tool == Tool.Pencil && editor.brush.mode == BrushMode.Pencil
    val showBrush = editor.tool == Tool.Pencil && editor.brush.mode != BrushMode.Pencil && editor.brush.mode != BrushMode.Scissors
    val first = editor.selectedShapes.firstOrNull()
    if (!showWidth && !showBrush && first == null) return
    val track = if (LocalCompact.current) Dimens.sliderTrackCompact else Dimens.sliderTrack
    var live by remember { mutableStateOf<Float?>(null) }
    OnDark {
        Column(
            modifier
                .glass(RoundedCornerShape(Dimens.pad16))
                .padding(horizontal = Dimens.pad4, vertical = Dimens.pad8),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Dimens.pad8),
        ) {
            if (showWidth) {
                VSlider(
                    name = stringResource(R.string.slider_width),
                    shown = Math.round(editor.pencilWidth).toString(),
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
    t: Float,
    height: Dp,
    onChange: (Float) -> Unit,
    onDone: () -> Unit,
) {
    val change by rememberUpdatedState(onChange)
    val done by rememberUpdatedState(onDone)
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Dimens.pad4)) {
        Text(shown, Modifier.clearAndSetSemantics {}, color = Palette.white, fontSize = Dimens.textValue, maxLines = 1)
        Box(
            Modifier
                .width(Dimens.touch)
                .height(height)
                .semantics(mergeDescendants = true) {
                    contentDescription = name
                    stateDescription = shown
                    progressBarRangeInfo = ProgressBarRangeInfo(t.coerceIn(0f, 1f), 0f..1f, SLIDER_STEPS)
                    setProgress { v ->
                        change(v.coerceIn(0f, 1f))
                        done()
                        true
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures { p ->
                        change(sliderT(p.y, size.height.toFloat(), SLIDER_PAD.dp.toPx()))
                        done()
                    }
                }
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragStart = { p -> change(sliderT(p.y, size.height.toFloat(), SLIDER_PAD.dp.toPx())) },
                        onDragEnd = { done() },
                        onDragCancel = { done() },
                        onVerticalDrag = { c, _ ->
                            c.consume()
                            change(sliderT(c.position.y, size.height.toFloat(), SLIDER_PAD.dp.toPx()))
                        },
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val pad = SLIDER_PAD.dp.toPx()
                val bottom = size.height - pad
                val y = bottom - (size.height - 2f * pad) * t.coerceIn(0f, 1f)
                drawLine(Palette.white40, Offset(cx, pad), Offset(cx, bottom), Dimens.pad4.toPx(), StrokeCap.Round)
                drawLine(Palette.white, Offset(cx, y), Offset(cx, bottom), Dimens.pad4.toPx(), StrokeCap.Round)
                drawCircle(Palette.white, Dimens.pad8.toPx(), Offset(cx, y))
            }
        }
        Text(name, color = Palette.white, fontSize = Dimens.textValue, maxLines = 1)
    }
}
