package com.marlin.app

import androidx.compose.ui.geometry.Offset
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/*
 * Dot-grid drawing. A segment's "bulge" is tan(sweep / 4), as in DXF:
 * 0 is straight, tan(22.5°) a quarter circle, 1 a half circle; the sign picks the side.
 */

val QUARTER_BULGE: Float = tan(PI / 8).toFloat()

/** The grid dot nearest to [p], kept on the artboard. */
fun gridDot(p: Offset, step: Float): Offset {
    val last = (ARTBOARD / step).toInt()
    fun one(v: Float): Float = (v / step).roundToInt().coerceIn(0, last) * step
    return Offset(one(p.x), one(p.y))
}

/** Unit normal of the chord a-b; positive bulges lean this way. */
private fun normalOf(a: Offset, b: Offset): Offset {
    val d = b - a
    val l = d.getDistance()
    return if (l < 1e-6f) Offset.Zero else Offset(-d.y / l, d.x / l)
}

/** Bulge of an arc whose middle is level with [finger], snapping to straight, quarter and half. */
fun bulgeToward(a: Offset, b: Offset, finger: Offset): Float {
    val chord = (b - a).getDistance()
    if (chord < 1e-6f) return 0f
    val n = normalOf(a, b)
    val d = finger - (a + b) / 2f
    val raw = ((d.x * n.x + d.y * n.y) / (chord / 2f)).coerceIn(-1f, 1f)
    val size = abs(raw)
    val snapped = when {
        size < 0.12f -> 0f
        abs(size - QUARTER_BULGE) < 0.1f -> QUARTER_BULGE
        size > 0.85f -> 1f
        else -> size
    }
    return if (raw < 0f) -snapped else snapped
}

/** Cubic pieces (control, control, end) that draw the arc from [a] to [b]. */
private fun arcPieces(a: Offset, b: Offset, bulge: Float): List<Triple<Offset, Offset, Offset>> {
    val chord = (b - a).getDistance()
    val n = normalOf(a, b)
    val mid = (a + b) / 2f
    val top = mid + n * (bulge * chord / 2f)
    val r = chord * (1f + bulge * bulge) / (4f * abs(bulge))
    val center = top - n * (if (bulge > 0f) r else -r)
    fun angle(p: Offset) = atan2((p.y - center.y).toDouble(), (p.x - center.x).toDouble())
    var half = angle(top) - angle(a)
    while (half > PI) half -= 2 * PI
    while (half <= -PI) half += 2 * PI
    val sweep = 4.0 * atan(abs(bulge).toDouble()) * (if (half < 0) -1.0 else 1.0)
    val count = ceil(abs(sweep) / (PI / 2) - 1e-6).toInt().coerceAtLeast(1)
    val step = sweep / count
    val k = (4.0 / 3.0 * tan(step / 4.0)).toFloat()
    val radius = sqrt((a - center).getDistanceSquared())
    val start = angle(a)
    return (0 until count).map { i ->
        val t0 = start + step * i
        val t1 = start + step * (i + 1)
        val p0 = center + Offset(cos(t0).toFloat(), sin(t0).toFloat()) * radius
        val p1 = if (i == count - 1) b else center + Offset(cos(t1).toFloat(), sin(t1).toFloat()) * radius
        val c1 = p0 + Offset(-sin(t0).toFloat(), cos(t0).toFloat()) * (radius * k)
        val c2 = p1 - Offset(-sin(t1).toFloat(), cos(t1).toFloat()) * (radius * k)
        Triple(c1, c2, p1)
    }
}

/** bulges[i] belongs to the segment from points[i]; the closing segment uses [closing]. */
fun boardContour(points: List<Offset>, bulges: List<Float>, closed: Boolean, closing: Float): Contour {
    val list = ArrayList<Anchor>()
    if (points.isEmpty()) return Contour(list, closed)
    list.add(Anchor.corner(points[0]))
    val segments = if (closed) points.size else points.size - 1
    for (i in 0 until segments) {
        val a = points[i]
        val b = points[(i + 1) % points.size]
        val bulge = if (i == points.size - 1) closing else bulges.getOrElse(i) { 0f }
        if (abs(bulge) < 1e-4f) {
            list.add(Anchor.corner(b))
        } else {
            for ((c1, c2, end) in arcPieces(a, b, bulge)) {
                list[list.size - 1] = list.last().copy(hOut = c1)
                list.add(Anchor(end, c2, end))
            }
        }
    }
    if (closed && list.size > 1) {
        // The last anchor repeats the first one: keep only its incoming handle.
        val last = list.removeAt(list.size - 1)
        list[0] = list[0].copy(hIn = last.hIn)
    }
    return Contour(markSmooth(list), closed)
}
