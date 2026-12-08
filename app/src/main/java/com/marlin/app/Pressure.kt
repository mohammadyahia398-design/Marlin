package com.marlin.app

import android.graphics.PathMeasure
import android.view.MotionEvent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asComposePath
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import android.graphics.Path as APath
import androidx.compose.ui.graphics.Path as ComposePath

/**
 * What the stylus says right now: pressure (0..1) and tilt (0 upright .. π/2 flat). The activity
 * feeds it every touch event; a finger leaves it neutral, so a finger draws an even line.
 */
object Stylus {
    private const val HALF_PI = 1.5707964f
    private var active = false
    private var pressure = 1f
    private var tilt = 0f

    fun feed(ev: MotionEvent) {
        if (ev.pointerCount < 1) return
        active = ev.getToolType(0) == MotionEvent.TOOL_TYPE_STYLUS
        if (active) {
            pressure = ev.getPressure(0).coerceIn(0f, 1f)
            tilt = ev.getAxisValue(MotionEvent.AXIS_TILT, 0).coerceIn(0f, HALF_PI)
        } else {
            pressure = 1f
            tilt = 0f
        }
    }

    /** Width multiplier for the next ink point: light touch thinner (down to 0.2), a tilted pen up to twice as wide. */
    fun force(): Float {
        if (!active) return 1f
        return (0.2f + 0.8f * pressure) * (1f + tilt / HALF_PI)
    }
}

/** True when [force] holds one value per ink point and they differ enough to matter. */
fun forceVaries(force: List<Float>, points: Int): Boolean =
    points >= 2 && force.size == points && force.max() - force.min() > 0.1f

/** Width multiplier at t in 0..1 along the stroke, from one value per ink point (smoothed against jitter). */
fun forceProfile(pts: List<Offset>, force: List<Float>): (Float) -> Float {
    val cum = FloatArray(pts.size)
    for (i in 1 until pts.size) cum[i] = cum[i - 1] + (pts[i] - pts[i - 1]).getDistance()
    val total = max(cum.last(), 1e-3f)
    val smooth = FloatArray(force.size) { i ->
        var sum = 0f
        var count = 0
        for (j in max(0, i - 3)..min(force.size - 1, i + 3)) {
            sum += force[j]
            count++
        }
        sum / count
    }
    return { t ->
        val x = t.coerceIn(0f, 1f) * total
        var i = 1
        while (i < cum.size - 1 && cum[i] < x) i++
        val span = cum[i] - cum[i - 1]
        val f = if (span > 1e-4f) ((x - cum[i - 1]) / span).coerceIn(0f, 1f) else 0f
        smooth[i - 1] + (smooth[i] - smooth[i - 1]) * f
    }
}

/**
 * Outline of the open [spine] whose width is [widthAt] (t in 0..1 along it), with round caps.
 * Null when the spine is too short.
 */
fun pressureOutline(spine: APath, widthAt: (Float) -> Float): APath? {
    val pm = PathMeasure(spine, false)
    val len = pm.length
    if (len < 1f) return null
    val n = (len / 3f).toInt().coerceIn(24, 400)
    val cnt = n + 1
    val px = FloatArray(cnt)
    val py = FloatArray(cnt)
    val tx = FloatArray(cnt)
    val ty = FloatArray(cnt)
    val hw = FloatArray(cnt)
    val pos = FloatArray(2)
    val tan = FloatArray(2)
    for (i in 0 until cnt) {
        val t = i.toFloat() / n
        pm.getPosTan((t * len).coerceIn(0f, len), pos, tan)
        px[i] = pos[0]
        py[i] = pos[1]
        tx[i] = tan[0]
        ty[i] = tan[1]
        hw[i] = max(0.05f, widthAt(t)) / 2f
    }
    val out = APath()
    for (i in 0 until cnt) {
        val x = px[i] - ty[i] * hw[i]
        val y = py[i] + tx[i] * hw[i]
        if (i == 0) out.moveTo(x, y) else out.lineTo(x, y)
    }
    val e = cnt - 1
    if (hw[e] > 0.5f) {
        for (k in 1..8) {
            val th = (PI * k / 8.0)
            val c = cos(th).toFloat()
            val s = sin(th).toFloat()
            out.lineTo(px[e] + (-ty[e] * c + tx[e] * s) * hw[e], py[e] + (tx[e] * c + ty[e] * s) * hw[e])
        }
    }
    for (i in e downTo 0) out.lineTo(px[i] + ty[i] * hw[i], py[i] - tx[i] * hw[i])
    if (hw[0] > 0.5f) {
        for (k in 1..8) {
            val th = (PI * k / 8.0)
            val c = cos(th).toFloat()
            val s = sin(th).toFloat()
            out.lineTo(px[0] + (ty[0] * c - tx[0] * s) * hw[0], py[0] + (-tx[0] * c - ty[0] * s) * hw[0])
        }
    }
    out.close()
    return out
}

/** The stroke being drawn, as it will look: wider where the pressure is firm. Null with no usable pressure. */
fun inkOutline(pts: List<Offset>, force: List<Float>, width: Float): ComposePath? {
    if (!forceVaries(force, pts.size)) return null
    val spine = APath()
    spine.moveTo(pts[0].x, pts[0].y)
    for (i in 1 until pts.size) spine.lineTo(pts[i].x, pts[i].y)
    val profile = forceProfile(pts, force)
    return pressureOutline(spine) { t -> width * profile(t) }?.asComposePath()
}
