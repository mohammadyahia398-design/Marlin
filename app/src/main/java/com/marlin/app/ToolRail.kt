package com.marlin.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.R as LucideR

private enum class RailIcon(val res: Int) {
    Select(LucideR.drawable.lucide_ic_mouse_pointer_2),
    Shapes(LucideR.drawable.lucide_ic_shapes),
    Draw(LucideR.drawable.lucide_ic_pen_tool),
    Build(LucideR.drawable.lucide_ic_hammer),
    Measure(LucideR.drawable.lucide_ic_ruler_dimension_line),
    Board(LucideR.drawable.lucide_ic_grip),
}

/** [label] is the key (icon, search, menu matching) and stays Arabic; [nameRes] is the name shown. */
private class RailTool(val tool: Tool, val label: String, val nameRes: Int, val active: () -> Boolean = { true }, val pick: () -> Unit)

/**
 * One floating column on the left of the canvas: six tool groups. A tap on a group
 * brings back its last tool; a second tap on the group in use, or a long press, opens all its tools.
 */
@Composable
fun ToolRail(editor: Editor, modifier: Modifier = Modifier, open: (String) -> Unit) {
    fun plain(t: Tool, label: String, nameRes: Int) = RailTool(t, label, nameRes) { editor.selectTool(t) }
    fun brush(label: String, nameRes: Int, mode: BrushMode) = RailTool(Tool.Pencil, label, nameRes, { editor.brush.mode == mode }) { editor.useBrush(mode) }
    OnDark {
        Row(
            modifier.padding(start = Dimens.edgeTight),
            horizontalArrangement = Arrangement.spacedBy(Dimens.pad4),
            verticalAlignment = Alignment.Top,
        ) {
        Column(
            Modifier.width(railWidth()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Dimens.pad8),
        ) {
        AddButton(open)
        Column(
            Modifier
                // Gives up height first, so the color circles under it stay on screen.
                .weight(1f, fill = false)
                .fillMaxWidth()
                .glassSurface(RoundedCornerShape(50))
                .verticalScroll(rememberScrollState())
                .padding(vertical = Dimens.pad4),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Dimens.pad8),
        ) {
            RailGroup(
                editor, RailIcon.Select, "تحديد", R.string.rail_group_select,
                listOf(plain(Tool.Select, "تحديد", R.string.rail_tool_select), plain(Tool.Point, "نقاط", R.string.rail_tool_points)),
            )
            // A group hidden from «تخصيص الشريط» stays composed, so the command search still finds its tools.
            RailGroup(
                editor, RailIcon.Shapes, "أشكال", R.string.rail_group_shapes,
                listOf(
                    plain(Tool.Circle, "دائرة", R.string.rail_tool_circle),
                    plain(Tool.Square, "مربع", R.string.rail_tool_square),
                    plain(Tool.Line, "خط", R.string.rail_tool_line),
                    RailTool(Tool.Corner, "زوايا", R.string.rail_tool_corners) { editor.useCornerTool() },
                    RailTool(Tool.Squares, "مربعات", R.string.rail_tool_squares) { editor.useSquares() },
                ),
                listOf(
                    MenuEntry("نص") { open("text") }.shownAs(R.string.text_title),
                    MenuEntry("مستطيل") { open("rect") }.shownAs(R.string.shape_rect),
                    MenuEntry("قطع ناقص") { open("ellipse") }.shownAs(R.string.shape_ellipse),
                    MenuEntry("قوس / قطاع") { open("arc") }.shownAs(R.string.shape_arc),
                    MenuEntry("حلزون") { open("spiral") }.shownAs(R.string.shape_spiral),
                    MenuEntry("مضلع") { open("polygon") }.shownAs(R.string.shape_polygon),
                    MenuEntry("نجمة") { open("star") }.shownAs(R.string.shape_star),
                    MenuEntry("ترس") { open("gear") }.shownAs(R.string.shape_gear),
                    MenuEntry("هلال") { open("crescent") }.shownAs(R.string.shape_crescent),
                    MenuEntry("سكويركل") { open("squircle") }.shownAs(R.string.shape_squircle),
                    MenuEntry("وردة") { open("flower") }.shownAs(R.string.shape_flower),
                    MenuEntry("سهم") { open("arrow") }.shownAs(R.string.shape_arrow),
                    MenuEntry("صليب") { open("plus") }.shownAs(R.string.shape_plus),
                ),
                sections = listOf(
                    "أساسية" to listOf("دائرة", "مربع", "خط", "مستطيل", "قطع ناقص", "نص"),
                    "متقدمة" to listOf("مضلع", "نجمة", "قوس / قطاع", "حلزون", "ترس", "هلال", "سكويركل", "وردة", "سهم", "صليب"),
                    "تعديل" to listOf("زوايا", "مربعات"),
                ),
                sectionNames = mapOf("أساسية" to R.string.rail_sec_basic, "متقدمة" to R.string.rail_sec_advanced, "تعديل" to R.string.rail_sec_edit),
                shown = "أشكال" !in UiPrefs.hiddenQuick,
            )
            RailGroup(
                editor, RailIcon.Draw, "قلم", R.string.rail_group_draw,
                listOf(
                    // The column offers what the top bar does not: cutting leads, the pen and brushes stay in the menu.
                    plain(Tool.Knife, "سكين", R.string.rail_tool_knife),
                    brush("مقص", R.string.rail_tool_scissors, BrushMode.Scissors),
                    RailTool(Tool.Pen, "قلم", R.string.rail_tool_pen, { !editor.curvature }) { editor.usePen(false) },
                    RailTool(Tool.Pen, "انحناء", R.string.rail_tool_curve, { editor.curvature }) { editor.usePen(true) },
                    brush("قلم حر", R.string.rail_tool_pencil, BrushMode.Pencil),
                    brush("ممحاة", R.string.rail_tool_eraser, BrushMode.Eraser),
                    brush("ممحاة المسار", R.string.rail_tool_path_eraser, BrushMode.PathEraser),
                    brush("فرشاة الكتلة", R.string.rail_tool_blob, BrushMode.Blob),
                    brush("تقشير", R.string.rail_tool_scallop, BrushMode.Scallop),
                    brush("تبلور", R.string.rail_tool_crystallize, BrushMode.Crystallize),
                    brush("تجعيد", R.string.rail_tool_wrinkle, BrushMode.Wrinkle),
                    brush("دفع", R.string.rail_tool_push, BrushMode.Warp),
                    brush("دوّامة", R.string.rail_tool_twirl, BrushMode.Twirl),
                    brush("تقعير", R.string.rail_tool_pucker, BrushMode.Pucker),
                    brush("انتفاخ", R.string.rail_tool_bloat, BrushMode.Bloat),
                ),
                sections = listOf(
                    "قص" to listOf("سكين", "مقص"),
                    "مسارات" to listOf("قلم", "انحناء"),
                    "رسم حر" to listOf("قلم حر", "فرشاة الكتلة"),
                    "مسح" to listOf("ممحاة", "ممحاة المسار"),
                    "تشويه" to listOf("تقشير", "تبلور", "تجعيد", "دفع", "دوّامة", "تقعير", "انتفاخ"),
                ),
                sectionNames = mapOf(
                    "مسارات" to R.string.rail_sec_paths, "رسم حر" to R.string.rail_sec_free, "قص" to R.string.common_cut,
                    "مسح" to R.string.rail_sec_erase, "تشويه" to R.string.rail_sec_distort,
                ),
                shown = "قلم" !in UiPrefs.hiddenQuick,
                library = true,
            )
            RailGroup(
                editor, RailIcon.Build, "بناء", R.string.rail_group_build,
                listOf(
                    plain(Tool.LivePaint, "سطل Live Paint", R.string.rail_tool_live_paint),
                    plain(Tool.Gradient, "تدرج", R.string.rail_tool_gradient),
                    RailTool(Tool.Builder, "بنّاء", R.string.rail_tool_builder) { editor.useBuilder() },
                ),
                listOf(MenuEntry("خيارات البنّاء") { open("builderopts") }.withIcon(LucideR.drawable.lucide_ic_sliders_horizontal).shownAs(R.string.builder_options_title)),
                shown = "بناء" !in UiPrefs.hiddenQuick,
                // A second tap on the builder in use opens its options; a long press opens the group.
                secondTap = { open("builderopts") },
            )
            RailGroup(
                editor, RailIcon.Measure, "قياس", R.string.rail_group_measure,
                listOf(plain(Tool.Measure, "قياس المسافة", R.string.rail_tool_measure), plain(Tool.Slice, "شرائح", R.string.rail_tool_slice)),
                shown = "قياس" !in UiPrefs.hiddenQuick,
            )
            RailGroup(
                editor, RailIcon.Board, "لوحة", R.string.rail_group_board,
                listOf(plain(Tool.Board, "بورد", R.string.rail_tool_board)),
                shown = "لوحة" !in UiPrefs.hiddenQuick,
            )
        }
        // The eyedropper stands alone under the bar.
        Box(Modifier.glassSurface(CircleShape, Palette.glassSurfaceDeep)) {
            IconTap(
                iconOf("قطارة"), stringResource(R.string.selm_eyedropper), onClick = { editor.toggleEyedropper() },
                modifier = Modifier.size(Dimens.touchBar).frosted(editor.eyedropperOn), active = editor.eyedropperOn, inkOnly = true,
                tint = if (editor.eyedropperOn) Soft.ink else null,
            )
        }
        }
        }
    }
}

