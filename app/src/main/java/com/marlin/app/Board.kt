package com.marlin.app

import androidx.compose.ui.geometry.Offset
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/*
 * Dot-grid drawing. A segment's "bulge" is tan(sweep / 4), as in DXF:
 * 0 is straight, tan(22.5°) a quarter circle, 1 a half circle; the sign picks the side.
 */

val QUARTER_BULGE: Float = tan(PI / 8).toFloat()

/** The shapes the dot grid can take. «سداسية»: dots at the corners of hexagons, [step] is a side. */
enum class GridKind(val label: String) { Square("مربعة"), Triangle("مثلثية"), Hex("سداسية") }

private val BOARD_CENTER = Offset(ARTBOARD / 2f, ARTBOARD / 2f)
private const val TRI_ROW = 0.8660254f
private const val EDGE_EPS = 0.01f

/** A grid of rows, laid flat and then turned by [angle] degrees around the artboard's centre. */
private class Lattice(val kind: GridKind, val step: Float, angle: Float) {
    private val cs = cos(Math.toRadians(angle.toDouble())).toFloat()
    private val sn = sin(Math.toRadians(angle.toDouble())).toFloat()
    val rowH = if (kind == GridKind.Square) step else step * TRI_ROW
    val shear = if (kind == GridKind.Square) 0f else step / 2f

    fun has(i: Int, j: Int): Boolean = kind != GridKind.Hex || Math.floorMod(i - j, 3) != 0

    fun flat(i: Int, j: Int): Offset = Offset(i * step + j * shear, j * rowH)

    fun place(q: Offset): Offset {
        val d = q - BOARD_CENTER
        return BOARD_CENTER + Offset(d.x * cs - d.y * sn, d.x * sn + d.y * cs)
    }

    fun unplace(p: Offset): Offset {
        val d = p - BOARD_CENTER
        return BOARD_CENTER + Offset(d.x * cs + d.y * sn, -d.x * sn + d.y * cs)
    }
}

private fun onBoard(p: Offset): Boolean =
    p.x >= -EDGE_EPS && p.y >= -EDGE_EPS && p.x <= ARTBOARD + EDGE_EPS && p.y <= ARTBOARD + EDGE_EPS

private var dotsKey: Triple<GridKind, Float, Float>? = null
private var dotsList: List<Offset> = emptyList()

/** Every dot of the grid that lies on the artboard (kept until the grid changes). */
fun gridDots(kind: GridKind, step: Float, angle: Float): List<Offset> {
    val key = Triple(kind, step, angle)
    if (key == dotsKey) return dotsList
    val g = Lattice(kind, step, angle)
    val low = -ARTBOARD * 0.25f
    val high = ARTBOARD * 1.25f
    val out = ArrayList<Offset>()
    for (j in floor(low / g.rowH).toInt()..ceil(high / g.rowH).toInt()) {
        val from = floor((low - j * g.shear) / step).toInt()
        val to = ceil((high - j * g.shear) / step).toInt()
        for (i in from..to) {
            if (!g.has(i, j)) continue
            val dot = g.place(g.flat(i, j))
            if (onBoard(dot)) out.add(dot)
        }
    }
    dotsKey = key
    dotsList = out
    return out
}

/** The grid dot nearest to [p], kept on the artboard. */
fun gridDot(p: Offset, step: Float, kind: GridKind, angle: Float): Offset {
    val g = Lattice(kind, step, angle)
    val inside = Offset(p.x.coerceIn(0f, ARTBOARD), p.y.coerceIn(0f, ARTBOARD))
    val q = g.unplace(inside)
    val j0 = (q.y / g.rowH).roundToInt()
    var best: Offset? = null
    var bestD = Float.MAX_VALUE
    for (j in j0 - 2..j0 + 2) {
        val i0 = ((q.x - j * g.shear) / step).roundToInt()
        for (i in i0 - 2..i0 + 2) {
            if (!g.has(i, j)) continue
            val flat = g.flat(i, j)
            val dot = g.place(flat)
            if (!onBoard(dot)) continue
            val d = (flat - q).getDistanceSquared()
            if (d < bestD) {
                bestD = d
                best = dot
            }
        }
    }
    return best ?: inside
}

/** Unit normal of the chord a-b; positive bulges lean this way. */
private fun normalOf(a: Offset, b: Offset): Offset {
    val d = b - a
    val l = d.getDistance()
    return if (l < 1e-6f) Offset.Zero else Offset(-d.y / l, d.x / l)
}

/** Bulge of an arc whose middle is level with [finger], snapping to straight, quarter and half. */
fun bulgeToward(a: Offset, b: Offset, finger: Offset): Float {
    val chord = (b - a).getDistance()
    if (chord < 1e-6f) return 0f
    val n = normalOf(a, b)
    val d = finger - (a + b) / 2f
    val raw = ((d.x * n.x + d.y * n.y) / (chord / 2f)).coerceIn(-1f, 1f)
    val size = abs(raw)
    val snapped = when {
        size < 0.12f -> 0f
        abs(size - QUARTER_BULGE) < 0.1f -> QUARTER_BULGE
        size > 0.85f -> 1f
        else -> size
    }
    return if (raw < 0f) -snapped else snapped
}

