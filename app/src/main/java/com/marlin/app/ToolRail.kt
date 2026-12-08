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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.R as LucideR

private enum class RailIcon(val res: Int) {
    Select(LucideR.drawable.lucide_ic_mouse_pointer_2),
    Shapes(LucideR.drawable.lucide_ic_shapes),
    Draw(LucideR.drawable.lucide_ic_pen_tool),
    Edit(LucideR.drawable.lucide_ic_spline),
    Build(LucideR.drawable.lucide_ic_combine),
    Text(LucideR.drawable.lucide_ic_type),
}

private class RailTool(val tool: Tool, val label: String, val active: () -> Boolean = { true }, val pick: () -> Unit)

/** Two floating columns on the left of the canvas: tools and quick actions; a group opens a menu and then shows the tool in use. */
@Composable
fun ToolRail(editor: Editor, modifier: Modifier = Modifier, open: (String) -> Unit) {
    fun plain(t: Tool, label: String) = RailTool(t, label) { editor.selectTool(t) }
    val hasSel = editor.selectedIds.isNotEmpty()
    Row(
        modifier.padding(start = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.Top,
    ) {
    Column(
        Modifier.width(48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
    AddButton(open)
    Column(
        Modifier
            // Gives up height first, so the color circles under it stay on screen.
            .weight(1f, fill = false)
            .fillMaxWidth()
            .glass(RoundedCornerShape(24.dp))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 2.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        RailButton(RailIcon.Select.res, "تحديد", editor.tool == Tool.Select) { editor.selectTool(Tool.Select) }
        Searchable("", listOf(MenuEntry("نقاط") { editor.selectTool(Tool.Point) }))
        RailButton(LucideR.drawable.lucide_ic_waypoints, "نقاط", editor.tool == Tool.Point) { editor.selectTool(Tool.Point) }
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
        )
        RailGroup(editor, RailIcon.Draw, "رسم", listOf(RailTool(Tool.Pen, "قلم", { !editor.curvature }) { editor.usePen(false) }, RailTool(Tool.Pen, "انحناء", { editor.curvature }) { editor.usePen(true) }, RailTool(Tool.Pencil, "قلم حر", { editor.brush.mode == BrushMode.Pencil }) { editor.useBrush(BrushMode.Pencil) }, plain(Tool.Board, "بورد")))
        RailGroup(
            editor, RailIcon.Edit, "تعديل",
            listOf(
                RailTool(Tool.Corner, "زوايا") { editor.useCornerTool() },
                plain(Tool.Knife, "سكين"),
                RailTool(Tool.Pencil, "مقص", { editor.brush.mode == BrushMode.Scissors }) { editor.useBrush(BrushMode.Scissors) },
                RailTool(Tool.Pencil, "ممحاة", { editor.brush.mode == BrushMode.Eraser }) { editor.useBrush(BrushMode.Eraser) },
                RailTool(Tool.Pencil, "ممحاة المسار", { editor.brush.mode == BrushMode.PathEraser }) { editor.useBrush(BrushMode.PathEraser) },
                RailTool(Tool.Pencil, "فرشاة الكتلة", { editor.brush.mode == BrushMode.Blob }) { editor.useBrush(BrushMode.Blob) },
                RailTool(Tool.Pencil, "تقشير", { editor.brush.mode == BrushMode.Scallop }) { editor.useBrush(BrushMode.Scallop) },
                RailTool(Tool.Pencil, "تبلور", { editor.brush.mode == BrushMode.Crystallize }) { editor.useBrush(BrushMode.Crystallize) },
                RailTool(Tool.Pencil, "تجعيد", { editor.brush.mode == BrushMode.Wrinkle }) { editor.useBrush(BrushMode.Wrinkle) },
                RailTool(Tool.Pencil, "دفع", { editor.brush.mode == BrushMode.Warp }) { editor.useBrush(BrushMode.Warp) },
                RailTool(Tool.Pencil, "دوّامة", { editor.brush.mode == BrushMode.Twirl }) { editor.useBrush(BrushMode.Twirl) },
                RailTool(Tool.Pencil, "تقعير", { editor.brush.mode == BrushMode.Pucker }) { editor.useBrush(BrushMode.Pucker) },
                RailTool(Tool.Pencil, "انتفاخ", { editor.brush.mode == BrushMode.Bloat }) { editor.useBrush(BrushMode.Bloat) },
            ),
        )
        RailGroup(
            editor, RailIcon.Build, "بناء",
            listOf(
                RailTool(Tool.Builder, "بنّاء") { editor.useBuilder() },
                RailTool(Tool.Squares, "مربعات") { editor.useSquares() },
            ),
        )
        Searchable("", listOf(MenuEntry("نص") { open("text") }))
        RailButton(RailIcon.Text.res, "نص", false) { open("text") }
    }
    PaintDots(editor, open)
    }
    // The second column starts level with the tools, below the «+»; it shows only when it has work.
    if (hasSel || editor.canPaste) {
        ActionColumn(editor, hasSel)
    }
    }
}

@Composable
private fun ActionColumn(editor: Editor, hasSel: Boolean) {
    var turnOpen by remember { mutableStateOf(false) }
    var flipOpen by remember { mutableStateOf(false) }
    val turning = editor.spin == SpinMode.Rotate
    val turns = listOf(
        MenuEntry(if (turning) "✓ تدوير حر" else "تدوير حر", hasSel) { editor.toggleSpin(SpinMode.Rotate) },
        MenuEntry("تدوير 90", hasSel) { editor.rotateSelected(90f) },
    )
    val flips = listOf(
        MenuEntry("قلب أفقي", hasSel) { editor.flipSelected(true) },
        MenuEntry("قلب عمودي", hasSel) { editor.flipSelected(false) },
    )
    Searchable("", turns + flips)
    Column(
        Modifier
            .padding(top = if (LocalCompact.current) 48.dp else 54.dp)
            .width(48.dp)
            .glass(RoundedCornerShape(24.dp))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 2.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        RailAction(LucideR.drawable.lucide_ic_file_input, "لصق", editor.canPaste) { editor.pasteClip() }
        RailAction(LucideR.drawable.lucide_ic_copy, "نسخ", hasSel) { editor.copySelected() }
        RailAction(LucideR.drawable.lucide_ic_copy_check, "تكرار", hasSel) { editor.duplicateSelected() }
        RailButton(LucideR.drawable.lucide_ic_scissors, "مقص", editor.tool == Tool.Pencil && editor.brush.mode == BrushMode.Scissors) { editor.useBrush(BrushMode.Scissors) }
        Box {
            IconTap(
                LucideR.drawable.lucide_ic_refresh_cw, "تدوير", onClick = { turnOpen = true },
                modifier = Modifier.fillMaxWidth(), enabled = hasSel, active = turning, more = true,
            )
            MenuItems(turnOpen, turns, beside = true) { turnOpen = false }
        }
        RailButton(LucideR.drawable.lucide_ic_scaling, "قياس", editor.spin == SpinMode.Scale) { editor.toggleSpin(SpinMode.Scale) }
        Box {
            IconTap(
                LucideR.drawable.lucide_ic_flip_horizontal_2, "قلب", onClick = { flipOpen = true },
                modifier = Modifier.fillMaxWidth(), enabled = hasSel, more = true,
            )
            MenuItems(flipOpen, flips, beside = true) { flipOpen = false }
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
        Modifier.size(if (LocalCompact.current) 32.dp else 40.dp).clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(26.dp)) {
            val r = size.minDimension / 2f
            val edge = Color(0x55000000)
            if (color == null) {
                drawCircle(edge, r, style = Stroke(1.5.dp.toPx()))
                drawLine(Color(0xFFD9534F), Offset(size.width * 0.2f, size.height * 0.8f), Offset(size.width * 0.8f, size.height * 0.2f), 2.dp.toPx())
            } else if (ring) {
                val w = 6.dp.toPx()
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
        MenuItems(expanded, entries + extra, beside = true) { expanded = false }
    }
}

@Composable
private fun RailButton(icon: Int, label: String, selected: Boolean, more: Boolean = false, onClick: () -> Unit) {
    IconTap(icon, label, onClick = onClick, modifier = Modifier.fillMaxWidth(), active = selected, more = more)
}
