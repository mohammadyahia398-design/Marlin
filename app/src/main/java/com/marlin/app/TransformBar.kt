package com.marlin.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource

/** Free: the box scales each side on its own (a single line keeps its free ends). */
private fun freeMode(editor: Editor) {
    if (editor.perspCorners != null) editor.cancelPerspective()
    if (editor.warpNodes != null) editor.cancelWarp()
    editor.transformRatio = false
    if (editor.single?.kind == ShapeKind.Line && !editor.freeTransformOn) editor.toggleFreeTransform()
}

/** Uniform: the box keeps the shape's ratio. */
private fun uniformMode(editor: Editor) {
    if (editor.perspCorners != null) editor.cancelPerspective()
    if (editor.warpNodes != null) editor.cancelWarp()
    editor.transformRatio = true
}

/** Distort: four free corners bend the selection in perspective. */
private fun distortMode(editor: Editor) {
    if (editor.perspCorners == null) editor.startPerspective()
}

/** Warp: a mesh of nodes over the selection; dragging them folds and wraps it. */
private fun warpMode(editor: Editor) {
    if (editor.warpNodes == null) editor.startWarp()
}

/**
 * The transform bar, Procreate's transform menu in one glass capsule of two rows: the modes (free, uniform, distort),
 * then the actions. It stays shut until its button ([TransformBarToggle]) opens it, so the screen has one bar less.
 */
