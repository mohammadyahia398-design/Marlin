package com.marlin.app

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource

/** Options of the current tool, or of the selection. */
@Composable
fun ContextBar(editor: Editor, open: (String) -> Unit) {
    if (editor.perspCorners != null) {
        ActionRow {
            ActionButtonRes("تم", R.string.common_done, true) { editor.applyPerspective() }
            ActionButtonRes("إلغاء", R.string.common_cancel, true) { editor.cancelPerspective() }
        }
        return
    }
    if (editor.warpNodes != null) {
        ActionRow {
            ActionButtonRes("تم", R.string.common_done, true) { editor.applyWarp() }
            ActionButtonRes("إلغاء", R.string.common_cancel, true) { editor.cancelWarp() }
        }
        return
    }
    if (editor.maskEdit != null) {
        ActionRow {
            ActionButtonRes("تم", R.string.common_done, true) { editor.maskEditDone() }
        }
        return
    }
    when (editor.tool) {
        Tool.Corner -> ActionBar {
            add(if (editor.allCorners) "✓ كل الزوايا" else "كل الزوايا", nameRes = R.string.ctx_all_corners) { editor.toggleAllCorners() }
            val shown = editor.activeCorner?.let { editor.single?.cornerKinds?.get(it) } ?: editor.single?.cornerKind ?: CornerKind.Round
            val own = editor.activeCorner != null && !editor.allCorners
            add(
                (if (own) "نوع الزاوية: " else "النوع: ") + shown.label, editor.single != null,
                nameRes = if (own) R.string.ctx_corner_kind_own else R.string.ctx_corner_kind, args = listOf(StrRes(shown.strRes())),
            ) {
                editor.cycleCornerKind()
            }
            add("زوايا حادة", editor.single?.corners?.isNotEmpty() == true, nameRes = R.string.ctx_sharp_corners) { editor.sharpenCorners() }
            shapeActions(editor)
        }
        Tool.Point -> PointContext(editor, open)
        Tool.Builder -> {
            ActionRow { BuilderColorDot(editor) }
            val palette = builderPalette(LocalContext.current.applicationContext)
            ActionBar(9) {
                for (m in BuildMode.entries) {
                    add(if (editor.buildMode == m) "✓ ${m.label}" else m.label, nameRes = m.strRes()) { editor.chooseBuildMode(m) }
                }
                for ((name, v) in GAP_PRESETS) {
                    add(if (editor.gapSize == v) "✓ فجوات: $name" else "فجوات: $name", nameRes = R.string.ctx_gap_preset, args = listOf(StrRes(sizeNameRes(name)))) { editor.pickGapPreset(v) }
                }
                more(if (editor.gapSize > 0f) "سدّ الفجوات: ${fmt(editor.gapSize)}" else "سدّ الفجوات", nameRes = if (editor.gapSize > 0f) R.string.ctx_close_gaps_value else R.string.ctx_close_gaps, args = listOf(fmt(editor.gapSize))) { open("gaps") }
                more("اللون السابق", nameRes = R.string.ctx_prev_color) { editor.cycleBuildColor(palette, -1) }
                more("اللون التالي", nameRes = R.string.ctx_next_color) { editor.cycleBuildColor(palette, 1) }
                more(if (editor.buildMergeSwatch) "لون الدمج: الحوامل" else "لون الدمج: الرسم", nameRes = if (editor.buildMergeSwatch) R.string.ctx_merge_color_swatch else R.string.ctx_merge_color_draw) { editor.toggleBuildMergeSwatch() }
                more(if (editor.buildStraight) "✓ خط مستقيم" else "خط مستقيم", nameRes = R.string.builder_straight) { editor.toggleBuildStraight() }
                more(if (editor.buildInstant) "✓ تطبيق فوري" else "تطبيق فوري", nameRes = R.string.ctx_instant) { editor.toggleBuildInstant() }
                more(if (editor.buildOpenClosed) "✓ المسار المفتوح المملوء مغلق" else "المسار المفتوح المملوء مغلق", nameRes = R.string.ctx_open_filled_closed) { editor.toggleBuildOpenClosed() }
                more("خيارات البنّاء", nameRes = R.string.ctx_builder_options) { open("builderopts") }
                add("تم", pinned = true, nameRes = R.string.common_done) { editor.finishBuild() }
                add("إلغاء", pinned = true, nameRes = R.string.common_cancel) { editor.cancelBuild() }
            }
        }
        Tool.LivePaint -> {
            ActionBar(5, lead = { BuilderColorDot(editor) }) {
                for (m in LivePaintMode.entries) {
                    add(if (editor.lpMode == m) "✓ ${m.label}" else m.label, nameRes = m.strRes()) { editor.chooseLivePaintMode(m) }
                }
                add("سماكة الحد: ${fmt(editor.lpWidth)}", nameRes = R.string.ctx_lp_width, args = listOf(fmt(editor.lpWidth))) { open("lpwidth") }
                add("تقسيم المحدد", editor.selectedIds.size >= 2, nameRes = R.string.ctx_lp_split) { editor.livePaint() }
                add(if (editor.gapSize > 0f) "سدّ الفجوات: ${fmt(editor.gapSize)}" else "سدّ الفجوات", nameRes = if (editor.gapSize > 0f) R.string.ctx_close_gaps_value else R.string.ctx_close_gaps, args = listOf(fmt(editor.gapSize))) { open("gaps") }
                add("تم", pinned = true, nameRes = R.string.common_done) { editor.selectTool(Tool.Select) }
            }
        }
        Tool.Squares -> ActionBar {
            val any = editor.filled.isNotEmpty()
            add("الشبكة: ${editor.squares.cols} × ${editor.squares.rows}", !any, nameRes = R.string.ctx_squares_grid, args = listOf(editor.squares.cols, editor.squares.rows)) { open("squares") }
            add(if (editor.erasing) "✓ ممحاة" else "ممحاة", nameRes = R.string.ctx_eraser) { editor.toggleErasing() }
            add("مسح", any, nameRes = R.string.ctx_clear) { editor.clearSquares() }
            add(if (editor.soloPick) "✓ كل مربع وحده" else "كل مربع وحده", nameRes = R.string.ctx_solo_square) { editor.toggleSoloPick() }
            add("تم", pinned = true, nameRes = R.string.common_done) { editor.finishSquares() }
            add("إلغاء", pinned = true, nameRes = R.string.common_cancel) { editor.cancelSquares() }
        }
        Tool.Pencil -> ActionBar(6) {
            if (editor.brush.mode == BrushMode.Pencil) {
                add(if (editor.shaperOn) "✓ Shaper" else "Shaper") { editor.toggleShaper() }
                add(if (editor.pencilPressureOn) "✓ الضغط والميل" else "الضغط والميل", nameRes = R.string.ctx_pressure) { editor.togglePencilPressure() }
                add(if (editor.pencilMerge) "✓ دمج مع المحدد" else "دمج مع المحدد", nameRes = R.string.ctx_merge_selected) { editor.togglePencilMerge() }
                add("شكل جديد", editor.selectedIds.isNotEmpty(), nameRes = R.string.ctx_new_shape) { editor.newPencilShape() }
                add("السُمك: ${fmt(editor.pencilWidth)}", nameRes = R.string.ctx_width_value, args = listOf(fmt(editor.pencilWidth))) { open("pencil") }
                add("لون", editor.selectedIds.isNotEmpty(), nameRes = R.string.ctx_color) { open("color") }
            } else {
                if (editor.brush.mode != BrushMode.Scissors) {
                    add("الحجم: ${editor.brushSizeLabel()}", nameRes = R.string.ctx_size_value, args = listOf(brushSizeArg(editor))) { editor.cycleBrushSize() }
                }
                if (editor.brush.mode == BrushMode.Eraser) {
                    add(if (editor.brush.invert) "✓ عكس" else "عكس", nameRes = R.string.ctx_invert) { editor.toggleEraserInvert() }
                }
                if (editor.brush.mode == BrushMode.Blob) {
                    add("شكل جديد", editor.selectedIds.isNotEmpty(), nameRes = R.string.ctx_new_shape) { editor.newPencilShape() }
                }
                add("تم", pinned = true, nameRes = R.string.common_done) { editor.selectTool(Tool.Select) }
            }
        }
        Tool.Gradient -> ActionBar {
            add(if (editor.gradRadial) "خطي" else "✓ خطي", nameRes = R.string.ctx_grad_linear) { editor.setGradientRadial(false) }
            add(if (editor.gradRadial) "✓ دائري" else "دائري", nameRes = R.string.ctx_grad_radial) { editor.setGradientRadial(true) }
            add("إزالة التدرج", editor.selectedShapes.any { it.gradient != null }, nameRes = R.string.ctx_grad_remove) { editor.removeGradient() }
            add("تم", pinned = true, nameRes = R.string.common_done) { editor.selectTool(Tool.Select) }
        }
        Tool.Slice -> ActionBar {
            val any = editor.slices.isNotEmpty()
            add("تصدير الشرائح: ${editor.slices.size}", any, nameRes = R.string.ctx_slices_export, args = listOf(editor.slices.size)) { open("slices") }
            add("حذف الشريحة", editor.sliceSel in editor.slices.indices, nameRes = R.string.ctx_slice_delete) { editor.deleteSlice() }
            add("مسح الكل", any, nameRes = R.string.ctx_clear_all) { open("confirmClearSlices") }
            add("تم", pinned = true, nameRes = R.string.common_done) { editor.selectTool(Tool.Select) }
        }
        Tool.Measure -> ActionBar {
            val has = editor.measureLine != null
            add("تثبيت البعد", has, nameRes = R.string.ctx_pin_dimension) { editor.pinDimension() }
            add("مسح القياس", has, nameRes = R.string.ctx_clear_measure) { editor.restoreMeasure(null) }
            add("تم", pinned = true, nameRes = R.string.common_done) { editor.selectTool(Tool.Select) }
        }
        // Pen and knife: in the dock's capsule on a roomy screen; here only where the dock has no capsule.
        Tool.Pen, Tool.Knife -> if (LocalCompact.current) DockToolBar(editor)
        Tool.Board -> ActionBar {
            val n = editor.boardPoints.size
            add("إنهاء", n >= 2, nameRes = R.string.ctx_finish) { editor.finishBoard(false) }
            add("إغلاق", n >= 3, nameRes = R.string.common_close) { editor.finishBoard(true) }
            add("إلغاء", n >= 1, nameRes = R.string.common_cancel) { editor.cancelBoard() }
            add(if (editor.soloPick) "✓ كل شكل وحده" else "كل شكل وحده", nameRes = R.string.ctx_solo_shape) { editor.toggleSoloPick() }
            add("الشبكة: ${editor.gridKind.label}", n == 0, nameRes = R.string.ctx_board_grid, args = listOf(StrRes(editor.gridKind.strRes()))) { open("grid") }
            add(
                "الزوايا: ${BOARD_CORNER_NAMES[editor.boardCorner]} ${fmt(editor.boardCut * 100f)}%",
                nameRes = R.string.ctx_board_corner, args = listOf(StrRes(boardCornerRes(editor.boardCorner)), fmt(editor.boardCut * 100f)),
            ) { open("boardCorner") }
        }
        else -> SelectionBar(editor, open)
    }
}

