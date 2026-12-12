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

/**
 * One slim dark capsule over the canvas: back, the layers panel,
 * the wrench (every command, in sections) and «…» (project name, clipboard, delete, order, help).
 */
@Composable
fun TopBar(
    editor: Editor,
    projectName: String,
    panelOpen: Boolean,
    onBack: () -> Unit,
    onRename: () -> Unit,
    open: (String) -> Unit,
    files: FileActions,
    modifier: Modifier = Modifier,
    onHide: () -> Unit = {},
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
            MenuEntry("لصق في المكان", editor.canPaste) { editor.pasteInPlace() }.withIcon(LucideR.drawable.lucide_ic_copy_check),
        ),
    )
    OnDark {
        BoxWithConstraints(modifier.fillMaxWidth().padding(horizontal = Dimens.pad8, vertical = if (LocalCompact.current) Dimens.pad4 else Dimens.pad4)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Capsule {
                    IconTap(LucideR.drawable.lucide_ic_chevron_left, "رجوع", onClick = onBack)
                    IconTap(LucideR.drawable.lucide_ic_layers, "اللوحة", active = panelOpen, onClick = {
                        editor.selectTool(Tool.Select)
                        open("layers")
                    })
                    IconTap(LucideR.drawable.lucide_ic_eye_off, "إخفاء", onClick = onHide)
                    Box {
                        IconTap(R.drawable.ic_marlin_wrench, "أدوات", onClick = { toolsOpen = true })
                        ToolsMenu(toolsOpen, editor, open, files) { toolsOpen = false }
                    }
                    Box {
                        IconTap(R.drawable.ic_marlin_more, "المزيد", onClick = { moreOpen = true })
                        PopMenu(
                            moreOpen,
                            listOf(
                                MenuEntry("اسم المشروع: $projectName") { onRename() },
                                MenuEntry("قص", hasSel) { editor.cutSelected() }.withIcon(LucideR.drawable.lucide_ic_scissors),
                                MenuEntry("نسخ", hasSel) { editor.copySelected() }.withIcon(LucideR.drawable.lucide_ic_copy),
                                MenuEntry("تكرار", hasSel) { editor.duplicateSelected() }.withIcon(LucideR.drawable.lucide_ic_copy_check),
                                MenuEntry("لصق", editor.canPaste) { editor.pasteClip() },
                                MenuEntry("لصق في المكان", editor.canPaste) { editor.pasteInPlace() }.withIcon(LucideR.drawable.lucide_ic_copy_check),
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

/** The one dark rounded group of the top bar. */
@Composable
private fun Capsule(content: @Composable RowScope.() -> Unit) {
    Row(
        Modifier.glass(RoundedCornerShape(Dimens.pad16)).padding(Dimens.pad4),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}
