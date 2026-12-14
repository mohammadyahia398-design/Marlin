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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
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
import com.composables.icons.lucide.R as LucideR
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sqrt
import kotlin.math.sin

/** TalkBack steps of 5% on the two bars. */
private const val BAR_STEPS = 19

private val PickerKinds = listOf(R.string.picker_circle, R.string.picker_square, R.string.picker_triangle)

private fun hsvLong(h: Float, s: Float, v: Float): Long =
    android.graphics.Color.HSVToColor(floatArrayOf(h, s, v)).toLong() and 0xFFFFFFFFL

/** The picker's shapes for a canvas [w] wide: the disc or ring, and the triangle or the diamond inside the ring. */
private class PickerGeo(val w: Float, val ring: Float) {
    val c = Offset(w / 2f, w / 2f)
    val rOut = w / 2f
    val rIn = rOut - ring
    private val r = rIn * 0.92f
    /** Side of the square turned 45 degrees inside the ring: its four corners sit [r] from the center. */
    val side = r * sqrt(2f)

    /** A corner of the triangle, [turn] degrees round from the hue's own direction [h]: 0 hue, 120 white, 240 black. */
    fun corner(h: Float, turn: Float): Offset {
        val a = Math.toRadians((h + turn).toDouble())
        return c + Offset(cos(a).toFloat(), sin(a).toFloat()) * r
    }
}

/** The last hexes this picker sent up, so a late echo of one is not taken for an outside change. */
private class PickerSync {
    val recent = ArrayDeque<String>()
}

/** Weights of the hue corner, the white corner and the black corner for a point [p], the triangle turned to hue [h]. */
private fun bary(g: PickerGeo, h: Float, p: Offset): Triple<Float, Float, Float> {
    val top = g.corner(h, 0f)
    val left = g.corner(h, 120f)
    val right = g.corner(h, 240f)
    val den = (left.y - right.y) * (top.x - right.x) + (right.x - left.x) * (top.y - right.y)
    val a = ((left.y - right.y) * (p.x - right.x) + (right.x - left.x) * (p.y - right.y)) / den
    val b = ((right.y - top.y) * (p.x - right.x) + (top.x - right.x) * (p.y - right.y)) / den
    return Triple(a, b, 1f - a - b)
}

/** A canvas point [p] to saturation and brightness on the diamond: the point turned back 45 degrees, kept inside the square. */
private fun diamondAt(g: PickerGeo, p: Offset): Pair<Float, Float> {
    val d = p - g.c
    val k = 0.70710678f
    val x = d.x * k + d.y * k
    val y = -d.x * k + d.y * k
    return Pair(((x + g.side / 2f) / g.side).coerceIn(0f, 1f), (1f - (y + g.side / 2f) / g.side).coerceIn(0f, 1f))
}

