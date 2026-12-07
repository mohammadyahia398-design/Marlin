package com.marlin.app

import androidx.compose.ui.geometry.Offset
import kotlin.math.max
import kotlin.math.sqrt

/** How far inside its corner a handle sits along each side, in dp: room for a thumb beside the frame's handle. */
const val CORNER_INSET_DP = 22f

/** A corner whose shorter side is under this many insets on screen shows no handle. */
private const val HIDE_BELOW_INSETS = 3f

/** A live-corner handle: the corner's index (as in [Shape.cornerList]) and its place in the world. */
class CornerHandle(val index: Int, val at: Offset)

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
        out.add(CornerHandle(i, c.at + (c.u + c.v) * k))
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
