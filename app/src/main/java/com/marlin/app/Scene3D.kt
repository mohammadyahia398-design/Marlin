package com.marlin.app

import android.graphics.Path as APath
import android.graphics.PathMeasure
import android.graphics.RectF
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.Path as CPath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.input.KeyboardType
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/** One closed contour of the selection, as points centred on the origin (the longest side is 1); (ox, oy) points into the material. */
private class Scene3DContour(val xs: FloatArray, val ys: FloatArray, val ox: FloatArray, val oy: FloatArray)

/** The selection outline flattened for the 3D scene; [size] is the longest side in artboard units. */
private class Scene3DFlat(val contours: List<Scene3DContour>, val size: Float)

/** A contour of the solid at every level of the edge profile, in model space: [level][point]. */
private class Scene3DModel(
    val x: Array<FloatArray>, val y: Array<FloatArray>, val z: Array<FloatArray>,
    val fx: Array<FloatArray>, val fy: Array<FloatArray>, val fz: Array<FloatArray>,
    val ox: FloatArray, val oy: FloatArray,
)

/** A model contour seen through the camera: screen points and depths per level. */
private class Scene3DRing(
    val m: Scene3DModel,
    val sx: Array<FloatArray>, val sy: Array<FloatArray>, val sz: Array<FloatArray>,
)

/** The side quad between [level] and the next one at point [i]; [depth] is larger the nearer it is. */
private class Scene3DWall(val ring: Scene3DRing, val level: Int, val i: Int, val depth: Float, val shade: Float)

private const val SCENE_STEPS = 80f
private const val SCENE_MAX_CONTOURS = 60
private const val SCENE_MAX_BEVEL = 0.15f
private const val SCENE_ROUND_STEPS = 4
private const val SCENE_AMBIENT = 0.35f
private const val SCENE_SHADE_STEPS = 12
private const val SCENE_MIN_RHO = 0.01f
private const val SCENE_MAX_LAT = 1.5f
private const val SCENE_LIGHT_X = -0.35f
private const val SCENE_LIGHT_Y = -0.45f
private const val SCENE_LIGHT_Z = 0.82f

private fun sceneInside(px: Float, py: Float, xs: FloatArray, ys: FloatArray): Boolean {
    var inside = false
    var j = xs.size - 1
    for (i in xs.indices) {
        if ((ys[i] > py) != (ys[j] > py) && px < (xs[j] - xs[i]) * (py - ys[i]) / (ys[j] - ys[i]) + xs[i]) inside = !inside
        j = i
    }
    return inside
}

/** The unit normal of the edge [a] to [b], turned to the material side by [sign]; zero for a zero-length edge. */
private fun sceneEdgeNormal(xs: FloatArray, ys: FloatArray, a: Int, b: Int, sign: Float, out: FloatArray) {
    val tx = xs[b] - xs[a]
    val ty = ys[b] - ys[a]
    val len = sqrt(tx * tx + ty * ty)
    if (len < 1e-9f) {
        out[0] = 0f
        out[1] = 0f
    } else {
        out[0] = -ty / len * sign
        out[1] = tx / len * sign
    }
}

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
    val px = ArrayList<FloatArray>()
    val py = ArrayList<FloatArray>()
    do {
        val len = pm.length
        if (len > 0f && px.size < SCENE_MAX_CONTOURS) {
            val n = (len / step).toInt().coerceIn(8, 240)
            val xs = FloatArray(n)
            val ys = FloatArray(n)
            for (i in 0 until n) {
                pm.getPosTan(len * i / n, pos, null)
                xs[i] = (pos[0] - cx) / size
                ys[i] = (pos[1] - cy) / size
            }
            px.add(xs)
            py.add(ys)
        }
    } while (pm.nextContour())
    if (px.isEmpty()) return null
    val out = ArrayList<Scene3DContour>()
    val n1 = FloatArray(2)
    val n2 = FloatArray(2)
    for (c in px.indices) {
        val xs = px[c]
        val ys = py[c]
        val n = xs.size
        // A contour inside an odd number of others is a hole: its material lies outside it.
        var depth = 0
        for (k in px.indices) if (k != c && sceneInside(xs[0], ys[0], px[k], py[k])) depth++
        var area = 0f
        for (i in 0 until n) {
            val j = (i + 1) % n
            area += xs[i] * ys[j] - xs[j] * ys[i]
        }
        val sign = (if (area >= 0f) 1f else -1f) * (if (depth % 2 == 1) -1f else 1f)
        val ox = FloatArray(n)
        val oy = FloatArray(n)
        for (i in 0 until n) {
            sceneEdgeNormal(xs, ys, (i + n - 1) % n, i, sign, n1)
            sceneEdgeNormal(xs, ys, i, (i + 1) % n, sign, n2)
            val mx = n1[0] + n2[0]
            val my = n1[1] + n2[1]
            val len2 = mx * mx + my * my
            if (len2 < 1e-6f) {
                ox[i] = n2[0]
                oy[i] = n2[1]
            } else {
                // The corner moves along its bisector so the edges keep their distance.
                val k = min(2f / len2, 4f)
                ox[i] = mx * k
                oy[i] = my * k
            }
        }
        out.add(Scene3DContour(xs, ys, ox, oy))
    }
    return Scene3DFlat(out, size)
}