/** The buttons of the pen and the knife: they sit in the dock's capsule, not in a bar of their own. Null for any other tool. */
internal fun dockToolItems(editor: Editor): List<ActionList.Item>? = when (editor.tool) {
    Tool.Pen -> ActionList().apply {
        val n = editor.penAnchors.size
        add("إنهاء", n >= 2, nameRes = R.string.ctx_finish) { editor.finishPen(false) }
        add("إغلاق", n >= 3, nameRes = R.string.common_close) { editor.finishPen(true) }
        add("إلغاء", n >= 1, nameRes = R.string.common_cancel) { editor.cancelPen() }
    }.items
    Tool.Knife -> ActionList().apply {
        add(if (editor.knifeFree) "مستقيم" else "✓ مستقيم", nameRes = R.string.ctx_knife_straight) { editor.toggleKnifeFree(false) }
        add(if (editor.knifeFree) "✓ حر" else "حر", nameRes = R.string.ctx_knife_free) { editor.toggleKnifeFree(true) }
        add("تم", pinned = true, nameRes = R.string.common_done) { editor.selectTool(Tool.Select) }
        add("حذف الشكل", editor.selectedIds.isNotEmpty(), nameRes = R.string.ctx_delete_shape) { editor.deleteSelected() }
    }.items
    else -> null
}

