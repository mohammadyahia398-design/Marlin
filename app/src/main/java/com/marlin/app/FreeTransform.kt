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
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.roundToInt

private val FtColor = Color(0xFF2563EB)

enum class FtHandle { TL, T, TR, R, BR, B, BL, L, Rot }

/** What a drag anywhere on the canvas does to the selection. */
enum class SpinMode { Off, Rotate, Scale }

/** A transform from a drag, and whether it scales evenly or only turns. */
class FtResult(val m: Matrix, val uniform: Boolean, val rotating: Boolean)

/** Where handle [h] sits on [b]; [rotWorld] is how far the rotation handle floats below the box. */
fun ftPoint(b: RectF, h: FtHandle, rotWorld: Float): Offset = when (h) {
    FtHandle.TL -> Offset(b.left, b.top)
    FtHandle.T -> Offset(b.centerX(), b.top)
    FtHandle.TR -> Offset(b.right, b.top)
    FtHandle.R -> Offset(b.right, b.centerY())
    FtHandle.BR -> Offset(b.right, b.bottom)
    FtHandle.B -> Offset(b.centerX(), b.bottom)
    FtHandle.BL -> Offset(b.left, b.bottom)
    FtHandle.L -> Offset(b.left, b.centerY())
    FtHandle.Rot -> Offset(b.centerX(), b.bottom + rotWorld)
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
fun freeTransformMatrix(b: RectF, h: FtHandle, p: Offset, shear: Boolean, ratio: Boolean, rotWorld: Float): FtResult? {
    val cx = b.centerX()
    val cy = b.centerY()
    val m = Matrix()
    if (h == FtHandle.Rot) {
        val start = ftPoint(b, h, rotWorld)
        var deg = Math.toDegrees((atan2(p.y - cy, p.x - cx) - atan2(start.y - cy, start.x - cx)).toDouble()).toFloat()
        if (ratio) deg = (deg / 15f).roundToInt() * 15f
        m.setRotate(deg, cx, cy)
        return FtResult(m, false, true)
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
 * The selection box in the Canva style: one thin line of one color; white round handles with a
 * colored rim and a soft shadow at the corners; small white capsules on the sides; and a round
 * turn handle with a turning arrow under the box.
 */
fun DrawScope.drawFreeTransform(editor: Editor, s: Float, rotatePx: Float, touch: Float = 1f) {
    val b = editor.transformBox() ?: return
    val rotWorld = rotatePx / s
    val thin = Dimens.pad2.toPx() * 0.75f / s
    val shade = Color(0x33000000)
    val lift = Dimens.pad2.toPx() / s
    drawRect(FtColor, Offset(b.left, b.top), Size(b.width(), b.height()), style = Stroke(width = thin))
    val corner = Dimens.pad8.toPx() * touch / s
    val longHalf = Dimens.pad12.toPx() * touch / s
    val shortHalf = Dimens.pad4.toPx() * touch / s
    val turn = Dimens.pad12.toPx() * touch / s
    for (h in FtHandle.entries) {
        val c = ftPoint(b, h, rotWorld)
        when (h) {
            FtHandle.TL, FtHandle.TR, FtHandle.BR, FtHandle.BL -> {
                drawCircle(shade, radius = corner + lift, center = Offset(c.x, c.y + lift))
                drawCircle(Color.White, radius = corner, center = c)
                drawCircle(FtColor, radius = corner, center = c, style = Stroke(width = thin * 1.5f))
            }
            FtHandle.T, FtHandle.B, FtHandle.L, FtHandle.R -> {
                val flat = h == FtHandle.T || h == FtHandle.B
                val w = (if (flat) longHalf else shortHalf) * 2f
                val t = (if (flat) shortHalf else longHalf) * 2f
                val tl = Offset(c.x - w / 2f, c.y - t / 2f)
                val round = CornerRadius(shortHalf, shortHalf)
                drawRoundRect(shade, Offset(tl.x, tl.y + lift), Size(w, t), round)
                drawRoundRect(Color.White, tl, Size(w, t), round)
                drawRoundRect(FtColor, tl, Size(w, t), round, style = Stroke(width = thin * 1.5f))
            }
            FtHandle.Rot -> {
                drawCircle(shade, radius = turn + lift, center = Offset(c.x, c.y + lift))
                drawCircle(Color.White, radius = turn, center = c)
                drawCircle(FtColor, radius = turn, center = c, style = Stroke(width = thin * 1.5f))
                val ar = turn * 0.5f
                drawArc(
                    FtColor,
                    startAngle = -60f,
                    sweepAngle = 280f,
                    useCenter = false,
                    topLeft = Offset(c.x - ar, c.y - ar),
                    size = Size(ar * 2f, ar * 2f),
                    style = Stroke(width = thin * 1.5f, cap = StrokeCap.Round),
                )
                val th = Math.toRadians(220.0).toFloat()
                val e = Offset(c.x + ar * cos(th), c.y + ar * sin(th))
                val d = Offset(-sin(th), cos(th))
                val n = Offset(-d.y, d.x)
                val k = ar * 0.7f
                val head = Path()
                head.moveTo(e.x + d.x * k, e.y + d.y * k)
                head.lineTo(e.x + n.x * k * 0.7f, e.y + n.y * k * 0.7f)
                head.lineTo(e.x - n.x * k * 0.7f, e.y - n.y * k * 0.7f)
                head.close()
                drawPath(head, FtColor)
            }
        }
    }
}
