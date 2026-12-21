package com.marlin.app

import android.graphics.Matrix
import android.graphics.RectF
import androidx.compose.ui.geometry.Offset
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.max
import kotlin.math.min
import android.graphics.Path as APath

enum class Tool { Select, Circle, Square, Line, Corner, Point, Pen, Board, Builder, Squares, Pencil, Knife, Measure, Gradient, LivePaint, Slice }

enum class ShapeKind { Circle, Square, Line, Custom }

/**
 * One group a shape belongs to. A shape lists its groups from the outermost to the innermost.
 * A [symbol] other than 0 makes the group a copy of that symbol.
 */
data class GroupRef(val id: Long, val name: String = "", val symbol: Long = 0L)

/** A shape not yet placed: it lands in the current layer. */
const val LAYER_UNSET = 0L

/** The layer every drawing starts with, and where shapes of older files sit. */
const val LAYER_FIRST = 1L

/**
 * A real layer (vectorcraft's layer rows): the shapes list stays in layer order, bottom layer first.
 * [hidden] and [locked] apply to its shapes when toggled; an empty layer keeps them here.
 */
data class Layer(
    val id: Long,
    val name: String,
    val hidden: Boolean = false,
    val locked: Boolean = false,
    /** The layer this one sits inside (0 = none). A layer's sublayers sit right below it in the list, so its art draws over theirs. */
    val parent: Long = 0L,
    /** 0..1, multiplies the opacity of its art and of its sublayers' art. */
    val opacity: Float = 1f,
    /** Id of the shape that clips the rest of the layer and its sublayers (0 = no mask). */
    val mask: Long = 0L,
    /** ARGB tag shown as a dot on the layer's row (0 = none). Copied with the layer. */
    val color: Int = 0,
)

/** The tags a layer can take, by name. */
val LAYER_COLORS: List<Pair<String, Int>> = listOf(
    "بدون لون" to 0,
    "أحمر" to 0xFFE5484D.toInt(),
    "برتقالي" to 0xFFF09A38.toInt(),
    "أصفر" to 0xFFE9C46A.toInt(),
    "أخضر" to 0xFF3FA66B.toInt(),
    "أزرق" to 0xFF3B82F6.toInt(),
    "بنفسجي" to 0xFF8B5CF6.toInt(),
    "وردي" to 0xFFEC6BA1.toInt(),
)

/** How a shape is painted. The three outline modes control where the border sits. */
enum class PaintStyle(val label: String) {
    Fill("تعبئة"),
    Inside("حد داخلي"),
    Center("حد وسط"),
    Outside("حد خارجي"),
}

const val LINE_WIDTH = 8f
const val STROKE_WIDTH = 8f
const val ARTBOARD = 1000f
const val SHAPE_COLOR_INITIAL = 0xFFFFFFFF

/** The color new shapes start with: the one chosen from «اللون» with nothing selected. */
val SHAPE_COLOR: Long get() = NewShapeColor.value

/**
 * Circle: a = center, b = a point on the circumference.
 * Square: a = fixed corner, b = opposite corner (always kept square).
 * Line: a, b = endpoints.
 * Custom: a, b = top-left and bottom-right of the bounds; base = original outline.
 */
