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

/** TalkBack steps of 5% on the bars. */
private const val BAR_STEPS = 19

private val PickerKinds = listOf(R.string.picker_circle, R.string.picker_square, R.string.picker_triangle, R.string.picker_board)

private fun hsvLong(h: Float, s: Float, v: Float): Long =
    android.graphics.Color.HSVToColor(floatArrayOf(h, s, v)).toLong() and 0xFFFFFFFFL

/** The picker's shapes for a canvas [w] wide: the hue ring, and the disc, diamond or triangle inside it. */
private class PickerGeo(val w: Float, val ring: Float) {
    val c = Offset(w / 2f, w / 2f)
    val rOut = w / 2f
    val rIn = rOut - ring
    private val r = rIn * 0.92f
    /** Side of the square turned 45 degrees inside the ring: its four corners sit [r] from the center. */
    val side = r * sqrt(2f)
    /** Radius of the saturation and brightness disc inside the ring. */
    val disc = r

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

/**
 * A point [p] to saturation and brightness on the disc. The disc is a square bent round (elliptical grid
 * mapping), so every pair has its own place: white up left, the hue up right, black along the bottom.
 */
private fun discAt(g: PickerGeo, p: Offset): Pair<Float, Float> {
    var u = (p.x - g.c.x) / g.disc
    var v = (p.y - g.c.y) / g.disc
    val d = hypot(u, v)
    if (d > 1f) {
        u /= d
        v /= d
    }
    val k = 2f * sqrt(2f)
    fun root(a: Float) = sqrt(max(a, 0f))
    val x = (root(2f + u * u - v * v + k * u) - root(2f + u * u - v * v - k * u)) / 2f
    val y = (root(2f - u * u + v * v + k * v) - root(2f - u * u + v * v - k * v)) / 2f
    return Pair(((x + 1f) / 2f).coerceIn(0f, 1f), ((1f - y) / 2f).coerceIn(0f, 1f))
}

/** The canvas point of saturation [s] and brightness [v] on the disc. */
private fun discPoint(g: PickerGeo, s: Float, v: Float): Offset {
    val x = 2f * s - 1f
    val y = 1f - 2f * v
    return g.c + Offset(x * sqrt(1f - y * y / 2f), y * sqrt(1f - x * x / 2f)) * g.disc
}

/** Cells along each side of the mesh that paints the disc. */
private const val DISC_CELLS = 32

/** Paints the disc for hue [h] as a bent mesh, so each place shows the very color a touch there picks. */
private fun DrawScope.disc(g: PickerGeo, h: Float) {
    val n = DISC_CELLS + 1
    val verts = FloatArray(n * n * 2)
    val cols = IntArray(n * n * 2)
    for (row in 0 until n) for (col in 0 until n) {
        val s = col / DISC_CELLS.toFloat()
        val v = 1f - row / DISC_CELLS.toFloat()
        val i = row * n + col
        val at = discPoint(g, s, v)
        verts[i * 2] = at.x
        verts[i * 2 + 1] = at.y
        cols[i] = hsvLong(h, s, v).toInt() or (0xFF shl 24)
    }
    val index = ShortArray(DISC_CELLS * DISC_CELLS * 6)
    var k = 0
    for (row in 0 until DISC_CELLS) for (col in 0 until DISC_CELLS) {
        val a = row * n + col
        for (j in intArrayOf(a, a + 1, a + n, a + 1, a + n + 1, a + n)) index[k++] = j.toShort()
    }
    val paint = android.graphics.Paint().apply { isAntiAlias = true }
    drawContext.canvas.nativeCanvas.drawVertices(
        android.graphics.Canvas.VertexMode.TRIANGLES, verts.size, verts, 0, null, 0, cols, 0, index, 0, index.size, paint,
    )
    // The mesh edge is not smoothed by the system; a thin dark rim hides the steps.
    drawCircle(Palette.black.copy(alpha = 0.55f), g.disc, g.c, style = Stroke(Dimens.hairline.toPx()))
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
 * Picks a color by touch inside a hue ring, in one of three shapes: a disc or a square turned 45 degrees
 * (saturation across, brightness up) or a triangle that turns with the hue. The bars step the hue, and for
 * the disc also saturation and brightness; each has a − and a + button for fine steps.
 * A fourth shape is a plain board. [hex] is the color now; [onPick] gets each new "#RRGGBB".
 * With [alpha] set (0 clear to 1 solid) an opacity bar follows and [onAlpha] gets its changes.
 */
@Composable
fun ColorPicker(
    hex: String,
    onPick: (String) -> Unit,
    modifier: Modifier = Modifier,
    alpha: Float? = null,
    onAlpha: (Float) -> Unit = {},
    /** A panel tab shows one shape only (0 disc, 3 board): the kind chips are hidden. */
    fixedKind: Int? = null,
) {
    var chosen by remember { mutableIntStateOf(0) }
    val kind = fixedKind ?: chosen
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
        if (hypot(p.x - g.c.x, p.y - g.c.y) > g.rIn) 0 else 1

    fun touch(p: Offset, g: PickerGeo, region: Int) {
        when (kind) {
            0 -> if (region == 0) {
                set(nh = hueAt(g, p))
            } else {
                val (ns, nv) = discAt(g, p)
                set(ns = ns, nv = nv)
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
            (if (fixedKind == null) PickerKinds else emptyList()).forEachIndexed { i, label ->
                val on = kind == i
                Box(
                    Modifier
                        .weight(1f)
                        .height(Dimens.touch)
                        .clip(RoundedCornerShape(Dimens.radius))
                        .background(if (on) Soft.accent else Brush.linearGradient(listOf(Soft.tintNow, Soft.tintNow)))
                        .clickable(role = Role.Tab) { chosen = i }
                        .semantics { selected = on },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(stringResource(label), fontSize = Dimens.textBody, color = if (on) Palette.white else Soft.inkNow)
                }
            }
        }
        Box(Modifier.fillMaxWidth().padding(vertical = Dimens.pad8), contentAlignment = Alignment.Center) {
            if (kind == 3) {
                Board(h, s, v, areaName, hex) { ns, nv -> set(ns = ns, nv = nv) }
            } else Canvas(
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
                        drawCircle(Brush.sweepGradient(hueColors(), g.c), g.rOut - ring / 2f, g.c, style = Stroke(ring))
                        disc(g, h)
                        val rad = Math.toRadians(h.toDouble())
                        marker(g.c + Offset(cos(rad).toFloat(), sin(rad).toFloat()) * (g.rOut - ring / 2f))
                        marker(discPoint(g, s, v))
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
        BarSlider(stringResource(R.string.picker_hue), h / 360f, hueColors(), 1f / 360f, degrees = true) { set(nh = it * 360f) }
        if (kind == 0 || fixedKind == 3) {
            BarSlider(stringResource(R.string.picker_saturation), s, listOf(Palette.white, Color.hsv(h, 1f, 1f))) { set(ns = it) }
            BarSlider(stringResource(R.string.picker_brightness), v, listOf(Palette.black, Color.hsv(h, s, 1f))) { set(nv = it) }
        }
        if (alpha != null) {
            val solid = Color.hsv(h, s, v)
            BarSlider(stringResource(R.string.picker_opacity), alpha, listOf(solid.copy(alpha = 0f), solid), checked = true, onChange = onAlpha)
        }
    }
}

/** The plain board: saturation across, brightness up. */
@Composable
private fun Board(h: Float, s: Float, v: Float, name: String, hex: String, onPick: (Float, Float) -> Unit) {
    val pick by rememberUpdatedState(onPick)
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(Dimens.pickerSize * 0.66f)
            .semantics {
                contentDescription = name
                stateDescription = hex
            }
            .pointerInput(Unit) {
                detectTapGestures { p -> pick((p.x / size.width).coerceIn(0f, 1f), (1f - p.y / size.height).coerceIn(0f, 1f)) }
            }
            .pointerInput(Unit) {
                detectDragGestures { c, _ ->
                    c.consume()
                    pick((c.position.x / size.width).coerceIn(0f, 1f), (1f - c.position.y / size.height).coerceIn(0f, 1f))
                }
            },
    ) {
        val corner = androidx.compose.ui.geometry.CornerRadius(Dimens.pad8.toPx())
        drawRoundRect(Brush.horizontalGradient(listOf(Palette.white, Color.hsv(h, 1f, 1f))), cornerRadius = corner)
        drawRoundRect(Brush.verticalGradient(listOf(Color.Transparent, Palette.black)), cornerRadius = corner)
        marker(Offset(s * size.width, (1f - v) * size.height))
    }
}

/** Grey and white squares under a see-through color. */
fun DrawScope.checker(top: Float, height: Float) {
    val cell = Dimens.pad4.toPx()
    drawRect(Palette.white, Offset(0f, top), Size(size.width, height))
    var row = 0
    while (row * cell < height) {
        var x = (row % 2) * cell
        while (x < size.width) {
            drawRect(Palette.gray400, Offset(x, top + row * cell), Size(minOf(cell, size.width - x), minOf(cell, height - row * cell)))
            x += 2f * cell
        }
        row++
    }
}

@Composable
private fun BarSlider(
    name: String,
    t: Float,
    colors: List<Color>,
    step: Float = 0.01f,
    degrees: Boolean = false,
    checked: Boolean = false,
    onChange: (Float) -> Unit,
) {
    val change by rememberUpdatedState(onChange)
    val shown = if (degrees) Math.round(t.coerceIn(0f, 1f) * 360f).toString() + "°" else Math.round(t.coerceIn(0f, 1f) * 100f).toString() + "%"
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(name, fontSize = Dimens.textRead)
        Text(shown, fontSize = Dimens.textRead)
    }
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
            if (checked) checker(top, bar)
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
