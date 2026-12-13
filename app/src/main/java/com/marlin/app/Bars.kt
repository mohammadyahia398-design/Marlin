package com.marlin.app

import android.content.Context
import android.content.res.Resources
import androidx.compose.ui.Alignment
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.R as LucideR

class MenuEntry(val label: String, val enabled: Boolean = true, val onClick: () -> Unit) {
    /** A Lucide drawable shown before the label, or null. */
    var icon: Int? = null

    /** The text shown for this command, a string resource; [label] stays its key (icon, search and menu matching). */
    var res: Int? = null
    var args: List<Any> = emptyList()

    /** Shows the string [id] (with [a]) as this command's name instead of the key. */
    fun shownAs(id: Int, vararg a: Any): MenuEntry {
        res = id
        args = a.toList()
        return this
    }

    /** The name as shown: from `strings.xml` when [res] is set, else the key without its «✓ » mark. */
    fun shownText(r: Resources): String {
        val id = res ?: return label.removePrefix("✓ ")
        return if (args.isEmpty()) r.getString(id) else r.getString(id, *args.toTypedArray())
    }

    fun withIcon(res: Int): MenuEntry {
        icon = res
        return this
    }
}

@Composable
internal fun MenuButton(label: String, enabled: Boolean, entries: List<MenuEntry>, nameRes: Int? = null) {
    var open by remember { mutableStateOf(false) }
    val name = if (nameRes != null) stringResource(nameRes) else label
    Searchable(name, if (enabled) entries else emptyList())
    Box {
        IconTap(iconOf(label), name, onClick = { open = true }, enabled = enabled, outlined = true, more = true)
        PopMenu(open && enabled, entries) { open = false }
    }
}

/** The one row of a bar: a single line that scrolls sideways when its buttons do not fit. */
@Composable
internal fun ActionRow(content: @Composable RowScope.() -> Unit) {
    val shape = RoundedCornerShape(Dimens.radiusPanel)
    OnDark {
        ScrollRow(
            Modifier
                .fillMaxWidth()
                .padding(Dimens.pad4)
                .glass(shape)
                .padding(Dimens.pad4),
            gap = Dimens.pad4,
            align = Alignment.Center,
        ) { content() }
    }
}

/**
 * The one horizontal row of the app (bars, chips, swatches): it never wraps to a second line; what
 * does not fit scrolls sideways. When everything fits it sits at [align].
 */
