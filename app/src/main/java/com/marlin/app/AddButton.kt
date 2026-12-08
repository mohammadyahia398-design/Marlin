package com.marlin.app

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.R as LucideR

/** What the «+» buttons can put on the canvas: the same dialogs the tool rail opens. */
fun addShapeEntries(open: (String) -> Unit): List<MenuEntry> = listOf(
    MenuEntry("مستطيل") { open("rect") },
    MenuEntry("قطع ناقص") { open("ellipse") },
    MenuEntry("مضلع") { open("polygon") },
    MenuEntry("نجمة") { open("star") },
    MenuEntry("حلزون") { open("spiral") },
    MenuEntry("نص") { open("text") },
)

/** The round floating «+» in the bottom left of the canvas; it steps up while a bottom bar is shown. */
@Composable
fun AddButton(editor: Editor, open: (String) -> Unit, modifier: Modifier = Modifier) {
    var menu by remember { mutableStateOf(false) }
    val pointBar = editor.tool == Tool.Point && editor.single != null
    val selectBar = editor.tool == Tool.Select && editor.pick.mode == PickMode.Off && !editor.eyedropperOn &&
        (editor.multiSelect || editor.selectedIds.isNotEmpty())
    val lift by animateDpAsState(if (pointBar || selectBar) 76.dp else 12.dp, label = "addLift")
    Box(modifier.padding(start = 12.dp, bottom = lift)) {
        Box(Modifier.glass(CircleShape, elevation = 12.dp).padding(2.dp)) {
            IconTap(LucideR.drawable.lucide_ic_plus, "إضافة", onClick = { menu = true })
        }
        MenuItems(menu, addShapeEntries(open)) { menu = false }
    }
}
