package com.marlin.app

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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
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
private class BarTool(val icon: Int?, val name: Int, val active: Boolean, val enabled: Boolean, val pick: () -> Unit) {
    /** A menu that opens under the button (brush kinds, eraser kinds), or null. */
    var menu: (@Composable () -> Unit)? = null
}

/**
 * Two glass capsules over the canvas (the start one light, the end one dark), in the Procreate order: on the start, back (gallery), the project name, the wrench (actions), the wand (adjustments,
 * with pathfinder and blend), select, transform and «…»; on the end, brush (pen, curve, free pencil), «تمازج» (blend, as the smudge slot), eraser (the shape
 * builder in delete mode; its menu holds the builder options, the free eraser and the path eraser), the layers panel and the color. Every tool also stays in
 * the tool column. Narrow screens keep layers and color in the dock, and the tools that do not fit stay in the tool column.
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
    /** Compact screens: one more capsule at the end (undo, redo, color, menu, full screen). */
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    val narrow = LocalNarrow.current
    val hasSel = editor.selectedIds.isNotEmpty()
    var toolsOpen by remember { mutableStateOf(false) }
    var moreOpen by remember { mutableStateOf(false) }
    var adjustOpen by remember { mutableStateOf(false) }
    var brushOpen by remember { mutableStateOf(false) }
    var eraserOpen by remember { mutableStateOf(false) }
    // The drawing tool the brush button picks next: 0 pen, 1 curve, 2 free pencil (follows what was picked last, here or in the tool column).
    var lastDraw by remember { mutableStateOf(0) }
    LaunchedEffect(editor.tool, editor.curvature, editor.brush.mode) {
        if (editor.tool == Tool.Pen) lastDraw = if (editor.curvature) 1 else 0
        if (editor.tool == Tool.Pencil && editor.brush.mode == BrushMode.Pencil) lastDraw = 2
    }
    Searchable(
        "",
        listOf(
            MenuEntry(stringResource(R.string.topbar_undo), editor.canUndo) { editor.undo() },
            MenuEntry(stringResource(R.string.topbar_redo), editor.canRedo) { editor.redo() },
            MenuEntry(stringResource(R.string.common_cut), hasSel) { editor.cutSelected() },
            MenuEntry(stringResource(R.string.common_copy), hasSel) { editor.copySelected() },
            MenuEntry(stringResource(R.string.common_paste), editor.canPaste) { editor.pasteClip() },
            MenuEntry(stringResource(R.string.common_paste_in_place), editor.canPaste) { editor.pasteInPlace() }.withIcon(R.drawable.ph_ic_copy_check),
        ),
    )
    BoxWithConstraints(modifier.fillMaxWidth().padding(horizontal = Dimens.edgeTight, vertical = Dimens.edgeTight)) {
        // The name shows from 600dp; on a phone it stays in «…».
        val named = maxWidth >= Dimens.barNameFrom
        // Room the fixed parts take: back, wrench, wand, «…», layers, capsule padding, gaps, the name and [trailing].
        val fixed = Dimens.touchBar * (if (narrow) 4 else 5) + Dimens.pad8 * 7 +
            (if (narrow || trailing != null) 0.dp else Dimens.touchBar) +
            (if (named) Dimens.barName else 0.dp) +
            (if (trailing != null) Dimens.touchBar * 5 + Dimens.pad8 * 2 else 0.dp)
        // The tools by how often they are used: the first ones stay longest.
        val select = BarTool(iconOf("تحديد"), R.string.rail_tool_select, editor.tool == Tool.Select, true) { editor.selectTool(Tool.Select) }
        val brushOn = editor.tool == Tool.Pen || (editor.tool == Tool.Pencil && editor.brush.mode == BrushMode.Pencil)
        val brush = BarTool(iconOf("قلم"), R.string.rail_tool_pen, brushOn, true) {
            if (brushOn) brushOpen = true else when (lastDraw) {
                1 -> editor.usePen(true)
                2 -> editor.useBrush(BrushMode.Pencil)
                else -> editor.usePen(false)
            }
        }.also {
            it.menu = {
                PopMenu(
                    brushOpen,
                    listOf(
                        MenuEntry("قلم") { editor.usePen(false) }.shownAs(R.string.rail_tool_pen),
                        MenuEntry("انحناء") { editor.usePen(true) }.shownAs(R.string.rail_tool_curve),
                        MenuEntry("قلم حر") { editor.useBrush(BrushMode.Pencil) }.shownAs(R.string.rail_tool_pencil),
                    ),
                ) { brushOpen = false }
            }
        }
        // The smudge slot: the blend command between two shapes (it opens its own dialog), not a raster smudge.
        val smudge = BarTool(R.drawable.ph_ic_blend, R.string.selm_blend, false, editor.canBlend) { open("blend") }
        val eraserOn = editor.tool == Tool.Builder ||
            (editor.tool == Tool.Pencil && (editor.brush.mode == BrushMode.Eraser || editor.brush.mode == BrushMode.PathEraser))
        val eraser = BarTool(iconOf("ممحاة"), R.string.rail_tool_eraser, eraserOn, true) {
            if (eraserOn) eraserOpen = true else eraseWithBuilder(editor)
        }.also {
            it.menu = {
                PopMenu(
                    eraserOpen,
                    listOf(
                        MenuEntry("بنّاء") { if (editor.tool == Tool.Builder) open("builderopts") else eraseWithBuilder(editor) }.shownAs(R.string.rail_tool_builder),
                        MenuEntry("ممحاة") { editor.useBrush(BrushMode.Eraser) }.shownAs(R.string.rail_tool_eraser),
                        MenuEntry("ممحاة المسار") { editor.useBrush(BrushMode.PathEraser) }.shownAs(R.string.rail_tool_path_eraser),
                    ),
                ) { eraserOpen = false }
            }
        }
        val transform = BarTool(R.drawable.ph_ic_scaling, R.string.transform_title, false, hasSel) { open("transform") }
        val room = ((maxWidth - fixed) / Dimens.touchBar).toInt().coerceAtLeast(1)
        val kept = listOf(brush, eraser, select, transform, smudge)
            .take(room).toSet()
        @Composable
        fun Tools(vararg list: BarTool) = list.filter { it in kept }.forEach {
            Box {
                BarButton(it.icon, stringResource(it.name), it.pick, enabled = it.enabled, active = it.active)
                it.menu?.invoke()
            }
        }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Dimens.pad8),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Capsule {
                BarButton(R.drawable.ph_ic_chevron_left, stringResource(R.string.topbar_back), onBack)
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
                            style = TextStyle(color = Soft.ink, fontSize = Dimens.textBody),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Box {
                    BarButton(R.drawable.ic_marlin_wrench, stringResource(R.string.topbar_tools), { toolsOpen = true })
                    ToolsMenu(toolsOpen, editor, open, files) { toolsOpen = false }
                }
                Box {
                    BarButton(R.drawable.ph_ic_wand_sparkles, stringResource(R.string.adjust_title), { adjustOpen = true })
                    AdjustMenu(adjustOpen, editor, open) { adjustOpen = false }
                }
                Tools(select, transform)
                Box {
                    BarButton(R.drawable.ic_marlin_more, stringResource(R.string.topbar_more), { moreOpen = true })
                    PopMenu(
                        moreOpen,
                        listOf(
                            MenuEntry(stringResource(R.string.topbar_project_name, projectName)) { onRename() },
                            MenuEntry(stringResource(R.string.common_cut), hasSel) { editor.cutSelected() }.withIcon(R.drawable.ph_ic_scissors),
                            MenuEntry(stringResource(R.string.common_copy), hasSel) { editor.copySelected() }.withIcon(R.drawable.ph_ic_copy),
                            MenuEntry(stringResource(R.string.common_paste), editor.canPaste) { editor.pasteClip() },
                            MenuEntry(stringResource(R.string.common_paste_in_place), editor.canPaste) { editor.pasteInPlace() }.withIcon(R.drawable.ph_ic_copy_check),
                            MenuEntry(if (editor.showDims) stringResource(R.string.topbar_hide_dims) else stringResource(R.string.topbar_show_dims)) { editor.showDims = !editor.showDims }.withIcon(R.drawable.ph_ic_ruler),
                            MenuEntry(stringResource(R.string.topbar_help)) { open("help") }.withIcon(R.drawable.ic_marlin_help),
                        ),
                    ) { moreOpen = false }
                }
            }
            Box(Modifier.weight(1f))
            Capsule(dark = true) {
                Tools(brush, smudge, eraser)
                BarButton(R.drawable.ph_ic_layers, stringResource(R.string.topbar_layers), {
                    editor.selectTool(Tool.Select)
                    open("layers")
                }, active = panelOpen)
                // Compact screens carry the color button in [trailing].
                if (!narrow && trailing == null) ColorDockButton(editor, open, glassed = false)
            }
            if (trailing != null) Capsule(dark = true) { trailing() }
        }
    }
}

