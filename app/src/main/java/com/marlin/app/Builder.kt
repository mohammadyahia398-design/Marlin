package com.marlin.app

import android.graphics.Paint
import android.graphics.PathMeasure
import androidx.compose.ui.geometry.Offset
import kotlin.math.abs
import kotlin.math.ceil
import android.graphics.Path as APath

enum class BuildMode(val label: String) { Merge("دمج"), Delete("حذف"), Paint("تلوين") }

/** How the piece or edge under the finger is marked before anything is applied. */
enum class BuildMark(val label: String) { Shade("تظليل"), Border("حد") }

/**
 * A stretch of a line between two crossings (or an end of it). [owners] are the lines it came from
 * (several once edges are joined); an [independent] edge becomes a line of its own.
 */
data class BuildEdge(
    val id: Int,
    val owners: Set<Long>,
    val path: APath,
    val pts: List<Offset>,
    val shape: Shape,
    val independent: Boolean = false,
) {
    val wall: Long get() = owners.first()
}

/**
 * One piece of the plane. [cover] are the source shapes lying over it, [owner] the top one
 * (null for an enclosed gap or a merged piece). An [independent] piece becomes its own shape.
 */
data class Region(
    val id: Int,
    val shape: Shape,
    val rings: List<List<Offset>>,
    val cover: Set<Long>,
    val owner: Long?,
    val independent: Boolean = false,
) {
    val isGap: Boolean get() = cover.isEmpty() && !independent
}

data class BuildState(
    val sources: Set<Long>,
    val regions: List<Region>,
    /** Sources that lost a piece to deletion. */
    val cut: Set<Long> = emptySet(),
    val deletedAny: Boolean = false,
    val nextRegion: Int = 0,
    /** Lines cut the pieces, so joined pieces close the thin cut between them. */
    val walled: Boolean = false,
    /** The lines, cut at their crossings into edges. */
    val edges: List<BuildEdge> = emptyList(),
    /** Ids of the lines in the session (they stay out of [sources]). */
    val walls: Set<Long> = emptySet(),
    /** Lines that lost an edge. */
    val cutWalls: Set<Long> = emptySet(),
    val nextEdge: Int = 0,
) {
    val changed: Boolean get() = deletedAny || regions.any { it.independent } || edges.any { it.independent }

    fun regionAt(p: Offset): Region? = regions.firstOrNull { inRings(it.rings, p) }
}

const val BUILD_MAX_SHAPES = 48
const val GAP_SIZE_MAX = 60f
const val BUILD_MAX_REGIONS = 1000

/** The ready gap sizes of the builder: small, medium, large. */
val GAP_PRESETS = listOf("صغير" to 6f, "متوسط" to 16f, "كبير" to 36f)

/** How wide a line cuts the pieces it crosses. */
private const val WALL_WIDTH = 1f

private fun pathOp(a: APath, b: APath, type: APath.Op): APath? = safeOp(a, b, type)

private fun flatten(c: Contour): List<Offset> {
    val out = ArrayList<Offset>()
    for (i in 0 until c.segmentCount) {
        val b = c.segment(i)
        if (c.isLine(i)) out.add(b.p0) else {
            val n = flattenSteps(b)
            for (k in 0 until n) out.add(b.at(k / n.toFloat()))
        }
    }
    return out
}

/** Pieces for one curve by its length (control polygon / 4), between 8 and 64. */
internal fun flattenSteps(b: Bezier): Int {
    val len = (b.p1 - b.p0).getDistance() + (b.p2 - b.p1).getDistance() + (b.p3 - b.p2).getDistance()
    return (len / 4f).toInt().coerceIn(8, 64)
}

/**
 * What [customShape] leaves out, taken from [src]: shadows, groups, mix, mask and layer. With [whole]
 * the name, hidden and locked too (for the source shape itself, not for the pieces cut from it).
 */
private fun Shape.carrying(src: Shape, whole: Boolean = false): Shape {
    val c = copy(shadows = src.shadows, groups = src.groups, mix = src.mix, mask = src.mask, layer = src.layer)
    return if (whole) c.copy(name = src.name, hidden = src.hidden, locked = src.locked) else c
}

/** [s] with a new fill only: its borders and the rest of its look stay. */
private fun recolorFill(s: Shape, color: Long): Shape {
    val ap = s.appearanceOrDefault()
    if (ap.borders.isEmpty()) return s.copy(style = PaintStyle.Fill, color = color, gradient = null, appearance = null)
    return s.copy(color = color, gradient = null, appearance = Appearance(listOf(FillLayer(color)), ap.borders))
}

