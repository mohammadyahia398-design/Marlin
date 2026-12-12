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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

/**
 * One slim dark capsule over the canvas: back, the layers panel,
 * the wrench (every command, in sections) and «…» (project name, clipboard, dimensions, help).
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
            MenuEntry(stringResource(R.string.topbar_undo), editor.canUndo) { editor.undo() },
            MenuEntry(stringResource(R.string.topbar_redo), editor.canRedo) { editor.redo() },
            MenuEntry(stringResource(R.string.common_cut), hasSel) { editor.cutSelected() },
            MenuEntry(stringResource(R.string.common_copy), hasSel) { editor.copySelected() },
            MenuEntry(stringResource(R.string.common_paste), editor.canPaste) { editor.pasteClip() },
            MenuEntry(stringResource(R.string.common_paste_in_place), editor.canPaste) { editor.pasteInPlace() }.withIcon(LucideR.drawable.lucide_ic_copy_check),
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
                    IconTap(LucideR.drawable.lucide_ic_chevron_left, stringResource(R.string.topbar_back), onClick = onBack)
                    IconTap(LucideR.drawable.lucide_ic_layers, stringResource(R.string.topbar_layers), active = panelOpen, onClick = {
                        editor.selectTool(Tool.Select)
                        open("layers")
                    })
                    IconTap(LucideR.drawable.lucide_ic_eye_off, stringResource(R.string.topbar_hide), onClick = onHide)
                    Box {
                        IconTap(R.drawable.ic_marlin_wrench, stringResource(R.string.topbar_tools), onClick = { toolsOpen = true })
                        ToolsMenu(toolsOpen, editor, open, files) { toolsOpen = false }
                    }
                    Box {
                        IconTap(R.drawable.ic_marlin_more, stringResource(R.string.topbar_more), onClick = { moreOpen = true })
                        PopMenu(
                            moreOpen,
                            listOf(
                                MenuEntry(stringResource(R.string.topbar_project_name, projectName)) { onRename() },
                                MenuEntry(stringResource(R.string.common_cut), hasSel) { editor.cutSelected() }.withIcon(LucideR.drawable.lucide_ic_scissors),
                                MenuEntry(stringResource(R.string.common_copy), hasSel) { editor.copySelected() }.withIcon(LucideR.drawable.lucide_ic_copy),
                                MenuEntry(stringResource(R.string.common_paste), editor.canPaste) { editor.pasteClip() },
                                MenuEntry(stringResource(R.string.common_paste_in_place), editor.canPaste) { editor.pasteInPlace() }.withIcon(LucideR.drawable.lucide_ic_copy_check),
                                MenuEntry(if (editor.showDims) stringResource(R.string.topbar_hide_dims) else stringResource(R.string.topbar_show_dims)) { editor.showDims = !editor.showDims }.withIcon(LucideR.drawable.lucide_ic_ruler),
                                MenuEntry(stringResource(R.string.topbar_help)) { open("help") },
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
