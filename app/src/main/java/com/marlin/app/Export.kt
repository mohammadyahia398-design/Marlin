package com.marlin.app

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.provider.MediaStore
import androidx.compose.ui.graphics.PathIterator
import androidx.compose.ui.graphics.PathSegment
import androidx.compose.ui.graphics.asComposePath
import java.io.IOException
import java.io.OutputStream
import java.util.Locale
import kotlin.math.roundToInt
import android.graphics.Path as APath

/** What to write: an SVG and/or PNGs of the given widths in pixels. */
data class ExportOptions(
    val svg: Boolean,
    val sizes: List<Int>,
    val transparent: Boolean,
    val crop: Boolean,
    val templates: List<Template> = emptyList(),
    /** A PDF with one page per exported board. */
    val pdf: Boolean = false,
    /** Every artboard instead of only the current one (ignored with [crop]). */
    val allBoards: Boolean = false,
    /** AI: the drawing as PDF pages under an .ai name. */
    val ai: Boolean = false,
    /** Raster formats written for every width in [sizes]; JPG is always on white. */
    val png: Boolean = true,
    val jpg: Boolean = false,
    val webp: Boolean = false,
    /** File name without extension; blank keeps the default. */
    val name: String = "",
    /** Draw only the selected shapes. */
    val selectedOnly: Boolean = false,
)

val EXPORT_SIZES = listOf(256, 512, 1024, 2048)

private const val BASE_NAME = "Marlin-logo"
private const val FOLDER = "Download/Marlin"

/** How far a shape's border reaches beyond its outline. */
private fun reach(s: Shape): Float = maxOf(borderReach(s), shadowReach(s.shadows), blurReach(s.blur))

fun exportReach(s: Shape): Float = reach(s)

private fun borderReach(s: Shape): Float {
    val ap = s.appearance
    if (ap != null) {
        return ap.borders.maxOfOrNull {
            when (it.position) {
                PaintStyle.Fill, PaintStyle.Inside -> 0f
                PaintStyle.Center -> it.width / 2f * it.reachFactor()
                PaintStyle.Outside -> it.width * it.reachFactor()
            }
        } ?: 0f
    }
    return reachOf(s.style)
}

private fun reachOf(style: PaintStyle): Float = when (style) {
    PaintStyle.Fill, PaintStyle.Inside -> 0f
    PaintStyle.Center -> STROKE_WIDTH / 2f
    PaintStyle.Outside -> STROKE_WIDTH
}

/** The exported area: the whole artboard, or the drawing's exact bounds. Null when there is nothing. */
fun exportRect(shapes: List<Shape>, crop: Boolean, area: RectF? = null): RectF? {
    if (shapes.isEmpty()) return null
    if (!crop) return area?.let { RectF(it) } ?: RectF(0f, 0f, ARTBOARD, ARTBOARD)
    var all: RectF? = null
    for (s in shapes) {
        val b = boundsOf(s.path)
        val k = reach(s)
        b.inset(-k, -k)
        // A masked shape reaches no further than its masks.
        if (!s.clips.all { b.intersect(boundsOf(it)) }) continue
        if (all == null) all = RectF(b) else all.union(b)
    }
    return all?.takeIf { it.width() > 0f && it.height() > 0f }
}

// ---- SVG ----

private fun num(v: Float): String {
    val s = String.format(Locale.US, "%.3f", v).trimEnd('0').trimEnd('.')
    return if (s.isEmpty() || s == "-0") "0" else s
}

/** Text for an XML attribute; "@" is written as an entity because "@" is the id placeholder. */
private fun xmlText(s: String): String =
    s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replace("@", "&#64;")

private fun hex(c: Long): String = String.format(Locale.US, "#%06X", c and 0xFFFFFF)

private fun opacity(c: Long, attr: String): String {
    val a = ((c shr 24) and 0xFF) / 255f
    return if (a >= 0.999f) "" else " $attr=\"${num(a)}\""
}

/** Path data with the origin moved to (ox, oy). Conics come out as quadratics. */
private fun pathData(p: APath, ox: Float, oy: Float): String {
    val sb = StringBuilder()
    fun pt(f: FloatArray, at: Int) = num(f[at] - ox) + " " + num(f[at + 1] - oy)
    val iter = p.asComposePath().iterator(PathIterator.ConicEvaluation.AsQuadratics, 0.01f)
    while (iter.hasNext()) {
        val seg = iter.next()
        val f = seg.points
        val k = f.size
        when (seg.type) {
            PathSegment.Type.Move -> sb.append('M').append(pt(f, k - 2))
            PathSegment.Type.Line -> sb.append('L').append(pt(f, k - 2))
            PathSegment.Type.Quadratic ->
                sb.append('Q').append(pt(f, k - 4)).append(' ').append(pt(f, k - 2))
            PathSegment.Type.Cubic ->
                sb.append('C').append(pt(f, k - 6)).append(' ')
                    .append(pt(f, k - 4)).append(' ').append(pt(f, k - 2))
            PathSegment.Type.Close -> sb.append('Z')
            else -> {}
        }
    }
    return sb.toString()
}

