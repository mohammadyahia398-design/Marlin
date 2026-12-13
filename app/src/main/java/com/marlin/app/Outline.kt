package com.marlin.app

import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember

/** «إنشاء حد»: an outline shape behind the selection, shown live while the numbers change. */
@Composable
fun CreateOutlineDialog(editor: Editor, onClose: () -> Unit) {
    DisposableEffect(Unit) { onDispose { editor.clearGridPreview() } }
    NumberDialog(
        title = stringResource(R.string.dlg_create_outline),
        labels = listOf(
            stringResource(R.string.field_104),
            stringResource(R.string.field_105),
            stringResource(R.string.field_106),
        ),
        initial = listOf("16", "0", "0"),
        onOk = { v ->
            onClose()
            editor.addCreatedOutline(v)
        },
        onCancel = onClose,
        onChange = { editor.previewCreatedOutline(it) },
    )
}

/** True when the picture has clear pixels, so its shape is the opaque part. */
private fun hasClearPixels(bmp: android.graphics.Bitmap): Boolean {
    val w = bmp.width
    val h = bmp.height
    val step = maxOf(1, maxOf(w, h) / 200)
    var clear = 0
    var total = 0
    var y = 0
    while (y < h) {
        var x = 0
        while (x < w) {
            total++
            if ((bmp.getPixel(x, y) ushr 24) < 128) clear++
            x += step
        }
        y += step
    }
    return total > 0 && clear * 50 > total
}

/**
 * Traces a picture into outlines centered on the board. [v]: mode (0 auto, 1 opaque shape,
 * 2 dark parts, 3 light parts), threshold, tolerance, smallest area, size in percent of the board.
 * Call off the main thread.
 */
fun traceForPlacement(bmp: android.graphics.Bitmap, v: List<Float>): List<Contour>? {
    val soft = if (bmp.config == android.graphics.Bitmap.Config.HARDWARE) bmp.copy(android.graphics.Bitmap.Config.ARGB_8888, false) else bmp
    if (soft == null || v.size < 5) return null
    val k = ARTBOARD / maxOf(soft.width, soft.height) * v[4].coerceIn(5f, 300f) / 100f
    val ox = ARTBOARD / 2f - soft.width * k / 2f
    val oy = ARTBOARD / 2f - soft.height * k / 2f
    val dark = v[1].toInt().coerceIn(0, 255)
    val tol = v[2].coerceIn(0.5f, 5f)
    val area = v[3].coerceAtLeast(0f)
    // A threshold of 256 takes every opaque pixel whatever its color: the picture's silhouette.
    fun silhouette() = traceBitmap(soft, TraceOptions(256, tol, area, true, false), ox, oy, k)
    fun parts(invert: Boolean) = traceBitmap(soft, TraceOptions(dark, tol, area, true, invert), ox, oy, k)
    return when (v[0].toInt()) {
        1 -> silhouette()
        2 -> parts(false)
        3 -> parts(true)
        else -> if (hasClearPixels(soft)) silhouette() else parts(false) ?: parts(true)
    }
}

/** «إضافة صورة وتحويلها»: the picked picture becomes an ordinary shape; the trace shows live. */
@Composable
fun PlaceImageDialog(
    editor: Editor,
    bmp: android.graphics.Bitmap,
    onCancel: () -> Unit,
    onApply: (List<Float>) -> Unit,
) {
    val main = remember { android.os.Handler(android.os.Looper.getMainLooper()) }
    val version = remember { intArrayOf(0) }
    DisposableEffect(Unit) {
        onDispose {
            version[0]++
            editor.clearGridPreview()
        }
    }
    NumberDialog(
        title = stringResource(R.string.dlg_place_image),
        labels = listOf(
            stringResource(R.string.field_100),
            stringResource(R.string.field_101),
            stringResource(R.string.field_102),
            stringResource(R.string.field_65),
            stringResource(R.string.field_103),
        ),
        initial = listOf("0", "128", "1.5", "12", "60"),
        onOk = onApply,
        onCancel = onCancel,
        onChange = { v ->
            val mine = ++version[0]
            if (v == null) {
                editor.previewTraced(null)
            } else {
                kotlin.concurrent.thread {
                    val cs = try {
                        traceForPlacement(bmp, v)
                    } catch (e: Throwable) {
                        null
                    }
                    main.post { if (mine == version[0]) editor.previewTraced(cs) }
                }
            }
        },
    )
}
