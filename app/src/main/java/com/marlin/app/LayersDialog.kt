package com.marlin.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private fun kindName(k: ShapeKind): String = when (k) {
    ShapeKind.Circle -> "دائرة"
    ShapeKind.Square -> "مربع"
    ShapeKind.Line -> "خط"
    ShapeKind.Custom -> "شكل"
}

private sealed interface LayerRow

private class GroupRow(val id: Long, val name: String) : LayerRow

private class ShapeRow(val shape: Shape) : LayerRow

/** All shapes, the front one first: choose, reorder, hide and lock. A group has a row of its own. */
@Composable
fun LayersDialog(editor: Editor, onClose: () -> Unit) {
    val rows = ArrayList<LayerRow>()
    val seen = HashSet<Long>()
    for (s in editor.shapes.asReversed()) {
        val g = s.groups.firstOrNull()
        if (g != null && seen.add(g.id)) rows.add(GroupRow(g.id, g.name))
        rows.add(ShapeRow(s))
    }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("الطبقات", fontSize = 18.sp) },
        text = {
            if (editor.shapes.isEmpty()) {
                Text("لا توجد أشكال بعد")
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(rows, key = { r -> if (r is GroupRow) -r.id else (r as ShapeRow).shape.id }) { row ->
                        if (row is GroupRow) {
                            GroupItem(editor, row)
                        } else if (row is ShapeRow) {
                            ShapeItem(editor, row.shape)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("إغلاق") } },
    )
}

@Composable
private fun GroupItem(editor: Editor, row: GroupRow) {
    val members = editor.groupMembers(row.id)
    val allHidden = members.isNotEmpty() && members.all { it.hidden }
    val allLocked = members.isNotEmpty() && members.all { it.locked }
    val chosen = members.isNotEmpty() && members.all { it.id in editor.selectedIds }
    Column(
        Modifier
            .fillMaxWidth()
            .border(
                if (chosen) 2.dp else 1.dp,
                if (chosen) Color(0xFF2563EB) else Color(0xFF9CA3AF),
                RoundedCornerShape(10.dp),
            )
            .background(Color(0xFFF3F4F6), RoundedCornerShape(10.dp))
            .padding(6.dp),
    ) {
        Text(
            "▣ ${row.name.ifEmpty { "مجموعة" }} (${members.size})",
            fontWeight = FontWeight.Bold,
            modifier = Modifier.fillMaxWidth().clickable { editor.selectGroup(row.id) }.padding(4.dp),
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = { editor.selectGroup(row.id) }) { Text("تحديد") }
            TextButton(onClick = { editor.toggleGroupHidden(row.id) }) {
                Text(if (allHidden) "إظهار" else "إخفاء")
            }
            TextButton(onClick = { editor.toggleGroupLocked(row.id) }) {
                Text(if (allLocked) "فتح القفل" else "قفل")
            }
        }
    }
}

@Composable
private fun ShapeItem(editor: Editor, s: Shape) {
    val chosen = s.id in editor.selectedIds
    Column(
        Modifier
            .fillMaxWidth()
            .padding(start = if (s.groups.isNotEmpty()) 18.dp else 0.dp)
            .border(
                if (chosen) 2.dp else 1.dp,
                if (chosen) Color(0xFF2563EB) else Color(0xFFD1D5DB),
                RoundedCornerShape(10.dp),
            )
            .padding(6.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().clickable { editor.selectLayer(s.id) }.padding(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(Modifier.size(20.dp).background(Color(s.color), RoundedCornerShape(5.dp)))
            Text(
                "${kindName(s.kind)} ${s.id}",
                fontWeight = if (chosen) FontWeight.Bold else FontWeight.Normal,
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = { editor.moveLayer(s.id, true) }) { Text("▲") }
            TextButton(onClick = { editor.moveLayer(s.id, false) }) { Text("▼") }
            TextButton(onClick = { editor.toggleHidden(s.id) }) {
                Text(if (s.hidden) "إظهار" else "إخفاء")
            }
            TextButton(onClick = { editor.toggleLocked(s.id) }) {
                Text(if (s.locked) "فتح القفل" else "قفل")
            }
        }
    }
}
