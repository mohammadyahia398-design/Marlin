package com.marlin.app

import android.graphics.RectF
import androidx.compose.ui.graphics.PathIterator
import androidx.compose.ui.graphics.PathSegment
import androidx.compose.ui.graphics.asComposePath
import java.io.OutputStream
import java.util.Locale
import kotlin.math.ceil
import android.graphics.Path as APath

// v0.41: EPS export written as plain PostScript (flat colors). AI is the same drawing as PDF.

/** One point is 1/72 inch; 1000 drawing units = 750 points, like the PDF. */
private const val EPS_SCALE = 0.75f

private fun n(v: Float): String {
    val t = String.format(Locale.US, "%.3f", v).trimEnd('0').trimEnd('.')
    return if (t == "-0" || t.isEmpty()) "0" else t
}

private fun rgb(c: Long): String {
    fun ch(sh: Int) = n(((c shr sh) and 0xFF).toFloat() / 255f)
    return ch(16) + " " + ch(8) + " " + ch(0)
}

private fun epsPath(p: APath, area: RectF, sb: StringBuilder) {
    val sc = EPS_SCALE
    fun x(v: Float) = n((v - area.left) * sc)
    fun y(v: Float) = n((area.bottom - v) * sc)
    var cx = 0f
    var cy = 0f
    val iter = p.asComposePath().iterator(PathIterator.ConicEvaluation.AsQuadratics, 0.01f)
    while (iter.hasNext()) {
        val seg = iter.next()
        val f = seg.points
        val k = f.size
        when (seg.type) {
            PathSegment.Type.Move -> {
                cx = f[k - 2]
                cy = f[k - 1]
                sb.append(x(cx)).append(' ').append(y(cy)).append(" moveto\n")
            }
            PathSegment.Type.Line -> {
                cx = f[k - 2]
                cy = f[k - 1]
                sb.append(x(cx)).append(' ').append(y(cy)).append(" lineto\n")
            }
            PathSegment.Type.Quadratic -> {
                val qx = f[k - 4]
                val qy = f[k - 3]
                val ex = f[k - 2]
                val ey = f[k - 1]
                val c1x = cx + 2f / 3f * (qx - cx)
                val c1y = cy + 2f / 3f * (qy - cy)
                val c2x = ex + 2f / 3f * (qx - ex)
                val c2y = ey + 2f / 3f * (qy - ey)
                sb.append(x(c1x)).append(' ').append(y(c1y)).append(' ')
                    .append(x(c2x)).append(' ').append(y(c2y)).append(' ')
                    .append(x(ex)).append(' ').append(y(ey)).append(" curveto\n")
                cx = ex
                cy = ey
            }
            PathSegment.Type.Cubic -> {
                sb.append(x(f[k - 6])).append(' ').append(y(f[k - 5])).append(' ')
                    .append(x(f[k - 4])).append(' ').append(y(f[k - 3])).append(' ')
                    .append(x(f[k - 2])).append(' ').append(y(f[k - 1])).append(" curveto\n")
                cx = f[k - 2]
                cy = f[k - 1]
            }
            PathSegment.Type.Close -> sb.append("closepath\n")
            else -> {}
        }
    }
}

/** One page covering [area]; fills use the first fill color (no gradients or transparency). */
fun writeEps(shapes: List<Shape>, area: RectF, out: OutputStream) {
    val sc = EPS_SCALE
    val w = ceil(area.width() * sc).toInt().coerceAtLeast(1)
    val h = ceil(area.height() * sc).toInt().coerceAtLeast(1)
    val sb = StringBuilder()
    sb.append("%!PS-Adobe-3.0 EPSF-3.0\n")
    sb.append("%%BoundingBox: 0 0 $w $h\n")
    sb.append("%%HiResBoundingBox: 0 0 ${n(area.width() * sc)} ${n(area.height() * sc)}\n")
    sb.append("%%Creator: Marlin\n%%Pages: 1\n%%EndComments\n%%Page: 1 1\ngsave\n")
    for (s in shapes) {
        if (s.fade <= 0f) continue
        val ap = s.appearance
        val fill: Long? = when {
            ap != null -> ap.fills.firstOrNull()?.color
            s.style == PaintStyle.Fill -> s.color
            else -> null
        }
        val border: Pair<Long, Float>? = when {
            ap != null -> ap.borders.firstOrNull()?.let { it.color to it.width }
            s.style != PaintStyle.Fill -> s.color to 4f
            else -> null
        }
        if (fill == null && border == null) continue
        val eo = s.path.fillType == APath.FillType.EVEN_ODD
        if (s.clips.isNotEmpty()) {
            sb.append("gsave\n")
            for (p in s.clips) {
                sb.append("newpath\n")
                epsPath(p, area, sb)
                sb.append(if (p.fillType == APath.FillType.EVEN_ODD) "eoclip\n" else "clip\n")
            }
        }
        sb.append("newpath\n")
        epsPath(s.path, area, sb)
        if (fill != null) {
            sb.append("gsave ").append(rgb(fill)).append(" setrgbcolor ").append(if (eo) "eofill" else "fill").append(" grestore\n")
        }
        if (border != null) {
            sb.append(rgb(border.first)).append(" setrgbcolor ").append(n(border.second * sc)).append(" setlinewidth stroke\n")
        }
        sb.append("newpath\n")
        if (s.clips.isNotEmpty()) sb.append("grestore\n")
    }
    sb.append("grestore\nshowpage\n%%EOF\n")
    out.write(sb.toString().toByteArray(Charsets.US_ASCII))
}
