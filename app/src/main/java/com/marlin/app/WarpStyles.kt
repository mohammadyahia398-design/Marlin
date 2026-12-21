package com.marlin.app

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

// Formulas ported from VectorCraft (crates/doc/src/live/warp.rs), MIT license: licenses/VECTORCRAFT-MIT.txt

/** First envelope style handled here; 1 to 5 are the ones in [envelope]. */
const val WARP_EXTRA_FIRST = 6

/**
 * Maps a point of the box, [x] and [y] in -1..1 (y down), by the extra warp [style] with bend [b]
 * in -1..1. [aspect] is the box height over its width. An unknown style leaves the point as it is.
 */
fun warpStylePoint(style: Int, b: Float, aspect: Float, x: Float, y: Float): Pair<Float, Float> {
    val pi = PI.toFloat()
    val t = (y + 1f) / 2f
    val par = 1f - x * x
    return when (style) {
        6 -> if (b > -1e-4f && b < 1e-4f) {
            x to y
        } else {
            val sweep = (if (b < 0f) -b else b) * pi
            val r0 = 2f / sweep
            val yy = (if (b > 0f) y else -y) * aspect
            val a = x / r0
            val r = max(r0 - yy, 0f)
            val ny = (r0 - r * cos(a)) / aspect
            r * sin(a) to if (b > 0f) ny else -ny
        }
        7 -> x to y + b * par * t
        8 -> x to y - b * par * (1f - t)
        9 -> x to y + b * par * y
        10 -> x * (1f - 0.5f * b * (1f - t)) to y + b * par * t
        11 -> x * (1f - 0.5f * b * t) to y - b * par * (1f - t)
        12 -> x to y * (1f + 0.5f * b * sin(0.75f * pi * (x + 1f)))
        13 -> x to y - b * (x + 1f) * (x + 1f) / 2f + b
        14 -> {
            val r2 = x * x + y * y
            val s = if (r2 < 1f) 1f + 0.5f * b * (1f - r2) else 1f
            x * s to y * s
        }
        15 -> x * (1f - 0.5f * b * (1f - y * y)) to y * (1f + 0.3f * b * par)
        else -> x to y
    }
}
