package com.marlin.app

import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt

/** A guide the user pulled out of a ruler: vertical = a line at x = [at], otherwise at y = [at] (world units). */
data class RulerGuide(val id: Int, val vertical: Boolean, val at: Float)

private val RulerBg = Palette.gray100
private val RulerEdge = Palette.gray400
private val RulerInk = 0xFF4B5563.toInt()
private val GuideLine = Palette.cyan
private val GuideLocked = Palette.cyanHalf

const val RULER_DP = 22

/** The guide within [tol] world units of [p], the nearest one; null when none. */
internal fun nearestGuide(list: List<RulerGuide>, p: Offset, tol: Float): RulerGuide? {
    var best: RulerGuide? = null
    var bestD = tol
    for (g in list) {
        val d = abs((if (g.vertical) p.x else p.y) - g.at)
        if (d <= bestD) {
            bestD = d
            best = g
        }
    }
    return best
}

/** Shift that puts the closest of [values] on a guide, with that guide's position; null when none is near. */
internal fun guidePull(list: List<RulerGuide>, vertical: Boolean, values: FloatArray, tol: Float): Pair<Float, Float>? {
    var best: Pair<Float, Float>? = null
    var bestD = tol
    for (g in list) {
        if (g.vertical != vertical) continue
        for (v in values) {
            val d = abs(g.at - v)
            if (d <= bestD) {
                bestD = d
                best = (g.at - v) to g.at
            }
        }
    }
    return best
}

fun guidesToJson(list: List<RulerGuide>): JSONArray {
    val out = JSONArray()
    for (g in list) out.put(JSONArray().put(if (g.vertical) "v" else "h").put((g.at * 1000.0).roundToInt() / 1000.0))
    return out
}

/** The guides saved in a project text; empty when there are none or the text is unreadable. */
fun guidesFromProject(text: String): List<RulerGuide> {
    try {
        val arr = JSONObject(text).optJSONArray("guides") ?: return emptyList()
        val out = ArrayList<RulerGuide>()
        for (i in 0 until arr.length()) {
            val row = arr.getJSONArray(i)
            val at = row.getDouble(1).toFloat()
            if (at.isNaN() || at.isInfinite()) continue
            out.add(RulerGuide(i + 1, row.getString(0) == "v", at))
        }
        return out
    } catch (e: Exception) {
        return emptyList()
    }
}

/** Spacing of the labelled ticks (world units) and how many small ticks sit between two of them. */
private fun rulerStep(scale: Float): Pair<Float, Int> {
    val raw = 60f / scale
    val base = 10f.pow(floor(log10(raw)))
    val m = raw / base
    val mant = when {
        m <= 1f -> 1
        m <= 2f -> 2
        m <= 5f -> 5
        else -> 10
    }
    return (mant * base) to (if (mant == 2) 4 else 5)
}

/** True when the top ruler reads world x (the view turned less than 45° either way), false when it reads y. */
internal fun topReadsX(editor: Editor): Boolean {
    val r = Math.toRadians(editor.viewAngle.toDouble())
    return abs(kotlin.math.cos(r)) >= abs(kotlin.math.sin(r))
}

/**
 * The ticks of one ruler: the world value (x when [readX], else y, from [origin]) along the screen
 * line from [from] to [to], as (screen point, value, major) for every small step.
 */
private fun rulerTicks(editor: Editor, from: Offset, to: Offset, readX: Boolean, origin: Float, minor: Float): List<Triple<Offset, Float, Int>> {
    val a0 = editor.toWorld(from)
    val a1 = editor.toWorld(to)
    val v0 = (if (readX) a0.x else a0.y) - origin
    val v1 = (if (readX) a1.x else a1.y) - origin
    if (abs(v1 - v0) < minor) return emptyList()
    val lo = ceil(minOf(v0, v1) / minor).toInt()
    val hi = floor(maxOf(v0, v1) / minor).toInt()
    val out = ArrayList<Triple<Offset, Float, Int>>()
    for (i in lo..hi) {
        val f = (i * minor - v0) / (v1 - v0)
        out.add(Triple(from + (to - from) * f, i * minor, i))
    }
    return out
}

