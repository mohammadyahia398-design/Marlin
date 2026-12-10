package com.marlin.app

import android.content.Context
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.R as LucideR

class MenuEntry(val label: String, val enabled: Boolean = true, val onClick: () -> Unit) {
    /** A Lucide drawable shown before the label, or null. */
    var icon: Int? = null

    fun withIcon(res: Int): MenuEntry {
        icon = res
        return this
    }
}

/** The entries as a grid of icons in a soft panel; an entry without an icon keeps a written row. */
@Composable
fun MenuItems(open: Boolean, entries: List<MenuEntry>, beside: Boolean = false, onClose: () -> Unit) {
    SoftMenu(open, onClose, beside) {
        // Written rows break the grid, the icons between them go four to a line.
        val lines = mutableListOf<MutableList<MenuEntry>>()
        for (e in entries) {
            val last = lines.lastOrNull()
            val joins = (iconOf(e.label) ?: e.icon) != null && last != null && last.size < 4 &&
                (iconOf(last[0].label) ?: last[0].icon) != null
            if (joins) last?.add(e) else lines.add(mutableListOf(e))
        }
        for (line in lines) {
            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.gapTight)) {
                for (e in line) {
                    IconTap(
                        iconOf(e.label) ?: e.icon,
                        e.label.removePrefix("✓ "),
                        onClick = {
                            onClose()
                            e.onClick()
                        },
                        enabled = e.enabled,
                        active = e.label.startsWith("✓ "),
                    )
                }
            }
        }
    }
}

@Composable
private fun MenuButton(label: String, enabled: Boolean, entries: List<MenuEntry>) {
    var open by remember { mutableStateOf(false) }
    Searchable(label, if (enabled) entries else emptyList())
    Box {
        IconTap(iconOf(label), label, onClick = { open = true }, enabled = enabled, outlined = true, more = true)
        MenuItems(open && enabled, entries) { open = false }
    }
}

/** Every button stays in sight: what does not fit on the line goes to the next one. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActionRow(content: @Composable RowScope.() -> Unit) {
    val shape = RoundedCornerShape(26.dp)
    val compact = LocalCompact.current
    OnDark {
        FlowRow(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.pad4, vertical = if (compact) Dimens.pad2 else Dimens.pad4)
                .glass(shape)
                .padding(horizontal = Dimens.pad4, vertical = if (compact) Dimens.pad2 else Dimens.pad4),
            horizontalArrangement = Arrangement.spacedBy(Dimens.pad4, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(Dimens.pad4),
        ) { content() }
    }
}

@Composable
private fun ActionButton(label: String, enabled: Boolean, onClick: () -> Unit) {
    Searchable("", listOf(MenuEntry(label, enabled, onClick)))
    IconTap(
        iconOf(label),
        label.removePrefix("✓ "),
        onClick = onClick,
        enabled = enabled,
        active = label.startsWith("✓ "),
        value = if (label.contains(": ")) label.substringAfter(": ") else null,
        outlined = true,
    )
}

/** A titled set of commands: a menu button of the selection bar and a section of «أدوات». */
class ToolGroup(val title: String, val entries: List<MenuEntry>)

