package com.marlin.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin

/** TalkBack steps of 5% on the two bars. */
private const val BAR_STEPS = 19

private val PickerKinds = listOf(R.string.picker_circle, R.string.picker_square, R.string.picker_triangle)

private fun hsvLong(h: Float, s: Float, v: Float): Long =
    android.graphics.Color.HSVToColor(floatArrayOf(h, s, v)).toLong() and 0xFFFFFFFFL

/** The picker's shapes for a canvas [w] wide: the disc or ring, and the triangle inside the ring. */
private class PickerGeo(val w: Float, val ring: Float) {
    val c = Offset(w / 2f, w / 2f)
    val rOut = w / 2f
    val rIn = rOut - ring
    private val r = rIn * 0.92f
    val top = Offset(c.x, c.y - r)
    val left = Offset(c.x - 0.866f * r, c.y + 0.5f * r)
    val right = Offset(c.x + 0.866f * r, c.y + 0.5f * r)
}

/** The last hexes this picker sent up, so a late echo of one is not taken for an outside change. */
private class PickerSync {
    val recent = ArrayDeque<String>()
}

/** Weights of the hue corner, the white corner and the black corner for a point [p]. */
private fun bary(g: PickerGeo, p: Offset): Triple<Float, Float, Float> {
    val den = (g.left.y - g.right.y) * (g.top.x - g.right.x) + (g.right.x - g.left.x) * (g.top.y - g.right.y)
    val a = ((g.left.y - g.right.y) * (p.x - g.right.x) + (g.right.x - g.left.x) * (p.y - g.right.y)) / den
    val b = ((g.right.y - g.top.y) * (p.x - g.right.x) + (g.top.x - g.right.x) * (p.y - g.right.y)) / den
    return Triple(a, b, 1f - a - b)
}

private fun hueAt(g: PickerGeo, p: Offset): Float {
    val d = p - g.c
    val deg = Math.toDegrees(atan2(d.y.toDouble(), d.x.toDouble())).toFloat()
    return (deg + 360f) % 360f
}

private fun DrawScope.marker(p: Offset) {
    drawCircle(Palette.black.copy(alpha = 0.55f), Dimens.pad8.toPx(), p, style = Stroke(Dimens.hairline.toPx()))
    drawCircle(Palette.white, (Dimens.pad8 - Dimens.pad4).toPx(), p, style = Stroke(Dimens.pad4.toPx()))
}

private fun hueColors(): List<Color> = List(7) { Color.hsv(it * 60f, 1f, 1f) }

/**
 * Picks a color by touch in one of three ways: a disc (hue round, saturation outward, brightness by
 * a bar), a square (saturation across, brightness up, hue by a bar) or a hue ring with a triangle.
 * [hex] is the color now; [onPick] gets each new "#RRGGBB".
 */
