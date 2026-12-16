package com.marlin.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.composables.icons.lucide.R as LucideR

/** A mode or control not built yet: off, and its name says so (each one has its idea in `SUGGESTIONS.md`). */
@Composable
private fun SoonButton(icon: Int, nameRes: Int) {
    IconTap(icon, stringResource(nameRes) + ": " + stringResource(R.string.adjust_soon), onClick = {}, enabled = false, outlined = true)
}

/**
 * The drawing guides bar, laid out as Procreate's panel: the modes in the top row (grid, isometric,
 * perspective, symmetry), the controls under them (color, opacity, thickness, grid size, assisted drawing),
 * then «خيارات» with the other guides (alignment, spacing, golden, logo grid, rulers) and «تم».
 * It stays shut until «عرض» ← «الدلائل» opens it.
 */
@Composable
fun GuidesBar(editor: Editor, dock: DockState, open: (String) -> Unit) {
    var options by remember { mutableStateOf(false) }
    val extra = listOf(
        MenuEntry(if (editor.guidesOn) "✓ أدلة المحاذاة" else "أدلة المحاذاة") { editor.toggleGuides() }.shownAs(R.string.view_align_guides).asToggle(),
        MenuEntry(if (editor.spacingOn) "✓ أدلة المسافات" else "أدلة المسافات") { editor.toggleSpacing() }.shownAs(R.string.view_spacing_guides).asToggle(),
        MenuEntry(editor.golden.label) { editor.cycleGolden() },
        MenuEntry("شبكة الشعار…") { open("logoGrid") }.withIcon(LucideR.drawable.lucide_ic_grid_3x3).shownAs(R.string.view_logo_grid),
        MenuEntry(if (editor.rulersOn) "✓ المساطر والأدلة" else "المساطر والأدلة") { editor.toggleRulers() }.shownAs(R.string.view_rulers).asToggle(),
    ) + if (editor.rulersOn) listOf(
        MenuEntry(if (editor.guidesLocked) "✓ قفل الأدلة" else "قفل الأدلة") { editor.toggleGuidesLock() }.shownAs(R.string.view_lock_guides).asToggle(),
        MenuEntry("مسح الأدلة (${editor.rulerGuides.size})", editor.rulerGuides.isNotEmpty()) { open("confirmClearGuides") }.shownAs(R.string.view_clear_guides, editor.rulerGuides.size),
    ) else emptyList()
    // The commands stay in the command search while the bar is shut.
    Searchable(stringResource(R.string.guides_title), listOf(
        MenuEntry(if (editor.guideGridOn) "✓ شبكة الإنشاء" else "شبكة الإنشاء") { editor.toggleGuideGrid() }.shownAs(R.string.view_guide_grid).asToggle(),
        MenuEntry("مسافة الشبكة: ${fmt(editor.guideStep)}", editor.guideGridOn) { open("guideGrid") }.shownAs(R.string.view_grid_step, fmt(editor.guideStep)),
    ) + extra)
    OnDark {
        Box(Modifier.fillMaxWidth().padding(Dimens.pad4), contentAlignment = Alignment.Center) {
            Column(
                Modifier.glass(RoundedCornerShape(Dimens.radius), tint = Palette.glassSurfaceDeep).padding(horizontal = Dimens.pad4),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // The modes.
                ScrollRow(Modifier.fillMaxWidth(), gap = Dimens.pad8, align = Alignment.Center) {
                    IconTap(LucideR.drawable.lucide_ic_grid_3x3, stringResource(R.string.guides_grid), onClick = { editor.toggleGuideGrid() }, active = editor.guideGridOn, outlined = true)
                    SoonButton(LucideR.drawable.lucide_ic_boxes, R.string.guides_isometric)
                    SoonButton(LucideR.drawable.lucide_ic_move_3d, R.string.guides_perspective)
                    SoonButton(LucideR.drawable.lucide_ic_flip_horizontal_2, R.string.guides_symmetry)
                }
                // The controls.
                ScrollRow(Modifier.fillMaxWidth(), gap = Dimens.pad8, align = Alignment.Center) {
                    SoonButton(LucideR.drawable.lucide_ic_circle, R.string.guides_color)
                    SoonButton(LucideR.drawable.lucide_ic_blend, R.string.guides_opacity)
                    SoonButton(LucideR.drawable.lucide_ic_minus, R.string.guides_thickness)
                    IconTap(
                        LucideR.drawable.lucide_ic_grid_2x2, stringResource(R.string.guides_size), onClick = { open("guideGrid") },
                        enabled = editor.guideGridOn, value = fmt(editor.guideStep), outlined = true,
                    )
                    SoonButton(LucideR.drawable.lucide_ic_magnet, R.string.guides_assisted)
                    Box(Modifier.width(Dimens.hairline).height(Dimens.icon).background(Palette.white20))
                    Box {
                        IconTap(R.drawable.ic_marlin_more, stringResource(R.string.guides_options), onClick = { options = true }, outlined = true, more = true)
                        PopMenu(options, extra) { options = false }
                    }
                    ActionButtonRes("تم", R.string.common_done, true) { dock.guides = false }
                }
            }
        }
    }
}