/** The edge profile from the front face to the back face: pairs of (inset into the material, z). */
private fun sceneProfile(half: Float, edge: Int, bevel: Float): List<FloatArray> {
    val b = min(bevel, half * 0.9f)
    if (edge == 0 || b <= 0f) return listOf(floatArrayOf(0f, half), floatArrayOf(0f, -half))
    val front = ArrayList<FloatArray>()
    if (edge == 1) {
        front.add(floatArrayOf(b, half))
        front.add(floatArrayOf(0f, half - b))
    } else {
        for (k in 0..SCENE_ROUND_STEPS) {
            val a = (Math.PI / 2.0 * k / SCENE_ROUND_STEPS).toFloat()
            front.add(floatArrayOf(b * (1f - sin(a)), half - b * (1f - cos(a))))
        }
    }
    val all = ArrayList<FloatArray>(front)
    for (k in front.indices.reversed()) all.add(floatArrayOf(front[k][0], -front[k][1]))
    return all
}

/**
 * Wraps a flat point onto a cylinder ([mode] 1) or a sphere (2): x turns into the angle [turn] times x, y into the height
 * (cylinder) or the latitude (sphere), and z into the distance from the axis or the center, which is 1 / [turn] at z = 0.
 */
private fun sceneWarp(mode: Int, turn: Float, x: Float, y: Float, z: Float, out: FloatArray) {
    val r = 1f / turn
    val rho = kotlin.math.max(r + z, SCENE_MIN_RHO)
    val th = x * turn
    if (mode == 1) {
        out[0] = rho * sin(th)
        out[1] = y
        out[2] = rho * cos(th) - r
    } else {
        val ph = (y * turn).coerceIn(-SCENE_MAX_LAT, SCENE_MAX_LAT)
        out[0] = rho * cos(ph) * sin(th)
        out[1] = rho * sin(ph)
        out[2] = rho * cos(ph) * cos(th) - r
    }
}

private fun sceneModel(flat: Scene3DFlat, profile: List<FloatArray>, mode: Int, turn: Float): List<Scene3DModel> =
    flat.contours.map { c ->
        val n = c.xs.size
        val levels = profile.size
        val fx = Array(levels) { L -> FloatArray(n) { i -> c.xs[i] + c.ox[i] * profile[L][0] } }
        val fy = Array(levels) { L -> FloatArray(n) { i -> c.ys[i] + c.oy[i] * profile[L][0] } }
        val fz = Array(levels) { L -> FloatArray(n) { profile[L][1] } }
        if (mode == 0) {
            Scene3DModel(fx, fy, fz, fx, fy, fz, c.ox, c.oy)
        } else {
            val x = Array(levels) { FloatArray(n) }
            val y = Array(levels) { FloatArray(n) }
            val z = Array(levels) { FloatArray(n) }
            val t = FloatArray(3)
            for (L in 0 until levels) {
                for (i in 0 until n) {
                    sceneWarp(mode, turn, fx[L][i], fy[L][i], fz[L][i], t)
                    x[L][i] = t[0]
                    y[L][i] = t[1]
                    z[L][i] = t[2]
                }
            }
            Scene3DModel(x, y, z, fx, fy, fz, c.ox, c.oy)
        }
    }

/** One face of the solid (the ring at [level]) as a path; even-odd, so the holes stay open. */
private fun sceneFace(path: CPath, rings: List<Scene3DRing>, level: Int) {
    path.reset()
    path.fillType = PathFillType.EvenOdd
    for (r in rings) {
        val xs = r.sx[level]
        val ys = r.sy[level]
        path.moveTo(xs[0], ys[0])
        for (i in 1 until xs.size) path.lineTo(xs[i], ys[i])
        path.close()
    }
}

