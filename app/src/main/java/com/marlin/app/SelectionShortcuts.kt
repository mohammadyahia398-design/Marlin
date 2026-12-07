package com.marlin.app

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.R as LucideR
import kotlin.math.roundToInt

/** Quick actions that follow the selection: under its box, above it when there is no room below. */
@Composable
fun SelectionShortcuts(editor: Editor) {
    if (editor.tool != Tool.Select || editor.pick.mode != PickMode.Off || editor.eyedropperOn) return
    val b = editor.selectionBounds() ?: return
    Surface(
        modifier = Modifier.layout { measurable, constraints ->
            val bar = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
            val w = constraints.maxWidth
            val h = constraints.maxHeight
            // The box as it shows on screen: its four corners, since the view may be turned.
            val pts = listOf(
                editor.toScreen(Offset(b.left, b.top)),
                editor.toScreen(Offset(b.right, b.top)),
                editor.toScreen(Offset(b.right, b.bottom)),
                editor.toScreen(Offset(b.left, b.bottom)),
            )
            val top = pts.minOf { it.y }
            val bottom = pts.maxOf { it.y }
            val gap = 28.dp.roundToPx()
            var y = bottom.roundToInt() + gap
            // Above the box the turn handle needs its own room.
            if (y + bar.height > h) y = top.roundToInt() - 36.dp.roundToPx() - gap - bar.height
            if (y < 0) y = h - bar.height
            val x = ((pts.minOf { it.x } + pts.maxOf { it.x }) / 2f).roundToInt() - bar.width / 2
            layout(w, h) {
                bar.place(x.coerceIn(0, maxOf(0, w - bar.width)), y.coerceIn(0, maxOf(0, h - bar.height)))
            }
        },
        shape = RoundedCornerShape(12.dp),
        color = Color.White,
        shadowElevation = 4.dp,
    ) {
        Column {
            Row {
                Shortcut("تكرار", LucideR.drawable.lucide_ic_copy) { editor.duplicateSelected() }
                Shortcut("حذف") { editor.deleteSelected() }
                Shortcut("قلب أفقي") { editor.flipSelected(true) }
                Shortcut("قلب عمودي") { editor.flipSelected(false) }
            }
            Row {
                Shortcut("تدوير +90°", LucideR.drawable.lucide_ic_rotate_cw_square) { editor.rotateSelected(90f) }
                Shortcut("تدوير -90°", LucideR.drawable.lucide_ic_rotate_ccw_square) { editor.rotateSelected(-90f) }
                Shortcut("للمقدمة") { editor.bringToFront() }
                Shortcut("للخلف") { editor.sendToBack() }
            }
            if (editor.selectedIds.size >= 2) {
                Row {
                    Shortcut("تجميع") { editor.groupSelected() }
                    Shortcut("فك التجميع") { editor.ungroupSelected() }
                }
            }
        }
    }
}

@Composable
private fun Shortcut(label: String, icon: Int? = iconOf(label), onClick: () -> Unit) {
    IconTap(icon, label, onClick = onClick)
}
