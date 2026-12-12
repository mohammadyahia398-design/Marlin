package com.marlin.app

import android.graphics.Path as APath
import android.graphics.PathMeasure
import android.graphics.RectF
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.Path as CPath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.input.KeyboardType
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** One closed contour of the selection, as points centred on the origin (the longest side is 1). */
private class Scene3DContour(val xs: FloatArray, val ys: FloatArray)

/** The selection outline flattened for the 3D scene; [size] is the longest side in artboard units. */
private class Scene3DFlat(val contours: List<Scene3DContour>, val size: Float)

/** A contour seen through the camera: screen points and depths of its front ring (f) and back ring (b). */
private class Scene3DRing(
    val fx: FloatArray, val fy: FloatArray, val fz: FloatArray,
    val bx: FloatArray, val by: FloatArray, val bz: FloatArray,
)

/** The side quad between point [i] and the next on [ring]; [depth] is larger the nearer it is. */
private class Scene3DWall(val ring: Scene3DRing, val i: Int, val depth: Float)

private const val SCENE_STEPS = 80f
private const val SCENE_MAX_CONTOURS = 60
private const val SCENE_RIBS = 24

private fun flattenForScene(path: APath): Scene3DFlat? {
    val box = RectF()
    path.computeBounds(box, true)
    val size = maxOf(box.width(), box.height())
    if (size <= 0f) return null
    val cx = box.centerX()
    val cy = box.centerY()
    val step = size / SCENE_STEPS
    val pm = PathMeasure(path, false)
    val pos = FloatArray(2)
    val out = ArrayList<Scene3DContour>()
    do {
        val len = pm.length
        if (len > 0f && out.size < SCENE_MAX_CONTOURS) {
            val n = (len / step).toInt().coerceIn(8, 240)
            val xs = FloatArray(n)
            val ys = FloatArray(n)
            for (i in 0 until n) {
                pm.getPosTan(len * i / n, pos, null)
                xs[i] = (pos[0] - cx) / size
                ys[i] = (pos[1] - cy) / size
            }
            out.add(Scene3DContour(xs, ys))
        }
    } while (pm.nextContour())
    return if (out.isEmpty()) null else Scene3DFlat(out, size)
}

/** One face of the solid as a path; even-odd, so the holes stay open. */
private fun sceneFace(path: CPath, rings: List<Scene3DRing>, front: Boolean) {
    path.reset()
    path.fillType = PathFillType.EvenOdd
    for (r in rings) {
        val xs = if (front) r.fx else r.bx
        val ys = if (front) r.fy else r.by
        path.moveTo(xs[0], ys[0])
        for (i in 1 until xs.size) path.lineTo(xs[i], ys[i])
        path.close()
    }
}

/** Turns the point by [yaw] (around the vertical axis) and [pitch], then projects it into [out] (x, y, depth); false if it is behind the camera. */
private fun projectScene(x: Float, y: Float, z: Float, yaw: Float, pitch: Float, dist: Float, out: FloatArray): Boolean {
    val x1 = x * cos(yaw) + z * sin(yaw)
    val z1 = -x * sin(yaw) + z * cos(yaw)
    val y2 = y * cos(pitch) - z1 * sin(pitch)
    val z2 = y * sin(pitch) + z1 * cos(pitch)
    val w = dist - z2
    if (w < 0.3f) return false
    val k = dist / w
    out[0] = x1 * k
    out[1] = y2 * k
    out[2] = z2
    return true
}

