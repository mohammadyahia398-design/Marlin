package com.marlin.app

import androidx.compose.ui.geometry.Offset
import java.util.Random
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

private const val TINY = 1e-6f

/** How many pieces each segment is cut into before a twist, so straight sides can bend. */
private const val TWIST_PARTS = 10

private fun centerOf(c: Contour): Offset {
    var x = 0f
    var y = 0f
    for (a in c.anchors) {
        x += a.p.x
        y += a.p.y
    }
    val n = max(c.anchors.size, 1)
    return Offset(x / n, y / n)
}

private fun Bezier.tangent(t: Float): Offset {
    val u = 1f - t
    val d = (p1 - p0) * (3f * u * u) + (p2 - p1) * (6f * u * t) + (p3 - p2) * (3f * t * t)
    if (d.getDistance() > TINY) return d
    val e = p3 - p0
    return if (e.getDistance() > TINY) e else Offset(1f, 0f)
}

private fun Bezier.normal(t: Float): Offset {
    val d = tangent(t)
    val l = d.getDistance()
    return Offset(-d.y / l, d.x / l)
}

/** Every point gets handles along the line between its neighbours, [f] times a third of the gap. */
private fun smoothList(list: List<Anchor>, closed: Boolean, f: Float): List<Anchor> {
    val n = list.size
    return list.mapIndexed { i, a ->
        val prev = if (i > 0) list[i - 1].p else if (closed) list[n - 1].p else null
        val next = if (i + 1 < n) list[i + 1].p else if (closed) list[0].p else null
        val pp = prev ?: a.p
        val nn = next ?: a.p
        val dir = nn - pp
        val l = dir.getDistance()
        if (l <= TINY) {
            Anchor.corner(a.p)
        } else {
            val u = dir / l
            Anchor(
                a.p,
                a.p - u * ((a.p - pp).getDistance() / 3f * f),
                a.p + u * ((nn - a.p).getDistance() / 3f * f),
                true,
            )
        }
    }
}

/** Positive [percent] inflates the outline into a pillow; negative pinches it into a star. */
fun puckerBloat(cs: List<Contour>, percent: Float): List<Contour> {
    val k = (percent / 100f).coerceIn(-1f, 1f)
    return cs.map { c ->
        val m = centerOf(c)
        fun at(q: Offset, f: Float) = m + (q - m) * f
        c.copy(
            anchors = c.anchors.map { a ->
                Anchor(at(a.p, 1f - 0.3f * k), at(a.hIn, 1f + 0.6f * k), at(a.hOut, 1f + 0.6f * k), false)
            },
        )
    }
}

/** A wave along every segment: [ridges] peaks of height [size], alternating sides. */
fun zigZag(cs: List<Contour>, size: Float, ridges: Int, smooth: Boolean): List<Contour> = cs.map { c ->
    val n = c.anchors.size
    if (c.segmentCount == 0) {
        c
    } else {
        val out = ArrayList<Anchor>()
        var sign = 1f
        for (i in 0 until c.segmentCount) {
            val seg = c.segment(i)
            out.add(Anchor.corner(c.anchors[i % n].p))
            for (j in 0 until ridges) {
                val t = (j + 0.5f) / ridges
                out.add(Anchor.corner(seg.at(t) + seg.normal(t) * (size * sign)))
                sign = -sign
            }
        }
        if (!c.closed) out.add(Anchor.corner(c.anchors.last().p))
        Contour(if (smooth) smoothList(out, c.closed, 1f) else out, c.closed)
    }
}

/** Every point, and [detail] extra points on each segment, moves a random distance up to [size]. */
fun roughen(cs: List<Contour>, size: Float, detail: Int, smooth: Boolean, seed: Int): List<Contour> {
    val rnd = Random(seed.toLong())
    return cs.map { c ->
        if (c.segmentCount == 0) {
            c
        } else {
            val pts = ArrayList<Offset>()
            for (i in 0 until c.segmentCount) {
                val seg = c.segment(i)
                for (j in 0..detail) pts.add(seg.at(j / (detail + 1f)))
            }
            if (!c.closed) pts.add(c.anchors.last().p)
            val out = pts.map { q ->
                val ang = rnd.nextFloat() * 2f * PI.toFloat()
                val r = rnd.nextFloat() * size
                Anchor.corner(Offset(q.x + cos(ang) * r, q.y + sin(ang) * r))
            }
            Contour(if (smooth) smoothList(out, c.closed, 1f) else out, c.closed)
        }
    }
}

