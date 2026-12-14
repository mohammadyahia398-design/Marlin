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

/** How many pages the PDF has, or null with a reason in the note. Call off the main thread. */
fun pdfPageCount(ctx: Context, uri: Uri): Pair<Int?, String> {
    return try {
        val fd = ctx.contentResolver.openFileDescriptor(uri, "r") ?: return Pair(null, ctx.getString(R.string.pdf_t_01))
        try {
            if (fd.statSize > PDF_MAX_BYTES) return Pair(null, ctx.getString(R.string.pdf_t_02))
            val renderer = PdfRenderer(fd)
            try {
                val n = renderer.pageCount
                if (n < 1) Pair(null, ctx.getString(R.string.pdf_t_03)) else Pair(n, "")
            } finally {
                renderer.close()
            }
        } finally {
            fd.close()
        }
    } catch (e: Throwable) {
        Pair(null, ctx.getString(R.string.pdf_t_04))
    }
}

/**
 * Page [page] (counted from 0) of a PDF traced into vector outlines (dark ink on white, holes kept), sized to fit
 * the board. Returns the outlines and a note for the user, or null with a reason in the note. Slow: call off the main thread.
 */
fun pdfPageContours(ctx: Context, uri: Uri, page: Int = 0): Pair<List<Contour>?, String> {
    val bmp: Bitmap = try {
        val fd = ctx.contentResolver.openFileDescriptor(uri, "r") ?: return null to ctx.getString(R.string.pdf_t_01)
        try {
            if (fd.statSize > PDF_MAX_BYTES) return null to ctx.getString(R.string.pdf_t_02)
            val renderer = PdfRenderer(fd)
            try {
                if (renderer.pageCount < 1) return null to ctx.getString(R.string.pdf_t_03)
                if (page !in 0 until renderer.pageCount) return null to ctx.getString(R.string.pdf_t_05)
                val pg = renderer.openPage(page)
                try {
                    val k = PDF_SIDE.toFloat() / maxOf(pg.width, pg.height).coerceAtLeast(1)
                    val w = (pg.width * k).toInt().coerceAtLeast(2)
                    val h = (pg.height * k).toInt().coerceAtLeast(2)
                    val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                    b.eraseColor(Color.WHITE)
                    pg.render(b, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    b
                } finally {
                    pg.close()
                }
            } finally {
                renderer.close()
            }
        } finally {
            fd.close()
        }
    } catch (e: Throwable) {
        return null to ctx.getString(R.string.pdf_t_04)
    }
    val k = ARTBOARD / maxOf(bmp.width, bmp.height)
    val ox = (ARTBOARD - bmp.width * k) / 2f
    val oy = (ARTBOARD - bmp.height * k) / 2f
    val cs = try {
        traceBitmap(bmp, TraceOptions(threshold = 128, tolerance = 1.5f, minArea = 12f, smooth = true, invert = false), ox, oy, k)
    } catch (e: Throwable) {
        null
    }
    if (cs.isNullOrEmpty()) return null to ctx.getString(R.string.pdf_t_06)
    return cs to ctx.getString(R.string.pdf_page_n, page + 1)
}
