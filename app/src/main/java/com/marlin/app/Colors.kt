package com.marlin.app

import android.graphics.LinearGradient
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin

/** One extra color stop of a gradient; [pos] runs from 0 (the first color) to 1 (the second). */
data class GradStop(val pos: Float, val color: Long)

/** The most extra stops a gradient can carry between its first and second color. */
const val GRAD_MIDS_MAX = 6

/**
 * A gradient from the shape's own color to [color2], with optional [mids] stops between them.
 * [angle] only matters when linear.
 */
data class Gradient(
    val radial: Boolean,
    val color2: Long,
    val angle: Float,
    val mids: List<GradStop> = emptyList(),
)

/** Every stop in order: [first] at 0, the middle ones sorted, then the second color at 1. */
fun Gradient.stopsFrom(first: Long): List<GradStop> =
    listOf(GradStop(0f, first)) +
        mids.map { it.copy(pos = it.pos.coerceIn(0f, 1f)) }.sortedBy { it.pos } +
        GradStop(1f, color2)

/** The same gradient with every color but the first mapped through [f]. */
fun Gradient.mapColors(f: (Long) -> Long): Gradient =
    copy(color2 = f(color2), mids = mids.map { it.copy(color = f(it.color)) })

/** Start and end of a linear gradient that just covers [r]. */
fun linearEnds(r: RectF, angle: Float): Pair<Offset, Offset> {
    val t = Math.toRadians(angle.toDouble())
    val u = Offset(cos(t).toFloat(), sin(t).toFloat())
    val half = max(abs(u.x) * r.width() / 2f + abs(u.y) * r.height() / 2f, 0.5f)
    val c = Offset(r.centerX(), r.centerY())
    return (c - u * half) to (c + u * half)
}

fun radialRadius(r: RectF): Float = max(hypot(r.width(), r.height()) / 2f, 0.5f)

/** The on-screen paint of a gradient that starts with [first] and covers [r]. */
fun gradientBrush(r: RectF, first: Long, g: Gradient): Brush {
    val stops = g.stopsFrom(first).map { it.pos to Color(it.color) }.toTypedArray()
    return if (g.radial) {
        Brush.radialGradient(*stops, center = Offset(r.centerX(), r.centerY()), radius = radialRadius(r))
    } else {
        val (a, b) = linearEnds(r, g.angle)
        Brush.linearGradient(*stops, start = a, end = b)
    }
}

/** The same gradient for bitmap export. */
fun gradientShader(r: RectF, first: Long, g: Gradient): Shader {
    val stops = g.stopsFrom(first)
    val colors = IntArray(stops.size) { stops[it].color.toInt() }
    val at = FloatArray(stops.size) { stops[it].pos }
    return if (g.radial) {
        RadialGradient(r.centerX(), r.centerY(), radialRadius(r), colors, at, Shader.TileMode.CLAMP)
    } else {
        val (a, b) = linearEnds(r, g.angle)
        LinearGradient(a.x, a.y, b.x, b.y, colors, at, Shader.TileMode.CLAMP)
    }
}

/** The paint of a shape on screen. */
fun brushOf(s: Shape): Brush {
    val g = s.gradient ?: return SolidColor(Color(s.color))
    return gradientBrush(boundsOf(s.path), s.color, g)
}

/** The same gradient for bitmap export; null for a solid color. */
fun shaderOf(s: Shape): Shader? {
    val g = s.gradient ?: return null
    return gradientShader(boundsOf(s.path), s.color, g)
}

/** "#RRGGBB" or "RGB" to an opaque color; null when it is not a color. */
fun parseHex(text: String): Long? {
    var t = text.trim().removePrefix("#")
    if (t.length == 3) t = t.map { "$it$it" }.joinToString("")
    if (t.length != 6 || t.any { it !in "0123456789abcdefABCDEF" }) return null
    return 0xFF000000L or t.toLong(16)
}

fun hexOf(c: Long): String = String.format(Locale.US, "#%06X", c and 0xFFFFFF)
