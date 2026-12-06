package com.marlin.app

import android.graphics.RectF
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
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

/** A chart inside [area]: kind 1 bars, 2 line, 3 pie. Null for no values or too many. */
fun chartShapes(
    kind: Int,
    data: List<Float>,
    area: RectF,
    gap: Float,
    colors: List<Long>,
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
            }
            add(
                APath().apply { addRect(area.left, area.bottom, area.right, area.bottom + 3f, APath.Direction.CW) },
                axis,
            )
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
            }
            add(
                APath().apply { addRect(area.left, area.bottom, area.right, area.bottom + 3f, APath.Direction.CW) },
                axis,
            )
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
    return chartShapes(kind, values(t[1]), area, gap, palette(t[5]), newId)
}

/** Several text fields; OK gives their texts as typed. */
@Composable
fun TextFieldsDialog(
    title: String,
    labels: List<String>,
    initial: List<String>,
    onOk: (List<String>) -> Unit,
    onCancel: () -> Unit,
    okLabel: String = "موافق",
    error: String? = null,
) {
    val texts = remember { mutableStateListOf<String>().apply { addAll(initial) } }
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(title, fontSize = 18.sp) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                labels.forEachIndexed { i, label ->
                    OutlinedTextField(
                        value = texts[i],
                        onValueChange = { texts[i] = it },
                        label = { Text(label) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    )
                }
                if (error != null) Text(error, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
            }
        },
        confirmButton = { TextButton(onClick = { onOk(texts.toList()) }) { Text(okLabel) } },
        dismissButton = { TextButton(onClick = onCancel) { Text("إلغاء") } },
    )
}

@Composable
fun MeshDialog(editor: Editor, onClose: () -> Unit) {
    TextFieldsDialog(
        title = "تدرج الشبكة",
        labels = listOf(
            "الصفوف (1 إلى 20)",
            "الأعمدة (1 إلى 20)",
            "لون أعلى اليسار (HEX)",
            "لون أعلى اليمين (HEX)",
            "لون أسفل اليسار (HEX)",
            "لون أسفل اليمين (HEX)",
        ),
        initial = listOf("10", "10", "#F59E0B", "#EF4444", "#3B82F6", "#10B981"),
        onOk = { t ->
            onClose()
            editor.applyMesh(t)
        },
        onCancel = onClose,
        okLabel = "تحويل إلى خلايا",
    )
}

@Composable
fun ChartDialog(editor: Editor, onClose: () -> Unit) {
    TextFieldsDialog(
        title = "رسم بياني",
        labels = listOf(
            "النوع: 1 أعمدة، 2 خطوط، 3 دائري",
            "القيم (بفاصلة أو مسافة)",
            "العرض",
            "الارتفاع",
            "تباعد الأعمدة (%)",
            "الألوان HEX (بفاصلة)",
        ),
        initial = listOf("1", "40, 70, 55, 90, 30", "400", "300", "30", CHART_COLORS.joinToString(", ")),
        onOk = { t ->
            onClose()
            editor.applyChart(t)
        },
        onCancel = onClose,
        okLabel = "إنشاء",
    )
}
