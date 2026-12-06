package com.marlin.app

import androidx.compose.ui.geometry.Offset
import kotlin.math.abs

enum class GoldenMode(val label: String) {
    Off("ذهبية"),
    Lines("✓ ذهبية: خطوط"),
    Circles("✓ ذهبية: دوائر"),
    Both("✓ ذهبية: الكل");

    val lines: Boolean get() = this == Lines || this == Both
    val circles: Boolean get() = this == Circles || this == Both
}

private const val PHI = 1.618034f

/** Golden cuts of the board (and of their larger part), plus the middle. */
val GoldenLines: FloatArray = floatArrayOf(
    ARTBOARD / (PHI * PHI * PHI),
    ARTBOARD / (PHI * PHI),
    ARTBOARD / 2f,
    ARTBOARD / PHI,
    ARTBOARD - ARTBOARD / (PHI * PHI * PHI),
)

/** Circles around the middle, each smaller than the one before by the golden ratio. */
val GoldenRadii: FloatArray = FloatArray(5) { i ->
    var r = ARTBOARD * 0.45f
    repeat(i) { r /= PHI }
    r
}

/** Shift that puts the closest of [values] on a golden line, with that line. */
fun goldenPull(values: FloatArray, tol: Float): Pair<Float, Float>? {
    var best: Pair<Float, Float>? = null
    for (v in values) {
        for (line in GoldenLines) {
            val d = line - v
            val current = best
            if (abs(d) <= tol && (current == null || abs(d) < abs(current.first))) best = d to line
        }
    }
    return best
}

/** The nearest point on a golden circle within [tol] of [p]. */
fun goldenCirclePoint(p: Offset, tol: Float): Offset? {
    val c = Offset(ARTBOARD / 2f, ARTBOARD / 2f)
    val d = p - c
    val len = d.getDistance()
    if (len < 0.001f) return null
    val r = GoldenRadii.minByOrNull { abs(it - len) } ?: return null
    return if (abs(r - len) <= tol) c + d * (r / len) else null
}
