package com.marlin.app

import androidx.compose.ui.geometry.Offset
import android.graphics.RectF
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.round
import kotlin.math.sin

/** point = the snapped location to highlight, shift = correction to apply. */
data class Snap(val shift: Offset, val point: Offset, val kind: SnapKind = SnapKind.Point)

/** A guide line across the board: vertical = a line at x = [at], otherwise at y = [at]. */
data class Guide(val vertical: Boolean, val at: Float, val from: Float = Float.NaN, val to: Float = Float.NaN)

data class Align(val shift: Offset, val guides: List<Guide>)

private fun onCircle(center: Offset, r: Float, p: Offset): Offset? {
    val d = p - center
    val len = d.getDistance()
    return if (len < 0.001f) null else center + d * (r / len)
}

private fun onRectBorder(s: Shape, p: Offset): Offset {
    val r = s.box
    val x = p.x.coerceIn(r.left, r.right)
    val y = p.y.coerceIn(r.top, r.bottom)
    val dl = x - r.left
    val dr = r.right - x
    val dt = y - r.top
    val db = r.bottom - y
    val m = minOf(minOf(dl, dr), minOf(dt, db))
    return when (m) {
        dl -> Offset(r.left, y)
        dr -> Offset(r.right, y)
        dt -> Offset(x, r.top)
        else -> Offset(x, r.bottom)
    }
}

private fun onSegment(p: Offset, a: Offset, b: Offset): Offset {
    val ab = b - a
    val len2 = ab.x * ab.x + ab.y * ab.y
    if (len2 == 0f) return a
    val t = (((p.x - a.x) * ab.x + (p.y - a.y) * ab.y) / len2).coerceIn(0f, 1f)
    return Offset(a.x + ab.x * t, a.y + ab.y * t)
}

/** The nearest point on a shape's edge, or null when the shape has no simple edge. */
private fun edgePoint(s: Shape, p: Offset): Offset? = when (s.kind) {
    ShapeKind.Circle -> onCircle(s.a, s.radius, p)
    ShapeKind.Square -> onRectBorder(s, p)
    ShapeKind.Line -> onSegment(p, s.a, s.b)
    ShapeKind.Custom -> null
}

/** Snaps a single finger point: key points, then crossings, tangents and middles (when [smart]), then edges. */
fun snapPoint(p: Offset, others: List<Shape>, tol: Float, lineFrom: Offset? = null, smart: Boolean = true): Snap? {
    val key = others.flatMap { it.keyPoints() }.minByOrNull { (it - p).getDistance() }
    if (key != null && (key - p).getDistance() <= tol) return Snap(key - p, key)
    if (smart) smartSnap(p, others, tol, lineFrom)?.let { return it }
    val edge = others.mapNotNull { edgePoint(it, p) }
        .minByOrNull { (it - p).getDistance() }
    if (edge != null && (edge - p).getDistance() <= tol) return Snap(edge - p, edge, SnapKind.Edge)
    return null
}

/** Snaps a whole shape while it is being moved. */
fun snapShape(moving: Shape, others: List<Shape>, tol: Float): Snap? {
    var best: Snap? = null
    fun offer(from: Offset, to: Offset, mark: Offset) {
        val shift = to - from
        val len = shift.getDistance()
        if (len <= tol && len < (best?.shift?.getDistance() ?: Float.MAX_VALUE)) {
            best = Snap(shift, mark)
        }
    }
    val targets = others.flatMap { it.keyPoints() }
    for (q in moving.keyPoints()) for (t in targets) offer(q, t, t)
    if (best != null || moving.kind != ShapeKind.Circle) return best
    for (o in others) {
        if (o.kind != ShapeKind.Circle) continue
        val d = (moving.a - o.a).getDistance()
        // My center on their outline.
        if (abs(d - o.radius) <= tol) {
            onCircle(o.a, o.radius, moving.a)?.let { offer(moving.a, it, it) }
        }
        // My outline through their center.
        if (abs(d - moving.radius) <= tol) {
            onCircle(o.a, moving.radius, moving.a)?.let { offer(moving.a, it, o.a) }
        }
    }
    return best
}

/** Aligns a single point with the edges and centers of other shapes. */
fun alignPoint(p: Offset, others: List<Shape>, tol: Float): Align? {
    var bx: Float? = null
    var by: Float? = null
    for (o in others) {
        val r = o.box
        for (x in floatArrayOf(r.left, r.centerX(), r.right)) {
            val cur = bx
            if (abs(x - p.x) <= tol && (cur == null || abs(x - p.x) < abs(cur - p.x))) bx = x
        }
        for (y in floatArrayOf(r.top, r.centerY(), r.bottom)) {
            val cur = by
            if (abs(y - p.y) <= tol && (cur == null || abs(y - p.y) < abs(cur - p.y))) by = y
        }
    }
    val guides = ArrayList<Guide>()
    if (bx != null) guides.add(Guide(true, bx))
    if (by != null) guides.add(Guide(false, by))
    if (guides.isEmpty()) return null
    return Align(Offset((bx ?: p.x) - p.x, (by ?: p.y) - p.y), guides)
}

/** Aligns a whole shape (left, center, right and top, center, bottom) with other shapes. */
fun alignShape(moving: Shape, others: List<Shape>, tol: Float): Align? {
    val m = moving.box
    val mx = floatArrayOf(m.left, m.centerX(), m.right)
    val my = floatArrayOf(m.top, m.centerY(), m.bottom)
    var dx: Float? = null
    var dy: Float? = null
    var gx = 0f
    var gy = 0f
    var xo: RectF? = null
    var yo: RectF? = null
    for (o in others) {
        val r = o.box
        for (a in mx) for (b in floatArrayOf(r.left, r.centerX(), r.right)) {
            val d = b - a
            val cur = dx
            if (abs(d) <= tol && (cur == null || abs(d) < abs(cur))) {
                dx = d
                gx = b
                xo = r
            }
        }
        for (a in my) for (b in floatArrayOf(r.top, r.centerY(), r.bottom)) {
            val d = b - a
            val cur = dy
            if (abs(d) <= tol && (cur == null || abs(d) < abs(cur))) {
                dy = d
                gy = b
                yo = r
            }
        }
    }
    val guides = ArrayList<Guide>()
    // The line runs from the box it lines up with to the moved box (vectorcraft align_rects).
    val sx = dx ?: 0f
    val sy = dy ?: 0f
    xo?.let { guides.add(Guide(true, gx, min(it.top, m.top + sy), max(it.bottom, m.bottom + sy))) }
    yo?.let { guides.add(Guide(false, gy, min(it.left, m.left + sx), max(it.right, m.right + sx))) }
    if (guides.isEmpty()) return null
    return Align(Offset(dx ?: 0f, dy ?: 0f), guides)
}

/** Pulls a line's end onto the nearest 15-degree direction when it is already close to one. */
fun angleSnap(from: Offset, p: Offset, tolDeg: Float = 4f): Offset? {
    val v = p - from
    val len = v.getDistance()
    if (len < 1f) return null
    val deg = Math.toDegrees(atan2(v.y, v.x).toDouble())
    val target = round(deg / 15.0) * 15.0
    if (abs(deg - target) > tolDeg) return null
    val rad = Math.toRadians(target)
    return Offset(from.x + len * cos(rad).toFloat(), from.y + len * sin(rad).toFloat())
}