/** The commands that work on the selection, in the order they are shown. «تحديد» comes first. */
fun selectionGroups(editor: Editor, open: (String) -> Unit): List<ToolGroup> {
    val sel = editor.selectedShapes
    val many = sel.size >= 2
    val three = sel.size >= 3
    val lines = sel.count { it.kind == ShapeKind.Line }
    val styled = sel.firstOrNull { it.kind != ShapeKind.Line }
    val style = mutableListOf(
        MenuEntry("لون") { open("color") },
        MenuEntry("شفافية") { open("opacity") },
        MenuEntry("مظهر") { open("appearance") },
        MenuEntry(if (editor.eyedropperOn) "✓ قطارة" else "قطارة") { editor.toggleEyedropper() },
        MenuEntry(if (styled?.style == PaintStyle.Fill) "✓ تعبئة" else "تعبئة", styled != null) { editor.toggleFill() },
    )
    // An empty shape also has the place and the width of its border.
    if (styled != null && styled.style != PaintStyle.Fill) {
        style.add(MenuEntry(styled.style.label) { editor.cycleBorderPosition() })
    }
    if (editor.borderWidth() != null) {
        style.add(MenuEntry("سمك الحد") { open("strokewidth") })
    }
    val align = Edge.entries.map { edge -> MenuEntry(edge.label) { editor.alignSelected(edge) } } + listOf(
            MenuEntry(if (editor.key != null) "إلغاء المفتاح" else "محاذاة إلى المفتاح", many || editor.key != null) { editor.toggleKey() },
            MenuEntry("توزيع أفقي", three) { editor.distributeSelected(true) },
            MenuEntry("توزيع عمودي", three) { editor.distributeSelected(false) },
        )
    val turn = mutableListOf(
        MenuEntry("تدوير") { open("rotate") }.withIcon(LucideR.drawable.lucide_ic_rotate_cw),
        MenuEntry("قلب أفقي") { editor.flipSelected(true) }.withIcon(LucideR.drawable.lucide_ic_flip_horizontal),
        MenuEntry("قلب عمودي") { editor.flipSelected(false) }.withIcon(LucideR.drawable.lucide_ic_flip_vertical),
        MenuEntry("تحويل لكل شكل", editor.selectedIds.isNotEmpty()) { open("each") }.withIcon(LucideR.drawable.lucide_ic_scaling),
        MenuEntry("قيم", editor.selectedIds.isNotEmpty()) { open("transform") }.withIcon(LucideR.drawable.lucide_ic_scaling),
    )
    val cornered = editor.single
    turn.add(MenuEntry(if (editor.cornerHandlesShown) "✓ مقابض الزوايا" else "مقابض الزوايا", cornered != null && cornered.kind != ShapeKind.Line) { editor.toggleCornerHandles() })
    if (editor.single?.kind == ShapeKind.Line) {
        turn.add(MenuEntry(if (editor.freeTransformOn) "✓ تحويل حر" else "تحويل حر") { editor.toggleFreeTransform() })
    }
    if (editor.transformBox() != null) {
        turn.add(MenuEntry(if (editor.transformShear) "✓ ميل" else "ميل") { editor.toggleTransformShear() })
        turn.add(MenuEntry(if (editor.transformRatio) "✓ نسبة" else "نسبة") { editor.toggleTransformRatio() })
    }
    return listOf(
        ToolGroup("تحديد", listOf(
                MenuEntry("تحديد الكل", editor.shapes.isNotEmpty()) { editor.selectAll() }.withIcon(LucideR.drawable.lucide_ic_square_dashed_mouse_pointer),
                MenuEntry("إلغاء التحديد", sel.isNotEmpty()) { editor.clearSelection() }.withIcon(LucideR.drawable.lucide_ic_x),
                MenuEntry("عكس التحديد", editor.shapes.isNotEmpty()) { editor.invertSelection() }.withIcon(LucideR.drawable.lucide_ic_arrow_left_right),
                MenuEntry("تحديد المتشابه", sel.isNotEmpty()) { editor.selectSame() }.withIcon(LucideR.drawable.lucide_ic_copy_check),
                MenuEntry("التالي فوق", sel.isNotEmpty()) { editor.selectNext(true) }.withIcon(LucideR.drawable.lucide_ic_chevron_up),
                MenuEntry("التالي تحت", sel.isNotEmpty()) { editor.selectNext(false) }.withIcon(LucideR.drawable.lucide_ic_chevron_down),
                MenuEntry(if (editor.pick.mode == PickMode.Wand) "✓ عصا سحرية" else "عصا سحرية") { editor.togglePick(PickMode.Wand) },
                MenuEntry(if (editor.pick.mode == PickMode.Lasso) "✓ لاسو" else "لاسو") { editor.togglePick(PickMode.Lasso) },
            )),
        ToolGroup("نمط", style),
        ToolGroup("محاذاة", align),
        ToolGroup("تحويل", turn),
        ToolGroup("دمج", listOf(
                MenuEntry("دمج") { editor.combine(BoolOp.Union) },
                MenuEntry("طرح") { editor.combine(BoolOp.Difference) },
                MenuEntry("طرح الخلف") { editor.combine(BoolOp.MinusBack) },
                MenuEntry("تقاطع") { editor.combine(BoolOp.Intersect) },
                MenuEntry("استبعاد") { editor.combine(BoolOp.Xor) },
                MenuEntry("تقسيم") { editor.combine(BoolOp.Split) },
                MenuEntry("إزالة المخفي") { editor.trimHidden() },
                MenuEntry("دمج بنفس اللون") { editor.mergeSameColor() },
                MenuEntry("قص بخط", lines == 1) { editor.cutByLine() },
                MenuEntry("قناع القص") { editor.clipSelected() },
                MenuEntry("قناع الشفافية") { editor.makeOpacityMask() },
                MenuEntry("إطلاق قناع الشفافية", sel.any { it.mask != null }) { editor.releaseOpacityMask() },
                MenuEntry("عكس قناع الشفافية", sel.any { it.mask != null }) { editor.editOpacityMask(true) },
                MenuEntry("قناع الشفافية: تبديل القص", sel.any { it.mask != null }) { editor.editOpacityMask(false) },
            )),
        ToolGroup("مسار", listOf(
                MenuEntry("توسيع") { open("grow") }.withIcon(LucideR.drawable.lucide_ic_expand),
                MenuEntry("تضييق") { open("shrink") }.withIcon(LucideR.drawable.lucide_ic_shrink),
                MenuEntry("تبسيط") { open("simplify") }.withIcon(LucideR.drawable.lucide_ic_spline),
                MenuEntry("تنعيم") { open("smooth") }.withIcon(LucideR.drawable.lucide_ic_waves),
                MenuEntry("فرشاة على مسار", many) { open("brush") }.withIcon(LucideR.drawable.lucide_ic_brush),
                MenuEntry("عرض متغير") { open("varwidth") }.withIcon(LucideR.drawable.lucide_ic_move_horizontal),
                MenuEntry("رؤوس أسهم", sel.any { it.kind == ShapeKind.Line }) { open("arrows") }.withIcon(LucideR.drawable.lucide_ic_move_right),
                MenuEntry(
                    "تحويل الحد",
                    sel.any { it.kind != ShapeKind.Line && it.style != PaintStyle.Fill },
                ) { editor.outlineSelected() }.withIcon(LucideR.drawable.lucide_ic_circle_dashed),
                MenuEntry("إنشاء مسار مركب", many) { editor.makeCompound() },
                MenuEntry("فك المسار المركب", sel.any { it.kind == ShapeKind.Custom }) { editor.releaseCompound() },
                MenuEntry("قاعدة التعبئة: Even-Odd", sel.any { it.kind == ShapeKind.Custom }) { editor.setFillRule(true) },
                MenuEntry("قاعدة التعبئة: Non-Zero", sel.any { it.kind == ShapeKind.Custom }) { editor.setFillRule(false) },
                MenuEntry("ثقب بالشكل الأمامي", many) { editor.punchHole() },
            )),
        ToolGroup("تأثير", listOf(
                MenuEntry("تقعير وانتفاخ") { open("pucker") }.withIcon(LucideR.drawable.lucide_ic_circle_dot),
                MenuEntry("تعرّج (Zig Zag)") { open("zigzag") }.withIcon(LucideR.drawable.lucide_ic_activity),
                MenuEntry("خشونة") { open("roughen") }.withIcon(LucideR.drawable.lucide_ic_mountain),
                MenuEntry("التواء") { open("twist") }.withIcon(LucideR.drawable.lucide_ic_tornado),
                MenuEntry("مغلف (Envelope)") { open("envelope") }.withIcon(LucideR.drawable.lucide_ic_vector_square),
                MenuEntry("منظور (Perspective)") { open("perspective") }.withIcon(LucideR.drawable.lucide_ic_move_3d),
                MenuEntry("منظور حر") { editor.startPerspective() }.withIcon(LucideR.drawable.lucide_ic_move_3d),
                MenuEntry("ظل وتوهج") { open("shadow") }.withIcon(LucideR.drawable.lucide_ic_sun),
                MenuEntry("توهج العدسة") { open("flare") }.withIcon(LucideR.drawable.lucide_ic_sparkles),
                MenuEntry("أسلوب المزج") { open("mix") }.withIcon(LucideR.drawable.lucide_ic_layers_2),
                MenuEntry("تمازج (Blend)", editor.canBlend) { open("blend") }.withIcon(LucideR.drawable.lucide_ic_blend),
                MenuEntry("Live Paint (تقسيم إلى مناطق)", many) { editor.livePaint() }.withIcon(LucideR.drawable.lucide_ic_paint_bucket),
                MenuEntry("تدرج الشبكة", editor.single != null) { open("mesh") }.withIcon(LucideR.drawable.lucide_ic_grid_3x3),
                MenuEntry("منسّق الشعار", many) { open("lockup") }.withIcon(LucideR.drawable.lucide_ic_layout_template),
            )),
        ToolGroup("ترتيب", listOf(
                MenuEntry("للأمام") { editor.bringToFront() },
                MenuEntry("للخلف") { editor.sendToBack() },
                MenuEntry("تجميع", editor.canGroup) { editor.groupSelected() },
                MenuEntry("فك التجميع", editor.canUngroup) { editor.ungroupSelected() },
                MenuEntry("دخول المجموعة", editor.canEnter) { editor.enterGroup() },
                MenuEntry("خروج من المجموعة", editor.scope.isNotEmpty()) { editor.exitGroup() },
                MenuEntry("تسمية", editor.canEnter) { open("rename") },
            )),
        ToolGroup("تكرار", listOf(
                MenuEntry("تكرار دائري") { open("radial") }.withIcon(LucideR.drawable.lucide_ic_orbit),
                MenuEntry("تكرار شبكي") { open("repeatGrid") }.withIcon(LucideR.drawable.lucide_ic_grid_3x3),
                MenuEntry("تناظر") { open("mirror") }.withIcon(LucideR.drawable.lucide_ic_flip_horizontal_2),
                MenuEntry("تكرار المحدد") { editor.duplicateSelected() }.withIcon(LucideR.drawable.lucide_ic_copy),
                MenuEntry("أشياء على مسار", editor.selectedIds.size >= 2) { open("onPath") }.withIcon(LucideR.drawable.lucide_ic_route),
                MenuEntry("رش الرموز", editor.selectedIds.size >= 2) { open("spray") }.withIcon(LucideR.drawable.lucide_ic_sparkles),
            )),
    )
}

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

