package com.marlin.app

import android.graphics.RectF
import androidx.compose.ui.graphics.PathIterator
import androidx.compose.ui.graphics.PathSegment
import androidx.compose.ui.graphics.asComposePath
import java.io.OutputStream
import java.util.Locale
import kotlin.math.ceil
import android.graphics.Path as APath

// v0.41: EPS export written as PostScript. v0.126: gradients (Level 3 shfill), every fill and border layer,
// caps / joins / dash, inside and outside borders. No transparency in EPS: colors are blended onto white.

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

/** [c] with its alpha blended onto white (EPS has no transparency); null when fully transparent. */
private fun onWhite(c: Long): Long? {
    val a = ((c shr 24) and 0xFFL) / 255f
    if (a <= 0f) return null
    fun ch(sh: Int): Long = (((c shr sh) and 0xFFL) * a + 255f * (1f - a)).toLong().coerceIn(0L, 255L)
    return 0xFF000000L or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
}

private fun shadingOf(b: RectF, color: Long, g: Gradient, area: RectF): String? {
    val sc = EPS_SCALE
    val stops = g.stopsFrom(color).mapNotNull { st -> onWhite(st.color)?.let { st.pos to it } }
    if (stops.size < 2) return null
    fun f(a: Long, c: Long) = "<< /FunctionType 2 /Domain [0 1] /C0 [${rgb(a)}] /C1 [${rgb(c)}] /N 1 >>"
    val fn = if (stops.size == 2) {
        f(stops[0].second, stops[1].second)
    } else {
        val fs = (0 until stops.size - 1).joinToString(" ") { f(stops[it].second, stops[it + 1].second) }
        val bounds = (1 until stops.size - 1).joinToString(" ") { n(stops[it].first.coerceIn(0.0001f, 0.9999f)) }
        val enc = (0 until stops.size - 1).joinToString(" ") { "0 1" }
        "<< /FunctionType 3 /Domain [0 1] /Functions [ $fs ] /Bounds [ $bounds ] /Encode [ $enc ] >>"
    }
    fun px(v: Float) = n((v - area.left) * sc)
    fun py(v: Float) = n((area.bottom - v) * sc)
    return if (g.radial) {
        val r = n(radialRadius(b) * sc)
        "<< /ShadingType 3 /ColorSpace /DeviceRGB /Coords [${px(b.centerX())} ${py(b.centerY())} 0 " +
            "${px(b.centerX())} ${py(b.centerY())} $r] /Function $fn /Extend [true true] >> shfill\n"
    } else {
        val (p, q) = linearEnds(b, g.angle)
        "<< /ShadingType 2 /ColorSpace /DeviceRGB /Coords [${px(p.x)} ${py(p.y)} ${px(q.x)} ${py(q.y)}] " +
            "/Function $fn /Extend [true true] >> shfill\n"
    }
}

