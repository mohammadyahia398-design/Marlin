package com.marlin.app

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import androidx.core.content.FileProvider
import java.io.File
import kotlin.concurrent.thread
import kotlin.math.roundToInt

private const val SHARE_SIDE = 2048

/** Sends the visible drawing as PNG (on white), SVG or PDF to whatever app the user picks. */
fun shareDrawing(ctx: Context, editor: Editor, format: String = "png") {
    val shapes = editor.artShapes
    val main = Handler(Looper.getMainLooper())
    thread {
        try {
            val (file, mime) = when (format) {
                "svg" -> {
                    val svg = buildSvg(shapes, true) ?: return@thread
                    val f = File(File(ctx.cacheDir, "share").apply { mkdirs() }, "Marlin.svg")
                    f.writeText(svg, Charsets.UTF_8)
                    f to "image/svg+xml"
                }
                "pdf" -> {
                    val f = File(File(ctx.cacheDir, "share").apply { mkdirs() }, "Marlin.pdf")
                    val ok = f.outputStream().use { writeShareablePdf(shapes, it) }
                    if (!ok) return@thread
                    f to "application/pdf"
                }
                else -> {
                    val r = exportRect(shapes, true) ?: return@thread
                    // The longer side is capped, so a tall narrow drawing stays a sane size.
                    val width = (SHARE_SIDE * minOf(1f, r.width() / r.height())).roundToInt().coerceAtLeast(1)
                    val bmp = renderPng(shapes, width, crop = true, transparent = false) ?: return@thread
                    val f = File(File(ctx.cacheDir, "share").apply { mkdirs() }, "Marlin.png")
                    f.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
                    bmp.recycle()
                    f to "image/png"
                }
            }
            val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.share", file)
            val send = Intent(Intent.ACTION_SEND).apply {
                type = mime
                putExtra(Intent.EXTRA_STREAM, uri)
                clipData = ClipData.newRawUri(null, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            main.post { ctx.startActivity(Intent.createChooser(send, ctx.getString(R.string.share_t_01))) }
        } catch (e: Throwable) {
            main.post { editor.message = ctx.getString(R.string.share_t_02) }
        }
    }
}
