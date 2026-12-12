package com.marlin.app

import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import android.graphics.Path as APath

// v0.40 mesh gradient (approximated by small flat cells), v0.42 charts.

private const val MAX_CELLS = 400
private const val MAX_BARS = 40
private val CHART_COLORS = listOf("#3B82F6", "#EF4444", "#10B981", "#F59E0B", "#8B5CF6", "#EC4899")

private fun mixColor(a: Long, b: Long, t: Float): Long {
    fun ch(sh: Int): Long {
        val x = ((a shr sh) and 0xFF).toFloat()
        val y = ((b shr sh) and 0xFF).toFloat()
        return (x + (y - x) * t).roundToInt().toLong().coerceIn(0L, 255L) shl sh
    }
    return ch(24) or ch(16) or ch(8) or ch(0)
}

/**
 * The shape cut into [rows] x [cols] cells, each a flat color blended from the four corner colors
 * (top-left, top-right, bottom-left, bottom-right). Null when it would make too many cells.
 */
fun meshCells(
    s: Shape,
    rows: Int,
    cols: Int,
    tl: Long,
    tr: Long,
    bl: Long,
    br: Long,
    newId: () -> Long,
): List<Shape>? {
    if (rows < 1 || cols < 1 || rows * cols > MAX_CELLS) return null
    val b = boundsOf(s.path)
    val cw = b.width() / cols
    val ch = b.height() / rows
    if (cw < 0.5f || ch < 0.5f) return null
    val out = ArrayList<Shape>()
    for (i in 0 until rows) {
        for (j in 0 until cols) {
            val u = (j + 0.5f) / cols
            val v = (i + 0.5f) / rows
            val color = mixColor(mixColor(tl, tr, u), mixColor(bl, br, u), v)
            val cell = APath().apply {
                // A hair of overlap keeps seams from showing between neighbours.
                addRect(
                    b.left + j * cw - 0.3f, b.top + i * ch - 0.3f,
                    b.left + (j + 1) * cw + 0.3f, b.top + (i + 1) * ch + 0.3f, APath.Direction.CW,
                )
            }
            val r = APath()
            if (!r.op(cell, s.path, APath.Op.INTERSECT) || r.isEmpty) continue
            val rb = boundsOf(r)
            if (rb.width() < 0.2f || rb.height() < 0.2f) continue
            out.add(customShape(newId(), r, PaintStyle.Fill, color))
        }
    }
    return out
}

private fun palette(text: String): List<Long> {
    val c = text.split(',', '،', ';', ' ').mapNotNull { parseHex(it) }
    return c.ifEmpty { CHART_COLORS.mapNotNull { parseHex(it) } }
}

private fun values(text: String): List<Float> =
    text.split(',', '،', ';', ' ').mapNotNull { if (it.isBlank()) null else parseNumber(it) }

private fun fmtNum(v: Float): String =
    if (v == v.toInt().toFloat()) v.toInt().toString() else String.format(java.util.Locale.US, "%.1f", v)

/** [text] as one outline centred on (cx, cy); with [right] its right edge sits at cx instead. */
private fun textPath(text: String, size: Float, cx: Float, cy: Float, right: Boolean = false): APath? {
    if (text.isBlank()) return null
    val parts = textOutlines(text, size, Typeface.DEFAULT, false, cx, cy)
    if (parts.isEmpty()) return null
    val all = APath()
    parts.forEach { all.addPath(it) }
    if (right) all.offset(cx - boundsOf(all).right, 0f)
    return all
}

/**
 * A chart inside [area]: kind 1 bars, 2 line, 3 pie. Null for no values or too many.
 * [labels] names the values; [numbers] adds the values and a vertical scale.
 */
