package com.marlin.app

import android.graphics.Matrix
import android.graphics.RectF
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.StrokeJoin
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.roundToInt

private val FtColor = Palette.blue

enum class FtHandle { TL, T, TR, R, BR, B, BL, L, Rot }

/** A corner of the transform box (a held press there flips the uniform mode). */
val FtHandle.isCorner: Boolean get() = this == FtHandle.TL || this == FtHandle.TR || this == FtHandle.BR || this == FtHandle.BL

/** What a drag anywhere on the canvas does to the selection. */
enum class SpinMode { Off, Rotate, Scale }

/** A transform from a drag, and whether it scales evenly or only turns. */
class FtResult(val m: Matrix, val uniform: Boolean, val rotating: Boolean, val deg: Float = 0f)

/**
 * True when [p] (box frame) lies just outside a corner of [b]: farther than [inner] from it, no
 * farther than [outer], and outside the box. Ported from VectorCraft's in_rotate_zone: a press
 * there turns the selection about its center.
 */
fun inRotateZone(b: RectF, p: Offset, inner: Float, outer: Float): Boolean {
    if (b.contains(p.x, p.y)) return false
    for (c in listOf(Offset(b.left, b.top), Offset(b.right, b.top), Offset(b.right, b.bottom), Offset(b.left, b.bottom))) {
        val d = (p - c).getDistance()
        if (d > inner && d <= outer) return true
    }
    return false
}

/** [p] turned by [deg] degrees about the origin (the box frame of a turned shape). */
fun turnPoint(p: Offset, deg: Float): Offset {
    val r = Math.toRadians(deg.toDouble())
    val c = cos(r).toFloat()
    val s = sin(r).toFloat()
    return Offset(p.x * c - p.y * s, p.x * s + p.y * c)
}

/** A matrix worked out in the turned box frame, as it acts on world points. */
fun turnedMatrix(m: Matrix, deg: Float): Matrix {
    val out = Matrix()
    out.setRotate(deg)
    out.preConcat(m)
    out.preRotate(-deg)
    return out
}

/** Where handle [h] sits on [b]; [rotWorld] is how far the turn handle floats off the bottom right corner (the top right one when [rotTop]), along each side. */
fun ftPoint(b: RectF, h: FtHandle, rotWorld: Float, rotTop: Boolean = false): Offset = when (h) {
    FtHandle.TL -> Offset(b.left, b.top)
    FtHandle.T -> Offset(b.centerX(), b.top)
    FtHandle.TR -> Offset(b.right, b.top)
    FtHandle.R -> Offset(b.right, b.centerY())
    FtHandle.BR -> Offset(b.right, b.bottom)
    FtHandle.B -> Offset(b.centerX(), b.bottom)
    FtHandle.BL -> Offset(b.left, b.bottom)
    FtHandle.L -> Offset(b.left, b.centerY())
    FtHandle.Rot -> Offset(b.right + rotWorld, if (rotTop) b.top - rotWorld else b.bottom + rotWorld)
}

private fun safeScale(v: Float): Float {
    val sign = if (v < 0f) -1f else 1f
    return sign * abs(v).coerceIn(0.02f, 50f)
}

/**
 * The matrix for dragging handle [h] of box [b] to the world point [p]. Corners scale from the
 * opposite corner, edges stretch one way from the opposite edge (or lean it when [shear]), and
 * the rotation handle turns about the center. [ratio] keeps the proportions and snaps turns to 15 degrees.
 */
fun freeTransformMatrix(b: RectF, h: FtHandle, p: Offset, shear: Boolean, ratio: Boolean, rotWorld: Float, turned: Float = 0f, rotTop: Boolean = false, grab: Offset? = null): FtResult? {
    val cx = b.centerX()
    val cy = b.centerY()
    val m = Matrix()
    if (h == FtHandle.Rot) {
        val start = grab ?: ftPoint(b, h, rotWorld, rotTop)
        var deg = Math.toDegrees((atan2(p.y - cy, p.x - cx) - atan2(start.y - cy, start.x - cx)).toDouble()).toFloat()
        if (ratio) deg = (((turned + deg) / 15f).roundToInt() * 15f) - turned
        m.setRotate(deg, cx, cy)
        return FtResult(m, false, true, deg)
    }
    val hp = ftPoint(b, h, 0f)
    val px = when (h) {
        FtHandle.TL, FtHandle.L, FtHandle.BL -> b.right
        FtHandle.TR, FtHandle.R, FtHandle.BR -> b.left
        else -> cx
    }
    val py = when (h) {
        FtHandle.TL, FtHandle.T, FtHandle.TR -> b.bottom
        FtHandle.BL, FtHandle.B, FtHandle.BR -> b.top
        else -> cy
    }
    val dx = hp.x - px
    val dy = hp.y - py
    var sx = 1f
    var sy = 1f
    when (h) {
        FtHandle.TL, FtHandle.TR, FtHandle.BR, FtHandle.BL -> {
            if (abs(dx) < 0.001f || abs(dy) < 0.001f) return null
            sx = (p.x - px) / dx
            sy = (p.y - py) / dy
            if (ratio) {
                val f = ((p.x - px) * dx + (p.y - py) * dy) / (dx * dx + dy * dy)
                sx = f
                sy = f
            }
        }
        FtHandle.L, FtHandle.R -> {
            if (abs(dx) < 0.001f) return null
            if (shear) {
                val k = ((p.y - hp.y) / dx).coerceIn(-3f, 3f)
                m.setSkew(0f, k, px, py)
                return FtResult(m, false, false)
            }
            sx = (p.x - px) / dx
            sy = if (ratio) sx else 1f
        }
        FtHandle.T, FtHandle.B -> {
            if (abs(dy) < 0.001f) return null
            if (shear) {
                val k = ((p.x - hp.x) / dy).coerceIn(-3f, 3f)
                m.setSkew(k, 0f, px, py)
                return FtResult(m, false, false)
            }
            sy = (p.y - py) / dy
            sx = if (ratio) sy else 1f
        }
        FtHandle.Rot -> return null
    }
    sx = safeScale(sx)
    sy = safeScale(sy)
    m.setScale(sx, sy, px, py)
    return FtResult(m, abs(sx - sy) < 0.001f, false)
}

