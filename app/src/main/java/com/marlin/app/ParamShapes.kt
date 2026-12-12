package com.marlin.app

import android.graphics.Path as APath
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

private val PARAM_TAU = 2.0 * Math.PI

private fun APath.pointAt(first: Boolean, x: Float, y: Float) {
    if (first) moveTo(x, y) else lineTo(x, y)
}

/**
 * A gear of [n] teeth: [r] to the tip, [depthPercent] of [r] deep, with an optional round hole
 * [holePercent] of [r] wide (0 = none). The first tooth points up.
 */
fun gearPath(n: Int, r: Float, depthPercent: Float, holePercent: Float, cx: Float, cy: Float): APath {
    val root = r * (1f - depthPercent / 100f)
    val step = PARAM_TAU / n
    val p = APath()
    var first = true
    // Per tooth: up the left flank, across the tip, down the right flank, then the middle of the gap.
    val marks = listOf(-0.30 to root, -0.17 to r, 0.17 to r, 0.30 to root, 0.5 to root)
    for (i in 0 until n) {
        val centre = -Math.PI / 2.0 + step * i
        for ((off, radius) in marks) {
            val ang = centre + step * off
            p.pointAt(first, cx + (radius * cos(ang)).toFloat(), cy + (radius * sin(ang)).toFloat())
            first = false
        }
    }
    p.close()
    if (holePercent > 0f) p.addCircle(cx, cy, r * holePercent / 100f, APath.Direction.CCW)
    return p
}

/** A crescent: a disc of radius [r] with a disc [cutPercent] of it removed, moved [shiftPercent] of [r] to the right. Null if nothing is left. */
fun crescentPath(r: Float, cutPercent: Float, shiftPercent: Float, cx: Float, cy: Float): APath? {
    val whole = APath()
    whole.addCircle(cx, cy, r, APath.Direction.CW)
    val bite = APath()
    bite.addCircle(cx + r * shiftPercent / 100f, cy, r * cutPercent / 100f, APath.Direction.CW)
    val out = APath()
    if (!out.op(whole, bite, APath.Op.DIFFERENCE) || out.isEmpty) return null
    return out
}

/** The superellipse |x/rx|^n + |y/ry|^n = 1: n = 2 is an ellipse, 4 a squircle, a large n a rounded square. */
fun squirclePath(rx: Float, ry: Float, n: Float, cx: Float, cy: Float): APath {
    val steps = 240
    val e = 2.0 / n
    val p = APath()
    for (k in 0 until steps) {
        val t = -Math.PI / 2.0 + PARAM_TAU * k / steps
        val c = cos(t)
        val s = sin(t)
        val x = (if (c < 0.0) -1.0 else 1.0) * abs(c).pow(e)
        val y = (if (s < 0.0) -1.0 else 1.0) * abs(s).pow(e)
        p.pointAt(k == 0, cx + (rx * x).toFloat(), cy + (ry * y).toFloat())
    }
    p.close()
    return p
}

/** A rosette of [n] round petals: [r] to the tips, the notches [depthPercent] of [r] lower. */
fun flowerPath(n: Int, r: Float, depthPercent: Float, cx: Float, cy: Float): APath {
    val steps = 360
    val low = 1.0 - depthPercent / 100.0
    val p = APath()
    for (k in 0 until steps) {
        val t = -Math.PI / 2.0 + PARAM_TAU * k / steps
        val wave = 0.5 + 0.5 * cos(n * (t + Math.PI / 2.0))
        val radius = r * (low + (1.0 - low) * wave)
        p.pointAt(k == 0, cx + (radius * cos(t)).toFloat(), cy + (radius * sin(t)).toFloat())
    }
    p.close()
    return p
}

/** A block arrow pointing right: [length] overall, a head [headWidth] wide and [headPercent] of the length long, a shaft [shaft] thick. */
fun arrowPath(length: Float, headWidth: Float, shaft: Float, headPercent: Float, cx: Float, cy: Float): APath {
    val left = cx - length / 2f
    val tip = cx + length / 2f
    val neck = tip - length * headPercent / 100f
    val s = shaft / 2f
    val h = headWidth / 2f
    val p = APath()
    p.moveTo(left, cy - s)
    p.lineTo(neck, cy - s)
    p.lineTo(neck, cy - h)
    p.lineTo(tip, cy)
    p.lineTo(neck, cy + h)
    p.lineTo(neck, cy + s)
    p.lineTo(left, cy + s)
    p.close()
    return p
}

/** A plus sign [size] across, its arms [arm] thick. */
fun plusPath(size: Float, arm: Float, cx: Float, cy: Float): APath {
    val h = size / 2f
    val a = arm / 2f
    val p = APath()
    p.moveTo(cx - a, cy - h)
    p.lineTo(cx + a, cy - h)
    p.lineTo(cx + a, cy - a)
    p.lineTo(cx + h, cy - a)
    p.lineTo(cx + h, cy + a)
    p.lineTo(cx + a, cy + a)
    p.lineTo(cx + a, cy + h)
    p.lineTo(cx - a, cy + h)
    p.lineTo(cx - a, cy + a)
    p.lineTo(cx - h, cy + a)
    p.lineTo(cx - h, cy - a)
    p.lineTo(cx - a, cy - a)
    p.close()
    return p
}