/** [s] with its border (a line's only paint) in a new color. */
private fun recolorBorder(s: Shape, color: Long): Shape {
    val ap = s.appearance ?: return s.copy(color = color, gradient = null)
    return s.copy(
        color = color,
        gradient = null,
        appearance = Appearance(ap.fills, ap.borders.map { it.copy(color = color, gradient = null) }),
    )
}

/** Sampling step along a line, and the shortest edge worth keeping, in drawing units. */
private const val EDGE_STEP = 3f
private const val EDGE_MIN = 2f

/** The centre line of a wall: a line from a to b, or the open path itself. */
private fun centreOf(s: Shape): APath {
    if (s.kind != ShapeKind.Line) return s.path
    val p = APath()
    p.moveTo(s.a.x, s.a.y)
    p.lineTo(s.b.x, s.b.y)
    return p
}

/** What a wall's edges look like: its own border, or a round line of its color for a filled open shape. */
private fun lineLook(w: Shape): Shape {
    if (!w.isFilled()) return w
    val fill = w.appearance?.fills?.firstOrNull()
    val color = fill?.color ?: w.color
    val gradient = fill?.gradient ?: w.gradient
    val border = BorderLayer(color, LINE_WIDTH, PaintStyle.Center, gradient, CapKind.Round, JoinKind.Round)
    return w.copy(style = PaintStyle.Center, color = color, gradient = gradient, appearance = Appearance(emptyList(), listOf(border)))
}

/** One contour sampled every [EDGE_STEP]: [at] is the distance along it of each point. */
private class EdgeTrace(val pts: List<Offset>, val at: FloatArray, val length: Float)

/** The contours of [path] sampled; a contour with no length is null, so the list matches PathMeasure's contours. */
private fun traceOf(path: APath): List<EdgeTrace?> {
    val out = ArrayList<EdgeTrace?>()
    val m = PathMeasure(path, false)
    val pos = FloatArray(2)
    do {
        val len = m.length
        if (len <= 0f) {
            out.add(null)
        } else {
            val n = ceil(len / EDGE_STEP).toInt().coerceIn(2, 2000)
            val pts = ArrayList<Offset>(n + 1)
            val at = FloatArray(n + 1)
            for (i in 0..n) {
                at[i] = len * i / n
                m.getPosTan(at[i], pos, null)
                pts.add(Offset(pos[0], pos[1]))
            }
            out.add(EdgeTrace(pts, at, len))
        }
    } while (m.nextContour())
    return out
}

/** Where the segment p + t·r meets q + u·s: t, or null when they do not cross. */
private fun crossAt(p: Offset, r: Offset, q: Offset, s: Offset): Float? {
    val d = r.x * s.y - r.y * s.x
    if (abs(d) < 1e-6f) return null
    val qp = q - p
    val t = (qp.x * s.y - qp.y * s.x) / d
    val u = (qp.x * r.y - qp.y * r.x) / d
    return if (t in 0f..1f && u in 0f..1f) t else null
}

/** Distances along [t] where it meets any of [others]. */
private fun edgeCrossings(t: EdgeTrace, others: List<EdgeTrace>): List<Float> {
    var minX = Float.MAX_VALUE
    var minY = Float.MAX_VALUE
    var maxX = -Float.MAX_VALUE
    var maxY = -Float.MAX_VALUE
    for (q in t.pts) {
        minX = minOf(minX, q.x)
        minY = minOf(minY, q.y)
        maxX = maxOf(maxX, q.x)
        maxY = maxOf(maxY, q.y)
    }
    val out = ArrayList<Float>()
    for (o in others) {
        for (j in 0 until o.pts.size - 1) {
            val q = o.pts[j]
            val q2 = o.pts[j + 1]
            if (maxOf(q.x, q2.x) < minX || minOf(q.x, q2.x) > maxX || maxOf(q.y, q2.y) < minY || minOf(q.y, q2.y) > maxY) continue
            val s = q2 - q
            for (i in 0 until t.pts.size - 1) {
                val p = t.pts[i]
                val u = crossAt(p, t.pts[i + 1] - p, q, s) ?: continue
                out.add(t.at[i] + u * (t.at[i + 1] - t.at[i]))
            }
        }
    }
    return out
}

