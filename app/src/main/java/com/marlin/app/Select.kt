package com.marlin.app

import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.positionChange
import android.graphics.RectF
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt
import android.graphics.Paint
import android.graphics.Path as APath

/** Which picking tool is on above the select tool. */
enum class PickMode { Off, Wand, Lasso, Path, Rect, Ellipse }

class PickState {
    var mode by mutableStateOf(PickMode.Off)

    /** The loop being drawn now, in world coordinates. */
    var lasso by mutableStateOf<List<Offset>>(emptyList())

    /** The selection box being dragged on empty canvas: its two corners, in world coordinates. */
    var marquee by mutableStateOf<Pair<Offset, Offset>?>(null)
}

/** How far apart two colors may be (0 to 1) and still count as alike for the magic wand. */
private const val WAND_TOLERANCE = 0.1f

private fun rgbDistance(a: Long, b: Long): Float {
    val dr = ((a shr 16) and 0xFF) - ((b shr 16) and 0xFF)
    val dg = ((a shr 8) and 0xFF) - ((b shr 8) and 0xFF)
    val db = (a and 0xFF) - (b and 0xFF)
    return sqrt((dr * dr + dg * dg + db * db).toFloat()) / 441.67f
}

private fun fillColorOf(s: Shape): Long = s.appearance?.fills?.firstOrNull()?.color ?: s.color

private fun firstBorder(s: Shape): BorderLayer? = s.appearance?.borders?.firstOrNull()

/** True when [s] looks like [base] in fill color, border color or border width. */
private fun looksLike(base: Shape, s: Shape): Boolean {
    if (rgbDistance(fillColorOf(base), fillColorOf(s)) <= WAND_TOLERANCE) return true
    val b1 = firstBorder(base) ?: return false
    val b2 = firstBorder(s) ?: return false
    if (rgbDistance(b1.color, b2.color) <= WAND_TOLERANCE) return true
    return abs(b1.width - b2.width) <= 0.2f * max(b1.width, b2.width)
}

fun Editor.togglePick(mode: PickMode) {
    if (pick.mode == mode) {
        pick.mode = PickMode.Off
        pick.lasso = emptyList()
        message = null
        return
    }
    eyedropperOn = false
    freeTransformOn = false
    pick.mode = mode
    pick.lasso = emptyList()
    message = when (mode) {
        PickMode.Wand -> str(R.string.ed_316)
        PickMode.Path -> str(R.string.ed_317)
        PickMode.Rect -> str(R.string.ed_rect_hint)
        PickMode.Ellipse -> str(R.string.ed_ellipse_hint)
        else -> str(R.string.ed_318)
    }
}

private fun Editor.applyPicked(ids: List<Long>) {
    selectedIds = if (multiSelect) (selectedIds + ids).distinct() else ids
}

/** Selects every shape that looks like the one at [p] (color, border color or border width). */
fun Editor.wandPick(p: Offset, tolPx: Float) {
    val base = hitTest(p, tolPx)
    if (base == null) {
        message = str(R.string.ed_116)
        return
    }
    val like = pickable().filter { it.id == base.id || looksLike(base, it) }
    applyPicked(like.map { it.id })
    message = if (like.size > 1) null else str(R.string.ed_319)
}

/** Selects the shapes touched by the box [a]–[b] (world coordinates), or lying wholly inside it; with [oval] the ellipse drawn in that box takes the box's place. */
fun Editor.marqueeSelect(a: Offset, b: Offset, oval: Boolean = false) {
    val l = min(a.x, b.x)
    val t = min(a.y, b.y)
    val r = max(a.x, b.x)
    val bt = max(a.y, b.y)
    val rect = APath()
    if (oval) rect.addOval(RectF(l, t, r, bt), APath.Direction.CW) else rect.addRect(l, t, r, bt, APath.Direction.CW)
    val hit = pickable().filter { s ->
        val bx = s.box
        // A shape inside the box may still stick out of the ellipse, so only the box test may shortcut.
        val inside = !oval && bx.left >= l && bx.right <= r && bx.top >= t && bx.bottom <= bt
        if (inside) {
            true
        } else {
            val out = APath()
            out.op(s.path, rect, APath.Op.INTERSECT) && !out.isEmpty
        }
    }
    if (hit.isEmpty()) {
        message = str(R.string.ed_320)
        return
    }
    applyPicked(hit.map { it.id })
    message = null
}

