package com.marlin.app

import android.graphics.Matrix
import android.graphics.RectF
import androidx.compose.ui.geometry.Offset
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import android.graphics.Path as APath

/**
 * Same layout as VectorCraft's radial repeat: the source's center sits [radius] from the ring
 * center, in the direction it already had, and copy k is turned by start + step * k degrees.
 * A full turn spreads the copies evenly; a partial sweep puts the first and last at its ends.
 */
fun radialMatrices(
    bounds: RectF,
    n: Int,
    radius: Float,
    cx: Float,
    cy: Float,
    start: Float,
    end: Float,
): List<Matrix> {
    val c0x = bounds.centerX()
    val c0y = bounds.centerY()
    var dx = c0x - cx
    var dy = c0y - cy
    var len = hypot(dx, dy)
    if (len < 1e-6f) {
        dx = 0f
        dy = -1f
        len = 1f
    }
    val r = radius.coerceAtLeast(0f)
    val tx = cx + dx / len * r - c0x
    val ty = cy + dy / len * r - c0y
    val sweep = end - start
    val full = abs(abs(sweep) - 360f) < 1e-6f
    val step = if (full || n == 1) sweep / n else sweep / (n - 1)
    return (0 until n).map { k ->
        val m = Matrix()
        m.setTranslate(tx, ty)
        m.postRotate(start + step * k, cx, cy)
        m
    }
}

/** Reflection across the line through (cx, cy) whose direction is [deg] (90 = vertical axis). */
fun mirrorMatrix(cx: Float, cy: Float, deg: Float): Matrix {
    val t = Math.toRadians(2.0 * deg)
    val c2 = cos(t).toFloat()
    val s2 = sin(t).toFloat()
    val m = Matrix()
    m.setValues(
        floatArrayOf(
            c2, s2, cx - (c2 * cx + s2 * cy),
            s2, -c2, cy - (s2 * cx - c2 * cy),
            0f, 0f, 1f,
        ),
    )
    return m
}

/**
 * A transformed copy as a free-form shape, keeping paint style, color and corner rounding.
 * The sharp outline is what gets transformed, so every corner stays editable (same order,
 * same radius) and can still be dragged back to sharp.
 */
fun transformedCopy(id: Long, s: Shape, m: Matrix): Shape {
    val p = APath(s.sharpPath)
    p.transform(m)
    return customShape(id, p, s.style, s.color, s.gradient)
        .copy(corners = s.corners, appearance = s.appearance, cornerKind = s.cornerKind, cornerKinds = s.cornerKinds, cornersOff = s.cornersOff, groups = s.groups, shadows = s.shadows, mix = s.mix, mask = s.mask?.transformed(m), layer = s.layer)
}

/**
 * Grid repeat: copy k = row * [cols] + col sits [dx] right and [dy] down per step; odd rows are
 * pushed a further [rowShift] to the right (a brick pattern). Each step also turns the copy by
 * [rotStep] degrees and scales it by [scaleStep] percent (compounding). Copy 0 is the source itself.
 */
fun gridMatrices(
    bounds: RectF,
    cols: Int,
    rows: Int,
    dx: Float,
    dy: Float,
    rowShift: Float,
    rotStep: Float,
    scaleStep: Float,
): List<Matrix> {
    val out = ArrayList<Matrix>()
    val factor = (1f + scaleStep / 100f).coerceAtLeast(0.01f)
    for (r in 0 until rows) {
        for (c in 0 until cols) {
            val k = r * cols + c
            val tx = c * dx + if (r % 2 == 1) rowShift else 0f
            val ty = r * dy
            val cx = bounds.centerX() + tx
            val cy = bounds.centerY() + ty
            val s = Math.pow(factor.toDouble(), k.toDouble()).toFloat().coerceIn(0.02f, 50f)
            val m = Matrix()
            m.setTranslate(tx, ty)
            if (s != 1f) m.postScale(s, s, cx, cy)
            if (rotStep != 0f) m.postRotate(rotStep * k, cx, cy)
            out.add(m)
        }
    }
    return out
}

/** Sets position and size from typed numbers: x, y, then size (the fields depend on the kind). */
fun Shape.withBox(v: List<Float>): Shape? {
    val x = v.getOrNull(0) ?: return null
    val y = v.getOrNull(1) ?: return null
    return when (kind) {
        ShapeKind.Line -> {
            val r = box
            moved(Offset(x - r.left, y - r.top))
        }
        ShapeKind.Circle -> {
            val d = v.getOrNull(2) ?: return null
            if (d < 1f) return null
            val r = d / 2f
            val c = Offset(x + r, y + r)
            copy(a = c, b = Offset(c.x + r, c.y))
        }
        ShapeKind.Square -> {
            val d = v.getOrNull(2) ?: return null
            if (d < 1f) return null
            copy(a = Offset(x, y), b = Offset(x + d, y + d))
        }
        ShapeKind.Custom -> {
            val w = v.getOrNull(2) ?: return null
            val h = v.getOrNull(3) ?: return null
            if (w < 1f || h < 1f) return null
            copy(a = Offset(x, y), b = Offset(x + w, y + h))
        }
    }
}