/** One group of the top bar: a light capsule with ink icons, or a dark one with white icons. */
@Composable
private fun Capsule(dark: Boolean = false, content: @Composable RowScope.() -> Unit) {
    CompositionLocalProvider(LocalOnDark provides dark) {
        Row(
            Modifier.glass(CircleShape, tint = if (dark) Palette.barDark else Palette.barLight).padding(Dimens.pad4),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

/** A button of the top bar: the chosen one wears its capsule's disc, and a long press names it underneath. */
@Composable
private fun BarButton(icon: Int?, name: String, onClick: () -> Unit, enabled: Boolean = true, active: Boolean = false) {
    val dark = LocalOnDark.current
    val disc = if (dark) Palette.barDarkOn else Palette.barLightOn
    IconTap(
        icon, name, onClick = onClick, enabled = enabled, active = active, inkOnly = true, tipBelow = true,
        tint = if (dark) Palette.white else Soft.ink,
        modifier = Modifier.size(Dimens.touchBar).then(if (active) Modifier.background(disc, CircleShape) else Modifier),
    )
}

/** The eraser of the top bar: the shape builder in delete mode (it keeps its own options, reached from the eraser menu). */
private fun eraseWithBuilder(editor: Editor) {
    editor.useBuilder()
    if (editor.tool == Tool.Builder) editor.chooseBuildMode(BuildMode.Delete)
}