/** Pen and knife where the dock has no capsule (the compact screen): their buttons in one row, as before. */
@Composable
private fun DockToolBar(editor: Editor) {
    val items = dockToolItems(editor) ?: return
    ActionRow { for (e in items) ActionItem(e) }
}

private fun ActionList.shapeActions(editor: Editor) {
    val any = editor.selectedIds.isNotEmpty()
    add("نسخ الشكل", any, nameRes = R.string.menu_duplicate) { editor.duplicateSelected() }
    add("حذف الشكل", any) { editor.deleteSelected() }
}

private fun BuildMode.strRes(): Int = when (this) {
    BuildMode.Merge -> R.string.ctx_build_merge
    BuildMode.Delete -> R.string.ctx_build_delete
    BuildMode.Paint -> R.string.ctx_build_paint
}

private fun LivePaintMode.strRes(): Int = when (this) {
    LivePaintMode.Fill -> R.string.ctx_lp_fill
    LivePaintMode.Edge -> R.string.ctx_lp_edge
    LivePaintMode.Clear -> R.string.ctx_lp_clear
}

private fun CornerKind.strRes(): Int = when (this) {
    CornerKind.Round -> R.string.ctx_corner_round
    CornerKind.Chamfer -> R.string.ctx_corner_chamfer
    CornerKind.Inverted -> R.string.ctx_corner_inverted
}

