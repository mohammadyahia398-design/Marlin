package com.marlin.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.res.painterResource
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

/** Tools down the left side; a group opens a menu and then shows the tool in use. */
@Composable
fun ToolRail(editor: Editor, open: (String) -> Unit) {
    fun plain(t: Tool, label: String) = RailTool(t, label) { editor.selectTool(t) }
    Box(
        Modifier
            .width(68.dp)
            .fillMaxHeight()
            .background(Soft.mist)
            .padding(start = 8.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
    ) {
    Column(
        Modifier
            .fillMaxSize()
            .floating(RoundedCornerShape(26.dp))
            .clip(RoundedCornerShape(26.dp))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Image(
            painterResource(R.drawable.logo),
            contentDescription = null,
            modifier = Modifier.padding(top = 6.dp, bottom = 2.dp).size(30.dp).clip(SquircleShape(4.0)),
        )
        RailButton(RailIcon.Select.res, "تحديد", editor.tool == Tool.Select) { editor.selectTool(Tool.Select) }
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
                plain(Tool.Point, "نقاط"),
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
    }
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
