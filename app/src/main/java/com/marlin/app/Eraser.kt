package com.marlin.app

import android.graphics.PathMeasure
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import kotlin.math.ceil
import android.graphics.Path as APath

/** What the free-hand tool does with a stroke. */
enum class BrushMode { Pencil, Blob, Eraser, PathEraser, Scissors, Scallop, Crystallize, Wrinkle, Warp, Twirl, Pucker, Bloat }

val BRUSH_SIZES = listOf(8f, 20f, 48f)
val BRUSH_SIZE_LABELS = listOf("صغير", "وسط", "كبير")

class BrushState {
    var mode by mutableStateOf(BrushMode.Pencil)
    var size by mutableFloatStateOf(20f)
    /** Eraser only: keep what the stroke covers instead of removing it. */
    var invert by mutableStateOf(false)
}

internal fun polyPath(p: List<Offset>): APath {
    val out = APath()
    if (p.isEmpty()) return out
    out.moveTo(p[0].x, p[0].y)
    for (i in 1 until p.size) out.lineTo(p[i].x, p[i].y)
    return out
}

/** Evenly spaced points along one contour. */
internal class Sampled(val pts: List<Offset>, val closed: Boolean)

internal fun sampleOutline(path: APath, step: Float, maxPts: Int): List<Sampled> {
    val out = mutableListOf<Sampled>()
    val m = PathMeasure(path, false)
    val pos = FloatArray(2)
    do {
        val len = m.length
        if (len > 0f) {
            val s = maxOf(step, len / maxPts)
            val n = maxOf(2, ceil(len / s).toInt())
            val closed = m.isClosed
            val count = if (closed) n else n + 1
            val list = ArrayList<Offset>(count)
            for (i in 0 until count) {
                m.getPosTan(len * i / n, pos, null)
                list.add(Offset(pos[0], pos[1]))
            }
            out.add(Sampled(list, closed))
        }
    } while (m.nextContour())
    return out
}

/** The finger path as a smooth, evenly spaced line. */
internal fun brushCenterline(pts: List<Offset>): List<Offset>? {
    val contour = fitStroke(pts, 4f) ?: return null
    val path = contoursToPath(listOf(contour), APath.FillType.WINDING)
    val s = sampleOutline(path, 1.5f, 600).firstOrNull() ?: return null
    return if (s.pts.size >= 2) s.pts else null
}

internal fun distToLine(p: Offset, line: List<Offset>): Float {
    var best = Float.MAX_VALUE
    for (i in 0 until line.size - 1) {
        val d = distToSegment(p, line[i], line[i + 1])
        if (d < best) best = d
    }
    return best
}

internal fun outlinePoints(path: APath, size: Float): List<Offset> =
    sampleOutline(path, maxOf(1f, size / 6f), 3000).flatMap { it.pts }

internal fun nearestPoint(p: Offset, pts: List<Offset>): Offset {
    var best = pts[0]
    var bd = Float.MAX_VALUE
    for (q in pts) {
        val d = (q - p).getDistance()
        if (d < bd) {
            bd = d
            best = q
        }
    }
    return best
}

internal fun nearestDist(p: Offset, pts: List<Offset>): Float =
    if (pts.isEmpty()) Float.MAX_VALUE else (nearestPoint(p, pts) - p).getDistance()

/** Re-fits an outline with fewer points so the result looks drawn with a clean tool. */
internal fun tidy(p: APath): APath {
    val cs = pathToContours(p)
    if (cs.isEmpty()) return p
    return contoursToPath(simplifyContours(cs, 0.5f), p.fillType)
}

/**
 * Path Eraser: the outline pieces that stay after the part within [radius] of the finger line is cut away.
 * Null when the finger line touched nothing.
 */
internal fun pathEraseRuns(path: APath, line: List<Offset>, radius: Float): List<List<Offset>>? {
    val runs = mutableListOf<List<Offset>>()
    var removedAny = false
    for (c in sampleOutline(path, 1f, 1500)) {
        val p = c.pts
        val gone = BooleanArray(p.size) { distToLine(p[it], line) <= radius }
        if (gone.none { it }) {
            runs.add(if (c.closed) p + p[0] else p)
            continue
        }
        removedAny = true
        val cur = mutableListOf<Offset>()
        val local = mutableListOf<List<Offset>>()
        for (i in p.indices) {
            if (gone[i]) {
                if (cur.isNotEmpty()) {
                    local.add(cur.toList())
                    cur.clear()
                }
            } else {
                cur.add(p[i])
            }
        }
        if (cur.isNotEmpty()) {
            if (c.closed && !gone[0] && local.isNotEmpty()) {
                local[0] = cur.toList() + local[0]
            } else {
                local.add(cur.toList())
            }
        }
        runs.addAll(local)
    }
    return if (removedAny) runs.filter { it.size >= 2 } else null
}

/** The leftover pieces as thin line-width outlines (an open path becomes a line, as elsewhere in Marlin). */
internal fun runsToOutline(runs: List<List<Offset>>): APath {
    val out = APath()
    for (r in runs) {
        val contour = fitStroke(r, 1.2f)
        val open = if (contour != null) contoursToPath(listOf(contour), APath.FillType.WINDING) else polyPath(r)
        out.addPath(strokeOutline(open, LINE_WIDTH))
    }
    return out
}

/**
 * Blob Brush: when an end of the stroke is near the shape's edge, it is pulled onto the edge
 * (smoothly, over [pull] of its length) so the stroke meets the outline without a step.
 */
internal fun snapEnds(line: List<Offset>, outline: List<Offset>, snap: Float, pull: Float): List<Offset> {
    if (outline.isEmpty() || line.size < 2) return line
    val pts = line.toMutableList()
    fun pullEnd(fromStart: Boolean) {
        val end = if (fromStart) line.first() else line.last()
        val q = nearestPoint(end, outline)
        val d = (q - end).getDistance()
        if (d > snap || d < 0.01f) return
        val delta = q - end
        var run = 0f
        var prev = end
        val order = if (fromStart) line.indices else line.indices.reversed()
        for (i in order) {
            run += (line[i] - prev).getDistance()
            prev = line[i]
            if (run >= pull) break
            val w = 1f - run / pull
            pts[i] = pts[i] + delta * (w * w)
        }
    }
    pullEnd(true)
    pullEnd(false)
    return pts
}

/**
 * Blob Brush: the stroke united with [target] (or alone), with the sharp inner corners where they
 * meet rounded off. Only the junction is rounded; the rest of the shape is left as it was.
 */
internal fun blobMerge(target: APath?, line: List<Offset>, size: Float): APath? {
    val stroke = strokeOutline(polyPath(line), size)
    if (stroke.isEmpty) return null
    val base = target ?: return stroke
    val u = combinePaths(listOf(base, stroke), BoolOp.Union)?.firstOrNull() ?: return null
    val f = (size * 0.4f).coerceIn(1.5f, 12f)
    val grown = offsetPath(u, f, false) ?: return u
    val closed = offsetPath(grown, -f, false) ?: return u
    val added = combinePaths(listOf(closed, u), BoolOp.Difference)?.firstOrNull() ?: return u
    val near = strokeOutline(polyPath(line), size + 6f * f)
    val local = combinePaths(listOf(added, near), BoolOp.Intersect)?.firstOrNull() ?: return u
    return combinePaths(listOf(u, local), BoolOp.Union)?.firstOrNull() ?: u
}
