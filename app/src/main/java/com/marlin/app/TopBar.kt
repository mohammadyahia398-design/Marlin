package com.marlin.app

import com.composables.icons.lucide.R as LucideR
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

/**
 * The floating glass bar over the canvas: back and project name, history, zoom, clipboard, delete,
 * help, the «…» menu and the panel button. On a narrow screen the name shrinks first, and clipboard,
 * delete and help move into «…».
 */
@Composable
fun TopBar(
    editor: Editor,
    projectName: String,
    panelOpen: Boolean,
    onBack: () -> Unit,
    onRename: () -> Unit,
    open: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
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
        // Cut, copy, paste, delete and help show in the bar only where it has room (tablet, landscape).
        val wide = maxWidth >= 520.dp
        // Deselect and order need still more room.
        val roomy = maxWidth >= 780.dp
        Row(
            Modifier.widthIn(max = maxWidth).glass(shape).padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconTap(LucideR.drawable.lucide_ic_chevron_left, "رجوع", onClick = onBack)
            ProjectChip(projectName, onRename, Modifier.weight(1f, fill = false))
            GlassDivider(false)
            IconTap(iconOf("تراجع"), "تراجع", onClick = { editor.undo() }, enabled = editor.canUndo)
            IconTap(iconOf("إعادة"), "إعادة", onClick = { editor.redo() }, enabled = editor.canRedo)
            if (wide) {
                GlassDivider(false)
                IconTap(LucideR.drawable.lucide_ic_scissors, "قص", onClick = { editor.cutSelected() }, enabled = hasSel)
                IconTap(LucideR.drawable.lucide_ic_copy, "نسخ", onClick = { editor.copySelected() }, enabled = hasSel)
                IconTap(LucideR.drawable.lucide_ic_copy_check, "تكرار", onClick = { editor.duplicateSelected() }, enabled = hasSel)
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
            if (roomy) {
                IconTap(LucideR.drawable.lucide_ic_square_x, "إلغاء التحديد", onClick = { editor.clearSelection() }, enabled = hasSel)
                IconTap(LucideR.drawable.lucide_ic_bring_to_front, "للأمام", onClick = { editor.bringToFront() }, enabled = hasSel)
                IconTap(LucideR.drawable.lucide_ic_send_to_back, "للخلف", onClick = { editor.sendToBack() }, enabled = hasSel)
            }
            if (wide) {
                GlassDivider(false)
                IconTap(iconOf("حذف"), "حذف", onClick = { editor.deleteSelected() }, enabled = hasSel)
                IconTap(R.drawable.ic_marlin_help, "مساعدة", onClick = { open("help") })
            }
            GlassDivider(false)
            Box {
                IconTap(R.drawable.ic_marlin_more, "المزيد", onClick = { moreOpen = true })
                val entries = mutableListOf(
                    MenuEntry("قص", hasSel) { editor.cutSelected() }.withIcon(LucideR.drawable.lucide_ic_scissors),
                    MenuEntry("نسخ", hasSel) { editor.copySelected() }.withIcon(LucideR.drawable.lucide_ic_copy),
                    MenuEntry("لصق", editor.canPaste) { editor.pasteClip() },
                )
                if (!wide) entries.add(MenuEntry("حذف", hasSel) { editor.deleteSelected() }.withIcon(LucideR.drawable.lucide_ic_trash_2))
                if (!roomy) {
                    entries.add(MenuEntry("إلغاء التحديد", hasSel) { editor.clearSelection() }.withIcon(LucideR.drawable.lucide_ic_square_x))
                    entries.add(MenuEntry("للأمام", hasSel) { editor.bringToFront() }.withIcon(LucideR.drawable.lucide_ic_bring_to_front))
                    entries.add(MenuEntry("للخلف", hasSel) { editor.sendToBack() }.withIcon(LucideR.drawable.lucide_ic_send_to_back))
                }
                entries.add(MenuEntry("ملاءمة") { editor.fit() })
                entries.add(MenuEntry("مساعدة") { open("help") })
                MenuItems(moreOpen, entries) { moreOpen = false }
            }
            IconTap(LucideR.drawable.lucide_ic_layers, "اللوحة", active = panelOpen, onClick = {
                editor.selectTool(Tool.Select)
                open("layers")
            })
        }
    }
}

/** The project's name with a small arrow: touching it asks for a new name. */
@Composable
private fun ProjectChip(name: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)
            .defaultMinSize(minHeight = 38.dp)
            .padding(start = 8.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            name,
            color = Soft.ink,
            fontSize = 14.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        Icon(
            painterResource(LucideR.drawable.lucide_ic_chevron_down),
            contentDescription = "اسم المشروع",
            tint = Soft.ink.copy(alpha = 0.5f),
            modifier = Modifier.size(16.dp),
        )
    }
}