/** One <stop> per gradient stop: the first color, any middle stops, then the second color. */
private fun svgStops(first: Long, g: Gradient): String = g.stopsFrom(first).joinToString("") {
    "<stop offset=\"${num(it.pos)}\" stop-color=\"${hex(it.color)}\"${opacity(it.color, "stop-opacity")}/>"
}

private fun gradientDef(s: Shape, g: Gradient, n: Int, ox: Float, oy: Float): String {
    val b = boundsOf(s.path)
    val stops = svgStops(s.color, g)
    return if (g.radial) {
        "<radialGradient id=\"@grad-$n\" gradientUnits=\"userSpaceOnUse\" cx=\"${num(b.centerX() - ox)}\" " +
            "cy=\"${num(b.centerY() - oy)}\" r=\"${num(radialRadius(b))}\">$stops</radialGradient>\n"
    } else {
        val (p, q) = linearEnds(b, g.angle)
        "<linearGradient id=\"@grad-$n\" gradientUnits=\"userSpaceOnUse\" x1=\"${num(p.x - ox)}\" " +
            "y1=\"${num(p.y - oy)}\" x2=\"${num(q.x - ox)}\" y2=\"${num(q.y - oy)}\">$stops</linearGradient>\n"
    }
}

/** An SVG luminance mask for [mk] (art filled with its color or gradient over black or white). */
private fun maskSvg(mk: OpacityMask, n: Int, r: RectF, w: Float, h: Float, m: Float, defs: StringBuilder) {
    val art = mk.art
    val g = art.gradient
    val fill = if (g == null) hex(art.color) else "url(#@grad-m$n)"
    val op = if (g == null) opacity(art.color, "fill-opacity") else ""
    if (g != null) defs.append(gradientDef2(boundsOf(art.path), art.color, g, "m$n", r.left, r.top))
    val rule = if (art.path.fillType == APath.FillType.EVEN_ODD) " fill-rule=\"evenodd\"" else ""
    val bg = if (mk.clip) "#000000" else "#ffffff"
    val x = num(-m)
    val dims = "x=\"$x\" y=\"$x\" width=\"${num(w + 2f * m)}\" height=\"${num(h + 2f * m)}\""
    val inner = "<rect $dims fill=\"$bg\"/><path d=\"${pathData(art.path, r.left, r.top)}\"$rule fill=\"$fill\"$op/>"
    val body = if (mk.invert) {
        defs.append(
            "<filter id=\"@oinv-$n\" color-interpolation-filters=\"sRGB\"><feColorMatrix type=\"matrix\" " +
                "values=\"-1 0 0 0 1 0 -1 0 0 1 0 0 -1 0 1 0 0 0 1 0\"/></filter>\n",
        )
        "<g filter=\"url(#@oinv-$n)\">$inner</g>"
    } else {
        inner
    }
    defs.append(
        "<mask id=\"@omask-$n\" maskUnits=\"userSpaceOnUse\" $dims style=\"mask-type:luminance\">$body</mask>\n",
    )
}

