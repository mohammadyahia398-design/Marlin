package com.marlin.app

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ShaderBrush
import kotlin.math.max
import kotlin.math.roundToInt
import android.graphics.Canvas as ACanvas

/** The marks a pattern fill repeats. */
enum class PatternKind(val labelRes: Int) {
    Dots(R.string.pattern_dots),
    Stripes(R.string.pattern_stripes),
    Grid(R.string.pattern_grid),
    Checker(R.string.pattern_checker),
    Hatch(R.string.pattern_hatch),
}

const val PATTERN_SIZE_MIN = 4f
const val PATTERN_SIZE_MAX = 200f
const val PATTERN_MARK_MIN = 5f
const val PATTERN_MARK_MAX = 90f

/**
 * A fill made of one repeated cell. The marks take the color of the fill layer; [bg] is the
 * color behind them (alpha 0 = none). [size] is the cell side, [mark] is the thickness of a
 * mark in percent of the cell, and [angle] turns the whole pattern around the shape's corner.
 */
data class PatternFill(
    val kind: PatternKind = PatternKind.Dots,
    val bg: Long = 0L,
    val size: Float = 24f,
    val mark: Float = 40f,
    val angle: Float = 0f,
)

/** The side of the repeating tile in drawing units; a checker repeats every two squares. */
fun PatternFill.cell(): Float = if (kind == PatternKind.Checker) size * 2f else size

private fun tilePx(p: PatternFill): Int {
    val px = (p.cell() * 4f).roundToInt().coerceIn(16, 512)
    return (px / 2) * 2
}

private val tiles = object : LinkedHashMap<String, Bitmap>(16, 0.75f, true) {
    override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Bitmap>?): Boolean = size > 24
}

private fun makeTile(p: PatternFill, fg: Long, px: Int): Bitmap {
    val s = px.toFloat()
    // Mark thickness in tile pixels: [size] * [mark] percent, scaled from drawing units.
    val t = max(p.size * p.mark / 100f * s / p.cell(), 1f)
    // Marks are drawn opaque on their own layer, so where they cross the fill alpha is not doubled.
    val marks = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
    val c = ACanvas(marks)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    paint.color = (fg and 0x00FFFFFFL).toInt() or (0xFF shl 24)
    paint.style = Paint.Style.FILL
    val lo = (s - t) / 2f
    val hi = (s + t) / 2f
    when (p.kind) {
        PatternKind.Dots -> c.drawCircle(s / 2f, s / 2f, t / 2f, paint)
        PatternKind.Stripes -> c.drawRect(0f, lo, s, hi, paint)
        PatternKind.Grid -> {
            c.drawRect(0f, lo, s, hi, paint)
            c.drawRect(lo, 0f, hi, lo, paint)
            c.drawRect(lo, hi, hi, s, paint)
        }
        PatternKind.Checker -> {
            c.drawRect(0f, 0f, s / 2f, s / 2f, paint)
            c.drawRect(s / 2f, s / 2f, s, s, paint)
        }
        PatternKind.Hatch -> {
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = t
            var d = -s
            while (d <= s) {
                c.drawLine(d, 0f, d + s, s, paint)
                c.drawLine(d, s, d + s, 0f, paint)
                d += s
            }
        }
    }
    val out = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
    val oc = ACanvas(out)
    if (((p.bg shr 24) and 0xFFL) != 0L) oc.drawColor(p.bg.toInt())
    val layer = Paint(Paint.FILTER_BITMAP_FLAG)
    layer.alpha = ((fg shr 24) and 0xFFL).toInt()
    oc.drawBitmap(marks, 0f, 0f, layer)
    marks.recycle()
    return out
}

/** The tile shader of [p] for a shape whose outline box is [r]; the pattern starts at its top-left corner. */
fun patternShader(r: RectF, fg: Long, p: PatternFill): Shader {
    val px = tilePx(p)
    val key = "${p.kind.name}|$fg|${p.bg}|$px|${p.mark}|${p.size}"
    val bmp = synchronized(tiles) { tiles.getOrPut(key) { makeTile(p, fg, px) } }
    val shader = BitmapShader(bmp, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
    val k = p.cell() / px
    val m = Matrix()
    m.setScale(k, k)
    m.postRotate(p.angle)
    m.postTranslate(r.left, r.top)
    shader.setLocalMatrix(m)
    return shader
}

fun patternBrush(r: RectF, fg: Long, p: PatternFill): Brush = ShaderBrush(patternShader(r, fg, p))