@Composable
private fun SelectionBar(editor: Editor, open: (String) -> Unit) {
    ActionRow {
        // The button lives in the floating multi-select bar; here it stays searchable.
        Searchable("", listOf(MenuEntry("تحديد متعدد", true) { editor.toggleMultiSelect() }))
        if (editor.scope.isNotEmpty()) ActionButton("خروج من المجموعة", true) { editor.exitGroup() }
        val sel = editor.selectedShapes
        val groups = selectionGroups(editor, open)
        MenuButton(groups[0].title, true, groups[0].entries)
        // With nothing selected only the selection menu is offered.
        if (sel.isEmpty()) return@ActionRow
        for (g in groups.drop(1)) {
            MenuButton(g.title, g.title != "دمج" || sel.size >= 2, g.entries)
        }
        ActionButton("حذف", true) { editor.deleteSelected() }
    }
}

/** The file commands the screen supplies. */
class FileActions(
    val hasImage: Boolean,
    val onSave: () -> Unit,
    val onOpen: () -> Unit,
    val onImage: () -> Unit,
    val onPdf: () -> Unit,
    val onSvg: () -> Unit,
    val onBrushSvg: () -> Unit,
    val onTemplates: () -> Unit,
    val onProjects: () -> Unit,
    val onRemoveImage: () -> Unit,
)