/** One page covering [area]; EPS has no transparency, so colors are blended onto white. */
fun writeEps(shapes: List<Shape>, area: RectF, out: OutputStream) {
    val sc = EPS_SCALE
    val w = ceil(area.width() * sc).toInt().coerceAtLeast(1)
    val h = ceil(area.height() * sc).toInt().coerceAtLeast(1)
    val sb = StringBuilder()
    sb.append("%!PS-Adobe-3.0 EPSF-3.0\n")
    sb.append("%%LanguageLevel: 3\n")
    sb.append("%%BoundingBox: 0 0 $w $h\n")
    sb.append("%%HiResBoundingBox: 0 0 ${n(area.width() * sc)} ${n(area.height() * sc)}\n")
    sb.append("%%Creator: Marlin\n%%Pages: 1\n%%EndComments\n%%Page: 1 1\ngsave\n")
    sb.append("${MITER_LIMIT.toInt()} setmiterlimit\n")
    for (s in shapes) {
        if (s.fade <= 0f) continue
        val ap = s.appearance
        // fills: color and gradient; borders: color, width, position, cap, join, dash
        class Fl(val color: Long, val grad: Gradient?)
        class Bd(val color: Long, val width: Float, val pos: PaintStyle, val cap: CapKind, val join: JoinKind, val dash: Float, val gap: Float)
        val fills = ArrayList<Fl>()
        val borders = ArrayList<Bd>()
        if (ap != null) {
            ap.fills.forEach { fills.add(Fl(it.color, it.gradient)) }
            ap.borders.forEach { borders.add(Bd(it.color, it.width, it.position, it.cap, it.join, if (it.dashed) it.dash else 0f, it.gap)) }
        } else if (s.style == PaintStyle.Fill) {
            fills.add(Fl(s.color, s.gradient))
        } else {
            borders.add(Bd(s.color, 4f, PaintStyle.Center, CapKind.Butt, JoinKind.Round, 0f, 0f))
        }
        if (fills.isEmpty() && borders.isEmpty()) continue
        val eo = s.path.fillType == APath.FillType.EVEN_ODD
        val body = StringBuilder()
        epsPath(s.path, area, body)
        val shape = body.toString()
        val b = boundsOf(s.path)
        if (s.clips.isNotEmpty()) {
            sb.append("gsave\n")
            for (p in s.clips) {
                sb.append("newpath\n")
                epsPath(p, area, sb)
                sb.append(if (p.fillType == APath.FillType.EVEN_ODD) "eoclip\n" else "clip\n")
            }
        }
        for (f in fills) {
            val flat = onWhite(f.color)
            val shade = f.grad?.let { shadingOf(b, f.color, it, area) }
            if (shade != null) {
                sb.append("gsave newpath\n").append(shape).append(if (eo) "eoclip" else "clip").append(" newpath\n")
                sb.append(shade).append("grestore\n")
            } else if (flat != null) {
                sb.append("newpath\n").append(shape)
                sb.append("gsave ").append(rgb(flat)).append(" setrgbcolor ").append(if (eo) "eofill" else "fill").append(" grestore\n")
            }
        }
        for (bd in borders) {
            val color = onWhite(bd.color) ?: continue
            if (bd.width <= 0f) continue
            val lw = if (bd.pos == PaintStyle.Center) bd.width * sc else bd.width * 2f * sc
            sb.append("gsave\n")
            when (bd.pos) {
                PaintStyle.Inside -> sb.append("newpath\n").append(shape).append(if (eo) "eoclip" else "clip").append("\n")
                PaintStyle.Outside -> {
                    val m = bd.width * 2f
                    sb.append("newpath\n")
                    sb.append("${n(-m * sc)} ${n(-m * sc)} moveto ${n(w + m * sc)} ${n(-m * sc)} lineto ")
                    sb.append("${n(w + m * sc)} ${n(h + m * sc)} lineto ${n(-m * sc)} ${n(h + m * sc)} lineto closepath\n")
                    sb.append(shape).append("eoclip\n")
                }
                else -> {}
            }
            sb.append("newpath\n").append(shape)
            sb.append(
                when (bd.cap) {
                    CapKind.Butt -> 0
                    CapKind.Round -> 1
                    CapKind.Square -> 2
                },
            ).append(" setlinecap ")
            sb.append(
                when (bd.join) {
                    JoinKind.Miter -> 0
                    JoinKind.Round -> 1
                    JoinKind.Bevel -> 2
                },
            ).append(" setlinejoin\n")
            if (bd.dash > 0f && bd.gap > 0f) sb.append("[${n(bd.dash * sc)} ${n(bd.gap * sc)}] 0 setdash\n")
            sb.append(rgb(color)).append(" setrgbcolor ").append(n(lw)).append(" setlinewidth stroke\n")
            sb.append("grestore\n")
        }
        sb.append("newpath\n")
        if (s.clips.isNotEmpty()) sb.append("grestore\n")
    }
    sb.append("grestore\nshowpage\n%%EOF\n")
    out.write(sb.toString().toByteArray(Charsets.US_ASCII))
}
