package com.marlin.app

import android.graphics.Bitmap
import androidx.compose.ui.geometry.Offset
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** The picture is shrunk to this many pixels on its long side before tracing. */
private const val TRACE_SIDE = 480

/** More anchors than this means the settings produce too much detail. */
private const val TRACE_MAX_ANCHORS = 30_000

/** A turn sharper than this many degrees stays a corner when the outline is smoothed. */
private const val CORNER_DEGREES = 60f

class TraceOptions(
    /** Pixels darker than this (0 – 255) are traced. */
    val threshold: Int,
    /** How far the outline may drift from the pixel edges, in working pixels. */
    val tolerance: Float,
    /** Areas smaller than this many working pixels are ignored. */
    val minArea: Float,
    /** Smooth curves between points; false keeps straight sides. */
    val smooth: Boolean,
    /** Trace the light pixels instead of the dark ones. */
    val invert: Boolean,
)

private fun pixelIsInk(argb: Int, o: TraceOptions): Boolean {
    val a = argb ushr 24
    if (a < 128) return false
    val r = (argb shr 16) and 0xFF
    val g = (argb shr 8) and 0xFF
    val b = argb and 0xFF
    val lum = (r * 299 + g * 587 + b * 114) / 1000
    return if (o.invert) lum >= o.threshold else lum < o.threshold
}

private fun areaOf(p: List<Offset>): Float {
    var s = 0f
    for (i in p.indices) {
        val a = p[i]
        val b = p[(i + 1) % p.size]
        s += a.x * b.y - b.x * a.y
    }
    return abs(s) / 2f
}

private fun lineDistance(p: Offset, a: Offset, b: Offset): Float = distToSegment(p, a, b)

/** Douglas–Peucker on a closed loop: cut at two far-apart points, then simplify both halves. */
private fun simplifyLoop(p: List<Offset>, tol: Float): List<Offset> {
    val n = p.size
    if (n < 4) return p
    var far = 0
    var best = -1f
    for (i in 1 until n) {
        val d = (p[i] - p[0]).getDistance()
        if (d > best) {
            best = d
            far = i
        }
    }
    val keep = BooleanArray(n)
    keep[0] = true
    keep[far] = true
    val stack = ArrayDeque<IntArray>()
    // Indices are on the doubled list so the second half can wrap around.
    stack.addLast(intArrayOf(0, far))
    stack.addLast(intArrayOf(far, n))
    while (stack.isNotEmpty()) {
        val seg = stack.removeLast()
        val from = seg[0]
        val end = seg[1]
        if (end - from < 2) continue
        val a = p[from % n]
        val b = p[end % n]
        var worst = -1f
        var at = -1
        for (i in from + 1 until end) {
            val d = lineDistance(p[i % n], a, b)
            if (d > worst) {
                worst = d
                at = i
            }
        }
        if (at >= 0 && worst > tol) {
            keep[at % n] = true
            stack.addLast(intArrayOf(from, at))
            stack.addLast(intArrayOf(at, end))
        }
    }
    return p.filterIndexed { i, _ -> keep[i] }
}

/** Anchors for the closed polygon [p]: sharp corners stay sharp, gentle turns become curves. */
private fun loopToContour(p: List<Offset>, smooth: Boolean): Contour {
    val n = p.size
    val cos = kotlin.math.cos(Math.toRadians(CORNER_DEGREES.toDouble())).toFloat()
    val list = p.mapIndexed { i, q ->
        if (!smooth) {
            Anchor.corner(q)
        } else {
            val prev = p[(i - 1 + n) % n]
            val next = p[(i + 1) % n]
            val din = q - prev
            val dout = next - q
            val li = din.getDistance()
            val lo = dout.getDistance()
            if (li < 1e-4f || lo < 1e-4f) {
                Anchor.corner(q)
            } else {
                val dot = (din.x * dout.x + din.y * dout.y) / (li * lo)
                if (dot < cos) {
                    Anchor.corner(q)
                } else {
                    val t = next - prev
                    val lt = t.getDistance()
                    if (lt < 1e-4f) {
                        Anchor.corner(q)
                    } else {
                        val u = t / lt
                        Anchor(q, q - u * (li / 3f), q + u * (lo / 3f), true)
                    }
                }
            }
        }
    }
    return Contour(list, true)
}