/** The canvas point of saturation [s] and brightness [v] on the diamond. */
private fun diamondPoint(g: PickerGeo, s: Float, v: Float): Offset {
    val x = (s - 0.5f) * g.side
    val y = (0.5f - v) * g.side
    val k = 0.70710678f
    return g.c + Offset(x * k - y * k, x * k + y * k)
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
 * a bar), a square turned 45 degrees inside a hue ring (saturation across, brightness up, a bar steps
 * the hue) or a hue ring with a triangle that turns with the hue. The bars have a − and a + button for fine steps.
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
        if (kind != 0 && hypot(p.x - g.c.x, p.y - g.c.y) > g.rIn) 0 else 1

    fun touch(p: Offset, g: PickerGeo, region: Int) {
        when (kind) {
            0 -> {
                val d = p - g.c
                set(nh = hueAt(g, p), ns = (hypot(d.x, d.y) / g.rOut).coerceIn(0f, 1f))
            }
            1 -> if (region == 0) {
                set(nh = hueAt(g, p))
            } else {
                val (ns, nv) = diamondAt(g, p)
                set(ns = ns, nv = nv)
            }
            else -> if (region == 0) {
                set(nh = hueAt(g, p))
            } else {
                var (a, b, c) = bary(g, h, p)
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
                        drawCircle(Brush.sweepGradient(hueColors(), g.c), g.rOut - ring / 2f, g.c, style = Stroke(ring))
                        val half = g.side / 2f
                        val topLeft = Offset(g.c.x - half, g.c.y - half)
                        rotate(45f, g.c) {
                            drawRect(
                                Brush.horizontalGradient(listOf(Palette.white, Color.hsv(h, 1f, 1f)), topLeft.x, topLeft.x + g.side),
                                topLeft,
                                Size(g.side, g.side),
                            )
                            drawRect(
                                Brush.verticalGradient(listOf(Color.Transparent, Palette.black), topLeft.y, topLeft.y + g.side),
                                topLeft,
                                Size(g.side, g.side),
                            )
                        }
                        val rad = Math.toRadians(h.toDouble())
                        marker(g.c + Offset(cos(rad).toFloat(), sin(rad).toFloat()) * (g.rOut - ring / 2f))
                        marker(diamondPoint(g, s, v))
                    }
                    else -> {
                        drawCircle(Brush.sweepGradient(hueColors(), g.c), g.rOut - ring / 2f, g.c, style = Stroke(ring))
                        val tip = g.corner(h, 0f)
                        val white = g.corner(h, 120f)
                        val dark = g.corner(h, 240f)
                        val verts = floatArrayOf(tip.x, tip.y, white.x, white.y, dark.x, dark.y)
                        val cols = intArrayOf(Color.hsv(h, 1f, 1f).toArgb(), Palette.white.toArgb(), Palette.black.toArgb())
                        val paint = android.graphics.Paint().apply { isAntiAlias = true }
                        drawContext.canvas.nativeCanvas.drawVertices(
                            android.graphics.Canvas.VertexMode.TRIANGLES, 6, verts, 0, null, 0, cols, 0, null, 0, 0, paint,
                        )
                        val rad = Math.toRadians(h.toDouble())
                        marker(g.c + Offset(cos(rad).toFloat(), sin(rad).toFloat()) * (g.rOut - ring / 2f))
                        marker(tip * (s * v) + white * ((1f - s) * v) + dark * (1f - v))
                    }
                }
            }
        }
        when (kind) {
            0 -> {
                Text(stringResource(R.string.picker_brightness), fontSize = Dimens.textRead)
                BarSlider(stringResource(R.string.picker_brightness), v, listOf(Palette.black, Color.hsv(h, s, 1f))) { set(nv = it) }
            }
            1, 2 -> {
                Text(stringResource(R.string.picker_hue), fontSize = Dimens.textRead)
                BarSlider(stringResource(R.string.picker_hue), h / 360f, hueColors(), 1f / 360f) { set(nh = it * 360f) }
            }
        }
    }
}

@Composable
private fun BarSlider(name: String, t: Float, colors: List<Color>, step: Float = 0.01f, onChange: (Float) -> Unit) {
    val change by rememberUpdatedState(onChange)
    val shown = Math.round(t.coerceIn(0f, 1f) * 100f).toString() + "%"
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconTap(
            LucideR.drawable.lucide_ic_minus,
            stringResource(R.string.picker_less, name),
            { change((t - step).coerceIn(0f, 1f)) },
            enabled = t > 0f,
        )
        Canvas(
            Modifier
                .weight(1f)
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
                size = Size(size.width, bar),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(bar / 2f),
            )
            marker(Offset(t.coerceIn(0f, 1f) * size.width, size.height / 2f))
        }
        IconTap(
            LucideR.drawable.lucide_ic_plus,
            stringResource(R.string.picker_more, name),
            { change((t + step).coerceIn(0f, 1f)) },
            enabled = t < 1f,
        )
    }
}
