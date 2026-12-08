package com.marlin.app

import android.graphics.Matrix
import android.graphics.Typeface
import androidx.compose.ui.geometry.Offset
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.roundToInt
import android.graphics.Path as APath

private const val DIM_WIDTH = 3f
private const val DIM_TICK = 14f
private const val DIM_TEXT = 28f
private const val DIM_GAP = 26f

/** Length, angle, then the horizontal and vertical differences. */
fun measureText(a: Offset, b: Offset): String {
    val d = b - a
    val degrees = Math.toDegrees(atan2(-d.y.toDouble(), d.x.toDouble())).roundToInt()
    return "${d.getDistance().roundToInt()} px · $degrees° · ↔ ${abs(d.x).roundToInt()} · ↕ ${abs(d.y).roundToInt()}"
}

/** A dimension line from [a] to [b]: the line, a tick at each end and the length written above it. */
fun dimensionOutline(a: Offset, b: Offset): APath {
    val d = b - a
    val len = d.getDistance()
    val u = d / len
    // The normal that points up (or left for an upright line): the number sits on that side.
    var n = Offset(u.y, -u.x)
    if (n.y > 0.001f || (abs(n.y) <= 0.001f && n.x > 0f)) n = Offset(-n.x, -n.y)

    fun segment(p: Offset, q: Offset): APath {
        val line = APath()
        line.moveTo(p.x, p.y)
        line.lineTo(q.x, q.y)
        return strokeOutline(line, DIM_WIDTH)
    }

    val out = segment(a, b)
    out.op(segment(a - n * DIM_TICK, a + n * DIM_TICK), APath.Op.UNION)
    out.op(segment(b - n * DIM_TICK, b + n * DIM_TICK), APath.Op.UNION)

    var degrees = Math.toDegrees(atan2(u.y.toDouble(), u.x.toDouble())).toFloat()
    // Never upside down.
    if (degrees > 90.5f) degrees -= 180f
    if (degrees < -89.5f) degrees += 180f
    val at = (a + b) / 2f + n * DIM_GAP
    val m = Matrix()
    m.setRotate(degrees)
    m.postTranslate(at.x, at.y)
    for (glyphs in textOutlines("${len.roundToInt()} px", DIM_TEXT, Typeface.DEFAULT, false, 0f, 0f)) {
        glyphs.transform(m)
        out.op(glyphs, APath.Op.UNION)
    }
    return out
}
