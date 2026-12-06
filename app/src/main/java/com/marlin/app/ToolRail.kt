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

private enum class RailIcon { Select, Shapes, Draw, Edit, Build, Text }

private class RailTool(val tool: Tool, val label: String, val pick: () -> Unit)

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
                MenuEntry("مضلع") { open("polygon") },
                MenuEntry("نجمة") { open("star") },
            ),
        )
        RailGroup(editor, RailIcon.Draw, "رسم", listOf(plain(Tool.Pen, "قلم"), plain(Tool.Pencil, "قلم حر"), plain(Tool.Board, "بورد")))
        RailGroup(
            editor, RailIcon.Edit, "تعديل",
            listOf(
                plain(Tool.Point, "نقاط"),
                RailTool(Tool.Corner, "زوايا") { editor.useCornerTool() },
                plain(Tool.Knife, "سكين"),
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
    val current = tools.firstOrNull { it.tool == editor.tool }
    Box {
        RailButton(icon, current?.label ?: name, current != null) { expanded = true }
        val entries = tools.map {
            MenuEntry(if (it.tool == editor.tool) "✓ ${it.label}" else it.label, onClick = it.pick)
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
        Canvas(Modifier.size(24.dp)) { drawRailIcon(icon, ink) }
        Text(label, color = ink, fontSize = 11.sp, maxLines = 1, textAlign = TextAlign.Center)
    }
}

private fun DrawScope.drawRailIcon(icon: RailIcon, ink: Color) {
    val u = size.width / 24f
    val line = Stroke(2f * u)
    fun at(x: Float, y: Float) = Offset(x * u, y * u)
    fun poly(vararg v: Float) = Path().apply {
        moveTo(v[0] * u, v[1] * u)
        for (i in 2 until v.size step 2) lineTo(v[i] * u, v[i + 1] * u)
        close()
    }
    when (icon) {
        RailIcon.Select -> drawPath(poly(6f, 3f, 19f, 14f, 12.5f, 14.5f, 16f, 21f, 13f, 22f, 10f, 15.5f, 6f, 19f), ink)
        RailIcon.Shapes -> {
            drawRect(ink, at(3f, 3f), Size(12f * u, 12f * u), style = line)
            drawCircle(ink, 6f * u, at(15f, 15f), style = line)
        }
        RailIcon.Draw -> {
            drawPath(poly(12f, 3f, 19f, 13f, 15f, 20f, 9f, 20f, 5f, 13f), ink, style = line)
            drawLine(ink, at(12f, 3f), at(12f, 12f), 2f * u)
            drawCircle(ink, 2f * u, at(12f, 13f))
        }
        RailIcon.Edit -> {
            drawLine(ink, at(5f, 19f), at(19f, 5f), 2f * u)
            for (p in listOf(at(5f, 19f), at(12f, 12f), at(19f, 5f))) {
                drawRect(ink, p - at(3f, 3f), Size(6f * u, 6f * u))
            }
        }
        RailIcon.Build -> {
            drawCircle(ink, 6.5f * u, at(9f, 12f), style = line)
            drawCircle(ink, 6.5f * u, at(15f, 12f), style = line)
        }
        RailIcon.Text -> {
            drawLine(ink, at(5f, 5f), at(19f, 5f), 3f * u)
            drawLine(ink, at(12f, 5f), at(12f, 20f), 3f * u)
        }
    }
}