/** Splits every segment into [parts] pieces without changing its curve. */
internal fun subdivided(c: Contour, parts: Int): Contour {
    val n = c.anchors.size
    if (c.segmentCount == 0) return c
    val out = ArrayList<Anchor>()
    var pendingIn: Offset? = null
    for (i in 0 until c.segmentCount) {
        val a = c.anchors[i % n]
        val b = c.anchors[(i + 1) % n]
        val line = !a.hasOut && !b.hasIn
        val pieces = ArrayList<Bezier>()
        var rest = c.segment(i)
        for (k in 0 until parts - 1) {
            val (l, r) = rest.split(1f / (parts - k))
            pieces.add(l)
            rest = r
        }
        pieces.add(rest)
        out.add(a.copy(hIn = pendingIn ?: a.hIn, hOut = if (line) a.p else pieces[0].p1))
        for (k in 1 until pieces.size) {
            val prev = pieces[k - 1]
            val next = pieces[k]
            out.add(if (line) Anchor.corner(next.p0) else Anchor(next.p0, prev.p2, next.p1, true))
        }
        pendingIn = if (line) b.p else rest.p2
    }
    if (c.closed) {
        out[0] = out[0].copy(hIn = pendingIn ?: out[0].hIn)
    } else {
        out.add(c.anchors.last().copy(hIn = pendingIn ?: c.anchors.last().hIn))
    }
    return Contour(out, c.closed)
}

/** Turns the drawing around its centre: the middle by the full [degrees], the edge not at all. */
fun twist(cs: List<Contour>, degrees: Float): List<Contour> {
    val pts = cs.flatMap { c -> c.anchors.map { it.p } }
    if (pts.isEmpty()) return cs
    val m = Offset(
        (pts.minOf { it.x } + pts.maxOf { it.x }) / 2f,
        (pts.minOf { it.y } + pts.maxOf { it.y }) / 2f,
    )
    val reach = max(pts.maxOf { (it - m).getDistance() }, 1f)
    fun turn(q: Offset): Offset {
        val d = q - m
        val r = d.getDistance()
        val a = Math.toRadians((degrees * (1f - min(r / reach, 1f))).toDouble())
        val cosA = cos(a).toFloat()
        val sinA = sin(a).toFloat()
        return Offset(m.x + d.x * cosA - d.y * sinA, m.y + d.x * sinA + d.y * cosA)
    }
    return cs.map { c ->
        val sub = subdivided(c, TWIST_PARTS)
        sub.copy(anchors = sub.anchors.map { Anchor(turn(it.p), turn(it.hIn), turn(it.hOut), it.smooth) })
    }
}

/** How many pieces each segment is cut into before an envelope, so straight sides can bend. */
private const val ENVELOPE_PARTS = 12

/**
 * Bends the drawing like an envelope. [style]: 1 arc, 2 flag, 3 bulge, 4 perspective, 5 wave; 6 and up: [warpStylePoint].
 * [bend] is the main amount, [hDist] and [vDist] add a shear along each axis (all in percent).
 */
fun envelope(cs: List<Contour>, style: Int, bend: Float, hDist: Float, vDist: Float): List<Contour> {
    val pts = cs.flatMap { c -> c.anchors.map { it.p } }
    if (pts.isEmpty()) return cs
    val x0 = pts.minOf { it.x }
    val x1 = pts.maxOf { it.x }
    val y0 = pts.minOf { it.y }
    val y1 = pts.maxOf { it.y }
    val cx = (x0 + x1) / 2f
    val cy = (y0 + y1) / 2f
    val hw = max((x1 - x0) / 2f, 1f)
    val hh = max((y1 - y0) / 2f, 1f)
    val k = bend / 100f
    val kh = hDist / 100f
    val kv = vDist / 100f
    fun warp(q: Offset): Offset {
        val u = ((q.x - cx) / hw).coerceIn(-1.5f, 1.5f)
        val v = ((q.y - cy) / hh).coerceIn(-1.5f, 1.5f)
        var x = q.x
        var y = q.y
        when (style) {
            in WARP_EXTRA_FIRST..Int.MAX_VALUE -> {
                val (nx, ny) = warpStylePoint(style, k, hh / hw, (q.x - cx) / hw, (q.y - cy) / hh)
                x = cx + nx * hw
                y = cy + ny * hh
            }
            1 -> y -= k * hh * cos(u.coerceIn(-1f, 1f) * (PI / 2.0).toFloat())
            2 -> y += k * hh * sin(u * PI.toFloat())
            5 -> y += k * hh * 0.6f * sin(u * 2f * PI.toFloat())
            3 -> {
                x = cx + (q.x - cx) * (1f + 0.5f * k * (1f - min(v * v, 1f)))
                y = cy + (q.y - cy) * (1f + 0.5f * k * (1f - min(u * u, 1f)))
            }
            else -> x = cx + (q.x - cx) * (1f + 0.5f * k * v)
        }
        x += kh * hw * v
        y += kv * hh * u
        return Offset(x, y)
    }
    return cs.map { c ->
        val sub = subdivided(c, ENVELOPE_PARTS)
        sub.copy(anchors = sub.anchors.map { Anchor(warp(it.p), warp(it.hIn), warp(it.hOut), it.smooth) })
    }
}