fun viewEntries(editor: Editor, open: (String) -> Unit): List<MenuEntry> {
    val view = mutableListOf(
        MenuEntry("ملاءمة") { editor.fit() },
        MenuEntry(if (editor.outlineOn) "✓ عرض الخطوط" else "عرض الخطوط") { editor.toggleOutline() },
        MenuEntry(if (editor.cornerHandlesShown) "✓ مقابض الزوايا" else "مقابض الزوايا") { editor.toggleCornerHandles() },
        MenuEntry("تدوير العرض +15°") { editor.turnViewBy(15f) },
        MenuEntry("تدوير العرض -15°") { editor.turnViewBy(-15f) },
        MenuEntry("تدوير العرض +90°") { editor.turnViewBy(90f) },
        MenuEntry("العرض مستقيمًا (0°)") { editor.rotateViewTo(0f) },
        MenuEntry("تدوير العرض إلى التحديد", editor.selectedIds.isNotEmpty()) { editor.rotateViewToSelection() },
        MenuEntry(if (editor.twoFingerRotate) "✓ تدوير بإصبعين" else "تدوير بإصبعين") { editor.toggleTwoFingerRotate() },
        MenuEntry(if (editor.guidesOn) "✓ أدلة المحاذاة" else "أدلة المحاذاة") { editor.toggleGuides() },
        MenuEntry(if (editor.spacingOn) "✓ أدلة المسافات" else "أدلة المسافات") { editor.toggleSpacing() },
        MenuEntry(if (editor.guideGridOn) "✓ شبكة الإنشاء" else "شبكة الإنشاء") { editor.toggleGuideGrid() },
    )
    if (editor.guideGridOn) {
        view.add(MenuEntry("مسافة الشبكة: ${fmt(editor.guideStep)}") { open("guideGrid") })
    }
    view.add(MenuEntry(editor.golden.label) { editor.cycleGolden() })
    view.add(MenuEntry(if (editor.rulersOn) "✓ المساطر والأدلة" else "المساطر والأدلة") { editor.toggleRulers() })
    if (editor.rulersOn) {
        view.add(MenuEntry(if (editor.guidesLocked) "✓ قفل الأدلة" else "قفل الأدلة") { editor.toggleGuidesLock() })
        view.add(MenuEntry("مسح الأدلة (${editor.rulerGuides.size})", editor.rulerGuides.isNotEmpty()) { editor.clearRulerGuides() })
    }
    val many = editor.boards.size > 1
    val cur = editor.boards.getOrNull(editor.activeBoard)
    view.add(MenuEntry("اللوحة: ${cur?.name.orEmpty()} (${editor.activeBoard + 1}/${editor.boards.size})", false) {})
    view.add(MenuEntry("لوحة جديدة") { open("newBoard") })
    view.add(MenuEntry("اللوحة التالية", many) { editor.stepBoard(1) })
    view.add(MenuEntry("اللوحة السابقة", many) { editor.stepBoard(-1) })
    view.add(MenuEntry("كل اللوحات", many) { editor.fitAll() })
    view.add(MenuEntry("تسمية اللوحة") { open("renameBoard") })
    view.add(MenuEntry("حذف اللوحة", many) { editor.deleteActiveBoard() })
    return view
}

