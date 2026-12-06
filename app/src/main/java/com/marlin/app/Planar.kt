package com.marlin.app

import androidx.compose.ui.geometry.Offset
import kotlin.math.abs
import kotlin.math.ceil

/** Plain polygon geometry used by the shape builder. */

fun polyArea(p: List<Offset>): Float {
    if (p.size < 3) return 0f
    val o = p[0]
    var twice = 0f
    for (i in p.indices) {
        val a = p[i] - o
        val b = p[(i + 1) % p.size] - o
        twice += a.x * b.y - b.x * a.y
    }
    return abs(twice) / 2f
}

fun polyLength(p: List<Offset>): Float {
    var sum = 0f
    for (i in p.indices) sum += (p[(i + 1) % p.size] - p[i]).getDistance()
    return sum
}

fun inPoly(p: List<Offset>, q: Offset): Boolean {
    var inside = false
    var j = p.size - 1
    for (i in p.indices) {
        val a = p[i]
        val b = p[j]
        if ((a.y > q.y) != (b.y > q.y) && q.x < (b.x - a.x) * (q.y - a.y) / (b.y - a.y) + a.x) {
            inside = !inside
        }
        j = i
    }
    return inside
}

/** Even-odd test over an outline and its holes. */
fun inRings(rings: List<List<Offset>>, q: Offset): Boolean = rings.count { inPoly(it, q) } % 2 == 1

/** How many other rings surround ring [i]; rings must not cross each other. */
fun ringDepth(rings: List<List<Offset>>, i: Int): Int {
    val r = rings[i]
    // The middle of an edge, so rings that only touch at a corner are judged correctly.
    val probe = (r[0] + r[1 % r.size]) / 2f
    val area = polyArea(r)
    return rings.indices.count { it != i && polyArea(rings[it]) > area && inPoly(rings[it], probe) }
}

/** Splits rings into separate pieces: each list is an outer ring's index followed by its holes. */
fun groupRings(rings: List<List<Offset>>): List<List<Int>> {
    val depth = IntArray(rings.size) { ringDepth(rings, it) }
    val out = ArrayList<List<Int>>()
    for (i in rings.indices) {
        if (depth[i] % 2 != 0) continue
        val holes = rings.indices.filter { h ->
            depth[h] == depth[i] + 1 && inPoly(rings[i], (rings[h][0] + rings[h][1 % rings[h].size]) / 2f)
        }
        out.add(listOf(i) + holes)
    }
    return out
}

/** Too small or too thin to be a real piece. */
fun isCrumb(ring: List<Offset>): Boolean {
    val area = polyArea(ring)
    val length = polyLength(ring)
    return area < 4f || length <= 0f || area / length < 0.4f
}

/** Points along a finger stroke, close enough together that thin pieces are not skipped. */
fun strokeSamples(from: Offset, to: Offset, gap: Float): List<Offset> {
    val n = ceil((to - from).getDistance() / gap.coerceAtLeast(0.01f)).toInt().coerceIn(1, 400)
    return (1..n).map { from + (to - from) * (it.toFloat() / n) }
}