fun chartShapes(
    kind: Int,
    data: List<Float>,
    area: RectF,
    gap: Float,
    colors: List<Long>,
    labels: List<String>,
    numbers: Boolean,
    newId: () -> Long,
): List<Shape>? {
    val v = data.map { max(0f, it) }
    val n = v.size
    if (n == 0 || n > MAX_BARS) return null
    val top = max(v.max(), 0.0001f)
    val out = ArrayList<Shape>()
    val axis = 0xFF6B7280
    fun add(p: APath, c: Long) {
        out.add(customShape(newId(), p, PaintStyle.Fill, c))
    }
    val ink = 0xFF374151
    val fs = min(area.width() / n * 0.45f, 22f).coerceAtLeast(9f)
    fun text(t: String, cx: Float, cy: Float, right: Boolean = false) {
        textPath(t, fs, cx, cy, right)?.let { add(it, ink) }
    }
    fun scale() {
        if (!numbers) return
        add(APath().apply { addRect(area.left - 3f, area.top, area.left, area.bottom + 3f, APath.Direction.CW) }, axis)
        for (f in floatArrayOf(0f, 0.5f, 1f)) {
            text(fmtNum(top * f), area.left - 8f, area.bottom - f * area.height(), right = true)
        }
    }
    when (kind) {
        1 -> {
            val slot = area.width() / n
            val bw = slot * (1f - (gap / 100f).coerceIn(0f, 0.9f))
            for (i in 0 until n) {
                val h = v[i] / top * area.height()
                val x = area.left + i * slot + (slot - bw) / 2f
                add(
                    APath().apply { addRect(x, area.bottom - h, x + bw, area.bottom, APath.Direction.CW) },
                    colors[i % colors.size],
                )
                if (numbers) text(fmtNum(data[i]), x + bw / 2f, area.bottom - h - fs)
                labels.getOrNull(i)?.let { text(it, area.left + i * slot + slot / 2f, area.bottom + 3f + fs * 1.3f) }
            }
            add(
                APath().apply { addRect(area.left, area.bottom, area.right, area.bottom + 3f, APath.Direction.CW) },
                axis,
            )
            scale()
        }
        2 -> {
            val xs = FloatArray(n) { if (n == 1) area.centerX() else area.left + area.width() * it / (n - 1) }
            val ys = FloatArray(n) { area.bottom - v[it] / top * area.height() }
            if (n >= 2) {
                val spine = APath().apply {
                    moveTo(xs[0], ys[0])
                    for (i in 1 until n) lineTo(xs[i], ys[i])
                }
                varWidthOutline(spine, 2, 4f, 4f, 4f, 1f)?.let { add(it, colors[0]) }
            }
            for (i in 0 until n) {
                add(APath().apply { addCircle(xs[i], ys[i], 6f, APath.Direction.CW) }, colors[0])
                if (numbers) text(fmtNum(data[i]), xs[i], ys[i] - fs * 1.2f)
                labels.getOrNull(i)?.let { text(it, xs[i], area.bottom + 3f + fs * 1.3f) }
            }
            add(
                APath().apply { addRect(area.left, area.bottom, area.right, area.bottom + 3f, APath.Direction.CW) },
                axis,
            )
            scale()
        }
        3 -> {
            val total = v.sum()
            if (total <= 0f) return null
            val r = min(area.width(), area.height()) / 2f
            val cx = area.centerX()
            val cy = area.centerY()
            var start = -90f
            for (i in 0 until n) {
                val sweep = 360f * v[i] / total
                if (sweep < 0.05f) continue
                val p = APath()
                if (sweep >= 359.9f) {
                    p.addCircle(cx, cy, r, APath.Direction.CW)
                } else {
                    p.moveTo(cx, cy)
                    p.arcTo(RectF(cx - r, cy - r, cx + r, cy + r), start, sweep, false)
                    p.close()
                }
                add(p, colors[i % colors.size])
                val caption = listOfNotNull(labels.getOrNull(i), if (numbers) fmtNum(data[i]) else null).joinToString(" ")
                if (caption.isNotBlank()) {
                    val mid = Math.toRadians((start + sweep / 2f).toDouble())
                    val d = r + fs * 1.8f
                    text(caption, cx + d * cos(mid).toFloat(), cy + d * sin(mid).toFloat())
                }
                start += sweep
            }
        }
        else -> return null
    }
    return out
}

