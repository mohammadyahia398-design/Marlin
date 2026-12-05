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

/** A two-color fill: from the shape's own color to [color2]. [angle] only matters when linear. */
data class Gradient(val radial: Boolean, val color2: Long, val angle: Float)

/** Start and end of a linear gradient that just covers [r]. */
fun linearEnds(r: RectF, angle: Float): Pair<Offset, Offset> {
    val t = Math.toRadians(angle.toDouble())
    val u = Offset(cos(t).toFloat(), sin(t).toFloat())
    val half = max(abs(u.x) * r.width() / 2f + abs(u.y) * r.height() / 2f, 0.5f)
    val c = Offset(r.centerX(), r.centerY())
    return (c - u * half) to (c + u * half)
}

fun radialRadius(r: RectF): Float = max(hypot(r.width(), r.height()) / 2f, 0.5f)

/** The paint of a shape on screen. */
fun brushOf(s: Shape): Brush {
    val g = s.gradient ?: return SolidColor(Color(s.color))
    val r = boundsOf(s.path)
    val colors = listOf(Color(s.color), Color(g.color2))
    return if (g.radial) {
        Brush.radialGradient(colors, center = Offset(r.centerX(), r.centerY()), radius = radialRadius(r))
    } else {
        val (a, b) = linearEnds(r, g.angle)
        Brush.linearGradient(colors, start = a, end = b)
    }
}

/** The same gradient for bitmap export; null for a solid color. */
fun shaderOf(s: Shape): Shader? {
    val g = s.gradient ?: return null
    val r = boundsOf(s.path)
    val c1 = s.color.toInt()
    val c2 = g.color2.toInt()
    return if (g.radial) {
        RadialGradient(r.centerX(), r.centerY(), radialRadius(r), c1, c2, Shader.TileMode.CLAMP)
    } else {
        val (a, b) = linearEnds(r, g.angle)
        LinearGradient(a.x, a.y, b.x, b.y, c1, c2, Shader.TileMode.CLAMP)
    }
}

/** "#RRGGBB" or "RGB" to an opaque color; null when it is not a color. */
fun parseHex(text: String): Long? {
    var t = text.trim().removePrefix("#")
    if (t.length == 3) t = t.map { "$it$it" }.joinToString("")
    if (t.length != 6 || t.any { it !in "0123456789abcdefABCDEF" }) return null
    return 0xFF000000L or t.toLong(16)
}

fun hexOf(c: Long): String = String.format(Locale.US, "#%06X", c and 0xFFFFFF)
