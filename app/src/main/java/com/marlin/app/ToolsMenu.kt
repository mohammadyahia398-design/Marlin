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

private val MenuWidth = 220.dp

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

private fun sections(editor: Editor, open: (String) -> Unit, context: android.content.Context, files: FileActions): List<Section> {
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
        Section("ملف", fileEntries(editor, context, open, files)),
    )
}

/** The wrench: search, then every command group as a section; one section is open at a time. */
@Composable
fun ToolsMenu(shown: Boolean, editor: Editor, open: (String) -> Unit, files: FileActions, onClose: () -> Unit) {
    val context = LocalContext.current
    SoftMenu(shown, onClose) {
        ToolRow(MenuEntry("بحث") { open("search") }, onClose)
        for (section in sections(editor, open, context, files)) {
            val unfolded = openSection == section.title
            Row(
                Modifier
                    .width(MenuWidth)
                    .heightIn(min = Dimens.touch)
                    .clip(RoundedCornerShape(14.dp))
                    .then(if (unfolded) Modifier.background(Soft.tint) else Modifier)
                    .clickable { openSection = if (unfolded) null else section.title }
                    .padding(horizontal = Dimens.pad8),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.pad8),
            ) {
                EntryIcon(iconOf(section.title), Soft.ink)
                Text(section.title, color = Soft.ink, fontSize = Dimens.textBody, modifier = Modifier.weight(1f))
                Icon(
                    painterResource(if (unfolded) LucideR.drawable.lucide_ic_chevron_down else LucideR.drawable.lucide_ic_chevron_left),
                    contentDescription = null,
                    tint = Soft.ink.copy(alpha = 0.5f),
                    modifier = Modifier.size(Dimens.iconSmall),
                )
            }
            if (!unfolded) continue
            if (section.need != null) {
                Text(section.need, color = Soft.ink.copy(alpha = 0.6f), fontSize = Dimens.textRead, modifier = Modifier.padding(horizontal = Dimens.pad8, vertical = Dimens.pad4))
            }
            for (entry in section.entries) ToolRow(entry, onClose)
        }
    }
}

/** One command: its icon and name; a switched-on one is filled with the accent. */
@Composable
private fun ToolRow(entry: MenuEntry, onClose: () -> Unit) {
    val active = entry.label.startsWith("✓ ")
    val tint = if (active) Color.White else Soft.ink.copy(alpha = if (entry.enabled) 1f else 0.35f)
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier
            .width(MenuWidth)
            .heightIn(min = Dimens.touch)
            .clip(shape)
            .then(if (active) Modifier.background(Soft.accent, shape) else Modifier)
            .clickable(enabled = entry.enabled) {
                onClose()
                entry.onClick()
            }
            .padding(horizontal = Dimens.pad8, vertical = Dimens.pad4),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.pad8),
    ) {
        EntryIcon(iconOf(entry.label) ?: entry.icon, tint)
        Text(entry.label.removePrefix("✓ "), color = tint, fontSize = Dimens.textBody, maxLines = 2)
    }
}

/** The icon, or its empty place so the names stay in one line. */
@Composable
private fun EntryIcon(icon: Int?, tint: Color) {
    if (icon != null) {
        Icon(painterResource(icon), contentDescription = null, tint = tint, modifier = Modifier.size(Dimens.icon))
    } else {
        Spacer(Modifier.size(Dimens.icon))
    }
}
