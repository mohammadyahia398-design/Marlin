package com.marlin.app

import android.graphics.LinearGradient
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath

/** The most fills, and the most borders, one shape can have. */
const val APPEARANCE_MAX = 4

/** One fill; its opacity is the alpha of [color]. */
data class FillLayer(val color: Long, val gradient: Gradient? = null)

/** One border: [position] is Inside, Center or Outside. */
data class BorderLayer(
    val color: Long,
    val width: Float,
    val position: PaintStyle,
    val gradient: Gradient? = null,
)

private fun alphaOf(c: Long, a: Long): Long = (c and 0x00FFFFFFL) or (a shl 24)

/** Painted bottom to top: every fill in order, then every border in order. */
data class Appearance(val fills: List<FillLayer>, val borders: List<BorderLayer>) {
    /** The same layers with one opacity (alpha 0 to 255). */
    fun withAlpha(a: Long): Appearance = Appearance(
        fills.map { f ->
            f.copy(color = alphaOf(f.color, a), gradient = f.gradient?.let { it.copy(color2 = alphaOf(it.color2, a)) })
        },
        borders.map { b ->
            b.copy(color = alphaOf(b.color, a), gradient = b.gradient?.let { it.copy(color2 = alphaOf(it.color2, a)) })
        },
    )
}

/** The layers a shape already has, or the ones its single color and style stand for. */
fun Shape.appearanceOrDefault(): Appearance {
    val own = appearance
    if (own != null) return own
    return if (style == PaintStyle.Fill) {
        Appearance(listOf(FillLayer(color, gradient)), emptyList())
    } else {
        Appearance(emptyList(), listOf(BorderLayer(color, STROKE_WIDTH, style, gradient)))
    }
}

fun brushFor(r: RectF, color: Long, g: Gradient?): Brush {
    if (g == null) return SolidColor(Color(color))
    val colors = listOf(Color(color), Color(g.color2))
    return if (g.radial) {
        Brush.radialGradient(colors, center = Offset(r.centerX(), r.centerY()), radius = radialRadius(r))
    } else {
        val (a, b) = linearEnds(r, g.angle)
        Brush.linearGradient(colors, start = a, end = b)
    }
}

/** The same paint for bitmap export; null for a solid color. */
fun shaderFor(r: RectF, color: Long, g: Gradient?): Shader? {
    if (g == null) return null
    val c1 = color.toInt()
    val c2 = g.color2.toInt()
    return if (g.radial) {
        RadialGradient(r.centerX(), r.centerY(), radialRadius(r), c1, c2, Shader.TileMode.CLAMP)
    } else {
        val (a, b) = linearEnds(r, g.angle)
        LinearGradient(a.x, a.y, b.x, b.y, c1, c2, Shader.TileMode.CLAMP)
    }
}

/** A shape with several fills and borders on screen. */
fun DrawScope.drawAppearance(s: Shape, ap: Appearance, alpha: Float) {
    val path = s.path.asComposePath()
    val bounds = boundsOf(s.path)
    for (f in ap.fills) drawPath(path, brushFor(bounds, f.color, f.gradient), alpha)
    for (b in ap.borders) {
        val brush = brushFor(bounds, b.color, b.gradient)
        when (b.position) {
            PaintStyle.Center ->
                drawPath(path, brush, alpha, style = Stroke(width = b.width, join = StrokeJoin.Round))
            PaintStyle.Inside -> clipPath(path) {
                drawPath(path, brush, alpha, style = Stroke(width = b.width * 2f, join = StrokeJoin.Round))
            }
            PaintStyle.Outside -> clipPath(path, ClipOp.Difference) {
                drawPath(path, brush, alpha, style = Stroke(width = b.width * 2f, join = StrokeJoin.Round))
            }
            PaintStyle.Fill -> {}
        }
    }
}
