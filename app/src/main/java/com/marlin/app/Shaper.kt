package com.marlin.app

import android.graphics.Matrix
import androidx.compose.ui.geometry.Offset
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import android.graphics.Path as APath

/** What the Shaper recognised: a name for the message and a way to build the shape. */
/** What kind of shape the Shaper made; the «تحرير الشكل» bar lights the matching button. */
enum class ShaperKind { Circle, Triangle, Square, Rectangle, Polygon, Star }

class ShaperResult(val name: String, val kind: ShaperKind, val make: (Long) -> Shape)

private const val RING = 64

/** [n] points evenly spaced along the closed loop through [p]. */
private fun resampleLoop(p: List<Offset>, n: Int): List<Offset> {
    val pts = p + p.first()
    val cum = ArrayList<Float>()
    var total = 0f
    cum.add(0f)
    for (i in 1 until pts.size) {
        total += (pts[i] - pts[i - 1]).getDistance()
        cum.add(total)
    }
    if (total <= 0f) return emptyList()
    val out = ArrayList<Offset>(n)
    var seg = 1
    for (k in 0 until n) {
        val d = total * k / n
        while (seg < cum.size - 1 && cum[seg] < d) seg++
        val len = cum[seg] - cum[seg - 1]
        val t = if (len > 0f) (d - cum[seg - 1]) / len else 0f
        out.add(pts[seg - 1] + (pts[seg] - pts[seg - 1]) * t)
    }
    return out
}

/** Douglas–Peucker on a closed loop: cut at the two most distant points, then simplify each half. */
private fun simplifyRing(p: List<Offset>, tol: Float): List<Offset> {
    val n = p.size
    var i0 = 0
    var j0 = 0
    var best = -1f
    for (i in 0 until n) for (j in i + 1 until n) {
        val d = (p[i] - p[j]).getDistance()
        if (d > best) {
            best = d
            i0 = i
            j0 = j
        }
    }
    fun half(from: Int, to: Int): List<Offset> {
        val pts = ArrayList<Offset>()
        var k = from
        while (true) {
            pts.add(p[k])
            if (k == to) break
            k = (k + 1) % n
        }
        return dp(pts, tol)
    }
    val a = half(i0, j0)
    val b = half(j0, i0)
    return a.dropLast(1) + b.dropLast(1)
}

private fun dp(pts: List<Offset>, tol: Float): List<Offset> {
    if (pts.size < 3) return pts
    var far = 0
    var worst = -1f
    for (i in 1 until pts.size - 1) {
        val d = distToSegment(pts[i], pts.first(), pts.last())
        if (d > worst) {
            worst = d
            far = i
        }
    }
    if (worst <= tol) return listOf(pts.first(), pts.last())
    val left = dp(pts.subList(0, far + 1), tol)
    val right = dp(pts.subList(far, pts.size), tol)
    return left.dropLast(1) + right
}

private fun mean(v: List<Float>) = v.sum() / v.size

private fun spread(v: List<Float>): Float {
    val m = mean(v)
    if (m <= 0f) return 1f
    return sqrt(v.sumOf { ((it - m) * (it - m)).toDouble() }.toFloat() / v.size) / m
}

private fun polygonPath(v: List<Offset>): APath {
    val p = APath()
    v.forEachIndexed { i, o -> if (i == 0) p.moveTo(o.x, o.y) else p.lineTo(o.x, o.y) }
    p.close()
    return p
}

private fun custom(name: String, kind: ShaperKind, path: APath) =
    ShaperResult(name, kind) { id -> customShape(id, path, PaintStyle.Fill, SHAPE_COLOR) }

private fun angleDeg(c: Offset, p: Offset) = Math.toDegrees(atan2((p.y - c.y).toDouble(), (p.x - c.x).toDouble())).toFloat()

/** Rotates a polygon made by [regularPolygon] so its first vertex lands on [firstAngle] (degrees). */
private fun turned(path: APath, c: Offset, firstAngle: Float): APath {
    val m = Matrix()
    m.setRotate(firstAngle + 90f, c.x, c.y)
    val out = APath(path)
    out.transform(m)
    return out
}

