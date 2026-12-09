package com.marlin.app

import androidx.compose.ui.geometry.Offset

/** One export area drawn with the slice tool, in artboard pixels. */
data class SliceArea(val left: Float, val top: Float, val right: Float, val bottom: Float) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top

    fun contains(p: Offset): Boolean = p.x >= left && p.x <= right && p.y >= top && p.y <= bottom

    companion object {
        fun of(a: Offset, b: Offset) = SliceArea(minOf(a.x, b.x), minOf(a.y, b.y), maxOf(a.x, b.x), maxOf(a.y, b.y))
    }
}

/** The smallest slice kept, and the most slices at once. */
const val SLICE_MIN = 8f
const val SLICE_MAX = 50
