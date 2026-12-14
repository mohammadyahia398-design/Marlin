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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/**
 * Glass capsules over the canvas: back, the layers panel, hide and the project name (plain text, a tap renames it);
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
    /** Compact screens: one more capsule at the end (undo, redo, color, menu, full screen). */
    trailing: (@Composable RowScope.() -> Unit)? = null,
    fullscreen: Boolean = false,
    onFullscreen: () -> Unit = {},
) {
    val narrow = LocalNarrow.current
    val barTap = Modifier.size(Dimens.touchBar)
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
        BoxWithConstraints(modifier.fillMaxWidth().padding(horizontal = Dimens.edgeTight, vertical = Dimens.edgeTight)) {
            val nameMax = maxWidth * 0.4f
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Dimens.pad8),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Capsule {
                    IconTap(LucideR.drawable.lucide_ic_chevron_left, stringResource(R.string.topbar_back), onClick = onBack, modifier = barTap)
                    if (!narrow) {
                        IconTap(LucideR.drawable.lucide_ic_layers, stringResource(R.string.topbar_layers), active = panelOpen, modifier = barTap, onClick = {
                            editor.selectTool(Tool.Select)
                            open("layers")
                        })
                        IconTap(LucideR.drawable.lucide_ic_eye_off, stringResource(R.string.topbar_hide), onClick = onHide, modifier = barTap)
                    }
                    // The name is plain text at the end of the first group (a tap renames it), cut with «…» when long.
                    val nameLabel = stringResource(R.string.topbar_project_name, projectName)
                    Box(
                        Modifier
                            .widthIn(max = nameMax)
                            .heightIn(min = Dimens.touchBar)
                            .clickable(onClickLabel = nameLabel, role = Role.Button, onClick = onRename)
                            .padding(horizontal = Dimens.pad8),
                        contentAlignment = Alignment.Center,
                    ) {
                        BasicText(
                            projectName.ifBlank { nameLabel },
                            style = TextStyle(color = Palette.white, fontSize = Dimens.textBody),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Box(Modifier.weight(1f))
                Capsule {
                    Box {
                        IconTap(R.drawable.ic_marlin_wrench, stringResource(R.string.topbar_tools), onClick = { toolsOpen = true }, modifier = barTap)
                        ToolsMenu(toolsOpen, editor, open, files) { toolsOpen = false }
                    }
                    Box {
                        IconTap(R.drawable.ic_marlin_more, stringResource(R.string.topbar_more), onClick = { moreOpen = true }, modifier = barTap)
                        PopMenu(
                            moreOpen,
                            listOf(
                                MenuEntry(stringResource(R.string.topbar_project_name, projectName)) { onRename() },
                                MenuEntry(stringResource(R.string.common_cut), hasSel) { editor.cutSelected() }.withIcon(LucideR.drawable.lucide_ic_scissors),
                                MenuEntry(stringResource(R.string.common_copy), hasSel) { editor.copySelected() }.withIcon(LucideR.drawable.lucide_ic_copy),
                                MenuEntry(stringResource(R.string.common_paste), editor.canPaste) { editor.pasteClip() },
                                MenuEntry(stringResource(R.string.common_paste_in_place), editor.canPaste) { editor.pasteInPlace() }.withIcon(LucideR.drawable.lucide_ic_copy_check),
                                MenuEntry(if (editor.showDims) stringResource(R.string.topbar_hide_dims) else stringResource(R.string.topbar_show_dims)) { editor.showDims = !editor.showDims }.withIcon(LucideR.drawable.lucide_ic_ruler),
                                MenuEntry(stringResource(R.string.topbar_help)) { open("help") }.withIcon(R.drawable.ic_marlin_help),
                            ) + if (narrow) listOf(
                                MenuEntry(stringResource(R.string.topbar_hide)) { onHide() }.withIcon(LucideR.drawable.lucide_ic_eye_off),
                                MenuEntry(if (fullscreen) stringResource(R.string.dock_fullscreen_exit) else stringResource(R.string.dock_fullscreen)) { onFullscreen() }
                                    .withIcon(if (fullscreen) LucideR.drawable.lucide_ic_minimize_2 else LucideR.drawable.lucide_ic_maximize_2),
                            ) else emptyList(),
                        ) { moreOpen = false }
                    }
                }
                if (trailing != null) Capsule { trailing() }
            }
        }
    }
}

/** A dark glass rounded group of the top bar. */
@Composable
private fun Capsule(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier.glass(CircleShape).padding(horizontal = Dimens.pad4),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}
