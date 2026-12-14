package com.marlin.app

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream
import android.graphics.Path as APath

/** Biggest picture read from a brush file, in bytes. */
private const val BRUSH_PIC_MAX = 25_000_000

/** Biggest side a brush picture is decoded at; bigger ones are shrunk while decoding. */
private const val BRUSH_PIC_SIDE = 1024

private fun isZip(b: ByteArray) = b.size > 4 && b[0] == 0x50.toByte() && b[1] == 0x4B.toByte()

private fun isPicture(b: ByteArray) =
    b.size > 8 && ((b[0] == 0x89.toByte() && b[1] == 0x50.toByte()) || (b[0] == 0xFF.toByte() && b[1] == 0xD8.toByte()))

private fun decodePicture(bytes: ByteArray): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    if (bounds.outWidth < 2 || bounds.outHeight < 2) return null
    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / sample > BRUSH_PIC_SIDE) sample *= 2
    val o = BitmapFactory.Options().apply { inSampleSize = sample }
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, o)
}

/** Every picture inside a zip, as (entry name, bytes); stops reading when the total is too big. */
private fun zipPictures(bytes: ByteArray): List<Pair<String, ByteArray>> {
    val out = ArrayList<Pair<String, ByteArray>>()
    var total = 0
    ZipInputStream(ByteArrayInputStream(bytes)).use { z ->
        while (true) {
            val e = z.nextEntry ?: break
            if (e.isDirectory) continue
            val name = e.name
            if (!name.lowercase().let { it.endsWith(".png") || it.endsWith(".jpg") || it.endsWith(".jpeg") }) continue
            val buf = java.io.ByteArrayOutputStream()
            val chunk = ByteArray(16384)
            while (true) {
                val n = z.read(chunk)
                if (n < 0) break
                total += n
                if (total > BRUSH_PIC_MAX) return out
                buf.write(chunk, 0, n)
            }
            out.add(name to buf.toByteArray())
        }
    }
    return out
}

/** How many brushes a Procreate set holds: one Shape.png per brush. */
fun brushShapeCount(files: List<Pair<String, ByteArray>>): Int =
    files.count { it.first.substringAfterLast('/').equals("Shape.png", ignoreCase = true) }

/** The brush's shape picture: Shape.png of the first brush, else the first picture that is not a grain or a thumbnail. */
private fun pickShape(files: List<Pair<String, ByteArray>>): ByteArray? {
    files.firstOrNull { it.first.substringAfterLast('/').equals("Shape.png", ignoreCase = true) }?.let { return it.second }
    return files.firstOrNull {
        val n = it.first.lowercase()
        !n.contains("grain") && !n.contains("quicklook") && !n.contains("thumb")
    }?.second
}

/** True when most of the visible pixels are dark, so the light pixels are the stamp (a white shape on black). */
private fun stampIsLight(src: Bitmap): Boolean {
    val w = src.width
    val h = src.height
    val px = IntArray(w * h)
    src.getPixels(px, 0, w, 0, 0, w, h)
    var sum = 0L
    var n = 0L
    var i = 0
    val step = maxOf(1, px.size / 20000)
    while (i < px.size) {
        val c = px[i]
        if ((c ushr 24) >= 128) {
            sum += (((c shr 16) and 0xFF) * 299 + ((c shr 8) and 0xFF) * 587 + (c and 0xFF) * 114) / 1000
            n++
        }
        i += step
    }
    return n > 0 && sum / n < 128
}

/**
 * A vector pattern from a brush file: a PNG/JPG stamp, or a Procreate .brush/.brushset (a zip; the
 * Shape.png of the first brush). The picture is traced into one path in picture pixels (holes kept).
 * Returns the path and a note for the user, or null with a reason in the note. Slow: call off the main thread.
 */
fun brushPatternFromFile(ctx: android.content.Context, bytes: ByteArray): Pair<APath?, String> {
    val pic: ByteArray
    var note = ""
    if (isZip(bytes)) {
        val files = try {
            zipPictures(bytes)
        } catch (e: Exception) {
            return null to ctx.getString(R.string.brush_t_01)
        }
        val count = brushShapeCount(files)
        pic = pickShape(files) ?: return null to ctx.getString(R.string.brush_t_02)
        if (count > 1) note = ctx.getString(R.string.brush_took_first, count)
    } else if (isPicture(bytes)) {
        pic = bytes
    } else {
        return null to ctx.getString(R.string.brush_t_03)
    }
    val bmp = try {
        decodePicture(pic)
    } catch (e: Exception) {
        null
    } ?: return null to ctx.getString(R.string.brush_t_04)
    val light = stampIsLight(bmp)
    for (invert in listOf(light, !light)) {
        val cs = try {
            traceBitmap(bmp, TraceOptions(threshold = 128, tolerance = 1.2f, minArea = 6f, smooth = true, invert = invert), 0f, 0f, 1f)
        } catch (e: Exception) {
            null
        }
        if (!cs.isNullOrEmpty()) return contoursToPath(cs, APath.FillType.EVEN_ODD) to note
    }
    return null to ctx.getString(R.string.brush_t_05)
}