/**
 * Tilts the drawing in depth like a perspective grid. Each value (percent of the size) pulls two corners
 * of the drawing's box inward: [top] and [bottom] along the horizontal edges, [left] and [right] along the
 * vertical ones. A negative value pushes them outward.
 */
fun perspective(cs: List<Contour>, top: Float, bottom: Float, left: Float, right: Float): List<Contour> {
    val pts = cs.flatMap { c -> c.anchors.map { it.p } }
    if (pts.isEmpty()) return cs
    val x0 = pts.minOf { it.x }
    val x1 = pts.maxOf { it.x }
    val y0 = pts.minOf { it.y }
    val y1 = pts.maxOf { it.y }
    val w = max(x1 - x0, 1f)
    val h = max(y1 - y0, 1f)
    val kt = top / 100f
    val kb = bottom / 100f
    val kl = left / 100f
    val kr = right / 100f
    // The box corners move to the corners of a quadrilateral: top-left, top-right, bottom-right, bottom-left.
    val c0 = Offset(x0 + w * kt, y0 + h * kl)
    val c1 = Offset(x1 - w * kt, y0 + h * kr)
    val c2 = Offset(x1 - w * kb, y1 - h * kr)
    val c3 = Offset(x0 + w * kb, y1 - h * kl)
    val dx1 = c1.x - c2.x
    val dx2 = c3.x - c2.x
    val dx3 = c0.x - c1.x + c2.x - c3.x
    val dy1 = c1.y - c2.y
    val dy2 = c3.y - c2.y
    val dy3 = c0.y - c1.y + c2.y - c3.y
    val den = dx1 * dy2 - dy1 * dx2
    val flat = abs(den) < TINY || (abs(dx3) < TINY && abs(dy3) < TINY)
    val g = if (flat) 0f else (dx3 * dy2 - dy3 * dx2) / den
    val k = if (flat) 0f else (dx1 * dy3 - dy1 * dx3) / den
    val a = c1.x - c0.x + g * c1.x
    val b = c3.x - c0.x + k * c3.x
    val d = c1.y - c0.y + g * c1.y
    val e = c3.y - c0.y + k * c3.y
    fun warp(q: Offset): Offset {
        val u = (q.x - x0) / w
        val v = (q.y - y0) / h
        val z = g * u + k * v + 1f
        if (abs(z) < 1e-3f) return q
        return Offset((a * u + b * v + c0.x) / z, (d * u + e * v + c0.y) / z)
    }
    return cs.map { c ->
        val sub = subdivided(c, ENVELOPE_PARTS)
        sub.copy(anchors = sub.anchors.map { Anchor(warp(it.p), warp(it.hIn), warp(it.hOut), it.smooth) })
    }
}

/** Every point gets smooth handles; [strength] 100 is the full smoothing, 0 leaves straight sides. */
fun smoothContours(cs: List<Contour>, strength: Float): List<Contour> {
    val f = (strength / 100f).coerceIn(0f, 1.5f)
    return cs.map { c -> c.copy(anchors = smoothList(c.anchors, c.closed, f)) }
}

/** A closed contour cut open at anchor [i]: a path that starts and ends there. Null if already open. */
fun cutAt(c: Contour, i: Int): Contour? {
    if (!c.closed) return null
    val n = c.anchors.size
    val first = c.anchors[i]
    val rest = (1 until n).map { c.anchors[(i + it) % n] }
    return Contour(
        listOf(first.copy(hIn = first.p, smooth = false)) + rest + first.copy(hOut = first.p, smooth = false),
        false,
    )
}