/** «مشهد 3D (كاميرا)»: the selection pushed out to [depth], holes kept open, seen through a perspective camera; drag to turn, pinch to move closer. */
@Composable
fun Scene3DDialog(editor: Editor, onClose: () -> Unit) {
    val flat = remember { editor.selectionSilhouette()?.let { flattenForScene(it) } }
    if (flat == null) {
        LaunchedEffect(Unit) { onClose() }
        return
    }
    var yaw by remember { mutableStateOf(0.6f) }
    var pitch by remember { mutableStateOf(-0.4f) }
    var dist by remember { mutableStateOf(3f) }
    var depthText by remember { mutableStateOf("30") }
    val depth = (parseNumber(depthText) ?: 30f).coerceIn(1f, 200f)
    val half = (depth / flat.size).coerceIn(0.02f, 1.5f) / 2f
    SoftDialog(
        onDismissRequest = onClose,
        title = { Text("مشهد 3D (كاميرا)", fontSize = Dimens.textTitle) },
        text = {
            Column {
                Canvas(
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(Dimens.radius))
                        .background(Palette.gray900)
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                yaw += pan.x * 0.01f
                                pitch = (pitch + pan.y * 0.01f).coerceIn(-1.5f, 1.5f)
                                dist = (dist / zoom).coerceIn(2f, 10f)
                            }
                        },
                ) {
                    val scale = min(size.width, size.height) * 0.4f
                    val mid = Offset(size.width / 2f, size.height / 2f)
                    val hair = Dimens.hairline.toPx()
                    val p = FloatArray(3)
                    val rings = ArrayList<Scene3DRing>()
                    for (c in flat.contours) {
                        val n = c.xs.size
                        val r = Scene3DRing(
                            FloatArray(n), FloatArray(n), FloatArray(n),
                            FloatArray(n), FloatArray(n), FloatArray(n),
                        )
                        var whole = true
                        for (i in 0 until n) {
                            if (!projectScene(c.xs[i], c.ys[i], half, yaw, pitch, dist, p)) {
                                whole = false
                                break
                            }
                            r.fx[i] = mid.x + p[0] * scale
                            r.fy[i] = mid.y + p[1] * scale
                            r.fz[i] = p[2]
                            if (!projectScene(c.xs[i], c.ys[i], -half, yaw, pitch, dist, p)) {
                                whole = false
                                break
                            }
                            r.bx[i] = mid.x + p[0] * scale
                            r.by[i] = mid.y + p[1] * scale
                            r.bz[i] = p[2]
                        }
                        if (whole) rings.add(r)
                    }
                    val walls = ArrayList<Scene3DWall>()
                    for (r in rings) {
                        val n = r.fx.size
                        for (i in 0 until n) {
                            val j = (i + 1) % n
                            walls.add(Scene3DWall(r, i, (r.fz[i] + r.fz[j] + r.bz[i] + r.bz[j]) / 4f))
                        }
                    }
                    walls.sortBy { it.depth }
                    val frontNear = cos(yaw) * cos(pitch) > 0f
                    val path = CPath()
                    // The far face first, then the side walls from far to near, then the near face.
                    sceneFace(path, rings, !frontNear)
                    drawPath(path, Palette.gray400)
                    drawPath(path, Palette.gray900, style = Stroke(hair))
                    for (w in walls) {
                        val r = w.ring
                        val i = w.i
                        val j = (i + 1) % r.fx.size
                        path.reset()
                        path.fillType = PathFillType.NonZero
                        path.moveTo(r.fx[i], r.fy[i])
                        path.lineTo(r.fx[j], r.fy[j])
                        path.lineTo(r.bx[j], r.by[j])
                        path.lineTo(r.bx[i], r.by[i])
                        path.close()
                        drawPath(path, Palette.orange)
                        drawPath(path, Palette.gray900, style = Stroke(hair))
                    }
                    sceneFace(path, rings, frontNear)
                    drawPath(path, Color.White)
                    drawPath(path, Palette.gray900, style = Stroke(hair))
                }
                Text(
                    "اسحب للتدوير، وبإصبعين للتقريب",
                    fontSize = Dimens.textRead,
                    modifier = Modifier.padding(vertical = Dimens.pad8),
                )
                SoftField(
                    value = depthText,
                    onValueChange = { depthText = it },
                    label = { Text("العمق (1 – 200)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = { SoftButton(onClick = onClose) { Text("إغلاق") } },
    )
}