/** The drawing as SVG, or null when there is nothing to export. */
fun buildSvg(shapes: List<Shape>, crop: Boolean, area: RectF? = null): String? {
    val r = exportRect(shapes, crop, area) ?: return null
    val w = r.width()
    val h = r.height()
    val defs = StringBuilder()
    val body = StringBuilder()
    val m = 2f * STROKE_WIDTH

    // Neighbouring shapes of one group share a <g>, nested groups nest.
    var openGroups: List<GroupRef> = emptyList()
    val groupUses = HashMap<Long, Int>()
    var blurredTo = 0
    shapes.forEachIndexed { i, s ->
        if (i < blurredTo) return@forEachIndexed
        if (s.blur != null) {
            // Blurred art goes in as a picture, outside any group element.
            repeat(openGroups.size) { body.append("</g>\n") }
            openGroups = emptyList()
            val run = blurRun(shapes, i)
            blurredTo = i + run.size
            s.clips.forEachIndexed { k, p ->
                val even = if (p.fillType == APath.FillType.EVEN_ODD) " clip-rule=\"evenodd\"" else ""
                defs.append("<clipPath id=\"@lclip-${i + 1}-$k\"><path d=\"${pathData(p, r.left, r.top)}\"$even/></clipPath>\n")
                body.append("<g clip-path=\"url(#@lclip-${i + 1}-$k)\">\n")
            }
            body.append(blurSvg(run, r.left, r.top))
            repeat(s.clips.size) { body.append("</g>\n") }
            return@forEachIndexed
        }
        var common = 0
        while (common < openGroups.size && common < s.groups.size && openGroups[common].id == s.groups[common].id) common++
        repeat(openGroups.size - common) { body.append("</g>\n") }
        for (g in s.groups.drop(common)) {
            val uses = (groupUses[g.id] ?: 0) + 1
            groupUses[g.id] = uses
            body.append("<g id=\"@group-${g.id}-$uses\" data-name=\"${xmlText(g.name)}\">\n")
        }
        openGroups = s.groups
        val n = i + 1
        s.clips.forEachIndexed { k, p ->
            val even = if (p.fillType == APath.FillType.EVEN_ODD) " clip-rule=\"evenodd\"" else ""
            defs.append("<clipPath id=\"@lclip-$n-$k\"><path d=\"${pathData(p, r.left, r.top)}\"$even/></clipPath>\n")
            body.append("<g clip-path=\"url(#@lclip-$n-$k)\">\n")
        }
        val wrapped = s.mix != MixMode.Normal || s.fade < 1f
        if (wrapped) {
            body.append("<g")
            if (s.mix != MixMode.Normal) body.append(" style=\"mix-blend-mode:${s.mix.css}\"")
            if (s.fade < 1f) body.append(" opacity=\"${num(s.fade)}\"")
            body.append(">\n")
        }
        val mk = s.mask
        if (mk != null) {
            maskSvg(mk, n, r, w, h, m, defs)
            body.append("<g mask=\"url(#@omask-$n)\">\n")
        }
        val layers = s.appearance
        val fxBox = RectF(boundsOf(s.path)).also { it.offset(-r.left, -r.top) }
        val fxEven = s.path.fillType == APath.FillType.EVEN_ODD
        if (s.shadows.isNotEmpty()) {
            fxSvg(s.shadows, pathData(s.path, r.left, r.top), fxEven, fxBox, "$n", false, defs, body)
        }
        if (layers != null) {
            appearanceSvg(s, layers, n, r, defs, body)
            if (s.shadows.isNotEmpty()) {
                fxSvg(s.shadows, pathData(s.path, r.left, r.top), fxEven, fxBox, "$n", true, defs, body)
            }
            if (mk != null) body.append("</g>\n")
            if (wrapped) body.append("</g>\n"); repeat(s.clips.size) { body.append("</g>\n") }
            return@forEachIndexed
        }
        val d = pathData(s.path, r.left, r.top)
        val rule = if (s.path.fillType == APath.FillType.EVEN_ODD) "evenodd" else "nonzero"
        val g = s.gradient
        val color = if (g == null) hex(s.color) else "url(#@grad-$n)"
        val fillOp = if (g == null) opacity(s.color, "fill-opacity") else ""
        val strokeOp = if (g == null) opacity(s.color, "stroke-opacity") else ""
        if (g != null) defs.append(gradientDef(s, g, n, r.left, r.top))
        val ruleAttr = if (rule == "evenodd") " fill-rule=\"evenodd\"" else ""
        when (s.style) {
            PaintStyle.Fill ->
                body.append("<path id=\"@shape-$n\" d=\"$d\"$ruleAttr fill=\"$color\"$fillOp/>\n")
            PaintStyle.Center ->
                body.append(
                    "<path id=\"@shape-$n\" d=\"$d\" fill=\"none\" stroke=\"$color\" " +
                        "stroke-width=\"${num(STROKE_WIDTH)}\" stroke-linejoin=\"round\"$strokeOp/>\n",
                )
            PaintStyle.Inside -> {
                defs.append("<clipPath id=\"@clip-$n\"><path d=\"$d\" clip-rule=\"$rule\"/></clipPath>\n")
                body.append(
                    "<path id=\"@shape-$n\" d=\"$d\" fill=\"none\" stroke=\"$color\" " +
                        "stroke-width=\"${num(STROKE_WIDTH * 2f)}\" stroke-linejoin=\"round\" " +
                        "clip-path=\"url(#@clip-$n)\"$strokeOp/>\n",
                )
            }
            PaintStyle.Outside -> {
                // A frame around the shape with the shape cut out: even-odd keeps only the outside.
                val frame = "M${num(-m)} ${num(-m)}H${num(w + m)}V${num(h + m)}H${num(-m)}Z"
                defs.append("<clipPath id=\"@clip-$n\"><path d=\"$frame$d\" clip-rule=\"evenodd\"/></clipPath>\n")
                body.append(
                    "<path id=\"@shape-$n\" d=\"$d\" fill=\"none\" stroke=\"$color\" " +
                        "stroke-width=\"${num(STROKE_WIDTH * 2f)}\" stroke-linejoin=\"round\" " +
                        "clip-path=\"url(#@clip-$n)\"$strokeOp/>\n",
                )
            }
        }
        if (s.shadows.isNotEmpty()) fxSvg(s.shadows, d, fxEven, fxBox, "$n", true, defs, body)
        if (mk != null) body.append("</g>\n")
        if (wrapped) body.append("</g>\n"); repeat(s.clips.size) { body.append("</g>\n") }
    }

    repeat(openGroups.size) { body.append("</g>\n") }

    // Unique ids, so several exported files can sit in one page without clashing.
    val prefix = "m" + Integer.toHexString((defs.toString() + body.toString()).hashCode()) + "-"
    val out = StringBuilder()
    out.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
    out.append(
        "<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"${num(w)}\" height=\"${num(h)}\" " +
            "viewBox=\"0 0 ${num(w)} ${num(h)}\">\n",
    )
    out.append("<title>Marlin</title>\n")
    if (defs.isNotEmpty()) out.append("<defs>\n").append(defs).append("</defs>\n")
    out.append(body)
    out.append("</svg>\n")
    return out.toString().replace("@", prefix)
}

