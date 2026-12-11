package com.marlin.app

import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.PathMeasure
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

/** True when every contour of [src] is closed (VectorCraft's is_closed). */
private fun allClosed(src: APath): Boolean {
    val pm = PathMeasure(src, false)
    var any = false
    do {
        if (pm.length <= 0f) continue
        any = true
        if (!pm.isClosed) return false
    } while (pm.nextContour())
    return any
}

/**
 * The area border [bd] paints along [src] as one clean filled path, ported from VectorCraft's
 * outline_region: the line with its width, caps, joins and dashes, kept inside or outside a
 * closed path for Inside or Outside (drawn twice as wide, then cut by the path).
 */
fun borderLayerOutline(src: APath, bd: BorderLayer): APath? {
    if (!(bd.width > 0f) || bd.width.isInfinite() || bd.position == PaintStyle.Fill || src.isEmpty) return null
    val closed = allClosed(src)
    val aligned = bd.position != PaintStyle.Center && closed
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    paint.style = Paint.Style.STROKE
    paint.strokeWidth = if (aligned) bd.width * 2f else bd.width
    paint.strokeCap = when (bd.cap) {
        CapKind.Butt -> Paint.Cap.BUTT
        CapKind.Round -> Paint.Cap.ROUND
        CapKind.Square -> Paint.Cap.SQUARE
    }
    paint.strokeJoin = when (bd.join) {
        JoinKind.Round -> Paint.Join.ROUND
        JoinKind.Miter -> Paint.Join.MITER
        JoinKind.Bevel -> Paint.Join.BEVEL
    }
    paint.strokeMiter = MITER_LIMIT
    if (bd.dashed) paint.pathEffect = DashPathEffect(floatArrayOf(bd.dash, bd.gap), 0f)
    val raw = APath()
    paint.getFillPath(src, raw)
    // Dashes and joins overlap: one union makes a single clean region (VectorCraft's stroke_region).
    val region = combine2(raw, APath(), APath.Op.UNION) ?: raw
    val out = when {
        !aligned -> region
        bd.position == PaintStyle.Inside -> combine2(region, src, APath.Op.INTERSECT)
        else -> combine2(region, src, APath.Op.DIFFERENCE)
    } ?: return null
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

private const val KNIFE_REACH = 3f
private const val KNIFE_KERF = 0.6f
private const val KNIFE_GRID = 4f

/**
 * Cuts [src] only where [stroke] passes right through it (in from outside and out again), leaving a
 * hair-thin gap. Returns the separate pieces (one opened ring is one piece), or null when nothing is cut.
 */
fun cutAlongStroke(src: APath, stroke: List<Offset>): List<APath>? {
    if (stroke.size < 2) return null
    // Both ends reach a little further, so an end snapped onto an edge still gets through it.
    fun beyond(end: Offset, others: List<Offset>): Offset {
        val from = others.firstOrNull { (end - it).getDistance() >= KNIFE_REACH } ?: others.last()
        val d = end - from
        val len = d.getDistance()
        return if (len < 1e-3f) end else end + d / len * KNIFE_REACH
    }
    val line = listOf(beyond(stroke.first(), stroke.drop(1))) + stroke +
        beyond(stroke.last(), stroke.dropLast(1).asReversed())

    val dense = ArrayList<Offset>()
    dense.add(line[0])
    for (i in 1 until line.size) {
        val d = line[i] - line[i - 1]
        val steps = d.getDistance().toInt() + 1
        for (k in 1..steps) dense.add(line[i - 1] + d * (k.toFloat() / steps))
    }

    val scaled = APath(src)
    val m = android.graphics.Matrix()
    m.setScale(KNIFE_GRID, KNIFE_GRID)
    scaled.transform(m)
    val bounds = boundsOf(scaled)
    val clip = android.graphics.Region(
        bounds.left.toInt() - 1, bounds.top.toInt() - 1, bounds.right.toInt() + 1, bounds.bottom.toInt() + 1,
    )
    val area = android.graphics.Region()
    area.setPath(scaled, clip)
    val inside = BooleanArray(dense.size) {
        area.contains((dense[it].x * KNIFE_GRID).toInt(), (dense[it].y * KNIFE_GRID).toInt())
    }

    var out = APath(src)
    var cut = false
    var i = 0
    while (i < dense.size) {
        if (!inside[i]) {
            i++
            continue
        }
        var j = i
        while (j + 1 < dense.size && inside[j + 1]) j++
        // A run that starts or ends inside the shape is left alone.
        if (i > 0 && j < dense.size - 1) {
            var first = i - 1
            while (first > 0 && i - first < 3 && !inside[first - 1]) first--
            var last = j + 1
            while (last < dense.size - 1 && last - j < 3 && !inside[last + 1]) last++
            val blade = APath()
            blade.moveTo(dense[first].x, dense[first].y)
            for (k in first + 1..last) blade.lineTo(dense[k].x, dense[k].y)
            out = combine2(out, strokeOutline(blade, KNIFE_KERF), APath.Op.DIFFERENCE) ?: return null
            cut = true
        }
        i = j + 1
    }
    if (!cut) return null
    return separate(out).ifEmpty { null }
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
