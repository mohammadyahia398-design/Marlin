package com.marlin.app


/** The shown name of an alignment edge (its Arabic key stays [Edge.label]). */
private fun edgeRes(e: Edge): Int = when (e) {
    Edge.Left -> R.string.selm_edge_left
    Edge.CenterX -> R.string.selm_edge_center_x
    Edge.Right -> R.string.selm_edge_right
    Edge.Top -> R.string.selm_edge_top
    Edge.CenterY -> R.string.selm_edge_center_y
    Edge.Bottom -> R.string.selm_edge_bottom
}

/** The shown name of a border place (its Arabic key stays [PaintStyle.label]). */
private fun borderRes(p: PaintStyle): Int = when (p) {
    PaintStyle.Fill -> R.string.selm_fill
    PaintStyle.Inside -> R.string.selm_border_inside
    PaintStyle.Center -> R.string.selm_border_center
    PaintStyle.Outside -> R.string.selm_border_outside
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
        MenuEntry("لون") { open("color") }.shownAs(R.string.ctx_color),
        MenuEntry("لون الإطار", styled != null) { open("bordercolor") }.shownAs(R.string.selm_border_color),
        MenuEntry("لون التعبئة", styled != null) { open("fillcolor") }.shownAs(R.string.selm_fill_color),
        MenuEntry("شفافية") { open("opacity") }.shownAs(R.string.selm_opacity),
        MenuEntry("مظهر") { open("appearance") }.shownAs(R.string.selm_appearance),
        MenuEntry(if (editor.eyedropperOn) "✓ قطارة" else "قطارة") { editor.toggleEyedropper() }.shownAs(R.string.selm_eyedropper),
        MenuEntry(if (styled?.style == PaintStyle.Fill) "✓ تعبئة" else "تعبئة", styled != null) { editor.toggleFill() }.shownAs(R.string.selm_fill),
    )
    // An empty shape also has the place and the width of its border.
    if (styled != null && styled.style != PaintStyle.Fill) {
        style.add(MenuEntry(styled.style.label) { editor.cycleBorderPosition() }.shownAs(borderRes(styled.style)))
    }
    if (editor.borderWidth() != null) {
        style.add(MenuEntry("سمك الحد") { open("strokewidth") }.shownAs(R.string.selm_border_width))
    }
    val align = Edge.entries.map { edge -> MenuEntry(edge.label) { editor.alignSelected(edge) }.shownAs(edgeRes(edge)) } + listOf(
            MenuEntry(if (editor.key != null) "إلغاء المفتاح" else "محاذاة إلى المفتاح", many || editor.key != null) { editor.toggleKey() }.shownAs(if (editor.key != null) R.string.selm_key_clear else R.string.selm_key_align),
            MenuEntry("توزيع أفقي", three) { editor.distributeSelected(true) }.shownAs(R.string.selm_distribute_h),
            MenuEntry("توزيع عمودي", three) { editor.distributeSelected(false) }.shownAs(R.string.selm_distribute_v),
        )
    val turn = mutableListOf(
        MenuEntry("تدوير") { open("rotate") }.withIcon(R.drawable.ph_ic_rotate_cw).shownAs(R.string.selm_rotate),
        MenuEntry("تحويل لكل شكل", editor.selectedIds.isNotEmpty()) { open("each") }.withIcon(R.drawable.ph_ic_scaling).shownAs(R.string.selm_transform_each),
        MenuEntry("قيم", editor.selectedIds.isNotEmpty()) { open("transform") }.withIcon(R.drawable.ph_ic_scaling).shownAs(R.string.menu_transform_numeric),
        MenuEntry("أرقام الشكل", editor.exactKind != null) { open("exact") }.withIcon(R.drawable.ph_ic_hash).shownAs(R.string.selm_shape_numbers),
    )
    // Free turn and free scale lived in the column that is gone; here they stay in reach.
    turn.add(MenuEntry(if (editor.spin == SpinMode.Rotate) "✓ تدوير حر" else "تدوير حر", editor.selectedIds.isNotEmpty()) { editor.toggleSpin(SpinMode.Rotate) }.shownAs(R.string.selm_free_rotate))
    turn.add(MenuEntry("تدوير 90", editor.selectedIds.isNotEmpty()) { editor.rotateSelected(90f) }.shownAs(R.string.selm_rotate_90))
    turn.add(MenuEntry(if (editor.spin == SpinMode.Scale) "✓ قياس" else "قياس", editor.selectedIds.isNotEmpty()) { editor.toggleSpin(SpinMode.Scale) }.shownAs(R.string.selm_scale))
    val cornered = editor.single
    turn.add(MenuEntry(if (editor.cornerHandlesShown) "✓ مقابض الزوايا" else "مقابض الزوايا", cornered != null && cornered.kind != ShapeKind.Line) { editor.toggleCornerHandles() }.shownAs(R.string.selm_corner_handles))
    return listOf(
        ToolGroup("تحديد", listOf(
                MenuEntry("حذف", sel.isNotEmpty()) { editor.deleteSelected() }.withIcon(R.drawable.ph_ic_trash_2).shownAs(R.string.selm_delete),
                MenuEntry("تحديد المتشابه", sel.isNotEmpty()) { editor.selectSame() }.withIcon(R.drawable.ph_ic_copy_check).shownAs(R.string.selm_select_similar),
                MenuEntry("التالي فوق", sel.isNotEmpty()) { editor.selectNext(true) }.withIcon(R.drawable.ph_ic_chevron_up).shownAs(R.string.selm_next_above),
                MenuEntry("التالي تحت", sel.isNotEmpty()) { editor.selectNext(false) }.withIcon(R.drawable.ph_ic_chevron_down).shownAs(R.string.selm_next_below),
            )),
        ToolGroup("نمط", style),
        ToolGroup("محاذاة", align),
        ToolGroup("تحويل", turn),
        ToolGroup("دمج", listOf(
                MenuEntry("دمج") { editor.combine(BoolOp.Union) }.shownAs(R.string.menu_union),
                MenuEntry("طرح") { editor.combine(BoolOp.Difference) }.shownAs(R.string.selm_subtract),
                MenuEntry("طرح الخلف") { editor.combine(BoolOp.MinusBack) }.shownAs(R.string.selm_minus_back),
                MenuEntry("تقاطع") { editor.combine(BoolOp.Intersect) }.shownAs(R.string.selm_intersect),
                MenuEntry("استبعاد") { editor.combine(BoolOp.Xor) }.shownAs(R.string.selm_exclude),
                MenuEntry("تقسيم") { editor.combine(BoolOp.Split) }.shownAs(R.string.selm_split),
                MenuEntry("إزالة المخفي") { editor.trimHidden() }.shownAs(R.string.selm_trim_hidden),
                MenuEntry("دمج بنفس اللون") { editor.mergeSameColor() }.shownAs(R.string.selm_merge_same_color),
                MenuEntry("قص بخط", lines == 1) { editor.cutByLine() }.shownAs(R.string.selm_cut_by_line),
            )),
        ToolGroup("أقنعة", listOf(
                MenuEntry("قناع القص") { editor.clipSelected() }.shownAs(R.string.selm_clip_mask),
                MenuEntry("قناع الشفافية") { editor.makeOpacityMask() }.shownAs(R.string.selm_opacity_mask),
                MenuEntry("تحرير القناع", sel.size == 1 && sel[0].mask != null) { editor.maskEditBegin() }.withIcon(R.drawable.ph_ic_venetian_mask).shownAs(R.string.selm_edit_mask),
                MenuEntry("إطلاق قناع الشفافية", sel.any { it.mask != null }) { editor.releaseOpacityMask() }.shownAs(R.string.selm_release_opacity_mask),
                MenuEntry("عكس قناع الشفافية", sel.any { it.mask != null }) { editor.editOpacityMask(true) }.shownAs(R.string.selm_invert_opacity_mask),
                MenuEntry("قناع الشفافية: تبديل القص", sel.any { it.mask != null }) { editor.editOpacityMask(false) }.shownAs(R.string.selm_toggle_mask_clip),
            )),
        ToolGroup("مسار", listOf(
                MenuEntry("توسيع") { open("grow") }.withIcon(R.drawable.ph_ic_expand).shownAs(R.string.selm_grow),
                MenuEntry("تضييق") { open("shrink") }.withIcon(R.drawable.ph_ic_shrink).shownAs(R.string.selm_shrink),
                MenuEntry("تبسيط") { open("simplify") }.withIcon(R.drawable.ph_ic_spline).shownAs(R.string.selm_simplify),
                MenuEntry("تنعيم") { open("smooth") }.withIcon(R.drawable.ph_ic_waves).shownAs(R.string.selm_smooth),
                MenuEntry("فرشاة على مسار", many) { open("brush") }.withIcon(R.drawable.ph_ic_brush).shownAs(R.string.selm_brush_on_path),
                MenuEntry("عرض متغير") { open("varwidth") }.withIcon(R.drawable.ph_ic_move_horizontal).shownAs(R.string.selm_var_width),
                MenuEntry("رؤوس أسهم", sel.any { it.kind == ShapeKind.Line }) { open("arrows") }.withIcon(R.drawable.ph_ic_move_right).shownAs(R.string.selm_arrowheads),
                MenuEntry("تحويل إلى مسارات") { editor.pathifySelected() }.withIcon(R.drawable.ph_ic_vector_square).shownAs(R.string.selm_to_paths),
                MenuEntry(
                    "تحويل الحد",
                    sel.any { it.kind == ShapeKind.Line || it.style != PaintStyle.Fill },
                ) { editor.outlineSelected() }.withIcon(R.drawable.ph_ic_circle_dashed).shownAs(R.string.selm_outline_stroke),
                MenuEntry("إنشاء مسار مركب", many) { editor.makeCompound() }.shownAs(R.string.selm_make_compound),
                MenuEntry("فك المسار المركب", sel.any { it.kind == ShapeKind.Custom }) { editor.releaseCompound() }.shownAs(R.string.selm_release_compound),
                MenuEntry("قاعدة التعبئة: Even-Odd", sel.any { it.kind == ShapeKind.Custom }) { editor.setFillRule(true) }.shownAs(R.string.selm_fill_even_odd),
                MenuEntry("قاعدة التعبئة: Non-Zero", sel.any { it.kind == ShapeKind.Custom }) { editor.setFillRule(false) }.shownAs(R.string.selm_fill_non_zero),
                MenuEntry("ثقب بالشكل الأمامي", many) { editor.punchHole() }.shownAs(R.string.selm_punch_hole),
            )),
        ToolGroup("تأثير", listOf(
                MenuEntry("تقعير وانتفاخ") { open("pucker") }.withIcon(R.drawable.ph_ic_circle_dot).shownAs(R.string.selm_pucker),
                MenuEntry("تعرّج (Zig Zag)") { open("zigzag") }.withIcon(R.drawable.ph_ic_activity).shownAs(R.string.selm_zigzag),
                MenuEntry("خشونة") { open("roughen") }.withIcon(R.drawable.ph_ic_mountain).shownAs(R.string.selm_roughen),
                MenuEntry("التواء") { open("twist") }.withIcon(R.drawable.ph_ic_tornado).shownAs(R.string.selm_twist),
                MenuEntry("ضبابية") { open("blur") }.withIcon(R.drawable.ph_ic_droplets).shownAs(R.string.blur_title),
                MenuEntry("خربشة") { open("scribble") }.withIcon(R.drawable.ph_ic_pencil_line).shownAs(R.string.scribble_title),
                MenuEntry("مغلف (Envelope)") { open("envelope") }.withIcon(R.drawable.ph_ic_vector_square).shownAs(R.string.selm_envelope),
                MenuEntry("تشويه جماعي") { open("warp") }.withIcon(R.drawable.ph_ic_waves).shownAs(R.string.selm_warp),
                MenuEntry("إنشاء حد") { open("createoutline") }.withIcon(R.drawable.ph_ic_frame).shownAs(R.string.selm_create_outline),
                MenuEntry("حد خارجي خلف المحدد") { open("backoutline") }.withIcon(R.drawable.ph_ic_circle_dashed).shownAs(R.string.selm_back_outline),
                MenuEntry("ظل مقطوع") { open("cutshadow") }.withIcon(R.drawable.ph_ic_sun).shownAs(R.string.selm_cut_shadow),
                MenuEntry("دمج الحروف") { open("weld") }.withIcon(R.drawable.ph_ic_blend).shownAs(R.string.selm_weld),
                MenuEntry("بروز 3D زائف") { open("extrude") }.withIcon(R.drawable.ph_ic_move_3d).shownAs(R.string.selm_extrude),
                MenuEntry("مشهد 3D (كاميرا)") { open("scene3d") }.withIcon(R.drawable.ph_ic_move_3d).shownAs(R.string.selm_scene3d),
                MenuEntry("ستنسل") { open("stencil") }.withIcon(R.drawable.ph_ic_scissors).shownAs(R.string.selm_stencil),
                MenuEntry("منظور (Perspective)") { open("perspective") }.withIcon(R.drawable.ph_ic_move_3d).shownAs(R.string.selm_perspective),
                MenuEntry("ظل وتوهج") { open("shadow") }.withIcon(R.drawable.ph_ic_sun).shownAs(R.string.selm_shadow_glow),
                MenuEntry("توهج العدسة") { open("flare") }.withIcon(R.drawable.ph_ic_sparkles).shownAs(R.string.selm_lens_flare),
                MenuEntry("أسلوب المزج") { open("mix") }.withIcon(R.drawable.ph_ic_layers_2).shownAs(R.string.selm_blend_mode),
                MenuEntry("تمازج (Blend)", editor.canBlend) { open("blend") }.withIcon(R.drawable.ph_ic_blend).shownAs(R.string.selm_blend),
                MenuEntry("Live Paint (تقسيم إلى مناطق)", many) { editor.livePaint() }.withIcon(R.drawable.ph_ic_paint_bucket).shownAs(R.string.selm_live_paint),
                MenuEntry("تدرج الشبكة", editor.single != null) { open("mesh") }.withIcon(R.drawable.ph_ic_grid_3x3).shownAs(R.string.selm_mesh),
                MenuEntry("منسّق الشعار", many) { open("lockup") }.withIcon(R.drawable.ph_ic_layout_template).shownAs(R.string.selm_lockup),
            )),
        ToolGroup("ترتيب", listOf(
                MenuEntry("للأمام") { editor.bringToFront() }.shownAs(R.string.ctx_to_front),
                MenuEntry("للخلف") { editor.sendToBack() }.shownAs(R.string.ctx_to_back),
                MenuEntry("تجميع", editor.canGroup) { editor.groupSelected() }.shownAs(R.string.ctx_group),
                MenuEntry("فك التجميع", editor.canUngroup) { editor.ungroupSelected() }.shownAs(R.string.ctx_ungroup),
                MenuEntry("دخول المجموعة", editor.canEnter) { editor.enterGroup() }.shownAs(R.string.selm_enter_group),
                MenuEntry("خروج من المجموعة", editor.scope.isNotEmpty()) { editor.exitGroup() }.shownAs(R.string.ctx_exit_group),
                MenuEntry("تسمية", editor.canEnter) { open("rename") }.shownAs(R.string.selm_rename),
            )),
        ToolGroup("هندسة", listOf(
                MenuEntry("مماسات مشتركة", sel.size == 2 && sel.all { it.kind == ShapeKind.Circle }) { open("tangents") }.withIcon(R.drawable.ph_ic_ruler).shownAs(R.string.selm_tangents),
                MenuEntry("دائرة محاطة", editor.single?.cornerList?.size == 3) { editor.triangleCircle(true) }.withIcon(R.drawable.ph_ic_circle_dot).shownAs(R.string.selm_incircle),
                MenuEntry("دائرة محيطة", editor.single?.cornerList?.size == 3) { editor.triangleCircle(false) }.withIcon(R.drawable.ph_ic_circle_dashed).shownAs(R.string.selm_circumcircle),
                MenuEntry("دائرة مماس", editor.canTangentCircle) { open("tangentCircle") }.withIcon(R.drawable.ph_ic_circle).shownAs(R.string.selm_tangent_circle),
                MenuEntry("جسر ناعم (Smooth Bridge)", lines == 2 && sel.size == 2) { open("bridge") }.withIcon(R.drawable.ph_ic_spline).shownAs(R.string.selm_smooth_bridge),
                MenuEntry("قص عند التقاطعات", lines >= 2) { open("trimCross") }.withIcon(R.drawable.ph_ic_scissors_line_dashed).shownAs(R.string.selm_trim_cross),
                MenuEntry("تمديد المسار", lines >= 1) { open("extend") }.withIcon(R.drawable.ph_ic_move_right).shownAs(R.string.selm_extend_path),
                MenuEntry("تقسيم لشرطات", sel.any { it.kind == ShapeKind.Line || it.kind == ShapeKind.Circle }) { open("dashSplit") }.withIcon(R.drawable.ph_ic_circle_dot_dashed).shownAs(R.string.selm_dash_split),
            )),
        ToolGroup("تكرار", listOf(
                MenuEntry("تكرار دائري") { open("radial") }.withIcon(R.drawable.ph_ic_orbit).shownAs(R.string.selm_radial_repeat),
                MenuEntry("تكرار شبكي") { open("repeatGrid") }.withIcon(R.drawable.ph_ic_grid_3x3).shownAs(R.string.selm_grid_repeat),
                MenuEntry("تناظر") { open("mirror") }.withIcon(R.drawable.ph_ic_flip_horizontal_2).shownAs(R.string.selm_mirror),
                MenuEntry("تكرار المحدد") { editor.duplicateSelected() }.withIcon(R.drawable.ph_ic_copy).shownAs(R.string.selm_duplicate),
                MenuEntry("أشياء على مسار", editor.selectedIds.size >= 2) { open("onPath") }.withIcon(R.drawable.ph_ic_route).shownAs(R.string.selm_on_path),
                MenuEntry("رش الرموز", editor.selectedIds.size >= 2) { open("spray") }.withIcon(R.drawable.ph_ic_sparkles).shownAs(R.string.selm_spray),
            )),
    )
}
