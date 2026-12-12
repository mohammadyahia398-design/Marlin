package com.marlin.app

import android.graphics.Matrix
import android.graphics.PathMeasure
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.DisposableEffect
import java.util.Random
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import android.graphics.Path as APath

/** Numbers the brush dialog asks for. */
const val BRUSH_FIELDS = 10

/** Most shapes one brush can make, and most outline points all of them can hold. */
private const val BRUSH_MAX_SHAPES = 400
private const val BRUSH_MAX_POINTS = 60000

/** What a brush runs along: a line is its segment, anything else its outline. */
fun brushSpine(s: Shape): APath =
    if (s.kind == ShapeKind.Line) {
        APath().apply {
            moveTo(s.a.x, s.a.y)
            lineTo(s.b.x, s.b.y)
        }
    } else {
        APath(s.path)
    }

/**
 * Scatter brush: copies of [pattern] centered every [spacing] along each spine, [size] percent of
 * their size, turned with the path when [along], pushed [offset] sideways, with a random size
 * change of up to [jitter] percent. Null when it would make too many shapes.
 */
fun brushScatter(
    pattern: Shape,
    spines: List<APath>,
    size: Float,
    spacing: Float,
    along: Boolean,
    offset: Float,
    jitter: Float,
    seed: Int,
    newId: () -> Long,
): List<Shape>? {
    val pb = boundsOf(pattern.path)
    val cx = pb.centerX()
    val cy = pb.centerY()
    val rnd = Random(seed.toLong())
    val base = (size / 100f).coerceIn(0.02f, 50f)
    val step0 = spacing.coerceAtLeast(1f)
    val out = ArrayList<Shape>()
    val pos = FloatArray(2)
    val tan = FloatArray(2)
    for (spine in spines) {
        val pm = PathMeasure(spine, false)
        do {
            val len = pm.length
            if (len < 0.5f) continue
            val closed = pm.isClosed
            val n = max(1, (len / step0).roundToInt())
            val count = if (closed) n else n + 1
            val step = len / n
            for (i in 0 until count) {
                if (!pm.getPosTan(min(step * i, len), pos, tan)) continue
                val ang = Math.toDegrees(atan2(tan[1].toDouble(), tan[0].toDouble())).toFloat()
                var k = base
                if (jitter > 0f) {
                    k = (k * (1f + (rnd.nextFloat() * 2f - 1f) * jitter / 100f)).coerceAtLeast(0.02f)
                }
                val m = Matrix()
                m.setTranslate(-cx, -cy)
                m.postScale(k, k)
                if (along) m.postRotate(ang)
                m.postTranslate(pos[0] - tan[1] * offset, pos[1] + tan[0] * offset)
                out.add(transformedCopy(newId(), pattern, m).copy(groups = emptyList()))
                if (out.size > BRUSH_MAX_SHAPES) return null
            }
        } while (pm.nextContour())
    }
    return out
}

/** The pattern's outline as evenly spaced points, one array of x,y pairs per contour. */
private fun sampleContours(path: APath, w: Float, h: Float): List<FloatArray> {
    val step = max(0.75f, max(w, h) / 80f)
    val pm = PathMeasure(path, false)
    val out = ArrayList<FloatArray>()
    val pos = FloatArray(2)
    val tan = FloatArray(2)
    do {
        val len = pm.length
        if (len < 0.5f) continue
        val n = ceil(len / step).toInt().coerceIn(8, 700)
        val pts = FloatArray(n * 2)
        for (i in 0 until n) {
            pm.getPosTan(len * i / n, pos, tan)
            pts[2 * i] = pos[0]
            pts[2 * i + 1] = pos[1]
        }
        out.add(pts)
    } while (pm.nextContour())
    return out
}

/**
 * Art brush: the pattern's left-to-right axis is laid along each spine and its height becomes
 * the distance from the spine. [repeat] tiles (0 = as many as fit at [size] percent); one tile
 * stretches over the whole spine. Null when the result would be too big.
 */
fun brushArt(
    pattern: Shape,
    spines: List<APath>,
    size: Float,
    repeat: Int,
    offset: Float,
    newId: () -> Long,
): List<Shape>? {
    val pb = boundsOf(pattern.path)
    val pw = pb.width().coerceAtLeast(0.5f)
    val cy = pb.centerY()
    val k = (size / 100f).coerceIn(0.02f, 50f)
    val contours = sampleContours(pattern.path, pw, pb.height())
    if (contours.isEmpty()) return null
    val perTile = contours.sumOf { it.size / 2 }
    val out = ArrayList<Shape>()
    var points = 0
    val pos = FloatArray(2)
    val tan = FloatArray(2)
    for (spine in spines) {
        val pm = PathMeasure(spine, false)
        do {
            val len = pm.length
            if (len < 0.5f) continue
            val tiles = if (repeat > 0) repeat else max(1, (len / (pw * k)).roundToInt())
            if (tiles > 100) return null
            for (t in 0 until tiles) {
                points += perTile
                if (points > BRUSH_MAX_POINTS || out.size >= BRUSH_MAX_SHAPES) return null
                val path = APath()
                for (c in contours) {
                    val n = c.size / 2
                    for (j in 0 until n) {
                        val u = ((c[2 * j] - pb.left) / pw).coerceIn(0f, 1f)
                        val d = ((t + u) / tiles * len).coerceIn(0f, len)
                        pm.getPosTan(d, pos, tan)
                        val off = (c[2 * j + 1] - cy) * k + offset
                        val px = pos[0] - tan[1] * off
                        val py = pos[1] + tan[0] * off
                        if (j == 0) path.moveTo(px, py) else path.lineTo(px, py)
                    }
                    path.close()
                }
                path.fillType = pattern.path.fillType
                out.add(
                    customShape(newId(), path, pattern.style, pattern.color, pattern.gradient, pattern.appearance)
                        .copy(groups = emptyList()),
                )
            }
        } while (pm.nextContour())
    }
    return out
}

/** Brush on a path: the copies show live behind the dialog; OK turns them into ordinary shapes. */
@Composable
fun BrushDialog(editor: Editor, onClose: () -> Unit) {
    DisposableEffect(Unit) { onDispose { editor.clearGridPreview() } }
    NumberDialog(
        title = stringResource(R.string.brush_title),
        labels = listOf(
            stringResource(R.string.brush_type),
            stringResource(R.string.common_size_percent),
            stringResource(R.string.brush_spacing),
            stringResource(R.string.brush_repeat),
            stringResource(R.string.brush_rotate),
            stringResource(R.string.brush_offset),
            stringResource(R.string.brush_jitter),
            stringResource(R.string.brush_seed),
            stringResource(R.string.brush_del_pattern),
            stringResource(R.string.brush_del_path),
        ),
        initial = listOf("1", "100", fmt(editor.brushSpacing()), "0", "1", "0", "0", "1", "1", "0"),
        onOk = { v ->
            onClose()
            editor.applyBrush(v)
        },
        onCancel = onClose,
        onChange = { editor.previewBrush(it) },
        okLabel = stringResource(R.string.common_convert_to_shapes),
    )
}
