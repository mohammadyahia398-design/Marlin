package com.marlin.app

import androidx.compose.ui.geometry.Offset
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/**
 * Warp, Twirl, Pucker, Bloat, Scallop, Crystallize and Wrinkle brushes. Moved from vectorcraft `tools/src/distort/liquify.rs`
 * (`dabs`, `subdivide`, `displace`, `apply_dab`): a round brush, the falloff (1 - r^2)^2,
 * deterministic noise from a hash of the dab and anchor numbers. Defaults are vectorcraft's:
 * intensity 0.5, complexity 1, detail 2, twirl rate 40, simplify 50, wrinkle horizontal 0 and
 * vertical 1, all of anchors and handles affected. Simplify (`simplify` in liquify.rs) applies to
 * Warp, Twirl, Pucker and Bloat only. Holding the brush still (`holds`) is not ported.
 */
enum class LiquifyKind {
    Warp, Twirl, Pucker, Bloat, Scallop, Crystallize, Wrinkle;

    val simplifies: Boolean get() = this == Warp || this == Twirl || this == Pucker || this == Bloat
}

private const val LQ_INTENSITY = 0.5f
private const val LQ_COMPLEXITY = 1f
private const val LQ_DETAIL = 2f
private const val LQ_HORIZONTAL = 0f
private const val LQ_VERTICAL = 1f
private const val LQ_RATE = 40f
private const val LQ_SIMPLIFY = 50f
private const val LQ_MAX_ANCHORS = 6000

private fun lqHash(x0: Long): Long {
    var x = x0 + 0x9e3779b97f4a7c15UL.toLong()
    x = (x xor (x ushr 30)) * 0xbf58476d1ce4e5b9UL.toLong()
    x = (x xor (x ushr 27)) * 0x94d049bb133111ebUL.toLong()
    return x xor (x ushr 31)
}

/** Deterministic noise in [-1, 1]. */
private fun lqNoise(a: Long, b: Long, c: Long): Float {
    val h = lqHash(a * 0x100000001b3L xor lqHash(b * 31L xor lqHash(c)))
    return ((h ushr 11).toDouble() / (1L shl 53).toDouble() * 2.0 - 1.0).toFloat()
}

private class LqBrush(val kind: LiquifyKind, val diameter: Float) {
    val r: Float get() = diameter / 2f
    val spacingDab: Float get() = max(r * 0.2f, 0.5f)
    val spacingDetail: Float
        get() {
            val extra = if (kind.simplifies) 1f else 1f + LQ_COMPLEXITY * 0.5f
            return max(r * 2f / (LQ_DETAIL * 2f + 1f) / extra, 0.5f)
        }

    fun falloff(c: Offset, q: Offset): Float {
        val d = q - c
        val r2 = (d.x / r) * (d.x / r) + (d.y / r) * (d.y / r)
        return if (r2 >= 1f) 0f else (1f - r2).pow(2)
    }

    fun inBox(c: Offset, q: Offset): Boolean = abs(q.x - c.x) <= r && abs(q.y - c.y) <= r
}

/** Stroke points resampled into dabs [spacing] apart; the first point is always a dab. */
private fun lqDabs(line: List<Offset>, spacing: Float): List<Offset> {
    val out = mutableListOf<Offset>()
    if (line.isEmpty()) return out
    out.add(line[0])
    var carry = 0f
    var last = line[0]
    for (i in 1 until line.size) {
        val a = line[i - 1]
        val b = line[i]
        val len = (b - a).getDistance()
        if (len < 1e-6f) continue
        var s = spacing - carry
        while (s <= len) {
            val p = a + (b - a) * (s / len)
            out.add(p)
            last = p
            s += spacing
        }
        carry = len - (s - spacing)
    }
    val end = line.last()
    if ((end - last).getDistance() > spacing * 0.25f) out.add(end)
    return out
}

private fun lqBounds(b: Bezier): FloatArray = floatArrayOf(
    min(min(b.p0.x, b.p1.x), min(b.p2.x, b.p3.x)), min(min(b.p0.y, b.p1.y), min(b.p2.y, b.p3.y)),
    max(max(b.p0.x, b.p1.x), max(b.p2.x, b.p3.x)), max(max(b.p0.y, b.p1.y), max(b.p2.y, b.p3.y)),
)

private fun lqArcLen(b: Bezier): Float {
    var len = 0f
    var prev = b.p0
    for (i in 1..16) {
        val p = b.at(i / 16f)
        len += (p - prev).getDistance()
        prev = p
    }
    return len
}

