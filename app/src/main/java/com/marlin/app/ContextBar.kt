package com.marlin.app

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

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
        Tool.Point -> ActionBar {
            val a = editor.activeAnchorData
            add(if (editor.pointMulti) "✓ عدة نقاط" else "عدة نقاط") { editor.togglePointMulti() }
            if (editor.pointMulti) {
                val count = editor.chosenPoints.size
                add("كل النقاط", editor.single != null) { editor.chooseAllPoints() }
                add("إلغاء التحديد", count > 0) { editor.clearPoints() }
                add("حذف النقاط ($count)", count > 0) { editor.deleteChosenPoints() }
                add("دمج نقطتين", count == 2) { editor.joinChosenPoints() }
            }
            add(editor.convertLabel, editor.canConvert) { editor.toggleSmooth() }
            add("مقابض مستقلة", a?.smooth == true) { editor.breakHandles() }
            add("حذف نقطة", a != null) { editor.deleteSelectedPoint() }
            add("إغلاق المسار", a != null) { editor.closeActivePath() }
            add("مقص", a != null) { editor.cutAtPoint() }
            shapeActions(editor)
        }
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
            add("مسح الكل", any) { editor.clearSlices() }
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
            add("المسافة: ${fmt(editor.gridStep)}", n == 0) { open("grid") }
        }
        else -> SelectionBar(editor, open)
    }
}

private fun ActionList.shapeActions(editor: Editor) {
    val any = editor.selectedIds.isNotEmpty()
    add("نسخ الشكل", any) { editor.duplicateSelected() }
    add("حذف الشكل", any) { editor.deleteSelected() }
}

/** The buttons of a context bar, listed in order; [pinned] ones (like «تم») always stay in sight. */
internal class ActionList {
    class Item(val label: String, val enabled: Boolean, val pinned: Boolean, val onClick: () -> Unit, val later: Boolean = false)

    val items = ArrayList<Item>()

    fun add(label: String, enabled: Boolean = true, pinned: Boolean = false, onClick: () -> Unit) {
        items.add(Item(label, enabled, pinned, onClick))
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
            for (e in all) ActionButton(e.label, e.enabled, e.onClick)
        } else {
            var room = max - 1 - all.count { it.pinned }
            val shown = ArrayList<ActionList.Item>()
            val rest = ArrayList<ActionList.Item>()
            for (e in all) {
                if (e.pinned || (!e.later && room-- > 0)) shown.add(e) else rest.add(e)
            }
            for (e in shown) ActionButton(e.label, e.enabled, e.onClick)
            val entries = rest.map { MenuEntry(it.label, it.enabled, it.onClick) }
            Searchable("", entries)
            Box {
                IconTap(R.drawable.ic_marlin_more, "المزيد", onClick = { open = true }, outlined = true)
                PopMenu(open, entries) { open = false }
            }
        }
    }
}

/** The selection menus that stay in sight; the others go under «⋯». */
private val SHOWN_GROUPS = listOf("نمط", "تحويل", "ترتيب")

@Composable
private fun SelectionBar(editor: Editor, open: (String) -> Unit) {
    ActionRow {
        val sel = editor.selectedShapes
        val groups = selectionGroups(editor, open)
        // With nothing selected only the selection menu is offered, and the way out of a group.
        if (sel.isEmpty()) {
            if (editor.scope.isNotEmpty()) ActionButton("خروج من المجموعة", true) { editor.exitGroup() }
            MenuButton(groups[0].title, true, groups[0].entries)
            return@ActionRow
        }
        // With a selection, «خروج من المجموعة» is in «ترتيب».
        for (g in groups.filter { it.title in SHOWN_GROUPS }) {
            MenuButton(g.title, true, g.entries)
        }
        MoreMenu(groups.filter { it.title !in SHOWN_GROUPS }.map { g ->
            // «دمج» needs two shapes, as its button did.
            if (g.title == "دمج" && sel.size < 2) {
                ToolGroup(g.title, g.entries.map { e -> MenuEntry(e.label, false, e.onClick).also { it.icon = e.icon } })
            } else {
                g
            }
        })
        Searchable("", listOf(MenuEntry("حذف", true) { editor.deleteSelected() }))
        IconTap(
            iconOf("حذف"), "حذف", onClick = { editor.deleteSelected() },
            outlined = true, tint = Soft.danger.copy(alpha = 0.75f),
        )
    }
}

/** «⋯»: the other selection menus as folding sections, so every command stays two taps away. */
@Composable
private fun MoreMenu(groups: List<ToolGroup>) {
    var open by remember { mutableStateOf(false) }
    // A menu that cannot work now (as «دمج» with one shape) offers nothing to the search, as its button did.
    for (g in groups) Searchable(g.title, if (g.entries.none { it.enabled }) emptyList() else g.entries)
    Box {
        IconTap(R.drawable.ic_marlin_more, "المزيد", onClick = { open = true }, outlined = true)
        PopMenu(
            open,
            groups.flatMap { it.entries },
            beside = true,
            sections = groups.map { g -> g.title to g.entries.map { plainName(it.label) } },
            menu = "المزيد",
        ) { open = false }
    }
}
