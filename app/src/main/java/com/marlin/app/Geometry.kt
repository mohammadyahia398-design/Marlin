package com.marlin.app

import android.graphics.PathMeasure
import androidx.compose.ui.geometry.Offset
import kotlin.math.abs
import kotlin.math.ceil
import android.graphics.Path as APath

enum class BoolOp { Union, Difference, Intersect, Split, Xor, MinusBack }

const val SLIVER_LIMIT_DEFAULT = 0.4f
const val SLIVER_LIMIT_MIN = 0.1f
const val SLIVER_LIMIT_MAX = 2f

/** True when a result is empty or only a hair-thin leftover. */
fun isSliver(path: APath): Boolean {
    if (path.isEmpty) return true
    val measure = PathMeasure(path, false)
    val pos = FloatArray(2)
    var area = 0f
    var perimeter = 0f
    do {
        val len = measure.length
        if (len <= 0f) continue
        val n = ceil(len / 2f).toInt().coerceIn(32, 2000)
        var twice = 0f
        measure.getPosTan(0f, pos, null)
        val x0 = pos[0]
        val y0 = pos[1]
        var px = 0f
        var py = 0f
        for (i in 1..n) {
            measure.getPosTan(len * i / n, pos, null)
            // Relative to the first point to keep float precision.
            val x = pos[0] - x0
            val y = pos[1] - y0
            twice += px * y - x * py
            px = x
            py = y
        }
        area += abs(twice) / 2f
        perimeter += len
    } while (measure.nextContour())
    return perimeter <= 0f || area / perimeter < UiPrefs.sliverLimit
}

/** Small shifts (in drawing units) tried when a path operation fails. */
private val OP_NUDGES = listOf(0.01f to 0.013f, -0.03f to 0.02f, 0.07f to -0.07f)

/** How many times [safeOp] had to nudge a shape to finish; callers compare it before and after to tell the person. */
var nudgeCount = 0
    private set

/** Path.op that, when it fails (often on edges shared by both shapes), tries again with [b] nudged by a tiny amount. */
fun safeOp(a: APath, b: APath, type: APath.Op): APath? {
    val out = APath()
    if (out.op(a, b, type)) return out
    for ((dx, dy) in OP_NUDGES) {
        val moved = APath(b)
        val m = android.graphics.Matrix()
        m.setTranslate(dx, dy)
        moved.transform(m)
        val again = APath()
        if (again.op(a, moved, type)) {
            nudgeCount++
            return again
        }
    }
    return null
}

private fun op(a: APath, b: APath, type: APath.Op): APath? = safeOp(a, b, type)

/** Returns the resulting outlines, or null if the system could not compute them. */
fun combinePaths(paths: List<APath>, type: BoolOp): List<APath>? {
    if (type != BoolOp.Split) {
        val pathOp = when (type) {
            BoolOp.Union -> APath.Op.UNION
            BoolOp.Difference -> APath.Op.DIFFERENCE
            BoolOp.Xor -> APath.Op.XOR
            else -> APath.Op.INTERSECT
        }
        var acc = paths.first()
        for (p in paths.drop(1)) acc = op(acc, p, pathOp) ?: return null
        return if (isSliver(acc)) emptyList() else listOf(acc)
    }
    var pieces = listOf<APath>()
    var covered = APath()
    for (s in paths) {
        val next = mutableListOf<APath>()
        for (piece in pieces) {
            next += op(piece, s, APath.Op.INTERSECT) ?: return null
            next += op(piece, s, APath.Op.DIFFERENCE) ?: return null
        }
        next += op(s, covered, APath.Op.DIFFERENCE) ?: return null
        covered = op(covered, s, APath.Op.UNION) ?: return null
        pieces = next.filterNot { isSliver(it) }
    }
    return pieces
}

/** If [last] closes a chain of connected lines, returns that chain's other lines and corners. */
fun findLoop(lines: List<Shape>, last: Shape): Pair<List<Shape>, List<Offset>>? {
    fun same(p: Offset, q: Offset) = (p - q).getDistance() < 1f

    class Node(val at: Offset, val used: List<Shape>, val corners: List<Offset>)

    val queue = ArrayDeque<Node>()
    queue.add(Node(last.b, emptyList(), listOf(last.a, last.b)))
    val seen = mutableSetOf(last.id)
    while (queue.isNotEmpty()) {
        val node = queue.removeFirst()
        for (line in lines) {
            if (line.id in seen) continue
            val next = when {
                same(line.a, node.at) -> line.b
                same(line.b, node.at) -> line.a
                else -> continue
            }
            seen.add(line.id)
            val used = node.used + line
            if (same(next, last.a)) {
                return if (used.size >= 2) used to node.corners else null
            }
            queue.add(Node(next, used, node.corners + next))
        }
    }
    return null
}

fun polygon(corners: List<Offset>): APath {
    val p = APath()
    p.moveTo(corners[0].x, corners[0].y)
    for (c in corners.drop(1)) p.lineTo(c.x, c.y)
    p.close()
    return p
}
