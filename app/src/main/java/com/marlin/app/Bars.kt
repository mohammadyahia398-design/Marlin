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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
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

/** A string argument that is itself a string resource: [resText] reads it as that text. */
class StrRes(val id: Int)

/** The string [id] formatted with [args]; an argument of type [StrRes] becomes its text. */
fun resText(r: Resources, id: Int, args: List<Any>): String =
    if (args.isEmpty()) r.getString(id) else r.getString(id, *args.map { if (it is StrRes) r.getString(it.id) else it }.toTypedArray())

class MenuEntry(val label: String, val enabled: Boolean = true, val onClick: () -> Unit) {
    /** A Phosphor drawable shown before the label, or null. */
    var icon: Int? = null

    /** The text shown for this command, a string resource; [label] stays its key (icon, search and menu matching). */
    var res: Int? = null
    var args: List<Any> = emptyList()

    /** Why this command is off (a string resource), read out by screen readers while [enabled] is false. */
    var why: Int? = null

    /** A command that turns something on or off: its row shows a switch, on when the key starts with «✓ ». */
    var toggle: Boolean = false

    /** A title inside a menu (as the current board), not a command: no row, no click, read as a heading. */
    var header: Boolean = false

    /** False for a command another menu already offers to the command search, so the search does not list it twice. */
    var searchable: Boolean = true

    /** Shows the string [id] (with [a]) as this command's name instead of the key. */
    fun shownAs(id: Int, vararg a: Any): MenuEntry {
        res = id
        args = a.toList()
        return this
    }

    /** The name as shown: from `strings.xml` when [res] is set, else the key without its «✓ » mark. */
    fun shownText(r: Resources): String {
        val id = res ?: return label.removePrefix("✓ ")
        return resText(r, id, args)
    }

    fun asToggle(): MenuEntry {
        toggle = true
        return this
    }