/** Which parts of the screen show: the tool column, the side sliders, the layers panel and the rulers. */
fun windowEntries(editor: Editor, context: Context, open: (String) -> Unit): List<MenuEntry> = listOf(
    MenuEntry(if (UiPrefs.railOn) "✓ الأدوات" else "الأدوات") { UiPrefs.toggleRail(context) },
    MenuEntry(if (UiPrefs.slidersOn) "✓ المنزلقان" else "المنزلقان") { UiPrefs.toggleSliders(context) },
    MenuEntry(if (editor.rulersOn) "✓ المساطر والأدلة" else "المساطر والأدلة") { editor.toggleRulers() },
    MenuEntry("الطبقات") {
        editor.selectTool(Tool.Select)
        open("layers")
    },
    MenuEntry("تخصيص الشريط") { open("railCustom") },
    MenuEntry("إعادة الواجهة") { UiPrefs.reset(context) },
)

fun symbolEntries(editor: Editor, open: (String) -> Unit): List<MenuEntry> = listOf(
        MenuEntry("إنشاء رمز من التحديد", editor.selectedIds.isNotEmpty()) { open("symbolNew") },
        MenuEntry("الرموز (${editor.symbols.size})", editor.symbols.isNotEmpty()) { open("symbols") },
        MenuEntry("تحديث كل النسخ من هذه النسخة", editor.hasSymbolSelected) { editor.updateSymbol() },
        MenuEntry("فك ربط النسخة", editor.hasSymbolSelected) { editor.unlinkSymbol() },
        MenuEntry("رسم بياني") { open("chart") }.withIcon(LucideR.drawable.lucide_ic_chart_column),
    )

