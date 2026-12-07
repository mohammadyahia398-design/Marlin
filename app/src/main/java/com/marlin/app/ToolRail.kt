package com.marlin.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextAlign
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
    Column(
        Modifier
            .width(64.dp)
            .fillMaxHeight()
            .background(Color(0xFFF3F4F6))
            .verticalScroll(rememberScrollState())
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Image(
            painterResource(R.drawable.logo),
            contentDescription = null,
            modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)),
        )
        Text("Marlin", fontSize = 11.sp)
        RailButton(RailIcon.Select, "تحديد", editor.tool == Tool.Select) { editor.selectTool(Tool.Select) }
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
        RailButton(RailIcon.Text, "نص", false) { open("text") }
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
    Box {
        RailButton(icon, current?.label ?: name, current != null) { expanded = true }
        val entries = tools.map {
            MenuEntry(if (it.tool == editor.tool && it.active()) "✓ ${it.label}" else it.label, onClick = it.pick)
        }
        MenuItems(expanded, entries + extra) { expanded = false }
    }
}

@Composable
private fun RailButton(icon: RailIcon, label: String, selected: Boolean, onClick: () -> Unit) {
    val back = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
    val ink = if (selected) MaterialTheme.colorScheme.onPrimary else Color(0xFF1F2937)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(back)
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(painterResource(icon.res), contentDescription = null, tint = ink, modifier = Modifier.size(24.dp))
        Text(label, color = ink, fontSize = 11.sp, maxLines = 1, textAlign = TextAlign.Center)
    }
}
