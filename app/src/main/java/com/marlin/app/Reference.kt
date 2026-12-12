package com.marlin.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.File
import java.io.IOException

/** Each project keeps its own picture and placement; the first (migrated) project keeps the old names. */
private fun suffix(slot: String) = if (slot.isEmpty() || slot == ProjectStore.LEGACY) "" else "-$slot"

private fun imageFile(ctx: Context, slot: String) = File(ctx.filesDir, "reference${suffix(slot)}.img")

private fun prefsName(slot: String) = "reference${suffix(slot)}"

/** Gives a copied project its own copy of the picture and its placement. */
fun copyReference(ctx: Context, from: String, to: String) {
    try {
        val src = imageFile(ctx, from)
        if (src.exists()) src.copyTo(imageFile(ctx, to), overwrite = true)
    } catch (e: Exception) {
        // The copy simply has no picture.
    }
    val old = ctx.getSharedPreferences(prefsName(from), Context.MODE_PRIVATE).all
    val edit = ctx.getSharedPreferences(prefsName(to), Context.MODE_PRIVATE).edit().clear()
    for ((k, v) in old) {
        when (v) {
            is Float -> edit.putFloat(k, v)
            is Int -> edit.putInt(k, v)
            is Long -> edit.putLong(k, v)
            is Boolean -> edit.putBoolean(k, v)
            is String -> edit.putString(k, v)
        }
    }
    edit.apply()
}

/** Removes a deleted project's picture and placement. */
fun deleteReference(ctx: Context, slot: String) {
    imageFile(ctx, slot).delete()
    File(ctx.filesDir, "reference${suffix(slot)}.img.tmp").delete()
    ctx.getSharedPreferences(prefsName(slot), Context.MODE_PRIVATE).edit().clear().apply()
}
private const val MAX_BYTES = 30_000_000L
private const val MAX_SIDE = 2048

/**
 * A picture shown under the drawing to trace over. It is never exported. A private copy and its
 * placement are kept, so it comes back after the app is closed.
 */
class Reference(private val slot: String = "") {
    var image by mutableStateOf<ImageBitmap?>(null)
        private set

    /** Percent of the size that fits the artboard. */
    var size by mutableFloatStateOf(100f)
        private set

    /** Center on the artboard. */
    var x by mutableFloatStateOf(ARTBOARD / 2f)
        private set
    var y by mutableFloatStateOf(ARTBOARD / 2f)
        private set

    /** Percent; 0 hides the picture. */
    var opacity by mutableFloatStateOf(40f)
        private set

    fun place(ctx: Context, newSize: Float, newX: Float, newY: Float, newOpacity: Float) {
        size = newSize.coerceIn(5f, 1000f)
        x = newX.coerceIn(-ARTBOARD, ARTBOARD * 2f)
        y = newY.coerceIn(-ARTBOARD, ARTBOARD * 2f)
        opacity = newOpacity.coerceIn(0f, 100f)
        ctx.getSharedPreferences(prefsName(slot), Context.MODE_PRIVATE).edit()
            .putFloat("size", size).putFloat("x", x).putFloat("y", y).putFloat("opacity", opacity)
            .apply()
    }

    /** The opaque color of the picture at the board point [p]; null outside it, where it is clear, or while hidden. */
    fun colorAt(p: Offset): Long? {
        val img = image ?: return null
        if (opacity <= 0f) return null
        val k = ARTBOARD / maxOf(img.width, img.height) * size / 100f
        val px = ((p.x - (x - img.width * k / 2f)) / k).toInt()
        val py = ((p.y - (y - img.height * k / 2f)) / k).toInt()
        if (px < 0 || py < 0 || px >= img.width || py >= img.height) return null
        val c = try {
            img.asAndroidBitmap().getPixel(px, py)
        } catch (e: Exception) {
            return null
        }
        if ((c ushr 24) == 0) return null
        return 0xFF000000L or (c.toLong() and 0xFFFFFFL)
    }

    fun show(bitmap: Bitmap) {
        image = bitmap.asImageBitmap()
    }

    fun restorePlacement(ctx: Context) {
        val p = ctx.getSharedPreferences(prefsName(slot), Context.MODE_PRIVATE)
        size = p.getFloat("size", 100f)
        x = p.getFloat("x", ARTBOARD / 2f)
        y = p.getFloat("y", ARTBOARD / 2f)
        opacity = p.getFloat("opacity", 40f)
    }