/** The screen ends of guide [g] across the whole view: a world line, so it turns with the view. */
private fun guideEnds(editor: Editor, g: RulerGuide, w: Float, h: Float): Pair<Offset, Offset> {
    val corners = listOf(Offset.Zero, Offset(w, 0f), Offset(0f, h), Offset(w, h)).map { editor.toWorld(it) }
    return if (g.vertical) {
        editor.toScreen(Offset(g.at, corners.minOf { it.y })) to editor.toScreen(Offset(g.at, corners.maxOf { it.y }))
    } else {
        editor.toScreen(Offset(corners.minOf { it.x }, g.at)) to editor.toScreen(Offset(corners.maxOf { it.x }, g.at))
    }
}

/**
 * Rulers along the top and the left edge (zero at the active board's corner) and the guides, in screen
 * space. With the view turned, the guides turn with the drawing and each ruler reads the world axis
 * closest to its own direction.
 */
internal fun DrawScope.drawRulers(editor: Editor) {
    val s = editor.scale
    val t = RULER_DP.dp.toPx()
    val hair = Dimens.hairline.toPx()
    val lineColor = if (editor.guidesLocked) GuideLocked else GuideLine
    for (g in editor.rulerGuides) {
        val (a, b) = guideEnds(editor, g, size.width, size.height)
        drawLine(lineColor, a, b, strokeWidth = hair)
    }
    drawRect(RulerBg, topLeft = Offset.Zero, size = Size(size.width, t))
    drawRect(RulerBg, topLeft = Offset.Zero, size = Size(t, size.height))
    drawLine(RulerEdge, Offset(0f, t), Offset(size.width, t), strokeWidth = hair)
    drawLine(RulerEdge, Offset(t, 0f), Offset(t, size.height), strokeWidth = hair)

    val board = editor.boards.getOrNull(editor.activeBoard)
    val ox = board?.x ?: 0f
    val oy = board?.y ?: 0f
    val (step, div) = rulerStep(s)
    val minor = step / div
    val paint = android.graphics.Paint().apply {
        color = RulerInk
        textSize = Dimens.rulerText.toPx()
        isAntiAlias = true
    }
    val c = drawContext.canvas.nativeCanvas
    val tick = Dimens.rulerTick.toPx()
    val topX = topReadsX(editor)

    // Top ruler.
    for ((p, v, i) in rulerTicks(editor, Offset(0f, t), Offset(size.width, t), topX, if (topX) ox else oy, minor)) {
        if (p.x < t) continue
        val major = i % div == 0
        drawLine(RulerEdge, Offset(p.x, t - (if (major) t * 0.6f else tick)), Offset(p.x, t), strokeWidth = hair)
        if (major) c.drawText(v.roundToInt().toString(), p.x + Dimens.pad4.toPx(), t * 0.5f, paint)
    }
    // Left ruler, labels turned to read upward.
    for ((p, v, i) in rulerTicks(editor, Offset(t, 0f), Offset(t, size.height), !topX, if (topX) oy else ox, minor)) {
        if (p.y < t) continue
        val major = i % div == 0
        drawLine(RulerEdge, Offset(t - (if (major) t * 0.6f else tick), p.y), Offset(t, p.y), strokeWidth = hair)
        if (major) {
            val px = t * 0.5f
            val py = p.y - Dimens.pad4.toPx()
            c.save()
            c.rotate(-90f, px, py)
            c.drawText(v.roundToInt().toString(), px, py, paint)
            c.restore()
        }
    }
    drawRect(RulerBg, topLeft = Offset.Zero, size = Size(t, t))

    // The position of the guide being dragged, next to the finger.
    val (gid, at) = editor.guideLabel ?: return
    val g = editor.rulerGuides.firstOrNull { it.id == gid } ?: return
    val label = (g.at - if (g.vertical) ox else oy).roundToInt().toString()
    val pad = Dimens.pad4.toPx()
    val wText = paint.measureText(label)
    val x = (at.x + Dimens.pad16.toPx()).coerceAtMost(size.width - wText - pad * 2f)
    val y = (at.y - Dimens.pad16.toPx()).coerceAtLeast(t + pad)
    drawRect(RulerBg, topLeft = Offset(x, y), size = Size(wText + pad * 2f, paint.textSize + pad * 2f))
    c.drawText(label, x + pad, y + pad + paint.textSize * 0.85f, paint)
}

