package com.marlin.app

import android.graphics.RectF
import androidx.compose.ui.geometry.Offset
import kotlin.math.max
import kotlin.math.min

/** Nodes along each side of the warp mesh: 4 × 4 nodes, so 3 × 3 cells. */
const val WARP_N = 4

/** How many pieces each segment is cut into before a warp, so straight sides can bend. */
private const val MESH_PARTS = 16

/** The mesh at rest: nodes in rows, left to right then top to bottom, spread evenly over [b]. */
fun warpGrid(b: RectF): List<Offset> = List(WARP_N * WARP_N) { k ->
    Offset(
        b.left + b.width() * (k % WARP_N) / (WARP_N - 1),
        b.top + b.height() * (k / WARP_N) / (WARP_N - 1),
    )
}

/** Catmull-Rom between [p1] and [p2] at [t]: a smooth curve that passes through the nodes. */
private fun catmull(p0: Offset, p1: Offset, p2: Offset, p3: Offset, t: Float): Offset {
    val t2 = t * t
    val t3 = t2 * t
    val a = p1 * 2f
    val b = (p2 - p0) * t
    val c = (p0 * 2f - p1 * 5f + p2 * 4f - p3) * t2
    val d = (p1 * 3f - p0 - p2 * 3f + p3) * t3
    return (a + b + c + d) * 0.5f
}

/** The point at [s] (0 to 1) along the smooth curve through four nodes; the ends are extended in a straight line. */
private fun curveAt(q: List<Offset>, s: Float): Offset {
    val x = s.coerceIn(0f, 1f) * (WARP_N - 1)
    val c = min(x.toInt(), WARP_N - 2)
    val t = x - c
    val p0 = if (c > 0) q[c - 1] else q[0] * 2f - q[1]
    val p3 = if (c + 2 < WARP_N) q[c + 2] else q[WARP_N - 1] * 2f - q[WARP_N - 2]
    return catmull(p0, q[c], q[c + 1], p3, t)
}

/** Where the point at ([u], [v]) of the mesh's own square (each 0 to 1) lies on the warped surface through [nodes]. */
fun meshPoint(nodes: List<Offset>, u: Float, v: Float): Offset {
    val rows = List(WARP_N) { j -> curveAt(nodes.subList(j * WARP_N, (j + 1) * WARP_N), u) }
    return curveAt(rows, v)
}

/** The outlines pushed through the mesh: the box [box] is carried onto the surface through [nodes]. */
fun meshWarp(cs: List<Contour>, box: RectF, nodes: List<Offset>): List<Contour> {
    val w = max(box.width(), 1f)
    val h = max(box.height(), 1f)
    fun warp(q: Offset): Offset {
        val u = ((q.x - box.left) / w).coerceIn(0f, 1f)
        val v = ((q.y - box.top) / h).coerceIn(0f, 1f)
        // A point outside the box (a handle reaching past it) keeps its distance from the box edge.
        val rest = Offset(box.left + u * w, box.top + v * h)
        return meshPoint(nodes, u, v) + (q - rest)
    }
    return cs.map { c ->
        val sub = subdivided(c, MESH_PARTS)
        sub.copy(anchors = sub.anchors.map { Anchor(warp(it.p), warp(it.hIn), warp(it.hOut), it.smooth) })
    }
}
