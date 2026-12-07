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

/** Sends the visible drawing as a PNG on white to whatever app the user picks. */
fun shareDrawing(ctx: Context, editor: Editor) {
    val shapes = editor.visibleShapes
    val main = Handler(Looper.getMainLooper())
    thread {
        try {
            val r = exportRect(shapes, true) ?: return@thread
            // The longer side is capped, so a tall narrow drawing stays a sane size.
            val width = (SHARE_SIDE * minOf(1f, r.width() / r.height())).roundToInt().coerceAtLeast(1)
            val bmp = renderPng(shapes, width, crop = true, transparent = false) ?: return@thread
            val dir = File(ctx.cacheDir, "share").apply { mkdirs() }
            val file = File(dir, "Marlin.png")
            file.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            bmp.recycle()
            val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.share", file)
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                clipData = ClipData.newRawUri(null, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            main.post { ctx.startActivity(Intent.createChooser(send, "مشاركة")) }
        } catch (e: Throwable) {
            main.post { editor.message = "تعذّرت المشاركة" }
        }
    }
}
