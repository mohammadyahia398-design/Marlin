package com.marlin.app

import androidx.compose.ui.geometry.Offset
import kotlin.math.abs

private const val SAMPLES = 12

private fun dirOf(v: Offset): Offset? {
    val l = v.getDistance()
    return if (l < 1e-6f) null else v / l
}

private fun firstOf(a: Offset, b: Offset, c: Offset): Offset = listOf(a, b, c).firstOrNull { it.getDistance() > 1e-6f } ?: Offset(1f, 0f)

/** Both handles get one length and opposite directions; null when the point lacks a handle. */
fun Anchor.equalized(): Anchor? {
    if (!hasIn || !hasOut) return null
    val uIn = dirOf(hIn - p) ?: return null
    val uOut = dirOf(hOut - p) ?: return null
    val len = ((hIn - p).getDistance() + (hOut - p).getDistance()) / 2f
    val u = dirOf(uOut - uIn) ?: uOut
    return Anchor(p, p - u * len, p + u * len, true)
}

/** The two handles of one cubic that replaces the [span] segments from anchor [a]; null when they were a straight line. */
private fun Contour.fitAcross(a: Int, span: Int): Pair<Offset, Offset>? {
    val n = anchors.size
    val chain = (0 until span).map { segment(a + it) }
    val start = anchors[a].p
    val end = anchors[(a + span) % n].p
    val chord = end - start
    val len = chord.getDistance()
    if ((0 until span).all { isLine(a + it) }) {
        val straight = len > 1e-6f && (1 until span).all { k ->
            val q = anchors[(a + k) % n].p - start
            abs(q.x * chord.y - q.y * chord.x) / len < 0.5f
        }
        if (straight) return null
    }
    val pts = ArrayList<Offset>()
    for (b in chain) for (i in 0 until SAMPLES) pts.add(b.at(i / SAMPLES.toFloat()))
    pts.add(end)
    val c0 = chain.first()
    val c1 = chain.last()
    val t1 = firstOf(c0.p1 - c0.p0, c0.p2 - c0.p0, c0.p3 - c0.p0)
    val t2 = firstOf(c1.p2 - c1.p3, c1.p1 - c1.p3, c1.p0 - c1.p3)
    val f = fitSingleCubic(pts, t1, t2)
    return f.p1 to f.p2
}

/**
 * Removes the anchors in [gone]; across each gap one cubic is fitted to the old outline, so the shape stays.
 * The ends of an open outline are just dropped. Null when too few anchors would remain.
 */
fun Contour.withoutKeepingShape(gone: Set<Int>): Contour? {
    val n = anchors.size
    val keep = (0 until n).filter { it !in gone }
    if (keep.size < (if (closed) 3 else 2)) return null
    if (keep.size == n) return this
    val result = anchors.toMutableList()
    val last = if (closed) keep.size else keep.size - 1
    for (j in 0 until last) {
        val a = keep[j]
        val b = keep[(j + 1) % keep.size]
        val span = if (b > a) b - a else b + n - a
        if (span < 2) continue
        val fit = fitAcross(a, span) ?: continue
        result[a] = result[a].copy(hOut = fit.first)
        result[b] = result[b].copy(hIn = fit.second)
    }
    return Contour(keep.map { result[it] }, closed)
}