/** Selects the shapes inside or touched by the free loop [points] (world coordinates). */
fun Editor.lassoSelect(points: List<Offset>) {
    if (points.size < 3) {
        message = str(R.string.ed_321)
        return
    }
    val loop = APath()
    loop.moveTo(points[0].x, points[0].y)
    for (i in 1 until points.size) loop.lineTo(points[i].x, points[i].y)
    loop.close()
    val hit = pickable().filter { s ->
        val out = APath()
        out.op(s.path, loop, APath.Op.INTERSECT) && !out.isEmpty
    }
    if (hit.isEmpty()) {
        message = str(R.string.ed_322)
        return
    }
    applyPicked(hit.map { it.id })
    message = null
}

/**
 * Selects every shape the open line [points] (world coordinates) crosses, thickened by [halfWidth] each side.
 * A shape counts when the line passes over its area or over its outline (so open paths and unfilled shapes work too).
 */
fun Editor.pathSelect(points: List<Offset>, halfWidth: Float) {
    if (points.size < 2) {
        message = str(R.string.ed_046)
        return
    }
    val line = APath()
    line.moveTo(points[0].x, points[0].y)
    for (i in 1 until points.size) line.lineTo(points[i].x, points[i].y)
    val pen = Paint().apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    pen.strokeWidth = max(halfWidth * 2f, 0.5f)
    val band = APath()
    pen.getFillPath(line, band)
    val edge = Paint().apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        strokeWidth = max(halfWidth, 0.5f)
    }
    val hit = pickable().filter { s ->
        val area = APath()
        if (area.op(s.path, band, APath.Op.INTERSECT) && !area.isEmpty) return@filter true
        val outline = APath()
        edge.getFillPath(s.path, outline)
        val out = APath()
        out.op(outline, band, APath.Op.INTERSECT) && !out.isEmpty
    }
    if (hit.isEmpty()) {
        message = str(R.string.ed_323)
        return
    }
    applyPicked(hit.map { it.id })
    message = null
}

/** One finger: a tap for the wand, a loop for the lasso, a line for path select. Two fingers zoom and pan. */
internal suspend fun AwaitPointerEventScope.pickGesture(
    editor: Editor,
    down: PointerInputChange,
    slop: Float,
    tolerance: Float,
) {
    val lasso = editor.pick.mode == PickMode.Lasso || editor.pick.mode == PickMode.Path
    val pts = mutableListOf<Offset>()
    if (lasso) pts += editor.toWorld(down.position)
    val rect = editor.pick.mode == PickMode.Rect || editor.pick.mode == PickMode.Ellipse
    val start = editor.toWorld(down.position)
    var moved = false
    var multi = false
    while (true) {
        val event = awaitPointerEvent()
        val pressed = event.changes.count { it.pressed }
        if (pressed >= 2) {
            if (!multi) {
                multi = true
                editor.pick.lasso = emptyList()
            }
            editor.zoomPan(event.calculateZoom(), event.calculatePan(), event.calculateCentroid())
        } else if (!multi && pressed == 1) {
            val ch = event.changes.first()
            if (!moved && (ch.position - down.position).getDistance() > slop) moved = true
            if (rect) {
                if (moved) editor.pick.marquee = start to editor.toWorld(ch.position)
            } else if (lasso) {
                if (moved) {
                    pts += editor.toWorld(ch.position)
                    editor.pick.lasso = pts.toList()
                }
            } else if (moved) {
                editor.zoomPan(1f, ch.positionChange(), ch.position)
            }
        }
        event.changes.forEach { it.consume() }
        if (pressed == 0) break
    }
    editor.pick.lasso = emptyList()
    val box = editor.pick.marquee
    editor.pick.marquee = null
    if (multi) return
    if (rect) {
        if (moved && box != null) editor.marqueeSelect(box.first, box.second, editor.pick.mode == PickMode.Ellipse)
    } else if (lasso) {
        if (moved) {
            if (editor.pick.mode == PickMode.Path) {
                editor.pathSelect(pts, tolerance / editor.scale / 2f)
            } else {
                editor.lassoSelect(pts)
            }
        }
    } else if (!moved) {
        editor.wandPick(editor.toWorld(down.position), tolerance)
    }
}
