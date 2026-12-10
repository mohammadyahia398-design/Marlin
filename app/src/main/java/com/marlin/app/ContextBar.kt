package com.marlin.app

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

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
    when (editor.tool) {
        Tool.Corner -> ActionRow {
            ActionButton(if (editor.allCorners) "✓ كل الزوايا" else "كل الزوايا", true) { editor.toggleAllCorners() }
            val shown = editor.activeCorner?.let { editor.single?.cornerKinds?.get(it) } ?: editor.single?.cornerKind ?: CornerKind.Round
            ActionButton((if (editor.activeCorner != null && !editor.allCorners) "نوع الزاوية: " else "النوع: ") + shown.label, editor.single != null) {
                editor.cycleCornerKind()
            }
            ActionButton("زوايا حادة", editor.single?.corners?.isNotEmpty() == true) { editor.sharpenCorners() }
            ShapeActions(editor)
        }
        Tool.Point -> ActionRow {
            val a = editor.activeAnchorData
            ActionButton(if (editor.pointMulti) "✓ عدة نقاط" else "عدة نقاط", true) { editor.togglePointMulti() }
            if (editor.pointMulti) {
                val count = editor.chosenPoints.size
                ActionButton("كل النقاط", editor.single != null) { editor.chooseAllPoints() }
                ActionButton("إلغاء التحديد", count > 0) { editor.clearPoints() }
                ActionButton("حذف النقاط ($count)", count > 0) { editor.deleteChosenPoints() }
                ActionButton("دمج نقطتين", count == 2) { editor.joinChosenPoints() }
            }
            ActionButton(editor.convertLabel, editor.canConvert) { editor.toggleSmooth() }
            ActionButton("مقابض مستقلة", a?.smooth == true) { editor.breakHandles() }
            ActionButton("حذف نقطة", a != null) { editor.deleteSelectedPoint() }
            ActionButton("إغلاق المسار", a != null) { editor.closeActivePath() }
            ActionButton("مقص", a != null) { editor.cutAtPoint() }
            ShapeActions(editor)
        }
        Tool.Builder -> {
            ActionRow { BuilderSwatches(editor) }
            ActionRow {
                for (m in BuildMode.entries) {
                    ActionButton(if (editor.buildMode == m) "✓ ${m.label}" else m.label, true) {
                        editor.chooseBuildMode(m)
                    }
                }
                ActionButton(
                    if (editor.gapSize > 0f) "سدّ الفجوات: ${fmt(editor.gapSize)}" else "سدّ الفجوات",
                    true,
                ) { open("gaps") }
                ActionButton("تم", true) { editor.finishBuild() }
                ActionButton("إلغاء", true) { editor.cancelBuild() }
            }
        }
        Tool.LivePaint -> {
            ActionRow { BuilderSwatches(editor) }
            ActionRow {
                for (m in LivePaintMode.entries) {
                    ActionButton(if (editor.lpMode == m) "✓ ${m.label}" else m.label, true) {
                        editor.chooseLivePaintMode(m)
                    }
                }
                ActionButton("سماكة الحد: ${fmt(editor.lpWidth)}", true) { open("lpwidth") }
                ActionButton("تقسيم المحدد", editor.selectedIds.size >= 2) { editor.livePaint() }
                ActionButton(
                    if (editor.gapSize > 0f) "سدّ الفجوات: ${fmt(editor.gapSize)}" else "سدّ الفجوات",
                    true,
                ) { open("gaps") }
                ActionButton("تم", true) { editor.selectTool(Tool.Select) }
            }
        }
        Tool.Squares -> ActionRow {
            val any = editor.filled.isNotEmpty()
            ActionButton("الشبكة: ${editor.squares.cols} × ${editor.squares.rows}", !any) { open("squares") }
            ActionButton(if (editor.erasing) "✓ ممحاة" else "ممحاة", true) { editor.toggleErasing() }
            ActionButton("مسح", any) { editor.clearSquares() }
            ActionButton(if (editor.soloPick) "✓ كل مربع وحده" else "كل مربع وحده", true) { editor.toggleSoloPick() }
            ActionButton("تم", true) { editor.finishSquares() }
            ActionButton("إلغاء", true) { editor.cancelSquares() }
        }
        Tool.Pencil -> ActionRow {
            if (editor.brush.mode == BrushMode.Pencil) {
                ActionButton(if (editor.shaperOn) "✓ Shaper" else "Shaper", true) { editor.toggleShaper() }
                ActionButton(if (editor.pencilPressureOn) "✓ الضغط والميل" else "الضغط والميل", true) { editor.togglePencilPressure() }
                ActionButton(if (editor.pencilMerge) "✓ دمج مع المحدد" else "دمج مع المحدد", true) { editor.togglePencilMerge() }
                ActionButton("شكل جديد", editor.selectedIds.isNotEmpty()) { editor.newPencilShape() }
                ActionButton("السُمك: ${fmt(editor.pencilWidth)}", true) { open("pencil") }
                ActionButton("لون", editor.selectedIds.isNotEmpty()) { open("color") }
            } else {
                if (editor.brush.mode != BrushMode.Scissors) {
                    ActionButton("الحجم: ${editor.brushSizeLabel()}", true) { editor.cycleBrushSize() }
                }
                if (editor.brush.mode == BrushMode.Eraser) {
                    ActionButton(if (editor.brush.invert) "✓ عكس" else "عكس", true) { editor.toggleEraserInvert() }
                }
                if (editor.brush.mode == BrushMode.Blob) {
                    ActionButton("شكل جديد", editor.selectedIds.isNotEmpty()) { editor.newPencilShape() }
                }
                ActionButton("تم", true) { editor.selectTool(Tool.Select) }
            }
        }
        Tool.Knife -> ActionRow {
            ActionButton(if (editor.knifeFree) "مستقيم" else "✓ مستقيم", true) { editor.toggleKnifeFree(false) }
            ActionButton(if (editor.knifeFree) "✓ حر" else "حر", true) { editor.toggleKnifeFree(true) }
            ActionButton("تم", true) { editor.selectTool(Tool.Select) }
            ActionButton("حذف الشكل", editor.selectedIds.isNotEmpty()) { editor.deleteSelected() }
        }
        Tool.Gradient -> ActionRow {
            ActionButton(if (editor.gradRadial) "خطي" else "✓ خطي", true) { editor.setGradientRadial(false) }
            ActionButton(if (editor.gradRadial) "✓ دائري" else "دائري", true) { editor.setGradientRadial(true) }
            ActionButton("إزالة التدرج", editor.selectedShapes.any { it.gradient != null }) { editor.removeGradient() }
            ActionButton("تم", true) { editor.selectTool(Tool.Select) }
        }
        Tool.Slice -> ActionRow {
            val any = editor.slices.isNotEmpty()
            ActionButton("تصدير الشرائح: ${editor.slices.size}", any) { open("slices") }
            ActionButton("حذف الشريحة", editor.sliceSel in editor.slices.indices) { editor.deleteSlice() }
            ActionButton("مسح الكل", any) { editor.clearSlices() }
            ActionButton("تم", true) { editor.selectTool(Tool.Select) }
        }
        Tool.Measure -> ActionRow {
            val has = editor.measureLine != null
            ActionButton("تثبيت البعد", has) { editor.pinDimension() }
            ActionButton("مسح القياس", has) { editor.restoreMeasure(null) }
            ActionButton("تم", true) { editor.selectTool(Tool.Select) }
        }
        Tool.Pen -> ActionRow {
            val n = editor.penAnchors.size
            ActionButton("إنهاء", n >= 2) { editor.finishPen(false) }
            ActionButton("إغلاق", n >= 3) { editor.finishPen(true) }
            ActionButton("إلغاء", n >= 1) { editor.cancelPen() }
        }
        Tool.Board -> ActionRow {
            val n = editor.boardPoints.size
            ActionButton("إنهاء", n >= 2) { editor.finishBoard(false) }
            ActionButton("إغلاق", n >= 3) { editor.finishBoard(true) }
            ActionButton("إلغاء", n >= 1) { editor.cancelBoard() }
            ActionButton(if (editor.soloPick) "✓ كل شكل وحده" else "كل شكل وحده", true) { editor.toggleSoloPick() }
            ActionButton("المسافة: ${fmt(editor.gridStep)}", n == 0) { open("grid") }
        }
        else -> SelectionBar(editor, open)
    }
}

@Composable
private fun ShapeActions(editor: Editor) {
    val any = editor.selectedIds.isNotEmpty()
    ActionButton("نسخ الشكل", any) { editor.duplicateSelected() }
    ActionButton("حذف الشكل", any) { editor.deleteSelected() }
}

/** The selection menus that stay in sight; the others go under «⋯». */
private val SHOWN_GROUPS = listOf("نمط", "تحويل", "ترتيب")

@Composable
private fun SelectionBar(editor: Editor, open: (String) -> Unit) {
    ActionRow {
        // The button lives in the floating multi-select bar; here it stays searchable.
        Searchable("", listOf(MenuEntry("تحديد متعدد", true) { editor.toggleMultiSelect() }))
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
        SectionMenu(
            open,
            "المزيد",
            groups.map { g -> g.title to g.entries.map { plainName(it.label) } },
            groups.flatMap { it.entries },
        ) { open = false }
    }
}
