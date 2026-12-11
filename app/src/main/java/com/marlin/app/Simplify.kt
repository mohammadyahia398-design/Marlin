package com.marlin.app

import androidx.compose.ui.geometry.Offset
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sqrt

private fun dotO(a: Offset, b: Offset) = a.x * b.x + a.y * b.y

private fun unitO(v: Offset): Offset {
    val l = v.getDistance()
    return if (l < 1e-6f) Offset.Zero else v / l
}

private fun chordParams(d: List<Offset>): FloatArray {
    val u = FloatArray(d.size)
    for (i in 1 until d.size) u[i] = u[i - 1] + (d[i] - d[i - 1]).getDistance()
    val total = u[d.size - 1]
    if (total <= 0f) return u
    for (i in 1 until d.size) u[i] /= total
    return u
}

private fun generate(d: List<Offset>, u: FloatArray, t1: Offset, t2: Offset): Bezier {
    val n = d.size
    val first = d[0]
    val last = d[n - 1]
    var c00 = 0f
    var c01 = 0f
    var c11 = 0f
    var x0 = 0f
    var x1 = 0f
    for (i in 0 until n) {
        val t = u[i]
        val m = 1f - t
        val b0 = m * m * m
        val b1 = 3f * t * m * m
        val b2 = 3f * t * t * m
        val b3 = t * t * t
        val a1 = t1 * b1
        val a2 = t2 * b2
        c00 += dotO(a1, a1)
        c01 += dotO(a1, a2)
        c11 += dotO(a2, a2)
        val tmp = d[i] - (first * (b0 + b1) + last * (b2 + b3))
        x0 += dotO(a1, tmp)
        x1 += dotO(a2, tmp)
    }
    val det = c00 * c11 - c01 * c01
    var alpha1 = 0f
    var alpha2 = 0f
    if (abs(det) > 1e-12f) {
        alpha1 = (x0 * c11 - x1 * c01) / det
        alpha2 = (c00 * x1 - c01 * x0) / det
    }
    val seg = (last - first).getDistance()
    val eps = 1e-6f * seg
    if (alpha1 < eps || alpha2 < eps) {
        alpha1 = seg / 3f
        alpha2 = seg / 3f
    }
    return Bezier(first, first + t1 * alpha1, last + t2 * alpha2, last)
}

private fun maxError(d: List<Offset>, b: Bezier, u: FloatArray): Pair<Float, Int> {
    var worst = 0f
    var split = d.size / 2
    for (i in 1 until d.size - 1) {
        val dist = (b.at(u[i]) - d[i]).getDistanceSquared()
        if (dist >= worst) {
            worst = dist
            split = i
        }
    }
    return sqrt(worst) to split
}

private fun reparam(d: List<Offset>, u: FloatArray, b: Bezier): FloatArray = FloatArray(d.size) { i ->
    val t = u[i]
    val m = 1f - t
    val q = b.at(t)
    val q1 = (b.p1 - b.p0) * (3f * m * m) + (b.p2 - b.p1) * (6f * m * t) + (b.p3 - b.p2) * (3f * t * t)
    val q2 = (b.p2 - b.p1 * 2f + b.p0) * (6f * m) + (b.p3 - b.p2 * 2f + b.p1) * (6f * t)
    val num = dotO(q - d[i], q1)
    val den = dotO(q1, q1) + dotO(q - d[i], q2)
    if (abs(den) < 1e-9f) t else (t - num / den).coerceIn(0f, 1f)
}

/** Schneider's curve fitting: cubics through [d] within [err], with end tangents t1 and t2 (pointing inward). */
private fun fitCurve(d: List<Offset>, err: Float, t1: Offset, t2: Offset, out: MutableList<Bezier>, depth: Int = 0) {
    if (d.size == 2) {
        val dist = (d[1] - d[0]).getDistance() / 3f
        out.add(Bezier(d[0], d[0] + t1 * dist, d[1] + t2 * dist, d[1]))
        return
    }
    var u = chordParams(d)
    var bez = generate(d, u, t1, t2)
    var (e, split) = maxError(d, bez, u)
    if (e < err || depth > 30) {
        out.add(bez)
        return
    }
    if (e < err * 4f) {
        repeat(4) {
            u = reparam(d, u, bez)
            bez = generate(d, u, t1, t2)
            val r = maxError(d, bez, u)
            e = r.first
            split = r.second
            if (e < err) {
                out.add(bez)
                return
            }
        }
    }
    val center = unitO(d[split - 1] - d[split + 1])
    fitCurve(d.subList(0, split + 1), err, t1, center, out, depth + 1)
    fitCurve(d.subList(split, d.size), err, center * -1f, t2, out, depth + 1)
}

