package com.marlin.app

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource

/**
 * The selection bar, Procreate's selection menu in two glass rows: the ways to select, then what to do with
 * the selection. It stays shut until its button ([SelectBarToggle]) opens it, so the screen has one bar less.
 */
@Composable
fun SelectBar(editor: Editor, open: (String) -> Unit) {
    val any = editor.shapes.isNotEmpty()
    val picked = editor.selectedIds.isNotEmpty()
    // The commands stay in the command search while the bar is shut.
    Searchable(stringResource(R.string.ctx_grp_select), listOf(
        MenuEntry(if (editor.pick.mode == PickMode.Wand) "✓ عصا سحرية" else "عصا سحرية") { editor.togglePick(PickMode.Wand) }.withIcon(R.drawable.ph_ic_wand).shownAs(R.string.selm_wand),
        MenuEntry(if (editor.pick.mode == PickMode.Lasso) "✓ لاسو" else "لاسو") { editor.togglePick(PickMode.Lasso) }.withIcon(R.drawable.ph_ic_lasso).shownAs(R.string.selm_lasso),
        MenuEntry(if (editor.pick.mode == PickMode.Path) "✓ تحديد بمسار" else "تحديد بمسار") { editor.togglePick(PickMode.Path) }.withIcon(R.drawable.ph_ic_route).shownAs(R.string.selm_select_by_path),
        MenuEntry(if (editor.pick.mode == PickMode.Rect) "✓ مستطيل" else "مستطيل") { editor.togglePick(PickMode.Rect) }.withIcon(R.drawable.ph_ic_square),
        MenuEntry(if (editor.pick.mode == PickMode.Ellipse) "✓ إهليلج" else "إهليلج") { editor.togglePick(PickMode.Ellipse) }.withIcon(R.drawable.ph_ic_circle),
        MenuEntry("تعبئة بلون", picked) { open("color") }.withIcon(R.drawable.ph_ic_paint_bucket),
        MenuEntry(if (editor.multiSelect) "✓ تحديد متعدد" else "تحديد متعدد") { editor.toggleMultiSelect() }.withIcon(R.drawable.ph_ic_square_plus).shownAs(R.string.ctx_multi_select),
        MenuEntry("تحديد الكل", any) { editor.selectAll() }.withIcon(R.drawable.ph_ic_square_dashed_mouse_pointer).shownAs(R.string.ctx_select_all),
        MenuEntry("عكس التحديد", any) { editor.invertSelection() }.withIcon(R.drawable.ph_ic_arrow_left_right).shownAs(R.string.selm_invert_selection),
        MenuEntry("إلغاء التحديد", picked) { editor.clearSelection() }.withIcon(R.drawable.ph_ic_x).shownAs(R.string.ctx_deselect),
    ))
    // Procreate's one capsule: the ways to select above (icon and name), what to do with the selection below (a name under each icon).
    OnDark {
        Box(Modifier.fillMaxWidth().padding(Dimens.pad4), contentAlignment = Alignment.Center) {
            Column(
                Modifier.glass(RoundedCornerShape(Dimens.radius), tint = Palette.glassSurfaceDeep).padding(Dimens.pad4),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ScrollRow(gap = Dimens.pad4, align = Alignment.Center) {
                    ModeChip(R.drawable.ph_ic_wand, stringResource(R.string.selm_wand), editor.pick.mode == PickMode.Wand) { editor.togglePick(PickMode.Wand) }
                    ModeChip(R.drawable.ph_ic_lasso, stringResource(R.string.selm_lasso), editor.pick.mode == PickMode.Lasso) { editor.togglePick(PickMode.Lasso) }
                    ModeChip(R.drawable.ph_ic_route, stringResource(R.string.selm_select_by_path), editor.pick.mode == PickMode.Path) { editor.togglePick(PickMode.Path) }
                    ModeChip(R.drawable.ph_ic_square, stringResource(R.string.selbar_rect), editor.pick.mode == PickMode.Rect) { editor.togglePick(PickMode.Rect) }
                    ModeChip(R.drawable.ph_ic_circle, stringResource(R.string.selbar_ellipse), editor.pick.mode == PickMode.Ellipse) { editor.togglePick(PickMode.Ellipse) }
                }
                ScrollRow(gap = Dimens.pad4, align = Alignment.Center) {
                    // One switch for Procreate's Add and Remove: while it is on, touching a shape adds it, touching a chosen one removes it.
                    LabeledTap(R.drawable.ph_ic_square_plus, stringResource(R.string.selbar_add_remove), stringResource(R.string.selbar_add_remove), editor.multiSelect) { editor.toggleMultiSelect() }
                    LabeledTap(R.drawable.ph_ic_arrow_left_right, stringResource(R.string.selm_invert_selection), stringResource(R.string.selbar_invert), enabled = any) { editor.invertSelection() }
                    LabeledTap(R.drawable.ph_ic_copy, stringResource(R.string.common_copy), stringResource(R.string.common_copy), enabled = picked) { editor.copySelected() }
                    LabeledTap(R.drawable.ph_ic_clipboard_paste, stringResource(R.string.common_paste), stringResource(R.string.common_paste), enabled = editor.canPaste) { editor.pasteClip() }
                    LabeledTap(R.drawable.ph_ic_square_dashed_mouse_pointer, stringResource(R.string.ctx_select_all), stringResource(R.string.selbar_all), enabled = any) { editor.selectAll() }
                    LabeledTap(R.drawable.ph_ic_paint_bucket, stringResource(R.string.selbar_fill), stringResource(R.string.selbar_fill), enabled = picked) { open("color") }
                    LabeledTap(R.drawable.ph_ic_x, stringResource(R.string.ctx_deselect), stringResource(R.string.selbar_clear), enabled = picked) { editor.clearSelection() }
                }
            }
        }
    }
}

