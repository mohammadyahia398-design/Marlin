package com.marlin.app

import android.graphics.RectF
import android.graphics.Path as APath

/** Plain rectangle of [w] by [h] around the centre ([cx], [cy]). */
fun rectanglePath(w: Float, h: Float, cx: Float, cy: Float): APath {
    val p = APath()
    p.addRect(cx - w / 2f, cy - h / 2f, cx + w / 2f, cy + h / 2f, APath.Direction.CW)
    return p
}

/** Ellipse with horizontal radius [rx] and vertical radius [ry] around ([cx], [cy]). */
fun ellipsePath(rx: Float, ry: Float, cx: Float, cy: Float): APath {
    val p = APath()
    p.addOval(RectF(cx - rx, cy - ry, cx + rx, cy + ry), APath.Direction.CW)
    return p
}

/**
 * A pie slice when [innerPercent] is 0, otherwise a curved band (an arc with thickness).
 * Angles are in degrees: 0 points right and positive turns clockwise. [sweep] is 1 to 359.
 */
fun sectorPath(
    r: Float,
    innerPercent: Float,
    start: Float,
    sweep: Float,
    cx: Float,
    cy: Float,
): APath {
    val outer = RectF(cx - r, cy - r, cx + r, cy + r)
    val p = APath()
    if (innerPercent <= 0f) {
        p.moveTo(cx, cy)
        p.arcTo(outer, start, sweep, false)
        p.close()
        return p
    }
    val ri = r * innerPercent / 100f
    val inner = RectF(cx - ri, cy - ri, cx + ri, cy + ri)
    p.arcTo(outer, start, sweep, true)
    p.arcTo(inner, start + sweep, -sweep, false)
    p.close()
    return p
}
