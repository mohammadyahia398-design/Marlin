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

/** One tool button the top bar shows when there is room for it. */
private class BarTool(val icon: Int?, val name: Int, val active: Boolean, val enabled: Boolean, val pick: () -> Unit)

/**
 * Three glass capsules over the canvas: back, the wrench and the editing tools (select shows here only while the tool column is off); the project name and «…»;
 * the builder, the drawing tools, the layers panel and the color. Narrow screens keep layers and color in the
 * dock, and the tools that do not fit stay in the tool column.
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
    var adjustOpen by remember { mutableStateOf(false) }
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
            // The name shows from 600dp; on a phone it stays in «…».
            val named = maxWidth >= Dimens.barNameFrom
            // Room the fixed parts take: back, wrench, wand, «…», layers, capsule padding, gaps, the name and [trailing].
            val fixed = Dimens.touchBar * (if (narrow) 4 else 5) + Dimens.pad8 * 7 +
                (if (narrow || trailing != null) 0.dp else Dimens.touchBar) +
                (if (named) Dimens.barName else 0.dp) +
                (if (trailing != null) Dimens.touchBar * 5 + Dimens.pad8 * 2 else 0.dp)
            // The tools by how often they are used: the first ones stay longest.
            val builder = BarTool(iconOf("بنّاء"), R.string.rail_tool_builder, editor.tool == Tool.Builder, true) {
                if (editor.tool == Tool.Builder) open("builderopts") else editor.useBuilder()
            }
            val select = BarTool(iconOf("تحديد"), R.string.rail_tool_select, editor.tool == Tool.Select, true) { editor.selectTool(Tool.Select) }
            val pen = BarTool(iconOf("قلم"), R.string.rail_tool_pen, editor.tool == Tool.Pen && !editor.curvature, true) { editor.usePen(false) }
            val points = BarTool(iconOf("نقاط"), R.string.rail_tool_points, editor.tool == Tool.Point, true) { editor.selectTool(Tool.Point) }
            val eraser = BarTool(iconOf("ممحاة"), R.string.rail_tool_eraser, editor.tool == Tool.Pencil && editor.brush.mode == BrushMode.Eraser, true) {
                editor.useBrush(BrushMode.Eraser)
            }
            val pencil = BarTool(iconOf("قلم حر"), R.string.rail_tool_pencil, editor.tool == Tool.Pencil && editor.brush.mode == BrushMode.Pencil, true) {
                editor.useBrush(BrushMode.Pencil)
            }
            val transform = BarTool(LucideR.drawable.lucide_ic_scaling, R.string.transform_title, false, hasSel) { open("transform") }
            val room = ((maxWidth - fixed) / Dimens.touchBar).toInt().coerceAtLeast(1)
            val kept = listOfNotNull(builder, select.takeUnless { UiPrefs.railOn }, pen, points, eraser, pencil, transform)
                .take(room).toSet()
            @Composable
            fun Tools(vararg list: BarTool) = list.filter { it in kept }.forEach {
                IconTap(it.icon, stringResource(it.name), onClick = it.pick, enabled = it.enabled, active = it.active, modifier = barTap)
            }
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Dimens.pad8),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Capsule {
                    IconTap(LucideR.drawable.lucide_ic_chevron_left, stringResource(R.string.topbar_back), onClick = onBack, modifier = barTap)
                    Box {
                        IconTap(R.drawable.ic_marlin_wrench, stringResource(R.string.topbar_tools), onClick = { toolsOpen = true }, modifier = barTap)
                        ToolsMenu(toolsOpen, editor, open, files) { toolsOpen = false }
                    }
                    Box {
                        IconTap(LucideR.drawable.lucide_ic_wand_sparkles, stringResource(R.string.adjust_title), onClick = { adjustOpen = true }, modifier = barTap)
                        AdjustMenu(adjustOpen, editor, open) { adjustOpen = false }
                    }
                    Tools(select, points, transform)
                }
                Box(Modifier.weight(1f))
                Capsule {
                    if (named) {
                        // The name is plain text before «…» (a tap renames it), cut with «…» when long.
                        val nameLabel = stringResource(R.string.topbar_project_name, projectName)
                        Box(
                            Modifier
                                .widthIn(max = Dimens.barName)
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
                                MenuEntry(stringResource(R.string.topbar_hide)) { onHide() }.withIcon(LucideR.drawable.lucide_ic_eye_off),
                            ) + if (narrow) listOf(
                                MenuEntry(if (fullscreen) stringResource(R.string.dock_fullscreen_exit) else stringResource(R.string.dock_fullscreen)) { onFullscreen() }
                                    .withIcon(if (fullscreen) LucideR.drawable.lucide_ic_minimize_2 else LucideR.drawable.lucide_ic_maximize_2),
                            ) else emptyList(),
                        ) { moreOpen = false }
                    }
                }
                Box(Modifier.weight(1f))
                Capsule {
                    Tools(builder, pen, pencil, eraser)
                    if (!narrow) {
                        IconTap(LucideR.drawable.lucide_ic_layers, stringResource(R.string.topbar_layers), active = panelOpen, modifier = barTap, onClick = {
                            editor.selectTool(Tool.Select)
                            open("layers")
                        })
                        // Compact screens carry the color button in [trailing].
                        if (trailing == null) ColorDockButton(editor, open, glassed = false)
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
        modifier.glass(CircleShape, tint = Palette.glassSurfaceDeep).padding(horizontal = Dimens.pad4),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}