/** Splits the segments the brush at [c] touches until they are at most [spacing] long. */
private fun lqSubdivide(c0: Contour, br: LqBrush, c: Offset, spacing: Float): Contour {
    var cont = c0
    var seg = 0
    while (seg < cont.segmentCount) {
        if (cont.anchors.size >= LQ_MAX_ANCHORS) return cont
        val cub = cont.segment(seg)
        val bb = lqBounds(cub)
        val touched = bb[2] >= c.x - br.r && bb[0] <= c.x + br.r && bb[3] >= c.y - br.r && bb[1] <= c.y + br.r
        if (!touched || (0..8).none { br.falloff(c, cub.at(it / 8f)) > 0f }) {
            seg++
            continue
        }
        val k = min(ceil(lqArcLen(cub) / spacing).toInt(), LQ_MAX_ANCHORS - cont.anchors.size + 1)
        if (k <= 1) {
            seg++
            continue
        }
        val n = cont.anchors.size
        if (cont.isLine(seg)) {
            val i0 = seg % n
            val i1 = (seg + 1) % n
            val a = cont.anchors[i0].p
            val b = cont.anchors[i1].p
            cont = cont.replace(i0, cont.anchors[i0].copy(hOut = a + (b - a) * (1f / 3f)))
            cont = cont.replace(i1, cont.anchors[i1].copy(hIn = a + (b - a) * (2f / 3f)))
        }
        var cur = seg
        for (j in 0 until k - 1) {
            val t = 1f / (k - j)
            cur = cont.inserted(cur, t).let { cont = it.first; it.second }
        }
        seg = cur + 1
    }
    return cont
}

private fun lqRot(v: Offset, phi: Float): Offset {
    val s = sin(phi)
    val co = cos(phi)
    return Offset(v.x * co - v.y * s, v.x * s + v.y * co)
}

/** Displaces one point; [anchorNew] is set for a handle of Scallop or Crystallize. */
private fun lqDisplace(
    br: LqBrush, c: Offset, prev: Offset, dab: Long, key: Long, q: Offset, anchorNew: Offset?, anchorOld: Offset,
): Offset {
    val f = br.falloff(c, q)
    val i = LQ_INTENSITY
    val r = br.r
    val d = q - c
    val len = d.getDistance()
    val dir = if (len > 1e-9f) d / len else Offset.Zero
    return when (br.kind) {
        LiquifyKind.Warp -> q + (c - prev) * (LQ_INTENSITY * f)
        LiquifyKind.Twirl -> {
            val a = Math.toRadians(LQ_RATE.toDouble()).toFloat() * i * f * 0.25f
            c + lqRot(d, a)
        }
        LiquifyKind.Pucker -> q - d * (i * f * 0.2f)
        LiquifyKind.Bloat -> q + dir * (i * f * 0.1f * r)
        LiquifyKind.Scallop ->
            if (anchorNew == null) {
                q - d * (i * f * 0.12f)
            } else {
                val h = q - anchorOld
                val phi = lqNoise(dab, key, 7) * (Math.PI.toFloat() / 2f) * i * f * (1f + LQ_COMPLEXITY * 0.2f)
                anchorNew + lqRot(h, phi) * (1f + 0.6f * i * f)
            }
        LiquifyKind.Crystallize ->
            if (anchorNew == null) {
                q + dir * (i * f * 0.1f * r * (0.5f + 0.5f * abs(lqNoise(dab, key, 3))))
            } else {
                anchorNew + (q - anchorOld) * (1f - 0.6f * i * f)
            }
        LiquifyKind.Wrinkle -> {
            val amp = i * f * 0.06f * r * (1f + LQ_COMPLEXITY * 0.1f)
            q + Offset(lqNoise(dab, key, 11) * LQ_HORIZONTAL * amp, lqNoise(dab, key, 13) * LQ_VERTICAL * amp)
        }
    }
}

private fun lqApplyDab(c0: Contour, br: LqBrush, c: Offset, prev: Offset, dab: Long, salt: Long): Contour {
    val list = c0.anchors.toMutableList()
    for (ai in list.indices) {
        val old = list[ai]
        if (!br.inBox(c, old.p) && !br.inBox(c, old.hIn) && !br.inBox(c, old.hOut)) continue
        val key = lqHash(salt xor (ai.toLong() * 0x9e3779b9L))
        val np = lqDisplace(br, c, prev, dab, key, old.p, null, old.p)
        val handled = br.kind == LiquifyKind.Scallop || br.kind == LiquifyKind.Crystallize
        fun handle(h: Offset, has: Boolean, k: Long): Offset {
            if (!has) return np
            return lqDisplace(br, c, prev, dab, key xor k, h, if (handled) np else null, old.p)
        }
        val hi = handle(old.hIn, old.hasIn, 1L)
        val ho = handle(old.hOut, old.hasOut, 2L)
        if (np != old.p || hi != old.hIn || ho != old.hOut) {
            list[ai] = Anchor(np, hi, ho, if (br.kind == LiquifyKind.Crystallize) false else old.smooth)
        }
    }
    return Contour(list, c0.closed)
}

