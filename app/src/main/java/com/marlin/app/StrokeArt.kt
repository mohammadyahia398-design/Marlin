package com.marlin.app

import android.graphics.PathMeasure
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.geometry.Offset
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import android.graphics.Path as APath

// v0.37 variable width, v0.38 arrowheads, v0.39 live paint (region split).
// Ideas from vectorcraft (effects/stroke/width.rs and arrow.rs), rewritten for Marlin's model.

const val WIDTH_FIELDS = 5
const val ARROW_FIELDS = 4

private const val NOTCH = 0.7f
private const val MAX_PIECES = 300

/** Width at t in 0..1: 1 lens (swells to [maxW] between the end widths), 2 linear, 3 waves. */
private fun widthAt(type: Int, t: Float, maxW: Float, s: Float, e: Float, waves: Float): Float {
    val base = s + (e - s) * t
    return when (type) {
        2 -> base
        3 -> s + (maxW - s) * (0.5f - 0.5f * cos(2.0 * PI * waves.coerceIn(0.5f, 50f) * t).toFloat())
        else -> base + (maxW - base) * sin(PI * t).toFloat()
    }
}

/**
 * Outline of [spine] stroked with a changing width. Open contours get round caps; closed ones
 * become a ring. Null when there is nothing to draw.
 */
fun varWidthOutline(spine: APath, type: Int, maxW: Float, startW: Float, endW: Float, waves: Float): APath? {
    val out = APath()
    val pm = PathMeasure(spine, false)
    val pos = FloatArray(2)
    val tan = FloatArray(2)
    var any = false
    var anyClosed = false
    do {
        val len = pm.length
        if (len < 1f) continue
        val closed = pm.isClosed
        val n = (len / 3f).toInt().coerceIn(24, 400)
        val cnt = if (closed) n else n + 1
        val px = FloatArray(cnt)
        val py = FloatArray(cnt)
        val tx = FloatArray(cnt)
        val ty = FloatArray(cnt)
        val hw = FloatArray(cnt)
        for (i in 0 until cnt) {
            val t = i.toFloat() / n
            pm.getPosTan((t * len).coerceIn(0f, len), pos, tan)
            px[i] = pos[0]
            py[i] = pos[1]
            tx[i] = tan[0]
            ty[i] = tan[1]
            hw[i] = max(0.05f, widthAt(type, t, maxW, startW, endW, waves)) / 2f
        }
        if (closed) {
            anyClosed = true
            for (i in 0 until cnt) {
                val x = px[i] - ty[i] * hw[i]
                val y = py[i] + tx[i] * hw[i]
                if (i == 0) out.moveTo(x, y) else out.lineTo(x, y)
            }
            out.close()
            for (i in cnt - 1 downTo 0) {
                val x = px[i] + ty[i] * hw[i]
                val y = py[i] - tx[i] * hw[i]
                if (i == cnt - 1) out.moveTo(x, y) else out.lineTo(x, y)
            }
            out.close()
        } else {
            for (i in 0 until cnt) {
                val x = px[i] - ty[i] * hw[i]
                val y = py[i] + tx[i] * hw[i]
                if (i == 0) out.moveTo(x, y) else out.lineTo(x, y)
            }
            val e = cnt - 1
            if (hw[e] > 0.5f) {
                for (k in 1..8) {
                    val th = PI.toFloat() * k / 8f
                    val c = cos(th.toDouble()).toFloat()
                    val s = sin(th.toDouble()).toFloat()
                    out.lineTo(
                        px[e] + (-ty[e] * c + tx[e] * s) * hw[e],
                        py[e] + (tx[e] * c + ty[e] * s) * hw[e],
                    )
                }
            }
            for (i in e downTo 0) out.lineTo(px[i] + ty[i] * hw[i], py[i] - tx[i] * hw[i])
            if (hw[0] > 0.5f) {
                for (k in 1..8) {
                    val th = PI.toFloat() * k / 8f
                    val c = cos(th.toDouble()).toFloat()
                    val s = sin(th.toDouble()).toFloat()
                    out.lineTo(
                        px[0] + (ty[0] * c - tx[0] * s) * hw[0],
                        py[0] + (-tx[0] * c - ty[0] * s) * hw[0],
                    )
                }
            }
            out.close()
        }
        any = true
    } while (pm.nextContour())
    if (!any) return null
    if (anyClosed) out.fillType = APath.FillType.EVEN_ODD
    return out
}

private fun poly(pts: List<Offset>): APath {
    val p = APath()
    pts.forEachIndexed { i, o -> if (i == 0) p.moveTo(o.x, o.y) else p.lineTo(o.x, o.y) }
    p.close()
    return p
}

/** Head of weight [hw] with its tip at [tip], pointing along the unit vector [dir]. Kinds 1..6. */
fun arrowHeadPath(kind: Int, tip: Offset, dir: Offset, hw: Float): APath {
    val n = Offset(-dir.y, dir.x)
    val l = 4f * hw
    val half = l / 2f
    val base = tip - dir * l
    val centre = tip - dir * half
    return when (kind) {
        2 -> poly(listOf(tip, base + n * half, tip - dir * (NOTCH * l), base - n * half))
        3 -> APath().apply { addCircle(centre.x, centre.y, half, APath.Direction.CW) }
        4 -> poly(listOf(tip + n * half, base + n * half, base - n * half, tip - n * half))
        5 -> poly(listOf(tip, centre + n * half, base, centre - n * half))
        6 -> {
            val t = tip - dir * (0.75f * hw)
            poly(listOf(tip + n * half, t + n * half, t - n * half, tip - n * half))
        }
        else -> poly(listOf(tip, base + n * half, base - n * half))
    }
}