/** The width of a tool column: a button plus the glass padding. */
@Composable
private fun railWidth() = Dimens.touchBar

@Composable
private fun RailGroup(
    editor: Editor,
    icon: RailIcon,
    name: String,
    nameRes: Int,
    tools: List<RailTool>,
    extra: List<MenuEntry> = emptyList(),
    /** Titles with the labels under them; when given, the menu shows them as tabs. */
    sections: List<Pair<String, List<String>>> = emptyList(),
    /** The shown name of each section title (the title itself stays the key). */
    sectionNames: Map<String, Int> = emptyMap(),
    shown: Boolean = true,
    /** The menu shows its sections as a library: category icons beside the commands. */
    library: Boolean = false,
    /** What a second tap does while the group's tool in use is the builder; null opens the group's menu. */
    secondTap: (() -> Unit)? = null,
) {
    var expanded by remember { mutableStateOf(false) }
    val current = tools.firstOrNull { it.tool == editor.tool && it.active() }
    // The tool a tap brings back: the one in use, else the last one used from this group.
    var last by remember { mutableStateOf(tools.first().label) }
    LaunchedEffect(current?.label) { current?.let { last = it.label } }
    val pick = current ?: tools.firstOrNull { it.label == last } ?: tools.first()
    val entries = tools.map {
        MenuEntry(if (it.tool == editor.tool && it.active()) "✓ ${it.label}" else it.label, onClick = it.pick).shownAs(it.nameRes)
    }
    val many = tools.size + extra.size > 1
    Searchable(stringResource(nameRes), entries + extra)
    Box(Modifier.railKept(shown)) {
        // The group wears the icon of its tool in use, or of the one a tap brings back.
        val shownIcon = iconOf(pick.label) ?: icon.res
        RailButton(
            shownIcon, stringResource(pick.nameRes), current != null, more = many,
        ) {
            // A second tap on the group in use opens its tools; the first one only picks.
            if (secondTap != null && current?.tool == Tool.Builder) secondTap() else if (many && current != null) expanded = true else pick.pick()
        }
        PopMenu(expanded, entries + extra, beside = true, sections = sections, sectionNames = sectionNames, library = library, menu = name) { expanded = false }
    }
}

@Composable
private fun RailButton(
    icon: Int,
    label: String,
    selected: Boolean,
    more: Boolean = false,
    onClick: () -> Unit,
) {
    IconTap(
        icon, label, onClick = onClick, modifier = Modifier.fillMaxWidth().height(Dimens.touchBar).frosted(selected), active = selected, more = more, inkOnly = true,
        tint = if (selected) Soft.ink else null,
    )
}

/** The frosted white disc of the chosen button; its icon is drawn in ink. */
private fun Modifier.frosted(on: Boolean): Modifier = if (on) background(Palette.frost, CircleShape) else this

/** Keeps its content composed, but when not [shown] it takes no room and is neither drawn nor touchable. */
private fun Modifier.railKept(shown: Boolean): Modifier = layout { measurable, constraints ->
    val p = measurable.measure(constraints)
    if (shown) {
        layout(p.width, p.height) { p.place(0, 0) }
    } else {
        layout(0, 0) {}
    }
}
