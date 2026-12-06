package com.marlin.app

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ExportDialog(boardCount: Int = 1, onOk: (ExportOptions) -> Unit, onCancel: () -> Unit) {
    var svg by remember { mutableStateOf(true) }
    var pdf by remember { mutableStateOf(false) }
    var eps by remember { mutableStateOf(false) }
    var ai by remember { mutableStateOf(false) }
    var allBoards by remember { mutableStateOf(boardCount > 1) }
    val sizes = remember { mutableStateListOf(1024) }
    var transparent by remember { mutableStateOf(true) }
    var crop by remember { mutableStateOf(false) }
    val templates = remember { mutableStateListOf<Template>() }
    val nothing = !svg && !pdf && !eps && !ai && sizes.isEmpty() && templates.isEmpty()

    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text("تصدير", fontSize = 18.sp) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                CheckRow("SVG (متجه)", svg) { svg = it }
                CheckRow("PDF (متجه، صفحة لكل لوحة)", pdf) { pdf = it }
                CheckRow("EPS (متجه، ألوان مسطحة بلا تدرج)", eps) { eps = it }
                CheckRow("AI (بصيغة PDF، يفتحه Illustrator)", ai) { ai = it }
                Text("PNG (العرض بالبكسل)", fontSize = 13.sp, modifier = Modifier.padding(top = 10.dp, bottom = 2.dp))
                for (px in EXPORT_SIZES) {
                    CheckRow("$px", px in sizes) { on ->
                        if (on) sizes.add(px) else sizes.remove(px)
                    }
                }
                Text("قوالب جاهزة (مربعة)", fontSize = 13.sp, modifier = Modifier.padding(top = 10.dp, bottom = 2.dp))
                for (t in Template.entries) {
                    CheckRow(t.label, t in templates) { on ->
                        if (on) templates.add(t) else templates.remove(t)
                    }
                }
                Text("الخيارات", fontSize = 13.sp, modifier = Modifier.padding(top = 10.dp, bottom = 2.dp))
                CheckRow("خلفية شفافة (PNG)", transparent) { transparent = it }
                CheckRow("قص حول الرسم", crop) { crop = it }
                if (boardCount > 1) {
                    CheckRow("كل اللوحات (وإلا الحالية فقط)", allBoards) { allBoards = it }
                }
                Text(
                    "يُحفظ في Download/Marlin",
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 10.dp),
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = !nothing,
                onClick = {
                    onOk(
                        ExportOptions(
                            svg, sizes.sorted(), transparent, crop, templates.toList(),
                            pdf = pdf, allBoards = allBoards && boardCount > 1, eps = eps, ai = ai,
                        ),
                    )
                },
            ) { Text("تصدير") }
        },
        dismissButton = { TextButton(onClick = onCancel) { Text("إلغاء") } },
    )
}

@Composable
private fun CheckRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = onChange)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = null)
        Text(label, fontSize = 15.sp, modifier = Modifier.padding(start = 8.dp))
    }
}
