package com.marlin.app

import androidx.compose.ui.geometry.Offset

/*
 * Scissors, ported from vectorcraft:
 * - path.split (crates/engine/src/cmd/draw2/cut.rs): nearest segment and t, insert an anchor when
 *   t is mid-segment, then cut there.
 * - SubPath::cut_at (crates/geom/src/path.rs): a closed path opens at the cut; an open path splits
 *   in two, the handle facing the cut retracted on each piece. Ends of an open path don't cut.
 */

/** An open contour cut at inner anchor [k]: both pieces start or end exactly there. */
internal fun cutOpenAt(c: Contour, k: Int): Pair<Contour, Contour>? {
    val n = c.anchors.size
    if (c.closed || k <= 0 || k + 1 >= n) return null
    val a = c.anchors[k]
    val left = c.anchors.subList(0, k) + a.copy(hOut = a.p, smooth = false)
    val right = listOf(a.copy(hIn = a.p, smooth = false)) + c.anchors.subList(k + 1, n)
    return Contour(left, false) to Contour(right, false)
}

/** Distance from [p] to the nearest point of the contour (PathData::nearest). */
internal fun scissorsDistance(c: Contour, p: Offset): Float {
    var best = Float.MAX_VALUE
    for (i in 0 until c.segmentCount) best = minOf(best, c.segment(i).nearest(p).second)
    return best
}

/**
 * The pieces a cut at the point of [c] nearest [p] leaves: one open contour for a closed one,
 * two for an open one. Within [snap] of an anchor the cut goes through that anchor.
 */
internal fun scissorsSplit(c: Contour, p: Offset, snap: Float): List<Contour>? {
    var seg = -1
    var bt = 0f
    var bd = Float.MAX_VALUE
    for (i in 0 until c.segmentCount) {
        val (t, d) = c.segment(i).nearest(p)
        if (d < bd) {
            bd = d
            seg = i
            bt = t
        }
    }
    if (seg < 0) return null
    val n = c.anchors.size
    val first = seg % n
    val second = (seg + 1) % n
    var cur = c
    val k = when {
        (c.anchors[first].p - p).getDistance() <= snap -> first
        (c.anchors[second].p - p).getDistance() <= snap -> second
        bt <= 1e-4f -> first
        bt >= 1f - 1e-4f -> second
        else -> {
            val (ins, idx) = c.inserted(seg, bt)
            cur = ins
            idx
        }
    }
    return if (cur.closed) {
        cutAt(cur, k)?.let { listOf(it) }
    } else {
        cutOpenAt(cur, k)?.let { listOf(it.first, it.second) }
    }
}
