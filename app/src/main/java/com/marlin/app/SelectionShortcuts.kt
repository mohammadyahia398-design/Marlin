package com.marlin.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.R as LucideR
import kotlin.math.roundToInt

/** Quick actions that follow the selection: under its box and turn handle, above it when there is no room below. */
@Composable
fun SelectionShortcuts(editor: Editor, left: Int = 0, top: Int = 0, bottom: Int = 0) {
    if (editor.tool != Tool.Select || editor.pick.mode != PickMode.Off || editor.eyedropperOn) return
    // The corner panel is open: the shortcuts would only sit under it.
    if (cornerPanelShown(editor)) return
    val b = editor.selectionBounds() ?: return
    Box(
        Modifier.layout { measurable, constraints ->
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
            val boxTop = pts.minOf { it.y }
            val boxBottom = pts.maxOf { it.y }
            val gap = 28.dp.roundToPx()
            // The turn handle sits under the box, so the bar starts below it.
            val below = (Dimens.touchBig + Dimens.pad8).roundToPx()
            // The free band: below the top bar, above the dock, right of the tool columns.
            val minY = top + 6.dp.roundToPx()
            val maxY = maxOf(minY, h - bottom - bar.height)
            val minX = left
            val maxX = maxOf(minX, w - bar.width)
            var y = boxBottom.roundToInt() + below
            if (y > maxY) y = boxTop.roundToInt() - gap - bar.height
            // No room on either side: stay in the band, over the shape rather than over the bars.
            if (y < minY || y > maxY) y = maxY
            val x = ((pts.minOf { it.x } + pts.maxOf { it.x }) / 2f).roundToInt() - bar.width / 2
            layout(w, h) {
                bar.place(x.coerceIn(minX, maxX), y.coerceIn(minY, maxY))
            }
        }.glass(RoundedCornerShape(20.dp)),
    ) {
        OnDark {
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
}

@Composable
private fun Shortcut(label: String, icon: Int? = iconOf(label), onClick: () -> Unit) {
    IconTap(icon, label, onClick = onClick)
}
