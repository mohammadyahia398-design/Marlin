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
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

/** The section left open, kept while the app is open. */
private var openSection by mutableStateOf<String?>(null)

/** A section as the menu shows it; [need] says what is missing when its commands cannot run yet. */
private class Section(val title: String, val entries: List<MenuEntry>, val need: Int? = null, val nameRes: Int? = null)

/** The entry as it is, but off unless [ok], and running [before] first. */
private fun MenuEntry.gated(ok: Boolean, before: () -> Unit): MenuEntry {
    val inner = this
    return MenuEntry(label, enabled && ok) {
        before()
        inner.onClick()
    }.also {
        it.icon = inner.icon
        it.res = inner.res
        it.args = inner.args
    }
}

private fun sections(editor: Editor, open: (String) -> Unit, files: FileActions, context: Context): List<Section> {
    val count = editor.selectedIds.size
    // The selection's modes show their options only with «تحديد» in hand.
    val toSelect = { if (editor.tool != Tool.Select) editor.selectTool(Tool.Select) }
    // «تأثير» lives in the wand's menu now.
    val onSelection = selectionGroups(editor, open).filter { it.title != "تأثير" }.map { g ->
        // «تحديد» works with nothing selected; its entries already know when they can run.
        val least = when (g.title) {
            "تحديد" -> 0
            "دمج", "أقنعة" -> 2
            else -> 1
        }
        val entries = g.entries.map { it.gated(count >= least, toSelect) }.toMutableList()
        val need = when {
            count >= least -> null
            least == 2 -> R.string.tools_need_two
            else -> R.string.tools_need_one
        }
        Section(g.title, entries, need)
    }
    val zoom = listOf(
        MenuEntry("قسم التكبير", false) {}.shownAs(R.string.canvas_g_zoom).asHeader(),
        MenuEntry("التكبير الآن: ${(editor.scale * 100f).roundToInt()}%", false) {}.shownAs(R.string.tools_zoom_now, (editor.scale * 100f).roundToInt()),
        MenuEntry("تكبير 25%") { editor.zoomTo(0.25f) }.shownAs(R.string.tools_zoom_to, 25),
        MenuEntry("تكبير 50%") { editor.zoomTo(0.5f) }.shownAs(R.string.tools_zoom_to, 50),
        MenuEntry("تكبير 100%") { editor.zoomTo(1f) }.shownAs(R.string.tools_zoom_to, 100),
        MenuEntry("تكبير 200%") { editor.zoomTo(2f) }.shownAs(R.string.tools_zoom_to, 200),
        MenuEntry("تكبير 400%") { editor.zoomTo(4f) }.shownAs(R.string.tools_zoom_to, 400),
    )
    // Procreate's Actions order: the four tabs first, then the selection groups and the symbols.
    val actions = listOf(
        Section("إضافة", addEntries(editor, open, files), nameRes = R.string.tools_tab_add),
        Section("لوحة", canvasEntries(editor, open) + zoom, nameRes = R.string.tools_tab_canvas),
        Section("مشاركة", shareEntries(editor, open, files), nameRes = R.string.tools_tab_share),
        Section("تفضيلات", listOf(MenuEntry("الإعدادات…") { open("settings") }.withIcon(R.drawable.ph_ic_settings_2).shownAs(R.string.prefs_open)), nameRes = R.string.tools_tab_prefs),
        Section("مساعدة", helpEntries(open), nameRes = R.string.tools_tab_help),
    )
    return actions + onSelection + Section("رمز", symbolEntries(editor, open), nameRes = R.string.bars_symbol)
}

/** The wrench: «إجراءات», search, then the four tabs, the selection groups and the symbols; the tab left open is shown again. */
@Composable
fun ToolsMenu(shown: Boolean, editor: Editor, open: (String) -> Unit, files: FileActions, onClose: () -> Unit) {
    val context = LocalContext.current
    val all = sections(editor, open, files, context)
    // The preferences' commands stay in the command search; their screen is `SettingsDialog`.
    Searchable(stringResource(R.string.tools_tab_prefs), windowEntries(editor, context, open))
    // The reference picture's commands stay in the command search; their screen is `ReferenceWindow`.
    Searchable(stringResource(R.string.ref_title), referenceEntries(open, files))
    // The command search finds the four tabs and the symbols while this menu is closed (the selection groups are found in their own bar).
    for (s in all) {
        val name = s.nameRes ?: continue
        if (s.title in searchedTabs) key(s.title) { Searchable(stringResource(name), s.entries.filter { !it.header && it.searchable }) }
    }
    PopMenu(shown, onClose) {
        PopHeader(stringResource(R.string.tools_title))
        PopRow(MenuEntry("بحث") { open("search") }.shownAs(R.string.bars_search), onClose)
        Spacer(Modifier.size(Dimens.pad8))
        val section = all.firstOrNull { it.title == openSection } ?: all.first()
        PopTabs(all.map { it.title }, section.title, all.mapNotNull { s -> s.nameRes?.let { s.title to it } }.toMap()) { openSection = it }
        section.need?.let { PopNote(stringResource(it)) }
        for (entry in section.entries) PopRow(entry, onClose)
    }
}

private val searchedTabs = setOf("إضافة", "لوحة", "مشاركة", "تفضيلات", "مساعدة", "رمز")