private fun GridKind.strRes(): Int = when (this) {
    GridKind.Square -> R.string.ctx_grid_square
    GridKind.Triangle -> R.string.ctx_grid_triangle
    GridKind.Hex -> R.string.ctx_grid_hex
}

/** The name of a gap preset in [GAP_PRESETS] (its Arabic key), as a string resource. */
private fun sizeNameRes(key: String): Int = when (key) {
    "صغير" -> R.string.ctx_size_small
    "متوسط" -> R.string.ctx_size_medium
    else -> R.string.ctx_size_large
}

private fun boardCornerRes(i: Int): Int = when (i) {
    0 -> R.string.ctx_bcorner_square
    1 -> R.string.ctx_bcorner_quarter
    else -> R.string.ctx_bcorner_half
}

/** The brush size as shown: a named size, or its number when it is none of them. */
private fun brushSizeArg(editor: Editor): Any = when (BRUSH_SIZES.indexOf(editor.brush.size)) {
    0 -> StrRes(R.string.ctx_size_small)
    1 -> StrRes(R.string.ctx_size_mid)
    2 -> StrRes(R.string.ctx_size_large)
    else -> editor.brushSizeLabel()
}

/** The shown name of a selection menu's title in [selectionGroups] (its Arabic key), as a string resource. */
private fun groupRes(title: String): Int = when (title) {
    "تحديد" -> R.string.ctx_grp_select
    "نمط" -> R.string.ctx_grp_style
    "محاذاة" -> R.string.ctx_grp_align
    "تحويل" -> R.string.ctx_grp_transform
    "دمج" -> R.string.ctx_grp_merge
    "أقنعة" -> R.string.ctx_grp_masks
    "مسار" -> R.string.ctx_grp_path
    "تأثير" -> R.string.ctx_grp_effect
    "ترتيب" -> R.string.ctx_grp_order
    "هندسة" -> R.string.ctx_grp_geometry
    "تكرار" -> R.string.ctx_grp_repeat
    else -> R.string.topbar_more
}

/** The buttons of a context bar, listed in order; [pinned] ones (like «تم») always stay in sight. */
internal class ActionList {
    class Item(
        val label: String, val enabled: Boolean, val pinned: Boolean, val onClick: () -> Unit,
        val later: Boolean = false, val nameRes: Int? = null, val args: List<Any> = emptyList(),
    )

    val items = ArrayList<Item>()

    fun add(label: String, enabled: Boolean = true, pinned: Boolean = false, nameRes: Int? = null, args: List<Any> = emptyList(), onClick: () -> Unit) {
        items.add(Item(label, enabled, pinned, onClick, nameRes = nameRes, args = args))
    }

    /** A button that always waits under «⋯». */
    fun more(label: String, enabled: Boolean = true, nameRes: Int? = null, args: List<Any> = emptyList(), onClick: () -> Unit) {
        items.add(Item(label, enabled, false, onClick, later = true, nameRes = nameRes, args = args))
    }
}

/**
 * A context bar of at most [max] buttons: the pinned ones and the first of the rest stay in sight, and
 * what does not fit goes under «⋯» (still two taps away, and still found by the command search).
 */
