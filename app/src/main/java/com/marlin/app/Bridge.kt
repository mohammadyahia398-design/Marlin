package com.marlin.app

import android.graphics.Path as APath
import androidx.compose.ui.geometry.Offset
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

private fun cross2(a: Offset, b: Offset) = a.x * b.y - a.y * b.x

private fun dot2(a: Offset, b: Offset) = a.x * b.x + a.y * b.y

private fun unitOf(v: Offset): Offset {
    val d = v.getDistance()
    return if (d < 1e-6f) Offset.Zero else v / d
}

/**
 * Where the line p→q meets the line r→s: the pair (t, u) with p + t(q - p) = r + u(s - r).
 * Null when they are parallel. Values outside 0..1 lie beyond the segment.
 */
fun segCross(p: Offset, q: Offset, r: Offset, s: Offset): Pair<Float, Float>? {
    val d1 = q - p
    val d2 = s - r
    val den = cross2(d1, d2)
    if (abs(den) < 1e-6f) return null
    val w = r - p
    return Pair(cross2(w, d2) / den, cross2(w, d1) / den)
}

/**
 * A smooth curve joining the nearest ends of two lines. It leaves the first line along its own
 * direction and arrives along the second, so the join has no corner. [tension] is the length of the
 * handles as a fraction of the gap. Null when the two ends already touch.
 */
fun bridgeCurve(a0: Offset, a1: Offset, b0: Offset, b1: Offset, tension: Float): APath? {
    var ea = a0
    var oa = a1
    var eb = b0
    var ob = b1
    var best = Float.MAX_VALUE
    for (x in 0..1) {
        for (y in 0..1) {
            val pa = if (x == 0) a0 else a1
            val pb = if (y == 0) b0 else b1
            val d = (pb - pa).getDistance()
            if (d < best) {
                best = d
                ea = pa
                oa = if (x == 0) a1 else a0
                eb = pb
                ob = if (y == 0) b1 else b0
            }
        }
    }
    if (best < 1f) return null
    val da = unitOf(ea - oa)
    val db = unitOf(eb - ob)
    val k = best * tension
    val path = APath()
    path.moveTo(ea.x, ea.y)
    val c1 = ea + da * k
    val c2 = eb + db * k
    path.cubicTo(c1.x, c1.y, c2.x, c2.y, eb.x, eb.y)
    return path
}

/**
 * Cuts every segment where the others cross it. The short pieces at its two ends (under [minLen])
 * are dropped; pieces between two crossings stay. An entry is null when its segment is untouched.
 */
fun trimPieces(lines: List<Pair<Offset, Offset>>, minLen: Float): List<List<Pair<Offset, Offset>>?> {
    val out = ArrayList<List<Pair<Offset, Offset>>?>()
    for (i in lines.indices) {
        val p = lines[i].first
        val q = lines[i].second
        val ts = ArrayList<Float>()
        for (j in lines.indices) {
            if (j == i) continue
            val hit = segCross(p, q, lines[j].first, lines[j].second) ?: continue
            if (hit.first > 1e-3f && hit.first < 1f - 1e-3f && hit.second >= -1e-3f && hit.second <= 1f + 1e-3f) {
                ts.add(hit.first)
            }
        }
        if (ts.isEmpty()) {
            out.add(null)
            continue
        }
        ts.sort()
        val cuts = ArrayList<Float>()
        cuts.add(0f)
        for (t in ts) if (t - cuts.last() > 1e-3f) cuts.add(t)
        if (1f - cuts.last() > 1e-3f) cuts.add(1f)
        val len = (q - p).getDistance()
        val pieces = ArrayList<Pair<Offset, Offset>>()
        for (k in 0 until cuts.size - 1) {
            pieces.add(Pair(p + (q - p) * cuts[k], p + (q - p) * cuts[k + 1]))
        }
        if (pieces.size > 1 && len * (cuts[1] - cuts[0]) < minLen) pieces.removeAt(0)
        if (pieces.size > 1) {
            val n = cuts.size
            if (len * (cuts[n - 1] - cuts[n - 2]) < minLen) pieces.removeAt(pieces.size - 1)
        }
        out.add(pieces)
    }
    return out
}

/**
 * The segment p→q lengthened so one end reaches [at], a point on its own line. Null when [at]
 * lies inside the segment (that would be a cut, not an extension).
 */
fun extendTo(p: Offset, q: Offset, at: Offset): Pair<Offset, Offset>? {
    val d = q - p
    val len2 = dot2(d, d)
    if (len2 < 1e-6f) return null
    val t = dot2(at - p, d) / len2
    return when {
        t > 1f -> Pair(p, at)
        t < 0f -> Pair(at, q)
        else -> null
    }
}

/** The distance from [from] along the unit vector [dir] to the nearest segment or circle, or null. */
fun rayHit(from: Offset, dir: Offset, segs: List<Pair<Offset, Offset>>, discs: List<Disc>): Float? {
    val hits = ArrayList<Float>()
    for ((r, s) in segs) {
        val hit = segCross(from, from + dir, r, s) ?: continue
        if (hit.second >= 0f && hit.second <= 1f) if (hit.first > 1e-3f) hits.add(hit.first)
    }
    for (c in discs) {
        val f = from - c.c
        val b = dot2(f, dir)
        val cc = dot2(f, f) - c.r * c.r
        val disc = b * b - cc
        if (disc < 0f) continue
        val root = sqrt(disc)
        val near = -b - root
        val tt = if (near > 1e-3f) near else -b + root
        if (tt > 1e-3f) hits.add(tt)
    }
    return hits.minOrNull()
}

/** The stretches of a line of length [total] that are dashes: [dash] long, then [gap], shifted by [start]. */
fun dashRuns(total: Float, dash: Float, gap: Float, start: Float): List<Pair<Float, Float>> {
    val period = dash + gap
    val out = ArrayList<Pair<Float, Float>>()
    var pos = -(((start % period) + period) % period)
    while (pos < total) {
        val a = max(pos, 0f)
        val b = min(pos + dash, total)
        if (b - a > 0.01f) out.add(Pair(a, b))
        pos += period
    }
    return out
}
