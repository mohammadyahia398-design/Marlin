package com.marlin.app

import android.graphics.RectF
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** A Spacing Guides mark: a gap along an axis (x = a horizontal gap) from [u0] to [u1], drawn at [c] across it. */
data class GapMark(val x: Boolean, val u0: Float, val u1: Float, val c: Float)

/** [shift] along the axis that leaves the box evenly spaced, and the equal gaps to mark. */
class Spacing(val shift: Float, val marks: List<GapMark>)

private class SpaceCell(val b: RectF, val a0: Float, val a1: Float)

private fun spanOf(r: RectF, x: Boolean): Pair<Float, Float> = if (x) r.left to r.right else r.top to r.bottom

/**
 * Spacing Guides (ported from vectorcraft `Targets::even_spacing`): along the x axis (or y), the shift
 * within [tol] that leaves [r] as far from its neighbour as two other boxes of its row are apart,
 * or as far from both neighbours.
 */
fun evenSpacing(r: RectF, boxes: List<RectF>, x: Boolean, tol: Float): Spacing? {
    val (r0, r1) = spanOf(r, x)
    val len = r1 - r0
    val (c0, c1) = spanOf(r, !x)
    val row = boxes
        .map { SpaceCell(it, spanOf(it, x).first, spanOf(it, x).second) }
        .filter {
            val (k0, k1) = spanOf(it.b, !x)
            k0 < c1 && k1 > c0 && (it.a1 <= r0 + tol || it.a0 >= r1 - tol)
        }
        .sortedBy { it.a0 }
    fun mid(a: RectF, b: RectF): Float {
        val sa = spanOf(a, !x)
        val sb = spanOf(b, !x)
        return (max(sa.first, sb.first) + min(sa.second, sb.second)) / 2f
    }
    val pairs = ArrayList<Pair<Float, GapMark>>()
    for (p in row) {
        val next = row.indexOfFirst { it.a0 >= p.a1 }
        if (next < 0) continue
        val q = row[next]
        val straddles = p.a1 <= r0 + tol && q.a0 >= r1 - tol
        if (q.a0 > p.a1 && !straddles) pairs.add((q.a0 - p.a1) to GapMark(x, p.a1, q.a0, mid(p.b, q.b)))
    }
    val before = row.filter { it.a1 <= r0 + tol }.maxByOrNull { it.a1 }
    val after = row.filter { it.a0 >= r1 - tol }.minByOrNull { it.a0 }
    val starts = ArrayList<Pair<Float, Float?>>()
    if (before != null && after != null && after.a0 - before.a1 > len) {
        starts.add(((before.a1 + after.a0 - len) / 2f) to null)
    }
    for ((g, _) in pairs) {
        if (before != null) starts.add((before.a1 + g) to g)
        if (after != null) starts.add((after.a0 - g - len) to g)
    }
    val best = starts.filter { abs(it.first - r0) <= tol }.minByOrNull { abs(it.first - r0) } ?: return null
    val start = best.first
    val repeats = best.second
    val end = start + len
    val at = RectF(r)
    if (x) at.offset(start - r0, 0f) else at.offset(0f, start - r0)
    val eps = 0.001f
    val gaps = ArrayList<GapMark>()
    if (before != null && (repeats == null || abs(start - before.a1 - repeats) <= eps)) {
        gaps.add(GapMark(x, before.a1, start, mid(before.b, at)))
    }
    if (after != null && (repeats == null || abs(after.a0 - end - repeats) <= eps)) {
        gaps.add(GapMark(x, end, after.a0, mid(after.b, at)))
    }
    if (repeats != null) {
        pairs.filter { abs(it.first - repeats) <= eps }.forEach { gaps.add(it.second) }
    }
    return Spacing(start - r0, gaps)
}