// ---- PNG ----

/** The drawing as a bitmap [widthPx] wide; the height follows the area's proportions. */
fun renderPng(shapes: List<Shape>, widthPx: Int, crop: Boolean, transparent: Boolean, area: RectF? = null): Bitmap? {
    val r = exportRect(shapes, crop, area) ?: return null
    val heightPx = (widthPx * r.height() / r.width()).roundToInt().coerceAtLeast(1)
    val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)
    if (!transparent) c.drawColor(android.graphics.Color.WHITE)
    c.scale(widthPx / r.width(), heightPx / r.height())
    c.translate(-r.left, -r.top)
    paintShapes(c, shapes)
    return bmp
}

/** A square PNG for [t] with the drawing centered in it. */
fun renderTemplate(shapes: List<Shape>, t: Template): Bitmap? {
    val r = exportRect(shapes, true) ?: return null
    val bmp = Bitmap.createBitmap(t.size, t.size, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)
    if (t.opaque) c.drawColor(android.graphics.Color.WHITE)
    val k = templateScale(t, r.width(), r.height())
    c.translate(t.size / 2f, t.size / 2f)
    c.scale(k, k)
    c.translate(-r.centerX(), -r.centerY())
    paintShapes(c, shapes)
    return bmp
}

internal fun paintShapes(c: Canvas, shapes: List<Shape>, vector: Boolean = false) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    paint.strokeJoin = Paint.Join.ROUND
    var blurredTo = 0
    for ((index, s) in shapes.withIndex()) {
        if (index < blurredTo) continue
        if (s.blur != null) {
            val run = blurRun(shapes, index)
            blurredTo = index + run.size
            c.save()
            for (p in s.clips) c.clipPath(p)
            paintBlur(c, run)
            c.restore()
            continue
        }
        // Layer masks: a vector clip in PDF; in a bitmap they are applied after painting, for a smooth edge.
        val clipping = s.clips.isNotEmpty()
        if (clipping && vector) {
            c.save()
            for (p in s.clips) c.clipPath(p)
        }
        val mixed = s.mix != MixMode.Normal || s.fade < 1f
        if (mixed) {
            val over = Paint()
            if (s.mix != MixMode.Normal) over.blendMode = s.mix.platform
            over.alpha = Math.round(s.fade * 255f)
            c.saveLayer(null as RectF?, over)
        }
        if (clipping && !vector) c.saveLayer(null as RectF?, null)
        val mk = s.mask
        if (mk != null) c.saveLayer(null as RectF?, null)
        if (s.shadows.isNotEmpty()) paintFx(c, s.path, s.shadows, false)
        paintOne(c, s, paint)
        if (s.shadows.isNotEmpty()) paintFx(c, s.path, s.shadows, true)
        if (mk != null) {
            // The mask art as luminance over the shape: DstIn keeps the shape where it is light.
            val over = Paint().also {
                it.xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.DST_IN)
                it.colorFilter = android.graphics.ColorMatrixColorFilter(android.graphics.ColorMatrix(maskMatrix(mk.invert)))
            }
            c.saveLayer(null as RectF?, over)
            c.drawColor(if (mk.clip) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
            paintOne(c, mk.art, Paint(Paint.ANTI_ALIAS_FLAG).also { it.strokeJoin = Paint.Join.ROUND })
            c.restore()
            c.restore()
        }
        if (clipping && !vector) {
            val keep = Paint().also { it.xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.DST_IN) }
            for (p in s.clips) {
                c.saveLayer(null as RectF?, keep)
                c.drawPath(p, Paint(Paint.ANTI_ALIAS_FLAG))
                c.restore()
            }
            c.restore()
        }
        if (mixed) c.restore()
        if (clipping && vector) c.restore()
    }
}

