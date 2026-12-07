package com.marlin.app

import android.graphics.Matrix
import androidx.compose.ui.geometry.Offset

/**
 * Opacity mask, ported from vectorcraft (`OpacityMask` in `doc/src/node/opacity.rs`, `mask_value`
 * in `render/src/blobs.rs`): the luminance of the mask [art] sets the opacity of the shape it is on
 * (white = opaque). [clip] hides what lies outside the art (it counts as black); off, the outside
 * stays visible (white). [invert] flips the luminance. The art is a shape in world coordinates.
 */
data class OpacityMask(val art: Shape, val clip: Boolean = true, val invert: Boolean = false) {
    fun moved(d: Offset) = copy(art = art.moved(d))

    fun transformed(m: Matrix) = copy(art = transformInPlace(art, m, false))
}

/** vectorcraft's MASK_LUM weights. */
private val LUM = floatArrayOf(0.2126f, 0.7152f, 0.0722f)

/**
 * A 4x5 color matrix that puts the luminance of a color into its alpha (or one minus it), for the
 * mask layer drawn over the shape with DstIn.
 */
fun maskMatrix(invert: Boolean): FloatArray = floatArrayOf(
    0f, 0f, 0f, 0f, 0f,
    0f, 0f, 0f, 0f, 0f,
    0f, 0f, 0f, 0f, 0f,
    if (invert) -LUM[0] else LUM[0], if (invert) -LUM[1] else LUM[1], if (invert) -LUM[2] else LUM[2], 0f,
    if (invert) 255f else 0f,
)