@Composable
internal fun ActionBar(max: Int = 5, lead: @Composable () -> Unit = {}, build: ActionList.() -> Unit) {
    val all = ActionList().apply(build).items
    var open by remember { mutableStateOf(false) }
    ActionRow {
        lead()
        if (all.size <= max && all.none { it.later }) {
            for (e in all) ActionItem(e)
        } else {
            var room = max - 1 - all.count { it.pinned }
            val shown = ArrayList<ActionList.Item>()
            val rest = ArrayList<ActionList.Item>()
            for (e in all) {
                if (e.pinned || (!e.later && room-- > 0)) shown.add(e) else rest.add(e)
            }
            for (e in shown) ActionItem(e)
            val entries = rest.map { i -> MenuEntry(i.label, i.enabled, i.onClick).also { it.res = i.nameRes; it.args = i.args } }
            Searchable("", entries)
            Box {
                IconTap(R.drawable.ic_marlin_more, stringResource(R.string.topbar_more), onClick = { open = true }, outlined = true)
                PopMenu(open, entries) { open = false }
            }
        }
    }
}

@Composable
private fun ActionItem(e: ActionList.Item) {
    if (e.nameRes != null) ActionButtonRes(e.label, e.nameRes, e.enabled, e.args, e.onClick) else ActionButton(e.label, e.enabled, e.onClick)
}

@Composable
private fun SelectionBar(editor: Editor, open: (String) -> Unit) {
    val sel = editor.selectedShapes
    val groups = selectionGroups(editor, open)
    // With nothing selected there is nothing to offer here (the ways of selecting are in [SelectBar]), but the way out of a group.
    if (sel.isEmpty()) {
        if (editor.scope.isNotEmpty()) ActionRow { ActionButtonRes("خروج من المجموعة", R.string.ctx_exit_group, true) { editor.exitGroup() } }
        return
    }
    ActionRow {
        // Two shapes or more: the three shape operations and the builder (on these shapes) come first, one tap each.
        // Plain buttons: the «دمج» menu under «⋯» already offers the operations to the command search.
        if (sel.size >= 2) {
            IconTap(iconOf("دمج"), stringResource(R.string.menu_union), onClick = { editor.combine(BoolOp.Union) }, outlined = true)
            IconTap(iconOf("طرح"), stringResource(R.string.selm_subtract), onClick = { editor.combine(BoolOp.Difference) }, outlined = true)
            IconTap(iconOf("تقاطع"), stringResource(R.string.selm_intersect), onClick = { editor.combine(BoolOp.Intersect) }, outlined = true)
            IconTap(iconOf("بنّاء"), stringResource(R.string.rail_tool_builder), onClick = { editor.useBuilder() }, outlined = true)
        }
        // Style, transform and order stay in sight; the rest waits under «⋯». The four quick actions float under the selection.
        val shown = listOf("نمط", "تحويل", "ترتيب")
        for (g in selectionMore(groups, sel.size)) if (g.title in shown) MenuButton(g.title, true, g.entries, groupRes(g.title))
        Searchable("", listOf(MenuEntry("حذف", true) { editor.deleteSelected() }.shownAs(R.string.common_delete)))
        MoreMenu(selectionMore(groups, sel.size), shown)
    }
}

/** «دمج» and «أقنعة» need two shapes, as «دمج» did before the masks moved out of it. */
private fun selectionMore(groups: List<ToolGroup>, count: Int): List<ToolGroup> = groups.map { g ->
    if ((g.title == "دمج" || g.title == "أقنعة") && count < 2) {
        ToolGroup(g.title, g.entries.map { e -> MenuEntry(e.label, false, e.onClick).also {
            it.icon = e.icon
            it.res = e.res
            it.args = e.args
            it.why = R.string.why_need_two
        } })
    } else {
        g
    }
}