private fun runPoints(c: Contour, segs: List<Int>): List<Offset> {
    val pts = ArrayList<Offset>()
    for (s in segs) {
        val b = c.segment(s)
        val approx = (b.p1 - b.p0).getDistance() + (b.p2 - b.p1).getDistance() + (b.p3 - b.p2).getDistance()
        val steps = (approx / 4f).toInt().coerceIn(6, 48)
        for (k in 0 until steps) pts.add(b.at(k / steps.toFloat()))
    }
    pts.add(c.segment(segs.last()).p3)
    return pts
}

private fun piecesToContour(pieces: List<Bezier>, closed: Boolean): Contour {
    val n = pieces.size
    val list = ArrayList<Anchor>()
    for (j in 0 until n) {
        val p = pieces[j].p0
        val hIn = if (j == 0 && !closed) p else pieces[(j - 1 + n) % n].p2
        list.add(Anchor(p, hIn, pieces[j].p1))
    }
    if (!closed) {
        val last = pieces[n - 1]
        list.add(Anchor(last.p3, last.p2, last.p3))
    }
    return Contour(markSmooth(list), closed)
}

private fun simplifyContour(c: Contour, tol: Float): Contour {
    val n = c.anchors.size
    val segCount = c.segmentCount
    if (n < 3 || segCount < 2) return c
    val breaks = (0 until n).filter { i ->
        !c.anchors[i].smooth || (!c.closed && (i == 0 || i == n - 1))
    }
    val runs = ArrayList<List<Int>>()
    if (breaks.isEmpty()) {
        runs.add((0 until segCount).toList())
    } else {
        for (k in breaks.indices) {
            val from = breaks[k]
            val to = if (k + 1 < breaks.size) breaks[k + 1] else if (c.closed) breaks[0] + n else continue
            val len = to - from
            if (len > 0) runs.add((0 until len).map { (from + it) % n })
        }
    }
    val pieces = ArrayList<Bezier>()
    for (run in runs) {
        val curved = run.any { !c.isLine(it) }
        if (run.size == 1 || !curved) {
            run.forEach { pieces.add(c.segment(it)) }
            continue
        }
        val pts = runPoints(c, run)
        val closedLoop = breaks.isEmpty()
        val t1: Offset
        val t2: Offset
        if (closedLoop) {
            val dir = unitO(pts[1] - pts[pts.size - 2])
            t1 = dir
            t2 = dir * -1f
        } else {
            val k = min(3, pts.size - 1)
            t1 = unitO(pts[k] - pts[0])
            t2 = unitO(pts[pts.size - 1 - k] - pts[pts.size - 1])
        }
        fitCurve(pts, tol, t1, t2, pieces)
    }
    if (pieces.isEmpty()) return c
    return piecesToContour(pieces, c.closed)
}

/** Fewer anchors for the same outline: runs between corners are refitted within [tol]. */
fun simplifyContours(cs: List<Contour>, tol: Float): List<Contour> = cs.map { simplifyContour(it, tol) }

/** A finger stroke fitted with smooth cubics within [tol]; null when it is too short. */
fun fitStroke(points: List<Offset>, tol: Float): Contour? {
    val d = ArrayList<Offset>()
    for (p in points) if (d.isEmpty() || (p - d.last()).getDistance() > 0.5f) d.add(p)
    if (d.size < 2) return null
    val k = min(3, d.size - 1)
    val t1 = unitO(d[k] - d[0])
    val t2 = unitO(d[d.size - 1 - k] - d[d.size - 1])
    val pieces = ArrayList<Bezier>()
    fitCurve(d, tol, t1, t2, pieces)
    if (pieces.isEmpty()) return null
    return piecesToContour(pieces, false)
}

/** One cubic across [d] (a stretch of outline sampled in order) with end tangents t1 and t2 pointing inward. */
fun fitSingleCubic(d: List<Offset>, t1: Offset, t2: Offset): Bezier {
    val a = unitO(t1)
    val b = unitO(t2)
    var u = chordParams(d)
    var best = generate(d, u, a, b)
    repeat(3) {
        u = reparam(d, u, best)
        best = generate(d, u, a, b)
    }
    return best
}