private fun lqDistSeg(p: Offset, a: Offset, b: Offset): Float {
    val abx = b.x - a.x
    val aby = b.y - a.y
    val l2 = abx * abx + aby * aby
    if (l2 < 1e-18f) return (p - a).getDistance()
    val t = (((p.x - a.x) * abx + (p.y - a.y) * aby) / l2).coerceIn(0f, 1f)
    return (p - Offset(a.x + abx * t, a.y + aby * t)).getDistance()
}

/** Removes anchors lying flat between their neighbours (all control points within [tol] of the chord). */
private fun lqSimplify(c0: Contour, tol: Float, region: FloatArray): Contour {
    if (tol <= 0f) return c0
    val min = if (c0.closed) 4 else 3
    val n = c0.anchors.size
    if (n < min) return c0
    val work = c0.anchors.toMutableList()
    val out = ArrayList<Anchor>(n)
    out.add(work[0])
    val last = if (c0.closed) n else n - 1
    var i = 1
    var idx = 1
    while (idx < n) {
        val k = work[idx]
        val left = out.size + 1 + (n - idx - 1)
        val pa = out.last()
        val pb = if (idx + 1 < n) work[idx + 1] else out[0]
        val inRegion = k.p.x >= region[0] && k.p.x <= region[2] && k.p.y >= region[1] && k.p.y <= region[3]
        val flat = i < last && left >= min && inRegion &&
            listOf(k.p, k.hIn, k.hOut, pa.hOut, pb.hIn).all { lqDistSeg(it, pa.p, pb.p) <= tol } &&
            (k.p - pa.p).x * (pb.p - k.p).x + (k.p - pa.p).y * (pb.p - k.p).y > 0f
        i++
        idx++
        if (!flat) {
            out.add(k)
            continue
        }
        val lab = (pa.p - pb.p).getDistance()
        val lak = max((pa.p - k.p).getDistance(), 1e-9f)
        val lkb = max((k.p - pb.p).getDistance(), 1e-9f)
        out[out.size - 1] = pa.copy(hOut = pa.p + (pa.hOut - pa.p) * (lab / lak))
        val hIn = pb.p + (pb.hIn - pb.p) * (lab / lkb)
        if (idx < n) work[idx] = work[idx].copy(hIn = hIn) else out[0] = out[0].copy(hIn = hIn)
    }
    return Contour(out, c0.closed)
}

/**
 * Runs one brush stroke ([line], canvas points) of [diameter] over [cs]; [salt] keeps the noise of
 * different shapes apart. Returns null when nothing moved. Warp, Twirl, Pucker and Bloat are
 * simplified afterwards where the brush moved something.
 */
fun liquifyStroke(
    cs: List<Contour>, line: List<Offset>, kind: LiquifyKind, diameter: Float, salt: Long,
): List<Contour>? {
    val br = LqBrush(kind, diameter)
    val dabs = lqDabs(line, br.spacingDab)
    if (dabs.isEmpty()) return null
    var out = cs
    val region = floatArrayOf(Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE)
    var moved = false
    for ((di, c) in dabs.withIndex()) {
        val prev = if (di > 0) dabs[di - 1] else c
        out = out.mapIndexed { si, cont ->
            if (cont.anchors.size < 2) return@mapIndexed cont
            var minX = Float.MAX_VALUE
            var minY = Float.MAX_VALUE
            var maxX = -Float.MAX_VALUE
            var maxY = -Float.MAX_VALUE
            for (a in cont.anchors) {
                for (p in listOf(a.p, a.hIn, a.hOut)) {
                    minX = min(minX, p.x); maxX = max(maxX, p.x)
                    minY = min(minY, p.y); maxY = max(maxY, p.y)
                }
            }
            if (maxX < c.x - br.r || minX > c.x + br.r || maxY < c.y - br.r || minY > c.y + br.r) {
                return@mapIndexed cont
            }
            val sub = lqSubdivide(cont, br, c, br.spacingDetail)
            val done = lqApplyDab(sub, br, c, prev, di.toLong(), lqHash(salt xor ((si + 1).toLong() * 0x123456789abcdefL)))
            if (done != sub) {
                moved = true
                region[0] = min(region[0], c.x - br.r); region[1] = min(region[1], c.y - br.r)
                region[2] = max(region[2], c.x + br.r); region[3] = max(region[3], c.y + br.r)
            }
            done
        }
    }
    if (!moved) return null
    if (kind.simplifies) {
        val tol = LQ_SIMPLIFY / 100f * br.spacingDetail * 0.02f
        out = out.map { lqSimplify(it, tol, region) }
    }
    return out
}
