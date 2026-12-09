package com.marlin.app

import androidx.compose.ui.geometry.Offset
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import android.graphics.Path as APath

private const val FLARE_CLEAR: Long = 0x00FFE9A8L

private fun disc(cx: Float, cy: Float, r: Float): APath {
    val p = APath()
    p.addCircle(cx, cy, r, APath.Direction.CW)
    return p
}

/**
 * Lens flare, back to front: a soft halo, a star of rays, a row of rings along [angle] (degrees),
 * and a bright core. [rays] is rounded up to an even number so the star stays centered.
 */
fun flareShapes(
    cx: Float,
    cy: Float,
    core: Float,
    halo: Float,
    rays: Int,
    rayLen: Float,
    rings: Int,
    spread: Float,
    angle: Float,
    newId: () -> Long,
): List<Shape> {
    val out = ArrayList<Shape>()
    val haloFade = Gradient(true, FLARE_CLEAR, 0f, listOf(GradStop(0.65f, FLARE_CLEAR)))
    out.add(customShape(newId(), disc(cx, cy, halo), PaintStyle.Fill, 0xCCFFE9A8, haloFade).copy(name = "هالة"))
    val n = (rays + rays % 2).coerceAtLeast(2)
    val star = APath()
    star.fillType = APath.FillType.WINDING
    val half = (core * 0.25f).coerceAtLeast(1f)
    for (k in 0 until n) {
        // Opposite rays share a length, so the star's bounds stay centered on the flare.
        val len = rayLen * if ((k % (n / 2)) % 2 == 0) 1f else 0.55f
        val a = 2.0 * PI * k / n
        val dx = cos(a).toFloat()
        val dy = sin(a).toFloat()
        star.moveTo(cx - dy * half, cy + dx * half)
        star.lineTo(cx + dx * len, cy + dy * len)
        star.lineTo(cx + dy * half, cy - dx * half)
        star.close()
    }
    val rayFade = Gradient(true, FLARE_CLEAR, 0f, listOf(GradStop(0.7f, FLARE_CLEAR)))
    out.add(customShape(newId(), star, PaintStyle.Fill, 0xE6FFF3C4, rayFade).copy(name = "أشعة"))
    val rad = Math.toRadians(angle.toDouble())
    val ux = cos(rad).toFloat()
    val uy = sin(rad).toFloat()
    val tints = longArrayOf(0x66FFC39A, 0x5AAEE0FF, 0x66FFE9A8, 0x55E6B8FF)
    for (i in 0 until rings) {
        val t = 0.3f + 0.7f * (i + 1) / rings
        val r = core * (0.5f + 0.35f * ((i * 3) % 4))
        val x = cx + ux * spread * t
        val y = cy + uy * spread * t
        out.add(customShape(newId(), disc(x, y, r), PaintStyle.Fill, tints[i % tints.size]).copy(name = "حلقة ${i + 1}"))
    }
    out.add(customShape(newId(), disc(cx, cy, core), PaintStyle.Fill, 0xFFFFFFFF).copy(name = "قلب"))
    return out
}
