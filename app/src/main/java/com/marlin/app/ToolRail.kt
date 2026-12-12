package com.marlin.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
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

private class RailTool(val tool: Tool, val label: String, val active: () -> Boolean = { true }, val pick: () -> Unit)

/**
 * One floating column on the left of the canvas: six tool groups. A tap on a group
 * brings back its last tool; a second tap on the group in use, or a long press, opens all its tools.
 */
@Composable
fun ToolRail(editor: Editor, modifier: Modifier = Modifier, open: (String) -> Unit) {
    fun plain(t: Tool, label: String) = RailTool(t, label) { editor.selectTool(t) }
    fun brush(label: String, mode: BrushMode) = RailTool(Tool.Pencil, label, { editor.brush.mode == mode }) { editor.useBrush(mode) }
    OnDark {
        Row(
            modifier.padding(start = Dimens.pad4),
            horizontalArrangement = Arrangement.spacedBy(Dimens.pad4),
            verticalAlignment = Alignment.Top,
        ) {
        Column(
            Modifier.width(railWidth()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Dimens.pad4),
        ) {
        AddButton(open)
        Column(
            Modifier
                // Gives up height first, so the color circles under it stay on screen.
                .weight(1f, fill = false)
                .fillMaxWidth()
                .glass(RoundedCornerShape(Dimens.pad16))
                .verticalScroll(rememberScrollState())
                .padding(vertical = Dimens.pad4),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Dimens.pad4),
        ) {
            RailGroup(
                editor, RailIcon.Select, "تحديد",
                listOf(plain(Tool.Select, "تحديد"), plain(Tool.Point, "نقاط")),
            )
            // A group hidden from «تخصيص الشريط» stays composed, so the command search still finds its tools.
            RailGroup(
                editor, RailIcon.Shapes, "أشكال",
                listOf(
                    plain(Tool.Circle, "دائرة"),
                    plain(Tool.Square, "مربع"),
                    plain(Tool.Line, "خط"),
                    RailTool(Tool.Corner, "زوايا") { editor.useCornerTool() },
                    RailTool(Tool.Squares, "مربعات") { editor.useSquares() },
                ),
                listOf(
                    MenuEntry("نص") { open("text") },
                    MenuEntry("مستطيل") { open("rect") },
                    MenuEntry("قطع ناقص") { open("ellipse") },
                    MenuEntry("قوس / قطاع") { open("arc") },
                    MenuEntry("حلزون") { open("spiral") },
                    MenuEntry("مضلع") { open("polygon") },
                    MenuEntry("نجمة") { open("star") },
                    MenuEntry("ترس") { open("gear") },
                    MenuEntry("هلال") { open("crescent") },
                    MenuEntry("سكويركل") { open("squircle") },
                    MenuEntry("وردة") { open("flower") },
                    MenuEntry("سهم") { open("arrow") },
                    MenuEntry("صليب") { open("plus") },
                ),
                sections = listOf(
                    "أساسية" to listOf("دائرة", "مربع", "خط", "مستطيل", "قطع ناقص", "نص"),
                    "متقدمة" to listOf("مضلع", "نجمة", "قوس / قطاع", "حلزون", "ترس", "هلال", "سكويركل", "وردة", "سهم", "صليب"),
                    "تعديل" to listOf("زوايا", "مربعات"),
                ),
                shown = "أشكال" !in UiPrefs.hiddenQuick,
            )
            RailGroup(
                editor, RailIcon.Draw, "قلم",
                listOf(
                    RailTool(Tool.Pen, "قلم", { !editor.curvature }) { editor.usePen(false) },
                    RailTool(Tool.Pen, "انحناء", { editor.curvature }) { editor.usePen(true) },
                    brush("قلم حر", BrushMode.Pencil),
                    plain(Tool.Knife, "سكين"),
                    brush("مقص", BrushMode.Scissors),
                    brush("ممحاة", BrushMode.Eraser),
                    brush("ممحاة المسار", BrushMode.PathEraser),
                    brush("فرشاة الكتلة", BrushMode.Blob),
                    brush("تقشير", BrushMode.Scallop),
                    brush("تبلور", BrushMode.Crystallize),
                    brush("تجعيد", BrushMode.Wrinkle),
                    brush("دفع", BrushMode.Warp),
                    brush("دوّامة", BrushMode.Twirl),
                    brush("تقعير", BrushMode.Pucker),
                    brush("انتفاخ", BrushMode.Bloat),
                ),
                sections = listOf(
                    "مسارات" to listOf("قلم", "انحناء"),
                    "رسم حر" to listOf("قلم حر", "فرشاة الكتلة"),
                    "قص" to listOf("سكين", "مقص"),
                    "مسح" to listOf("ممحاة", "ممحاة المسار"),
                    "تشويه" to listOf("تقشير", "تبلور", "تجعيد", "دفع", "دوّامة", "تقعير", "انتفاخ"),
                ),
                shown = "قلم" !in UiPrefs.hiddenQuick,
            )
            RailGroup(
                editor, RailIcon.Build, "بناء",
                listOf(
                    RailTool(Tool.Builder, "بنّاء") { editor.useBuilder() },
                    plain(Tool.LivePaint, "سطل Live Paint"),
                    plain(Tool.Gradient, "تدرج"),
                ),
                listOf(MenuEntry("خيارات البنّاء") { open("builderopts") }.withIcon(LucideR.drawable.lucide_ic_sliders_horizontal)),
                shown = "بناء" !in UiPrefs.hiddenQuick,
                // A second tap on the builder in use opens its options; a long press opens the group.
                secondTap = { open("builderopts") },
            )
            RailGroup(
                editor, RailIcon.Measure, "قياس",
                listOf(plain(Tool.Measure, "قياس المسافة"), plain(Tool.Slice, "شرائح")),
                shown = "قياس" !in UiPrefs.hiddenQuick,
            )
            RailGroup(
                editor, RailIcon.Board, "لوحة",
                listOf(plain(Tool.Board, "بورد")),
                shown = "لوحة" !in UiPrefs.hiddenQuick,
            )
        }
        }
        }
    }
}

