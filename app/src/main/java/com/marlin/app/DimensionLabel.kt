package com.marlin.app

import android.graphics.RectF
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.atan2
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * The size, in pixels of the artboard, of what is being drawn or what is selected: width × height,
 * or length and angle for a line. It follows every drag of an edge or a corner, sits just under the
 * selection, and stays clear of the bars. [left], [top] and [bottom] are the bars' sizes in px.
 */
@Composable
fun DimensionLabel(editor: Editor, left: Int, top: Int, bottom: Int, modifier: Modifier = Modifier) {
    // The measure tool always shows its numbers; the other labels can be hidden.
    val measured = if (editor.tool == Tool.Measure) editor.measureLine else null
    if (!editor.showDims && measured == null) return
    val draft = editor.draft
    val box: RectF
    val text: String
    // The box turned with the shape, in world points; null: the upright box is used.
    var turned: List<Offset>? = null
    if (measured != null) {
        val (a, b) = measured
        box = RectF(min(a.x, b.x), min(a.y, b.y), max(a.x, b.x), max(a.y, b.y))
        text = measureText(a, b)
    } else if (draft != null) {
        box = boundsOf(draft.path)
        text = dimensionText(draft, box)
    } else if (editor.tool == Tool.Select && editor.selectedIds.isNotEmpty()) {
        // A turned shape is measured in its own frame, as the selection box is.
        box = editor.transformBox() ?: editor.selectionBounds() ?: return
        turned = editor.boxCorners()
        text = dimensionText(editor.single, box)
    } else {
        return
    }
    val density = LocalDensity.current
    val pad = with(density) { Dimens.pad8.roundToPx() }
    val gap = with(density) { Dimens.pad8.roundToPx() }
    val corners = (
        turned ?: listOf(
            Offset(box.left, box.top),
            Offset(box.right, box.top),
            Offset(box.right, box.bottom),
            Offset(box.left, box.bottom),
        )
        ).map { editor.toScreen(it) }
    val cx = corners.map { it.x }.average().toFloat()
    val lowest = corners.maxOf { it.y }
    val highest = corners.minOf { it.y }
    Box(
        modifier.layout { measurable, constraints ->
            val p = measurable.measure(Constraints())
            val w = constraints.maxWidth
            val h = constraints.maxHeight
            layout(w, h) {
                val minX = left + pad
                val x = (cx - p.width / 2f).roundToInt().coerceIn(minX, max(minX, w - pad - p.width))
                val minY = top + pad
                val maxY = max(minY, h - bottom - pad - p.height)
                var y = (lowest + gap).roundToInt()
                // No room under the selection: the label goes over it.
                if (y > maxY) y = (highest - gap - p.height).roundToInt()
                p.place(x, y.coerceIn(minY, maxY))
            }
        },
    ) {
        Text(
            // Isolated left-to-right so the numbers keep their order on the Arabic screen.
            "\u2066$text\u2069",
            color = Palette.white,
            fontSize = Dimens.textValue,
            maxLines = 1,
            modifier = Modifier
                .background(Soft.ink.copy(alpha = 0.82f), RoundedCornerShape(50))
                .padding(horizontal = Dimens.pad8, vertical = Dimens.pad4),
        )
    }
}

private fun dimensionText(shape: Shape?, box: RectF): String {
    if (shape != null && shape.kind == ShapeKind.Line) {
        val d = shape.b - shape.a
        val degrees = Math.toDegrees(atan2(-d.y.toDouble(), d.x.toDouble())).roundToInt()
        return "${d.getDistance().roundToInt()} px · $degrees°"
    }
    return "${box.width().roundToInt()} × ${box.height().roundToInt()} px"
}
