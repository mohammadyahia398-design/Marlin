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
 * Scallop, Crystallize and Wrinkle brushes. Moved from vectorcraft `tools/src/distort/liquify.rs`
 * (`dabs`, `subdivide`, `displace`, `apply_dab`): a round brush, the falloff (1 - r^2)^2,
 * deterministic noise from a hash of the dab and anchor numbers. Defaults are vectorcraft's:
 * intensity 0.5, complexity 1, detail 2, wrinkle horizontal 0 and vertical 1, all of anchors and
 * handles affected. Simplify does not apply to these three tools.
 */
enum class LiquifyKind { Scallop, Crystallize, Wrinkle }

private const val LQ_INTENSITY = 0.5f
private const val LQ_COMPLEXITY = 1f
private const val LQ_DETAIL = 2f
private const val LQ_HORIZONTAL = 0f
private const val LQ_VERTICAL = 1f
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
        get() = max(r * 2f / (LQ_DETAIL * 2f + 1f) / (1f + LQ_COMPLEXITY * 0.5f), 0.5f)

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
    br: LqBrush, c: Offset, dab: Long, key: Long, q: Offset, anchorNew: Offset?, anchorOld: Offset,
): Offset {
    val f = br.falloff(c, q)
    val i = LQ_INTENSITY
    val r = br.r
    val d = q - c
    val len = d.getDistance()
    val dir = if (len > 1e-9f) d / len else Offset.Zero
    return when (br.kind) {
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

private fun lqApplyDab(c0: Contour, br: LqBrush, c: Offset, dab: Long, salt: Long): Contour {
    val list = c0.anchors.toMutableList()
    for (ai in list.indices) {
        val old = list[ai]
        if (!br.inBox(c, old.p) && !br.inBox(c, old.hIn) && !br.inBox(c, old.hOut)) continue
        val key = lqHash(salt xor (ai.toLong() * 0x9e3779b9L))
        val np = lqDisplace(br, c, dab, key, old.p, null, old.p)
        val handled = br.kind != LiquifyKind.Wrinkle
        fun handle(h: Offset, has: Boolean, k: Long): Offset {
            if (!has) return np
            return lqDisplace(br, c, dab, key xor k, h, if (handled) np else null, old.p)
        }
        val hi = handle(old.hIn, old.hasIn, 1L)
        val ho = handle(old.hOut, old.hasOut, 2L)
        if (np != old.p || hi != old.hIn || ho != old.hOut) {
            list[ai] = Anchor(np, hi, ho, if (br.kind == LiquifyKind.Crystallize) false else old.smooth)
        }
    }
    return Contour(list, c0.closed)
}

/**
 * Runs one brush stroke ([line], canvas points) of [diameter] over [cs]; [salt] keeps the noise of
 * different shapes apart. Returns null when nothing is within reach.
 */
fun liquifyStroke(
    cs: List<Contour>, line: List<Offset>, kind: LiquifyKind, diameter: Float, salt: Long,
): List<Contour>? {
    val br = LqBrush(kind, diameter)
    val dabs = lqDabs(line, br.spacingDab)
    if (dabs.isEmpty()) return null
    var out = cs
    var changed = false
    for ((di, c) in dabs.withIndex()) {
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
            val done = lqApplyDab(sub, br, c, di.toLong(), lqHash(salt xor ((si + 1).toLong() * 0x123456789abcdefL)))
            if (done != cont) changed = true
            done
        }
    }
    return if (changed) out else null
}
