package com.marlin.app

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.composables.icons.lucide.R as LucideR

/** A command not built yet: its row is off and says so (each one has its idea in `SUGGESTIONS.md`). */
private fun soon(label: String, name: Int, icon: Int): MenuEntry =
    MenuEntry(label, false) {}.withIcon(icon).shownAs(name).also { it.why = R.string.adjust_soon }

/** A command that needs a selection: off, with the reason, while nothing is selected. */
private fun MenuEntry.needsSelection(has: Boolean): MenuEntry = also { if (!has) it.why = R.string.tools_need_one }

/** The three groups of «تعديلات» as Procreate orders them: color, distortion, glow and effects. */
private fun adjustGroups(editor: Editor, open: (String) -> Unit): List<List<MenuEntry>> {
    val has = editor.selectedIds.isNotEmpty()
    return listOf(
        listOf(
            MenuEntry("إعادة تلوين", editor.shapes.isNotEmpty()) { open("recolor") }.shownAs(R.string.bars_recolor),
            soon("موازنة الألوان", R.string.adjust_balance, LucideR.drawable.lucide_ic_sliders_horizontal),
            soon("منحنيات", R.string.adjust_curves, LucideR.drawable.lucide_ic_spline),
            soon("خريطة التدرج", R.string.adjust_gradient_map, LucideR.drawable.lucide_ic_blend),
        ),
        listOf(
            MenuEntry("تقعير وانتفاخ", has) { open("pucker") }.withIcon(LucideR.drawable.lucide_ic_circle_dot).shownAs(R.string.selm_pucker).needsSelection(has),
            MenuEntry("خشونة", has) { open("roughen") }.withIcon(LucideR.drawable.lucide_ic_mountain).shownAs(R.string.selm_roughen).needsSelection(has),
            MenuEntry("التواء", has) { open("twist") }.withIcon(LucideR.drawable.lucide_ic_tornado).shownAs(R.string.selm_twist).needsSelection(has),
            MenuEntry("تعرّج (Zig Zag)", has) { open("zigzag") }.withIcon(LucideR.drawable.lucide_ic_activity).shownAs(R.string.selm_zigzag).needsSelection(has),
            MenuEntry("مغلف (Envelope)", has) { open("envelope") }.withIcon(LucideR.drawable.lucide_ic_vector_square).shownAs(R.string.selm_envelope).needsSelection(has),
            MenuEntry("منظور (Perspective)", has) { open("perspective") }.withIcon(LucideR.drawable.lucide_ic_move_3d).shownAs(R.string.selm_perspective).needsSelection(has),
        ),
        listOf(
            MenuEntry("ظل وتوهج", has) { open("shadow") }.withIcon(LucideR.drawable.lucide_ic_sun).shownAs(R.string.selm_shadow_glow).needsSelection(has),
            MenuEntry("توهج العدسة", has) { open("flare") }.withIcon(LucideR.drawable.lucide_ic_sparkles).shownAs(R.string.selm_lens_flare).needsSelection(has),
            soon("تمويه غاوسي", R.string.adjust_blur, LucideR.drawable.lucide_ic_droplets),
            soon("نصف تونية", R.string.adjust_halftone, LucideR.drawable.lucide_ic_grid_3x3),
        ),
    )
}

/** The wand: «تعديلات», the commands that change how a drawing looks, in three groups. */
@Composable
fun AdjustMenu(shown: Boolean, editor: Editor, open: (String) -> Unit, onClose: () -> Unit) {
    val groups = adjustGroups(editor, open)
    // Recolor is found by the command search; the others are found in the selection bar.
    Searchable(stringResource(R.string.adjust_title), groups.first().take(1))
    PopMenu(shown, onClose) {
        PopHeader(stringResource(R.string.adjust_title))
        groups.forEachIndexed { i, group ->
            if (i > 0) Spacer(Modifier.size(Dimens.pad8))
            for (entry in group) PopRow(entry, onClose)
        }
    }
}