/** One way of selecting, as Procreate's mode row shows it: the icon and its name side by side; the chosen one wears the disc. */
@Composable
internal fun ModeChip(icon: Int, name: String, active: Boolean, enabled: Boolean = true, onClick: () -> Unit) {
    Row(
        Modifier
            .heightIn(min = Dimens.touch)
            .clip(CircleShape)
            .background(if (active) Palette.activeDisc(true) else Color.Transparent, CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { if (active) selected = true }
            .padding(horizontal = Dimens.pad12),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.pad8),
    ) {
        val ink = Palette.white.copy(alpha = if (enabled) 1f else 0.5f)
        Icon(painterResource(icon), contentDescription = null, tint = ink, modifier = Modifier.size(Dimens.icon))
        Text(name, color = ink, fontSize = Dimens.textRead, maxLines = 1)
    }
}

/** An icon button with its short name under it; the name is read out by the icon, so the text itself is hidden from readers. */
@Composable
internal fun LabeledTap(icon: Int, name: String, caption: String, active: Boolean = false, enabled: Boolean = true, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconTap(icon, name, onClick = onClick, active = active, enabled = enabled, outlined = true)
        Text(
            caption,
            color = Palette.white.copy(alpha = if (enabled) 1f else 0.5f),
            fontSize = Dimens.textRead,
            maxLines = 1,
            modifier = Modifier.clearAndSetSemantics { },
        )
    }
}

/** The button that shows or hides the selection bar; lit while the bar is open or a way of selecting is on. */
@Composable
fun SelectBarToggle(editor: Editor, dock: DockState) {
    val on = editor.pick.mode != PickMode.Off || editor.multiSelect
    IconTap(
        R.drawable.ph_ic_square_dashed, stringResource(R.string.dock_select_bar),
        onClick = { dock.toggleSelect() }, active = dock.select || on, modifier = Modifier.size(Dimens.touchBar),
        state = if (on && !dock.select) stringResource(R.string.dock_select_mode_on) else null,
    )
}
