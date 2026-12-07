package com.marlin.app

import androidx.compose.ui.geometry.Offset
import kotlin.math.acos
import kotlin.math.min
import kotlin.math.tan
import android.graphics.Path as APath
import android.graphics.PathIterator as APathIterator

/** Joins that turn more than this are treated as corners. */
private val CORNER_ANGLE = Math.toRadians(20.0).toFloat()
private val MAX_ANGLE = Math.toRadians(170.0).toFloat()

/** Each corner may use at most this share of the edge next to it. */
private const val EDGE_SHARE = 0.48f

private fun mix(a: Offset, b: Offset, t: Float) = a + (b - a) * t

private fun unit(v: Offset): Offset {
    val len = v.getDistance()
    return if (len < 1e-5f) Offset.Zero else v / len
}

private class Cubic(val p0: Offset, val p1: Offset, val p2: Offset, val p3: Offset) {
    fun at(t: Float): Offset {
        val a = mix(p0, p1, t)
        val b = mix(p1, p2, t)
        val c = mix(p2, p3, t)
        return mix(mix(a, b, t), mix(b, c, t), t)
    }

    fun split(t: Float): Pair<Cubic, Cubic> {
        val a = mix(p0, p1, t)
        val b = mix(p1, p2, t)
        val c = mix(p2, p3, t)
        val d = mix(a, b, t)
        val e = mix(b, c, t)
        val m = mix(d, e, t)
        return Cubic(p0, a, d, m) to Cubic(m, e, c, p3)
    }

    private val lengths: FloatArray by lazy {
        val out = FloatArray(33)
        var prev = p0
        for (i in 1..32) {
            val p = at(i / 32f)
            out[i] = out[i - 1] + (p - prev).getDistance()
            prev = p
        }
        out
    }

    val length: Float get() = lengths[32]

    fun tAt(s: Float): Float {
        if (s <= 0f) return 0f
        if (s >= length) return 1f
        var i = 1
        while (lengths[i] < s) i++
        val span = lengths[i] - lengths[i - 1]
        val f = if (span > 0f) (s - lengths[i - 1]) / span else 0f
        return (i - 1 + f) / 32f
    }

    fun part(from: Float, to: Float): Cubic {
        val head = if (to < 1f) split(to).first else this
        return if (from > 0f) head.split((from / to).coerceIn(0f, 1f)).second else head
    }

    val startTangent: Offset
        get() = unit(listOf(p1, p2, p3).map { it - p0 }.firstOrNull { it.getDistance() > 1e-3f } ?: Offset.Zero)

    val endTangent: Offset
        get() = unit(listOf(p2, p1, p0).map { p3 - it }.firstOrNull { it.getDistance() > 1e-3f } ?: Offset.Zero)
}

private fun line(a: Offset, b: Offset) = Cubic(a, mix(a, b, 1f / 3f), mix(a, b, 2f / 3f), b)

private fun parse(path: APath): List<List<Cubic>> {
    val contours = mutableListOf<List<Cubic>>()
    var current = mutableListOf<Cubic>()
    var start = Offset.Zero
    var last = Offset.Zero
    val pts = FloatArray(8)
    val iterator = path.getPathIterator()

    fun point(i: Int) = Offset(pts[i * 2], pts[i * 2 + 1])
    fun add(c: Cubic) {
        // Drop the microscopic segments that boolean operations can leave behind.
        val size = maxOf(
            (c.p1 - c.p0).getDistance(), (c.p2 - c.p0).getDistance(), (c.p3 - c.p0).getDistance(),
        )
        if (size > 0.05f) current.add(c)
        last = c.p3
    }
    fun finish() {
        if (current.isNotEmpty()) contours.add(current)
        current = mutableListOf()
    }

    while (true) {
        when (iterator.next(pts, 0)) {
            APathIterator.VERB_MOVE -> {
                finish()
                start = point(0)
                last = start
            }
            APathIterator.VERB_LINE -> add(line(point(0), point(1)))
            APathIterator.VERB_QUAD -> {
                val a = point(0)
                val m = point(1)
                val b = point(2)
                add(Cubic(a, mix(a, m, 2f / 3f), mix(b, m, 2f / 3f), b))
            }
            APathIterator.VERB_CONIC -> {
                val a = point(0)
                val m = point(1)
                val b = point(2)
                val w = pts[6]
                val k = 4f * w / (3f * (1f + w))
                add(Cubic(a, mix(a, m, k), mix(b, m, k), b))
            }
            APathIterator.VERB_CUBIC -> add(Cubic(point(0), point(1), point(2), point(3)))
            APathIterator.VERB_CLOSE -> {
                if ((last - start).getDistance() > 0.05f) add(line(last, start))
                finish()
                last = start
            }
            else -> break
        }
    }
    finish()
    return contours
}

private fun turn(prev: Cubic, next: Cubic): Float {
    val a = prev.endTangent
    val b = next.startTangent
    return acos((a.x * b.x + a.y * b.y).coerceIn(-1f, 1f))
}

/** Indices of the segments that begin at a corner. */
private fun cornerStarts(c: List<Cubic>): List<Int> =
    c.indices.filter { turn(c[(it + c.size - 1) % c.size], c[it]) > CORNER_ANGLE }

/**
 * A corner of an outline. [u] and [v] are the unit directions of its two sides leaving it and
 * [side] is the shorter of those two edges (zero when unknown).
 */
