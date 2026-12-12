package com.marlin.app

import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath

/** The most fills, and the most borders, one shape can have. */
const val APPEARANCE_MAX = 4

/** One fill; its opacity is the alpha of [color]. */
data class FillLayer(val color: Long, val gradient: Gradient? = null, val pattern: PatternFill? = null)

/** How a border's open ends (and dash ends) are drawn. */
enum class CapKind(val labelRes: Int) { Butt(R.string.cap_butt), Round(R.string.cap_round), Square(R.string.cap_square) }

/** How a border turns at a corner. */
enum class JoinKind(val labelRes: Int) { Round(R.string.join_round), Miter(R.string.join_miter), Bevel(R.string.join_bevel) }

/** Where a miter join is cut off, in widths; the same value SVG and Android use by default. */
const val MITER_LIMIT = 4f

/**
 * One border: [position] is Inside, Center or Outside. [dash] and [gap] are the lengths of a
 * dash pattern; a [dash] of 0 draws a solid line.
 */
data class BorderLayer(
    val color: Long,
    val width: Float,
    val position: PaintStyle,
    val gradient: Gradient? = null,
    val cap: CapKind = CapKind.Butt,
    val join: JoinKind = JoinKind.Round,
    val dash: Float = 0f,
    val gap: Float = 0f,
) {
    val dashed: Boolean get() = dash > 0f && gap > 0f
}

/** A border's stroke at [scale] times its width (Inside and Outside draw double and clip). */
fun BorderLayer.composeStroke(scale: Float): Stroke = Stroke(
    width = width * scale,
    miter = MITER_LIMIT,
    cap = when (cap) {
        CapKind.Butt -> StrokeCap.Butt
        CapKind.Round -> StrokeCap.Round
        CapKind.Square -> StrokeCap.Square
    },
    join = when (join) {
        JoinKind.Round -> StrokeJoin.Round
        JoinKind.Miter -> StrokeJoin.Miter
        JoinKind.Bevel -> StrokeJoin.Bevel
    },
    pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(dash, gap), 0f) else null,
)

/** How far a border's corners and ends can reach past half its width, as a factor. */
fun BorderLayer.reachFactor(): Float = when {
    join == JoinKind.Miter -> MITER_LIMIT
    cap == CapKind.Square -> 1.4143f
    else -> 1f
}

private fun alphaOf(c: Long, a: Long): Long = (c and 0x00FFFFFFL) or (a shl 24)

/** Painted bottom to top: every fill in order, then every border in order. */
data class Appearance(val fills: List<FillLayer>, val borders: List<BorderLayer>) {
    /** The same layers with one opacity (alpha 0 to 255). */
    fun withAlpha(a: Long): Appearance = Appearance(
        fills.map { f ->
            f.copy(
                color = alphaOf(f.color, a),
                gradient = f.gradient?.mapColors { c -> alphaOf(c, a) },
                // A pattern with no background keeps none.
                pattern = f.pattern?.let { p ->
                    if (((p.bg shr 24) and 0xFFL) == 0L) p else p.copy(bg = alphaOf(p.bg, a))
                },
            )
        },
        borders.map { b ->
            b.copy(color = alphaOf(b.color, a), gradient = b.gradient?.mapColors { c -> alphaOf(c, a) })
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

fun brushFor(r: RectF, color: Long, g: Gradient?): Brush =
    if (g == null) SolidColor(Color(color)) else gradientBrush(r, color, g)

/** The on-screen paint of one fill: its pattern, its gradient or its solid color. */
fun fillBrushFor(r: RectF, f: FillLayer): Brush {
    val p = f.pattern ?: return brushFor(r, f.color, f.gradient)
    return patternBrush(r, f.color, p)
}

/** The same paint for bitmap export; null for a solid color. */
fun shaderFor(r: RectF, color: Long, g: Gradient?): Shader? =
    if (g == null) null else gradientShader(r, color, g)

/** A shape with several fills and borders on screen. */
fun DrawScope.drawAppearance(s: Shape, ap: Appearance, alpha: Float) {
    val path = s.path.asComposePath()
    val bounds = boundsOf(s.path)
    for (f in ap.fills) drawPath(path, fillBrushFor(bounds, f), alpha)
    for (b in ap.borders) {
        val brush = brushFor(bounds, b.color, b.gradient)
        when (b.position) {
            PaintStyle.Center -> drawPath(path, brush, alpha, style = b.composeStroke(1f))
            PaintStyle.Inside -> clipPath(path) {
                drawPath(path, brush, alpha, style = b.composeStroke(2f))
            }
            PaintStyle.Outside -> clipPath(path, ClipOp.Difference) {
                drawPath(path, brush, alpha, style = b.composeStroke(2f))
            }
            PaintStyle.Fill -> {}
        }
    }
}
