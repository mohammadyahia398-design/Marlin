package com.marlin.app

import android.graphics.Path as APath
import androidx.compose.ui.geometry.Offset
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin

// Ported from VectorCraft (crates/effects/src/stylize.rs), MIT license: licenses/VECTORCRAFT-MIT.txt

/** Settings of the scribble fill. Lengths are canvas units, [angle] degrees, the two curve values percent. */
data class Scribble(
    val angle: Float,
    val overlap: Float,
    val overlapVar: Float,
    val width: Float,
    val curve: Float,
    val curveVar: Float,
    val spacing: Float,
    val spacingVar: Float,
)

private const val CURVE_STEPS = 16
private const val MAX_ROWS = 600

/** A repeatable value in -1..1, so the lines hold still while a slider moves. */
private fun noise(row: Int, k: Int): Float {
    var h = row * 374761393 + k * 668265263 + 1274126177
    h = (h xor (h ushr 13)) * 1103515245
    h = h xor (h ushr 16)
    return (h and 0xffff) / 32767.5f - 1f
}

private class Chain(var end: Offset, var row: Int) {
    val points = ArrayList<Offset>()
}

private fun side(a: Offset, b: Offset, c: Offset): Float = (b.x - a.x) * (c.y - a.y) - (b.y - a.y) * (c.x - a.x)

private fun crosses(a: Offset, b: Offset, rings: List<List<Offset>>): Boolean = rings.any { ring ->
    ring.indices.any { i ->
        val c = ring[i]
        val d = ring[(i + 1) % ring.size]
        side(a, b, c) * side(a, b, d) < 0f && side(c, d, a) * side(c, d, b) < 0f
    }
}

/** Zig-zag hatching over the area of [cs], stroked into one fill outline; null when there is no area. */
fun scribblePath(cs: List<Contour>, p: Scribble): APath? {
    val rad = p.angle * PI.toFloat() / 180f
    val c = cos(rad)
    val s = sin(rad)
    fun turn(q: Offset, sin: Float) = Offset(q.x * c - q.y * sin, q.x * sin + q.y * c)
    val rings = cs.mapNotNull { contour ->
        val ring = ArrayList<Offset>()
        for (i in 0 until contour.segmentCount) {
            val b = contour.segment(i)
            for (j in 0 until CURVE_STEPS) ring.add(turn(b.at(j / CURVE_STEPS.toFloat()), -s))
        }
        if (!contour.closed && contour.segmentCount > 0) ring.add(turn(contour.segment(contour.segmentCount - 1).p3, -s))
        ring.takeIf { it.size > 2 }
    }
    if (rings.isEmpty()) return null
    val y0 = rings.minOf { r -> r.minOf { it.y } }
    val y1 = rings.maxOf { r -> r.maxOf { it.y } }
    if (y1 - y0 < 0.01f) return null
    val step = max(max(p.spacing, 0.5f), (y1 - y0) / MAX_ROWS)
    val chains = ArrayList<Chain>()
    var row = 0
    while (row <= MAX_ROWS) {
        val y = y0 + step / 2f + row * step
        if (y >= y1) break
        val xs = ArrayList<Float>()
        for (r in rings) {
            for (i in r.indices) {
                val a = r[i]
                val b = r[(i + 1) % r.size]
                if ((a.y <= y && b.y > y) || (b.y <= y && a.y > y)) xs.add(a.x + (y - a.y) / (b.y - a.y) * (b.x - a.x))
            }
        }
        xs.sort()
        val open = chains.size
        for (n in 0 until xs.size / 2) {
            val from = xs[2 * n] - p.overlap
            val to = xs[2 * n + 1] + p.overlap
            val k = n * 4
            val left = Offset(from + p.overlapVar * noise(row, k), y + p.spacingVar * noise(row, k + 1))
            val right = Offset(to + p.overlapVar * noise(row, k + 2), y + p.spacingVar * noise(row, k + 3))
            val even = row % 2 == 0
            val start = Offset(if (even) from else to, y)
            val end = Offset(if (even) to else from, y)
            var pick: Chain? = null
            var best = Float.MAX_VALUE
            for (i in 0 until open) {
                val chain = chains[i]
                if (chain.row != row - 1) continue
                val d = hypot(chain.end.x - start.x, chain.end.y - start.y)
                if (d < best && !crosses(chain.end, start, rings)) {
                    best = d
                    pick = chain
                }
            }
            val chain = pick ?: Chain(end, row).also { chains.add(it) }
            chain.points.add(if (even) left else right)
            chain.points.add(if (even) right else left)
            chain.end = end
            chain.row = row
        }
        row++
    }
    val lines = APath()
    chains.forEachIndexed { index, chain ->
        val q = chain.points.map { turn(it, s) }
        lines.moveTo(q[0].x, q[0].y)
        for (i in 0 until q.size - 1) {
            val bend = (p.curve * (1f + p.curveVar / 100f * noise(i, index))).coerceIn(0f, 100f) / 100f
            if (bend <= 0f) {
                lines.lineTo(q[i + 1].x, q[i + 1].y)
            } else {
                val out = q[i] + (q[i + 1] - q[max(i - 1, 0)]) * (bend / 3f)
                val into = q[i + 1] - (q[minOf(i + 2, q.size - 1)] - q[i]) * (bend / 3f)
                lines.cubicTo(out.x, out.y, into.x, into.y, q[i + 1].x, q[i + 1].y)
            }
        }
    }
    if (chains.isEmpty()) return null
    return strokeOutline(lines, p.width).apply { fillType = APath.FillType.WINDING }
}

/** [shape] with its area redrawn as scribble lines; null when it has no area. */
fun scribbled(shape: Shape, p: Scribble): Shape? {
    val path = scribblePath(pathToContours(shape.path), p) ?: return null
    return customShape(shape.id, path, PaintStyle.Fill, shape.color, shape.gradient).keepFrom(shape)
}
