package com.marlin.app

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.composables.icons.lucide.R as LucideR

/** Options of the current tool, or of the selection. */
@Composable
fun ContextBar(editor: Editor, open: (String) -> Unit) {
    if (editor.perspCorners != null) {
        ActionRow {
            ActionButton("تم", true) { editor.applyPerspective() }
            ActionButton("إلغاء", true) { editor.cancelPerspective() }
        }
        return
    }
    if (editor.maskEdit != null) {
        ActionRow {
            ActionButton("تم", true) { editor.maskEditDone() }
        }
        return
    }
    when (editor.tool) {
        Tool.Corner -> ActionBar {
            add(if (editor.allCorners) "✓ كل الزوايا" else "كل الزوايا") { editor.toggleAllCorners() }
            val shown = editor.activeCorner?.let { editor.single?.cornerKinds?.get(it) } ?: editor.single?.cornerKind ?: CornerKind.Round
            add((if (editor.activeCorner != null && !editor.allCorners) "نوع الزاوية: " else "النوع: ") + shown.label, editor.single != null) {
                editor.cycleCornerKind()
            }
            add("زوايا حادة", editor.single?.corners?.isNotEmpty() == true) { editor.sharpenCorners() }
            shapeActions(editor)
        }
        Tool.Point -> PointContext(editor, open)
        Tool.Builder -> {
            ActionRow { BuilderSwatches(editor) }
            val palette = builderPalette(LocalContext.current.applicationContext)
            ActionBar(9) {
                for (m in BuildMode.entries) {
                    add(if (editor.buildMode == m) "✓ ${m.label}" else m.label) { editor.chooseBuildMode(m) }
                }
                for ((name, v) in GAP_PRESETS) {
                    add(if (editor.gapSize == v) "✓ فجوات: $name" else "فجوات: $name") { editor.pickGapPreset(v) }
                }
                more(if (editor.gapSize > 0f) "سدّ الفجوات: ${fmt(editor.gapSize)}" else "سدّ الفجوات") { open("gaps") }
                more("اللون السابق") { editor.cycleBuildColor(palette, -1) }
                more("اللون التالي") { editor.cycleBuildColor(palette, 1) }
                more(if (editor.buildMergeSwatch) "لون الدمج: الحوامل" else "لون الدمج: الرسم") { editor.toggleBuildMergeSwatch() }
                more(if (editor.buildStraight) "✓ خط مستقيم" else "خط مستقيم") { editor.toggleBuildStraight() }
                more(if (editor.buildInstant) "✓ تطبيق فوري" else "تطبيق فوري") { editor.toggleBuildInstant() }
                more(if (editor.buildOpenClosed) "✓ المسار المفتوح المملوء مغلق" else "المسار المفتوح المملوء مغلق") { editor.toggleBuildOpenClosed() }
                more("خيارات البنّاء") { open("builderopts") }
                add("تم", pinned = true) { editor.finishBuild() }
                add("إلغاء", pinned = true) { editor.cancelBuild() }
            }
        }
        Tool.LivePaint -> {
            ActionRow { BuilderSwatches(editor) }
            ActionBar(8) {
                for (m in LivePaintMode.entries) {
                    add(if (editor.lpMode == m) "✓ ${m.label}" else m.label) { editor.chooseLivePaintMode(m) }
                }
                add("سماكة الحد: ${fmt(editor.lpWidth)}") { open("lpwidth") }
                add("تقسيم المحدد", editor.selectedIds.size >= 2) { editor.livePaint() }
                add(if (editor.gapSize > 0f) "سدّ الفجوات: ${fmt(editor.gapSize)}" else "سدّ الفجوات") { open("gaps") }
                add("تم", pinned = true) { editor.selectTool(Tool.Select) }
            }
        }
        Tool.Squares -> ActionBar {
            val any = editor.filled.isNotEmpty()
            add("الشبكة: ${editor.squares.cols} × ${editor.squares.rows}", !any) { open("squares") }
            add(if (editor.erasing) "✓ ممحاة" else "ممحاة") { editor.toggleErasing() }
            add("مسح", any) { editor.clearSquares() }
            add(if (editor.soloPick) "✓ كل مربع وحده" else "كل مربع وحده") { editor.toggleSoloPick() }
            add("تم", pinned = true) { editor.finishSquares() }
            add("إلغاء", pinned = true) { editor.cancelSquares() }
        }
        Tool.Pencil -> ActionBar(6) {
            if (editor.brush.mode == BrushMode.Pencil) {
                add(if (editor.shaperOn) "✓ Shaper" else "Shaper") { editor.toggleShaper() }
                add(if (editor.pencilPressureOn) "✓ الضغط والميل" else "الضغط والميل") { editor.togglePencilPressure() }
                add(if (editor.pencilMerge) "✓ دمج مع المحدد" else "دمج مع المحدد") { editor.togglePencilMerge() }
                add("شكل جديد", editor.selectedIds.isNotEmpty()) { editor.newPencilShape() }
                add("السُمك: ${fmt(editor.pencilWidth)}") { open("pencil") }
                add("لون", editor.selectedIds.isNotEmpty()) { open("color") }
            } else {
                if (editor.brush.mode != BrushMode.Scissors) {
                    add("الحجم: ${editor.brushSizeLabel()}") { editor.cycleBrushSize() }
                }
                if (editor.brush.mode == BrushMode.Eraser) {
                    add(if (editor.brush.invert) "✓ عكس" else "عكس") { editor.toggleEraserInvert() }
                }
                if (editor.brush.mode == BrushMode.Blob) {
                    add("شكل جديد", editor.selectedIds.isNotEmpty()) { editor.newPencilShape() }
                }
                add("تم", pinned = true) { editor.selectTool(Tool.Select) }
            }
        }
        Tool.Knife -> ActionBar {
            add(if (editor.knifeFree) "مستقيم" else "✓ مستقيم") { editor.toggleKnifeFree(false) }
            add(if (editor.knifeFree) "✓ حر" else "حر") { editor.toggleKnifeFree(true) }
            add("تم", pinned = true) { editor.selectTool(Tool.Select) }
            add("حذف الشكل", editor.selectedIds.isNotEmpty()) { editor.deleteSelected() }
        }
        Tool.Gradient -> ActionBar {
            add(if (editor.gradRadial) "خطي" else "✓ خطي") { editor.setGradientRadial(false) }
            add(if (editor.gradRadial) "✓ دائري" else "دائري") { editor.setGradientRadial(true) }
            add("إزالة التدرج", editor.selectedShapes.any { it.gradient != null }) { editor.removeGradient() }
            add("تم", pinned = true) { editor.selectTool(Tool.Select) }
        }
        Tool.Slice -> ActionBar {
            val any = editor.slices.isNotEmpty()
            add("تصدير الشرائح: ${editor.slices.size}", any) { open("slices") }
            add("حذف الشريحة", editor.sliceSel in editor.slices.indices) { editor.deleteSlice() }
            add("مسح الكل", any) { open("confirmClearSlices") }
            add("تم", pinned = true) { editor.selectTool(Tool.Select) }
        }
        Tool.Measure -> ActionBar {
            val has = editor.measureLine != null
            add("تثبيت البعد", has) { editor.pinDimension() }
            add("مسح القياس", has) { editor.restoreMeasure(null) }
            add("تم", pinned = true) { editor.selectTool(Tool.Select) }
        }
        Tool.Pen -> ActionBar {
            val n = editor.penAnchors.size
            add("إنهاء", n >= 2) { editor.finishPen(false) }
            add("إغلاق", n >= 3) { editor.finishPen(true) }
            add("إلغاء", n >= 1) { editor.cancelPen() }
        }
        Tool.Board -> ActionBar {
            val n = editor.boardPoints.size
            add("إنهاء", n >= 2) { editor.finishBoard(false) }
            add("إغلاق", n >= 3) { editor.finishBoard(true) }
            add("إلغاء", n >= 1) { editor.cancelBoard() }
            add(if (editor.soloPick) "✓ كل شكل وحده" else "كل شكل وحده") { editor.toggleSoloPick() }
            add("الشبكة: ${editor.gridKind.label}", n == 0) { open("grid") }
            add("الزوايا: ${BOARD_CORNER_NAMES[editor.boardCorner]} ${fmt(editor.boardCut * 100f)}%") { open("boardCorner") }
        }
        else -> SelectionBar(editor, open)
    }
}