/** How far in from the tip the line ends under a head of [kind]: halfway into the head. */
private fun arrowInset(kind: Int, hw: Float): Float {
    val l = 4f * hw
    val solid = when (kind) {
        2 -> NOTCH * l / 2f
        6 -> 0.75f * hw / 2f
        else -> l / 2f
    }
    return max(solid, LINE_WIDTH / 2f)
}

/** A line [s] with heads at the chosen ends: the (trimmed) line first, then the heads. Null for a point. */
fun arrowParts(s: Shape, v: List<Float>, newId: () -> Long): List<Shape>? {
    if (v.size < ARROW_FIELDS) return null
    val d = s.b - s.a
    val len = d.getDistance()
    if (len < 2f) return null
    val dir = d / len
    val ends = v[0].toInt().coerceIn(1, 3)
    val kind = v[1].toInt().coerceIn(1, 6)
    val hw = LINE_WIDTH / 2f * (v[2] / 100f).coerceIn(0.2f, 20f)
    val atEnd = ends != 2
    val atStart = ends != 1
    val inset = arrowInset(kind, hw)
    var i0 = if (atStart && v[3] != 0f) inset else 0f
    var i1 = if (atEnd && v[3] != 0f) inset else 0f
    if (i0 + i1 > len - 1f) {
        i0 = 0f
        i1 = 0f
    }
    val out = ArrayList<Shape>()
    out.add(s.copy(a = s.a + dir * i0, b = s.b - dir * i1))
    if (atEnd) out.add(customShape(newId(), arrowHeadPath(kind, s.b, dir, hw), PaintStyle.Fill, s.color, s.gradient))
    if (atStart) out.add(customShape(newId(), arrowHeadPath(kind, s.a, dir * -1f, hw), PaintStyle.Fill, s.color, s.gradient))
    return out
}

private fun opOf(a: APath, b: APath, type: APath.Op): APath? {
    val r = APath()
    return if (r.op(a, b, type)) r else null
}

private fun solid(p: APath): Boolean {
    if (p.isEmpty) return false
    val r = boundsOf(p)
    return r.width() > 0.5f && r.height() > 0.5f
}

/**
 * Splits filled shapes (back to front) into the regions their outlines make. Each region keeps the
 * paint of the front-most shape over it. Null when it would make too many regions.
 */
fun livePaintRegions(ordered: List<Shape>, newId: () -> Long): List<Shape>? {
    var pieces = ArrayList<Pair<APath, Shape>>()
    for (s in ordered) {
        val sp = APath(s.path)
        val next = ArrayList<Pair<APath, Shape>>()
        for ((p, src) in pieces) {
            opOf(p, sp, APath.Op.INTERSECT)?.takeIf { solid(it) }?.let { next.add(it to s) }
            opOf(p, sp, APath.Op.DIFFERENCE)?.takeIf { solid(it) }?.let { next.add(it to src) }
            if (next.size > MAX_PIECES * 2) return null
        }
        var rest: APath? = sp
        for ((p, _) in pieces) {
            val r = rest ?: break
            rest = opOf(r, p, APath.Op.DIFFERENCE)
        }
        rest?.takeIf { solid(it) }?.let { next.add(it to s) }
        pieces = next
    }
    val out = ArrayList<Shape>()
    for ((p, src) in pieces) {
        val parts = separate(p).ifEmpty { listOf(p) }
        for (q in parts) {
            if (!solid(q)) continue
            out.add(customShape(newId(), q, PaintStyle.Fill, src.color, src.gradient))
            if (out.size > MAX_PIECES) return null
        }
    }
    return out
}

@Composable
fun WidthDialog(editor: Editor, onClose: () -> Unit) {
    DisposableEffect(Unit) { onDispose { editor.clearPreview() } }
    NumberDialog(
        title = "عرض متغير",
        labels = listOf(
            "النوع: 1 عدسة، 2 خطي، 3 موجات",
            "العرض الأقصى (للعدسة والموجات)",
            "العرض عند البداية",
            "العرض عند النهاية",
            "عدد الموجات (للنوع 3)",
        ),
        initial = listOf("1", "30", "2", "2", "3"),
        onOk = { v ->
            onClose()
            editor.applyWidth(v)
        },
        onCancel = onClose,
        onChange = { editor.previewWidth(it) },
        okLabel = "تطبيق",
    )
}

@Composable
fun ArrowDialog(editor: Editor, onClose: () -> Unit) {
    DisposableEffect(Unit) { onDispose { editor.clearGridPreview() } }
    NumberDialog(
        title = "رؤوس أسهم",
        labels = listOf(
            "الطرف: 1 النهاية، 2 البداية، 3 الطرفان",
            "الشكل: 1 مثلث، 2 سهم بحزّ، 3 دائرة، 4 مربع، 5 معين، 6 شريط",
            "الحجم (%)",
            "تقصير الخط تحت الرأس (1 نعم، 0 لا)",
        ),
        initial = listOf("1", "1", "150", "1"),
        onOk = { v ->
            onClose()
            editor.applyArrows(v)
        },
        onCancel = onClose,
        onChange = { editor.previewArrows(it) },
        okLabel = "تطبيق",
    )
}