/**
 * The lines [walls] cut into edges at every crossing with another line or with the outline of a
 * piece source. Null when there are too many.
 */
private fun wallEdges(walls: List<Shape>, sources: List<Shape>): List<BuildEdge>? {
    if (walls.isEmpty()) return emptyList()
    val centres = walls.map { centreOf(it) }
    val traces = centres.map { traceOf(it) }
    val outlines = sources.flatMap { traceOf(it.path).filterNotNull() }
    val out = ArrayList<BuildEdge>()
    val pos = FloatArray(2)
    var id = 0
    for ((k, w) in walls.withIndex()) {
        val others = ArrayList<EdgeTrace>(outlines)
        traces.forEachIndexed { j, list -> if (j != k) others.addAll(list.filterNotNull()) }
        val look = lineLook(w)
        val m = PathMeasure(centres[k], false)
        var c = 0
        do {
            val t = traces[k].getOrNull(c)
            c++
            if (t == null) continue
            val cuts = edgeCrossings(t, others).filter { it > EDGE_MIN / 2f && it < t.length - EDGE_MIN / 2f }.sorted()
            val marks = ArrayList<Float>()
            marks.add(0f)
            for (d in cuts) if (d - marks.last() >= EDGE_MIN) marks.add(d)
            if (marks.size > 1 && t.length - marks.last() < EDGE_MIN) marks.removeAt(marks.size - 1)
            marks.add(t.length)
            for (i in 0 until marks.size - 1) {
                val d0 = marks[i]
                val d1 = marks[i + 1]
                val seg = APath()
                if (!m.getSegment(d0, d1, seg, true)) continue
                val n = ceil((d1 - d0) / EDGE_STEP).toInt().coerceIn(2, 2000)
                val pts = ArrayList<Offset>(n + 1)
                for (q in 0..n) {
                    m.getPosTan(d0 + (d1 - d0) * q / n, pos, null)
                    pts.add(Offset(pos[0], pos[1]))
                }
                val shape = customShape(0L, seg, look.style, look.color, look.gradient, look.appearance).carrying(look)
                out.add(BuildEdge(id++, setOf(w.id), seg, pts, shape))
                if (out.size > BUILD_MAX_REGIONS) return null
            }
        } while (m.nextContour())
    }
    return out
}

/** The paths in order as one line: a path starting where the one before ended goes on from it. */
private fun chain(paths: List<APath>): APath {
    val out = APath()
    var end: Offset? = null
    val pos = FloatArray(2)
    for (p in paths) {
        val m = PathMeasure(p, false)
        do {
            val len = m.length
            if (len <= 0f) continue
            m.getPosTan(0f, pos, null)
            val first = Offset(pos[0], pos[1])
            val last = end
            val joined = last != null && (last - first).getDistance() < 0.75f
            m.getSegment(0f, len, out, !joined)
            m.getPosTan(len, pos, null)
            end = Offset(pos[0], pos[1])
        } while (m.nextContour())
    }
    return out
}

private class Piece(val path: APath, val rings: List<List<Offset>>)

/** The separate pieces of an outline, with crumbs and hairline holes thrown away. */
private fun pieces(path: APath): List<Piece> {
    val contours = pathToContours(path).map { it.copy(closed = true) }
    val flat = contours.map { flatten(it) }
    val keep = contours.indices.filter { flat[it].size >= 3 && !isCrumb(flat[it]) }
    val rings = keep.map { flat[it] }
    return groupRings(rings).map { group ->
        val p = contoursToPath(group.map { contours[keep[it]] }, APath.FillType.EVEN_ODD)
        Piece(p, group.map { rings[it] })
    }
}

/** [path] with the cuts left by lines closed; inside [within] when given. */
private fun closeCuts(path: APath, within: APath?): APath {
    val big = grown(path, WALL_WIDTH * 2f) ?: return path
    return if (within == null) big else pathOp(big, within, APath.Op.INTERSECT) ?: path
}

/** Union of outlines as one clean path; null when it fails or nothing is left. */
private fun unite(paths: List<APath>): APath? {
    var acc = paths.firstOrNull() ?: return null
    for (p in paths.drop(1)) acc = pathOp(acc, p, APath.Op.UNION) ?: return null
    val parts = pieces(acc)
    if (parts.isEmpty()) return null
    val out = APath()
    out.fillType = APath.FillType.EVEN_ODD
    for (part in parts) out.addPath(part.path)
    return out
}

private class Cell(val path: APath, val cover: Set<Long>, val top: Shape)

