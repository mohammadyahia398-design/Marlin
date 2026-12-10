package com.marlin.app

import android.graphics.Paint
import androidx.compose.ui.geometry.Offset
import android.graphics.Path as APath

enum class BuildMode(val label: String) { Merge("دمج"), Delete("حذف"), Paint("تلوين") }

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
) {
    val changed: Boolean get() = deletedAny || regions.any { it.independent }

    fun regionAt(p: Offset): Region? = regions.firstOrNull { inRings(it.rings, p) }
}

const val BUILD_MAX_SHAPES = 48
const val GAP_SIZE_MAX = 60f
const val BUILD_MAX_REGIONS = 1000

/** The ready gap sizes of the builder: small, medium, large. */
val GAP_PRESETS = listOf("صغير" to 6f, "متوسط" to 16f, "كبير" to 36f)

/** How wide a line cuts the pieces it crosses. */
private const val WALL_WIDTH = 1f

private fun pathOp(a: APath, b: APath, type: APath.Op): APath? {
    val out = APath()
    return if (out.op(a, b, type)) out else null
}

private fun flatten(c: Contour): List<Offset> {
    val out = ArrayList<Offset>()
    for (i in 0 until c.segmentCount) {
        val b = c.segment(i)
        if (c.isLine(i)) out.add(b.p0) else for (k in 0 until 16) out.add(b.at(k / 16f))
    }
    return out
}

/**
 * What [customShape] leaves out, taken from [src]: shadows, groups, mix, mask and layer. With [whole]
 * the name, hidden and locked too (for the source shape itself, not for the pieces cut from it).
 */
private fun Shape.carrying(src: Shape, whole: Boolean = false): Shape {
    val c = copy(shadows = src.shadows, groups = src.groups, mix = src.mix, mask = src.mask, layer = src.layer)
    return if (whole) c.copy(name = src.name, hidden = src.hidden, locked = src.locked) else c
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
fun startBuild(sources: List<Shape>, gapColor: Long, gapSize: Float = 0f, walls: List<APath> = emptyList()): BuildState? {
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
            val band = lpBand(w, WALL_WIDTH)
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
    if (regions.isEmpty() || regions.size > BUILD_MAX_REGIONS) return null
    return BuildState(sources.map { it.id }.toSet(), regions, nextRegion = id, walled = walls.isNotEmpty())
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
    fun recolor(s: Shape): Shape = if (color == null) s else s.copy(color = color, gradient = null, appearance = null)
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

/**
 * The drawing after the session. Untouched sources stay as they were; a touched one keeps its
 * remaining visible pieces together, and every independent piece becomes its own shape.
 * Returns the shapes and the ids of the independent ones; null when a union fails.
 */
fun BuildState.finish(all: List<Shape>, firstId: Long): Pair<List<Shape>, List<Long>>? {
    var id = firstId
    val free = regions.filter { it.independent }
    val affected = cut + free.flatMap { it.cover }
    val made = free.map { it.shape.copy(id = id++) }
    val top = all.indexOfLast { it.id in affected }
    val out = ArrayList<Shape>()
    all.forEachIndexed { i, s ->
        if (s.id !in affected) {
            out.add(s)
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
