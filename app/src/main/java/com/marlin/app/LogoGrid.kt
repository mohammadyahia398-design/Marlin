package com.marlin.app

import android.graphics.RectF
import android.graphics.Path as APath
import androidx.compose.ui.geometry.Offset
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** Thickness of the grid's hairlines, in world units. */
const val LOGO_GRID_STROKE = 1.5f

/** ARGB of the grid's shapes. */
const val LOGO_GRID_COLOR = 0xFF6B7280

private class GridCircle(val c: Offset, val r: Float)

private fun gridCircles(n: Int, r0: Float, ratio: Float, deg: Float, board: RectF): List<GridCircle> {
    val rad = Math.toRadians(deg.toDouble())
    val u = Offset(cos(rad).toFloat(), sin(rad).toFloat())
    val raw = ArrayList<GridCircle>()
    var c = Offset.Zero
    var r = r0
    for (k in 0 until n) {
        raw.add(GridCircle(c, r))
        val next = r / ratio
        c += u * (r + next)
        r = next
    }
    var left = Float.MAX_VALUE
    var top = Float.MAX_VALUE
    var right = -Float.MAX_VALUE
    var bottom = -Float.MAX_VALUE
    for (g in raw) {
        left = min(left, g.c.x - g.r)
        top = min(top, g.c.y - g.r)
        right = max(right, g.c.x + g.r)
        bottom = max(bottom, g.c.y + g.r)
    }
    val shift = Offset(board.centerX() - (left + right) / 2f, board.centerY() - (top + bottom) / 2f)
    return raw.map { GridCircle(it.c + shift, it.r) }
}

/** The part of the infinite line through [p] along [u] that lies inside [box]. */
private fun clipLine(p: Offset, u: Offset, box: RectF): Pair<Offset, Offset>? {
    var t0 = -1e6f
    var t1 = 1e6f
    fun slab(o: Float, d: Float, lo: Float, hi: Float): Boolean {
        if (abs(d) < 1e-6f) return o >= lo && o <= hi
        var a = (lo - o) / d
        var b = (hi - o) / d
        if (a > b) {
            val s = a
            a = b
            b = s
        }
        t0 = max(t0, a)
        t1 = min(t1, b)
        return t0 <= t1
    }
    if (!slab(p.x, u.x, box.left, box.right) || !slab(p.y, u.y, box.top, box.bottom)) return null
    return (p + u * t0) to (p + u * t1)
}

/**
 * The outlines of a logo grid: [n] circles along the direction [deg], each smaller than the one
 * before by [ratio] and touching it, centered on [board]; then the axis through their centers, two
 * lines parallel to it that touch the largest circle, and the top and bottom of the whole chain.
 */
fun logoGridPaths(n: Int, r0: Float, ratio: Float, deg: Float, board: RectF): List<APath> {
    val circles = gridCircles(n, r0, ratio, deg, board)
    val out = ArrayList<APath>()
    for (g in circles) {
        val ring = APath()
        ring.addCircle(g.c.x, g.c.y, g.r, APath.Direction.CW)
        out.add(strokeOutline(ring, LOGO_GRID_STROKE))
    }
    val rad = Math.toRadians(deg.toDouble())
    val u = Offset(cos(rad).toFloat(), sin(rad).toFloat())
    val normal = Offset(-u.y, u.x)
    val first = circles.first()
    val lines = ArrayList<Pair<Offset, Offset>>()
    for (shift in floatArrayOf(0f, first.r, -first.r)) {
        clipLine(first.c + normal * shift, u, board)?.let { lines.add(it) }
    }
    var top = Float.MAX_VALUE
    var bottom = -Float.MAX_VALUE
    for (g in circles) {
        top = min(top, g.c.y - g.r)
        bottom = max(bottom, g.c.y + g.r)
    }
    lines.add(Offset(board.left, top) to Offset(board.right, top))
    lines.add(Offset(board.left, bottom) to Offset(board.right, bottom))
    for ((a, b) in lines) {
        val line = APath()
        line.moveTo(a.x, a.y)
        line.lineTo(b.x, b.y)
        out.add(strokeOutline(line, LOGO_GRID_STROKE))
    }
    return out
}
