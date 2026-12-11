package com.marlin.app

import android.content.Context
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.R as LucideR

class MenuEntry(val label: String, val enabled: Boolean = true, val onClick: () -> Unit) {
    /** A Lucide drawable shown before the label, or null. */
    var icon: Int? = null

    fun withIcon(res: Int): MenuEntry {
        icon = res
        return this
    }
}

/** The entries as a grid of icons in a soft panel; an entry without an icon keeps a written row. */
@Composable
fun MenuItems(open: Boolean, entries: List<MenuEntry>, beside: Boolean = false, onClose: () -> Unit) {
    SoftMenu(open, onClose, beside) {
        // Written rows break the grid, the icons between them go four to a line.
        val lines = mutableListOf<MutableList<MenuEntry>>()
        for (e in entries) {
            val last = lines.lastOrNull()
            val joins = (iconOf(e.label) ?: e.icon) != null && last != null && last.size < 4 &&
                (iconOf(last[0].label) ?: last[0].icon) != null
            if (joins) last?.add(e) else lines.add(mutableListOf(e))
        }
        for (line in lines) {
            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.pad4)) {
                for (e in line) {
                    IconTap(
                        iconOf(e.label) ?: e.icon,
                        e.label.removePrefix("✓ "),
                        onClick = {
                            onClose()
                            e.onClick()
                        },
                        enabled = e.enabled,
                        active = e.label.startsWith("✓ "),
                    )
                }
            }
        }
    }
}