fun fileEntries(editor: Editor, open: (String) -> Unit, actions: FileActions): List<MenuEntry> {
    val visible = editor.visibleShapes.isNotEmpty()
    val file = mutableListOf(
        MenuEntry("المشاريع", onClick = actions.onProjects),
        MenuEntry("حفظ", editor.shapes.isNotEmpty(), actions.onSave),
        MenuEntry("فتح", onClick = actions.onOpen),
        MenuEntry("تصدير", visible) { open("export") },
        MenuEntry("مشاركة", visible) { open("share") },
        MenuEntry("معاينة", visible) { open("preview") },
        MenuEntry("صورة مرجعية", onClick = actions.onImage),
        MenuEntry("صورة مرجعية من PDF", onClick = actions.onPdf),
        MenuEntry("استيراد SVG", onClick = actions.onSvg),
        MenuEntry("قوالب من Google", onClick = actions.onTemplates),
        MenuEntry("استيراد SVG من رابط") { open("svgUrl") },
        MenuEntry("فرشاة من ملف SVG", editor.selectedIds.isNotEmpty(), actions.onBrushSvg).withIcon(LucideR.drawable.lucide_ic_brush),
    )
    if (actions.hasImage) {
        file.add(MenuEntry("ضبط الصورة") { open("image") })
        file.add(MenuEntry("تتبع الصورة (Image Trace)") { open("trace") })
        file.add(MenuEntry("إزالة الصورة", onClick = actions.onRemoveImage))
    }
    return file
}

/** The four tabs of the bottom bar: file, view, layers and colors. */
private val MAIN_TABS = listOf(
    "ملف" to LucideR.drawable.lucide_ic_folder,
    "عرض" to LucideR.drawable.lucide_ic_eye,
    "طبقات" to LucideR.drawable.lucide_ic_layers,
    "ألوان" to LucideR.drawable.lucide_ic_palette,
)

/** The bottom bar that never changes: search and four tabs; every tab keeps its buttons composed so the command search finds them. */
@Composable
fun MainBar(editor: Editor, open: (String) -> Unit, actions: FileActions) {
    var tab by remember { mutableStateOf(0) }
    val context = LocalContext.current
    Column {
        ActionRow {
            IconTap(iconOf("بحث"), "بحث", onClick = { open("search") }, outlined = true)
            MAIN_TABS.forEachIndexed { i, (name, icon) ->
                IconTap(icon, name, onClick = { tab = i }, active = tab == i, outlined = tab != i)
            }
        }
        Column(Modifier.dockKept(tab == 0)) {
            ActionRow {
                MenuButton("ملف", true, fileEntries(editor, open, actions))
                MenuButton("رمز", true, symbolEntries(editor, open))
            }
        }
        Column(Modifier.dockKept(tab == 1)) {
            ActionRow {
                MenuButton("عرض", true, viewEntries(editor, open))
                MenuButton("نافذة", true, windowEntries(editor, context, open))
            }
        }
        Column(Modifier.dockKept(tab == 2)) {
            ActionRow {
                ActionButton("طبقات", true) {
                    editor.selectTool(Tool.Select)
                    open("layers")
                }
            }
        }
        Column(Modifier.dockKept(tab == 3)) {
            ActionRow {
                ActionButton("إعادة تلوين", editor.shapes.isNotEmpty()) { open("recolor") }
            }
        }
    }
}
