package com.marlin.app

import android.graphics.Paint
import androidx.compose.ui.geometry.Offset
import android.graphics.Path as APath

private fun ring(src: APath, width: Float, miter: Boolean): APath {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    paint.style = Paint.Style.STROKE
    paint.strokeWidth = width
    paint.strokeJoin = if (miter) Paint.Join.MITER else Paint.Join.ROUND
    paint.strokeMiter = 4f
    val out = APath()
    paint.getFillPath(src, out)
    return out
}

private fun combine2(a: APath, b: APath, type: APath.Op): APath? {
    val out = APath()
    return if (out.op(a, b, type)) out else null
}

/**
 * Grows (delta > 0) or shrinks (delta < 0) an outline: a stroke twice as wide as the distance
 * is added to it or cut away, as VectorCraft's Offset Path does.
 */
fun offsetPath(src: APath, delta: Float, miter: Boolean): APath? {
    if (delta == 0f) return APath(src)
    val band = ring(src, 2f * kotlin.math.abs(delta), miter)
    val out = combine2(src, band, if (delta > 0f) APath.Op.UNION else APath.Op.DIFFERENCE) ?: return null
    return if (isSliver(out)) null else out
}

/** The painted border of a shape as a filled outline (Center, Inside or Outside). */
fun borderOutline(src: APath, style: PaintStyle): APath? {
    val out = when (style) {
        PaintStyle.Fill -> return null
        PaintStyle.Center -> ring(src, STROKE_WIDTH, false)
        PaintStyle.Inside -> combine2(ring(src, STROKE_WIDTH * 2f, false), src, APath.Op.INTERSECT)
        PaintStyle.Outside -> combine2(ring(src, STROKE_WIDTH * 2f, false), src, APath.Op.DIFFERENCE)
    } ?: return null
    return if (isSliver(out)) null else out
}

private const val BIG = 20000f

/** Splits [src] along the infinite line through a and b; null when the line does not cross it. */
fun cutAlongLine(src: APath, a: Offset, b: Offset): List<APath>? {
    val d = b - a
    val len = d.getDistance()
    if (len < 1e-3f) return null
    val dir = d / len
    val n = Offset(-dir.y, dir.x)
    fun half(side: Float): APath {
        val p = APath()
        val s = n * (BIG * side)
        val p0 = a - dir * BIG
        val p1 = a + dir * BIG
        p.moveTo(p0.x, p0.y)
        p.lineTo(p1.x, p1.y)
        p.lineTo(p1.x + s.x, p1.y + s.y)
        p.lineTo(p0.x + s.x, p0.y + s.y)
        p.close()
        return p
    }
    val pieces = ArrayList<APath>()
    for (side in listOf(1f, -1f)) {
        val piece = combine2(src, half(side), APath.Op.INTERSECT) ?: return null
        if (!isSliver(piece)) pieces.add(piece)
    }
    return if (pieces.size == 2) pieces else null
}

/** Regular polygon or star, first point at the top, turning clockwise. */
fun regularPolygon(n: Int, r: Float, cx: Float, cy: Float, innerRatio: Float?): APath {
    val p = APath()
    val count = if (innerRatio == null) n else n * 2
    for (k in 0 until count) {
        val radius = if (innerRatio != null && k % 2 == 1) r * innerRatio else r
        val ang = -Math.PI / 2.0 + 2.0 * Math.PI * k / count
        val x = cx + (radius * Math.cos(ang)).toFloat()
        val y = cy + (radius * Math.sin(ang)).toFloat()
        if (k == 0) p.moveTo(x, y) else p.lineTo(x, y)
    }
    p.close()
    return p
}