private fun ActionList.shapeActions(editor: Editor) {
    val any = editor.selectedIds.isNotEmpty()
    add("نسخ الشكل", any, nameRes = R.string.menu_duplicate) { editor.duplicateSelected() }
    add("حذف الشكل", any) { editor.deleteSelected() }
}

/** The buttons of a context bar, listed in order; [pinned] ones (like «تم») always stay in sight. */
internal class ActionList {
    class Item(val label: String, val enabled: Boolean, val pinned: Boolean, val onClick: () -> Unit, val later: Boolean = false, val nameRes: Int? = null)

    val items = ArrayList<Item>()

    fun add(label: String, enabled: Boolean = true, pinned: Boolean = false, nameRes: Int? = null, onClick: () -> Unit) {
        items.add(Item(label, enabled, pinned, onClick, nameRes = nameRes))
    }

    /** A button that always waits under «⋯». */
    fun more(label: String, enabled: Boolean = true, onClick: () -> Unit) {
        items.add(Item(label, enabled, false, onClick, later = true))
    }
}

/**
 * A context bar of at most [max] buttons: the pinned ones and the first of the rest stay in sight, and
 * what does not fit goes under «⋯» (still two taps away, and still found by the command search).
 */
@Composable
internal fun ActionBar(max: Int = 5, build: ActionList.() -> Unit) {
    val all = ActionList().apply(build).items
    var open by remember { mutableStateOf(false) }
    ActionRow {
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
            val entries = rest.map { i -> MenuEntry(i.label, i.enabled, i.onClick).also { it.res = i.nameRes } }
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
    if (e.nameRes != null) ActionButtonRes(e.label, e.nameRes, e.enabled, e.onClick) else ActionButton(e.label, e.enabled, e.onClick)
}

@Composable
private fun SelectionBar(editor: Editor, open: (String) -> Unit) {
    ActionRow {
        val sel = editor.selectedShapes
        val groups = selectionGroups(editor, open)
        // Multi-select: its own row, while the mode is on.
        if (editor.multiSelect && editor.pick.mode == PickMode.Off && !editor.eyedropperOn) {
            val n = sel.size
            IconTap(
                iconOf("تحديد متعدد"), "تحديد متعدد", onClick = { editor.toggleMultiSelect() },
                active = true, value = if (n > 0) "$n" else null,
            )
            IconTap(iconOf("تحديد الكل"), "تحديد الكل", onClick = { editor.selectAll() }, enabled = editor.shapes.isNotEmpty(), outlined = true)
            IconTap(iconOf("إلغاء التحديد"), "إلغاء التحديد", onClick = { editor.clearSelection() }, enabled = n > 0, outlined = true)
            IconTap(
                iconOf("حذف"), "حذف", onClick = { editor.deleteSelected() },
                enabled = n > 0, outlined = true, tint = Soft.danger,
            )
            Searchable("", listOf(MenuEntry("حذف", n > 0) { editor.deleteSelected() }))
            MoreMenu(selectionMore(groups, sel.size))
            return@ActionRow
        }
        // With nothing selected only the selection menu is offered, and the way out of a group.
        if (sel.isEmpty()) {
            if (editor.scope.isNotEmpty()) ActionButton("خروج من المجموعة", true) { editor.exitGroup() }
            MenuButton(groups[0].title, true, groups[0].entries)
            return@ActionRow
        }
        // Style, transform and order stay in sight; the rest waits under «⋯». The four quick actions float under the selection.
        val shown = listOf("نمط", "تحويل", "ترتيب")
        for (g in selectionMore(groups, sel.size)) if (g.title in shown) MenuButton(g.title, true, g.entries)
        Searchable("", listOf(MenuEntry("حذف", true) { editor.deleteSelected() }))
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
    rest.add(MenuEntry("إغلاق المسار", a != null) { editor.closeActivePath() })
    rest.add(MenuEntry("مقابض مستقلة", a?.smooth == true) { editor.breakHandles() })
    rest.add(MenuEntry("ممحاة المسار") { editor.useBrush(BrushMode.PathEraser) }.withIcon(LucideR.drawable.lucide_ic_eraser))
    rest.add(MenuEntry("أرقام العقد", a != null) { open("nodes") })
    rest.add(MenuEntry("مساواة المقابض", can) { editor.equalizeHandles() })
    rest.add(MenuEntry("حذف مع حفظ الشكل", can) { editor.deleteKeepingShape() })
    rest.add(MenuEntry("إضافة نقاط", can) { editor.addPointsBetween() })
    if (editor.pointMulti) {
        rest.add(MenuEntry("كل النقاط", editor.single != null) { editor.chooseAllPoints() })
        rest.add(MenuEntry("إلغاء التحديد", count > 0) { editor.clearPoints() })
        rest.add(MenuEntry("دمج نقطتين", count == 2) { editor.joinChosenPoints() }.shownAs(R.string.menu_join_points).also { it.why = R.string.why_need_two_points })
    }
    val any = editor.selectedIds.isNotEmpty()
    rest.add(MenuEntry("نسخ الشكل", any) { editor.duplicateSelected() }.shownAs(R.string.menu_duplicate))
    rest.add(MenuEntry("حذف الشكل", any) { editor.deleteSelected() })
    ActionRow {
        val smooth = a?.smooth == true
        val convert = if (smooth) "نقطة حادة" else "نقطة ناعمة"
        val addName = "إضافة نقطة"
        Searchable("نقاط", rest + listOf(
            MenuEntry(addName, a != null) { editor.addPointAfterActive() },
            MenuEntry(convert, a != null) { editor.toggleSmooth() },
            MenuEntry("حذف نقطة", a != null) { editor.deleteSelectedPoint() },
            MenuEntry(if (editor.pointMulti) "✓ عدة نقاط" else "عدة نقاط") { editor.togglePointMulti() },
        ))
        IconTap(iconOf(addName), addName, onClick = { editor.addPointAfterActive() }, enabled = a != null, outlined = true)
        IconTap(iconOf(convert), convert, onClick = { editor.toggleSmooth() }, enabled = a != null, outlined = true)
        if (editor.pointMulti) {
            IconTap(iconOf("حذف النقاط"), "حذف النقاط", onClick = { editor.deleteChosenPoints() }, enabled = count > 0, value = "$count", outlined = true)
        } else {
            IconTap(iconOf("حذف نقطة"), "حذف نقطة", onClick = { editor.deleteSelectedPoint() }, enabled = a != null, outlined = true)
        }
        IconTap(iconOf("عدة نقاط"), "عدة نقاط", onClick = { editor.togglePointMulti() }, active = editor.pointMulti, outlined = true)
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
    for (g in groups) if (g.title !in shown) Searchable(g.title, if (g.entries.none { it.enabled }) emptyList() else g.entries)
    Box {
        IconTap(R.drawable.ic_marlin_more, stringResource(R.string.topbar_more), onClick = { open = true }, outlined = true)
        PopMenu(
            open,
            groups.flatMap { it.entries },
            beside = true,
            sections = groups.map { g -> g.title to g.entries.map { plainName(it.label) } },
            menu = "المزيد",
        ) { open = false }
    }
}