data class Shape(
    val id: Long,
    val kind: ShapeKind,
    val a: Offset,
    val b: Offset,
    val base: APath? = null,
    val style: PaintStyle = PaintStyle.Fill,
    val color: Long = SHAPE_COLOR,
    /** Corner index to rounding radius. */
    val corners: Map<Int, Float> = emptyMap(),
    /** Null for a solid [color]. */
    val gradient: Gradient? = null,
    /** Not drawn, exported, touched or snapped to. */
    val hidden: Boolean = false,
    /** Drawn, but cannot be touched. */
    val locked: Boolean = false,
    /** Several fills and borders; null means the single color and style above. */
    val appearance: Appearance? = null,
    /** How the corners listed in [corners] are cut. */
    val cornerKind: CornerKind = CornerKind.Round,
    /** Corner index to its own cut; corners not listed use [cornerKind]. */
    val cornerKinds: Map<Int, CornerKind> = emptyMap(),
    /** Groups the shape sits in, outermost first (empty = not grouped). */
    val groups: List<GroupRef> = emptyList(),
    /** Drop shadows and glows, drawn under (inner glows over) the shape. */
    val shadows: List<ShadowFx> = emptyList(),
    /** How the shape mixes with what lies under it. */
    val mix: MixMode = MixMode.Normal,
    /** Luminance of this art sets the opacity of the shape; null for none. */
    val mask: OpacityMask? = null,
    /** Corners switched off: their radius is kept but they draw sharp. */
    val cornersOff: Set<Int> = emptySet(),
    /** The name given in the layers list; empty shows the kind and number. */
    val name: String = "",
    /** The [Layer] the shape sits in. */
    val layer: Long = LAYER_UNSET,
    /** The layer opacity, set only on the copies handed to export and preview; never saved. */
    val fade: Float = 1f,
    /** Layer mask outlines, set on the same export copies as [fade]. */
    val clips: List<APath> = emptyList(),
    /** A Gaussian blur; neighbours with an equal one blur as one picture. */
    val blur: ShapeBlur? = null,
) {
    val touchable: Boolean get() = !hidden && !locked

    val radius: Float get() = (b - a).getDistance()

    val center: Offset get() = if (kind == ShapeKind.Circle) a else (a + b) / 2f

    /** Outline before corner rounding. Treat as read-only. */
    val sharpPath: APath by lazy { buildPath() }

    val cornerList: List<Corner> by lazy { findCorners(sharpPath) }

    /** The sharp outline as anchors and handles (what the point tool edits). */
    val nodes: List<Contour> by lazy { pathToContours(sharpPath) }

    /** Closed outline in world coordinates. Treat as read-only. */
    val path: APath by lazy {
        val live = if (cornersOff.isEmpty()) corners else corners - cornersOff
        if (live.isEmpty()) sharpPath else roundCorners(sharpPath, live, cornerKind, cornerKinds)
    }

    private fun buildPath(): APath {
        val p = APath()
        when (kind) {
            ShapeKind.Circle -> p.addCircle(a.x, a.y, radius, APath.Direction.CW)
            ShapeKind.Square -> p.addRect(
                min(a.x, b.x), min(a.y, b.y), max(a.x, b.x), max(a.y, b.y), APath.Direction.CW,
            )
            ShapeKind.Line -> {
                // A line has no area, so it is built as a closed capsule.
                val h = LINE_WIDTH / 2f
                val deg = Math.toDegrees(atan2(b.y - a.y, b.x - a.x).toDouble()).toFloat()
                p.arcTo(RectF(b.x - h, b.y - h, b.x + h, b.y + h), deg - 90f, 180f, false)
                p.arcTo(RectF(a.x - h, a.y - h, a.x + h, a.y + h), deg + 90f, 180f, false)
                p.close()
            }
            ShapeKind.Custom -> {
                val src = base ?: return p
                val copy = APath(src)
                val m = Matrix()
                m.setRectToRect(boundsOf(src), RectF(a.x, a.y, b.x, b.y), Matrix.ScaleToFit.FILL)
                copy.transform(m)
                return copy
            }
        }
        return p
    }

    /** Bounding box in world coordinates. */
    val box: RectF
        get() = if (kind == ShapeKind.Circle) {
            RectF(a.x - radius, a.y - radius, a.x + radius, a.y + radius)
        } else {
            RectF(min(a.x, b.x), min(a.y, b.y), max(a.x, b.x), max(a.y, b.y))
        }

    fun moved(d: Offset): Shape = copy(a = a + d, b = b + d, mask = mask?.moved(d))

    fun withEnd(p: Offset): Shape = when (kind) {
        ShapeKind.Square -> copy(b = squareEnd(a, p))
        ShapeKind.Custom -> {
            // Scale uniformly so merged shapes keep their proportions.
            val w = b.x - a.x
            val h = b.y - a.y
            val s = max((p.x - a.x) / w, (p.y - a.y) / h).coerceAtLeast(0.001f)
            copy(b = Offset(a.x + w * s, a.y + h * s))
        }
        else -> copy(b = p)
    }

    /** Points other shapes can snap to. */
    fun keyPoints(): List<Offset> = when (kind) {
        ShapeKind.Circle -> {
            val r = radius
            listOf(a, a + Offset(r, 0f), a - Offset(r, 0f), a + Offset(0f, r), a - Offset(0f, r))
        }
        ShapeKind.Square -> listOf(a, b, Offset(a.x, b.y), Offset(b.x, a.y), center)
        ShapeKind.Line -> listOf(a, b, center)
        ShapeKind.Custom -> listOf(
            center, Offset(a.x, center.y), Offset(b.x, center.y),
            Offset(center.x, a.y), Offset(center.x, b.y),
        ) + cornerList.map { it.at }
    }

    fun contains(p: Offset, tol: Float): Boolean = when (kind) {
        ShapeKind.Circle -> (p - a).getDistance() <= radius + tol
        ShapeKind.Square -> {
            p.x >= min(a.x, b.x) - tol && p.x <= max(a.x, b.x) + tol &&
                p.y >= min(a.y, b.y) - tol && p.y <= max(a.y, b.y) + tol
        }
        ShapeKind.Line -> distToSegment(p, a, b) <= tol + LINE_WIDTH / 2f
        ShapeKind.Custom -> {
            val probe = APath()
            probe.addCircle(p.x, p.y, max(tol, 0.5f), APath.Direction.CW)
            val out = APath()
            out.op(path, probe, APath.Op.INTERSECT) && !out.isEmpty
        }
    }
}