private fun paintOne(c: Canvas, s: Shape, paint: Paint) {
    run {
        val layers = s.appearance
        if (layers != null) {
            paintAppearance(c, s, layers, paint)
            return
        }
        paint.color = s.color.toInt()
        paint.shader = shaderOf(s)
        // With a shader only the paint's alpha still applies.
        if (paint.shader != null) paint.alpha = 255
        when (s.style) {
            PaintStyle.Fill -> {
                paint.style = Paint.Style.FILL
                c.drawPath(s.path, paint)
            }
            PaintStyle.Center -> {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = STROKE_WIDTH
                c.drawPath(s.path, paint)
            }
            PaintStyle.Inside -> {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = STROKE_WIDTH * 2f
                c.save()
                c.clipPath(s.path)
                c.drawPath(s.path, paint)
                c.restore()
            }
            PaintStyle.Outside -> {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = STROKE_WIDTH * 2f
                c.save()
                c.clipOutPath(s.path)
                c.drawPath(s.path, paint)
                c.restore()
            }
        }
    }
}

// ---- PDF ----

/** One PDF page is this many points per drawing unit (1000 units = 750 points, 96 dpi). */
private const val PDF_SCALE = 0.75f

/** Writes one page per rectangle in [areas]; the drawing is vector, not a picture. */
private fun writePdf(shapes: List<Shape>, areas: List<RectF>, out: OutputStream) {
    val doc = PdfDocument()
    try {
        areas.forEachIndexed { i, r ->
            val pw = (r.width() * PDF_SCALE).roundToInt().coerceAtLeast(1)
            val ph = (r.height() * PDF_SCALE).roundToInt().coerceAtLeast(1)
            val page = doc.startPage(PdfDocument.PageInfo.Builder(pw, ph, i + 1).create())
            val c = page.canvas
            c.scale(pw / r.width(), ph / r.height())
            c.translate(-r.left, -r.top)
            paintShapes(c, shapes, vector = true)
            doc.finishPage(page)
        }
        doc.writeTo(out)
    } finally {
        doc.close()
    }
}

/** One cropped vector page for sharing; false when there is nothing to write. */
fun writeShareablePdf(shapes: List<Shape>, out: OutputStream): Boolean {
    val r = exportRect(shapes, true) ?: return false
    writePdf(shapes, listOf(r), out)
    return true
}

// ---- saving ----

/** Writes one file into Download/Marlin through MediaStore (no storage permission needed). */
fun saveFile(ctx: Context, name: String, mime: String, write: (OutputStream) -> Unit): Boolean {
    val values = ContentValues().apply {
        put(MediaStore.MediaColumns.DISPLAY_NAME, name)
        put(MediaStore.MediaColumns.MIME_TYPE, mime)
        put(MediaStore.MediaColumns.RELATIVE_PATH, FOLDER)
        put(MediaStore.MediaColumns.IS_PENDING, 1)
    }
    val resolver = ctx.contentResolver
    val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return false
    return try {
        val stream = resolver.openOutputStream(uri) ?: throw IOException("no stream")
        stream.use { write(it) }
        values.clear()
        values.put(MediaStore.MediaColumns.IS_PENDING, 0)
        // B-62: a finish that touched no row means the file never became visible: undo it and report failure.
        if (resolver.update(uri, values, null, null) < 1) throw IOException("not published")
        true
    } catch (e: Exception) {
        resolver.delete(uri, null, null)
        false
    }
}

private class Raster(val ext: String, val mime: String, val format: Bitmap.CompressFormat, val opaque: Boolean)

/** A safe file name stem: no path or reserved characters, at most 80 characters; blank gives the default. */
private fun baseName(raw: String): String {
    val bad = "\\/:*?\"<>|"
    val clean = raw.trim().filter { it >= ' ' && it !in bad }.trim().trimEnd('.').take(80)
    return clean.ifEmpty { BASE_NAME }
}

