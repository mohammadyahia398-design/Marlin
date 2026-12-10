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

private val RulerBg = Color(0xFFF3F4F6)
private val RulerEdge = Color(0xFF9CA3AF)
private val RulerInk = 0xFF4B5563.toInt()
private val GuideLine = Color(0xFF06B6D4)
private val GuideLocked = Color(0x8006B6D4)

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

/** Rulers along the top and the left edge (zero at the active board's corner) and the guides, in screen space. */
internal fun DrawScope.drawRulers(editor: Editor) {
    val s = editor.scale
    val o = editor.offset
    val t = RULER_DP.dp.toPx()
    val hair = Dimens.hairline.toPx()
    val lineColor = if (editor.guidesLocked) GuideLocked else GuideLine
    for (g in editor.rulerGuides) {
        if (g.vertical) {
            val x = o.x + g.at * s
            drawLine(lineColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = hair)
        } else {
            val y = o.y + g.at * s
            drawLine(lineColor, Offset(0f, y), Offset(size.width, y), strokeWidth = hair)
        }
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

    // Top ruler: x positions.
    var i = ceil(((0f - o.x) / s - ox) / minor).toInt()
    val last = floor(((size.width - o.x) / s - ox) / minor).toInt()
    while (i <= last) {
        val x = o.x + (ox + i * minor) * s
        if (x >= t) {
            val major = i % div == 0
            drawLine(RulerEdge, Offset(x, t - (if (major) t * 0.6f else tick)), Offset(x, t), strokeWidth = hair)
            if (major) c.drawText((i * minor).roundToInt().toString(), x + Dimens.pad2.toPx(), t * 0.5f, paint)
        }
        i++
    }
    // Left ruler: y positions, labels turned to read upward.
    i = ceil(((0f - o.y) / s - oy) / minor).toInt()
    val lastY = floor(((size.height - o.y) / s - oy) / minor).toInt()
    while (i <= lastY) {
        val y = o.y + (oy + i * minor) * s
        if (y >= t) {
            val major = i % div == 0
            drawLine(RulerEdge, Offset(t - (if (major) t * 0.6f else tick), y), Offset(t, y), strokeWidth = hair)
            if (major) {
                val px = t * 0.5f
                val py = y - Dimens.pad2.toPx()
                c.save()
                c.rotate(-90f, px, py)
                c.drawText((i * minor).roundToInt().toString(), px, py, paint)
                c.restore()
            }
        }
        i++
    }
    drawRect(RulerBg, topLeft = Offset.Zero, size = Size(t, t))
}

/** A touch that starts on a ruler pulls a new guide out of it; letting go back over the ruler drops it. */
internal suspend fun AwaitPointerEventScope.rulerGesture(editor: Editor, down: PointerInputChange, ruler: Float) {
    down.consume()
    val fromLeft = down.position.x < ruler
    if (fromLeft && down.position.y < ruler) return
    val w = editor.toWorld(down.position)
    val id = editor.guideNew(fromLeft, (if (fromLeft) w.x else w.y).roundToInt().toFloat()) ?: return
    guideDragLoop(editor, down, id, fromLeft, ruler)
}

/** A touch that starts on a guide moves it; dragging it back onto its ruler deletes it. */
internal suspend fun AwaitPointerEventScope.guideMoveGesture(
    editor: Editor,
    down: PointerInputChange,
    guide: RulerGuide,
    ruler: Float,
) {
    down.consume()
    guideDragLoop(editor, down, guide.id, guide.vertical, ruler)
}

private suspend fun AwaitPointerEventScope.guideDragLoop(
    editor: Editor,
    down: PointerInputChange,
    id: Int,
    vertical: Boolean,
    ruler: Float,
) {
    var pos = down.position
    while (true) {
        val event = awaitPointerEvent()
        val pressed = event.changes.count { it.pressed }
        if (pressed == 1) {
            pos = event.changes.first().position
            val w = editor.toWorld(pos)
            editor.guideMove(id, (if (vertical) w.x else w.y).roundToInt().toFloat())
        }
        event.changes.forEach { it.consume() }
        if (pressed == 0) break
    }
    if (if (vertical) pos.x < ruler else pos.y < ruler) editor.guideDrop(id)
}

/** A tap picks the shape under the finger as the source; a drag or two fingers moves the view. */
internal suspend fun AwaitPointerEventScope.eyedropperGesture(
    editor: Editor,
    down: PointerInputChange,
    slop: Float,
    tolerance: Float,
) {
    var moved = false
    var multi = false
    while (true) {
        val event = awaitPointerEvent()
        val pressed = event.changes.count { it.pressed }
        if (pressed >= 2) {
            multi = true
            editor.zoomPan(event.calculateZoom(), event.calculatePan(), event.calculateCentroid())
        } else if (!multi && pressed == 1) {
            val ch = event.changes.first()
            if (!moved && (ch.position - down.position).getDistance() > slop) moved = true
            if (moved) editor.zoomPan(1f, ch.positionChange(), ch.position)
        }
        event.changes.forEach { it.consume() }
        if (pressed == 0) break
    }
    if (!multi && !moved) editor.eyedropperPick(editor.toWorld(down.position), tolerance)
}
