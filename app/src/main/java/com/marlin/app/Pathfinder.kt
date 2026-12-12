package com.marlin.app

import androidx.compose.ui.geometry.Offset
import android.graphics.Path as APath

/*
 * Trim and Merge: Pathfinder operations after which every piece keeps the paint of the shape
 * it came from. Crop already exists as the clipping mask («قناع القص»).
 */

private fun pfOp(a: APath, b: APath, type: APath.Op): APath? = safeOp(a, b, type)

/** True when the shape is painted with a fill, so its outline hides what lies behind it. */
fun Shape.isFilled(): Boolean {
    val ap = appearance
    return if (ap != null) ap.fills.isNotEmpty() else style == PaintStyle.Fill
}

/** The shapes left after a trim; [changed] is false when nothing overlapped. */
class Trimmed(val shapes: List<Shape>, val changed: Boolean)

/**
 * [ordered] runs from back to front. Each shape loses what the shapes in front of it cover, and a
 * shape that is fully covered goes. A shape nothing touches stays exactly as it was.
 * Null when a boolean operation fails.
 */
fun trimShapes(ordered: List<Shape>): Trimmed? {
    val kept = arrayOfNulls<Shape>(ordered.size)
    var front: APath? = null
    var changed = false
    for (i in ordered.indices.reversed()) {
        val s = ordered[i]
        val cover = front
        var result: Shape? = s
        if (cover != null) {
            val inter = pfOp(s.path, cover, APath.Op.INTERSECT) ?: return null
            if (!isSliver(inter)) {
                changed = true
                val visible = pfOp(s.path, cover, APath.Op.DIFFERENCE) ?: return null
                result = if (isSliver(visible)) {
                    null
                } else {
                    customShape(s.id, visible, s.style, s.color, s.gradient, s.appearance).copy(groups = s.groups, shadows = s.shadows, mix = s.mix)
                }
            }
        }
        kept[i] = result
        front = if (cover == null) APath(s.path) else pfOp(cover, s.path, APath.Op.UNION) ?: return null
    }
    return Trimmed(kept.filterNotNull(), changed)
}

private fun flattenRing(c: Contour): List<Offset> {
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

/** The separate pieces of an outline (each with its holes); crumbs are thrown away. */
fun separate(path: APath): List<APath> {
    val contours = pathToContours(path).map { it.copy(closed = true) }
    val flat = contours.map { flattenRing(it) }
    val keep = contours.indices.filter { flat[it].size >= 3 && !isCrumb(flat[it]) }
    val rings = keep.map { flat[it] }
    return groupRings(rings).map { group ->
        contoursToPath(group.map { contours[keep[it]] }, APath.FillType.EVEN_ODD)
    }
}

/** Shapes with the same paint belong together. */
private fun paintKey(s: Shape): List<Any?> = listOf(s.color, s.gradient, s.appearance, s.style)

/**
 * Trims [ordered] (back to front), then joins the touching pieces that share one paint into a
 * single shape; pieces that touch nothing stay as they were. Null when an operation fails.
 */
fun mergeShapes(ordered: List<Shape>, newId: () -> Long): List<Shape>? {
    val trimmed = trimShapes(ordered) ?: return null
    val groups = LinkedHashMap<List<Any?>, MutableList<Shape>>()
    for (s in trimmed.shapes) groups.getOrPut(paintKey(s)) { ArrayList() }.add(s)
    val out = ArrayList<Shape>()
    for (group in groups.values) {
        if (group.size == 1) {
            out.add(group[0])
            continue
        }
        var joined = group[0].path
        for (s in group.drop(1)) joined = pfOp(joined, s.path, APath.Op.UNION) ?: return null
        val parts = separate(joined)
        if (parts.isEmpty()) return null
        if (parts.size == group.size) {
            // Nothing joined: keep the shapes as they are.
            out.addAll(group)
            continue
        }
        val base = group.last()
        for (part in parts) {
            out.add(customShape(newId(), part, base.style, base.color, base.gradient, base.appearance).copy(shadows = base.shadows, mix = base.mix))
        }
    }
    return out
}
