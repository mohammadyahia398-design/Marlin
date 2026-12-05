package com.marlin.app

import androidx.compose.ui.geometry.Offset
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

enum class Tool { Select, Circle, Square, Line }

enum class ShapeKind { Circle, Square, Line }

/**
 * Circle: a = center, b = a point on the circumference.
 * Square: a = fixed corner, b = opposite corner (always kept square).
 * Line: a, b = endpoints.
 */
data class Shape(
    val id: Long,
    val kind: ShapeKind,
    val a: Offset,
    val b: Offset,
) {
    val radius: Float get() = (b - a).getDistance()

    fun moved(d: Offset): Shape = copy(a = a + d, b = b + d)

    fun withEnd(p: Offset): Shape =
        copy(b = if (kind == ShapeKind.Square) squareEnd(a, p) else p)

    fun contains(p: Offset, tol: Float): Boolean = when (kind) {
        ShapeKind.Circle -> (p - a).getDistance() <= radius + tol
        ShapeKind.Square -> {
            val minX = min(a.x, b.x) - tol
            val maxX = max(a.x, b.x) + tol
            val minY = min(a.y, b.y) - tol
            val maxY = max(a.y, b.y) + tol
            p.x >= minX && p.x <= maxX && p.y >= minY && p.y <= maxY
        }
        ShapeKind.Line -> distToSegment(p, a, b) <= tol + LINE_WIDTH / 2f
    }
}

const val LINE_WIDTH = 8f
const val ARTBOARD = 1000f

fun squareEnd(a: Offset, p: Offset): Offset {
    val d = p - a
    val s = max(abs(d.x), abs(d.y))
    val sx = if (d.x < 0f) -1f else 1f
    val sy = if (d.y < 0f) -1f else 1f
    return Offset(a.x + sx * s, a.y + sy * s)
}

fun distToSegment(p: Offset, a: Offset, b: Offset): Float {
    val ab = b - a
    val len2 = ab.x * ab.x + ab.y * ab.y
    if (len2 == 0f) return (p - a).getDistance()
    val t = (((p.x - a.x) * ab.x + (p.y - a.y) * ab.y) / len2).coerceIn(0f, 1f)
    val proj = Offset(a.x + ab.x * t, a.y + ab.y * t)
    return (p - proj).getDistance()
}