/** Cubic pieces (control, control, end) that draw the arc from [a] to [b]. */
private fun arcPieces(a: Offset, b: Offset, bulge: Float): List<Triple<Offset, Offset, Offset>> {
    val chord = (b - a).getDistance()
    val n = normalOf(a, b)
    val mid = (a + b) / 2f
    val top = mid + n * (bulge * chord / 2f)
    val r = chord * (1f + bulge * bulge) / (4f * abs(bulge))
    val center = top - n * (if (bulge > 0f) r else -r)
    fun angle(p: Offset) = atan2((p.y - center.y).toDouble(), (p.x - center.x).toDouble())
    var half = angle(top) - angle(a)
    while (half > PI) half -= 2 * PI
    while (half <= -PI) half += 2 * PI
    val sweep = 4.0 * atan(abs(bulge).toDouble()) * (if (half < 0) -1.0 else 1.0)
    val count = ceil(abs(sweep) / (PI / 2) - 1e-6).toInt().coerceAtLeast(1)
    val step = sweep / count
    val k = (4.0 / 3.0 * tan(step / 4.0)).toFloat()
    val radius = sqrt((a - center).getDistanceSquared())
    val start = angle(a)
    return (0 until count).map { i ->
        val t0 = start + step * i
        val t1 = start + step * (i + 1)
        val p0 = center + Offset(cos(t0).toFloat(), sin(t0).toFloat()) * radius
        val p1 = if (i == count - 1) b else center + Offset(cos(t1).toFloat(), sin(t1).toFloat()) * radius
        val c1 = p0 + Offset(-sin(t0).toFloat(), cos(t0).toFloat()) * (radius * k)
        val c2 = p1 - Offset(-sin(t1).toFloat(), cos(t1).toFloat()) * (radius * k)
        Triple(c1, c2, p1)
    }
}

/** Corner styles of the dot grid: 0 sharp (square), 1 quarter circle, 2 half circle. */
val BOARD_CORNER_NAMES = listOf("مربعة", "ربع دائرة", "نصف دائرة")

/** The corner cut, as a share of the shorter side: the least, the most and the usual one. */
const val BOARD_CUT_MIN = 0.1f
const val BOARD_CUT_MAX = 0.5f
const val BOARD_CUT_DEFAULT = 0.4f

/**
 * Rounds every corner between two straight segments: the corner is cut at [cut] of the shorter side (40% usually) and the cut is
 * an arc, a tangent quarter-style fillet (style 1) or a half circle (style 2). Returns new points, bulges and closing bulge.
 */
fun roundBoardCorners(
    points: List<Offset>,
    bulges: List<Float>,
    closed: Boolean,
    closing: Float,
    style: Int,
    cut: Float = BOARD_CUT_DEFAULT,
): Triple<List<Offset>, List<Float>, Float> {
    val n = points.size
    if (style !in 1..2 || n < 3) return Triple(points, bulges, closing)
    fun out(i: Int): Float = if (i == n - 1) closing else bulges.getOrElse(i) { 0f }
    val pts = ArrayList<Offset>()
    val bl = ArrayList<Float>()
    for (i in 0 until n) {
        val corner = closed || i in 1 until n - 1
        val prevI = (i - 1 + n) % n
        val nextI = (i + 1) % n
        val p = points[i]
        if (corner && abs(out(prevI)) < 1e-4f && abs(out(i)) < 1e-4f) {
            val toPrev = points[prevI] - p
            val toNext = points[nextI] - p
            val lp = toPrev.getDistance()
            val ln = toNext.getDistance()
            if (lp > 1e-3f && ln > 1e-3f) {
                val u = toPrev / lp
                val v = toNext / ln
                val cross = u.x * v.y - u.y * v.x
                val dot = u.x * v.x + u.y * v.y
                if (abs(cross) > 1e-3f) {
                    val d = cut.coerceIn(BOARD_CUT_MIN, BOARD_CUT_MAX) * min(lp, ln)
                    val a = p + u * d
                    val b = p + v * d
                    val turn = PI - acos(dot.coerceIn(-1f, 1f).toDouble())
                    val size = if (style == 1) tan(turn / 4).toFloat() else 1f
                    val side = p - (a + b) / 2f
                    val nrm = normalOf(a, b)
                    val sign = if (nrm.x * side.x + nrm.y * side.y >= 0f) 1f else -1f
                    pts.add(a)
                    bl.add(sign * size)
                    pts.add(b)
                    bl.add(out(i))
                    continue
                }
            }
        }
        pts.add(p)
        bl.add(out(i))
    }
    return Triple(pts, bl.dropLast(1), bl.last())
}

/** bulges[i] belongs to the segment from points[i]; the closing segment uses [closing]. */
fun boardContour(points: List<Offset>, bulges: List<Float>, closed: Boolean, closing: Float): Contour {
    val list = ArrayList<Anchor>()
    if (points.isEmpty()) return Contour(list, closed)
    list.add(Anchor.corner(points[0]))
    val segments = if (closed) points.size else points.size - 1
    for (i in 0 until segments) {
        val a = points[i]
        val b = points[(i + 1) % points.size]
        val bulge = if (i == points.size - 1) closing else bulges.getOrElse(i) { 0f }
        if (abs(bulge) < 1e-4f) {
            list.add(Anchor.corner(b))
        } else {
            for ((c1, c2, end) in arcPieces(a, b, bulge)) {
                list[list.size - 1] = list.last().copy(hOut = c1)
                list.add(Anchor(end, c2, end))
            }
        }
    }
    if (closed && list.size > 1) {
        // The last anchor repeats the first one: keep only its incoming handle.
        val last = list.removeAt(list.size - 1)
        list[0] = list[0].copy(hIn = last.hIn)
    }
    return Contour(markSmooth(list), closed)
}