/** The point tool: five buttons in sight, the rest under «⋯». */
@Composable
private fun PointContext(editor: Editor, open: (String) -> Unit) {
    val a = editor.activeAnchorData
    val can = editor.canConvert
    val count = editor.chosenPoints.size
    var more by remember { mutableStateOf(false) }
    val rest = ArrayList<MenuEntry>()
    rest.add(MenuEntry("مقص", a != null) { editor.cutAtPoint() }.shownAs(R.string.menu_cut_at_point).also { it.why = R.string.why_need_point })
    rest.add(MenuEntry("إغلاق المسار", a != null) { editor.closeActivePath() }.shownAs(R.string.ctx_close_path))
    rest.add(MenuEntry("مقابض مستقلة", a?.smooth == true) { editor.breakHandles() }.shownAs(R.string.ctx_break_handles))
    rest.add(MenuEntry("ممحاة المسار") { editor.useBrush(BrushMode.PathEraser) }.withIcon(R.drawable.ph_ic_eraser).shownAs(R.string.rail_tool_path_eraser))
    rest.add(MenuEntry("أرقام العقد", a != null) { open("nodes") }.shownAs(R.string.ctx_node_numbers))
    rest.add(MenuEntry("مساواة المقابض", can) { editor.equalizeHandles() }.shownAs(R.string.ctx_equalize_handles))
    rest.add(MenuEntry("حذف مع حفظ الشكل", can) { editor.deleteKeepingShape() }.shownAs(R.string.ctx_delete_keep_shape))
    rest.add(MenuEntry("إضافة نقاط", can) { editor.addPointsBetween() }.shownAs(R.string.ctx_add_points))
    if (editor.pointMulti) {
        rest.add(MenuEntry("كل النقاط", editor.single != null) { editor.chooseAllPoints() }.shownAs(R.string.ctx_all_points))
        rest.add(MenuEntry("إلغاء التحديد", count > 0) { editor.clearPoints() }.shownAs(R.string.ctx_deselect))
        rest.add(MenuEntry("دمج نقطتين", count == 2) { editor.joinChosenPoints() }.shownAs(R.string.menu_join_points).also { it.why = R.string.why_need_two_points })
    }
    val any = editor.selectedIds.isNotEmpty()
    rest.add(MenuEntry("نسخ الشكل", any) { editor.duplicateSelected() }.shownAs(R.string.menu_duplicate))
    rest.add(MenuEntry("حذف الشكل", any) { editor.deleteSelected() }.shownAs(R.string.ctx_delete_shape))
    ActionRow {
        val smooth = a?.smooth == true
        val convert = if (smooth) "نقطة حادة" else "نقطة ناعمة"
        val convertName = stringResource(if (smooth) R.string.ctx_sharp_point else R.string.ctx_smooth_point)
        val addName = "إضافة نقطة"
        Searchable(stringResource(R.string.ctx_grp_points), rest + listOf(
            MenuEntry(addName, a != null) { editor.addPointAfterActive() }.shownAs(R.string.ctx_add_point),
            MenuEntry(convert, a != null) { editor.toggleSmooth() }.shownAs(if (smooth) R.string.ctx_sharp_point else R.string.ctx_smooth_point),
            MenuEntry("حذف نقطة", a != null) { editor.deleteSelectedPoint() }.shownAs(R.string.ctx_delete_point),
            MenuEntry(if (editor.pointMulti) "✓ عدة نقاط" else "عدة نقاط") { editor.togglePointMulti() }.shownAs(R.string.ctx_multi_points),
        ))
        IconTap(iconOf(addName), stringResource(R.string.ctx_add_point), onClick = { editor.addPointAfterActive() }, enabled = a != null, outlined = true)
        IconTap(iconOf(convert), convertName, onClick = { editor.toggleSmooth() }, enabled = a != null, outlined = true)
        if (editor.pointMulti) {
            IconTap(iconOf("حذف النقاط"), stringResource(R.string.ctx_delete_points), onClick = { editor.deleteChosenPoints() }, enabled = count > 0, value = "$count", outlined = true)
        } else {
            IconTap(iconOf("حذف نقطة"), stringResource(R.string.ctx_delete_point), onClick = { editor.deleteSelectedPoint() }, enabled = a != null, outlined = true)
        }
        IconTap(iconOf("عدة نقاط"), stringResource(R.string.ctx_multi_points), onClick = { editor.togglePointMulti() }, active = editor.pointMulti, outlined = true)
        Box {
            IconTap(R.drawable.ic_marlin_more, stringResource(R.string.topbar_more), onClick = { more = true }, outlined = true)
            PopMenu(more, rest) { more = false }
        }
    }
}

/** «⋯»: the selection menus as folding sections, so every command stays two taps away; the [shown] ones are already searchable from their own button. */
@Composable
private fun MoreMenu(groups: List<ToolGroup>, shown: List<String> = emptyList()) {
    var open by remember { mutableStateOf(false) }
    // A menu that cannot work now (as «دمج» with one shape) offers nothing to the search, as its button did.
    for (g in groups) if (g.title !in shown) Searchable(stringResource(groupRes(g.title)), if (g.entries.none { it.enabled }) emptyList() else g.entries)
    Box {
        IconTap(R.drawable.ic_marlin_more, stringResource(R.string.topbar_more), onClick = { open = true }, outlined = true)
        PopMenu(
            open,
            groups.flatMap { it.entries },
            beside = true,
            sections = groups.map { g -> g.title to g.entries.map { plainName(it.label) } },
            sectionNames = groups.associate { it.title to groupRes(it.title) },
            menu = "more",
        ) { open = false }
    }
}
