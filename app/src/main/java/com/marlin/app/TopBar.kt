package com.marlin.app

import com.composables.icons.lucide.R as LucideR
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** The floating glass bar over the canvas: history, zoom, clipboard, delete and help. */
@Composable
fun TopBar(editor: Editor, open: (String) -> Unit, modifier: Modifier = Modifier) {
    val hasSel = editor.selectedIds.isNotEmpty()
    var zoomOpen by remember { mutableStateOf(false) }
    var moreOpen by remember { mutableStateOf(false) }
    Searchable(
        "",
        listOf(
            MenuEntry("تراجع", editor.canUndo) { editor.undo() },
            MenuEntry("إعادة", editor.canRedo) { editor.redo() },
            MenuEntry("قص", hasSel) { editor.cutSelected() },
            MenuEntry("نسخ", hasSel) { editor.copySelected() },
            MenuEntry("لصق", editor.canPaste) { editor.pasteClip() },
        ),
    )
    val shape = RoundedCornerShape(26.dp)
    BoxWithConstraints(modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = if (LocalCompact.current) 3.dp else 8.dp), contentAlignment = Alignment.TopCenter) {
        // Cut, copy and paste show beside history only where the bar has room (tablet, landscape).
        val wide = maxWidth >= 520.dp
        Row(
            Modifier.glass(shape).padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconTap(iconOf("تراجع"), "تراجع", onClick = { editor.undo() }, enabled = editor.canUndo)
            IconTap(iconOf("إعادة"), "إعادة", onClick = { editor.redo() }, enabled = editor.canRedo)
            if (wide) {
                GlassDivider(false)
                IconTap(LucideR.drawable.lucide_ic_scissors, "قص", onClick = { editor.cutSelected() }, enabled = hasSel)
                IconTap(LucideR.drawable.lucide_ic_copy, "نسخ", onClick = { editor.copySelected() }, enabled = hasSel)
                IconTap(null, "لصق", onClick = { editor.pasteClip() }, enabled = editor.canPaste, outlined = true)
            }
            GlassDivider(false)
            Box {
                IconTap(null, "${(editor.scale * 100f).roundToInt()}%", onClick = { zoomOpen = true }, outlined = true, more = true)
                MenuItems(
                    zoomOpen,
                    listOf(
                        MenuEntry("ملاءمة") { editor.fit() },
                        MenuEntry("كل اللوحات", editor.boards.size > 1) { editor.fitAll() },
                        MenuEntry("تكبير 25%") { editor.zoomTo(0.25f) },
                        MenuEntry("تكبير 50%") { editor.zoomTo(0.5f) },
                        MenuEntry("تكبير 100%") { editor.zoomTo(1f) },
                        MenuEntry("تكبير 200%") { editor.zoomTo(2f) },
                        MenuEntry("تكبير 400%") { editor.zoomTo(4f) },
                    ),
                ) { zoomOpen = false }
            }
            GlassDivider(false)
            IconTap(iconOf("حذف"), "حذف", onClick = { editor.deleteSelected() }, enabled = hasSel)
            Box {
                IconTap(LucideR.drawable.lucide_ic_chevron_down, "المزيد", onClick = { moreOpen = true })
                MenuItems(
                    moreOpen,
                    listOf(
                        MenuEntry("قص", hasSel) { editor.cutSelected() }.withIcon(LucideR.drawable.lucide_ic_scissors),
                        MenuEntry("نسخ", hasSel) { editor.copySelected() }.withIcon(LucideR.drawable.lucide_ic_copy),
                        MenuEntry("ملاءمة") { editor.fit() },
                        MenuEntry("لصق", editor.canPaste) { editor.pasteClip() },
                        MenuEntry("مساعدة") { open("help") },
                    ),
                ) { moreOpen = false }
            }
            GlassDivider(false)
            IconTap(LucideR.drawable.lucide_ic_layers, "طبقات", onClick = {
                editor.selectTool(Tool.Select)
                open("layers")
            })
        }
    }
}
