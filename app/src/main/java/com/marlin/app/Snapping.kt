package com.marlin.app

import androidx.compose.ui.geometry.Offset
import kotlin.math.abs

/** point = the snapped location to highlight, shift = correction to apply. */
data class Snap(val shift: Offset, val point: Offset)

private fun onCircle(center: Offset, r: Float, p: Offset): Offset? {
    val d = p - center
    val len = d.getDistance()
    return if (len < 0.001f) null else center + d * (r / len)
}

/** Snaps a single finger point: key points first, then circle outlines. */
fun snapPoint(p: Offset, others: List<Shape>, tol: Float): Snap? {
    val key = others.flatMap { it.keyPoints() }.minByOrNull { (it - p).getDistance() }
    if (key != null && (key - p).getDistance() <= tol) return Snap(key - p, key)
    val edge = others.filter { it.kind == ShapeKind.Circle }
        .mapNotNull { onCircle(it.a, it.radius, p) }
        .minByOrNull { (it - p).getDistance() }
    if (edge != null && (edge - p).getDistance() <= tol) return Snap(edge - p, edge)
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
