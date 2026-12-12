package com.marlin.app

import androidx.compose.ui.geometry.Offset
import kotlin.math.abs
import kotlin.math.sqrt

/** A circle as plain numbers: its centre and radius. */
class Disc(val c: Offset, val r: Float)

private fun perp(u: Offset) = Offset(-u.y, u.x)

private fun dot(a: Offset, b: Offset) = a.x * b.x + a.y * b.y

/**
 * The common tangents of two circles, as segments between their touch points. [outer] gives the two
 * that leave both circles on the same side, [inner] the two that cross between them. Circles that
 * contain or overlap one another have fewer (or none).
 */
fun commonTangents(a: Disc, b: Disc, outer: Boolean, inner: Boolean): List<Pair<Offset, Offset>> {
    val d = b.c - a.c
    val dist = d.getDistance()
    if (dist < 1e-3f) return emptyList()
    val u = d / dist
    val out = ArrayList<Pair<Offset, Offset>>()
    fun add(k: Float, same: Boolean) {
        if (abs(k) > 1f) return
        val h = sqrt(1f - k * k)
        val sides = if (h < 1e-4f) listOf(1f) else listOf(1f, -1f)
        for (s in sides) {
            val n = u * k + perp(u) * (h * s)
            val p1 = a.c - n * a.r
            val p2 = if (same) b.c - n * b.r else b.c + n * b.r
            out.add(p1 to p2)
        }
    }
    if (outer) add((b.r - a.r) / dist, true)
    if (inner) add(-(a.r + b.r) / dist, false)
    return out
}

/** The centre and radius of the circle that touches the three sides of triangle [a] [b] [c] from inside; null when flat. */
fun incircle(a: Offset, b: Offset, c: Offset): Disc? {
    val la = (b - c).getDistance()
    val lb = (c - a).getDistance()
    val lc = (a - b).getDistance()
    val sum = la + lb + lc
    if (sum < 1e-3f) return null
    val area = abs((b.x - a.x) * (c.y - a.y) - (b.y - a.y) * (c.x - a.x)) / 2f
    if (area < 1e-3f) return null
    val centre = (a * la + b * lb + c * lc) / sum
    return Disc(centre, area / (sum / 2f))
}

/** The circle through the three corners of triangle [a] [b] [c]; null when they lie on one line. */
fun circumcircle(a: Offset, b: Offset, c: Offset): Disc? {
    val d = 2f * (a.x * (b.y - c.y) + b.x * (c.y - a.y) + c.x * (a.y - b.y))
    if (abs(d) < 1e-3f) return null
    val a2 = a.x * a.x + a.y * a.y
    val b2 = b.x * b.x + b.y * b.y
    val c2 = c.x * c.x + c.y * c.y
    val x = (a2 * (b.y - c.y) + b2 * (c.y - a.y) + c2 * (a.y - b.y)) / d
    val y = (a2 * (c.x - b.x) + b2 * (a.x - c.x) + c2 * (b.x - a.x)) / d
    val centre = Offset(x, y)
    return Disc(centre, (a - centre).getDistance())
}

/** Points that are [d1] from [c1] and [d2] from [c2]: none, one or two. */
private fun meet(c1: Offset, d1: Float, c2: Offset, d2: Float): List<Offset> {
    val dist = (c2 - c1).getDistance()
    if (dist < 1e-3f || d1 < 0f || d2 < 0f || dist > d1 + d2 || dist < abs(d1 - d2)) return emptyList()
    val u = (c2 - c1) / dist
    val along = (d1 * d1 - d2 * d2 + dist * dist) / (2f * dist)
    val h = sqrt((d1 * d1 - along * along).coerceAtLeast(0f))
    val base = c1 + u * along
    return if (h < 1e-3f) listOf(base) else listOf(base + perp(u) * h, base - perp(u) * h)
}

/** The centres of the circles of radius [r] that touch both [a] and [b]: from outside, or around both ([around]). */
fun tangentCentres(a: Disc, b: Disc, r: Float, around: Boolean): List<Offset> {
    if (r <= 0f) return emptyList()
    val da = if (around) r - a.r else a.r + r
    val db = if (around) r - b.r else b.r + r
    return meet(a.c, da, b.c, db)
}

/** The centres of the circles of radius [r] that touch circle [a] and the line through [p] and [q]. */
fun tangentCentres(a: Disc, p: Offset, q: Offset, r: Float, around: Boolean): List<Offset> {
    val len = (q - p).getDistance()
    if (r <= 0f || len < 1e-3f) return emptyList()
    val t = (q - p) / len
    val reach = if (around) r - a.r else a.r + r
    if (reach < 0f) return emptyList()
    val out = ArrayList<Offset>()
    for (side in listOf(1f, -1f)) {
        val from = p + perp(t) * (r * side)
        val w = from - a.c
        val bq = dot(t, w)
        val disc = bq * bq - (dot(w, w) - reach * reach)
        if (disc < 0f) continue
        val root = sqrt(disc)
        out.add(from + t * (-bq - root))
        if (root > 1e-3f) out.add(from + t * (-bq + root))
    }
    return out
}
