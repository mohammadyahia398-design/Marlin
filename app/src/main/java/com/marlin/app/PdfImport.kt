package com.marlin.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri

/** Biggest PDF read, in bytes. */
private const val PDF_MAX_BYTES = 30_000_000L

/** The page is drawn at this many pixels on its long side before tracing. */
private const val PDF_SIDE = 1200

/**
 * The first page of a PDF traced into vector outlines (dark ink on white, holes kept), sized to fit the board.
 * Returns the outlines and a note for the user, or null with a reason in the note. Slow: call off the main thread.
 */
fun pdfPageContours(ctx: Context, uri: Uri): Pair<List<Contour>?, String> {
    val bmp: Bitmap = try {
        val fd = ctx.contentResolver.openFileDescriptor(uri, "r") ?: return null to "تعذّر فتح PDF"
        try {
            if (fd.statSize > PDF_MAX_BYTES) return null to "ملف PDF أكبر من 30 ميجابايت"
            val renderer = PdfRenderer(fd)
            try {
                if (renderer.pageCount < 1) return null to "ملف PDF فارغ"
                val page = renderer.openPage(0)
                try {
                    val k = PDF_SIDE.toFloat() / maxOf(page.width, page.height).coerceAtLeast(1)
                    val w = (page.width * k).toInt().coerceAtLeast(2)
                    val h = (page.height * k).toInt().coerceAtLeast(2)
                    val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                    b.eraseColor(Color.WHITE)
                    page.render(b, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    b
                } finally {
                    page.close()
                }
            } finally {
                renderer.close()
            }
        } finally {
            fd.close()
        }
    } catch (e: Throwable) {
        return null to "تعذّر قراءة PDF"
    }
    val k = ARTBOARD / maxOf(bmp.width, bmp.height)
    val ox = (ARTBOARD - bmp.width * k) / 2f
    val oy = (ARTBOARD - bmp.height * k) / 2f
    val cs = try {
        traceBitmap(bmp, TraceOptions(threshold = 128, tolerance = 1.5f, minArea = 12f, smooth = true, invert = false), ox, oy, k)
    } catch (e: Throwable) {
        null
    }
    if (cs.isNullOrEmpty()) return null to "لم يُنتج التتبع شيئًا: الصفحة بلا حبر داكن"
    return cs to "الصفحة الأولى"
}
