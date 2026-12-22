package com.marlin.app

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.layer.GraphicsLayer

/**
 * The live eyedropper: a ring around the finger wearing the color under it. It lies over the canvas,
 * outside the recorded layer, so it never samples itself.
 */
@Composable
fun EyedropperOverlay(editor: Editor, canvas: GraphicsLayer, modifier: Modifier = Modifier) {
    // A new picture of the canvas whenever what it shows changes.
    LaunchedEffect(editor.scale, editor.offset, editor.viewAngle, editor.shapes) {
        editor.dropShot = null
        // Two frames: the layer must have recorded the new view.
        withFrameNanos { }
        withFrameNanos { }
        // A hardware bitmap has no readable pixels, so it is copied.
        editor.dropShot = canvas.toImageBitmap().asAndroidBitmap().copy(android.graphics.Bitmap.Config.ARGB_8888, false)
        editor.dropAt?.let { editor.dropColor = editor.sampleShot(it) }
    }
    Canvas(modifier) {
        val at = editor.dropAt ?: return@Canvas
        val c = editor.dropColor ?: return@Canvas
        val radius = Dimens.dropRadius.toPx()
        val band = Dimens.dropBand.toPx()
        val line = Dimens.hairline.toPx()
        drawCircle(Color(c.toInt()), radius, at, style = Stroke(band))
        // Both a light and a dark edge, so the ring shows on any color.
        for (side in listOf(-1f, 1f)) {
            val edge = radius + side * (band / 2 + line / 2)
            drawCircle(Palette.white, edge, at, style = Stroke(line))
            drawCircle(Palette.black, edge + side * line, at, style = Stroke(line))
        }
    }
}
