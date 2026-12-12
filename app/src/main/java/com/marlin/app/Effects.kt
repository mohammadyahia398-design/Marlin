package com.marlin.app

import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import kotlin.math.abs
import kotlin.math.max
import android.graphics.Path as APath

/** Most shadows and glows one shape can carry. */
const val SHADOWS_MAX = 4

enum class FxKind(val labelRes: Int) {
    Drop(R.string.effects_kind_drop),
    Outer(R.string.effects_kind_outer),
    Inner(R.string.effects_kind_inner),
}

/** One shadow or glow. [color] is ARGB (its alpha is the opacity); a glow ignores the offset. */
data class ShadowFx(val kind: FxKind, val dx: Float, val dy: Float, val blur: Float, val color: Long) {
    /** Gaussian sigma; the same number goes to the SVG blur. */
    val sigma: Float get() = blur / 2f
    val offX: Float get() = if (kind == FxKind.Outer) 0f else dx
    val offY: Float get() = if (kind == FxKind.Outer) 0f else dy

    /** How far the effect reaches beyond the outline. */
    val reach: Float get() = if (kind == FxKind.Inner) 0f else sigma * 3f + max(abs(offX), abs(offY))
}

fun shadowReach(list: List<ShadowFx>): Float = list.maxOfOrNull { it.reach } ?: 0f

private fun fxPaint(f: ShadowFx, alpha: Float): Paint {
    val p = Paint(Paint.ANTI_ALIAS_FLAG)
    p.style = Paint.Style.FILL
    p.color = f.color.toInt()
    p.alpha = (p.alpha * alpha).toInt().coerceIn(0, 255)
    if (f.sigma > 0.5f) p.maskFilter = BlurMaskFilter((f.sigma - 0.5f) / 0.57735f, BlurMaskFilter.Blur.NORMAL)
    return p
}

/** Draws the effects under the shape ([inner] false) or over it ([inner] true). */
fun paintFx(c: Canvas, path: APath, list: List<ShadowFx>, inner: Boolean, alpha: Float = 1f) {
    for (f in list) {
        if ((f.kind == FxKind.Inner) != inner) continue
        val paint = fxPaint(f, alpha)
        if (!inner) {
            c.save()
            c.translate(f.offX, f.offY)
            c.drawPath(path, paint)
            c.restore()
        } else {
            val frame = boundsOf(path)
            val pad = f.sigma * 3f + max(abs(f.offX), abs(f.offY)) + 4f
            frame.inset(-pad, -pad)
            val ring = APath()
            ring.addRect(frame, APath.Direction.CW)
            ring.addPath(path)
            ring.fillType = APath.FillType.EVEN_ODD
            c.save()
            c.clipPath(path)
            c.translate(f.offX, f.offY)
            c.drawPath(ring, paint)
            c.restore()
        }
    }
}

fun DrawScope.drawFx(path: APath, list: List<ShadowFx>, inner: Boolean, alpha: Float) {
    if (list.isEmpty()) return
    drawIntoCanvas { paintFx(it.nativeCanvas, path, list, inner, alpha) }
}

// ---- SVG ----

private fun fx2(v: Float): String {
    val s = String.format(java.util.Locale.US, "%.3f", v).trimEnd('0').trimEnd('.')
    return if (s.isEmpty() || s == "-0") "0" else s
}

/** The SVG for the effects of one shape; the caller supplies the path data [d] (origin already moved). */
fun fxSvg(
    list: List<ShadowFx>,
    d: String,
    evenOdd: Boolean,
    bounds: RectF,
    id: String,
    inner: Boolean,
    defs: StringBuilder,
    body: StringBuilder,
) {
    list.forEachIndexed { k, f ->
        if ((f.kind == FxKind.Inner) != inner) return@forEachIndexed
        val tag = "$id-x$k"
        val hexColor = String.format(java.util.Locale.US, "#%06X", f.color and 0xFFFFFF)
        val a = ((f.color shr 24) and 0xFF) / 255f
        val op = if (a >= 0.999f) "" else " fill-opacity=\"${fx2(a)}\""
        val pad = f.sigma * 3f + max(abs(f.offX), abs(f.offY)) + 4f
        val filterAttr = if (f.sigma > 0.5f) {
            defs.append(
                "<filter id=\"@fx-$tag\" filterUnits=\"userSpaceOnUse\" " +
                    "x=\"${fx2(bounds.left - pad)}\" y=\"${fx2(bounds.top - pad)}\" " +
                    "width=\"${fx2(bounds.width() + 2f * pad)}\" height=\"${fx2(bounds.height() + 2f * pad)}\">" +
                    "<feGaussianBlur stdDeviation=\"${fx2(f.sigma)}\"/></filter>\n",
            )
            " filter=\"url(#@fx-$tag)\""
        } else {
            ""
        }
        val shift = "translate(" + fx2(f.offX) + " " + fx2(f.offY) + ")"
        val move = if (f.offX != 0f || f.offY != 0f) " transform=\"$shift\"" else ""
        if (!inner) {
            val ruleAttr = if (evenOdd) " fill-rule=\"evenodd\"" else ""
            body.append("<path d=\"$d\"$ruleAttr fill=\"$hexColor\"$op$move$filterAttr/>\n")
        } else {
            val rule = if (evenOdd) "evenodd" else "nonzero"
            defs.append("<clipPath id=\"@fxc-$tag\"><path d=\"$d\" clip-rule=\"$rule\"/></clipPath>\n")
            val x0 = bounds.left - pad
            val y0 = bounds.top - pad
            val x1 = bounds.right + pad
            val y1 = bounds.bottom + pad
            val frame = "M${fx2(x0)} ${fx2(y0)}H${fx2(x1)}V${fx2(y1)}H${fx2(x0)}Z"
            body.append("<g clip-path=\"url(#@fxc-$tag)\">")
            body.append("<path d=\"$frame$d\" fill-rule=\"evenodd\" fill=\"$hexColor\"$op$move$filterAttr/></g>\n")
        }
    }
}

// ---- project file ----

fun shadowsToJson(list: List<ShadowFx>): org.json.JSONArray {
    val arr = org.json.JSONArray()
    for (f in list) {
        arr.put(
            org.json.JSONObject().put("kind", f.kind.name).put("dx", f.dx.toDouble()).put("dy", f.dy.toDouble())
                .put("blur", f.blur.toDouble()).put("color", f.color),
        )
    }
    return arr
}

fun shadowsFromJson(arr: org.json.JSONArray?): List<ShadowFx> {
    if (arr == null) return emptyList()
    val out = ArrayList<ShadowFx>()
    for (i in 0 until arr.length()) {
        val o = arr.optJSONObject(i) ?: continue
        val kind = FxKind.entries.firstOrNull { it.name == o.optString("kind") } ?: continue
        out.add(
            ShadowFx(
                kind, o.optDouble("dx", 0.0).toFloat(), o.optDouble("dy", 0.0).toFloat(),
                o.optDouble("blur", 0.0).toFloat().coerceIn(0f, 200f), o.optLong("color", 0x66000000),
            ),
        )
        if (out.size >= SHADOWS_MAX) break
    }
    return out
}