@Composable
fun ColorPicker(hex: String, onPick: (String) -> Unit, modifier: Modifier = Modifier) {
    var kind by remember { mutableIntStateOf(0) }
    var h by remember { mutableFloatStateOf(0f) }
    var s by remember { mutableFloatStateOf(1f) }
    var v by remember { mutableFloatStateOf(1f) }
    val pick by rememberUpdatedState(onPick)
    val sync = remember { PickerSync() }
    val areaName = stringResource(R.string.picker_area)

    // A color typed or chosen elsewhere moves the picker; its own picks do not bounce back.
    LaunchedEffect(hex) {
        if (hex.uppercase() in sync.recent) return@LaunchedEffect
        val c = parseHex(hex)
        if (c != null && hexOf(hsvLong(h, s, v)) != hexOf(c)) {
            sync.recent.clear()
            val f = FloatArray(3)
            android.graphics.Color.colorToHSV(c.toInt(), f)
            h = f[0]
            s = f[1]
            v = f[2]
        }
    }

    fun set(nh: Float = h, ns: Float = s, nv: Float = v) {
        h = nh
        s = ns
        v = nv
        val out = hexOf(hsvLong(h, s, v))
        sync.recent.addLast(out.uppercase())
        if (sync.recent.size > 16) sync.recent.removeFirst()
        pick(out)
    }

    fun regionOf(p: Offset, g: PickerGeo): Int =
        if (kind == 2 && hypot(p.x - g.c.x, p.y - g.c.y) > g.rIn) 0 else 1

    fun touch(p: Offset, g: PickerGeo, region: Int) {
        when (kind) {
            0 -> {
                val d = p - g.c
                set(nh = hueAt(g, p), ns = (hypot(d.x, d.y) / g.rOut).coerceIn(0f, 1f))
            }
            1 -> set(ns = (p.x / g.w).coerceIn(0f, 1f), nv = (1f - p.y / g.w).coerceIn(0f, 1f))
            else -> if (region == 0) {
                set(nh = hueAt(g, p))
            } else {
                var (a, b, c) = bary(g, p)
                a = max(a, 0f)
                b = max(b, 0f)
                c = max(c, 0f)
                val sum = a + b + c
                if (sum > 0f) {
                    val nv = (a + b) / sum
                    set(ns = if (nv > 0f) (a / sum) / nv else s, nv = nv)
                }
            }
        }
    }

    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(vertical = Dimens.pad4), horizontalArrangement = Arrangement.spacedBy(Dimens.pad8)) {
            PickerKinds.forEachIndexed { i, label ->
                val on = kind == i
                Box(
                    Modifier
                        .weight(1f)
                        .height(Dimens.touch)
                        .clip(RoundedCornerShape(Dimens.radius))
                        .background(if (on) Soft.accent else Brush.linearGradient(listOf(Soft.tintNow, Soft.tintNow)))
                        .clickable(role = Role.Tab) { kind = i }
                        .semantics { selected = on },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(stringResource(label), fontSize = Dimens.textBody, color = if (on) Palette.white else Soft.inkNow)
                }
            }
        }
        Box(Modifier.fillMaxWidth().padding(vertical = Dimens.pad8), contentAlignment = Alignment.Center) {
            Canvas(
                Modifier
                    .size(Dimens.pickerSize)
                    .semantics {
                        contentDescription = areaName
                        stateDescription = hex
                    }
                    .pointerInput(kind) {
                        val g = PickerGeo(size.width.toFloat(), Dimens.iconLarge.toPx())
                        detectTapGestures { p -> touch(p, g, regionOf(p, g)) }
                    }
                    .pointerInput(kind) {
                        val g = PickerGeo(size.width.toFloat(), Dimens.iconLarge.toPx())
                        var region = 1
                        detectDragGestures(
                            onDragStart = { p ->
                                region = regionOf(p, g)
                                touch(p, g, region)
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                touch(change.position, g, region)
                            },
                        )
                    },
            ) {
                val ring = Dimens.iconLarge.toPx()
                val g = PickerGeo(size.width, ring)
                when (kind) {
                    0 -> {
                        drawCircle(Brush.sweepGradient(hueColors(), g.c), g.rOut, g.c)
                        drawCircle(Brush.radialGradient(listOf(Palette.white, Color.Transparent), g.c, g.rOut), g.rOut, g.c)
                        drawCircle(Palette.black.copy(alpha = 1f - v), g.rOut, g.c)
                        val rad = Math.toRadians(h.toDouble())
                        marker(g.c + Offset(cos(rad).toFloat(), sin(rad).toFloat()) * (s * g.rOut))
                    }
                    1 -> {
                        drawRect(Brush.horizontalGradient(listOf(Palette.white, Color.hsv(h, 1f, 1f))))
                        drawRect(Brush.verticalGradient(listOf(Color.Transparent, Palette.black)))
                        marker(Offset(s * size.width, (1f - v) * size.height))
                    }
                    else -> {
                        drawCircle(Brush.sweepGradient(hueColors(), g.c), g.rOut - ring / 2f, g.c, style = Stroke(ring))
                        val verts = floatArrayOf(g.top.x, g.top.y, g.left.x, g.left.y, g.right.x, g.right.y)
                        val cols = intArrayOf(Color.hsv(h, 1f, 1f).toArgb(), Palette.white.toArgb(), Palette.black.toArgb())
                        val paint = android.graphics.Paint().apply { isAntiAlias = true }
                        drawContext.canvas.nativeCanvas.drawVertices(
                            android.graphics.Canvas.VertexMode.TRIANGLES, 6, verts, 0, null, 0, cols, 0, null, 0, 0, paint,
                        )
                        val rad = Math.toRadians(h.toDouble())
                        marker(g.c + Offset(cos(rad).toFloat(), sin(rad).toFloat()) * (g.rOut - ring / 2f))
                        marker(g.top * (s * v) + g.left * ((1f - s) * v) + g.right * (1f - v))
                    }
                }
            }
        }
        when (kind) {
            0 -> {
                Text(stringResource(R.string.picker_brightness), fontSize = Dimens.textRead)
                BarSlider(stringResource(R.string.picker_brightness), v, listOf(Palette.black, Color.hsv(h, s, 1f))) { set(nv = it) }
            }
            1 -> {
                Text(stringResource(R.string.picker_hue), fontSize = Dimens.textRead)
                BarSlider(stringResource(R.string.picker_hue), h / 360f, hueColors()) { set(nh = it * 360f) }
            }
        }
    }
}

@Composable
private fun BarSlider(name: String, t: Float, colors: List<Color>, onChange: (Float) -> Unit) {
    val change by rememberUpdatedState(onChange)
    val shown = Math.round(t.coerceIn(0f, 1f) * 100f).toString() + "%"
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(Dimens.touch)
            .semantics {
                contentDescription = name
                stateDescription = shown
                progressBarRangeInfo = ProgressBarRangeInfo(t.coerceIn(0f, 1f), 0f..1f, BAR_STEPS)
                setProgress { v ->
                    change(v.coerceIn(0f, 1f))
                    true
                }
            }
            .pointerInput(Unit) {
                detectTapGestures { p -> change((p.x / size.width).coerceIn(0f, 1f)) }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { c, _ ->
                    c.consume()
                    change((c.position.x / size.width).coerceIn(0f, 1f))
                }
            },
    ) {
        val bar = Dimens.pad8.toPx()
        val top = (size.height - bar) / 2f
        drawRoundRect(
            Brush.horizontalGradient(colors),
            topLeft = Offset(0f, top),
            size = androidx.compose.ui.geometry.Size(size.width, bar),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(bar / 2f),
        )
        marker(Offset(t.coerceIn(0f, 1f) * size.width, size.height / 2f))
    }
}
