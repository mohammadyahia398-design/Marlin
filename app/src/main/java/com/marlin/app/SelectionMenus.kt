package com.marlin.app

import com.composables.icons.lucide.R as LucideR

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
        MenuEntry("لون الإطار", styled != null) { open("bordercolor") },
        MenuEntry("لون التعبئة", styled != null) { open("fillcolor") },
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
        MenuEntry("قيم", editor.selectedIds.isNotEmpty()) { open("transform") }.withIcon(LucideR.drawable.lucide_ic_scaling).shownAs(R.string.menu_transform_numeric),
        MenuEntry("أرقام الشكل", editor.exactKind != null) { open("exact") }.withIcon(LucideR.drawable.lucide_ic_hash),
    )
    // Free turn and free scale lived in the column that is gone; here they stay in reach.
    turn.add(MenuEntry(if (editor.spin == SpinMode.Rotate) "✓ تدوير حر" else "تدوير حر", editor.selectedIds.isNotEmpty()) { editor.toggleSpin(SpinMode.Rotate) })
    turn.add(MenuEntry("تدوير 90", editor.selectedIds.isNotEmpty()) { editor.rotateSelected(90f) })
    turn.add(MenuEntry(if (editor.spin == SpinMode.Scale) "✓ قياس" else "قياس", editor.selectedIds.isNotEmpty()) { editor.toggleSpin(SpinMode.Scale) })
    val cornered = editor.single
    turn.add(MenuEntry(if (editor.cornerHandlesShown) "✓ مقابض الزوايا" else "مقابض الزوايا", cornered != null && cornered.kind != ShapeKind.Line) { editor.toggleCornerHandles() })
    if (editor.single?.kind == ShapeKind.Line) {
        turn.add(MenuEntry(if (editor.freeTransformOn) "✓ تحويل حر" else "تحويل حر") { editor.toggleFreeTransform() })
    }
    if (editor.transformBox() != null) {
        turn.add(MenuEntry(if (editor.transformShear) "✓ ميل" else "ميل") { editor.toggleTransformShear() })
        turn.add(MenuEntry(if (editor.transformRatio) "✓ نسبة" else "نسبة") { editor.toggleTransformRatio() }.shownAs(R.string.menu_keep_ratio))
    }
    return listOf(
        ToolGroup("تحديد", listOf(
                MenuEntry(if (editor.multiSelect) "✓ تحديد متعدد" else "تحديد متعدد") { editor.toggleMultiSelect() }.withIcon(iconOf("تحديد متعدد") ?: LucideR.drawable.lucide_ic_square_dashed_mouse_pointer),
                MenuEntry("تحديد الكل", editor.shapes.isNotEmpty()) { editor.selectAll() }.withIcon(LucideR.drawable.lucide_ic_square_dashed_mouse_pointer),
                MenuEntry("إلغاء التحديد", sel.isNotEmpty()) { editor.clearSelection() }.withIcon(LucideR.drawable.lucide_ic_x),
                MenuEntry("حذف", sel.isNotEmpty()) { editor.deleteSelected() }.withIcon(LucideR.drawable.lucide_ic_trash_2),
                MenuEntry("عكس التحديد", editor.shapes.isNotEmpty()) { editor.invertSelection() }.withIcon(LucideR.drawable.lucide_ic_arrow_left_right),
                MenuEntry("تحديد المتشابه", sel.isNotEmpty()) { editor.selectSame() }.withIcon(LucideR.drawable.lucide_ic_copy_check),
                MenuEntry("التالي فوق", sel.isNotEmpty()) { editor.selectNext(true) }.withIcon(LucideR.drawable.lucide_ic_chevron_up),
                MenuEntry("التالي تحت", sel.isNotEmpty()) { editor.selectNext(false) }.withIcon(LucideR.drawable.lucide_ic_chevron_down),
                MenuEntry(if (editor.pick.mode == PickMode.Wand) "✓ عصا سحرية" else "عصا سحرية") { editor.togglePick(PickMode.Wand) },
                MenuEntry(if (editor.pick.mode == PickMode.Lasso) "✓ لاسو" else "لاسو") { editor.togglePick(PickMode.Lasso) },
                MenuEntry(if (editor.pick.mode == PickMode.Path) "✓ تحديد بمسار" else "تحديد بمسار") { editor.togglePick(PickMode.Path) },
            )),
        ToolGroup("نمط", style),
        ToolGroup("محاذاة", align),
        ToolGroup("تحويل", turn),
        ToolGroup("دمج", listOf(
                MenuEntry("دمج") { editor.combine(BoolOp.Union) }.shownAs(R.string.menu_union),
                MenuEntry("طرح") { editor.combine(BoolOp.Difference) },
                MenuEntry("طرح الخلف") { editor.combine(BoolOp.MinusBack) },
                MenuEntry("تقاطع") { editor.combine(BoolOp.Intersect) },
                MenuEntry("استبعاد") { editor.combine(BoolOp.Xor) },
                MenuEntry("تقسيم") { editor.combine(BoolOp.Split) },
                MenuEntry("إزالة المخفي") { editor.trimHidden() },
                MenuEntry("دمج بنفس اللون") { editor.mergeSameColor() },
                MenuEntry("قص بخط", lines == 1) { editor.cutByLine() },
            )),
        ToolGroup("أقنعة", listOf(
                MenuEntry("قناع القص") { editor.clipSelected() },
                MenuEntry("قناع الشفافية") { editor.makeOpacityMask() },
                MenuEntry("تحرير القناع", sel.size == 1 && sel[0].mask != null) { editor.maskEditBegin() }.withIcon(LucideR.drawable.lucide_ic_venetian_mask),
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
                MenuEntry("تحويل إلى مسارات") { editor.pathifySelected() }.withIcon(LucideR.drawable.lucide_ic_vector_square),
                MenuEntry(
                    "تحويل الحد",
                    sel.any { it.kind == ShapeKind.Line || it.style != PaintStyle.Fill },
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
                MenuEntry("تشويه جماعي") { open("warp") }.withIcon(LucideR.drawable.lucide_ic_waves),
                MenuEntry("إنشاء حد") { open("createoutline") }.withIcon(LucideR.drawable.lucide_ic_frame),
                MenuEntry("حد خارجي خلف المحدد") { open("backoutline") }.withIcon(LucideR.drawable.lucide_ic_circle_dashed),
                MenuEntry("ظل مقطوع") { open("cutshadow") }.withIcon(LucideR.drawable.lucide_ic_sun),
                MenuEntry("دمج الحروف") { open("weld") }.withIcon(LucideR.drawable.lucide_ic_blend),
                MenuEntry("بروز 3D زائف") { open("extrude") }.withIcon(LucideR.drawable.lucide_ic_move_3d),
                MenuEntry("مشهد 3D (كاميرا)") { open("scene3d") }.withIcon(LucideR.drawable.lucide_ic_move_3d),
                MenuEntry("ستنسل") { open("stencil") }.withIcon(LucideR.drawable.lucide_ic_scissors),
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
        ToolGroup("هندسة", listOf(
                MenuEntry("مماسات مشتركة", sel.size == 2 && sel.all { it.kind == ShapeKind.Circle }) { open("tangents") }.withIcon(LucideR.drawable.lucide_ic_ruler),
                MenuEntry("دائرة محاطة", editor.single?.cornerList?.size == 3) { editor.triangleCircle(true) }.withIcon(LucideR.drawable.lucide_ic_circle_dot),
                MenuEntry("دائرة محيطة", editor.single?.cornerList?.size == 3) { editor.triangleCircle(false) }.withIcon(LucideR.drawable.lucide_ic_circle_dashed),
                MenuEntry("دائرة مماس", editor.canTangentCircle) { open("tangentCircle") }.withIcon(LucideR.drawable.lucide_ic_circle),
                MenuEntry("جسر ناعم (Smooth Bridge)", lines == 2 && sel.size == 2) { open("bridge") }.withIcon(LucideR.drawable.lucide_ic_spline),
                MenuEntry("قص عند التقاطعات", lines >= 2) { open("trimCross") }.withIcon(LucideR.drawable.lucide_ic_scissors_line_dashed),
                MenuEntry("تمديد المسار", lines >= 1) { open("extend") }.withIcon(LucideR.drawable.lucide_ic_move_right),
                MenuEntry("تقسيم لشرطات", sel.any { it.kind == ShapeKind.Line || it.kind == ShapeKind.Circle }) { open("dashSplit") }.withIcon(LucideR.drawable.lucide_ic_circle_dot_dashed),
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