/** [path] grown by [size] / 2 on every side, as one clean outline; null when it fails. */
private fun grown(path: APath, size: Float): APath? {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    paint.style = Paint.Style.FILL_AND_STROKE
    paint.strokeWidth = size
    paint.strokeJoin = Paint.Join.ROUND
    paint.strokeCap = Paint.Cap.ROUND
    val out = APath()
    paint.getFillPath(path, out)
    return pathOp(out, path, APath.Op.UNION)
}

/**
 * Gaps that close once the drawing is grown by [size]: each hole of the grown drawing, taken back
 * to its real edges. Pieces already enclosed on their own come from the caller, so a hole of the
 * plain drawing that is also a hole of the grown one is not counted twice.
 */
private fun closedGaps(covered: APath, size: Float): List<APath> {
    val big = grown(covered, size) ?: return emptyList()
    val contours = pathToContours(big).map { it.copy(closed = true) }
    val flat = contours.map { flatten(it) }
    val solid = contours.indices.filter { flat[it].size >= 3 }
    val rings = solid.map { flat[it] }
    val out = ArrayList<APath>()
    for (k in rings.indices) {
        if (ringDepth(rings, k) % 2 == 0 || isCrumb(rings[k])) continue
        val hole = contoursToPath(listOf(contours[solid[k]]), APath.FillType.WINDING)
        val wide = grown(hole, size) ?: continue
        val gap = pathOp(wide, covered, APath.Op.DIFFERENCE) ?: continue
        if (!isSliver(gap)) out.add(gap)
    }
    return out
}

/**
 * Cuts [sources] (back to front) into pieces and finds the gaps they enclose; null on failure.
 * With a [gapSize] above zero, openings up to that wide count as closed, so a shape drawn with
 * a small break still encloses its inside.
 */
fun startBuild(sources: List<Shape>, gapColor: Long, gapSize: Float = 0f, walls: List<Shape> = emptyList()): BuildState? {
    var cells = listOf<Cell>()
    var covered = APath()
    for (s in sources) {
        val next = ArrayList<Cell>()
        for (c in cells) {
            val inside = pathOp(c.path, s.path, APath.Op.INTERSECT) ?: return null
            val outside = pathOp(c.path, s.path, APath.Op.DIFFERENCE) ?: return null
            if (!isSliver(inside)) next.add(Cell(inside, c.cover + s.id, s))
            if (!isSliver(outside)) next.add(Cell(outside, c.cover, c.top))
        }
        val rest = pathOp(s.path, covered, APath.Op.DIFFERENCE) ?: return null
        if (!isSliver(rest)) next.add(Cell(rest, setOf(s.id), s))
        covered = pathOp(covered, s.path, APath.Op.UNION) ?: return null
        cells = next
        if (cells.size > BUILD_MAX_REGIONS) return null
    }
    // Lines cut the pieces they cross and close the gaps they span, but stay lines.
    if (walls.isNotEmpty()) {
        var wall: APath? = null
        for (w in walls) {
            val band = lpBand(centreOf(w), WALL_WIDTH)
            wall = if (wall == null) band else pathOp(wall, band, APath.Op.UNION) ?: return null
        }
        val cut = wall ?: APath()
        cells = cells.mapNotNull { c ->
            val rest = pathOp(c.path, cut, APath.Op.DIFFERENCE) ?: return null
            if (isSliver(rest)) null else Cell(rest, c.cover, c.top)
        }
        covered = pathOp(covered, cut, APath.Op.UNION) ?: return null
    }
    val regions = ArrayList<Region>()
    var id = 0
    for (c in cells) {
        for (part in pieces(c.path)) {
            val shape = customShape(0L, part.path, c.top.style, c.top.color, c.top.gradient, c.top.appearance)
                .carrying(c.top)
            regions.add(Region(id++, shape, part.rings, c.cover, c.top.id))
        }
    }
    val contours = pathToContours(covered).map { it.copy(closed = true) }
    val flat = contours.map { flatten(it) }
    val solid = contours.indices.filter { flat[it].size >= 3 }
    val rings = solid.map { flat[it] }
    val bridged = if (gapSize > 0f) closedGaps(covered, gapSize) else emptyList()
    val own = ArrayList<APath>()
    for (k in rings.indices) {
        if (ringDepth(rings, k) % 2 == 0 || isCrumb(rings[k])) continue
        val hole = contoursToPath(listOf(contours[solid[k]]), APath.FillType.WINDING)
        val gap = pathOp(hole, covered, APath.Op.DIFFERENCE) ?: continue
        own.add(gap)
    }
    // A closed-up gap takes in the plain hole inside it (so no corner is lost); the rest stay as they are.
    val used = HashSet<Int>()
    val gapPaths = ArrayList<APath>()
    for (g in bridged) {
        var merged = g
        own.forEachIndexed { i, o ->
            val overlap = pathOp(merged, o, APath.Op.INTERSECT)
            if (overlap != null && !isSliver(overlap)) {
                merged = pathOp(merged, o, APath.Op.UNION) ?: merged
                used.add(i)
            }
        }
        gapPaths.add(merged)
    }
    own.forEachIndexed { i, o -> if (i !in used) gapPaths.add(o) }
    for (gap in gapPaths) {
        for (part in pieces(gap)) {
            val shape = customShape(0L, part.path, PaintStyle.Fill, gapColor)
            regions.add(Region(id++, shape, part.rings, emptySet(), null))
        }
    }
    val edges = wallEdges(walls, sources) ?: return null
    // Lines alone (no pieces) are a session too: their edges can be set free, joined, deleted or painted.
    if ((regions.isEmpty() && edges.isEmpty()) || regions.size > BUILD_MAX_REGIONS) return null
    return BuildState(
        sources.map { it.id }.toSet(), regions, nextRegion = id, walled = walls.isNotEmpty(),
        edges = edges, walls = walls.map { it.id }.toSet(), nextEdge = edges.size,
    )
}

