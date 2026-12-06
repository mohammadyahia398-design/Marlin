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

/** All shapes, the front one first: choose, reorder, hide and lock. */
@Composable
fun LayersDialog(editor: Editor, onClose: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("الطبقات", fontSize = 18.sp) },
        text = {
            if (editor.shapes.isEmpty()) {
                Text("لا توجد أشكال بعد")
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(editor.shapes.asReversed(), key = { it.id }) { s ->
                        val chosen = s.id in editor.selectedIds
                        Column(
                            Modifier
                                .fillMaxWidth()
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
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("إغلاق") } },
    )
}
