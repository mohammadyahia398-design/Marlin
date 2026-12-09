package com.marlin.app

import com.composables.icons.lucide.R as LucideR
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * Three dark capsules over the canvas: back; the main tools, the layers panel and the color;
 * then the wrench (view and search) and «…» (project name, clipboard, delete, order, help).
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
    var toolsOpen by remember { mutableStateOf(false) }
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
    OnDark {
        BoxWithConstraints(modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = if (LocalCompact.current) 2.dp else 4.dp)) {
            // A very narrow screen drops «قلم»; it stays in «رسم» on the left.
            val roomy = maxWidth >= 336.dp
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Capsule {
                    IconTap(LucideR.drawable.lucide_ic_chevron_left, "رجوع", onClick = onBack)
                }
                Capsule {
                    IconTap(iconOf("تحديد"), "تحديد", active = editor.tool == Tool.Select, onClick = { editor.selectTool(Tool.Select) })
                    if (roomy) {
                        IconTap(iconOf("قلم"), "قلم", active = editor.tool == Tool.Pen && !editor.curvature, onClick = { editor.usePen(false) })
                    }
                    IconTap(
                        iconOf("قلم حر"),
                        "قلم حر",
                        active = editor.tool == Tool.Pencil && editor.brush.mode == BrushMode.Pencil,
                        onClick = { editor.useBrush(BrushMode.Pencil) },
                    )
                    IconTap(LucideR.drawable.lucide_ic_layers, "اللوحة", active = panelOpen, onClick = {
                        editor.selectTool(Tool.Select)
                        open("layers")
                    })
                    ColorDot(editor.selectedShapes.firstOrNull()?.color) {
                        if (editor.selectedIds.isEmpty()) editor.message = "حدّد شكلًا لتغيير لونه" else open("color")
                    }
                }
                Capsule {
                    Box {
                        IconTap(R.drawable.ic_marlin_wrench, "أدوات", onClick = { toolsOpen = true })
                        MenuItems(
                            toolsOpen,
                            listOf(
                                MenuEntry("بحث") { open("search") },
                                MenuEntry("ملاءمة") { editor.fit() },
                                MenuEntry("كل اللوحات", editor.boards.size > 1) { editor.fitAll() },
                                MenuEntry("التكبير الآن: ${(editor.scale * 100f).roundToInt()}%", false) {},
                                MenuEntry("تكبير 25%") { editor.zoomTo(0.25f) },
                                MenuEntry("تكبير 50%") { editor.zoomTo(0.5f) },
                                MenuEntry("تكبير 100%") { editor.zoomTo(1f) },
                                MenuEntry("تكبير 200%") { editor.zoomTo(2f) },
                                MenuEntry("تكبير 400%") { editor.zoomTo(4f) },
                            ),
                        ) { toolsOpen = false }
                    }
                    Box {
                        IconTap(R.drawable.ic_marlin_more, "المزيد", onClick = { moreOpen = true })
                        MenuItems(
                            moreOpen,
                            listOf(
                                MenuEntry("اسم المشروع: $projectName") { onRename() },
                                MenuEntry("قص", hasSel) { editor.cutSelected() }.withIcon(LucideR.drawable.lucide_ic_scissors),
                                MenuEntry("نسخ", hasSel) { editor.copySelected() }.withIcon(LucideR.drawable.lucide_ic_copy),
                                MenuEntry("تكرار", hasSel) { editor.duplicateSelected() }.withIcon(LucideR.drawable.lucide_ic_copy_check),
                                MenuEntry("لصق", editor.canPaste) { editor.pasteClip() },
                                MenuEntry("حذف", hasSel) { editor.deleteSelected() }.withIcon(LucideR.drawable.lucide_ic_trash_2),
                                MenuEntry("إلغاء التحديد", hasSel) { editor.clearSelection() }.withIcon(LucideR.drawable.lucide_ic_square_x),
                                MenuEntry("للأمام", hasSel) { editor.bringToFront() }.withIcon(LucideR.drawable.lucide_ic_bring_to_front),
                                MenuEntry("للخلف", hasSel) { editor.sendToBack() }.withIcon(LucideR.drawable.lucide_ic_send_to_back),
                                MenuEntry(if (editor.showDims) "إخفاء المقاسات" else "إظهار المقاسات") { editor.showDims = !editor.showDims }.withIcon(LucideR.drawable.lucide_ic_ruler),
                                MenuEntry("ملاءمة") { editor.fit() },
                                MenuEntry("مساعدة") { open("help") },
                            ),
                        ) { moreOpen = false }
                    }
                }
            }
        }
    }
}

/** One dark rounded group of the top bar. */
@Composable
private fun Capsule(content: @Composable RowScope.() -> Unit) {
    Row(
        Modifier.glass(RoundedCornerShape(24.dp)).padding(2.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

/** The color of the first selected shape; an empty ring when nothing is selected. */
@Composable
private fun ColorDot(color: Long?, onClick: () -> Unit) {
    Box(
        Modifier
            .size(40.dp)
            .clip(CircleShape)
            .clickable(onClickLabel = "لون", onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(22.dp)
                .background(if (color != null) Color(color) else Color.Transparent, CircleShape)
                .border(1.5.dp, Color(0xCCFFFFFF), CircleShape),
        )
    }
}