/** A touch that starts on a ruler pulls a new guide out of it; letting go back over the ruler drops it. */
internal suspend fun AwaitPointerEventScope.rulerGesture(editor: Editor, down: PointerInputChange, ruler: Float) {
    down.consume()
    val fromLeft = down.position.x < ruler
    if (fromLeft && down.position.y < ruler) return
    val w = editor.toWorld(down.position)
    // With the view turned past 45°, the left ruler gives the guide that looks upright on screen.
    val vertical = if (topReadsX(editor)) fromLeft else !fromLeft
    val id = editor.guideNew(vertical, (if (vertical) w.x else w.y).roundToInt().toFloat()) ?: return
    guideDragLoop(editor, down, id, vertical, ruler, fromLeft)
}

/** A touch that starts on a guide moves it; dragging it back onto its ruler deletes it. */
internal suspend fun AwaitPointerEventScope.guideMoveGesture(
    editor: Editor,
    down: PointerInputChange,
    guide: RulerGuide,
    ruler: Float,
) {
    down.consume()
    val upright = if (topReadsX(editor)) guide.vertical else !guide.vertical
    guideDragLoop(editor, down, guide.id, guide.vertical, ruler, upright)
}

private suspend fun AwaitPointerEventScope.guideDragLoop(
    editor: Editor,
    down: PointerInputChange,
    id: Int,
    vertical: Boolean,
    ruler: Float,
    toLeft: Boolean,
) {
    var pos = down.position
    editor.guideLabel = id to pos
    while (true) {
        val event = awaitPointerEvent()
        val pressed = event.changes.count { it.pressed }
        if (pressed == 1) {
            pos = event.changes.first().position
            val w = editor.toWorld(pos)
            editor.guideMove(id, (if (vertical) w.x else w.y).roundToInt().toFloat())
            editor.guideLabel = id to pos
        }
        event.changes.forEach { it.consume() }
        if (pressed == 0) break
    }
    editor.guideLabel = null
    // Let go over the ruler it belongs to: the guide is gone.
    if (if (toLeft) pos.x < ruler else pos.y < ruler) editor.guideDrop(id)
}

/**
 * One finger previews the color under it and takes it on release; two fingers move the view.
 * A tap on another shape with a selection still copies that shape's whole look.
 */
internal suspend fun AwaitPointerEventScope.eyedropperGesture(
    editor: Editor,
    down: PointerInputChange,
    slop: Float,
    tolerance: Float,
) {
    var moved = false
    var multi = false
    var at = down.position
    editor.dropAt = at
    editor.dropColor = editor.sampleShot(at)
    try {
        while (true) {
            val event = awaitPointerEvent()
            val pressed = event.changes.count { it.pressed }
            if (pressed >= 2) {
                multi = true
                editor.dropAt = null
                editor.zoomPan(event.calculateZoom(), event.calculatePan(), event.calculateCentroid())
            } else if (!multi && pressed == 1) {
                at = event.changes.first { it.pressed }.position
                if (!moved && (at - down.position).getDistance() > slop) moved = true
                editor.dropAt = at
                editor.dropColor = editor.sampleShot(at)
            }
            event.changes.forEach { it.consume() }
            if (pressed == 0) break
        }
        if (multi) return
        val world = editor.toWorld(at)
        val source = editor.hitTest(world, tolerance)
        if (!moved && source != null && editor.selectedIds.any { it != source.id }) {
            editor.eyedropperPick(world, tolerance)
        } else {
            editor.sampleShot(at)?.let { editor.eyedropperApply(it) }
        }
    } finally {
        editor.dropAt = null
    }
}