/** Turns the point by [yaw] (around the vertical axis) and [pitch] into [out] (x, y, depth). */
private fun turnScene(x: Float, y: Float, z: Float, yaw: Float, pitch: Float, out: FloatArray) {
    val x1 = x * cos(yaw) + z * sin(yaw)
    val z1 = -x * sin(yaw) + z * cos(yaw)
    out[0] = x1
    out[1] = y * cos(pitch) - z1 * sin(pitch)
    out[2] = y * sin(pitch) + z1 * cos(pitch)
}

/** Turns the point, then projects it into [out] (x, y, depth); false if it is behind the camera. */
private fun projectScene(x: Float, y: Float, z: Float, yaw: Float, pitch: Float, dist: Float, out: FloatArray): Boolean {
    turnScene(x, y, z, yaw, pitch, out)
    val w = dist - out[2]
    if (w < 0.3f) return false
    val k = dist / w
    out[0] *= k
    out[1] *= k
    return true
}

/** How lit a surface is: its normal (turned already) is flipped to face the camera, then compared with the fixed light. */
private fun sceneShade(nx: Float, ny: Float, nz: Float): Float {
    val s = if (nz < 0f) -1f else 1f
    val dot = (nx * SCENE_LIGHT_X + ny * SCENE_LIGHT_Y + nz * SCENE_LIGHT_Z) * s
    return SCENE_AMBIENT + (1f - SCENE_AMBIENT) * dot.coerceIn(0f, 1f)
}

private fun sceneTint(c: Color, shade: Float): Color = Color(c.red * shade, c.green * shade, c.blue * shade, 1f)

private fun sceneTintLong(c: Long, shade: Float): Long = sceneTint(Color(c), shade).toArgb().toLong() and 0xFFFFFFFFL

/** The paint of a material: a solid color or a gradient over [box], both lit by [shade]. */
private fun sceneBrush(c: Long, g: Gradient?, shade: Float, box: RectF): Brush =
    if (g == null) SolidColor(sceneTint(Color(c), shade))
    else gradientBrush(box, sceneTintLong(c, shade), g.mapColors { sceneTintLong(it, shade) })

/** Rounds [shade] to one of a few steps, so a gradient brush can be reused between walls. */
private fun sceneStep(shade: Float): Int =
    ((shade - SCENE_AMBIENT) / (1f - SCENE_AMBIENT) * SCENE_SHADE_STEPS).roundToInt().coerceIn(0, SCENE_SHADE_STEPS)

private fun sceneStepShade(step: Int): Float = SCENE_AMBIENT + (1f - SCENE_AMBIENT) * step / SCENE_SHADE_STEPS