    fun remove(ctx: Context) {
        image = null
        imageFile(ctx, slot).delete()
    }
}

private fun decode(file: File): Bitmap =
    ImageDecoder.decodeBitmap(ImageDecoder.createSource(file)) { decoder, info, _ ->
        // A software bitmap, no larger than the artboard ever needs.
        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        val side = maxOf(info.size.width, info.size.height)
        if (side > MAX_SIDE) {
            decoder.setTargetSize(
                (info.size.width.toLong() * MAX_SIDE / side).toInt().coerceAtLeast(1),
                (info.size.height.toLong() * MAX_SIDE / side).toInt().coerceAtLeast(1),
            )
        }
    }

/** Reads a picked picture to use once (not saved as the reference); null when it cannot be read. Call off the main thread. */
fun decodePicked(ctx: Context, uri: Uri): Bitmap? {
    val temp = File(ctx.cacheDir, "placed.img.tmp")
    return try {
        val input = ctx.contentResolver.openInputStream(uri) ?: throw IOException("no stream")
        input.use { from ->
            temp.outputStream().use { to ->
                val buffer = ByteArray(65536)
                var total = 0L
                while (true) {
                    val n = from.read(buffer)
                    if (n < 0) break
                    total += n
                    if (total > MAX_BYTES) throw IOException("too large")
                    to.write(buffer, 0, n)
                }
            }
        }
        decode(temp)
    } catch (e: Throwable) {
        null
    } finally {
        temp.delete()
    }
}

/** Copies the picked picture into the app; null when it cannot be read. Call off the main thread. */
fun importReference(ctx: Context, uri: Uri, slot: String): Bitmap? {
    val temp = File(ctx.filesDir, "reference${suffix(slot)}.img.tmp")
    return try {
        val input = ctx.contentResolver.openInputStream(uri) ?: throw IOException("no stream")
        input.use { from ->
            temp.outputStream().use { to ->
                val buffer = ByteArray(65536)
                var total = 0L
                while (true) {
                    val n = from.read(buffer)
                    if (n < 0) break
                    total += n
                    if (total > MAX_BYTES) throw IOException("too large")
                    to.write(buffer, 0, n)
                }
            }
        }
        val bitmap = decode(temp)
        if (!temp.renameTo(imageFile(ctx, slot))) throw IOException("not saved")
        bitmap
    } catch (e: Throwable) {
        temp.delete()
        null
    }
}

private fun renderFirstPage(fd: ParcelFileDescriptor): Bitmap {
    val renderer = PdfRenderer(fd)
    try {
        if (renderer.pageCount < 1) throw IOException("empty")
        val page = renderer.openPage(0)
        try {
            val k = MAX_SIDE.toFloat() / maxOf(page.width, page.height).coerceAtLeast(1)
            val w = (page.width * k).toInt().coerceAtLeast(1)
            val h = (page.height * k).toInt().coerceAtLeast(1)
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            bmp.eraseColor(android.graphics.Color.WHITE)
            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            return bmp
        } finally {
            page.close()
        }
    } finally {
        renderer.close()
    }
}

/** The first page of a PDF as the picture (a raster copy, not vector); null when it cannot be read. Call off the main thread. */
fun importPdfReference(ctx: Context, uri: Uri, slot: String): Bitmap? {
    val temp = File(ctx.filesDir, "reference${suffix(slot)}.img.tmp")
    return try {
        val fd = ctx.contentResolver.openFileDescriptor(uri, "r") ?: throw IOException("no stream")
        val bitmap = try {
            if (fd.statSize > MAX_BYTES) throw IOException("too large")
            renderFirstPage(fd)
        } finally {
            fd.close()
        }
        temp.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        if (!temp.renameTo(imageFile(ctx, slot))) throw IOException("not saved")
        bitmap
    } catch (e: Throwable) {
        temp.delete()
        null
    }
}

/** The picture kept from last time, if any. Call off the main thread. */
fun storedReference(ctx: Context, slot: String): Bitmap? {
    val file = imageFile(ctx, slot)
    return try {
        if (file.exists()) decode(file) else null
    } catch (e: Throwable) {
        null
    }
}