/** Two neighbouring anchors become one at their middle; null when they are not neighbours. */
fun joinAdjacent(c: Contour, i: Int, j: Int): Contour? {
    val n = c.anchors.size
    if (i == j || n < (if (c.closed) 4 else 3)) return null
    val (first, second) = when {
        (i + 1) % n == j && (c.closed || i + 1 < n) -> i to j
        (j + 1) % n == i && (c.closed || j + 1 < n) -> j to i
        else -> return null
    }
    val a = c.anchors[first]
    val b = c.anchors[second]
    val m = (a.p + b.p) / 2f
    val merged = Anchor(m, a.hIn + (m - a.p), b.hOut + (m - b.p), false)
    val list = c.anchors.toMutableList()
    list[first] = merged
    list.removeAt(second)
    return Contour(list, c.closed)
}

/** One path effect: its dialog title, the name used in messages (both string ids), and its number fields. */
class EffectSpec(
    val key: String,
    val titleRes: Int,
    val nameRes: Int,
    val labelRes: List<Int>,
    val initial: List<String>,
    val choices: Map<Int, List<NumberChoice>> = emptyMap(),
)

val EFFECTS = listOf(
    EffectSpec(
        "smooth", R.string.effect_smooth_title, R.string.effect_smooth_name,
        listOf(R.string.effect_smooth_strength),
        listOf("100"),
    ),
    EffectSpec(
        "pucker", R.string.effect_pucker_title, R.string.effect_pucker_name,
        listOf(R.string.effect_pucker_amount),
        listOf("30"),
    ),
    EffectSpec(
        "zigzag", R.string.effect_zigzag_title, R.string.effect_zigzag_name,
        listOf(R.string.effect_size, R.string.effect_zigzag_count, R.string.effect_corners),
        listOf("8", "4", "0"),
        mapOf(2 to CHOICE_CORNERS_SHARP_SMOOTH),
    ),
    EffectSpec(
        "roughen", R.string.effect_roughen_title, R.string.effect_roughen_name,
        listOf(R.string.effect_size, R.string.effect_roughen_detail, R.string.effect_corners, R.string.effect_roughen_seed),
        listOf("4", "2", "0", "1"),
        mapOf(2 to CHOICE_CORNERS_SHARP_SMOOTH),
    ),
    EffectSpec(
        "twist", R.string.effect_twist_title, R.string.effect_twist_name,
        listOf(R.string.effect_twist_angle),
        listOf("90"),
    ),
    EffectSpec(
        "envelope", R.string.effect_envelope_title, R.string.effect_envelope_name,
        listOf(R.string.effect_envelope_style, R.string.effect_envelope_bend, R.string.effect_envelope_skew_h, R.string.effect_envelope_skew_v),
        listOf("1", "50", "0", "0"),
    ),
    EffectSpec(
        "perspective", R.string.effect_perspective_title, R.string.effect_perspective_name,
        listOf(R.string.effect_perspective_top, R.string.effect_perspective_bottom, R.string.effect_perspective_left, R.string.effect_perspective_right),
        listOf("30", "0", "0", "0"),
    ),
)

fun effectSpec(key: String): EffectSpec? = EFFECTS.firstOrNull { it.key == key }

/** Runs the effect [key] with the dialog numbers [v]; null when the key or the numbers do not fit. */
fun runEffect(key: String, v: List<Float>, cs: List<Contour>): List<Contour>? {
    val n = effectSpec(key)?.labelRes?.size ?: return null
    if (v.size < n) return null
    return when (key) {
        "smooth" -> smoothContours(cs, v[0].coerceIn(0f, 150f))
        "pucker" -> puckerBloat(cs, v[0].coerceIn(-100f, 100f))
        "zigzag" -> zigZag(cs, abs(v[0]).coerceIn(0.5f, 200f), v[1].toInt().coerceIn(1, 30), v[2] >= 0.5f)
        "roughen" -> roughen(
            cs, abs(v[0]).coerceIn(0.5f, 100f), v[1].toInt().coerceIn(1, 20), v[2] >= 0.5f, v[3].toInt(),
        )
        "twist" -> twist(cs, v[0].coerceIn(-720f, 720f))
        "envelope" -> envelope(
            cs, v[0].toInt().coerceIn(1, 4), v[1].coerceIn(-100f, 100f),
            v[2].coerceIn(-100f, 100f), v[3].coerceIn(-100f, 100f),
        )
        "perspective" -> perspective(
            cs, v[0].coerceIn(-45f, 45f), v[1].coerceIn(-45f, 45f),
            v[2].coerceIn(-45f, 45f), v[3].coerceIn(-45f, 45f),
        )
        else -> null
    }
}