private fun distToPoly(p: Offset, pts: List<Offset>): Float {
    var best = Float.MAX_VALUE
    for (i in 0 until pts.size - 1) best = minOf(best, distToSegment(p, pts[i], pts[i + 1]))
    return best
}

/** The line edge within [tol] of [p], the nearest one. */
fun BuildState.edgeAt(p: Offset, tol: Float): BuildEdge? {
    var best: BuildEdge? = null
    var near = tol
    for (e in edges) {
        val d = distToPoly(p, e.pts)
        if (d <= near) {
            near = d
            best = e
        }
    }
    return best
}

/** The two pieces that share the border within [tol] of [p]; empty when [p] is not on such a border. */
fun BuildState.borderAt(p: Offset, tol: Float): List<Int> {
    val near = ArrayList<Pair<Int, Float>>()
    for (r in regions) {
        val box = r.shape.box
        if (p.x < box.left - tol || p.x > box.right + tol || p.y < box.top - tol || p.y > box.bottom + tol) continue
        var best = Float.MAX_VALUE
        for (ring in r.rings) {
            for (i in ring.indices) best = minOf(best, distToSegment(p, ring[i], ring[(i + 1) % ring.size]))
        }
        if (best <= tol) near.add(r.id to best)
    }
    if (near.size < 2) return emptyList()
    return near.sortedBy { it.second }.take(2).map { it.first }
}

/**
 * The live merge preview grown by one piece: [acc] is the union so far (of every piece of [ids]
 * but the last), so a stroke over any number of pieces costs one union per new piece.
 * Null for fewer than two pieces or a failure.
 */
fun BuildState.previewGrow(acc: APath?, ids: List<Int>): APath? {
    if (ids.size < 2) return null
    val last = regions.firstOrNull { it.id == ids.last() } ?: return acc
    val base = if (ids.size > 2) {
        acc ?: return null
    } else {
        (regions.firstOrNull { it.id == ids.first() } ?: return null).shape.path
    }
    return pathOp(base, last.shape.path, APath.Op.UNION)
}

