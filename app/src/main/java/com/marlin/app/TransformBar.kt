package com.marlin.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.composables.icons.lucide.R as LucideR

/** A mode or action not built yet: off, and its name says so (each one has its idea in `SUGGESTIONS.md`). */
@Composable
private fun SoonButton(icon: Int, nameRes: Int) {
    IconTap(icon, stringResource(nameRes) + ": " + stringResource(R.string.adjust_soon), onClick = {}, enabled = false, outlined = true)
}

/** Free: the box scales each side on its own (a single line keeps its free ends). */
private fun freeMode(editor: Editor) {
    if (editor.perspCorners != null) editor.cancelPerspective()
    editor.transformRatio = false
    if (editor.single?.kind == ShapeKind.Line && !editor.freeTransformOn) editor.toggleFreeTransform()
}

/** Uniform: the box keeps the shape's ratio. */
private fun uniformMode(editor: Editor) {
    if (editor.perspCorners != null) editor.cancelPerspective()
    editor.transformRatio = true
}

/** Distort: four free corners bend the selection in perspective. */
private fun distortMode(editor: Editor) {
    if (editor.perspCorners == null) editor.startPerspective()
}

/**
 * The transform bar, Procreate's transform menu in one glass row: the modes (free, uniform, distort, warp),
 * then the actions. It stays shut until its button ([TransformBarToggle]) opens it, so the screen has one bar less.
 */
@Composable
fun TransformBar(editor: Editor) {
    val picked = editor.selectedIds.isNotEmpty()
    val persp = editor.perspCorners != null
    val line = editor.single?.kind == ShapeKind.Line
    val free = !persp && !editor.transformRatio && (!line || editor.freeTransformOn)
    val uniform = !persp && editor.transformRatio
    // The commands stay in the command search while the bar is shut.
    Searchable(stringResource(R.string.ctx_grp_transform), listOf(
        MenuEntry(if (free) "✓ تحويل حر" else "تحويل حر", picked) { freeMode(editor) }.withIcon(LucideR.drawable.lucide_ic_scaling).shownAs(R.string.selm_free_transform),
        MenuEntry(if (uniform) "✓ تحويل منتظم" else "تحويل منتظم", picked) { uniformMode(editor) }.withIcon(LucideR.drawable.lucide_ic_ratio).shownAs(R.string.tf_uniform),
        MenuEntry(if (persp) "✓ منظور حر" else "منظور حر", picked) { distortMode(editor) }.withIcon(LucideR.drawable.lucide_ic_move_3d).shownAs(R.string.selm_free_perspective),
        MenuEntry(if (editor.transformShear) "✓ ميل" else "ميل", picked) { editor.toggleTransformShear() }.withIcon(LucideR.drawable.lucide_ic_move_horizontal).shownAs(R.string.selm_shear),
        MenuEntry(if (editor.smartSnapOn) "✓ التقاط ذكي" else "التقاط ذكي") { editor.toggleSmartSnap() }.withIcon(LucideR.drawable.lucide_ic_magnet).shownAs(R.string.view_smart_snap),
        MenuEntry("قلب أفقي", picked) { editor.flipSelected(true) }.withIcon(LucideR.drawable.lucide_ic_flip_horizontal).shownAs(R.string.ctx_flip_h),
        MenuEntry("قلب عمودي", picked) { editor.flipSelected(false) }.withIcon(LucideR.drawable.lucide_ic_flip_vertical).shownAs(R.string.ctx_flip_v),
        MenuEntry("تدوير 45°", picked) { editor.rotateSelected(45f) }.withIcon(LucideR.drawable.lucide_ic_rotate_cw).shownAs(R.string.tf_rotate_45),
    ))
    ActionRow {
        // The modes.
        IconTap(LucideR.drawable.lucide_ic_scaling, stringResource(R.string.tf_free), onClick = { freeMode(editor) }, enabled = picked, active = free, outlined = true)
        IconTap(LucideR.drawable.lucide_ic_ratio, stringResource(R.string.tf_uniform), onClick = { uniformMode(editor) }, enabled = picked, active = uniform, outlined = true)
        IconTap(LucideR.drawable.lucide_ic_move_3d, stringResource(R.string.tf_distort), onClick = { distortMode(editor) }, enabled = picked, active = persp, outlined = true)
        SoonButton(LucideR.drawable.lucide_ic_waves, R.string.tf_warp)
        Box(Modifier.width(Dimens.hairline).height(Dimens.icon).background(Palette.white20))
        // What to do with the box.
        IconTap(LucideR.drawable.lucide_ic_magnet, stringResource(R.string.tf_snap), onClick = { editor.toggleSmartSnap() }, active = editor.smartSnapOn, outlined = true)
        SoonButton(LucideR.drawable.lucide_ic_scan_line, R.string.tf_magnetics)
        IconTap(LucideR.drawable.lucide_ic_flip_horizontal, stringResource(R.string.ctx_flip_h), onClick = { editor.flipSelected(true) }, enabled = picked, outlined = true)
        IconTap(LucideR.drawable.lucide_ic_flip_vertical, stringResource(R.string.ctx_flip_v), onClick = { editor.flipSelected(false) }, enabled = picked, outlined = true)
        IconTap(LucideR.drawable.lucide_ic_rotate_cw, stringResource(R.string.tf_rotate_45), onClick = { editor.rotateSelected(45f) }, enabled = picked, outlined = true)
        IconTap(LucideR.drawable.lucide_ic_move_horizontal, stringResource(R.string.selm_shear), onClick = { editor.toggleTransformShear() }, enabled = picked, active = editor.transformShear, outlined = true)
        SoonButton(LucideR.drawable.lucide_ic_maximize_2, R.string.tf_fit)
        SoonButton(LucideR.drawable.lucide_ic_grid_2x2, R.string.tf_interpolation)
        SoonButton(LucideR.drawable.lucide_ic_undo_2, R.string.tf_reset)
        // The four free corners wait for a decision.
        if (persp) {
            Box(Modifier.width(Dimens.hairline).height(Dimens.icon).background(Palette.white20))
            ActionButtonRes("تم", R.string.common_done, true) { editor.applyPerspective() }
            ActionButtonRes("إلغاء", R.string.common_cancel, true) { editor.cancelPerspective() }
        }
    }
}

/** The button that shows or hides the transform bar; it shows with a selection, and lights while the bar is open or the corners are free. */
@Composable
fun TransformBarToggle(editor: Editor, dock: DockState) {
    if (editor.tool != Tool.Select || (editor.selectedIds.isEmpty() && !dock.transform)) return
    IconTap(
        LucideR.drawable.lucide_ic_scaling, stringResource(R.string.dock_transform_bar),
        onClick = { dock.toggleTransform() }, active = dock.transform || editor.perspCorners != null, modifier = Modifier.size(Dimens.touchBar),
    )
}