/** Writes everything asked for and returns a short result message. Call off the main thread. */
fun exportAll(
    ctx: Context,
    shapes: List<Shape>,
    o: ExportOptions,
    boards: List<Artboard> = DEFAULT_BOARDS,
    active: Int = 0,
): String {
    var saved = 0
    var failed = 0
    // Each target is a board number and the area it covers; null area = the drawing's own bounds.
    val targets: List<Pair<Int, RectF?>> = when {
        o.crop -> listOf(0 to null)
        o.allBoards -> boards.mapIndexed { i, b -> i to b.rect }
        else -> listOf(active to boards.getOrNull(active)?.rect)
    }
    val many = targets.size > 1
    fun tag(i: Int): String = if (many) "-b${i + 1}" else ""
    val base = baseName(o.name)
    if (o.svg) {
        for ((i, area) in targets) {
            val svg = buildSvg(shapes, o.crop, area)
            val ok = svg != null &&
                saveFile(ctx, "$base${tag(i)}.svg", "image/svg+xml") { it.write(svg.toByteArray(Charsets.UTF_8)) }
            if (ok) saved++ else failed++
        }
    }
    if (o.pdf) {
        val areas = targets.mapNotNull { (_, area) -> exportRect(shapes, o.crop, area) }
        val ok = areas.isNotEmpty() &&
            try {
                saveFile(ctx, "$base.pdf", "application/pdf") { writePdf(shapes, areas, it) }
            } catch (e: Throwable) {
                false
            }
        if (ok) saved++ else failed++
    }
    if (o.ai) {
        val areas = targets.mapNotNull { (_, area) -> exportRect(shapes, o.crop, area) }
        val ok = areas.isNotEmpty() &&
            try {
                saveFile(ctx, "$base.ai", "application/postscript") { writePdf(shapes, areas, it) }
            } catch (e: Throwable) {
                false
            }
        if (ok) saved++ else failed++
    }
    val rasters = buildList {
        if (o.png) add(Raster("png", "image/png", Bitmap.CompressFormat.PNG, false))
        if (o.jpg) add(Raster("jpg", "image/jpeg", Bitmap.CompressFormat.JPEG, true))
        if (o.webp) add(Raster("webp", "image/webp", Bitmap.CompressFormat.WEBP_LOSSLESS, false))
    }
    for (px in o.sizes) {
        for ((i, area) in targets) {
            for (rs in rasters) {
                val bmp = try {
                    renderPng(shapes, px, o.crop, o.transparent && !rs.opaque, area)
                } catch (e: Throwable) {
                    null
                }
                if (bmp == null) {
                    failed++
                    continue
                }
                val ok = saveFile(ctx, "$base${tag(i)}-$px.${rs.ext}", rs.mime) {
                    bmp.compress(rs.format, if (rs.opaque) 95 else 100, it)
                }
                bmp.recycle()
                if (ok) saved++ else failed++
            }
        }
    }
    for (t in o.templates) {
        val bmp = try {
            renderTemplate(shapes, t)
        } catch (e: Throwable) {
            null
        }
        if (bmp == null) {
            failed++
            continue
        }
        val ok = saveFile(ctx, "$base-${t.file}.png", "image/png") {
            bmp.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        bmp.recycle()
        if (ok) saved++ else failed++
    }
    return when {
        failed == 0 -> ctx.getString(R.string.exp_saved_files, saved, FOLDER)
        saved == 0 -> ctx.getString(R.string.exp_t_01)
        else -> ctx.getString(R.string.exp_partial, saved, failed, FOLDER)
    }
}

/** Saves every slice as its own PNG, [factor] times its size in pixels. Call off the main thread. */
fun exportSlices(ctx: Context, shapes: List<Shape>, slices: List<SliceArea>, factor: Float): String {
    var saved = 0
    var failed = 0
    slices.forEachIndexed { i, sl ->
        val area = RectF(sl.left, sl.top, sl.right, sl.bottom)
        val px = (sl.width * factor).roundToInt().coerceIn(16, 4096)
        val bmp = try {
            renderPng(shapes, px, false, true, area)
        } catch (e: Throwable) {
            null
        }
        if (bmp == null) {
            failed++
            return@forEachIndexed
        }
        val ok = saveFile(ctx, "$BASE_NAME-slice-${i + 1}.png", "image/png") {
            bmp.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        bmp.recycle()
        if (ok) saved++ else failed++
    }
    return when {
        failed == 0 -> ctx.getString(R.string.exp_saved_slices, saved, FOLDER)
        saved == 0 -> ctx.getString(R.string.exp_t_01)
        else -> ctx.getString(R.string.exp_partial, saved, failed, FOLDER)
    }
}

private fun gradientDef2(b: RectF, color: Long, g: Gradient, id: String, ox: Float, oy: Float): String {
    val stops = svgStops(color, g)
    return if (g.radial) {
        "<radialGradient id=\"@grad-$id\" gradientUnits=\"userSpaceOnUse\" cx=\"${num(b.centerX() - ox)}\" " +
            "cy=\"${num(b.centerY() - oy)}\" r=\"${num(radialRadius(b))}\">$stops</radialGradient>\n"
    } else {
        val (p, q) = linearEnds(b, g.angle)
        "<linearGradient id=\"@grad-$id\" gradientUnits=\"userSpaceOnUse\" x1=\"${num(p.x - ox)}\" " +
            "y1=\"${num(p.y - oy)}\" x2=\"${num(q.x - ox)}\" y2=\"${num(q.y - oy)}\">$stops</linearGradient>\n"
    }
}

/** An SVG pattern for a fill: the same cell as the on-screen tile, turned by the angle around the box corner. */
private fun patternDef(b: RectF, fg: Long, p: PatternFill, id: String, ox: Float, oy: Float): String {
    val cell = p.cell()
    val c = num(cell)
    val t = maxOf(p.size * p.mark / 100f, 0.5f)
    val lo = (cell - t) / 2f
    val sb = StringBuilder()
    sb.append("<pattern id=\"@pat-$id\" patternUnits=\"userSpaceOnUse\" width=\"$c\" height=\"$c\" ")
    sb.append("patternTransform=\"translate(${num(b.left - ox)} ${num(b.top - oy)}) rotate(${num(p.angle)})\">")
    if (((p.bg shr 24) and 0xFFL) != 0L) {
        sb.append("<rect width=\"$c\" height=\"$c\" fill=\"${hex(p.bg)}\"${opacity(p.bg, "fill-opacity")}/>")
    }
    val ink = hex(fg)
    sb.append("<g${opacity(fg, "opacity")}>")
    when (p.kind) {
        PatternKind.Dots ->
            sb.append("<circle cx=\"${num(cell / 2f)}\" cy=\"${num(cell / 2f)}\" r=\"${num(t / 2f)}\" fill=\"$ink\"/>")
        PatternKind.Stripes ->
            sb.append("<rect x=\"0\" y=\"${num(lo)}\" width=\"$c\" height=\"${num(t)}\" fill=\"$ink\"/>")
        PatternKind.Grid -> {
            sb.append("<rect x=\"0\" y=\"${num(lo)}\" width=\"$c\" height=\"${num(t)}\" fill=\"$ink\"/>")
            sb.append("<rect x=\"${num(lo)}\" y=\"0\" width=\"${num(t)}\" height=\"${num(lo)}\" fill=\"$ink\"/>")
            sb.append("<rect x=\"${num(lo)}\" y=\"${num(lo + t)}\" width=\"${num(t)}\" height=\"${num(lo)}\" fill=\"$ink\"/>")
        }
        PatternKind.Checker -> {
            val h = num(cell / 2f)
            sb.append("<rect x=\"0\" y=\"0\" width=\"$h\" height=\"$h\" fill=\"$ink\"/>")
            sb.append("<rect x=\"$h\" y=\"$h\" width=\"$h\" height=\"$h\" fill=\"$ink\"/>")
        }
        PatternKind.Hatch -> {
            val d = StringBuilder()
            for (k in -1..1) {
                val x = k * cell
                d.append("M${num(x)} 0L${num(x + cell)} $c")
                d.append("M${num(x)} ${c}L${num(x + cell)} 0")
            }
            sb.append("<path d=\"$d\" fill=\"none\" stroke=\"$ink\" stroke-width=\"${num(t)}\"/>")
        }
    }
    sb.append("</g></pattern>\n")
    return sb.toString()
}

/** The join, cap and dash attributes of one border, each with a leading space. */
private fun svgStrokeExtras(bd: BorderLayer): String {
    val sb = StringBuilder()
    sb.append(
        when (bd.join) {
            JoinKind.Round -> " stroke-linejoin=\"round\""
            JoinKind.Miter -> " stroke-linejoin=\"miter\" stroke-miterlimit=\"${num(MITER_LIMIT)}\""
            JoinKind.Bevel -> " stroke-linejoin=\"bevel\""
        },
    )
    when (bd.cap) {
        CapKind.Butt -> {}
        CapKind.Round -> sb.append(" stroke-linecap=\"round\"")
        CapKind.Square -> sb.append(" stroke-linecap=\"square\"")
    }
    if (bd.dashed) sb.append(" stroke-dasharray=\"${num(bd.dash)} ${num(bd.gap)}\"")
    return sb.toString()
}

/** One SVG path per fill and per border, bottom layer first. */
private fun appearanceSvg(s: Shape, ap: Appearance, n: Int, r: RectF, defs: StringBuilder, body: StringBuilder) {
    val w = r.width()
    val h = r.height()
    val m = 2f * (ap.borders.maxOfOrNull { it.width * it.reachFactor() } ?: STROKE_WIDTH)
    val d = pathData(s.path, r.left, r.top)
    val rule = if (s.path.fillType == APath.FillType.EVEN_ODD) "evenodd" else "nonzero"
    val ruleAttr = if (rule == "evenodd") " fill-rule=\"evenodd\"" else ""
    val b = boundsOf(s.path)
    fun paintOf(color: Long, g: Gradient?, id: String): String {
        if (g == null) return hex(color)
        defs.append(gradientDef2(b, color, g, id, r.left, r.top))
        return "url(#@grad-$id)"
    }
    ap.fills.forEachIndexed { k, f ->
        val id = "$n-f$k"
        val pat = f.pattern
        val paint = if (pat != null) {
            defs.append(patternDef(b, f.color, pat, id, r.left, r.top))
            "url(#@pat-$id)"
        } else {
            paintOf(f.color, f.gradient, id)
        }
        val op = if (f.gradient == null && pat == null) opacity(f.color, "fill-opacity") else ""
        body.append("<path id=\"@shape-$id\" d=\"$d\"$ruleAttr fill=\"$paint\"$op/>\n")
    }
    ap.borders.forEachIndexed { k, bd ->
        val id = "$n-b$k"
        val paint = paintOf(bd.color, bd.gradient, id)
        val op = if (bd.gradient == null) opacity(bd.color, "stroke-opacity") else ""
        val head = "<path id=\"@shape-$id\" d=\"$d\" fill=\"none\" stroke=\"$paint\" "
        val extra = svgStrokeExtras(bd)
        when (bd.position) {
            PaintStyle.Center ->
                body.append(head + "stroke-width=\"${num(bd.width)}\"$extra$op/>\n")
            PaintStyle.Inside -> {
                defs.append("<clipPath id=\"@clip-$id\"><path d=\"$d\" clip-rule=\"$rule\"/></clipPath>\n")
                body.append(
                    head + "stroke-width=\"${num(bd.width * 2f)}\"$extra " +
                        "clip-path=\"url(#@clip-$id)\"$op/>\n",
                )
            }
            PaintStyle.Outside -> {
                val frame = "M${num(-m)} ${num(-m)}H${num(w + m)}V${num(h + m)}H${num(-m)}Z"
                defs.append("<clipPath id=\"@clip-$id\"><path d=\"$frame$d\" clip-rule=\"evenodd\"/></clipPath>\n")
                body.append(
                    head + "stroke-width=\"${num(bd.width * 2f)}\"$extra " +
                        "clip-path=\"url(#@clip-$id)\"$op/>\n",
                )
            }
            PaintStyle.Fill -> {}
        }
    }
}

private fun paintAppearance(c: Canvas, s: Shape, ap: Appearance, paint: Paint) {
    val b = boundsOf(s.path)
    for (f in ap.fills) {
        paint.style = Paint.Style.FILL
        paint.color = f.color.toInt()
        paint.shader = f.pattern?.let { patternShader(b, f.color, it) } ?: shaderFor(b, f.color, f.gradient)
        if (paint.shader != null) paint.alpha = 255
        c.drawPath(s.path, paint)
    }
    for (bd in ap.borders) {
        paint.style = Paint.Style.STROKE
        paint.color = bd.color.toInt()
        paint.shader = shaderFor(b, bd.color, bd.gradient)
        if (paint.shader != null) paint.alpha = 255
        paint.strokeCap = when (bd.cap) {
            CapKind.Butt -> Paint.Cap.BUTT
            CapKind.Round -> Paint.Cap.ROUND
            CapKind.Square -> Paint.Cap.SQUARE
        }
        paint.strokeJoin = when (bd.join) {
            JoinKind.Round -> Paint.Join.ROUND
            JoinKind.Miter -> Paint.Join.MITER
            JoinKind.Bevel -> Paint.Join.BEVEL
        }
        paint.strokeMiter = MITER_LIMIT
        paint.pathEffect = if (bd.dashed) DashPathEffect(floatArrayOf(bd.dash, bd.gap), 0f) else null
        when (bd.position) {
            PaintStyle.Center -> {
                paint.strokeWidth = bd.width
                c.drawPath(s.path, paint)
            }
            PaintStyle.Inside -> {
                paint.strokeWidth = bd.width * 2f
                c.save()
                c.clipPath(s.path)
                c.drawPath(s.path, paint)
                c.restore()
            }
            PaintStyle.Outside -> {
                paint.strokeWidth = bd.width * 2f
                c.save()
                c.clipOutPath(s.path)
                c.drawPath(s.path, paint)
                c.restore()
            }
            PaintStyle.Fill -> {}
        }
    }
    paint.shader = null
    paint.pathEffect = null
    paint.strokeCap = Paint.Cap.BUTT
    paint.strokeJoin = Paint.Join.ROUND
}
