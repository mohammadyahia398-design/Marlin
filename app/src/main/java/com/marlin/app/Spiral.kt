package com.marlin.app

import android.graphics.Path as APath
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

private const val SPIRAL_KAPPA = 0.5522847498

/**
 * Open spiral with [turns] revolutions (0.25 to 50), [divergence] radial growth power
 * (0.05 to 20; 1 = even spacing) and [innerPercent] of the outer radius at the centre end (0 to 99).
 * Moved from vectorcraft `spiral_configured` (geom/src/shapes.rs): same steps, handles and clamps.
 * The path starts at the centre end and winds out to ([cx] + r, [cy]) side.
 */
fun spiralPath(
    cx: Float,
    cy: Float,
    radius: Float,
    turns: Float,
    divergence: Float,
    innerPercent: Float,
    clockwise: Boolean,
): APath {
    val tau = 2.0 * PI
    val t = turns.toDouble().coerceIn(0.25, 50.0)
    val div = divergence.toDouble().coerceIn(0.05, 20.0)
    val innerFrac = (innerPercent / 100.0).coerceIn(0.0, 0.99)
    val rOuter = maxOf(kotlin.math.abs(radius.toDouble()), 0.01)
    val rInner = rOuter * innerFrac
    val steps = (t * 4.0).let { Math.round(it).toInt() }.coerceIn(1, 200)
    val dir = if (clockwise) 1.0 else -1.0
    val totalAngle = dir * t * tau
    val dTheta = (t * tau) / steps
    val k = if (dTheta > 1e-6) SPIRAL_KAPPA / dTheta else SPIRAL_KAPPA
    val px = DoubleArray(steps + 1)
    val py = DoubleArray(steps + 1)
    val ix = DoubleArray(steps + 1)
    val iy = DoubleArray(steps + 1)
    val ox = DoubleArray(steps + 1)
    val oy = DoubleArray(steps + 1)
    for (i in 0..steps) {
        val u = i.toDouble() / steps
        val theta = u * totalAngle
        val f = if (u <= 0.0) 0.0 else u.pow(div)
        val r = rInner + (rOuter - rInner) * f
        val x = cx + r * cos(theta)
        val y = cy + r * sin(theta)
        val drDu = when {
            u > 1e-9 -> (rOuter - rInner) * div * u.pow(div - 1.0)
            kotlin.math.abs(div - 1.0) < 1e-9 -> rOuter - rInner
            else -> 0.0
        }
        val dx = (drDu * cos(theta) - r * sin(theta) * totalAngle) * (k / steps)
        val dy = (drDu * sin(theta) + r * cos(theta) * totalAngle) * (k / steps)
        px[i] = x
        py[i] = y
        ix[i] = if (i == 0) x else x - dx
        iy[i] = if (i == 0) y else y - dy
        ox[i] = if (i == steps) x else x + dx
        oy[i] = if (i == steps) y else y + dy
    }
    val path = APath()
    path.moveTo(px[0].toFloat(), py[0].toFloat())
    for (i in 1..steps) {
        path.cubicTo(
            ox[i - 1].toFloat(), oy[i - 1].toFloat(),
            ix[i].toFloat(), iy[i].toFloat(),
            px[i].toFloat(), py[i].toFloat(),
        )
    }
    return path
}
