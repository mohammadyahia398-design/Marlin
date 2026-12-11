package com.marlin.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.R as LucideR
import kotlin.math.roundToInt

/** The section left open, kept while the app is open. */
private var openSection by mutableStateOf<String?>(null)

/** A section as the menu shows it; [need] says what is missing when its commands cannot run yet. */
private class Section(val title: String, val entries: List<MenuEntry>, val need: String? = null)

/** The entry as it is, but off unless [ok], and running [before] first. */
private fun MenuEntry.gated(ok: Boolean, before: () -> Unit): MenuEntry {
    val inner = this
    return MenuEntry(label, enabled && ok) {
        before()
        inner.onClick()
    }.also { it.icon = inner.icon }
}

private fun sections(editor: Editor, open: (String) -> Unit, files: FileActions): List<Section> {
    val count = editor.selectedIds.size
    // The selection's modes show their options only with «تحديد» in hand.
    val toSelect = { if (editor.tool != Tool.Select) editor.selectTool(Tool.Select) }
    val onSelection = selectionGroups(editor, open).map { g ->
        // «تحديد» works with nothing selected; its entries already know when they can run.
        val least = when (g.title) {
            "تحديد" -> 0
            "دمج" -> 2
            else -> 1
        }
        val entries = g.entries.map { it.gated(count >= least, toSelect) }.toMutableList()
        if (g.title == "نمط") {
            entries.add(MenuEntry("إعادة تلوين", editor.shapes.isNotEmpty()) { open("recolor") })
        }
        val need = when {
            count >= least -> null
            least == 2 -> "حدّد شكلين أولًا"
            else -> "حدّد شكلًا أولًا"
        }
        Section(g.title, entries, need)
    }
    val zoom = listOf(
        MenuEntry("التكبير الآن: ${(editor.scale * 100f).roundToInt()}%", false) {},
        MenuEntry("تكبير 25%") { editor.zoomTo(0.25f) },
        MenuEntry("تكبير 50%") { editor.zoomTo(0.5f) },
        MenuEntry("تكبير 100%") { editor.zoomTo(1f) },
        MenuEntry("تكبير 200%") { editor.zoomTo(2f) },
        MenuEntry("تكبير 400%") { editor.zoomTo(4f) },
    )
    return onSelection + listOf(
        Section("عرض", zoom + viewEntries(editor, open)),
        Section("رمز", symbolEntries(editor, open)),
        Section("ملف", fileEntries(editor, open, files)),
    )
}

/** The wrench: search, then every command group as a tab; the tab left open is shown again. */
@Composable
fun ToolsMenu(shown: Boolean, editor: Editor, open: (String) -> Unit, files: FileActions, onClose: () -> Unit) {
    PopMenu(shown, onClose) {
        PopRow(MenuEntry("بحث") { open("search") }, onClose)
        Spacer(Modifier.size(Dimens.pad8))
        val all = sections(editor, open, files)
        val section = all.firstOrNull { it.title == openSection } ?: all.first()
        PopTabs(all.map { it.title }, section.title) { openSection = it }
        if (section.need != null) PopNote(section.need)
        for (entry in section.entries) PopRow(entry, onClose)
    }
}