@Composable
fun TransformBar(editor: Editor) {
    val picked = editor.selectedIds.isNotEmpty()
    val persp = editor.perspCorners != null
    val warp = editor.warpNodes != null
    val line = editor.single?.kind == ShapeKind.Line
    val free = !persp && !warp && !editor.transformRatio && (!line || editor.freeTransformOn)
    val uniform = !persp && !warp && editor.transformRatio
    // The commands stay in the command search while the bar is shut.
    Searchable(stringResource(R.string.ctx_grp_transform), listOf(
        MenuEntry(if (free) "✓ تحويل حر" else "تحويل حر", picked) { freeMode(editor) }.withIcon(R.drawable.ph_ic_scaling).shownAs(R.string.selm_free_transform),
        MenuEntry(if (uniform) "✓ تحويل منتظم" else "تحويل منتظم", picked) { uniformMode(editor) }.withIcon(R.drawable.ph_ic_ratio).shownAs(R.string.tf_uniform),
        MenuEntry(if (persp) "✓ منظور حر" else "منظور حر", picked) { distortMode(editor) }.withIcon(R.drawable.ph_ic_move_3d).shownAs(R.string.selm_free_perspective),
        MenuEntry(if (warp) "✓ التفاف" else "التفاف", picked) { warpMode(editor) }.withIcon(R.drawable.ph_ic_grid_3x3).shownAs(R.string.tf_warp),
        MenuEntry(if (editor.warpAdvanced) "✓ شبكة متقدمة" else "شبكة متقدمة", warp) { editor.toggleWarpAdvanced() }.withIcon(R.drawable.ph_ic_layout_grid).shownAs(R.string.tf_adv_mesh),
        MenuEntry(if (editor.transformShear) "✓ ميل" else "ميل", picked) { editor.toggleTransformShear() }.withIcon(R.drawable.ph_ic_move_horizontal).shownAs(R.string.selm_shear),
        MenuEntry(if (editor.smartSnapOn) "✓ التقاط ذكي" else "التقاط ذكي") { editor.toggleSmartSnap() }.withIcon(R.drawable.ph_ic_magnet).shownAs(R.string.view_smart_snap),
        MenuEntry("قلب أفقي", picked) { editor.flipSelected(true) }.withIcon(R.drawable.ph_ic_flip_horizontal).shownAs(R.string.ctx_flip_h),
        MenuEntry("قلب عمودي", picked) { editor.flipSelected(false) }.withIcon(R.drawable.ph_ic_flip_vertical).shownAs(R.string.ctx_flip_v),
        MenuEntry("تدوير 45°", picked) { editor.rotateSelected(45f) }.withIcon(R.drawable.ph_ic_rotate_cw).shownAs(R.string.tf_rotate_45),
        MenuEntry("ملاءمة اللوحة", picked) { editor.fitSelectionToBoard() }.withIcon(R.drawable.ph_ic_scan).shownAs(R.string.tf_fit),
    ))
    // Procreate's one capsule: the ways to transform above (icon and name), what to do with the box below (a name under each icon).
    OnDark {
        Box(Modifier.fillMaxWidth().padding(Dimens.pad4), contentAlignment = Alignment.Center) {
            Column(
                Modifier.glass(RoundedCornerShape(Dimens.radius), tint = Palette.glassSurfaceDeep).padding(Dimens.pad4),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ScrollRow(gap = Dimens.pad4, align = Alignment.Center) {
                    ModeChip(R.drawable.ph_ic_scaling, stringResource(R.string.tf_free), free, picked) { freeMode(editor) }
                    ModeChip(R.drawable.ph_ic_ratio, stringResource(R.string.tf_uniform), uniform, picked) { uniformMode(editor) }
                    ModeChip(R.drawable.ph_ic_move_3d, stringResource(R.string.tf_distort), persp, picked) { distortMode(editor) }
                    ModeChip(R.drawable.ph_ic_grid_3x3, stringResource(R.string.tf_warp), warp, picked) { warpMode(editor) }
                }
                ScrollRow(gap = Dimens.pad4, align = Alignment.Center) {
                    // In warp the first command is the mesh's own: every node, or only the corners.
                    if (warp) {
                        LabeledTap(R.drawable.ph_ic_layout_grid, stringResource(R.string.tf_adv_mesh), stringResource(R.string.tf_adv_mesh), active = editor.warpAdvanced) { editor.toggleWarpAdvanced() }
                    } else {
                        LabeledTap(R.drawable.ph_ic_magnet, stringResource(R.string.tf_snap), stringResource(R.string.tf_snap), active = editor.smartSnapOn) { editor.toggleSmartSnap() }
                    }
                    LabeledTap(R.drawable.ph_ic_flip_horizontal, stringResource(R.string.ctx_flip_h), stringResource(R.string.ctx_flip_h), enabled = picked) { editor.flipSelected(true) }
                    LabeledTap(R.drawable.ph_ic_flip_vertical, stringResource(R.string.ctx_flip_v), stringResource(R.string.ctx_flip_v), enabled = picked) { editor.flipSelected(false) }
                    LabeledTap(R.drawable.ph_ic_rotate_cw, stringResource(R.string.tf_rotate_45), stringResource(R.string.tf_rotate_45), enabled = picked) { editor.rotateSelected(45f) }
                    LabeledTap(R.drawable.ph_ic_scan, stringResource(R.string.tf_fit), stringResource(R.string.tf_fit), enabled = picked) { editor.fitSelectionToBoard() }
                    LabeledTap(R.drawable.ph_ic_move_horizontal, stringResource(R.string.selm_shear), stringResource(R.string.selm_shear), active = editor.transformShear, enabled = picked) { editor.toggleTransformShear() }
                    // The four free corners wait for a decision.
                    if (persp || warp) {
                        Box(Modifier.width(Dimens.hairline).height(Dimens.icon).background(Palette.white20))
                        ActionButtonRes("تم", R.string.common_done, true) { if (warp) editor.applyWarp() else editor.applyPerspective() }
                        ActionButtonRes("إلغاء", R.string.common_cancel, true) { if (warp) editor.cancelWarp() else editor.cancelPerspective() }
                    }
                }
            }
        }
    }
}

/** The button that shows or hides the transform bar; it shows with a selection, and lights while the bar is open or the corners are free. */
@Composable
fun TransformBarToggle(editor: Editor, dock: DockState) {
    if (editor.tool != Tool.Select || (editor.selectedIds.isEmpty() && !dock.transform)) return
    IconTap(
        R.drawable.ph_ic_scaling, stringResource(R.string.dock_transform_bar),
        onClick = { dock.toggleTransform() }, active = dock.transform || editor.perspCorners != null || editor.warpNodes != null, modifier = Modifier.size(Dimens.touchBar),
    )
}
