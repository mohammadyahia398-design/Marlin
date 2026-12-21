package com.marlin.app

import android.graphics.RectF
import androidx.compose.ui.geometry.Offset
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/** Nodes along each side of the warp mesh: 4 × 4 nodes, so 3 × 3 cells. */
const val WARP_N = 4

/** How far (as a share of the mesh's side) a drag that takes hold of the mesh reaches. */
private const val MESH_REACH = 0.5f

/** How many samples per side a touch is placed on the mesh with. */
private const val LOCATE_STEPS = 24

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

/** Whether [p] lies inside the outline of the warped mesh. */
fun meshInside(nodes: List<Offset>, p: Offset): Boolean {
    val n = LOCATE_STEPS.toFloat()
    val ring = ArrayList<Offset>()
    for (k in 0 until LOCATE_STEPS) ring.add(meshPoint(nodes, k / n, 0f))
    for (k in 0 until LOCATE_STEPS) ring.add(meshPoint(nodes, 1f, k / n))
    for (k in 0 until LOCATE_STEPS) ring.add(meshPoint(nodes, 1f - k / n, 1f))
    for (k in 0 until LOCATE_STEPS) ring.add(meshPoint(nodes, 0f, 1f - k / n))
    var inside = false
    var j = ring.size - 1
    for (i in ring.indices) {
        val a = ring[i]
        val b = ring[j]
        if ((a.y > p.y) != (b.y > p.y) && p.x < (b.x - a.x) * (p.y - a.y) / (b.y - a.y) + a.x) inside = !inside
        j = i
    }
    return inside
}

/** The (u, v) of the mesh point nearest to [p], found by sampling the surface. */
fun meshLocate(nodes: List<Offset>, p: Offset): Pair<Float, Float> {
    val n = LOCATE_STEPS.toFloat()
    var bu = 0f
    var bv = 0f
    var best = Float.MAX_VALUE
    for (a in 0..LOCATE_STEPS) {
        for (b in 0..LOCATE_STEPS) {
            val u = a / n
            val v = b / n
            val d = (meshPoint(nodes, u, v) - p).getDistanceSquared()
            if (d < best) {
                best = d
                bu = u
                bv = v
            }
        }
    }
    return bu to bv
}

/**
 * How much each node follows a drag that takes hold of the mesh at ([u], [v]): the nearer the node, the more,
 * none beyond [MESH_REACH]. The weights are scaled so the touched point itself follows the finger.
 */
fun meshWeights(u: Float, v: Float): List<Float> {
    val raw = List(WARP_N * WARP_N) { k ->
        val du = u - (k % WARP_N) / (WARP_N - 1f)
        val dv = v - (k / WARP_N) / (WARP_N - 1f)
        val t = 1f - sqrt(du * du + dv * dv) / MESH_REACH
        if (t <= 0f) 0f else t * t
    }
    // The four nodes around the touch carry it, in the shares of a bilinear patch.
    val cu = min((u * (WARP_N - 1)).toInt(), WARP_N - 2)
    val cv = min((v * (WARP_N - 1)).toInt(), WARP_N - 2)
    val tu = u * (WARP_N - 1) - cu
    val tv = v * (WARP_N - 1) - cv
    val carried = raw[cv * WARP_N + cu] * (1f - tu) * (1f - tv) +
        raw[cv * WARP_N + cu + 1] * tu * (1f - tv) +
        raw[(cv + 1) * WARP_N + cu] * (1f - tu) * tv +
        raw[(cv + 1) * WARP_N + cu + 1] * tu * tv
    if (carried <= 1e-4f) return raw
    return raw.map { it / carried }
}