@Composable
internal fun MenuButton(label: String, enabled: Boolean, entries: List<MenuEntry>) {
    var open by remember { mutableStateOf(false) }
    Searchable(label, if (enabled) entries else emptyList())
    Box {
        IconTap(iconOf(label), label, onClick = { open = true }, enabled = enabled, outlined = true, more = true)
        MenuItems(open && enabled, entries) { open = false }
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
internal fun ActionButton(label: String, enabled: Boolean, onClick: () -> Unit) {
    Searchable("", listOf(MenuEntry(label, enabled, onClick)))
    IconTap(
        iconOf(label),
        label.removePrefix("✓ "),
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
    val onPdf: () -> Unit,
    val onSvg: () -> Unit,
    val onBrushSvg: () -> Unit,
    val onProjects: () -> Unit,
    val onRemoveImage: () -> Unit,
)

fun viewEntries(editor: Editor, open: (String) -> Unit): List<MenuEntry> {
    val view = mutableListOf(
        MenuEntry("ملاءمة") { editor.fit() },
        MenuEntry(if (editor.outlineOn) "✓ عرض الخطوط" else "عرض الخطوط") { editor.toggleOutline() },
        MenuEntry(if (editor.cornerHandlesShown) "✓ مقابض الزوايا" else "مقابض الزوايا") { editor.toggleCornerHandles() },
        MenuEntry("تدوير العرض +15°") { editor.turnViewBy(15f) },
        MenuEntry("تدوير العرض -15°") { editor.turnViewBy(-15f) },
        MenuEntry("تدوير العرض +90°") { editor.turnViewBy(90f) },
        MenuEntry("العرض مستقيمًا (0°)") { editor.rotateViewTo(0f) },
        MenuEntry("تدوير العرض إلى التحديد", editor.selectedIds.isNotEmpty()) { editor.rotateViewToSelection() },
        MenuEntry(if (editor.twoFingerRotate) "✓ تدوير بإصبعين" else "تدوير بإصبعين") { editor.toggleTwoFingerRotate() },
        MenuEntry(if (editor.guidesOn) "✓ أدلة المحاذاة" else "أدلة المحاذاة") { editor.toggleGuides() },
        MenuEntry(if (editor.spacingOn) "✓ أدلة المسافات" else "أدلة المسافات") { editor.toggleSpacing() },
        MenuEntry(if (editor.smartSnapOn) "✓ التقاط ذكي" else "التقاط ذكي") { editor.toggleSmartSnap() },
        MenuEntry(if (editor.guideGridOn) "✓ شبكة الإنشاء" else "شبكة الإنشاء") { editor.toggleGuideGrid() },
    )
    if (editor.guideGridOn) {
        view.add(MenuEntry("مسافة الشبكة: ${fmt(editor.guideStep)}") { open("guideGrid") })
    }
    view.add(MenuEntry(editor.golden.label) { editor.cycleGolden() })
    view.add(MenuEntry("شبكة الشعار…") { open("logoGrid") }.withIcon(LucideR.drawable.lucide_ic_grid_3x3))
    view.add(MenuEntry(if (editor.rulersOn) "✓ المساطر والأدلة" else "المساطر والأدلة") { editor.toggleRulers() })
    if (editor.rulersOn) {
        view.add(MenuEntry(if (editor.guidesLocked) "✓ قفل الأدلة" else "قفل الأدلة") { editor.toggleGuidesLock() })
        view.add(MenuEntry("مسح الأدلة (${editor.rulerGuides.size})", editor.rulerGuides.isNotEmpty()) { editor.clearRulerGuides() })
    }
    val many = editor.boards.size > 1
    val cur = editor.boards.getOrNull(editor.activeBoard)
    view.add(MenuEntry("اللوحة: ${cur?.name.orEmpty()} (${editor.activeBoard + 1}/${editor.boards.size})", false) {})
    view.add(MenuEntry("لوحة جديدة") { open("newBoard") })
    view.add(MenuEntry("اللوحة التالية", many) { editor.stepBoard(1) })
    view.add(MenuEntry("اللوحة السابقة", many) { editor.stepBoard(-1) })
    view.add(MenuEntry("كل اللوحات", many) { editor.fitAll() })
    view.add(MenuEntry("تسمية اللوحة") { open("renameBoard") })
    view.add(MenuEntry("حذف اللوحة", many) { editor.deleteActiveBoard() })
    return view
}

/** Which parts of the screen show: the tool column, the side sliders, the layers panel and the rulers. */
fun windowEntries(editor: Editor, context: Context, open: (String) -> Unit): List<MenuEntry> = listOf(
    MenuEntry(if (UiPrefs.railOn) "✓ الأدوات" else "الأدوات") { UiPrefs.toggleRail(context) },
    MenuEntry(if (UiPrefs.slidersOn) "✓ المنزلقان" else "المنزلقان") { UiPrefs.toggleSliders(context) },
    MenuEntry(if (UiPrefs.loupeOn) "✓ المكبّر" else "المكبّر") { UiPrefs.toggleLoupe(context) },
    MenuEntry(if (editor.rulersOn) "✓ المساطر والأدلة" else "المساطر والأدلة") { editor.toggleRulers() },
    MenuEntry("الطبقات") {
        editor.selectTool(Tool.Select)
        open("layers")
    }.withIcon(LucideR.drawable.lucide_ic_layers),
    MenuEntry("تخصيص الشريط") { open("railCustom") }.withIcon(LucideR.drawable.lucide_ic_settings_2),
    MenuEntry("إعادة الواجهة") { UiPrefs.reset(context) }.withIcon(LucideR.drawable.lucide_ic_refresh_cw),
)

fun symbolEntries(editor: Editor, open: (String) -> Unit): List<MenuEntry> = listOf(
        MenuEntry("إنشاء رمز من التحديد", editor.selectedIds.isNotEmpty()) { open("symbolNew") },
        MenuEntry("الرموز (${editor.symbols.size})", editor.symbols.isNotEmpty()) { open("symbols") },
        MenuEntry("تحديث كل النسخ من هذه النسخة", editor.hasSymbolSelected) { editor.updateSymbol() },
        MenuEntry("فك ربط النسخة", editor.hasSymbolSelected) { editor.unlinkSymbol() },
        MenuEntry("رسم بياني") { open("chart") }.withIcon(LucideR.drawable.lucide_ic_chart_column),
    )

fun fileEntries(editor: Editor, open: (String) -> Unit, actions: FileActions): List<MenuEntry> {
    val visible = editor.visibleShapes.isNotEmpty()
    val file = mutableListOf(
        MenuEntry("المشاريع", onClick = actions.onProjects),
        MenuEntry("حفظ", editor.shapes.isNotEmpty(), actions.onSave),
        MenuEntry("فتح", onClick = actions.onOpen),
        MenuEntry("تصدير", visible) { open("export") },
        MenuEntry("مشاركة", visible) { open("share") },
        MenuEntry("معاينة", visible) { open("preview") },
        MenuEntry("صورة مرجعية", onClick = actions.onImage),
        MenuEntry("صورة مرجعية من PDF", onClick = actions.onPdf).withIcon(LucideR.drawable.lucide_ic_file_input),
        MenuEntry("استيراد SVG", onClick = actions.onSvg),
        MenuEntry("استيراد SVG من رابط") { open("svgUrl") }.withIcon(LucideR.drawable.lucide_ic_link),
        MenuEntry("فرشاة من ملف SVG", editor.selectedIds.isNotEmpty(), actions.onBrushSvg).withIcon(LucideR.drawable.lucide_ic_brush),
    )
    if (actions.hasImage) {
        file.add(MenuEntry("ضبط الصورة") { open("image") })
        file.add(MenuEntry("تتبع الصورة (Image Trace)") { open("trace") })
        file.add(MenuEntry("إزالة الصورة", onClick = actions.onRemoveImage))
    }
    return file
}

/** The four tabs of the bottom bar: file, view, layers and colors. */
private val MAIN_TABS = listOf(
    "ملف" to LucideR.drawable.lucide_ic_folder,
    "عرض" to LucideR.drawable.lucide_ic_eye,
    "طبقات" to LucideR.drawable.lucide_ic_layers,
    "ألوان" to LucideR.drawable.lucide_ic_palette,
)

/** The bottom bar that never changes: one row of search, four tabs and the open tab's buttons; every tab keeps its buttons composed so the command search finds them. */
@Composable
fun MainBar(editor: Editor, open: (String) -> Unit, actions: FileActions) {
    var tab by remember { mutableStateOf(0) }
    val context = LocalContext.current
    // One row: search, the four tabs, then the buttons of the open tab (the others stay composed but take no room).
    ActionRow {
        IconTap(iconOf("بحث"), "بحث", onClick = { open("search") }, outlined = true)
        MAIN_TABS.forEachIndexed { i, (name, icon) ->
            IconTap(icon, name, onClick = { tab = i }, active = tab == i, outlined = tab != i)
        }
        Row(Modifier.dockKept(tab == 0), horizontalArrangement = Arrangement.spacedBy(Dimens.pad4)) {
            MenuButton("ملف", true, fileEntries(editor, open, actions))
            MenuButton("رمز", true, symbolEntries(editor, open))
        }
        Row(Modifier.dockKept(tab == 1), horizontalArrangement = Arrangement.spacedBy(Dimens.pad4)) {
            MenuButton("عرض", true, viewEntries(editor, open))
            MenuButton("نافذة", true, windowEntries(editor, context, open))
        }
        Row(Modifier.dockKept(tab == 2)) {
            ActionButton("طبقات", true) {
                editor.selectTool(Tool.Select)
                open("layers")
            }
        }
        Row(Modifier.dockKept(tab == 3)) {
            ActionButton("إعادة تلوين", editor.shapes.isNotEmpty()) { open("recolor") }
        }
    }
}