/** What a finished stroke over the pieces [ids] (in touch order) does; null when it fails. */
fun BuildState.apply(ids: List<Int>, mode: BuildMode, color: Long?): BuildState? {
    val hit = ids.mapNotNull { id -> regions.firstOrNull { it.id == id } }
    if (hit.isEmpty()) return this
    val set = hit.map { it.id }.toSet()
    fun recolor(s: Shape): Shape = if (color == null) s else recolorFill(s, color)
    return when (mode) {
        BuildMode.Delete -> copy(
            regions = regions.filter { it.id !in set },
            cut = cut + hit.flatMap { it.cover },
            deletedAny = true,
        )
        BuildMode.Paint -> copy(
            regions = regions.map {
                if (it.id in set) it.copy(shape = recolor(it.shape), independent = true) else it
            },
        )
        BuildMode.Merge -> if (hit.size == 1) {
            // A single tap lifts the piece out as a shape of its own.
            copy(
                regions = regions.map {
                    if (it.id in set) it.copy(shape = recolor(it.shape), independent = true) else it
                },
            )
        } else {
            val joined = unite(hit.map { it.shape.path }) ?: return null
            val path = if (walled) closeCuts(joined, null) else joined
            // A gap only lends its color when nothing else was touched.
            val base = (hit.firstOrNull { it.cover.isNotEmpty() || it.independent } ?: hit[0]).shape
            val shape = recolor(customShape(0L, path, base.style, base.color, base.gradient, base.appearance).carrying(base))
            val rings = pathToContours(path).map { flatten(it.copy(closed = true)) }.filter { it.size >= 3 }
            val merged = Region(
                nextRegion, shape, rings, hit.flatMap { it.cover }.toSet(), null, independent = true,
            )
            copy(
                regions = regions.filter { it.id !in set } + merged,
                nextRegion = nextRegion + 1,
            )
        }
    }
}

/** What a finished stroke over the line edges [ids] (in touch order) does; null when it fails. */
fun BuildState.applyEdges(ids: List<Int>, mode: BuildMode, color: Long?): BuildState? {
    val hit = ids.mapNotNull { id -> edges.firstOrNull { it.id == id } }
    if (hit.isEmpty()) return this
    val set = hit.map { it.id }.toSet()
    fun lifted(e: BuildEdge): BuildEdge =
        if (color == null) e.copy(independent = true) else e.copy(shape = recolorBorder(e.shape, color), independent = true)
    return when (mode) {
        BuildMode.Delete -> copy(
            edges = edges.filter { it.id !in set },
            cutWalls = cutWalls + hit.flatMap { it.owners },
            deletedAny = true,
        )
        BuildMode.Paint -> copy(edges = edges.map { if (it.id in set) lifted(it) else it })
        BuildMode.Merge -> if (hit.size == 1) {
            // A single tap sets the edge free as a line of its own.
            copy(edges = edges.map { if (it.id in set) lifted(it) else it })
        } else {
            val path = chain(hit.map { it.path })
            val base = hit[0].shape
            var shape = customShape(0L, path, base.style, base.color, base.gradient, base.appearance).carrying(base)
            if (color != null) shape = recolorBorder(shape, color)
            val joined = BuildEdge(nextEdge, hit.flatMap { it.owners }.toSet(), path, hit.flatMap { it.pts }, shape, independent = true)
            copy(edges = edges.filter { it.id !in set } + joined, nextEdge = nextEdge + 1)
        }
    }
}

/**
 * The drawing after the session. Untouched sources stay as they were; a touched one keeps its
 * remaining visible pieces together, and every independent piece becomes its own shape. A touched
 * line keeps the edges that were left alone as one line; every independent edge is a line of its own.
 * Returns the shapes and the ids of the independent ones; null when a union fails.
 */
fun BuildState.finish(all: List<Shape>, firstId: Long): Pair<List<Shape>, List<Long>>? {
    var id = firstId
    val free = regions.filter { it.independent }
    val freeEdges = edges.filter { it.independent }
    val affected = cut + free.flatMap { it.cover } + cutWalls + freeEdges.flatMap { it.owners }
    val made = free.map { it.shape.copy(id = id++) } + freeEdges.map { it.shape.copy(id = id++) }
    val top = all.indexOfLast { it.id in affected }
    val out = ArrayList<Shape>()
    all.forEachIndexed { i, s ->
        if (s.id !in affected) {
            out.add(s)
        } else if (s.id in walls) {
            val rest = edges.filter { !it.independent && it.wall == s.id }
            if (rest.isNotEmpty()) {
                val look = rest[0].shape
                val path = chain(rest.map { it.path })
                out.add(customShape(s.id, path, look.style, look.color, look.gradient, look.appearance).carrying(s, whole = true))
            }
        } else {
            val rest = regions.filter { !it.independent && it.owner == s.id }
            if (rest.isNotEmpty()) {
                val joined = unite(rest.map { it.shape.path }) ?: return null
                val path = if (walled) closeCuts(joined, s.path) else joined
                out.add(customShape(s.id, path, s.style, s.color, s.gradient, s.appearance).carrying(s, whole = true))
            }
        }
        if (i == top) out.addAll(made)
    }
    if (top < 0) out.addAll(made)
    return out to made.map { it.id }
}
