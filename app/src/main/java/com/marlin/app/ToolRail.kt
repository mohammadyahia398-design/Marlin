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
    Edit(LucideR.drawable.lucide_ic_spline),
    Warp(LucideR.drawable.lucide_ic_waves),
    Text(LucideR.drawable.lucide_ic_type),
}

private class RailTool(val tool: Tool, val label: String, val active: () -> Boolean = { true }, val pick: () -> Unit)

/** Two floating columns on the left of the canvas: tools and quick actions; a group opens a menu and then shows the tool in use. */
@Composable
fun ToolRail(editor: Editor, modifier: Modifier = Modifier, open: (String) -> Unit) {
    fun plain(t: Tool, label: String) = RailTool(t, label) { editor.selectTool(t) }
    val hasSel = editor.selectedIds.isNotEmpty()
    var all by remember { mutableStateOf(false) }
    OnDark {
        Row(
            modifier.padding(start = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.Top,
        ) {
        Column(
            Modifier.width(railWidth()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
        AddButton(open)
        Column(
            Modifier
                // Gives up height first, so the color circles under it stay on screen.
                .weight(1f, fill = false)
                .fillMaxWidth()
                .glass(RoundedCornerShape(24.dp))
                .verticalScroll(rememberScrollState())
                .padding(vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            RailButton(RailIcon.Select.res, "تحديد", editor.tool == Tool.Select) { editor.selectTool(Tool.Select) }
            Searchable("", listOf(MenuEntry("نقاط") { editor.selectTool(Tool.Point) }))
            RailButton(LucideR.drawable.lucide_ic_waypoints, "نقاط", editor.tool == Tool.Point) { editor.selectTool(Tool.Point) }
            RailButton(iconOf("قلم") ?: RailIcon.Draw.res, "قلم", editor.tool == Tool.Pen && !editor.curvature) { editor.usePen(false) }
            RailButton(iconOf("قلم حر") ?: RailIcon.Draw.res, "قلم حر", editor.tool == Tool.Pencil && editor.brush.mode == BrushMode.Pencil) { editor.useBrush(BrushMode.Pencil) }
            RailButton(iconOf("دائرة") ?: RailIcon.Shapes.res, "دائرة", editor.tool == Tool.Circle) { editor.selectTool(Tool.Circle) }
            RailButton(iconOf("مربع") ?: RailIcon.Shapes.res, "مربع", editor.tool == Tool.Square) { editor.selectTool(Tool.Square) }
            Searchable("", listOf(MenuEntry("نص") { open("text") }))
            RailButton(RailIcon.Text.res, "نص", false) { open("text") }
            // The groups stay composed (so the command search finds their tools) but take no room until opened.
            RailButton(LucideR.drawable.lucide_ic_layout_grid, "كل الأدوات", all) { all = !all }
            Column(
                Modifier.railKept(all),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
            RailGroup(
                editor, RailIcon.Shapes, "أشكال",
                listOf(plain(Tool.Circle, "دائرة"), plain(Tool.Square, "مربع"), plain(Tool.Line, "خط")),
                listOf(
                    MenuEntry("مستطيل") { open("rect") },
                    MenuEntry("قطع ناقص") { open("ellipse") },
                    MenuEntry("قوس / قطاع") { open("arc") },
                    MenuEntry("حلزون") { open("spiral") },
                    MenuEntry("مضلع") { open("polygon") },
                    MenuEntry("نجمة") { open("star") },
                ),
                sections = listOf(
                    "أساسية" to listOf("دائرة", "مربع", "خط", "مستطيل", "قطع ناقص"),
                    "متقدمة" to listOf("مضلع", "نجمة", "قوس / قطاع", "حلزون"),
                ),
            )
            RailGroup(editor, RailIcon.Draw, "رسم", listOf(RailTool(Tool.Pen, "قلم", { !editor.curvature }) { editor.usePen(false) }, RailTool(Tool.Pen, "انحناء", { editor.curvature }) { editor.usePen(true) }, RailTool(Tool.Pencil, "قلم حر", { editor.brush.mode == BrushMode.Pencil }) { editor.useBrush(BrushMode.Pencil) }, plain(Tool.Board, "بورد")), sections = listOf(
                "مسارات" to listOf("قلم", "انحناء"),
                "رسم حر" to listOf("قلم حر"),
                "شبكة النقاط" to listOf("بورد"),
            ))
            RailGroup(
                editor, RailIcon.Edit, "تعديل",
                listOf(
                    RailTool(Tool.Corner, "زوايا") { editor.useCornerTool() },
                    plain(Tool.Knife, "سكين"),
                    RailTool(Tool.Pencil, "مقص", { editor.brush.mode == BrushMode.Scissors }) { editor.useBrush(BrushMode.Scissors) },
                    RailTool(Tool.Pencil, "ممحاة", { editor.brush.mode == BrushMode.Eraser }) { editor.useBrush(BrushMode.Eraser) },
                    RailTool(Tool.Pencil, "ممحاة المسار", { editor.brush.mode == BrushMode.PathEraser }) { editor.useBrush(BrushMode.PathEraser) },
                    RailTool(Tool.Pencil, "فرشاة الكتلة", { editor.brush.mode == BrushMode.Blob }) { editor.useBrush(BrushMode.Blob) },
                    RailTool(Tool.Builder, "بنّاء") { editor.useBuilder() },
                    RailTool(Tool.Squares, "مربعات") { editor.useSquares() },
                    plain(Tool.Measure, "قياس المسافة"),
                ),
                sections = listOf(
                    "قص" to listOf("سكين", "مقص"),
                    "مسح" to listOf("ممحاة", "ممحاة المسار"),
                    "بناء" to listOf("بنّاء", "مربعات", "فرشاة الكتلة"),
                    "أخرى" to listOf("زوايا", "قياس المسافة"),
                ),
            )
            RailGroup(
                editor, RailIcon.Warp, "تشويه",
                listOf(
                    RailTool(Tool.Pencil, "تقشير", { editor.brush.mode == BrushMode.Scallop }) { editor.useBrush(BrushMode.Scallop) },
                    RailTool(Tool.Pencil, "تبلور", { editor.brush.mode == BrushMode.Crystallize }) { editor.useBrush(BrushMode.Crystallize) },
                    RailTool(Tool.Pencil, "تجعيد", { editor.brush.mode == BrushMode.Wrinkle }) { editor.useBrush(BrushMode.Wrinkle) },
                    RailTool(Tool.Pencil, "دفع", { editor.brush.mode == BrushMode.Warp }) { editor.useBrush(BrushMode.Warp) },
                    RailTool(Tool.Pencil, "دوّامة", { editor.brush.mode == BrushMode.Twirl }) { editor.useBrush(BrushMode.Twirl) },
                    RailTool(Tool.Pencil, "تقعير", { editor.brush.mode == BrushMode.Pucker }) { editor.useBrush(BrushMode.Pucker) },
                    RailTool(Tool.Pencil, "انتفاخ", { editor.brush.mode == BrushMode.Bloat }) { editor.useBrush(BrushMode.Bloat) },
                ),
                sections = listOf(
                    "تشكيل الحدّ" to listOf("تقشير", "تبلور", "تجعيد"),
                    "تحريك" to listOf("دفع", "دوّامة"),
                    "نفخ وتقعير" to listOf("تقعير", "انتفاخ"),
                ),
            )
            }
        }
        PaintDots(editor, open)
        }
        // The second column starts level with the tools, below the «+»; it shows only when it has work.
        if (hasSel || editor.canPaste) {
            ActionColumn(editor, hasSel)
        }
        }
    }
}

/** The width of a tool column: a button plus the glass padding. */
@Composable
private fun railWidth() = 40.dp

@Composable
private fun ActionColumn(editor: Editor, hasSel: Boolean) {
    var moveOpen by remember { mutableStateOf(false) }
    val turning = editor.spin == SpinMode.Rotate
    val scaling = editor.spin == SpinMode.Scale
    // Turn, scale, flip and scissors share one button, so the column stays short.
    val moves = listOf(
        MenuEntry(if (turning) "✓ تدوير حر" else "تدوير حر", hasSel) { editor.toggleSpin(SpinMode.Rotate) },
        MenuEntry("تدوير 90", hasSel) { editor.rotateSelected(90f) },
        MenuEntry(if (scaling) "✓ قياس" else "قياس", hasSel) { editor.toggleSpin(SpinMode.Scale) },
        MenuEntry("قلب أفقي", hasSel) { editor.flipSelected(true) },
        MenuEntry("قلب عمودي", hasSel) { editor.flipSelected(false) },
        MenuEntry("مقص") { editor.useBrush(BrushMode.Scissors) },
    )
    Searchable("", moves)
    Column(
        Modifier
            .padding(top = if (LocalCompact.current) 46.dp else 50.dp)
            .width(40.dp)
            .glass(RoundedCornerShape(20.dp))
            .verticalScroll(rememberScrollState())
            .padding(vertical = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        RailAction(LucideR.drawable.lucide_ic_file_input, "لصق", editor.canPaste) { editor.pasteClip() }
        RailAction(LucideR.drawable.lucide_ic_copy, "نسخ", hasSel) { editor.copySelected() }
        RailAction(LucideR.drawable.lucide_ic_copy_check, "تكرار", hasSel) { editor.duplicateSelected() }
        Box {
            IconTap(
                LucideR.drawable.lucide_ic_refresh_cw, "تحويل", onClick = { moveOpen = true },
                modifier = Modifier.fillMaxWidth(), active = turning || scaling, more = true,
            )
            MenuItems(moveOpen, moves, beside = true) { moveOpen = false }
        }
    }
}

/** The fill and border colors of the first selected shape; a slash means it has none. */
@Composable
private fun PaintDots(editor: Editor, open: (String) -> Unit) {
    val first = editor.selectedShapes.firstOrNull()
    val ap = first?.appearance
    val fill: Long? = when {
        first == null -> null
        ap != null -> ap.fills.firstOrNull()?.color
        first.style == PaintStyle.Fill -> first.color
        else -> null
    }
    val border: Long? = when {
        first == null -> null
        ap != null -> ap.borders.firstOrNull()?.color
        first.style != PaintStyle.Fill -> first.color
        else -> null
    }
    Column(
        Modifier.fillMaxWidth().glass(RoundedCornerShape(24.dp)).padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        PaintDot(fill, false, first != null) { open("color") }
        PaintDot(border, true, first != null) { open("appearance") }
    }
}

@Composable
private fun PaintDot(color: Long?, ring: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(40.dp).clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(22.dp)) {
            val r = size.minDimension / 2f
            val edge = Color(0x99FFFFFF)
            if (color == null) {
                drawCircle(edge, r, style = Stroke(1.5.dp.toPx()))
                drawLine(Color(0xFFD9534F), Offset(size.width * 0.2f, size.height * 0.8f), Offset(size.width * 0.8f, size.height * 0.2f), 2.dp.toPx())
            } else if (ring) {
                val w = 5.dp.toPx()
                drawCircle(Color(color), r - w / 2f, style = Stroke(w))
                drawCircle(edge, r, style = Stroke(1.dp.toPx()))
            } else {
                drawCircle(Color(color), r)
                drawCircle(edge, r, style = Stroke(1.dp.toPx()))
            }
        }
    }
}

@Composable
private fun RailAction(icon: Int, label: String, enabled: Boolean, onClick: () -> Unit) {
    IconTap(icon, label, onClick = onClick, modifier = Modifier.fillMaxWidth(), enabled = enabled)
}

@Composable
private fun RailGroup(
    editor: Editor,
    icon: RailIcon,
    name: String,
    tools: List<RailTool>,
    extra: List<MenuEntry> = emptyList(),
    /** Titles with the labels under them; when given, the menu is a side panel of folding sections. */
    sections: List<Pair<String, List<String>>> = emptyList(),
) {
    var expanded by remember { mutableStateOf(false) }
    val current = tools.firstOrNull { it.tool == editor.tool && it.active() }
    val entries = tools.map {
        MenuEntry(if (it.tool == editor.tool && it.active()) "✓ ${it.label}" else it.label, onClick = it.pick)
    }
    Searchable(name, entries + extra)
    Box {
        // The group wears the icon of the tool in use.
        val shown = current?.let { iconOf(it.label) } ?: icon.res
        RailButton(shown, current?.label ?: name, current != null, more = true) { expanded = true }
        if (sections.isEmpty()) {
            MenuItems(expanded, entries + extra, beside = true) { expanded = false }
        } else {
            SectionMenu(expanded, name, sections, entries + extra) { expanded = false }
        }
    }
}

@Composable
private fun RailButton(icon: Int, label: String, selected: Boolean, more: Boolean = false, onClick: () -> Unit) {
    IconTap(icon, label, onClick = onClick, modifier = Modifier.fillMaxWidth(), active = selected, more = more, iconSize = 17.dp)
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
