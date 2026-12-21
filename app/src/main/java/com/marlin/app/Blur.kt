package com.marlin.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import java.io.ByteArrayOutputStream
import java.nio.IntBuffer
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * A Gaussian blur of art. Neighbouring shapes of one layer with an equal value are blurred as one picture,
 * so their colors run into each other. [sigma] is in canvas units, [angle] in degrees; [stretch] 0..100
 * takes the blur from even in all directions to a motion blur along [angle]. [hard] keeps the outlines sharp.
 */
data class ShapeBlur(val group: Long, val sigma: Float, val angle: Float, val stretch: Float, val hard: Boolean)

/** How far a soft blur spills over the outline. */
fun blurReach(b: ShapeBlur?): Float = if (b == null || b.hard) 0f else b.sigma * 3f

/** The blurred picture; [rect] is where it goes on a canvas turned by the blur angle. */
class BlurImage(val bitmap: Bitmap, val rect: RectF, val angle: Float)

private const val BLUR_MAX_PX = 768f
private const val BLUR_TARGET_PX = 6f
private const val BLUR_CACHE = 24

private val cache = object : LinkedHashMap<List<Shape>, BlurImage>(32, 0.75f, true) {
    override fun removeEldestEntry(eldest: MutableMap.MutableEntry<List<Shape>, BlurImage>?): Boolean = size > BLUR_CACHE
}

/** [run] drawn and blurred, shared by the screen and every export; null when there is nothing to draw. */
@Synchronized
fun blurImage(run: List<Shape>): BlurImage? {
    cache[run]?.let { return it }
    val blur = run.firstOrNull()?.blur ?: return null
    val turn = android.graphics.Matrix().apply { setRotate(-blur.angle) }
    val area = RectF()
    for (s in run) {
        val path = android.graphics.Path(s.path)
        path.transform(turn)
        val r = RectF()
        path.computeBounds(r, true)
        val out = exportReach(s.copy(blur = null))
        r.inset(-out - 1f, -out - 1f)
        area.union(r)
    }
    if (area.isEmpty) return null
    area.inset(-blur.sigma * 3f, -blur.sigma * 3f)
    val k = min(min(BLUR_TARGET_PX / max(blur.sigma, 0.1f), 2f), BLUR_MAX_PX / max(area.width(), area.height()))
    val w = max(1, ceil(area.width() * k).toInt())
    val h = max(1, ceil(area.height() * k).toInt())
    val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val c = Canvas(bitmap)
    c.scale(k, k)
    c.translate(-area.left, -area.top)
    c.rotate(-blur.angle)
    paintShapes(c, run.map { it.copy(blur = null, clips = emptyList()) })
    // Raw pixels are premultiplied, which is what a blur has to average.
    val px = IntArray(w * h)
    bitmap.copyPixelsToBuffer(IntBuffer.wrap(px))
    val sharp = if (blur.hard) px.copyOf() else null
    val sx = blur.sigma * k
    boxBlur(px, w, h, sx, true)
    boxBlur(px, w, h, sx * (1f - blur.stretch / 100f), false)
    if (sharp != null) {
        for (i in px.indices) px[i] = keepEdge(px[i], sharp[i] ushr 24)
    }
    bitmap.copyPixelsFromBuffer(IntBuffer.wrap(px))
    val made = BlurImage(bitmap, RectF(area.left, area.top, area.left + w / k, area.top + h / k), blur.angle)
    cache[run] = made
    return made
}

/** The blurred color at the sharp art's own opacity [alpha]. */
private fun keepEdge(blurred: Int, alpha: Int): Int {
    val a = blurred ushr 24
    if (alpha == 0 || a == 0) return 0
    var out = alpha shl 24
    for (shift in 0..16 step 8) out = out or (min(alpha, ((blurred ushr shift) and 255) * alpha / a) shl shift)
    return out
}

/** Three box passes along rows or columns, close to a Gaussian of [sigma] pixels. */
private fun boxBlur(px: IntArray, w: Int, h: Int, sigma: Float, rows: Boolean) {
    val radius = ((sigma * 3f * sqrt(2f * PI.toFloat()) / 4f + 0.5f).toInt()) / 2
    if (radius < 1) return
    val length = if (rows) w else h
    val lines = if (rows) h else w
    val step = if (rows) 1 else w
    val line = IntArray(length)
    val span = radius * 2 + 1
    for (n in 0 until lines) {
        val start = if (rows) n * w else n
        repeat(3) {
            for (i in 0 until length) line[i] = px[start + i * step]
            var c0 = 0
            var c1 = 0
            var c2 = 0
            var c3 = 0
            fun add(i: Int, sign: Int) {
                if (i < 0 || i >= length) return
                val v = line[i]
                c0 += sign * (v and 255)
                c1 += sign * ((v ushr 8) and 255)
                c2 += sign * ((v ushr 16) and 255)
                c3 += sign * (v ushr 24)
            }
            for (i in 0..radius) add(i, 1)
            for (i in 0 until length) {
                px[start + i * step] = (c0 / span) or ((c1 / span) shl 8) or ((c2 / span) shl 16) or ((c3 / span) shl 24)
                add(i + radius + 1, 1)
                add(i - radius, -1)
            }
        }
    }
}

/** Draws the blurred [run] on [c], in canvas units, at [alpha]. */
fun paintBlur(c: Canvas, run: List<Shape>, alpha: Float = 1f) {
    val image = blurImage(run) ?: return
    val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
    paint.alpha = Math.round(alpha * 255f)
    val mix = run.first().mix
    if (mix != MixMode.Normal) paint.blendMode = mix.platform
    c.save()
    c.rotate(image.angle)
    c.drawBitmap(image.bitmap, null, image.rect, paint)
    c.restore()
}

/** The blurred [run] as an SVG image element, moved by the export origin. */
fun blurSvg(run: List<Shape>, left: Float, top: Float): String {
    val image = blurImage(run) ?: return ""
    val bytes = ByteArrayOutputStream()
    image.bitmap.compress(Bitmap.CompressFormat.PNG, 100, bytes)
    val data = android.util.Base64.encodeToString(bytes.toByteArray(), android.util.Base64.NO_WRAP)
    val r = image.rect
    val mix = run.first().mix
    val style = if (mix == MixMode.Normal) "" else "style=\"mix-blend-mode:${mix.css}\" "
    return "<image x=\"${r.left}\" y=\"${r.top}\" width=\"${r.width()}\" height=\"${r.height()}\" preserveAspectRatio=\"none\" $style" +
        "transform=\"translate(${-left} ${-top}) rotate(${image.angle})\" href=\"data:image/png;base64,$data\"/>\n"
}

/** The shapes from [from] on that are blurred together with it. */
fun blurRun(shapes: List<Shape>, from: Int): List<Shape> {
    val first = shapes[from]
    var end = from + 1
    while (end < shapes.size && shapes[end].blur == first.blur && shapes[end].layer == first.layer) end++
    return shapes.subList(from, end).toList()
}
