package com.marlin.app

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/** How far inside its corner a handle sits along each side, in dp: room for a thumb beside the frame's handle. */
const val CORNER_INSET_DP = 22f

/** A corner whose shorter side is under this many insets on screen shows no handle. */
private const val HIDE_BELOW_INSETS = 3f

/**
 * A live-corner handle: the corner's index (as in [Shape.cornerList]), its place in the world, and
 * the unit directions [u] and [v] of the corner's two sides (they give the handle its wedge shape).
 */
class CornerHandle(val index: Int, val at: Offset, val u: Offset, val v: Offset)

/**
 * The handle's soft triangle: its tip points at the shape's corner and its two sides run along the
 * shape's own sides, so it opens by the corner's real angle (90 degrees on a square, wider on a
 * pentagon). [size] is the length of those two sides; [lift] shifts it (for the shadow). Every
 * vertex is rounded; the triangle's centre sits on the handle's point.
 */
fun cornerWedgePath(h: CornerHandle, size: Float, lift: Offset = Offset.Zero): Path {
    val tip = h.at - (h.u + h.v) * (size / 3f) + lift
    val pts = listOf(tip, tip + h.u * size, tip + h.v * size)
    fun toward(from: Offset, to: Offset, d: Float): Offset {
        val dx = to.x - from.x
        val dy = to.y - from.y
        val len = sqrt(dx * dx + dy * dy)
        return if (len < 1e-4f) from else Offset(from.x + dx / len * d, from.y + dy / len * d)
    }
    fun gap(a: Offset, b: Offset): Float = sqrt((a.x - b.x) * (a.x - b.x) + (a.y - b.y) * (a.y - b.y))
    val shortest = min(gap(pts[0], pts[1]), min(gap(pts[1], pts[2]), gap(pts[2], pts[0])))
    val d = min(size * 0.3f, shortest * 0.45f)
    val path = Path()
    path.moveTo(toward(pts[0], pts[1], d).x, toward(pts[0], pts[1], d).y)
    for (j in intArrayOf(1, 2, 0)) {
        val prev = pts[(j + 2) % 3]
        val next = pts[(j + 1) % 3]
        val into = toward(pts[j], prev, d)
        val out = toward(pts[j], next, d)
        path.lineTo(into.x, into.y)
        path.quadraticTo(pts[j].x, pts[j].y, out.x, out.y)
    }
    path.close()
    return path
}

/**
 * The handles of [shape]'s corners ([scale] is screen px per world unit, [insetPx] the inset in px).
 * Each sits on the corner's bisector at the centre of its round cut, at least [insetPx] in, and no
 * further than half the shorter side (vectorcraft's CornerWidgets).
 */
fun cornerHandlesOf(shape: Shape, scale: Float, insetPx: Float): List<CornerHandle> {
    val list = shape.cornerList
    if (list.isEmpty() || scale <= 0f) return emptyList()
    val out = ArrayList<CornerHandle>()
    for ((i, c) in list.withIndex()) {
        val cosA = c.u.x * c.v.x + c.u.y * c.v.y
        val sinA = sqrt(max(0f, 1f - cosA * cosA))
        if (sinA < 0.05f || c.side * scale < HIDE_BELOW_INSETS * insetPx) continue
        val drawn = if (i in shape.cornersOff) 0f else (shape.corners[i] ?: 0f).coerceAtMost(c.maxRadius)
        val k = max(drawn / sinA, insetPx / (scale * sqrt(1f + cosA))).coerceAtMost(c.side / 2f)
        out.add(CornerHandle(i, c.at + (c.u + c.v) * k, c.u, c.v))
    }
    return out
}

/** How much the radius grows when the finger moves by [d] (world units): its part along the bisector. */
fun cornerRadiusChange(c: Corner, d: Offset): Float {
    val cosA = c.u.x * c.v.x + c.u.y * c.v.y
    val sinA = sqrt(max(0f, 1f - cosA * cosA))
    val den = 2f + 2f * cosA
    if (den < 1e-4f) return 0f
    val w = c.u + c.v
    return (d.x * w.x + d.y * w.y) * sinA / den
}
