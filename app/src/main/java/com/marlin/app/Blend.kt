package com.marlin.app

import android.graphics.PathMeasure
import androidx.compose.ui.geometry.Offset
import kotlin.math.roundToInt
import android.graphics.Path as APath

private const val BLEND_RING = 96
const val BLEND_MAX = 50

/** [n] points evenly spaced along the longest outline of [path]; null when it has none. */
private fun ringOf(path: APath, n: Int): List<Offset>? {
    val pm = PathMeasure(path, false)
    var best: List<Offset>? = null
    var bestLen = 0f
    val pos = FloatArray(2)
    do {
        val len = pm.length
        if (len > bestLen) {
            val pts = ArrayList<Offset>(n)
            for (k in 0 until n) {
                pm.getPosTan(len * k / n, pos, null)
                pts.add(Offset(pos[0], pos[1]))
            }
            best = pts
            bestLen = len
        }
    } while (pm.nextContour())
    return best
}

private fun areaSign(p: List<Offset>): Float {
    var s = 0f
    for (i in p.indices) {
        val a = p[i]
        val b = p[(i + 1) % p.size]
        s += a.x * b.y - b.x * a.y
    }
    return s
}

private fun centroid(p: List<Offset>) =
    Offset(p.sumOf { it.x.toDouble() }.toFloat() / p.size, p.sumOf { it.y.toDouble() }.toFloat() / p.size)

private fun colorOf(s: Shape): Long {
    val ap = s.appearance ?: return s.color
    return ap.fills.firstOrNull()?.color ?: ap.borders.firstOrNull()?.color ?: s.color
}

private fun lerpColor(a: Long, b: Long, t: Float): Long {
    fun ch(shift: Int): Long {
        val x = ((a shr shift) and 0xFF).toFloat()
        val y = ((b shr shift) and 0xFF).toFloat()
        return (x + (y - x) * t).roundToInt().toLong().coerceIn(0L, 255L)
    }
    return (ch(24) shl 24) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
}

/**
 * The [steps] shapes between [a] and [b]: outlines are resampled, matched by their best rotation,
 * and mixed point by point; colours mix too. [bend] (percent of the distance) curves the way the
 * centres travel. Null when an outline is missing or the numbers do not fit.
 */
fun blendShapes(a: Shape, b: Shape, steps: Int, bend: Float, newId: () -> Long): List<Shape>? {
    if (steps !in 1..BLEND_MAX) return null
    val ra = ringOf(a.path, BLEND_RING) ?: return null
    var rb = ringOf(b.path, BLEND_RING) ?: return null
    if ((areaSign(ra) < 0f) != (areaSign(rb) < 0f)) rb = rb.reversed()
    val ca = centroid(ra)
    val cb = centroid(rb)
    val la = ra.map { it - ca }
    val lb = rb.map { it - cb }
    // The start point of the second outline that makes the two lie best on each other.
    var shift = 0
    var best = Float.MAX_VALUE
    for (s in 0 until BLEND_RING) {
        var sum = 0f
        for (i in 0 until BLEND_RING) {
            val d = la[i] - lb[(i + s) % BLEND_RING]
            sum += d.x * d.x + d.y * d.y
        }
        if (sum < best) {
            best = sum
            shift = s
        }
    }
    val mid = (ca + cb) / 2f
    val run = cb - ca
    val len = run.getDistance()
    val side = if (len > 0f) Offset(-run.y / len, run.x / len) else Offset.Zero
    val control = mid + side * (len * bend / 100f)
    val colorA = colorOf(a)
    val colorB = colorOf(b)
    val out = ArrayList<Shape>(steps)
    for (k in 1..steps) {
        val t = k / (steps + 1f)
        val u = 1f - t
        val c = ca * (u * u) + control * (2f * u * t) + cb * (t * t)
        val anchors = (0 until BLEND_RING).map { i ->
            val p = la[i] * u + lb[(i + shift) % BLEND_RING] * t
            Anchor.corner(c + p)
        }
        val path = contoursToPath(listOf(Contour(anchors, true)), APath.FillType.WINDING)
        out.add(customShape(newId(), path, PaintStyle.Fill, lerpColor(colorA, colorB, t)))
    }
    return out
}