    fun asHeader(): MenuEntry {
        header = true
        return this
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

/** The one row of a bar: a glass capsule that hugs its buttons, centered, and scrolls sideways when they do not fit. */
@Composable
internal fun ActionRow(content: @Composable RowScope.() -> Unit) {
    val shape = CircleShape
    OnDark {
        Box(Modifier.fillMaxWidth().padding(Dimens.pad4), contentAlignment = Alignment.Center) {
            ScrollRow(
                Modifier
                    .fillMaxWidth()
                    .glass(shape, tint = Palette.glassSurfaceDeep)
                    .padding(horizontal = Dimens.pad4),
                gap = Dimens.pad8,
                align = Alignment.Center,
            ) { content() }
        }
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
internal fun ActionButton(label: String, enabled: Boolean, onClick: () -> Unit) = ActionButtonCore(label, null, enabled, emptyList(), onClick)

/** As [ActionButton], but the name shown is the string [nameRes] and [label] stays the key. */
@Composable
internal fun ActionButtonRes(label: String, nameRes: Int, enabled: Boolean, args: List<Any> = emptyList(), onClick: () -> Unit) =
    ActionButtonCore(label, nameRes, enabled, args, onClick)

@Composable
private fun ActionButtonCore(label: String, nameRes: Int?, enabled: Boolean, args: List<Any>, onClick: () -> Unit) {
    Searchable("", listOf(MenuEntry(label, enabled, onClick).also { it.res = nameRes; it.args = args }))
    val name = if (nameRes != null) resText(LocalContext.current.resources, nameRes, args) else label.removePrefix("✓ ")
    IconTap(
        iconOf(label),
        name,
        onClick = onClick,
        enabled = enabled,
        active = label.startsWith("✓ "),
        value = if (name.contains(": ")) name.substringAfter(": ") else null,
        // A written button wears no plate; a chosen one shows it by the color of its words.
        outlined = iconOf(label) != null,
        inkOnly = iconOf(label) == null,
        tint = if (label.startsWith("حذف")) Soft.danger else null,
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

/** The «مساعدة» tab, Procreate's Help tab: the guides, then About. */
fun helpEntries(open: (String) -> Unit): List<MenuEntry> = listOf(
    MenuEntry("قسم الدليل", false) {}.shownAs(R.string.help_g_guide).asHeader(),
    MenuEntry("دليل اللمس") { open("help") }.withIcon(R.drawable.ic_marlin_help).shownAs(R.string.help_touch),
    MenuEntry("دليل الأدوات", false) {}.withIcon(R.drawable.ph_ic_swatch_book).shownAs(R.string.help_tools).soon(R.string.help_soon_tools),
    MenuEntry("قسم حول", false) {}.shownAs(R.string.help_g_about).asHeader(),
    MenuEntry("حول Marlin") { open("about") }.withIcon(R.drawable.ph_ic_stamp).shownAs(R.string.help_about),
)

/** A command with no Marlin equivalent yet: shown off, with the reason read out. */
private fun MenuEntry.soon(reason: Int): MenuEntry = also { it.why = reason }

/** The «لوحة» tab, Procreate's Canvas tab: the board, the grid and snapping, then the view; the zoom rows follow it. */
fun canvasEntries(editor: Editor, open: (String) -> Unit): List<MenuEntry> {
    val many = editor.boards.size > 1
    val cur = editor.boards.getOrNull(editor.activeBoard)
    return listOf(
        MenuEntry("قسم اللوحة", false) {}.shownAs(R.string.canvas_g_board).asHeader(),
        MenuEntry("حجم اللوحة…", false) {}.shownAs(R.string.canvas_size).soon(R.string.canvas_soon_size),
        MenuEntry("خلفية اللوحة") { open("canvasColor") }.withIcon(R.drawable.ph_ic_palette).shownAs(R.string.canvas_bg),
        MenuEntry("منطقة الرسم", false) {}.shownAs(R.string.canvas_area).soon(R.string.canvas_soon_area),
        MenuEntry("اللوحة: ${cur?.name.orEmpty()} (${editor.activeBoard + 1}/${editor.boards.size})", false) {}.shownAs(R.string.view_board_status, cur?.name.orEmpty(), editor.activeBoard + 1, editor.boards.size).asHeader(),
        MenuEntry("لوحة جديدة") { open("newBoard") }.shownAs(R.string.projects_new_board),
        MenuEntry("اللوحة التالية", many) { editor.stepBoard(1) }.shownAs(R.string.view_board_next),
        MenuEntry("اللوحة السابقة", many) { editor.stepBoard(-1) }.shownAs(R.string.view_board_prev),
        MenuEntry("كل اللوحات", many) { editor.fitAll() }.shownAs(R.string.view_boards_all),
        MenuEntry("تسمية اللوحة") { open("renameBoard") }.shownAs(R.string.view_board_rename),
        MenuEntry("حذف اللوحة", many) { open("confirmDeleteBoard") }.shownAs(R.string.view_board_delete),
        MenuEntry("قسم الشبكة", false) {}.shownAs(R.string.canvas_g_grid).asHeader(),
        MenuEntry("الدلائل…") { open("guides") }.withIcon(R.drawable.ph_ic_grid_3x3).shownAs(R.string.canvas_grid_guides),
        MenuEntry(if (editor.smartSnapOn) "✓ التقاط ذكي" else "التقاط ذكي") { editor.toggleSmartSnap() }.shownAs(R.string.view_smart_snap).asToggle(),
        MenuEntry("قسم العرض", false) {}.shownAs(R.string.canvas_g_view).asHeader(),
        MenuEntry("ملاءمة") { editor.fit() }.shownAs(R.string.view_fit),
        MenuEntry(if (editor.outlineOn) "✓ عرض الخطوط" else "عرض الخطوط") { editor.toggleOutline() }.shownAs(R.string.view_outline).asToggle(),
        MenuEntry("المرجع…") { open("reference") }.withIcon(R.drawable.ph_ic_image).shownAs(R.string.ref_open),
        MenuEntry("تدوير العرض +15°") { editor.turnViewBy(15f) }.shownAs(R.string.view_rotate_p15),
        MenuEntry("تدوير العرض -15°") { editor.turnViewBy(-15f) }.shownAs(R.string.view_rotate_m15),
        MenuEntry("تدوير العرض +90°") { editor.turnViewBy(90f) }.shownAs(R.string.view_rotate_p90),
        MenuEntry("العرض مستقيمًا (0°)") { editor.rotateViewTo(0f) }.shownAs(R.string.view_straight),
        MenuEntry("تدوير العرض إلى التحديد", editor.selectedIds.isNotEmpty()) { editor.rotateViewToSelection() }.shownAs(R.string.view_rotate_to_selection),
    )
}

/** Which parts of the screen show, and the gesture switch: the preferences' commands (their screen is `SettingsDialog`), kept here for the command search. */
fun windowEntries(editor: Editor, context: Context, open: (String) -> Unit): List<MenuEntry> = listOf(
    MenuEntry(if (UiPrefs.railOn) "✓ الأدوات" else "الأدوات") { UiPrefs.toggleRail(context) }.shownAs(R.string.window_tools).asToggle(),
    MenuEntry(if (UiPrefs.slidersOn) "✓ المنزلقان" else "المنزلقان") { UiPrefs.toggleSliders(context) }.shownAs(R.string.window_sliders).asToggle(),
    MenuEntry(if (UiPrefs.loupeOn) "✓ المكبّر" else "المكبّر") { UiPrefs.toggleLoupe(context) }.shownAs(R.string.window_loupe).asToggle(),
    MenuEntry(if (editor.twoFingerRotate) "✓ تدوير بإصبعين" else "تدوير بإصبعين") { editor.toggleTwoFingerRotate() }.shownAs(R.string.view_two_finger).asToggle(),
    MenuEntry("الطبقات") {
        editor.selectTool(Tool.Select)
        open("layers")
    }.withIcon(R.drawable.ph_ic_layers).shownAs(R.string.window_layers),
    MenuEntry("تخصيص الشريط") { open("railCustom") }.withIcon(R.drawable.ph_ic_settings_2).shownAs(R.string.window_rail_custom),
    MenuEntry("إعادة الواجهة") { UiPrefs.reset(context) }.withIcon(R.drawable.ph_ic_refresh_cw).shownAs(R.string.window_reset),
)

/** The reference picture's commands; their screen is `ReferenceWindow`, and they stay here for the command search. */
fun referenceEntries(open: (String) -> Unit, actions: FileActions): List<MenuEntry> {
    val list = mutableListOf(
        MenuEntry("صورة مرجعية", onClick = actions.onImage).shownAs(R.string.file_reference_image),
        MenuEntry("صورة مرجعية من PDF", onClick = actions.onPdf).withIcon(R.drawable.ph_ic_file_input).shownAs(R.string.file_reference_pdf),
    )
    if (actions.hasImage) {
        list.add(MenuEntry("ضبط الصورة") { open("image") }.shownAs(R.string.file_image_adjust))
        list.add(MenuEntry("إزالة الصورة", onClick = actions.onRemoveImage).shownAs(R.string.file_image_remove))
    }
    return list
}

fun symbolEntries(editor: Editor, open: (String) -> Unit): List<MenuEntry> = listOf(
        MenuEntry("إنشاء رمز من التحديد", editor.selectedIds.isNotEmpty()) { open("symbolNew") }.shownAs(R.string.symbol_new_from_selection),
        MenuEntry("الرموز (${editor.symbols.size})", editor.symbols.isNotEmpty()) { open("symbols") }.shownAs(R.string.symbol_list, editor.symbols.size),
        MenuEntry("تحديث كل النسخ من هذه النسخة", editor.hasSymbolSelected) { editor.updateSymbol() }.shownAs(R.string.symbol_update_all),
        MenuEntry("فك ربط النسخة", editor.hasSymbolSelected) { editor.unlinkSymbol() }.shownAs(R.string.symbol_unlink),
        MenuEntry("رسم بياني") { open("chart") }.withIcon(R.drawable.ph_ic_chart_column).shownAs(R.string.chart_title),
    )

/**
 * The Actions tab «إضافة», in three groups: what comes into the project (image, PDF, SVG, brushes, the image trace), the text and the shapes, and the clipboard.
 * The reference picture's own commands are in `ReferenceWindow`; the shape and text dialogs are the ones the «+» button opens.
 */
fun addEntries(editor: Editor, open: (String) -> Unit, actions: FileActions): List<MenuEntry> {
    val hasSel = editor.selectedIds.isNotEmpty()
    fun title(label: String, id: Int) = MenuEntry(label, false) {}.asHeader().shownAs(id)
    val list = mutableListOf(
        title("إدراج", R.string.add_grp_insert),
        MenuEntry("إضافة صورة وتحويلها", onClick = actions.onPlaceImage).withIcon(R.drawable.ph_ic_image).shownAs(R.string.file_place_image),
        MenuEntry("PDF إلى أشكال (تتبع)", onClick = actions.onPdfShapes).withIcon(R.drawable.ph_ic_file_input).shownAs(R.string.file_pdf_trace),
        MenuEntry("استيراد SVG", onClick = actions.onSvg).shownAs(R.string.file_import_svg),
        MenuEntry("استيراد SVG من رابط") { open("svgUrl") }.withIcon(R.drawable.ph_ic_link).shownAs(R.string.file_import_svg_url),
        MenuEntry("فرشاة من ملف (SVG، بروكريت، PNG)", hasSel, actions.onBrushSvg).withIcon(R.drawable.ph_ic_brush).shownAs(R.string.file_import_brush),
    )
    if (actions.hasImage) {
        list.add(MenuEntry("تتبع الصورة (Image Trace)") { open("trace") }.shownAs(R.string.file_image_trace))
    }
    list.add(title("نص وأشكال", R.string.add_grp_shapes))
    list.add(addTextEntry(open))
    list.addAll(addShapeOnlyEntries(open))
    list.add(title("الحافظة", R.string.add_grp_clip))
    list.addAll(clipEntries(editor))
    return list
}

/** Cut, copy and the two pastes: the «إضافة» tab and the three finger swipe show the same rows. */
fun clipEntries(editor: Editor): List<MenuEntry> {
    val hasSel = editor.selectedIds.isNotEmpty()
    val list = mutableListOf<MenuEntry>()
    list.add(MenuEntry("قص", hasSel) { editor.cutSelected() }.withIcon(R.drawable.ph_ic_scissors).shownAs(R.string.common_cut).also { it.searchable = false; if (!hasSel) it.why = R.string.tools_need_one })
    list.add(MenuEntry("نسخ", hasSel) { editor.copySelected() }.withIcon(R.drawable.ph_ic_copy).shownAs(R.string.common_copy).also { it.searchable = false; if (!hasSel) it.why = R.string.tools_need_one })
    list.add(MenuEntry("لصق", editor.canPaste) { editor.pasteClip() }.withIcon(R.drawable.ph_ic_clipboard_paste).shownAs(R.string.common_paste).also { it.searchable = false })
    list.add(MenuEntry("لصق في المكان", editor.canPaste) { editor.pasteInPlace() }.withIcon(R.drawable.ph_ic_copy_check).shownAs(R.string.common_paste_in_place).also { it.searchable = false })
    return list
}

/** Procreate's three finger swipe down. */
@Composable
fun ClipMenu(editor: Editor) {
    PopMenu(open = editor.clipMenu, entries = clipEntries(editor), onClose = { editor.clipMenu = false })
}

/** The Actions tab «مشاركة»: leave the editor, save, open, export, share, preview. */
fun shareEntries(editor: Editor, open: (String) -> Unit, actions: FileActions): List<MenuEntry> {
    val visible = editor.visibleShapes.isNotEmpty()
    return listOf(
        MenuEntry("قسم مشاركة الصورة", false) {}.shownAs(R.string.share_g_image).asHeader(),
        MenuEntry("مشاركة PDF", visible) { open("shareAs:pdf") }.withIcon(R.drawable.ph_ic_share_2).shownAs(R.string.share_pdf),
        MenuEntry("مشاركة PNG", visible) { open("shareAs:png") }.withIcon(R.drawable.ph_ic_image).shownAs(R.string.share_png),
        MenuEntry("مشاركة SVG", visible) { open("shareAs:svg") }.withIcon(R.drawable.ph_ic_share_2).shownAs(R.string.share_svg),
        MenuEntry("تصدير", visible) { open("export") }.shownAs(R.string.export_title),
        MenuEntry("قسم مشاركة الطبقات", false) {}.shownAs(R.string.share_g_layers).asHeader(),
        MenuEntry("الطبقات (PDF، PNG)", false) {}.withIcon(R.drawable.ph_ic_layers).shownAs(R.string.share_layers).soon(R.string.share_soon_layers),
        MenuEntry("صورة متحركة (GIF، MP4)", false) {}.withIcon(R.drawable.ph_ic_image_off).shownAs(R.string.share_anim).soon(R.string.share_soon_anim),
        MenuEntry("قسم الملف", false) {}.shownAs(R.string.share_g_file).asHeader(),
        MenuEntry("المشاريع", onClick = actions.onProjects).shownAs(R.string.file_projects),
        MenuEntry("حفظ", editor.shapes.isNotEmpty(), actions.onSave).shownAs(R.string.file_save),
        MenuEntry("فتح", onClick = actions.onOpen).shownAs(R.string.file_open),
        MenuEntry("معاينة", visible) { open("preview") }.shownAs(R.string.file_preview),
    )
}
