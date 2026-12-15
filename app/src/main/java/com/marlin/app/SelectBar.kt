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

/**
 * The selection bar, Procreate's selection menu in one glass row: the ways to select, then what to do with
 * the selection. It stays shut until its button ([SelectBarToggle]) opens it, so the screen has one bar less.
 */
@Composable
fun SelectBar(editor: Editor) {
    val any = editor.shapes.isNotEmpty()
    val picked = editor.selectedIds.isNotEmpty()
    // The commands stay in the command search while the bar is shut.
    Searchable(stringResource(R.string.ctx_grp_select), listOf(
        MenuEntry(if (editor.pick.mode == PickMode.Wand) "✓ عصا سحرية" else "عصا سحرية") { editor.togglePick(PickMode.Wand) }.withIcon(LucideR.drawable.lucide_ic_wand).shownAs(R.string.selm_wand),
        MenuEntry(if (editor.pick.mode == PickMode.Lasso) "✓ لاسو" else "لاسو") { editor.togglePick(PickMode.Lasso) }.withIcon(LucideR.drawable.lucide_ic_lasso).shownAs(R.string.selm_lasso),
        MenuEntry(if (editor.pick.mode == PickMode.Path) "✓ تحديد بمسار" else "تحديد بمسار") { editor.togglePick(PickMode.Path) }.withIcon(LucideR.drawable.lucide_ic_route).shownAs(R.string.selm_select_by_path),
        MenuEntry(if (editor.multiSelect) "✓ تحديد متعدد" else "تحديد متعدد") { editor.toggleMultiSelect() }.withIcon(LucideR.drawable.lucide_ic_square_plus).shownAs(R.string.ctx_multi_select),
        MenuEntry("تحديد الكل", any) { editor.selectAll() }.withIcon(LucideR.drawable.lucide_ic_square_dashed_mouse_pointer).shownAs(R.string.ctx_select_all),
        MenuEntry("عكس التحديد", any) { editor.invertSelection() }.withIcon(LucideR.drawable.lucide_ic_arrow_left_right).shownAs(R.string.selm_invert_selection),
        MenuEntry("إلغاء التحديد", picked) { editor.clearSelection() }.withIcon(LucideR.drawable.lucide_ic_x).shownAs(R.string.ctx_deselect),
    ))
    ActionRow {
        // The ways to select.
        IconTap(LucideR.drawable.lucide_ic_wand, stringResource(R.string.selm_wand), onClick = { editor.togglePick(PickMode.Wand) }, active = editor.pick.mode == PickMode.Wand, outlined = true)
        IconTap(LucideR.drawable.lucide_ic_lasso, stringResource(R.string.selm_lasso), onClick = { editor.togglePick(PickMode.Lasso) }, active = editor.pick.mode == PickMode.Lasso, outlined = true)
        IconTap(LucideR.drawable.lucide_ic_route, stringResource(R.string.selm_select_by_path), onClick = { editor.togglePick(PickMode.Path) }, active = editor.pick.mode == PickMode.Path, outlined = true)
        SoonButton(LucideR.drawable.lucide_ic_rectangle_horizontal, R.string.sel_rectangle)
        SoonButton(LucideR.drawable.lucide_ic_circle, R.string.sel_ellipse)
        Box(Modifier.width(Dimens.hairline).height(Dimens.icon).background(Palette.white20))
        // What to do with the selection.
        IconTap(LucideR.drawable.lucide_ic_square_plus, stringResource(R.string.ctx_multi_select), onClick = { editor.toggleMultiSelect() }, active = editor.multiSelect, outlined = true)
        IconTap(LucideR.drawable.lucide_ic_square_dashed_mouse_pointer, stringResource(R.string.ctx_select_all), onClick = { editor.selectAll() }, enabled = any, outlined = true)
        IconTap(LucideR.drawable.lucide_ic_arrow_left_right, stringResource(R.string.selm_invert_selection), onClick = { editor.invertSelection() }, enabled = any, outlined = true)
        IconTap(LucideR.drawable.lucide_ic_x, stringResource(R.string.ctx_deselect), onClick = { editor.clearSelection() }, enabled = picked, outlined = true)
        SoonButton(LucideR.drawable.lucide_ic_circle_dot_dashed, R.string.sel_feather)
        SoonButton(LucideR.drawable.lucide_ic_save, R.string.sel_save_load)
    }
}

/** The button that shows or hides the selection bar; lit while the bar is open or a way of selecting is on. */
@Composable
fun SelectBarToggle(editor: Editor, dock: DockState) {
    val on = editor.pick.mode != PickMode.Off || editor.multiSelect
    IconTap(
        LucideR.drawable.lucide_ic_square_dashed, stringResource(R.string.dock_select_bar),
        onClick = { dock.toggleSelect() }, active = dock.select || on, modifier = Modifier.size(Dimens.touchBar),
        state = if (on && !dock.select) stringResource(R.string.dock_select_mode_on) else null,
    )
}