/**
 * Applies [r] to a shape. Circles and lines stay what they are for an even scale or a turn,
 * a square only for an even scale; anything else becomes a free-form shape.
 */
fun ftShape(s: Shape, r: FtResult): Shape {
    val evenOrTurn = r.uniform || r.rotating
    return when (s.kind) {
        ShapeKind.Circle, ShapeKind.Line ->
            if (evenOrTurn) transformInPlace(s, r.m, false) else transformedCopy(s.id, s, r.m)
        else -> transformInPlace(s, r.m, r.uniform && !r.rotating)
    }
}

/**
 * The selection box in the Canva style: one thin line of one color; small white round handles with
 * a very light shadow at the corners, no rim; small white capsules on the sides; and a tiny white
 * bracket with a rounded bend outside the bottom right corner to turn the shape.
 * The box is turned by [angle] degrees about the origin, as the shape was.
 */
fun DrawScope.drawFreeTransform(editor: Editor, s: Float, rotatePx: Float, touch: Float = 1f) {
    val b = editor.transformBox() ?: return
    val angle = editor.boxAngle
    val rotWorld = rotatePx / s
    val rotTop = editor.rotTop(rotatePx)
    val v = if (rotTop) -1f else 1f
    val thin = Dimens.pad4.toPx() * 0.75f / s
    // A very light shadow: the white handles stay visible over a white artboard.
    val shade = Palette.shade.copy(alpha = Palette.shade.alpha * 0.5f)
    val lift = Dimens.pad4.toPx() / s
    // The shadow falls straight down on the screen, whatever the box is turned to.
    val drop = turnPoint(Offset(0f, lift), -angle)
    val corner = Dimens.pad8.toPx() * 0.7f * touch / s
    val longHalf = Dimens.pad8.toPx() * 0.7f * touch / s
    val shortHalf = Dimens.pad4.toPx() * 0.7f * touch / s
    rotate(angle, Offset.Zero) {
        drawRect(FtColor, Offset(b.left, b.top), Size(b.width(), b.height()), style = Stroke(width = thin))
        for (h in FtHandle.entries) {
            val c = ftPoint(b, h, rotWorld, rotTop)
            when (h) {
                FtHandle.TL, FtHandle.TR, FtHandle.BR, FtHandle.BL -> {
                    drawCircle(shade, radius = corner + lift, center = c + drop)
                    drawCircle(shade, radius = corner + lift * 0.5f, center = c)
                    drawCircle(Palette.white, radius = corner, center = c)
                }
                FtHandle.T, FtHandle.B, FtHandle.L, FtHandle.R -> {
                    val flat = h == FtHandle.T || h == FtHandle.B
                    val w = (if (flat) longHalf else shortHalf) * 2f
                    val t = (if (flat) shortHalf else longHalf) * 2f
                    val tl = Offset(c.x - w / 2f, c.y - t / 2f)
                    val round = CornerRadius(shortHalf, shortHalf)
                    drawRoundRect(shade, tl + drop, Size(w, t), round)
                    drawRoundRect(Palette.white, tl, Size(w, t), round)
                }
                FtHandle.Rot -> {
                    val rad = Dimens.pad4.toPx() * touch / s
                    val leg = Dimens.pad8.toPx() * 0.75f * touch / s
                    val k = rad * 0.4477f
                    fun bracket(shift: Offset): Path {
                        val p = Path()
                        p.moveTo(c.x + shift.x, c.y - v * (leg + rad) + shift.y)
                        p.lineTo(c.x + shift.x, c.y - v * rad + shift.y)
                        p.cubicTo(
                            c.x + shift.x, c.y - v * k + shift.y,
                            c.x - k + shift.x, c.y + shift.y,
                            c.x - rad + shift.x, c.y + shift.y,
                        )
                        p.lineTo(c.x - leg - rad + shift.x, c.y + shift.y)
                        return p
                    }
                    val line = Dimens.pad4.toPx() * 1.25f * touch / s
                    drawPath(bracket(drop), shade, style = Stroke(width = line + lift, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    drawPath(bracket(Offset.Zero), Palette.white, style = Stroke(width = line, cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
            }
        }
    }
}
