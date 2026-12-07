package com.marlin.app

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
            val s = editor.scale
            val o = editor.offset
            val gap = 28.dp.roundToPx()
            var y = (b.bottom * s + o.y).roundToInt() + gap
            // Above the box the turn handle needs its own room.
            if (y + bar.height > h) y = (b.top * s + o.y).roundToInt() - 36.dp.roundToPx() - gap - bar.height
            if (y < 0) y = h - bar.height
            val x = (b.centerX() * s + o.x).roundToInt() - bar.width / 2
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
                Shortcut("تكرار") { editor.duplicateSelected() }
                Shortcut("حذف") { editor.deleteSelected() }
                Shortcut("قلب أفقي") { editor.flipSelected(true) }
                Shortcut("قلب عمودي") { editor.flipSelected(false) }
            }
            Row {
                Shortcut("‎+90°") { editor.rotateSelected(90f) }
                Shortcut("‎-90°") { editor.rotateSelected(-90f) }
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
private fun Shortcut(label: String, onClick: () -> Unit) {
    TextButton(onClick = onClick, contentPadding = PaddingValues(horizontal = 10.dp)) {
        Text(label, fontSize = 13.sp, maxLines = 1)
    }
}