private fun rectangle(v: List<Offset>, all: List<Offset>): ShaperResult? {
    // The four sides must be close to right angles.
    for (i in 0 until 4) {
        val a = v[i]
        val b = v[(i + 1) % 4]
        val c = v[(i + 2) % 4]
        val u = b - a
        val w = c - b
        val cosA = (u.x * w.x + u.y * w.y) / (u.getDistance() * w.getDistance()).coerceAtLeast(0.001f)
        if (abs(cosA) > 0.36f) return null
    }
    // Angle of the longest side, snapped to the axes when it is close.
    var theta = 0f
    var longest = -1f
    for (i in 0 until 4) {
        val e = v[(i + 1) % 4] - v[i]
        if (e.getDistance() > longest) {
            longest = e.getDistance()
            theta = Math.toDegrees(atan2(e.y.toDouble(), e.x.toDouble())).toFloat()
        }
    }
    theta = ((theta % 90f) + 90f) % 90f
    if (theta < 8f || theta > 82f) theta = 0f
    val rad = Math.toRadians(theta.toDouble())
    val ux = cos(rad).toFloat()
    val uy = sin(rad).toFloat()
    var x0 = Float.MAX_VALUE
    var x1 = -Float.MAX_VALUE
    var y0 = Float.MAX_VALUE
    var y1 = -Float.MAX_VALUE
    for (p in all) {
        val x = p.x * ux + p.y * uy
        val y = -p.x * uy + p.y * ux
        x0 = min(x0, x); x1 = max(x1, x); y0 = min(y0, y); y1 = max(y1, y)
    }
    fun back(x: Float, y: Float) = Offset(x * ux - y * uy, x * uy + y * ux)
    val w = x1 - x0
    val h = y1 - y0
    if (w < 4f || h < 4f) return null
    if (theta == 0f) {
        val a = back(x0, y0)
        val b = back(x1, y1)
        if (abs(w - h) / max(w, h) < 0.1f) {
            val side = (w + h) / 2f
            return ShaperResult("مربع", ShaperKind.Square) { id ->
                Shape(id, ShapeKind.Square, a, Offset(a.x + side, a.y + side), style = PaintStyle.Fill, color = SHAPE_COLOR)
            }
        }
        return custom("مستطيل", ShaperKind.Rectangle, polygonPath(listOf(a, Offset(b.x, a.y), b, Offset(a.x, b.y))))
    }
    return custom("مستطيل", ShaperKind.Rectangle, polygonPath(listOf(back(x0, y0), back(x1, y0), back(x1, y1), back(x0, y1))))
}

/** Tries to read the closed stroke [pts] as a clean shape; null leaves it as a free-hand line. */
fun recogniseShape(pts: List<Offset>): ShaperResult? {
    if (pts.size < 8) return null
    var length = 0f
    for (i in 1 until pts.size) length += (pts[i] - pts[i - 1]).getDistance()
    val gap = (pts.first() - pts.last()).getDistance()
    if (length < 60f || gap > 0.25f * length) return null
    val ring = resampleLoop(pts, RING)
    if (ring.size < RING) return null
    var minX = Float.MAX_VALUE; var maxX = -Float.MAX_VALUE
    var minY = Float.MAX_VALUE; var maxY = -Float.MAX_VALUE
    for (p in ring) {
        minX = min(minX, p.x); maxX = max(maxX, p.x); minY = min(minY, p.y); maxY = max(maxY, p.y)
    }
    val diag = sqrt((maxX - minX) * (maxX - minX) + (maxY - minY) * (maxY - minY))
    if (diag < 20f) return null

    // Circle: every point about the same distance from the centre.
    val centre = Offset(ring.sumOf { it.x.toDouble() }.toFloat() / ring.size, ring.sumOf { it.y.toDouble() }.toFloat() / ring.size)
    val radii = ring.map { (it - centre).getDistance() }
    if (spread(radii) < 0.1f) {
        val r = mean(radii)
        return ShaperResult("دائرة", ShaperKind.Circle) { id ->
            Shape(id, ShapeKind.Circle, centre, Offset(centre.x + r, centre.y), style = PaintStyle.Fill, color = SHAPE_COLOR)
        }
    }

    for (f in listOf(0.03f, 0.05f, 0.08f)) {
        val v = simplifyRing(ring, diag * f)
        val k = v.size
        if (k < 3 || k > 12) continue
        val c = Offset(v.sumOf { it.x.toDouble() }.toFloat() / k, v.sumOf { it.y.toDouble() }.toFloat() / k)
        val vr = v.map { (it - c).getDistance() }
        val sides = v.indices.map { (v[(it + 1) % k] - v[it]).getDistance() }
        when {
            k == 3 -> return custom("مثلث", ShaperKind.Triangle, polygonPath(v))
            k == 4 -> {
                rectangle(v, ring)?.let { return it }
                if (f >= 0.05f) return custom("مضلع", ShaperKind.Polygon, polygonPath(v))
            }
            k >= 5 && spread(vr) < 0.15f && spread(sides) < 0.22f -> {
                val r = mean(vr)
                val base = regularPolygon(k, r, c.x, c.y, null)
                return custom("مضلع منتظم ($k)", ShaperKind.Polygon, turned(base, c, angleDeg(c, v[0])))
            }
            k >= 8 && k % 2 == 0 -> {
                val even = v.indices.filter { it % 2 == 0 }.map { vr[it] }
                val odd = v.indices.filter { it % 2 == 1 }.map { vr[it] }
                val hi = if (mean(even) >= mean(odd)) 0 else 1
                val high = if (hi == 0) even else odd
                val low = if (hi == 0) odd else even
                if (mean(low) / mean(high) < 0.8f && spread(high) < 0.18f && spread(low) < 0.25f) {
                    val n = k / 2
                    val base = regularPolygon(n, mean(high), c.x, c.y, mean(low) / mean(high))
                    return custom("نجمة ($n)", ShaperKind.Star, turned(base, c, angleDeg(c, v[hi])))
                }
            }
        }
    }
    return null
}