/**
 * Traces the dark (or light) areas of [src] into closed outlines in world coordinates.
 * A picture pixel (px, py) lands at (ox + px * k, oy + py * k). Returns null when nothing is found
 * or the settings give too much detail. Slow on big pictures: call off the main thread.
 */
fun traceBitmap(src: Bitmap, o: TraceOptions, ox: Float, oy: Float, k: Float): List<Contour>? {
    val soft = if (src.config == Bitmap.Config.HARDWARE) src.copy(Bitmap.Config.ARGB_8888, false) else src
    if (soft == null || soft.width < 2 || soft.height < 2) return null
    val f = min(1f, TRACE_SIDE.toFloat() / max(soft.width, soft.height))
    val w = max(2, (soft.width * f).roundToInt())
    val h = max(2, (soft.height * f).roundToInt())
    val small = if (w == soft.width && h == soft.height) soft else Bitmap.createScaledBitmap(soft, w, h, true)
    val px = IntArray(w * h)
    small.getPixels(px, 0, w, 0, 0, w, h)
    val ink = BooleanArray(w * h) { pixelIsInk(px[it], o) }

    fun inkAt(x: Int, y: Int): Boolean = x in 0 until w && y in 0 until h && ink[y * w + x]

    // Edges run around each dark pixel with the dark side on the right. Two slots per corner point.
    val stride = w + 1
    val vCount = stride * (h + 1)
    val to = IntArray(vCount * 2) { -1 }
    val used = BooleanArray(vCount * 2)
    fun addEdge(x0: Int, y0: Int, x1: Int, y1: Int) {
        val a = y0 * stride + x0
        val slot = if (to[a * 2] == -1) 0 else 1
        to[a * 2 + slot] = y1 * stride + x1
    }
    for (y in 0 until h) {
        for (x in 0 until w) {
            if (!ink[y * w + x]) continue
            if (!inkAt(x, y - 1)) addEdge(x, y, x + 1, y)
            if (!inkAt(x + 1, y)) addEdge(x + 1, y, x + 1, y + 1)
            if (!inkAt(x, y + 1)) addEdge(x + 1, y + 1, x, y + 1)
            if (!inkAt(x - 1, y)) addEdge(x, y + 1, x, y)
        }
    }

    val unit = k / f
    val out = ArrayList<Contour>()
    var anchors = 0
    for (v0 in 0 until vCount) {
        for (s0 in 0..1) {
            if (to[v0 * 2 + s0] == -1 || used[v0 * 2 + s0]) continue
            val loop = ArrayList<Offset>()
            var v = v0
            var s = s0
            var guard = 0
            while (true) {
                used[v * 2 + s] = true
                loop.add(Offset((v % stride).toFloat(), (v / stride).toFloat()))
                val w2 = to[v * 2 + s]
                if (++guard > vCount * 2) break
                val dx = (w2 % stride) - (v % stride)
                val dy = (w2 / stride) - (v / stride)
                // At a corner point with two ways out, the sharpest right turn is taken.
                var pick = -1
                var bestTurn = Int.MIN_VALUE
                for (c in 0..1) {
                    val t = to[w2 * 2 + c]
                    if (t == -1) continue
                    val ex = (t % stride) - (w2 % stride)
                    val ey = (t / stride) - (w2 / stride)
                    val turn = dx * ey - dy * ex
                    if (turn > bestTurn) {
                        bestTurn = turn
                        pick = c
                    }
                }
                if (pick == -1 || used[w2 * 2 + pick]) break
                v = w2
                s = pick
            }
            if (loop.size < 4) continue
            // Only the real corners are kept before simplifying: straight runs of pixel edges collapse.
            val m = loop.size
            val corners = loop.filterIndexed { i, q ->
                val a = loop[(i - 1 + m) % m]
                val b = loop[(i + 1) % m]
                (q.x - a.x) * (b.y - q.y) - (q.y - a.y) * (b.x - q.x) != 0f
            }
            if (corners.size < 3 || areaOf(corners) < o.minArea) continue
            val simple = simplifyLoop(corners, o.tolerance.coerceIn(0.2f, 10f))
            if (simple.size < 3) continue
            val world = simple.map { Offset(ox + it.x * unit, oy + it.y * unit) }
            anchors += world.size
            if (anchors > TRACE_MAX_ANCHORS) return null
            out.add(loopToContour(world, o.smooth))
        }
    }
    return out.ifEmpty { null }
}