class Corner(
    val at: Offset,
    val maxRadius: Float,
    val u: Offset = Offset.Zero,
    val v: Offset = Offset.Zero,
    val side: Float = 0f,
)

/** The stretches of outline between one corner and the next. */
private fun runs(c: List<Cubic>, starts: List<Int>): List<List<Cubic>> = starts.indices.map { k ->
    val from = starts[k]
    var count = (starts[(k + 1) % starts.size] - from + c.size) % c.size
    if (count == 0) count = c.size
    List(count) { c[(from + it) % c.size] }
}

private fun length(run: List<Cubic>) = run.fold(0f) { sum, c -> sum + c.length }

private fun halfTan(prev: List<Cubic>, next: List<Cubic>): Float =
    tan(min(turn(prev.last(), next.first()), MAX_ANGLE) / 2f)

fun findCorners(path: APath): List<Corner> = parse(path).flatMap { contour ->
    val starts = cornerStarts(contour)
    val r = runs(contour, starts)
    r.indices.map { k ->
        val prev = r[(k + r.size - 1) % r.size]
        val reach = EDGE_SHARE * min(length(prev), length(r[k]))
        Corner(
            r[k].first().p0,
            reach / halfTan(prev, r[k]),
            u = prev.last().endTangent * -1f,
            v = r[k].first().startTangent,
            side = min(length(prev), length(r[k])),
        )
    }
}

private fun trim(run: List<Cubic>, from: Float, to: Float): List<Cubic> {
    val out = mutableListOf<Cubic>()
    var s = 0f
    for (c in run) {
        val len = c.length
        val a = (from - s).coerceAtLeast(0f)
        val b = (to - s).coerceAtMost(len)
        if (b - a > 1e-3f) out.add(c.part(c.tAt(a), c.tAt(b)))
        s += len
    }
    return out
}

private fun APath.add(c: Cubic) = cubicTo(c.p1.x, c.p1.y, c.p2.x, c.p2.y, c.p3.x, c.p3.y)

/** How a corner is cut: a rounded arc, a straight bevel, or an arc cut into the shape. */
enum class CornerKind(val label: String) {
    Round("مدوّرة"),
    Chamfer("مقطوعة"),
    Inverted("مقعّرة"),
}

/** The arc from [p] to [q] centred on the corner [vertex]; [turn] is how far the outline turns there. */
private fun invertedArc(p: Offset, q: Offset, vertex: Offset, turn: Float): Cubic {
    val theta = Math.PI.toFloat() - turn
    val radius = (p - vertex).getDistance()
    val handle = 4f / 3f * tan(theta / 4f) * radius
    // The handle is square to the radius and leans toward the other end of the arc.
    fun side(from: Offset, toward: Offset): Offset {
        val radial = unit(from - vertex)
        val t = Offset(-radial.y, radial.x)
        val d = toward - from
        return if (d.x * t.x + d.y * t.y >= 0f) t else t * -1f
    }
    return Cubic(p, p + side(p, q) * handle, q + side(q, p) * handle, q)
}

/** radii maps a corner index (in findCorners order) to its radius; [kind] is how each corner is cut. */
fun roundCorners(
    path: APath,
    radii: Map<Int, Float>,
    kind: CornerKind = CornerKind.Round,
    kinds: Map<Int, CornerKind> = emptyMap(),
): APath {
    val out = APath()
    out.fillType = path.fillType
    var first = 0
    for (contour in parse(path)) {
        val starts = cornerStarts(contour)
        if (starts.isEmpty()) {
            out.moveTo(contour[0].p0.x, contour[0].p0.y)
            contour.forEach { out.add(it) }
            out.close()
            continue
        }
        val r = runs(contour, starts)
        val n = r.size
        val lengths = r.map { length(it) }
        // How far each corner cuts into its two edges.
        val cut = List(n) { k ->
            val prev = (k + n - 1) % n
            val radius = radii[first + k] ?: 0f
            min(radius * halfTan(r[prev], r[k]), EDGE_SHARE * min(lengths[prev], lengths[k]))
        }
        val trimmed = List(n) { k -> trim(r[k], cut[k], lengths[k] - cut[(k + 1) % n]) }
        val start = trimmed[0].firstOrNull()?.p0 ?: r[0].first().p0
        out.moveTo(start.x, start.y)
        for (k in 0 until n) {
            trimmed[k].forEach { out.add(it) }
            val next = (k + 1) % n
            if (cut[next] <= 0f) continue
            val before = trimmed[k].lastOrNull() ?: continue
            val after = trimmed[next].firstOrNull() ?: continue
            val angle = min(turn(r[k].last(), r[next].first()), MAX_ANGLE)
            val p = before.p3
            val q = after.p0
            when (kinds[first + next] ?: kind) {
                CornerKind.Round -> {
                    val arc = cut[next] / tan(angle / 2f)
                    val handle = 4f / 3f * tan(angle / 4f) * arc
                    out.add(Cubic(p, p + before.endTangent * handle, q - after.startTangent * handle, q))
                }
                CornerKind.Chamfer -> out.lineTo(q.x, q.y)
                CornerKind.Inverted -> out.add(invertedArc(p, q, r[next].first().p0, angle))
            }
        }
        out.close()
        first += n
    }
    return out
}
