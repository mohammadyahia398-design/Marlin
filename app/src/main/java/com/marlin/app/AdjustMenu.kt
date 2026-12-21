package com.marlin.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Box

/** A command that needs a selection: off, with the reason, while nothing is selected. */
private fun MenuEntry.needsSelection(has: Boolean): MenuEntry = also { if (!has) it.why = R.string.tools_need_one }
private fun MenuEntry.needsTwo(has: Boolean): MenuEntry = also { if (!has) it.why = R.string.tools_need_two }

/** The three groups of «تعديلات» as Procreate orders them: color, distortion, glow and effects. */
private fun adjustGroups(editor: Editor, open: (String) -> Unit): List<List<MenuEntry>> {
    val has = editor.selectedIds.isNotEmpty()
    val two = editor.selectedIds.size >= 2
    return listOf(
        listOf(
            MenuEntry("إعادة تلوين", editor.shapes.isNotEmpty()) { open("recolor") }.shownAs(R.string.bars_recolor),
        ),
        listOf(
            MenuEntry("تقعير وانتفاخ", has) { open("pucker") }.withIcon(R.drawable.ph_ic_circle_dot).shownAs(R.string.selm_pucker).needsSelection(has),
            MenuEntry("خشونة", has) { open("roughen") }.withIcon(R.drawable.ph_ic_mountain).shownAs(R.string.selm_roughen).needsSelection(has),
            MenuEntry("التواء", has) { open("twist") }.withIcon(R.drawable.ph_ic_tornado).shownAs(R.string.selm_twist).needsSelection(has),
            MenuEntry("تعرّج (Zig Zag)", has) { open("zigzag") }.withIcon(R.drawable.ph_ic_activity).shownAs(R.string.selm_zigzag).needsSelection(has),
            MenuEntry("ضبابية", has) { open("blur") }.withIcon(R.drawable.ph_ic_droplets).shownAs(R.string.blur_title).needsSelection(has),
            MenuEntry("خربشة", has) { open("scribble") }.withIcon(R.drawable.ph_ic_pencil_line).shownAs(R.string.scribble_title).needsSelection(has),
            MenuEntry("مغلف (Envelope)", has) { open("envelope") }.withIcon(R.drawable.ph_ic_vector_square).shownAs(R.string.selm_envelope).needsSelection(has),
            MenuEntry("منظور (Perspective)", has) { open("perspective") }.withIcon(R.drawable.ph_ic_move_3d).shownAs(R.string.selm_perspective).needsSelection(has),
        ),
        listOf(
            MenuEntry("ظل وتوهج", has) { open("shadow") }.withIcon(R.drawable.ph_ic_sun).shownAs(R.string.selm_shadow_glow).needsSelection(has),
            MenuEntry("توهج العدسة", has) { open("flare") }.withIcon(R.drawable.ph_ic_sparkles).shownAs(R.string.selm_lens_flare).needsSelection(has),
        ),
        listOf(
            MenuEntry("دمج", two) { editor.combine(BoolOp.Union) }.withIcon(R.drawable.ph_ic_squares_unite).shownAs(R.string.menu_union).needsTwo(two),
            MenuEntry("طرح", two) { editor.combine(BoolOp.Difference) }.withIcon(R.drawable.ph_ic_squares_subtract).shownAs(R.string.selm_subtract).needsTwo(two),
            MenuEntry("طرح الخلف", two) { editor.combine(BoolOp.MinusBack) }.withIcon(R.drawable.ph_ic_square_minus).shownAs(R.string.selm_minus_back).needsTwo(two),
            MenuEntry("تقاطع", two) { editor.combine(BoolOp.Intersect) }.withIcon(R.drawable.ph_ic_squares_intersect).shownAs(R.string.selm_intersect).needsTwo(two),
            MenuEntry("استبعاد", two) { editor.combine(BoolOp.Xor) }.withIcon(R.drawable.ph_ic_squares_exclude).shownAs(R.string.selm_exclude).needsTwo(two),
            MenuEntry("تقسيم", two) { editor.combine(BoolOp.Split) }.withIcon(R.drawable.ph_ic_split).shownAs(R.string.selm_split).needsTwo(two),
            MenuEntry("تمازج (Blend)", editor.canBlend) { open("blend") }.withIcon(R.drawable.ph_ic_blend).shownAs(R.string.selm_blend).needsTwo(editor.canBlend),
        ),
    )
}

/** The wand: «تعديلات», in Procreate's order: colors, distortion, effects, then the pathfinder and blend commands. */
@Composable
fun AdjustMenu(shown: Boolean, editor: Editor, open: (String) -> Unit, onClose: () -> Unit) {
    val groups = adjustGroups(editor, open)
    // Recolor is found by the command search; the others are found in the selection bar.
    Searchable(stringResource(R.string.adjust_title), groups.first().take(1))
    PopMenu(shown, onClose) {
        PopHeader(stringResource(R.string.adjust_title))
        groups.forEachIndexed { i, group ->
            if (i > 0) Spacer(Modifier.size(Dimens.pad8))
            // Procreate's way: no title over a group, one soft card per group, a hairline between its rows.
            Column(Modifier.width(Dimens.menuWidth).clip(RoundedCornerShape(Dimens.radiusInner)).background(Palette.white.copy(alpha = 0.06f))) {
                group.forEachIndexed { j, entry ->
                    if (j > 0) Box(Modifier.width(Dimens.menuWidth).height(Dimens.hairline).background(Palette.white.copy(alpha = 0.08f)))
                    PopRow(entry, onClose)
                }
            }
        }
    }
}