fun boundsOf(p: APath): RectF {
    val r = RectF()
    p.computeBounds(r, true)
    return r
}

fun customShape(
    id: Long,
    path: APath,
    style: PaintStyle,
    color: Long,
    gradient: Gradient? = null,
    appearance: Appearance? = null,
): Shape {
    val r = boundsOf(path)
    return Shape(
        id, ShapeKind.Custom, Offset(r.left, r.top), Offset(r.right, r.bottom),
        APath(path), style, color, gradient = gradient, appearance = appearance,
    )
}

/**
 * A shape rebuilt around a new outline (same shape, new geometry) keeps what is not the outline:
 * groups, shadows, mix, mask, name, layer, hidden and locked. Values the new shape already set win.
 */
fun Shape.keepFrom(old: Shape): Shape = copy(
    groups = if (groups.isEmpty()) old.groups else groups,
    shadows = if (shadows.isEmpty()) old.shadows else shadows,
    mix = if (mix == MixMode.Normal) old.mix else mix,
    mask = mask ?: old.mask,
    blur = blur ?: old.blur,
    name = name.ifEmpty { old.name },
    layer = if (layer == LAYER_UNSET) old.layer else layer,
    hidden = hidden || old.hidden,
    locked = locked || old.locked,
)

fun squareEnd(a: Offset, p: Offset): Offset {
    val d = p - a
    val s = max(abs(d.x), abs(d.y))
    val sx = if (d.x < 0f) -1f else 1f
    val sy = if (d.y < 0f) -1f else 1f
    return Offset(a.x + sx * s, a.y + sy * s)
}

fun distToSegment(p: Offset, a: Offset, b: Offset): Float {
    val ab = b - a
    val len2 = ab.x * ab.x + ab.y * ab.y
    if (len2 == 0f) return (p - a).getDistance()
    val t = (((p.x - a.x) * ab.x + (p.y - a.y) * ab.y) / len2).coerceIn(0f, 1f)
    val proj = Offset(a.x + ab.x * t, a.y + ab.y * t)
    return (p - proj).getDistance()
}
