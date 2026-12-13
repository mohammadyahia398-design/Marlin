package com.marlin.app

import android.graphics.Bitmap
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.luminance

/** The reference picture of the open project, for the color window. */
val LocalPicture = compositionLocalOf<ImageBitmap?> { null }

private const val SAMPLE_SIDE = 64
private const val COLOR_COUNT = 5

/** How far apart two picked colors must be, as a squared RGB distance. */
private const val APART = 48 * 48

private fun apart(a: Long, b: Long): Boolean {
    val r = ((a shr 16) and 0xFF) - ((b shr 16) and 0xFF)
    val g = ((a shr 8) and 0xFF) - ((b shr 8) and 0xFF)
    val bl = (a and 0xFF) - (b and 0xFF)
    return r * r + g * g + bl * bl >= APART
}

/** Up to five main colors of [image], the most common first; clear pixels do not count. */
fun mainColors(image: ImageBitmap): List<Long> {
    val source = image.asAndroidBitmap()
    val longest = maxOf(source.width, source.height)
    val w = (source.width * SAMPLE_SIDE / longest).coerceAtLeast(1)
    val h = (source.height * SAMPLE_SIDE / longest).coerceAtLeast(1)
    val small = Bitmap.createScaledBitmap(source, w, h, true)
    val pixels = IntArray(w * h)
    small.getPixels(pixels, 0, w, 0, 0, w, h)
    // Colors that share the top four bits of each channel are counted together and averaged.
    val bins = HashMap<Int, LongArray>()
    for (p in pixels) {
        if ((p ushr 24) < 128) continue
        val r = (p shr 16) and 0xFF
        val g = (p shr 8) and 0xFF
        val b = p and 0xFF
        val bin = bins.getOrPut(((r shr 4) shl 8) or ((g shr 4) shl 4) or (b shr 4)) { LongArray(4) }
        bin[0]++
        bin[1] += r.toLong()
        bin[2] += g.toLong()
        bin[3] += b.toLong()
    }
    val out = mutableListOf<Long>()
    for (bin in bins.values.sortedByDescending { it[0] }) {
        val n = bin[0]
        val color = 0xFF000000L or ((bin[1] / n) shl 16) or ((bin[2] / n) shl 8) or (bin[3] / n)
        if (out.all { apart(it, color) }) out.add(color)
        if (out.size == COLOR_COUNT) break
    }
    return out
}

/** The WCAG contrast ratio of two opaque colors, 1 to 21. */
fun contrastRatio(a: Color, b: Color): Float {
    val x = a.luminance()
    val y = b.luminance()
    return (maxOf(x, y) + 0.05f) / (minOf(x, y) + 0.05f)
}