@Composable
fun ScrollRow(
    modifier: Modifier = Modifier,
    gap: Dp = Dimens.pad8,
    align: Alignment = Alignment.CenterStart,
    content: @Composable RowScope.() -> Unit,
) {
    Box(modifier, contentAlignment = align) {
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(gap),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

@Composable
internal fun ActionButton(label: String, enabled: Boolean, onClick: () -> Unit) = ActionButtonCore(label, null, enabled, onClick)

/** As [ActionButton], but the name shown is the string [nameRes] and [label] stays the key. */
@Composable
internal fun ActionButtonRes(label: String, nameRes: Int, enabled: Boolean, onClick: () -> Unit) = ActionButtonCore(label, nameRes, enabled, onClick)

@Composable
private fun ActionButtonCore(label: String, nameRes: Int?, enabled: Boolean, onClick: () -> Unit) {
    Searchable("", listOf(MenuEntry(label, enabled, onClick).also { it.res = nameRes }))
    IconTap(
        iconOf(label),
        if (nameRes != null) stringResource(nameRes) else label.removePrefix("✓ "),
        onClick = onClick,
        enabled = enabled,
        active = label.startsWith("✓ "),
        value = if (label.contains(": ")) label.substringAfter(": ") else null,
        outlined = true,
    )
}

/** The file commands the screen supplies. */
class FileActions(
    val hasImage: Boolean,
    val onSave: () -> Unit,
    val onOpen: () -> Unit,
    val onImage: () -> Unit,
    val onPlaceImage: () -> Unit,
    val onPdf: () -> Unit,
    val onPdfShapes: () -> Unit,
    val onSvg: () -> Unit,
    val onBrushSvg: () -> Unit,
    val onProjects: () -> Unit,
    val onRemoveImage: () -> Unit,
)

fun viewEntries(editor: Editor, open: (String) -> Unit): List<MenuEntry> {
    val view = mutableListOf(
        MenuEntry("ملاءمة") { editor.fit() }.shownAs(R.string.view_fit),
        MenuEntry(if (editor.outlineOn) "✓ عرض الخطوط" else "عرض الخطوط") { editor.toggleOutline() }.shownAs(R.string.view_outline),
        MenuEntry("تدوير العرض +15°") { editor.turnViewBy(15f) }.shownAs(R.string.view_rotate_p15),
        MenuEntry("تدوير العرض -15°") { editor.turnViewBy(-15f) }.shownAs(R.string.view_rotate_m15),
        MenuEntry("تدوير العرض +90°") { editor.turnViewBy(90f) }.shownAs(R.string.view_rotate_p90),
        MenuEntry("العرض مستقيمًا (0°)") { editor.rotateViewTo(0f) }.shownAs(R.string.view_straight),
        MenuEntry("تدوير العرض إلى التحديد", editor.selectedIds.isNotEmpty()) { editor.rotateViewToSelection() }.shownAs(R.string.view_rotate_to_selection),
        MenuEntry(if (editor.twoFingerRotate) "✓ تدوير بإصبعين" else "تدوير بإصبعين") { editor.toggleTwoFingerRotate() }.shownAs(R.string.view_two_finger),
        MenuEntry(if (editor.guidesOn) "✓ أدلة المحاذاة" else "أدلة المحاذاة") { editor.toggleGuides() }.shownAs(R.string.view_align_guides),
        MenuEntry(if (editor.spacingOn) "✓ أدلة المسافات" else "أدلة المسافات") { editor.toggleSpacing() }.shownAs(R.string.view_spacing_guides),
        MenuEntry(if (editor.smartSnapOn) "✓ التقاط ذكي" else "التقاط ذكي") { editor.toggleSmartSnap() }.shownAs(R.string.view_smart_snap),
        MenuEntry(if (editor.guideGridOn) "✓ شبكة الإنشاء" else "شبكة الإنشاء") { editor.toggleGuideGrid() }.shownAs(R.string.view_guide_grid),
    )
    if (editor.guideGridOn) {
        view.add(MenuEntry("مسافة الشبكة: ${fmt(editor.guideStep)}") { open("guideGrid") }.shownAs(R.string.view_grid_step, fmt(editor.guideStep)))
    }
    view.add(MenuEntry(editor.golden.label) { editor.cycleGolden() })
    view.add(MenuEntry("شبكة الشعار…") { open("logoGrid") }.withIcon(LucideR.drawable.lucide_ic_grid_3x3).shownAs(R.string.view_logo_grid))
    view.add(MenuEntry(if (editor.rulersOn) "✓ المساطر والأدلة" else "المساطر والأدلة") { editor.toggleRulers() }.shownAs(R.string.view_rulers))
    if (editor.rulersOn) {
        view.add(MenuEntry(if (editor.guidesLocked) "✓ قفل الأدلة" else "قفل الأدلة") { editor.toggleGuidesLock() }.shownAs(R.string.view_lock_guides))
        view.add(MenuEntry("مسح الأدلة (${editor.rulerGuides.size})", editor.rulerGuides.isNotEmpty()) { open("confirmClearGuides") }.shownAs(R.string.view_clear_guides, editor.rulerGuides.size))
    }
    val many = editor.boards.size > 1
    val cur = editor.boards.getOrNull(editor.activeBoard)
    view.add(MenuEntry("اللوحة: ${cur?.name.orEmpty()} (${editor.activeBoard + 1}/${editor.boards.size})", false) {}.shownAs(R.string.view_board_status, cur?.name.orEmpty(), editor.activeBoard + 1, editor.boards.size))
    view.add(MenuEntry("لوحة جديدة") { open("newBoard") }.shownAs(R.string.projects_new_board))
    view.add(MenuEntry("اللوحة التالية", many) { editor.stepBoard(1) }.shownAs(R.string.view_board_next))
    view.add(MenuEntry("اللوحة السابقة", many) { editor.stepBoard(-1) }.shownAs(R.string.view_board_prev))
    view.add(MenuEntry("كل اللوحات", many) { editor.fitAll() }.shownAs(R.string.view_boards_all))
    view.add(MenuEntry("تسمية اللوحة") { open("renameBoard") }.shownAs(R.string.view_board_rename))
    view.add(MenuEntry("حذف اللوحة", many) { open("confirmDeleteBoard") }.shownAs(R.string.view_board_delete))
    return view
}

/** Which parts of the screen show: the tool column, the side sliders, the layers panel and the rulers. */
fun windowEntries(editor: Editor, context: Context, open: (String) -> Unit): List<MenuEntry> = listOf(
    MenuEntry(if (UiPrefs.railOn) "✓ الأدوات" else "الأدوات") { UiPrefs.toggleRail(context) }.shownAs(R.string.window_tools),
    MenuEntry(if (UiPrefs.slidersOn) "✓ المنزلقان" else "المنزلقان") { UiPrefs.toggleSliders(context) }.shownAs(R.string.window_sliders),
    MenuEntry(if (UiPrefs.loupeOn) "✓ المكبّر" else "المكبّر") { UiPrefs.toggleLoupe(context) }.shownAs(R.string.window_loupe),
    MenuEntry(if (editor.rulersOn) "✓ المساطر والأدلة" else "المساطر والأدلة") { editor.toggleRulers() }.shownAs(R.string.view_rulers),
    MenuEntry("الطبقات") {
        editor.selectTool(Tool.Select)
        open("layers")
    }.withIcon(LucideR.drawable.lucide_ic_layers).shownAs(R.string.window_layers),
    MenuEntry("تخصيص الشريط") { open("railCustom") }.withIcon(LucideR.drawable.lucide_ic_settings_2).shownAs(R.string.window_rail_custom),
    MenuEntry("إعادة الواجهة") { UiPrefs.reset(context) }.withIcon(LucideR.drawable.lucide_ic_refresh_cw).shownAs(R.string.window_reset),
)

fun symbolEntries(editor: Editor, open: (String) -> Unit): List<MenuEntry> = listOf(
        MenuEntry("إنشاء رمز من التحديد", editor.selectedIds.isNotEmpty()) { open("symbolNew") }.shownAs(R.string.symbol_new_from_selection),
        MenuEntry("الرموز (${editor.symbols.size})", editor.symbols.isNotEmpty()) { open("symbols") }.shownAs(R.string.symbol_list, editor.symbols.size),
        MenuEntry("تحديث كل النسخ من هذه النسخة", editor.hasSymbolSelected) { editor.updateSymbol() }.shownAs(R.string.symbol_update_all),
        MenuEntry("فك ربط النسخة", editor.hasSymbolSelected) { editor.unlinkSymbol() }.shownAs(R.string.symbol_unlink),
        MenuEntry("رسم بياني") { open("chart") }.withIcon(LucideR.drawable.lucide_ic_chart_column).shownAs(R.string.chart_title),
    )

fun fileEntries(editor: Editor, open: (String) -> Unit, actions: FileActions): List<MenuEntry> {
    val visible = editor.visibleShapes.isNotEmpty()
    val file = mutableListOf(
        MenuEntry("المشاريع", onClick = actions.onProjects).shownAs(R.string.file_projects),
        MenuEntry("حفظ", editor.shapes.isNotEmpty(), actions.onSave).shownAs(R.string.file_save),
        MenuEntry("فتح", onClick = actions.onOpen).shownAs(R.string.file_open),
        MenuEntry("تصدير", visible) { open("export") }.shownAs(R.string.export_title),
        MenuEntry("مشاركة", visible) { open("share") }.shownAs(R.string.projects_share),
        MenuEntry("معاينة", visible) { open("preview") }.shownAs(R.string.file_preview),
        MenuEntry("صورة مرجعية", onClick = actions.onImage).shownAs(R.string.file_reference_image),
        MenuEntry("إضافة صورة وتحويلها", onClick = actions.onPlaceImage).withIcon(LucideR.drawable.lucide_ic_image).shownAs(R.string.file_place_image),
        MenuEntry("صورة مرجعية من PDF", onClick = actions.onPdf).withIcon(LucideR.drawable.lucide_ic_file_input).shownAs(R.string.file_reference_pdf),
        MenuEntry("PDF إلى أشكال (تتبع)", onClick = actions.onPdfShapes).withIcon(LucideR.drawable.lucide_ic_file_input).shownAs(R.string.file_pdf_trace),
        MenuEntry("استيراد SVG", onClick = actions.onSvg).shownAs(R.string.file_import_svg),
        MenuEntry("استيراد SVG من رابط") { open("svgUrl") }.withIcon(LucideR.drawable.lucide_ic_link).shownAs(R.string.file_import_svg_url),
        MenuEntry("فرشاة من ملف (SVG، بروكريت، PNG)", editor.selectedIds.isNotEmpty(), actions.onBrushSvg).withIcon(LucideR.drawable.lucide_ic_brush).shownAs(R.string.file_import_brush),
    )
    if (actions.hasImage) {
        file.add(MenuEntry("ضبط الصورة") { open("image") }.shownAs(R.string.file_image_adjust))
        file.add(MenuEntry("تتبع الصورة (Image Trace)") { open("trace") }.shownAs(R.string.file_image_trace))
        file.add(MenuEntry("إزالة الصورة", onClick = actions.onRemoveImage).shownAs(R.string.file_image_remove))
    }
    return file
}

/** The four tabs of the bottom bar: file, view, layers and colors. */
private val MAIN_TABS = listOf(
    R.string.bars_tab_file to LucideR.drawable.lucide_ic_folder,
    R.string.bars_tab_view to LucideR.drawable.lucide_ic_eye,
    R.string.bars_tab_layers to LucideR.drawable.lucide_ic_layers,
    R.string.bars_tab_colors to LucideR.drawable.lucide_ic_palette,
)

/** The bottom bar that never changes: one row of search, four tabs and the open tab's buttons; every tab keeps its buttons composed so the command search finds them. */
@Composable
fun MainBar(editor: Editor, open: (String) -> Unit, actions: FileActions) {
    var tab by remember { mutableStateOf(0) }
    val context = LocalContext.current
    // One row: search, the four tabs, then the buttons of the open tab (the others stay composed but take no room).
    ActionRow {
        IconTap(iconOf("بحث"), stringResource(R.string.bars_search), onClick = { open("search") }, outlined = true)
        MAIN_TABS.forEachIndexed { i, (nameRes, icon) ->
            IconTap(icon, stringResource(nameRes), onClick = { tab = i }, active = tab == i, outlined = tab != i)
        }
        Row(Modifier.dockKept(tab == 0), horizontalArrangement = Arrangement.spacedBy(Dimens.pad4)) {
            MenuButton("ملف", true, fileEntries(editor, open, actions), R.string.bars_tab_file)
            MenuButton("رمز", true, symbolEntries(editor, open), R.string.bars_symbol)
        }
        Row(Modifier.dockKept(tab == 1), horizontalArrangement = Arrangement.spacedBy(Dimens.pad4)) {
            MenuButton("عرض", true, viewEntries(editor, open), R.string.bars_tab_view)
            MenuButton("نافذة", true, windowEntries(editor, context, open), R.string.bars_window)
        }
        Row(Modifier.dockKept(tab == 2)) {
            ActionButtonRes("طبقات", R.string.bars_tab_layers, true) {
                editor.selectTool(Tool.Select)
                open("layers")
            }
        }
        Row(Modifier.dockKept(tab == 3)) {
            ActionButtonRes("إعادة تلوين", R.string.bars_recolor, editor.shapes.isNotEmpty()) { open("recolor") }
        }
    }
}
