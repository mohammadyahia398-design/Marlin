package com.marlin.app

import androidx.compose.ui.geometry.Offset
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** What a snapped point is, so the mark on the canvas can tell them apart. */
enum class SnapKind { Point, Cross, Tangent, Middle, Edge }

private const val SNAP_NEAR_MAX = 24
private const val SNAP_EPS = 0.001f

private class SnapSeg(val a: Offset, val b: Offset)

private fun snapSegments(s: Shape): List<SnapSeg> = when (s.kind) {
    ShapeKind.Line -> listOf(SnapSeg(s.a, s.b))
    ShapeKind.Square -> {
        val r = s.box
        val tl = Offset(r.left, r.top)
        val tr = Offset(r.right, r.top)
        val br = Offset(r.right, r.bottom)
        val bl = Offset(r.left, r.bottom)
        listOf(SnapSeg(tl, tr), SnapSeg(tr, br), SnapSeg(br, bl), SnapSeg(bl, tl))
    }
    else -> emptyList()
}

private fun circleCircle(c1: Offset, r1: Float, c2: Offset, r2: Float): List<Offset> {
    val d = (c2 - c1).getDistance()
    if (d < SNAP_EPS || d > r1 + r2 || d < abs(r1 - r2)) return emptyList()
    val along = (r1 * r1 - r2 * r2 + d * d) / (2f * d)
    val h2 = r1 * r1 - along * along
    val h = if (h2 > 0f) sqrt(h2) else 0f
    val u = (c2 - c1) / d
    val mid = c1 + u * along
    val n = Offset(-u.y, u.x)
    return if (h < SNAP_EPS) listOf(mid) else listOf(mid + n * h, mid - n * h)
}

private fun circleSegment(c: Offset, r: Float, s: SnapSeg): List<Offset> {
    val d = s.b - s.a
    val f = s.a - c
    val qa = d.x * d.x + d.y * d.y
    if (qa < SNAP_EPS) return emptyList()
    val qb = 2f * (f.x * d.x + f.y * d.y)
    val qc = f.x * f.x + f.y * f.y - r * r
    val disc = qb * qb - 4f * qa * qc
    if (disc < 0f) return emptyList()
    val root = sqrt(disc)
    val out = ArrayList<Offset>()
    for (t in floatArrayOf((-qb - root) / (2f * qa), (-qb + root) / (2f * qa))) {
        if (t >= -0.001f && t <= 1.001f) out.add(s.a + d * t)
    }
    return out
}

private fun segmentSegment(s: SnapSeg, u: SnapSeg): Offset? {
    val d1 = s.b - s.a
    val d2 = u.b - u.a
    val den = d1.x * d2.y - d1.y * d2.x
    if (abs(den) < SNAP_EPS) return null
    val w = u.a - s.a
    val t = (w.x * d2.y - w.y * d2.x) / den
    val k = (w.x * d1.y - w.y * d1.x) / den
    if (t < -0.001f || t > 1.001f || k < -0.001f || k > 1.001f) return null
    return s.a + d1 * t
}

private fun crossings(a: Shape, b: Shape): List<Offset> {
    val ca = a.kind == ShapeKind.Circle
    val cb = b.kind == ShapeKind.Circle
    if (ca && cb) return circleCircle(a.a, a.radius, b.a, b.radius)
    if (ca) return snapSegments(b).flatMap { circleSegment(a.a, a.radius, it) }
    if (cb) return snapSegments(a).flatMap { circleSegment(b.a, b.radius, it) }
    val out = ArrayList<Offset>()
    for (s in snapSegments(a)) for (u in snapSegments(b)) segmentSegment(s, u)?.let { out.add(it) }
    return out
}

private fun nearestWithin(p: Offset, pts: List<Offset>, tol: Float): Offset? {
    val q = pts.minByOrNull { (it - p).getDistance() } ?: return null
    return if ((q - p).getDistance() <= tol) q else null
}

/**
 * Smart snap: where two shapes cross, where a circle touches another along their centers,
 * where a line drawn from [lineFrom] would touch a circle, and the middle of a square's sides.
 * Only shapes whose box is near [p] are tried, and the first kind that hits wins.
 */
fun smartSnap(p: Offset, others: List<Shape>, tol: Float, lineFrom: Offset?): Snap? {
    val near = others.filter {
        val r = it.box
        p.x >= r.left - tol && p.x <= r.right + tol && p.y >= r.top - tol && p.y <= r.bottom + tol
    }.take(SNAP_NEAR_MAX)
    if (near.isEmpty()) return null

    val cross = ArrayList<Offset>()
    for (i in near.indices) for (j in i + 1 until near.size) cross.addAll(crossings(near[i], near[j]))
    nearestWithin(p, cross, tol)?.let { return Snap(it - p, it, SnapKind.Cross) }

    val nearCircles = near.filter { it.kind == ShapeKind.Circle }
    val allCircles = others.filter { it.kind == ShapeKind.Circle }.take(SNAP_NEAR_MAX * 2)
    val tangents = ArrayList<Offset>()
    for (c1 in nearCircles) for (c2 in allCircles) {
        if (c1.id == c2.id) continue
        val d = (c2.a - c1.a).getDistance()
        if (d < SNAP_EPS) continue
        val u = (c2.a - c1.a) / d
        tangents.add(c1.a + u * c1.radius)
        tangents.add(c1.a - u * c1.radius)
    }
    if (lineFrom != null) {
        for (c in nearCircles) {
            val d = (lineFrom - c.a).getDistance()
            if (d <= c.radius + SNAP_EPS) continue
            val base = atan2(lineFrom.y - c.a.y, lineFrom.x - c.a.x)
            val spread = acos((c.radius / d).coerceIn(-1f, 1f))
            for (sign in floatArrayOf(1f, -1f)) {
                val ang = base + sign * spread
                tangents.add(c.a + Offset(cos(ang), sin(ang)) * c.radius)
            }
        }
    }
    nearestWithin(p, tangents, tol)?.let { return Snap(it - p, it, SnapKind.Tangent) }

    val middles = ArrayList<Offset>()
    for (s in near) {
        if (s.kind != ShapeKind.Square) continue
        for (seg in snapSegments(s)) middles.add((seg.a + seg.b) / 2f)
    }
    nearestWithin(p, middles, tol)?.let { return Snap(it - p, it, SnapKind.Middle) }
    return null
}
