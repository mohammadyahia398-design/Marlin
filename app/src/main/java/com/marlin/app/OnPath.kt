package com.marlin.app

import android.graphics.Matrix
import android.graphics.PathMeasure
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Region
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.random.Random
import android.graphics.Path as APath

/**
 * Objects on path: copy k of [n] moves the source's center to a point along the first contour of
 * [path]. A closed path spreads the copies evenly all round; an open one puts the first and last
 * at its ends. [offsetPct] slides the start (percent of the length); [follow] turns each copy to
 * the path's direction there.
 */
fun pathMatrices(source: RectF, path: APath, n: Int, follow: Boolean, offsetPct: Float): List<Matrix> {
    val pm = PathMeasure(path, false)
    val len = pm.length
    if (len <= 0f || n < 2) return emptyList()
    val closed = pm.isClosed
    val step = if (closed) len / n else len / (n - 1)
    val start = len * offsetPct / 100f
    val pos = FloatArray(2)
    val tan = FloatArray(2)
    val cx = source.centerX()
    val cy = source.centerY()
    return (0 until n).map { k ->
        var d = start + step * k
        d = if (closed) ((d % len) + len) % len else d.coerceIn(0f, len)
        pm.getPosTan(d, pos, tan)
        val m = Matrix()
        m.setTranslate(pos[0] - cx, pos[1] - cy)
        if (follow) {
            val deg = Math.toDegrees(atan2(tan[1].toDouble(), tan[0].toDouble())).toFloat()
            m.postRotate(deg, pos[0], pos[1])
        }
        m
    }
}

/**
 * Symbol sprayer: [n] copies dropped at random points inside [area] (the same [seed] gives the
 * same spray), each scaled by up to ±[sizeVarPct] percent and turned by up to ±[turnMax] degrees.
 */
fun sprayMatrices(source: RectF, area: APath, n: Int, sizeVarPct: Float, turnMax: Float, seed: Int): List<Matrix> {
    val b = RectF()
    area.computeBounds(b, true)
    val clip = Region(Rect(floor(b.left).toInt() - 1, floor(b.top).toInt() - 1, ceil(b.right).toInt() + 1, ceil(b.bottom).toInt() + 1))
    val region = Region()
    region.setPath(area, clip)
    if (region.isEmpty) return emptyList()
    val rnd = Random(seed)
    val cx = source.centerX()
    val cy = source.centerY()
    val out = ArrayList<Matrix>()
    var tries = 0
    while (out.size < n && tries < n * 40) {
        tries++
        val x = b.left + rnd.nextFloat() * b.width()
        val y = b.top + rnd.nextFloat() * b.height()
        if (!region.contains(x.toInt(), y.toInt())) continue
        val s = (1f + (rnd.nextFloat() * 2f - 1f) * sizeVarPct / 100f).coerceAtLeast(0.1f)
        val r = (rnd.nextFloat() * 2f - 1f) * turnMax
        val m = Matrix()
        m.setTranslate(x - cx, y - cy)
        m.postScale(s, s, x, y)
        m.postRotate(r, x, y)
        out.add(m)
    }
    return out
}