/** The width of a tool column: a button plus the glass padding. */
@Composable
private fun railWidth() = Dimens.touch

@Composable
private fun RailGroup(
    editor: Editor,
    icon: RailIcon,
    name: String,
    tools: List<RailTool>,
    extra: List<MenuEntry> = emptyList(),
    /** Titles with the labels under them; when given, the menu shows them as tabs. */
    sections: List<Pair<String, List<String>>> = emptyList(),
    shown: Boolean = true,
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
        MenuEntry(if (it.tool == editor.tool && it.active()) "✓ ${it.label}" else it.label, onClick = it.pick)
    }
    val many = tools.size + extra.size > 1
    Searchable(name, entries + extra)
    Box(Modifier.railKept(shown)) {
        // The group wears the icon of its tool in use, or of the one a tap brings back.
        val shownIcon = iconOf(pick.label) ?: icon.res
        RailButton(
            shownIcon, pick.label, current != null, more = many,
            onLongClick = if (many) ({ expanded = true }) else null,
        ) {
            // A second tap on the group in use opens its tools; the first one only picks.
            if (secondTap != null && current?.tool == Tool.Builder) secondTap() else if (many && current != null) expanded = true else pick.pick()
        }
        PopMenu(expanded, entries + extra, beside = true, sections = sections, menu = name) { expanded = false }
    }
}

@Composable
private fun RailButton(
    icon: Int,
    label: String,
    selected: Boolean,
    more: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    IconTap(
        icon, label, onClick = onClick, modifier = Modifier.fillMaxWidth(), active = selected, more = more,
        onLongClick = onLongClick,
    )
}

/** Keeps its content composed, but when not [shown] it takes no room and is neither drawn nor touchable. */
private fun Modifier.railKept(shown: Boolean): Modifier = layout { measurable, constraints ->
    val p = measurable.measure(constraints)
    if (shown) {
        layout(p.width, p.height) { p.place(0, 0) }
    } else {
        layout(0, 0) {}
    }
}
