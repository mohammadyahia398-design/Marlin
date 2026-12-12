package com.marlin.app

import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import kotlin.math.ceil
import kotlin.math.floor
import android.graphics.Path as APath

/*
 * «تحويل إلى مسارات»: everything a shape paints live (kind, corners, borders, several fills,
 * pattern) becomes plain filled outlines.
 */

/** A pattern needing more cells than this is not turned into shapes. */
private const val PATHIFY_CELLS_MAX = 4000

/** Nothing about [s] itself is live: it is already one filled path. */
fun isPlainPath(s: Shape): Boolean =
    s.kind == ShapeKind.Custom && s.style == PaintStyle.Fill && s.appearance == null && s.corners.isEmpty()

/** The marks of [p] laid over the box [r] of a shape, as one path; null when there are too many. */
private fun patternMarks(r: RectF, p: PatternFill): APath? {
    val cell = p.cell()
    val t = maxOf(p.size * p.mark / 100f, 0.25f)
    val place = Matrix()
    place.setRotate(p.angle)
    place.postTranslate(r.left, r.top)
    val back = Matrix()
    if (!place.invert(back)) return null
    val area = RectF(r)
    back.mapRect(area)
    val x0 = floor(area.left / cell).toInt()
    val x1 = ceil(area.right / cell).toInt()
    val y0 = floor(area.top / cell).toInt()
    val y1 = ceil(area.bottom / cell).toInt()
    if ((x1 - x0).toLong() * (y1 - y0) > PATHIFY_CELLS_MAX) return null
    val out = APath()
    val cw = APath.Direction.CW
    val left = x0 * cell
    val right = x1 * cell
    val top = y0 * cell
    val bottom = y1 * cell
    when (p.kind) {
        PatternKind.Dots -> for (i in x0 until x1) for (j in y0 until y1) {
            out.addCircle((i + 0.5f) * cell, (j + 0.5f) * cell, t / 2f, cw)
        }
        PatternKind.Stripes, PatternKind.Grid -> {
            for (j in y0 until y1) {
                val y = (j + 0.5f) * cell
                out.addRect(left, y - t / 2f, right, y + t / 2f, cw)
            }
            if (p.kind == PatternKind.Grid) for (i in x0 until x1) {
                val x = (i + 0.5f) * cell
                out.addRect(x - t / 2f, top, x + t / 2f, bottom, cw)
            }
        }
        PatternKind.Checker -> {
            val h = cell / 2f
            for (i in x0 until x1) for (j in y0 until y1) {
                val x = i * cell
                val y = j * cell
                out.addRect(x, y, x + h, y + h, cw)
                out.addRect(x + h, y + h, x + cell, y + cell, cw)
            }
        }
        PatternKind.Hatch -> {
            // Both diagonals through every cell corner, long enough to cross the whole box.
            val lines = APath()
            val tall = bottom - top
            for (k in floor((left - bottom) / cell).toInt()..ceil((right - top) / cell).toInt()) {
                lines.moveTo(k * cell + top, top)
                lines.lineTo(k * cell + top + tall, bottom)
            }
            for (k in floor((left + top) / cell).toInt()..ceil((right + bottom) / cell).toInt()) {
                lines.moveTo(k * cell - top, top)
                lines.lineTo(k * cell - top - tall, bottom)
            }
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = t
            paint.getFillPath(lines, out)
        }
    }
    out.transform(place)
    return out
}

/**
 * [s] as filled outlines, bottom first: the first keeps its id and its shadows. Null when some
 * part cannot be made, so nothing of the look is lost silently.
 */
fun pathParts(s: Shape, newId: () -> Long): List<Shape>? {
    if (isPlainPath(s)) return listOf(s)
    val parts = ArrayList<Shape>()
    fun add(path: APath, color: Long, gradient: Gradient?) {
        val first = parts.isEmpty()
        parts += customShape(if (first) s.id else newId(), path, PaintStyle.Fill, color, gradient).copy(
            mix = s.mix, mask = s.mask, layer = s.layer, name = s.name, hidden = s.hidden,
            locked = s.locked, groups = s.groups, shadows = if (first) s.shadows else emptyList(),
        )
    }
    val ap = s.appearance
    if (ap == null) {
        val out = if (s.style == PaintStyle.Fill) s.path else borderOutline(s.path, s.style) ?: return null
        add(out, s.color, s.gradient)
        return parts
    }
    for (f in ap.fills) {
        val p = f.pattern
        if (p == null) {
            add(s.path, f.color, f.gradient)
            continue
        }
        val marks = patternMarks(boundsOf(s.path), p) ?: return null
        val cut = safeOp(marks, s.path, APath.Op.INTERSECT) ?: return null
        if (((p.bg shr 24) and 0xFFL) != 0L) add(s.path, p.bg, null)
        if (!cut.isEmpty) add(cut, f.color, null)
    }
    for (bd in ap.borders) {
        if (!(bd.width > 0f)) continue
        add(borderLayerOutline(s.path, bd) ?: return null, bd.color, bd.gradient)
    }
    return if (parts.isEmpty()) null else parts
}