fun chartFromTexts(t: List<String>, board: RectF, newId: () -> Long): List<Shape>? {
    if (t.size < 6) return null
    val kind = parseNumber(t[0])?.toInt() ?: return null
    val w = (parseNumber(t[2]) ?: return null).coerceIn(20f, 3000f)
    val h = (parseNumber(t[3]) ?: return null).coerceIn(20f, 3000f)
    val gap = parseNumber(t[4]) ?: return null
    val area = RectF(board.centerX() - w / 2f, board.centerY() - h / 2f, board.centerX() + w / 2f, board.centerY() + h / 2f)
    val names = t.getOrNull(6).orEmpty().split(',', '،', ';').map { it.trim() }.filter { it.isNotEmpty() }
    val numbers = (parseNumber(t.getOrNull(7).orEmpty()) ?: 0f) != 0f
    return chartShapes(kind, values(t[1]), area, gap, palette(t[5]), names, numbers, newId)
}

/** Several text fields; OK gives their texts as typed. */
@Composable
fun TextFieldsDialog(
    title: String,
    labels: List<String>,
    initial: List<String>,
    onOk: (List<String>) -> Unit,
    onCancel: () -> Unit,
    okLabel: String = stringResource(R.string.common_ok),
    error: String? = null,
) {
    val texts = remember { mutableStateListOf<String>().apply { addAll(initial) } }
    SoftDialog(
        onDismissRequest = onCancel,
        title = { Text(title, fontSize = Dimens.textTitle) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                labels.forEachIndexed { i, label ->
                    SoftField(
                        value = texts[i],
                        onValueChange = { texts[i] = it },
                        label = { Text(label) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().padding(vertical = Dimens.pad4),
                    )
                }
                if (error != null) Text(error, color = Soft.danger, fontSize = Dimens.textRead)
            }
        },
        confirmButton = { SoftButton(onClick = { onOk(texts.toList()) }) { Text(okLabel) } },
        dismissButton = { SoftButton(onClick = onCancel) { Text(stringResource(R.string.common_cancel)) } },
    )
}

@Composable
fun MeshDialog(editor: Editor, onClose: () -> Unit) {
    TextFieldsDialog(
        title = stringResource(R.string.mesh_title),
        labels = listOf(
            stringResource(R.string.mesh_rows),
            stringResource(R.string.mesh_cols),
            stringResource(R.string.mesh_color_tl),
            stringResource(R.string.mesh_color_tr),
            stringResource(R.string.mesh_color_bl),
            stringResource(R.string.mesh_color_br),
        ),
        initial = listOf("10", "10", "#F59E0B", "#EF4444", "#3B82F6", "#10B981"),
        onOk = { t ->
            onClose()
            editor.applyMesh(t)
        },
        onCancel = onClose,
        okLabel = stringResource(R.string.mesh_apply),
    )
}

@Composable
fun ChartDialog(editor: Editor, onClose: () -> Unit) {
    TextFieldsDialog(
        title = stringResource(R.string.chart_title),
        labels = listOf(
            stringResource(R.string.chart_type),
            stringResource(R.string.chart_values),
            stringResource(R.string.chart_width),
            stringResource(R.string.chart_height),
            stringResource(R.string.chart_gap),
            stringResource(R.string.chart_colors),
            stringResource(R.string.chart_names),
            stringResource(R.string.chart_numbers),
        ),
        initial = listOf("1", "40, 70, 55, 90, 30", "400", "300", "30", CHART_COLORS.joinToString(", "), "", "1"),
        onOk = { t ->
            onClose()
            editor.applyChart(t)
        },
        onCancel = onClose,
        okLabel = stringResource(R.string.chart_create),
    )
}