/** «مشهد 3D (كاميرا)»: the selection pushed out to [depth], holes kept open, edges cut or rounded, lit from the upper left; drag to turn, pinch to move closer. */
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
    var edgeText by remember { mutableStateOf("1") }
    var bevelText by remember { mutableStateOf("6") }
    var modeText by remember { mutableStateOf("0") }
    var turnText by remember { mutableStateOf("90") }
    var faceColor by remember { mutableStateOf(0xFFFFFFFFL) }
    var faceGrad by remember { mutableStateOf<Gradient?>(null) }
    var sideColor by remember { mutableStateOf(Palette.orange.toArgb().toLong() and 0xFFFFFFFFL) }
    var sideGrad by remember { mutableStateOf<Gradient?>(null) }
    // 0 none, 1 the face color dialog, 2 the side color dialog.
    var pick by remember { mutableStateOf(0) }
    val depth = (parseNumber(depthText) ?: 30f).coerceIn(1f, 200f)
    val half = (depth / flat.size).coerceIn(0.02f, 1.5f) / 2f
    val edge = (parseNumber(edgeText) ?: 0f).toInt().coerceIn(0, 2)
    val bevel = ((parseNumber(bevelText) ?: 0f).coerceIn(0f, 50f) / flat.size).coerceIn(0f, SCENE_MAX_BEVEL)
    val mode = (parseNumber(modeText) ?: 0f).toInt().coerceIn(0, 2)
    val turn = ((parseNumber(turnText) ?: 90f).coerceIn(10f, 180f) * (Math.PI / 180.0)).toFloat()
    val profile = remember(flat, half, edge, bevel) { sceneProfile(half, edge, bevel) }
    val models = remember(flat, profile, mode, turn) { sceneModel(flat, profile, mode, turn) }
    val last = profile.size - 1
    SoftDialog(
        onDismissRequest = onClose,
        title = { Text("مشهد 3D (كاميرا)", fontSize = Dimens.textTitle) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Canvas(
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(1.3f)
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
                    for (m in models) {
                        val levels = m.x.size
                        val n = m.x[0].size
                        val r = Scene3DRing(
                            m,
                            Array(levels) { FloatArray(n) }, Array(levels) { FloatArray(n) }, Array(levels) { FloatArray(n) },
                        )
                        var whole = true
                        for (L in 0 until levels) {
                            for (i in 0 until n) {
                                if (!projectScene(m.x[L][i], m.y[L][i], m.z[L][i], yaw, pitch, dist, p)) {
                                    whole = false
                                    break
                                }
                                r.sx[L][i] = mid.x + p[0] * scale
                                r.sy[L][i] = mid.y + p[1] * scale
                                r.sz[L][i] = p[2]
                            }
                            if (!whole) break
                        }
                        if (whole) rings.add(r)
                    }
                    val walls = ArrayList<Scene3DWall>()
                    val q = FloatArray(3)
                    for (r in rings) {
                        val m = r.m
                        val n = r.sx[0].size
                        for (L in 0 until last) {
                            for (i in 0 until n) {
                                val j = (i + 1) % n
                                // The wall's normal in model space, from two of its edges.
                                val e1x = m.x[L][j] - m.x[L][i]
                                val e1y = m.y[L][j] - m.y[L][i]
                                val e1z = m.z[L][j] - m.z[L][i]
                                val e2x = m.x[L + 1][i] - m.x[L][i]
                                val e2y = m.y[L + 1][i] - m.y[L][i]
                                val e2z = m.z[L + 1][i] - m.z[L][i]
                                var nx = e1y * e2z - e1z * e2y
                                var ny = e1z * e2x - e1x * e2z
                                var nz = e1x * e2y - e1y * e2x
                                val len = sqrt(nx * nx + ny * ny + nz * nz)
                                // The side the wall faces is read on the flat solid, where (ox, oy) points into the material.
                                val f1x = m.fx[L][j] - m.fx[L][i]
                                val f1y = m.fy[L][j] - m.fy[L][i]
                                val f1z = m.fz[L][j] - m.fz[L][i]
                                val f2x = m.fx[L + 1][i] - m.fx[L][i]
                                val f2y = m.fy[L + 1][i] - m.fy[L][i]
                                val f2z = m.fz[L + 1][i] - m.fz[L][i]
                                val fnx = f1y * f2z - f1z * f2y
                                val fny = f1z * f2x - f1x * f2z
                                val fnz = f1x * f2y - f1y * f2x
                                val flen = sqrt(fnx * fnx + fny * fny + fnz * fnz)
                                var shade = 0.5f
                                if (len >= 1e-12f && flen >= 1e-12f) {
                                    nx /= len
                                    ny /= len
                                    nz /= len
                                    val out = -(fnx * m.ox[i] + fny * m.oy[i]) / flen
                                    if (out < 0f) {
                                        nx = -nx
                                        ny = -ny
                                        nz = -nz
                                    }
                                    turnScene(nx, ny, nz, yaw, pitch, p)
                                    shade = sceneShade(p[0], p[1], p[2])
                                    // A wall turned away from the camera is hidden by the solid itself.
                                    if (kotlin.math.abs(out) > 1e-9f) {
                                        turnScene(m.x[L][i], m.y[L][i], m.z[L][i], yaw, pitch, q)
                                        if (p[0] * -q[0] + p[1] * -q[1] + p[2] * (dist - q[2]) <= 0f) continue
                                    }
                                }
                                walls.add(Scene3DWall(r, L, i, (r.sz[L][i] + r.sz[L][j] + r.sz[L + 1][i] + r.sz[L + 1][j]) / 4f, shade))
                            }
                        }
                    }
                    walls.sortBy { it.depth }
                    var minX = Float.MAX_VALUE
                    var minY = Float.MAX_VALUE
                    var maxX = -Float.MAX_VALUE
                    var maxY = -Float.MAX_VALUE
                    for (r in rings) {
                        for (L in 0..last) {
                            for (i in r.sx[L].indices) {
                                minX = min(minX, r.sx[L][i])
                                maxX = kotlin.math.max(maxX, r.sx[L][i])
                                minY = min(minY, r.sy[L][i])
                                maxY = kotlin.math.max(maxY, r.sy[L][i])
                            }
                        }
                    }
                    val box = if (minX <= maxX) RectF(minX, minY, maxX, maxY) else RectF(0f, 0f, 1f, 1f)
                    val sideBrushes = arrayOfNulls<Brush>(SCENE_SHADE_STEPS + 1)
                    val frontNear = cos(yaw) * cos(pitch) > 0f
                    val faceShade = FloatArray(1)
                    turnScene(0f, 0f, 1f, yaw, pitch, p)
                    faceShade[0] = sceneShade(p[0], p[1], p[2])
                    val path = CPath()
                    // The far face first, then the side walls from far to near, then the near face.
                    sceneFace(path, rings, if (frontNear) last else 0)
                    drawPath(path, sceneBrush(faceColor, faceGrad, faceShade[0], box))
                    drawPath(path, Palette.gray900, style = Stroke(hair))
                    val smooth = edge == 2
                    for (w in walls) {
                        val r = w.ring
                        val L = w.level
                        val i = w.i
                        val j = (i + 1) % r.sx[0].size
                        val shade = w.shade
                        path.reset()
                        path.fillType = PathFillType.NonZero
                        path.moveTo(r.sx[L][i], r.sy[L][i])
                        path.lineTo(r.sx[L][j], r.sy[L][j])
                        path.lineTo(r.sx[L + 1][j], r.sy[L + 1][j])
                        path.lineTo(r.sx[L + 1][i], r.sy[L + 1][i])
                        path.close()
                        val brush = if (sideGrad == null) {
                            SolidColor(sceneTint(Color(sideColor), shade))
                        } else {
                            val step = sceneStep(shade)
                            sideBrushes[step] ?: sceneBrush(sideColor, sideGrad, sceneStepShade(step), box).also { sideBrushes[step] = it }
                        }
                        drawPath(path, brush)
                        if (smooth) drawPath(path, brush, style = Stroke(hair)) else drawPath(path, Palette.gray900, style = Stroke(hair))
                    }
                    sceneFace(path, rings, if (frontNear) 0 else last)
                    drawPath(path, sceneBrush(faceColor, faceGrad, faceShade[0], box))
                    drawPath(path, Palette.gray900, style = Stroke(hair))
                }
                Text(
                    "اسحب للتدوير، وبإصبعين للتقريب",
                    fontSize = Dimens.textRead,
                    modifier = Modifier.padding(vertical = Dimens.pad8),
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Dimens.pad8)) {
                    SoftField(
                        value = depthText,
                        onValueChange = { depthText = it },
                        label = { Text("العمق (1 – 200)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                    SoftField(
                        value = bevelText,
                        onValueChange = { bevelText = it },
                        label = { Text("حجم الحافة (0 – 50)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                }
                SoftField(
                    value = edgeText,
                    onValueChange = { edgeText = it },
                    label = { Text("الحافة (0 حادة، 1 مشطوفة، 2 مستديرة)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth().padding(top = Dimens.pad4),
                )
                Row(Modifier.fillMaxWidth().padding(top = Dimens.pad4), horizontalArrangement = Arrangement.spacedBy(Dimens.pad8)) {
                    SoftField(
                        value = modeText,
                        onValueChange = { modeText = it },
                        label = { Text("الشكل (0 مسطح، 1 أسطوانة، 2 كرة)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                    SoftField(
                        value = turnText,
                        onValueChange = { turnText = it },
                        label = { Text("زاوية الالتفاف (10 – 180)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    Modifier.fillMaxWidth().padding(top = Dimens.pad8),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.pad8),
                ) {
                    SoftButton(onClick = { pick = 1 }, modifier = Modifier.weight(1f)) { Text("لون الوجه") }
                    SoftButton(onClick = { pick = 2 }, modifier = Modifier.weight(1f)) { Text("لون الجانب") }
                }
            }
        },
        confirmButton = { SoftButton(onClick = onClose) { Text("إغلاق") } },
    )
    if (pick != 0) {
        val face = pick == 1
        ColorDialog(
            first = Shape(
                0L, ShapeKind.Square, Offset.Zero, Offset.Zero,
                color = if (face) faceColor else sideColor,
                gradient = if (face) faceGrad else sideGrad,
            ),
            onOk = { color, gradient ->
                if (face) {
                    faceColor = color
                    faceGrad = gradient
                } else {
                    sideColor = color
                    sideGrad = gradient
                }
                pick = 0
            },
            onCancel = { pick = 0 },
        )
    }
}
